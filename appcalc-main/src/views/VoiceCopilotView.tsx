/**
 * Voice Lab Copilot & Smart Note Logger
 * Direct Audio-to-Action with Gemini 1.5 Flash Function Calling
 * LabCalc Pro
 */

import React, { useState, useEffect, useMemo, useRef } from 'react';
import {
  Mic,
  MicOff,
  Sparkles,
  CheckCircle2,
  AlertCircle,
  ArrowLeft,
  Copy,
  Check,
  ExternalLink,
  FileText,
  Trash2,
  Download,
  Key,
  Settings,
  Radio,
  Layers,
  Volume2,
  VolumeX,
  ShieldAlert,
  FlaskConical,
  Calculator,
  Clock,
  SendHorizontal,
  ChevronDown,
  ChevronUp,
  AlertTriangle,
  Bookmark,
  CheckSquare,
  Square
} from 'lucide-react';

import { useAudioRecorder } from '../hooks/useAudioRecorder';
import {
  dispatchVoiceAudioToGemini,
  getActiveGeminiApiKey
} from '../services/geminiVoiceService';
import {
  CopilotActionResult,
  CopilotStatus,
  LabNote,
  LabNoteCategory,
  ChemicalCalculationResult,
  KNOWN_LAB_TOOLS,
  KnownLabTool
} from '../types/voiceCopilot';
import { AiSettingsModal } from '../components/ai/AiSettingsModal';
import { AI_PROVIDERS, AIUserSettings } from '../types/aiConfig';
import { getAISettings, getActiveKey } from '../services/aiKeyStore';

interface VoiceCopilotViewProps {
  onBack?: () => void;
  onNavigateToTool?: (route: string) => void;
  defaultApiKey?: string;
}

export const VoiceCopilotView: React.FC<VoiceCopilotViewProps> = ({
  onBack,
  onNavigateToTool,
  defaultApiKey
}) => {
  // Audio Recording Hook
  const {
    isRecording,
    recordingDuration,
    volume,
    frequencyData,
    error: audioError,
    startRecording,
    stopRecording,
    resetRecording
  } = useAudioRecorder();

  // Component State
  const [copilotStatus, setCopilotStatus] = useState<CopilotStatus>('idle');
  const [statusMessage, setStatusMessage] = useState<string>('Ready to listen');
  const [lastActionResult, setLastActionResult] = useState<CopilotActionResult | null>(null);
  const [notesHistory, setNotesHistory] = useState<LabNote[]>([]);
  const [activeTab, setActiveTab] = useState<'copilot' | 'notes'>('copilot');
  const [notesFilter, setNotesFilter] = useState<string>('All');
  const [copiedNoteId, setCopiedNoteId] = useState<string | null>(null);
  const [apiKeyModalOpen, setApiKeyModalOpen] = useState<boolean>(false);
  const [customApiKey, setCustomApiKey] = useState<string>('');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [aiSettings, setAiSettings] = useState<AIUserSettings>(getAISettings());

  // Direct Chemistry Engine UI States
  const [isSpeaking, setIsSpeaking] = useState<boolean>(false);
  const [showFormulas, setShowFormulas] = useState<boolean>(false);
  const [checkedSteps, setCheckedSteps] = useState<Record<number, boolean>>({});
  const [savedRecipeToast, setSavedRecipeToast] = useState<boolean>(false);

  // Stop speech synthesis on unmount
  useEffect(() => {
    return () => {
      if (typeof window !== 'undefined' && window.speechSynthesis) {
        window.speechSynthesis.cancel();
      }
    };
  }, []);

  // Initialize API Key and settings from storage
  useEffect(() => {
    const s = getAISettings();
    setAiSettings(s);
    const key = getActiveGeminiApiKey(defaultApiKey);
    setCustomApiKey(key);
  }, [defaultApiKey]);

  // Load notes from localStorage on mount
  useEffect(() => {
    try {
      const saved = localStorage.getItem('labcalc_copilot_notes');
      if (saved) {
        setNotesHistory(JSON.parse(saved));
      }
    } catch {
      // Ignore parse failure
    }
  }, []);

  // Save notes to localStorage
  const saveNotes = (notes: LabNote[]) => {
    setNotesHistory(notes);
    try {
      localStorage.setItem('labcalc_copilot_notes', JSON.stringify(notes));
    } catch {
      // Storage quota or disabled
    }
  };

  // Format seconds to mm:ss
  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  // Text-To-Speech (TTS) for hands-free reading in lab
  const handleReadAloud = (calc: ChemicalCalculationResult) => {
    if (typeof window === 'undefined' || !window.speechSynthesis) {
      alert('Text-to-speech is not supported in this browser.');
      return;
    }

    if (isSpeaking) {
      window.speechSynthesis.cancel();
      setIsSpeaking(false);
      return;
    }

    const reagentsText = calc.reagentsNeeded
      .map((r) => `${r.amount} ${r.unit} of ${r.reagentName}`)
      .join(', ');
    const procedureText = calc.stepByStepProcedure.slice(0, 3).join('. ');
    const speechText = `${calc.title}. Reagents to measure: ${reagentsText}. Starting steps: ${procedureText}`;

    const utterance = new SpeechSynthesisUtterance(speechText);
    utterance.rate = 0.95;
    utterance.onend = () => setIsSpeaking(false);
    utterance.onerror = () => setIsSpeaking(false);

    setIsSpeaking(true);
    window.speechSynthesis.speak(utterance);
  };

  // Save Chemical Calculation protocol directly into Notebook
  const handleSaveCalculationToNotebook = (calc: ChemicalCalculationResult) => {
    const formattedContent = [
      `### Reagents Needed:`,
      ...calc.reagentsNeeded.map(
        (r) => `- **${r.amount} ${r.unit}** ${r.reagentName}${r.notes ? ` (${r.notes})` : ''}`
      ),
      '',
      `### Step-by-Step Procedure:`,
      ...calc.stepByStepProcedure.map((s, i) => `${i + 1}. ${s}`),
      ...(calc.formulasAndCalculations && calc.formulasAndCalculations.length > 0
        ? [
            '',
            `### Formulas & Calculations:`,
            ...calc.formulasAndCalculations.map((f) => `- ${f}`)
          ]
        : []),
      ...(calc.safetyAlert ? ['', `> ⚠️ **Safety Alert:** ${calc.safetyAlert}`] : [])
    ].join('\n');

    const newNote: LabNote = {
      id: `calc_${Date.now()}`,
      title: calc.title,
      content: formattedContent,
      category: calc.category,
      tags: ['Chemistry Engine', calc.category, ...calc.reagentsNeeded.map((r) => r.reagentName)],
      timestamp: Date.now(),
      source: 'voice',
      rawAudioDurationSec: recordingDuration
    };

    saveNotes([newNote, ...notesHistory]);
    setSavedRecipeToast(true);
    setTimeout(() => setSavedRecipeToast(false), 2500);
  };

  // Handle Recording Toggle
  const handleToggleRecord = async () => {
    setErrorMessage(null);

    if (isRecording) {
      // Stop recording and dispatch audio to Gemini
      setCopilotStatus('processing');
      setStatusMessage('Gemini analyzing chemistry speech...');
      try {
        const audioBlob = await stopRecording();
        if (!audioBlob || audioBlob.size === 0) {
          throw new Error('Recording ended with empty audio buffer.');
        }

        const actionResult = await dispatchVoiceAudioToGemini({
          audioBlob,
          apiKey: customApiKey || aiSettings.keys.gemini
        });

        // Reset checklist and formulas for new calculation
        setCheckedSteps({});
        setShowFormulas(false);

        setLastActionResult(actionResult);
        setCopilotStatus('executed');
        setStatusMessage(actionResult.executionMessage || 'Action executed successfully!');

        // If direct chemical calculation was returned, save protocol to notebook
        if (actionResult.actionType === 'displayChemicalCalculation' && actionResult.displayChemicalCalculation) {
          handleSaveCalculationToNotebook(actionResult.displayChemicalCalculation);
        }

        // If a lab note was created, append to notebook
        if (actionResult.actionType === 'createLabNote' && actionResult.createLabNote) {
          const newNote: LabNote = {
            id: `note_${Date.now()}`,
            title: actionResult.createLabNote.title,
            content: actionResult.createLabNote.content,
            category: actionResult.createLabNote.category,
            tags: actionResult.createLabNote.tags,
            timestamp: actionResult.timestamp,
            source: 'voice',
            rawAudioDurationSec: (audioBlob as unknown as { durationSec?: number }).durationSec || recordingDuration
          };
          saveNotes([newNote, ...notesHistory]);
        }
      } catch (err: unknown) {
        const msg = err instanceof Error ? err.message : 'Failed to process voice command';
        setErrorMessage(msg);
        setCopilotStatus('error');
        setStatusMessage('Error executing voice command');
      }
    } else {
      // Check API Key first
      const activeKeyInfo = getActiveKey();
      const resolvedGeminiKey = getActiveGeminiApiKey(customApiKey || aiSettings.keys.gemini);

      if (!resolvedGeminiKey && !activeKeyInfo.key) {
        setApiKeyModalOpen(true);
        setErrorMessage('Please configure your Gemini or AI provider API key to enable hands-free voice operations.');
        return;
      }

      setLastActionResult(null);
      await startRecording();
      setCopilotStatus('recording');
      setStatusMessage('Listening to microphone...');
    }
  };

  // Copy Note Text
  const handleCopyNote = (note: LabNote) => {
    const text = `# ${note.title}\nCategory: ${note.category}\nDate: ${new Date(note.timestamp).toLocaleString()}\nTags: ${note.tags.join(', ')}\n\n${note.content}`;
    navigator.clipboard.writeText(text);
    setCopiedNoteId(note.id);
    setTimeout(() => setCopiedNoteId(null), 2000);
  };

  // Export Notes to Markdown File
  const handleExportMarkdown = () => {
    if (notesHistory.length === 0) return;
    const header = `# LabCalc Pro - Laboratory Voice Notes Export\nGenerated: ${new Date().toLocaleString()}\n\n---\n\n`;
    const body = notesHistory
      .map(
        (n) =>
          `## ${n.title}\n- **Category**: ${n.category}\n- **Date**: ${new Date(n.timestamp).toLocaleString()}\n- **Tags**: ${n.tags.map((t) => `\`${t}\``).join(' ')}\n\n${n.content}\n\n---`
      )
      .join('\n\n');

    const blob = new Blob([header + body], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `LabCalc_Notes_${new Date().toISOString().slice(0, 10)}.md`;
    link.click();
    URL.revokeObjectURL(url);
  };

  // Clear Notes
  const handleClearNotes = () => {
    if (window.confirm('Are you sure you want to clear all saved laboratory notes?')) {
      saveNotes([]);
    }
  };

  // Filtered Notes
  const filteredNotes = useMemo(() => {
    if (notesFilter === 'All') return notesHistory;
    return notesHistory.filter((n) => n.category === notesFilter);
  }, [notesHistory, notesFilter]);

  // Target Tool Info
  const targetTool: KnownLabTool | undefined = useMemo(() => {
    if (!lastActionResult?.updateLabTool) return undefined;
    return KNOWN_LAB_TOOLS[lastActionResult.updateLabTool.toolId];
  }, [lastActionResult]);

  const activeProviderConfig = AI_PROVIDERS[aiSettings.activeProvider];
  const hasActiveKey = Boolean(aiSettings.keys[aiSettings.activeProvider] || customApiKey);
  const activeModelName = aiSettings.selectedModel[aiSettings.activeProvider] || activeProviderConfig.defaultModel;

  // Category badge colors for notes & chemistry engine
  const getCategoryBadgeClass = (category: string) => {
    switch (category.toLowerCase()) {
      case 'safety_alert':
      case 'alert':
        return 'bg-red-500/15 text-red-600 dark:text-red-400 border-red-500/30';
      case 'buffer':
        return 'bg-purple-500/15 text-purple-600 dark:text-purple-400 border-purple-500/30';
      case 'solution_prep':
        return 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400 border-emerald-500/30';
      case 'titration':
        return 'bg-indigo-500/15 text-indigo-600 dark:text-indigo-400 border-indigo-500/30';
      case 'stoichiometry':
        return 'bg-cyan-500/15 text-cyan-600 dark:text-cyan-400 border-cyan-500/30';
      case 'dilution':
        return 'bg-teal-500/15 text-teal-600 dark:text-teal-400 border-teal-500/30';
      case 'procedure':
      case 'protocol':
        return 'bg-amber-500/15 text-amber-600 dark:text-amber-400 border-amber-500/30';
      case 'calculation_result':
      case 'measurement':
        return 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400 border-emerald-500/30';
      case 'observation':
      default:
        return 'bg-blue-500/15 text-blue-600 dark:text-blue-400 border-blue-500/30';
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-800 dark:bg-slate-950 dark:text-slate-100 flex flex-col font-sans transition-colors duration-200">
      {/* 1. Header Bar */}
      <header className="sticky top-0 z-30 bg-white/80 backdrop-blur-md border-b border-slate-200 dark:bg-slate-900/80 dark:border-slate-800 px-4 py-3 sm:px-6">
        <div className="max-w-4xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-3">
            {onBack && (
              <button
                onClick={onBack}
                className="p-2 rounded-xl text-slate-500 hover:text-slate-800 hover:bg-slate-100 dark:text-slate-400 dark:hover:text-slate-100 dark:hover:bg-slate-800 transition-colors"
                title="Back to Dashboard"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>
            )}
            <div>
              <div className="flex items-center gap-2">
                <div className="h-7 w-7 rounded-lg bg-gradient-to-tr from-indigo-600 to-purple-600 flex items-center justify-center text-white shadow-sm">
                  <Sparkles className="w-4 h-4" />
                </div>
                <h1 className="text-lg font-bold bg-gradient-to-r from-indigo-600 to-purple-600 bg-clip-text text-transparent">
                  Voice Lab Copilot
                </h1>
                <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-indigo-100 text-indigo-700 dark:bg-indigo-950/70 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-800">
                  Direct Audio
                </span>
              </div>
              <p className="text-xs text-slate-500 dark:text-slate-400 font-medium">
                Hands-free voice note logger & calculator controller
              </p>
            </div>
          </div>

          {/* AI Settings & Multi-Provider Vault Button */}
          <div className="flex items-center gap-2">
            <button
              onClick={() => setApiKeyModalOpen(true)}
              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-semibold border transition-all ${
                hasActiveKey
                  ? 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/40 dark:text-emerald-300 dark:border-emerald-800/60'
                  : 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800/60 animate-pulse'
              }`}
              title="AI Providers & API Key Vault"
            >
              <Key className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">
                {hasActiveKey ? `${activeProviderConfig.name}` : 'Configure AI Keys'}
              </span>
              <Settings className="w-3 h-3 ml-0.5 opacity-60" />
            </button>
          </div>
        </div>
      </header>

      {/* Navigation Tabs */}
      <div className="bg-white border-b border-slate-200 dark:bg-slate-900 dark:border-slate-800 px-4">
        <div className="max-w-4xl mx-auto flex gap-4">
          <button
            onClick={() => setActiveTab('copilot')}
            className={`py-3 px-2 border-b-2 text-sm font-semibold flex items-center gap-2 transition-colors ${
              activeTab === 'copilot'
                ? 'border-indigo-600 text-indigo-600 dark:border-indigo-400 dark:text-indigo-400'
                : 'border-transparent text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            <Radio className="w-4 h-4" />
            Voice Controller & Dispatcher
          </button>
          <button
            onClick={() => setActiveTab('notes')}
            className={`py-3 px-2 border-b-2 text-sm font-semibold flex items-center gap-2 transition-colors ${
              activeTab === 'notes'
                ? 'border-indigo-600 text-indigo-600 dark:border-indigo-400 dark:text-indigo-400'
                : 'border-transparent text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            <FileText className="w-4 h-4" />
            Saved Lab Notes
            {notesHistory.length > 0 && (
              <span className="text-xs px-2 py-0.5 rounded-full bg-indigo-100 text-indigo-700 dark:bg-indigo-900/60 dark:text-indigo-300 font-bold">
                {notesHistory.length}
              </span>
            )}
          </button>
        </div>
      </div>

      {/* Main Container */}
      <main className="flex-1 max-w-4xl w-full mx-auto p-4 sm:p-6 space-y-6">
        {/* Error Notification Banner */}
        {(errorMessage || audioError) && (
          <div className="p-4 rounded-2xl bg-red-50 border border-red-200 dark:bg-red-950/40 dark:border-red-800/60 flex items-start gap-3 text-red-700 dark:text-red-300 animate-in fade-in">
            <AlertCircle className="w-5 h-5 flex-shrink-0 mt-0.5" />
            <div className="flex-1 text-sm font-medium">
              {errorMessage || audioError}
            </div>
            <button
              onClick={() => {
                setErrorMessage(null);
                resetRecording();
              }}
              className="text-xs underline font-semibold hover:opacity-80"
            >
              Dismiss
            </button>
          </div>
        )}

        {activeTab === 'copilot' ? (
          <>
            {/* Multi-Provider Key Empty State Banner */}
            {!hasActiveKey && (
              <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200 dark:bg-amber-950/40 dark:border-amber-800/60 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 text-amber-900 dark:text-amber-200 animate-in fade-in">
                <div className="flex items-center gap-2.5">
                  <AlertCircle className="w-5 h-5 flex-shrink-0 text-amber-600 dark:text-amber-400" />
                  <p className="text-xs sm:text-sm font-medium">
                    Please configure your Gemini or AI provider API key to enable hands-free voice operations.
                  </p>
                </div>
                <button
                  onClick={() => setApiKeyModalOpen(true)}
                  className="px-3.5 py-1.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold shadow-xs flex-shrink-0 transition-colors"
                >
                  Configure Keys
                </button>
              </div>
            )}

            {/* Provider Multimodal Audio Notice */}
            {aiSettings.activeProvider !== 'gemini' && (
              <div className="p-3.5 rounded-2xl bg-indigo-50/80 border border-indigo-200/80 dark:bg-indigo-950/30 dark:border-indigo-800/50 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2.5 text-indigo-950 dark:text-indigo-200 text-xs">
                <div className="flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-indigo-600 dark:text-indigo-400 flex-shrink-0" />
                  <span>
                    <strong>Notice:</strong> Direct raw audio multimodal calling is optimized for Gemini 1.5/2.0 Flash. Other providers may require STT transcription.
                  </span>
                </div>
                <button
                  onClick={() => setApiKeyModalOpen(true)}
                  className="text-xs font-bold text-indigo-600 dark:text-indigo-400 underline hover:opacity-80 flex-shrink-0"
                >
                  Switch / Configure
                </button>
              </div>
            )}

            {/* 2. Center Action Area: Interactive Microphone & Waveform */}
            <div className="relative overflow-hidden rounded-3xl bg-gradient-to-b from-white to-slate-100 dark:from-slate-900 dark:to-slate-900/80 border border-slate-200/80 dark:border-slate-800 p-6 sm:p-10 shadow-sm flex flex-col items-center justify-center text-center">
              {/* Status Header */}
              <div className="mb-6 flex flex-col items-center gap-1.5">
                <div className="flex items-center gap-2">
                  {copilotStatus === 'recording' && (
                    <span className="relative flex h-3 w-3">
                      <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-red-400 opacity-75"></span>
                      <span className="relative inline-flex rounded-full h-3 w-3 bg-red-500"></span>
                    </span>
                  )}
                  {copilotStatus === 'processing' && (
                    <Sparkles className="w-4 h-4 text-purple-600 dark:text-purple-400 animate-spin" />
                  )}
                  {copilotStatus === 'executed' && (
                    <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400" />
                  )}
                  <span className="text-sm font-semibold tracking-wide uppercase text-slate-600 dark:text-slate-300">
                    {statusMessage}
                  </span>
                </div>

                {isRecording && (
                  <span className="text-2xl font-mono font-bold text-red-600 dark:text-red-400">
                    {formatTime(recordingDuration)}
                  </span>
                )}
              </div>

              {/* Pulsing Concentric Rings & Large Mic Button */}
              <div className="relative my-4 flex items-center justify-center">
                {isRecording && (
                  <>
                    <div
                      className="absolute rounded-full bg-indigo-500/20 dark:bg-indigo-400/15 animate-ping"
                      style={{
                        width: `${140 + volume * 100}px`,
                        height: `${140 + volume * 100}px`,
                        animationDuration: '1.4s'
                      }}
                    />
                    <div
                      className="absolute rounded-full bg-purple-500/15 dark:bg-purple-400/10 animate-pulse"
                      style={{
                        width: `${170 + volume * 80}px`,
                        height: `${170 + volume * 80}px`
                      }}
                    />
                  </>
                )}

                <button
                  onClick={handleToggleRecord}
                  disabled={copilotStatus === 'processing'}
                  className={`relative z-10 w-28 h-28 rounded-full flex items-center justify-center text-white shadow-xl transition-all duration-300 transform active:scale-95 ${
                    isRecording
                      ? 'bg-gradient-to-tr from-red-600 to-rose-500 shadow-red-500/30 scale-105'
                      : copilotStatus === 'processing'
                      ? 'bg-gradient-to-tr from-purple-700 to-indigo-600 opacity-80 cursor-wait'
                      : 'bg-gradient-to-tr from-indigo-600 to-purple-600 hover:from-indigo-500 hover:to-purple-500 shadow-indigo-500/25 hover:shadow-indigo-500/40 hover:scale-105'
                  }`}
                  aria-label={isRecording ? 'Stop Recording' : 'Start Recording Voice Command'}
                >
                  {isRecording ? (
                    <MicOff className="w-12 h-12 animate-pulse" />
                  ) : copilotStatus === 'processing' ? (
                    <Sparkles className="w-11 h-11 animate-spin" />
                  ) : (
                    <Mic className="w-12 h-12" />
                  )}
                </button>
              </div>

              {/* Live Audio Frequency Waveform Visualizer */}
              <div className="w-full max-w-md h-12 mt-6 flex items-end justify-center gap-1 px-4">
                {frequencyData.map((val, idx) => (
                  <div
                    key={idx}
                    className={`w-2 rounded-full transition-all duration-75 ${
                      isRecording
                        ? 'bg-gradient-to-t from-indigo-500 to-purple-400 dark:from-indigo-400 dark:to-purple-300'
                        : 'bg-slate-200 dark:bg-slate-800'
                    }`}
                    style={{
                      height: `${val}%`,
                      opacity: isRecording ? 0.9 : 0.4
                    }}
                  />
                ))}
              </div>

              {/* Quick instructions & language helper */}
              <div className="mt-6 text-xs text-slate-500 dark:text-slate-400 max-w-md">
                <p className="font-medium">
                  {isRecording
                    ? 'Speak clearly in English or Persian. Mention reagents, concentrations, volumes, or lab notes.'
                    : 'Tap the microphone to speak. The audio is sent directly to Gemini Flash without local STT.'}
                </p>
                <div className="mt-3 flex flex-wrap items-center justify-center gap-1.5 text-[11px]">
                  <span className="px-2 py-0.5 rounded-md bg-slate-200/70 dark:bg-slate-800 font-mono" dir="rtl">
                    "یک بافر استات با پیاچ ۴.۷۵ غلظت ۰.۰۵ در ۲۵۰ میلی‌لیتر"
                  </span>
                  <span className="px-2 py-0.5 rounded-md bg-slate-200/70 dark:bg-slate-800">
                    "Prepare 500 mL of 0.1 M Phosphate buffer pH 7.2"
                  </span>
                  <span className="px-2 py-0.5 rounded-md bg-slate-200/70 dark:bg-slate-800">
                    "Dilute 10 mL of 12 M HCl to 0.5 M"
                  </span>
                  <span className="px-2 py-0.5 rounded-md bg-slate-200/70 dark:bg-slate-800">
                    "Titrated 25 mL 0.1 M NaOH with HCl"
                  </span>
                </div>
              </div>
            </div>

            {/* 3. Execution Feedback Panel */}
            {lastActionResult && (
              <div className="space-y-4 animate-in fade-in slide-in-from-bottom-2 duration-300">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                    Recognized Action Output
                  </h3>
                  <span className="text-xs text-slate-400 font-mono">
                    {new Date(lastActionResult.timestamp).toLocaleTimeString()}
                  </span>
                </div>

                {/* Primary Feature: Direct Chemistry Calculation & Lab Protocol Card */}
                {lastActionResult.actionType === 'displayChemicalCalculation' &&
                  lastActionResult.displayChemicalCalculation && (
                    <div className="rounded-2xl border-2 border-indigo-300/80 bg-white dark:bg-slate-900 dark:border-indigo-800/80 shadow-lg overflow-hidden transition-all">
                      {/* 1. Header: Chemical Title & Category Badge */}
                      <div className="bg-gradient-to-r from-indigo-50/90 via-purple-50/60 to-transparent dark:from-indigo-950/40 dark:via-purple-950/30 dark:to-transparent p-5 border-b border-indigo-100 dark:border-indigo-900/40 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span
                              className={`px-3 py-0.5 rounded-full text-xs font-bold border uppercase tracking-wider ${getCategoryBadgeClass(
                                lastActionResult.displayChemicalCalculation.category
                              )}`}
                            >
                              {lastActionResult.displayChemicalCalculation.category.replace('_', ' ')}
                            </span>
                            <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800 dark:bg-emerald-950/80 dark:text-emerald-300 border border-emerald-300/60 dark:border-emerald-800 flex items-center gap-1">
                              <Sparkles className="w-3 h-3 text-emerald-600 dark:text-emerald-400" />
                              Direct Solved
                            </span>
                          </div>
                          <h4 className="text-xl sm:text-2xl font-black text-slate-900 dark:text-white mt-2 leading-tight">
                            {lastActionResult.displayChemicalCalculation.title}
                          </h4>
                        </div>

                        {/* Quick TTS Audio Button in Header */}
                        <div className="flex items-center gap-2 self-start sm:self-center">
                          <button
                            onClick={() =>
                              handleReadAloud(lastActionResult.displayChemicalCalculation!)
                            }
                            className={`inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-semibold shadow-xs transition-all ${
                              isSpeaking
                                ? 'bg-amber-500 text-white animate-pulse'
                                : 'bg-indigo-100 text-indigo-700 hover:bg-indigo-200 dark:bg-indigo-950/70 dark:text-indigo-300 dark:hover:bg-indigo-900'
                            }`}
                            title="Read Aloud Recipe"
                          >
                            {isSpeaking ? (
                              <VolumeX className="w-4 h-4" />
                            ) : (
                              <Volume2 className="w-4 h-4" />
                            )}
                            <span>{isSpeaking ? 'Stop Audio' : 'Read Aloud'}</span>
                          </button>
                        </div>
                      </div>

                      <div className="p-5 sm:p-6 space-y-6">
                        {/* 2. Reagent List: High-visibility boxes with large bold quantities */}
                        <div>
                          <h5 className="text-xs font-extrabold uppercase tracking-wider text-slate-400 dark:text-slate-500 mb-3 flex items-center gap-1.5">
                            <FlaskConical className="w-4 h-4 text-indigo-500" />
                            Reagents to Measure
                          </h5>
                          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
                            {lastActionResult.displayChemicalCalculation.reagentsNeeded.map(
                              (reagent, idx) => (
                                <div
                                  key={idx}
                                  className="p-4 rounded-2xl bg-gradient-to-br from-indigo-50/70 to-purple-50/40 dark:from-slate-800/80 dark:to-slate-850 border-2 border-indigo-200/80 dark:border-indigo-800/50 shadow-sm flex flex-col justify-between"
                                >
                                  <div className="flex items-baseline gap-1.5 text-indigo-950 dark:text-indigo-100">
                                    <span className="text-2xl sm:text-3xl font-black tracking-tight text-indigo-600 dark:text-indigo-400 font-mono">
                                      {reagent.amount}
                                    </span>
                                    <span className="text-lg font-bold text-slate-700 dark:text-slate-300">
                                      {reagent.unit}
                                    </span>
                                  </div>
                                  <div className="mt-2">
                                    <p className="text-sm font-bold text-slate-900 dark:text-white leading-snug">
                                      {reagent.reagentName}
                                    </p>
                                    {reagent.notes && (
                                      <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 font-mono">
                                        {reagent.notes}
                                      </p>
                                    )}
                                  </div>
                                </div>
                              )
                            )}
                          </div>
                        </div>

                        {/* 3. Safety Warning Banner */}
                        {lastActionResult.displayChemicalCalculation.safetyAlert && (
                          <div className="p-4 rounded-2xl bg-amber-500/10 border-2 border-amber-500/30 flex items-start gap-3 text-amber-900 dark:text-amber-200">
                            <AlertTriangle className="w-5 h-5 text-amber-600 dark:text-amber-400 flex-shrink-0 mt-0.5" />
                            <div className="text-sm">
                              <span className="font-bold uppercase tracking-wider text-xs block text-amber-700 dark:text-amber-400">
                                Safety Alert
                              </span>
                              <p className="mt-0.5 leading-relaxed">
                                {lastActionResult.displayChemicalCalculation.safetyAlert}
                              </p>
                            </div>
                          </div>
                        )}

                        {/* 4. Step-by-Step Instructions: Practical numbered checklist */}
                        <div>
                          <h5 className="text-xs font-extrabold uppercase tracking-wider text-slate-400 dark:text-slate-500 mb-3 flex items-center gap-1.5">
                            <CheckSquare className="w-4 h-4 text-emerald-500" />
                            Preparation Procedure
                          </h5>
                          <div className="space-y-2.5">
                            {lastActionResult.displayChemicalCalculation.stepByStepProcedure.map(
                              (step, idx) => {
                                const isChecked = Boolean(checkedSteps[idx]);
                                return (
                                  <div
                                    key={idx}
                                    onClick={() =>
                                      setCheckedSteps((prev) => ({
                                        ...prev,
                                        [idx]: !prev[idx]
                                      }))
                                    }
                                    className={`p-3.5 rounded-xl border transition-all cursor-pointer flex items-start gap-3 select-none ${
                                      isChecked
                                        ? 'bg-slate-100/80 dark:bg-slate-800/40 border-slate-200 dark:border-slate-800 opacity-60'
                                        : 'bg-white dark:bg-slate-850 border-slate-200/90 dark:border-slate-800 hover:border-indigo-300 dark:hover:border-indigo-700 shadow-xs'
                                    }`}
                                  >
                                    <div className="mt-0.5 flex-shrink-0">
                                      {isChecked ? (
                                        <CheckSquare className="w-5 h-5 text-emerald-600 dark:text-emerald-400" />
                                      ) : (
                                        <span className="flex items-center justify-center w-5 h-5 rounded-full bg-indigo-100 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300 font-bold text-xs">
                                          {idx + 1}
                                        </span>
                                      )}
                                    </div>
                                    <p
                                      className={`text-sm leading-relaxed ${
                                        isChecked
                                          ? 'line-through text-slate-500'
                                          : 'text-slate-800 dark:text-slate-200'
                                      }`}
                                    >
                                      {step}
                                    </p>
                                  </div>
                                );
                              }
                            )}
                          </div>
                        </div>

                        {/* 5. Formulas & Calculations Collapsible Toggle */}
                        {lastActionResult.displayChemicalCalculation.formulasAndCalculations &&
                          lastActionResult.displayChemicalCalculation.formulasAndCalculations
                            .length > 0 && (
                            <div className="border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
                              <button
                                onClick={() => setShowFormulas((prev) => !prev)}
                                className="w-full px-4 py-3 bg-slate-50 dark:bg-slate-800/50 flex items-center justify-between text-xs font-bold text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                              >
                                <div className="flex items-center gap-2">
                                  <Calculator className="w-4 h-4 text-indigo-500" />
                                  <span>Formulas & Calculations Derived</span>
                                </div>
                                {showFormulas ? (
                                  <ChevronUp className="w-4 h-4" />
                                ) : (
                                  <ChevronDown className="w-4 h-4" />
                                )}
                              </button>
                              {showFormulas && (
                                <div className="p-4 bg-slate-900 text-indigo-200 font-mono text-xs space-y-2 border-t border-slate-800 overflow-x-auto">
                                  {lastActionResult.displayChemicalCalculation.formulasAndCalculations.map(
                                    (formula, fIdx) => (
                                      <div
                                        key={fIdx}
                                        className="p-2.5 rounded-lg bg-slate-950 border border-slate-800/80"
                                      >
                                        {formula}
                                      </div>
                                    )
                                  )}
                                </div>
                              )}
                            </div>
                          )}

                        {/* 6. Actions Bar */}
                        <div className="pt-3 border-t border-slate-100 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
                          <div className="flex flex-wrap items-center gap-2">
                            <button
                              onClick={() =>
                                handleSaveCalculationToNotebook(
                                  lastActionResult.displayChemicalCalculation!
                                )
                              }
                              className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-semibold text-xs shadow-sm hover:shadow transition-all"
                            >
                              <Bookmark className="w-4 h-4" />
                              <span>
                                {savedRecipeToast ? 'Saved to Notebook!' : 'Save to Lab Notebook'}
                              </span>
                            </button>

                            <button
                              onClick={() =>
                                handleReadAloud(lastActionResult.displayChemicalCalculation!)
                              }
                              className="inline-flex items-center gap-1.5 px-3.5 py-2.5 rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 font-medium text-xs transition-colors"
                            >
                              {isSpeaking ? (
                                <VolumeX className="w-4 h-4 text-amber-500" />
                              ) : (
                                <Volume2 className="w-4 h-4" />
                              )}
                              <span>{isSpeaking ? 'Stop Audio' : 'Read Aloud'}</span>
                            </button>
                          </div>

                          {lastActionResult.displayChemicalCalculation.relatedAppRoute &&
                            onNavigateToTool && (
                              <button
                                onClick={() =>
                                  onNavigateToTool(
                                    lastActionResult.displayChemicalCalculation!.relatedAppRoute!
                                  )
                                }
                                className="inline-flex items-center gap-1.5 px-3.5 py-2.5 rounded-xl bg-purple-50 text-purple-700 dark:bg-purple-950/60 dark:text-purple-300 hover:bg-purple-100 dark:hover:bg-purple-900 border border-purple-200 dark:border-purple-800/60 text-xs font-semibold transition-colors"
                              >
                                <span>Open in Calculator Tool</span>
                                <ExternalLink className="w-3.5 h-3.5" />
                              </button>
                            )}
                        </div>
                      </div>
                    </div>
                  )}

                {/* Case A: Update Lab Tool Action */}
                {lastActionResult.actionType === 'updateLabTool' && lastActionResult.updateLabTool && (
                  <div className="rounded-2xl border border-indigo-200/80 bg-indigo-50/50 p-5 dark:border-indigo-900/60 dark:bg-indigo-950/20">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-indigo-100 dark:border-indigo-900/40 pb-4">
                      <div>
                        <div className="flex items-center gap-2">
                          <Calculator className="w-5 h-5 text-indigo-600 dark:text-indigo-400" />
                          <h4 className="text-base font-bold text-indigo-950 dark:text-indigo-200">
                            {targetTool ? targetTool.name : `Tool: ${lastActionResult.updateLabTool.toolId}`}
                          </h4>
                          <span className="px-2 py-0.5 text-xs rounded-full bg-indigo-200/70 text-indigo-800 dark:bg-indigo-900 dark:text-indigo-200 font-semibold">
                            Auto-Dispatched
                          </span>
                        </div>
                        {targetTool?.persianName && (
                          <p className="text-xs text-indigo-700/80 dark:text-indigo-300/80 mt-0.5" dir="rtl">
                            {targetTool.persianName}
                          </p>
                        )}
                      </div>

                      {targetTool?.route && onNavigateToTool && (
                        <button
                          onClick={() => onNavigateToTool(targetTool.route)}
                          className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-indigo-600 text-white font-medium text-xs shadow-sm hover:bg-indigo-700 transition-colors self-start sm:self-center"
                        >
                          <span>Open {targetTool.id}</span>
                          <ExternalLink className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>

                    {/* Extracted Fields Table */}
                    <div className="mt-4">
                      <p className="text-xs font-semibold text-slate-600 dark:text-slate-300 mb-2">
                        Updated Parameters:
                      </p>
                      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                        {lastActionResult.updateLabTool.inputs.map((field, idx) => (
                          <div
                            key={idx}
                            className="p-3 rounded-xl bg-white dark:bg-slate-900 border border-indigo-100 dark:border-indigo-900/40 shadow-xs"
                          >
                            <span className="text-[11px] font-mono text-slate-400 block uppercase">
                              {field.fieldKey.replace('_', ' ')}
                            </span>
                            <div className="mt-1 flex items-baseline gap-1">
                              <span className="text-base font-bold text-slate-900 dark:text-white">
                                {field.value}
                              </span>
                              <span className="text-xs font-medium text-indigo-600 dark:text-indigo-400">
                                {field.unit}
                              </span>
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  </div>
                )}

                {/* Case B: Create Lab Note Action */}
                {lastActionResult.actionType === 'createLabNote' && lastActionResult.createLabNote && (
                  <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900 shadow-sm">
                    <div className="flex items-start justify-between gap-3 border-b border-slate-100 dark:border-slate-800 pb-3">
                      <div>
                        <div className="flex items-center gap-2">
                          <span
                            className={`px-2.5 py-0.5 rounded-full text-xs font-bold border ${getCategoryBadgeClass(
                              lastActionResult.createLabNote.category
                            )}`}
                          >
                            {lastActionResult.createLabNote.category.replace('_', ' ')}
                          </span>
                          <h4 className="text-base font-bold text-slate-900 dark:text-white" dir="auto">
                            {lastActionResult.createLabNote.title}
                          </h4>
                        </div>
                      </div>

                      <button
                        onClick={() => {
                          const note = notesHistory[0];
                          if (note) handleCopyNote(note);
                        }}
                        className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 transition-colors"
                        title="Copy note text"
                      >
                        <Copy className="w-4 h-4" />
                      </button>
                    </div>

                    <div className="mt-3 text-sm text-slate-700 dark:text-slate-300 leading-relaxed whitespace-pre-wrap" dir="auto">
                      {lastActionResult.createLabNote.content}
                    </div>

                    {lastActionResult.createLabNote.tags.length > 0 && (
                      <div className="mt-4 flex flex-wrap gap-1.5 pt-3 border-t border-slate-100 dark:border-slate-800/60">
                        {lastActionResult.createLabNote.tags.map((tag, tIdx) => (
                          <span
                            key={tIdx}
                            className="px-2 py-0.5 rounded-md text-xs font-mono font-medium bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300"
                          >
                            #{tag}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                )}
              </div>
            )}
          </>
        ) : (
          /* 4. Notebook & History Tab */
          <div className="space-y-4 animate-in fade-in duration-200">
            {/* Action Bar */}
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-1.5">
                {['All', 'Observation', 'Procedure', 'Safety_Alert', 'Calculation_Result'].map((cat) => (
                  <button
                    key={cat}
                    onClick={() => setNotesFilter(cat)}
                    className={`px-3 py-1 rounded-xl text-xs font-medium transition-colors ${
                      notesFilter === cat
                        ? 'bg-indigo-600 text-white font-semibold'
                        : 'bg-white text-slate-600 hover:bg-slate-100 dark:bg-slate-900 dark:text-slate-300 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-800'
                    }`}
                  >
                    {cat.replace('_', ' ')}
                  </button>
                ))}
              </div>

              <div className="flex items-center gap-2 self-end sm:self-auto">
                <button
                  onClick={handleExportMarkdown}
                  disabled={notesHistory.length === 0}
                  className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-medium bg-white text-slate-700 border border-slate-200 hover:bg-slate-50 dark:bg-slate-900 dark:text-slate-200 dark:border-slate-800 dark:hover:bg-slate-800 disabled:opacity-50 transition-colors shadow-xs"
                >
                  <Download className="w-3.5 h-3.5" />
                  <span>Export .MD</span>
                </button>
                <button
                  onClick={handleClearNotes}
                  disabled={notesHistory.length === 0}
                  className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-medium text-red-600 bg-red-50 hover:bg-red-100 border border-red-200 dark:bg-red-950/40 dark:text-red-400 dark:border-red-900/50 disabled:opacity-50 transition-colors"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>Clear All</span>
                </button>
              </div>
            </div>

            {/* Notes List */}
            {filteredNotes.length === 0 ? (
              <div className="p-12 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-800 bg-white/50 dark:bg-slate-900/30">
                <FileText className="w-10 h-10 mx-auto text-slate-400 mb-3 opacity-60" />
                <h4 className="text-sm font-semibold text-slate-700 dark:text-slate-300">
                  No laboratory notes found
                </h4>
                <p className="text-xs text-slate-500 mt-1 max-w-sm mx-auto">
                  Switch to the Voice Controller tab and speak an observation, reaction finding, or procedure step to log notes hands-free.
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                {filteredNotes.map((note) => (
                  <div
                    key={note.id}
                    className="p-5 rounded-2xl bg-white border border-slate-200/90 dark:bg-slate-900 dark:border-slate-800 shadow-xs hover:border-slate-300 dark:hover:border-slate-700 transition-all"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex flex-wrap items-center gap-2">
                        <span
                          className={`px-2.5 py-0.5 rounded-full text-xs font-bold border ${getCategoryBadgeClass(
                            note.category
                          )}`}
                        >
                          {note.category.replace('_', ' ')}
                        </span>
                        <h4 className="text-base font-bold text-slate-900 dark:text-white" dir="auto">
                          {note.title}
                        </h4>
                      </div>

                      <div className="flex items-center gap-1.5">
                        <span className="text-[11px] text-slate-400 font-mono">
                          {new Date(note.timestamp).toLocaleDateString()} {new Date(note.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                        </span>
                        <button
                          onClick={() => handleCopyNote(note)}
                          className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 transition-colors"
                          title="Copy Note"
                        >
                          {copiedNoteId === note.id ? (
                            <Check className="w-4 h-4 text-emerald-500" />
                          ) : (
                            <Copy className="w-4 h-4" />
                          )}
                        </button>
                      </div>
                    </div>

                    <div className="mt-2.5 text-sm text-slate-700 dark:text-slate-300 leading-relaxed whitespace-pre-wrap" dir="auto">
                      {note.content}
                    </div>

                    {note.tags && note.tags.length > 0 && (
                      <div className="mt-3 flex flex-wrap gap-1.5 pt-2 border-t border-slate-100 dark:border-slate-800/60">
                        {note.tags.map((tag, tIdx) => (
                          <span
                            key={tIdx}
                            className="px-2 py-0.5 rounded-md text-[11px] font-mono bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300"
                          >
                            #{tag}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </main>

      {/* 5. Multi-Provider AI Settings & Key Vault Modal */}
      <AiSettingsModal
        isOpen={apiKeyModalOpen}
        onClose={() => setApiKeyModalOpen(false)}
        onSettingsChanged={(newSettings) => {
          setAiSettings(newSettings);
          setCustomApiKey(newSettings.keys.gemini || '');
          setErrorMessage(null);
        }}
      />
    </div>
  );
};

export default VoiceCopilotView;
