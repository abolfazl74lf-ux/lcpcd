/**
 * Robust Audio Recording Hook for Lab Voice Commands
 * Handles MediaStream capture, chunk buffering, onstop Promise resolution,
 * track cleanup, and live audio metering.
 * LabCalc Pro
 */

import { useState, useRef, useCallback, useEffect } from 'react';
import { detectSafeMimeType, blobToCleanBase64 } from '../utils/audioUtils';

export interface UseAudioRecorderReturn {
  isRecording: boolean;
  recordingTime: number; // in seconds
  recordingDuration: number; // alias for recordingTime for compatibility
  audioBlob: Blob | null;
  base64Audio: string | null;
  mimeType: string;
  volume: number; // 0.0 to 1.0 (RMS normalization)
  frequencyData: number[]; // 24-band visualizer data
  error: string | null;
  startRecording: () => Promise<void>;
  stopRecording: () => Promise<Blob>;
  resetRecording: () => void;
}

export function useAudioRecorder(): UseAudioRecorderReturn {
  const [isRecording, setIsRecording] = useState<boolean>(false);
  const [recordingTime, setRecordingTime] = useState<number>(0);
  const [audioBlob, setAudioBlob] = useState<Blob | null>(null);
  const [base64Audio, setBase64Audio] = useState<string | null>(null);
  const [mimeType, setMimeType] = useState<string>('audio/webm');
  const [volume, setVolume] = useState<number>(0);
  const [frequencyData, setFrequencyData] = useState<number[]>(new Array(24).fill(8));
  const [error, setError] = useState<string | null>(null);

  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const audioChunksRef = useRef<Blob[]>([]);
  const streamRef = useRef<MediaStream | null>(null);
  const audioContextRef = useRef<AudioContext | null>(null);
  const analyserRef = useRef<AnalyserNode | null>(null);
  const animationFrameRef = useRef<number | null>(null);
  const timerIntervalRef = useRef<number | null>(null);
  const selectedMimeTypeRef = useRef<string>('audio/webm');

  // Determine optimal supported mime type for browser
  const getOptimalMimeType = (): string => {
    if (typeof MediaRecorder === 'undefined') return 'audio/webm';
    if (MediaRecorder.isTypeSupported('audio/webm;codecs=opus')) {
      return 'audio/webm;codecs=opus';
    }
    if (MediaRecorder.isTypeSupported('audio/webm')) {
      return 'audio/webm';
    }
    if (MediaRecorder.isTypeSupported('audio/mp4')) {
      return 'audio/mp4';
    }
    if (MediaRecorder.isTypeSupported('audio/aac')) {
      return 'audio/aac';
    }
    return '';
  };

  // Live audio metering loop for laboratory visualizer
  const updateAudioMeters = useCallback(() => {
    if (!analyserRef.current || !mediaRecorderRef.current || mediaRecorderRef.current.state !== 'recording') {
      return;
    }

    const analyser = analyserRef.current;
    const dataArray = new Uint8Array(analyser.frequencyBinCount);
    analyser.getByteFrequencyData(dataArray);

    // RMS volume calculation
    let sum = 0;
    for (let i = 0; i < dataArray.length; i++) {
      sum += dataArray[i] * dataArray[i];
    }
    const rms = Math.sqrt(sum / dataArray.length);
    const normalizedVolume = Math.min(1, Math.max(0, rms / 128));
    setVolume(normalizedVolume);

    // Sample 24 visualizer frequency bands
    const barCount = 24;
    const step = Math.floor(dataArray.length / barCount);
    const bars: number[] = [];
    for (let i = 0; i < barCount; i++) {
      let subSum = 0;
      for (let j = 0; j < step; j++) {
        subSum += dataArray[i * step + j] || 0;
      }
      const avg = subSum / step;
      bars.push(Math.max(8, Math.round((avg / 255) * 100)));
    }
    setFrequencyData(bars);

    animationFrameRef.current = requestAnimationFrame(updateAudioMeters);
  }, []);

  const resetRecording = useCallback(() => {
    if (timerIntervalRef.current) {
      window.clearInterval(timerIntervalRef.current);
      timerIntervalRef.current = null;
    }
    if (animationFrameRef.current) {
      cancelAnimationFrame(animationFrameRef.current);
      animationFrameRef.current = null;
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track: MediaStreamTrack) => track.stop());
      streamRef.current = null;
    }
    if (audioContextRef.current && audioContextRef.current.state !== 'closed') {
      audioContextRef.current.close().catch(() => {});
      audioContextRef.current = null;
    }

    setIsRecording(false);
    setRecordingTime(0);
    setAudioBlob(null);
    setBase64Audio(null);
    setVolume(0);
    setFrequencyData(new Array(24).fill(8));
    setError(null);
    audioChunksRef.current = [];
  }, []);

  const startRecording = useCallback(async () => {
    setError(null);
    audioChunksRef.current = [];
    setAudioBlob(null);
    setBase64Audio(null);
    setRecordingTime(0);

    // Verify browser support
    if (typeof navigator === 'undefined' || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      const err = 'Microphone recording is not supported in this browser environment.';
      setError(err);
      throw new Error(err);
    }

    try {
      // 1. Request microphone with optimal lab voice constraints
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: {
          echoCancellation: true,
          noiseSuppression: true,
          autoGainControl: true,
          sampleRate: 48000,
          channelCount: 1
        }
      });
      streamRef.current = stream;

      // 2. Setup Web Audio API Analyzer for live feedback
      try {
        const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
        if (AudioCtx) {
          const audioCtx = new AudioCtx();
          audioContextRef.current = audioCtx;
          const source = audioCtx.createMediaStreamSource(stream);
          const analyser = audioCtx.createAnalyser();
          analyser.fftSize = 256;
          analyser.smoothingTimeConstant = 0.8;
          source.connect(analyser);
          analyserRef.current = analyser;
        }
      } catch (audioCtxErr) {
        console.warn('AudioContext visualization setup warning:', audioCtxErr);
      }

      // 3. Initialize MediaRecorder with optimal MIME type
      const preferredMime = getOptimalMimeType();
      selectedMimeTypeRef.current = preferredMime;
      const options: MediaRecorderOptions = preferredMime ? { mimeType: preferredMime } : {};

      const mediaRecorder = new MediaRecorder(stream, options);
      mediaRecorderRef.current = mediaRecorder;

      mediaRecorder.ondataavailable = (event: BlobEvent) => {
        if (event.data && event.data.size > 0) {
          audioChunksRef.current.push(event.data);
        }
      };

      mediaRecorder.onerror = (event: Event) => {
        const errEvent = event as unknown as { error?: { message?: string } };
        const msg = errEvent.error?.message || 'MediaRecorder error occurred during capture.';
        setError(msg);
        setIsRecording(false);
      };

      // 4. Start recording with time slices to continuously feed chunks
      mediaRecorder.start(250);
      setIsRecording(true);

      // 5. Start elapsed timer
      timerIntervalRef.current = window.setInterval(() => {
        setRecordingTime((prev: number) => prev + 1);
      }, 1000);

      // 6. Start visualizer meter
      if (animationFrameRef.current) {
        cancelAnimationFrame(animationFrameRef.current);
      }
      animationFrameRef.current = requestAnimationFrame(updateAudioMeters);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Permission denied or microphone unavailable.';
      setError(msg);
      setIsRecording(false);
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t: MediaStreamTrack) => t.stop());
        streamRef.current = null;
      }
      throw new Error(msg);
    }
  }, [updateAudioMeters]);

  /**
   * Stops recording and returns a Promise that strictly resolves inside mediaRecorder.onstop.
   * Collects all chunks into a Blob, turns off all microphone hardware tracks,
   * validates that size >= 1000 bytes, and sets state.
   */
  const stopRecording = useCallback((): Promise<Blob> => {
    return new Promise<Blob>((resolve, reject) => {
      const mediaRecorder = mediaRecorderRef.current;

      if (!mediaRecorder || mediaRecorder.state === 'inactive') {
        const err = new Error('MediaRecorder is not active or has already been stopped.');
        setError(err.message);
        reject(err);
        return;
      }

      // Stop elapsed timer and metering loop
      if (timerIntervalRef.current) {
        window.clearInterval(timerIntervalRef.current);
        timerIntervalRef.current = null;
      }
      if (animationFrameRef.current) {
        cancelAnimationFrame(animationFrameRef.current);
        animationFrameRef.current = null;
      }

      // Strictly resolve inside mediaRecorder.onstop
      mediaRecorder.onstop = async () => {
        try {
          // Stop all audio tracks immediately to shut off the mic indicator light
          if (streamRef.current) {
            streamRef.current.getTracks().forEach((track: MediaStreamTrack) => track.stop());
            streamRef.current = null;
          }

          // Close audio context
          if (audioContextRef.current && audioContextRef.current.state !== 'closed') {
            audioContextRef.current.close().catch(() => {});
            audioContextRef.current = null;
          }

          // Determine safe normalized MIME type
          const recordedMime = mediaRecorder.mimeType || selectedMimeTypeRef.current || 'audio/webm';
          const safeMime = detectSafeMimeType({ type: recordedMime } as Blob);

          // Assemble the final Blob from all collected chunks
          const finalBlob = new Blob(audioChunksRef.current, { type: safeMime });

          // Validate minimum byte size (< 1000 bytes means empty or too short)
          if (finalBlob.size < 1000) {
            const err = new Error('Recording too short');
            setError(err.message);
            setIsRecording(false);
            reject(err);
            return;
          }

          // Generate clean base64 for convenience
          const cleanB64 = await blobToCleanBase64(finalBlob);

          // Augment Blob with convenience properties for backward compatibility
          Object.assign(finalBlob, {
            base64: cleanB64,
            mimeType: safeMime,
            durationSec: recordingTime
          });

          setAudioBlob(finalBlob);
          setBase64Audio(cleanB64);
          setMimeType(safeMime);
          setIsRecording(false);

          resolve(finalBlob);
        } catch (postErr) {
          const err = postErr instanceof Error ? postErr : new Error(String(postErr));
          setError(err.message);
          setIsRecording(false);
          reject(err);
        }
      };

      // Request final chunks and trigger stop
      try {
        if (mediaRecorder.state === 'recording') {
          mediaRecorder.requestData();
        }
        mediaRecorder.stop();
      } catch (stopErr) {
        const err = stopErr instanceof Error ? stopErr : new Error('Failed to stop MediaRecorder.');
        setError(err.message);
        setIsRecording(false);
        reject(err);
      }
    });
  }, [recordingTime]);

  // Cleanup on unmount
  useEffect(() => {
    return () => {
      if (timerIntervalRef.current) {
        window.clearInterval(timerIntervalRef.current);
      }
      if (animationFrameRef.current) {
        cancelAnimationFrame(animationFrameRef.current);
      }
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((track: MediaStreamTrack) => track.stop());
      }
      if (audioContextRef.current && audioContextRef.current.state !== 'closed') {
        audioContextRef.current.close().catch(() => {});
      }
    };
  }, []);

  return {
    isRecording,
    recordingTime,
    recordingDuration: recordingTime,
    audioBlob,
    base64Audio,
    mimeType,
    volume,
    frequencyData,
    error,
    startRecording,
    stopRecording,
    resetRecording
  };
}
