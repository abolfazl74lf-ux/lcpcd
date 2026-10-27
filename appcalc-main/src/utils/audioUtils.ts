/**
 * Audio Conversion & Mime-Type Sanitization Utilities
 * Direct Multimodal Audio Support for Gemini AI
 * LabCalc Pro
 */

/**
 * Converts a recorded audio Blob to a clean Base64 string without data URI prefixes.
 * Strips the 'data:[mime];base64,' prefix and validates the non-empty payload.
 */
export function blobToCleanBase64(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    if (!blob || blob.size === 0) {
      reject(new Error('Audio blob is empty (0 bytes).'));
      return;
    }

    const reader = new FileReader();

    reader.onloadend = () => {
      try {
        const result = reader.result;
        if (typeof result !== 'string') {
          reject(new Error('Failed to read audio blob as DataURL string.'));
          return;
        }

        // Cleanly strip data:audio/*;base64, prefix
        const parts = result.split(',');
        const cleanBase64 = (parts.length > 1 ? parts[1] : parts[0]) || '';

        if (!cleanBase64.trim()) {
          reject(new Error('Extracted base64 audio string is empty.'));
          return;
        }

        resolve(cleanBase64.trim());
      } catch (err) {
        reject(err instanceof Error ? err : new Error(String(err)));
      }
    };

    reader.onerror = () => {
      reject(reader.error || new Error('FileReader error while converting audio blob to base64.'));
    };

    reader.readAsDataURL(blob);
  });
}

/**
 * Detects and normalizes the MIME type of an audio blob for Google Gemini compatibility.
 * Strips codec parameters (e.g. converts 'audio/webm;codecs=opus' to 'audio/webm').
 * Preserves 'audio/mp4' and 'audio/aac' for Safari/iOS compatibility.
 * Defaults to 'audio/webm' when undefined or generic.
 */
export function detectSafeMimeType(blob: Blob): string {
  const rawType = (blob && blob.type ? blob.type : '').toLowerCase().trim();

  if (!rawType) {
    return 'audio/webm';
  }

  // Preserve iOS / Safari audio formats
  if (rawType.includes('mp4')) {
    return 'audio/mp4';
  }
  if (rawType.includes('aac')) {
    return 'audio/aac';
  }
  if (rawType.includes('wav')) {
    return 'audio/wav';
  }
  if (rawType.includes('ogg')) {
    return 'audio/ogg';
  }

  // Strip codecs like ;codecs=opus from audio/webm;codecs=opus
  const stripped = rawType.split(';')[0].trim();

  if (stripped.startsWith('audio/')) {
    return stripped;
  }

  return 'audio/webm';
}
