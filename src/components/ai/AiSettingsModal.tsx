/**
 * Multi-Provider AI Settings & Key Vault Modal
 * LabCalc Pro
 */

import React, { useState, useEffect } from 'react';
import {
  X,
  Key,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  Loader2,
  Eye,
  EyeOff,
  ExternalLink,
  Sparkles,
  Server,
  Zap,
  Sliders,
  ChevronDown,
  Trash2,
  Save,
  Check,
  Cpu,
  Bot
} from 'lucide-react';

import {
  AIProviderId,
  AI_PROVIDERS,
  AIUserSettings,
  KeyValidationStatus
} from '../../types/aiConfig';
import {
  getAISettings,
  saveApiKey,
  saveModel,
  setActiveProvider,
  clearKey,
  validateApiKey,
  setCustomBaseUrl
} from '../../services/aiKeyStore';

interface AiSettingsModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSettingsChanged?: (settings: AIUserSettings) => void;
}

export const AiSettingsModal: React.FC<AiSettingsModalProps> = ({
  isOpen,
  onClose,
  onSettingsChanged
}) => {
  const [settings, setSettings] = useState<AIUserSettings>(getAISettings());
  const [activeTabProvider, setActiveTabProvider] = useState<AIProviderId>('gemini');
  const [inputKey, setInputKey] = useState<string>('');
  const [showKeyPlaintext, setShowKeyPlaintext] = useState<boolean>(false);
  const [testingStatus, setTestingStatus] = useState<KeyValidationStatus>('untested');
  const [validationMessage, setValidationMessage] = useState<string | null>(null);
  const [customProxyUrl, setCustomProxyUrl] = useState<string>('');
  const [showAdvanced, setShowAdvanced] = useState<boolean>(false);
  const [justSaved, setJustSaved] = useState<boolean>(false);

  // Sync settings when modal opens or tab changes
  useEffect(() => {
    if (isOpen) {
      const s = getAISettings();
      setSettings(s);
      setActiveTabProvider(s.activeProvider);
      setInputKey(s.keys[s.activeProvider] || '');
      setCustomProxyUrl(s.customBaseUrl || '');
      setTestingStatus('untested');
      setValidationMessage(null);
    }
  }, [isOpen]);

  // When selected provider tab changes
  const handleSelectTab = (providerId: AIProviderId) => {
    setActiveTabProvider(providerId);
    setInputKey(settings.keys[providerId] || '');
    setShowKeyPlaintext(false);
    setTestingStatus('untested');
    setValidationMessage(null);
  };

  const handleSetActive = (providerId: AIProviderId) => {
    setActiveProvider(providerId);
    const updated = getAISettings();
    setSettings(updated);
    if (onSettingsChanged) onSettingsChanged(updated);
  };

  const handleModelChange = (model: string) => {
    saveModel(activeTabProvider, model);
    const updated = getAISettings();
    setSettings(updated);
    if (onSettingsChanged) onSettingsChanged(updated);
  };

  const handleSaveKey = () => {
    saveApiKey(activeTabProvider, inputKey);
    const updated = getAISettings();
    setSettings(updated);
    setJustSaved(true);
    setTimeout(() => setJustSaved(false), 2000);
    if (onSettingsChanged) onSettingsChanged(updated);
  };

  const handleRemoveKey = () => {
    clearKey(activeTabProvider);
    setInputKey('');
    setTestingStatus('untested');
    setValidationMessage(null);
    const updated = getAISettings();
    setSettings(updated);
    if (onSettingsChanged) onSettingsChanged(updated);
  };

  const handleTestConnection = async () => {
    if (!inputKey.trim()) {
      setTestingStatus('invalid');
      setValidationMessage('Please enter an API key to test.');
      return;
    }

    setTestingStatus('validating');
    setValidationMessage(null);

    const result = await validateApiKey(
      activeTabProvider,
      inputKey,
      customProxyUrl || settings.customBaseUrl
    );

    if (result.valid) {
      setTestingStatus('valid');
      setValidationMessage(result.message);
    } else {
      setTestingStatus('invalid');
      setValidationMessage(result.message);
    }
  };

  const handleSaveProxy = () => {
    setCustomBaseUrl(customProxyUrl);
    const updated = getAISettings();
    setSettings(updated);
    if (onSettingsChanged) onSettingsChanged(updated);
  };

  if (!isOpen) return null;

  const currentProviderConfig = AI_PROVIDERS[activeTabProvider];
  const isKeySaved = Boolean(settings.keys[activeTabProvider]);
  const isTabActiveProvider = settings.activeProvider === activeTabProvider;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-slate-900/65 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="relative w-full max-w-2xl max-h-[90vh] flex flex-col rounded-3xl bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-100 shadow-2xl border border-slate-200 dark:border-slate-800 overflow-hidden">
        {/* 1. Modal Header */}
        <div className="flex items-start justify-between p-5 sm:p-6 border-b border-slate-100 dark:border-slate-800/80 bg-slate-50/60 dark:bg-slate-900/50">
          <div className="space-y-1">
            <div className="flex items-center gap-2.5">
              <div className="h-9 w-9 rounded-xl bg-gradient-to-tr from-indigo-600 to-purple-600 flex items-center justify-center text-white shadow-sm">
                <Sliders className="w-5 h-5" />
              </div>
              <div>
                <h2 className="text-lg font-bold text-slate-900 dark:text-white flex items-center gap-2">
                  AI Providers & API Key Vault
                </h2>
                <p className="text-xs text-slate-500 dark:text-slate-400 font-medium">
                  Configure Google Gemini, OpenAI, Claude, OpenRouter, Groq
                </p>
              </div>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <div className="hidden sm:flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800/60">
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>100% Client-Side Vault</span>
            </div>
            <button
              onClick={onClose}
              className="p-2 rounded-xl text-slate-400 hover:text-slate-700 hover:bg-slate-200/60 dark:hover:text-slate-200 dark:hover:bg-slate-800 transition-colors"
              aria-label="Close Modal"
            >
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Scrollable Body */}
        <div className="flex-1 overflow-y-auto p-5 sm:p-6 space-y-6">
          {/* 2. Active Provider Selector Cards */}
          <div>
            <label className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2.5 block">
              Select AI Engine / Active Provider
            </label>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
              {(Object.keys(AI_PROVIDERS) as AIProviderId[]).map((pid) => {
                const provider = AI_PROVIDERS[pid];
                const isSelected = activeTabProvider === pid;
                const isActiveEngine = settings.activeProvider === pid;
                const hasKey = Boolean(settings.keys[pid]);

                return (
                  <button
                    key={pid}
                    type="button"
                    onClick={() => handleSelectTab(pid)}
                    className={`relative p-3 rounded-2xl text-left border transition-all flex flex-col justify-between ${
                      isSelected
                        ? 'border-indigo-600 dark:border-indigo-400 bg-indigo-50/40 dark:bg-indigo-950/20 ring-2 ring-indigo-500/20'
                        : 'border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900/60 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div className="flex items-start justify-between w-full">
                      <div className="flex items-center gap-1.5">
                        {pid === 'gemini' && <Sparkles className="w-4 h-4 text-indigo-600 dark:text-indigo-400" />}
                        {pid === 'openai' && <Bot className="w-4 h-4 text-emerald-600 dark:text-emerald-400" />}
                        {pid === 'anthropic' && <Cpu className="w-4 h-4 text-amber-600 dark:text-amber-400" />}
                        {pid === 'openrouter' && <Server className="w-4 h-4 text-blue-600 dark:text-blue-400" />}
                        {pid === 'groq' && <Zap className="w-4 h-4 text-rose-600 dark:text-rose-400" />}
                        <span className="text-xs font-bold text-slate-900 dark:text-white">
                          {provider.name}
                        </span>
                      </div>

                      {hasKey ? (
                        <span className="h-2 w-2 rounded-full bg-emerald-500" title="API Key Configured" />
                      ) : (
                        <span className="h-2 w-2 rounded-full bg-slate-300 dark:bg-slate-700" title="Key Not Configured" />
                      )}
                    </div>

                    <div className="mt-2 flex items-center justify-between">
                      <span className="text-[10px] text-slate-500 dark:text-slate-400">
                        {provider.defaultModel.split(':')[0]}
                      </span>

                      {isActiveEngine && (
                        <span className="px-1.5 py-0.5 rounded-md text-[9px] font-bold bg-indigo-600 text-white">
                          ACTIVE
                        </span>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* 3. Provider Configuration Card */}
          <div className="p-5 rounded-2xl bg-slate-50 dark:bg-slate-900/80 border border-slate-200/90 dark:border-slate-800 space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-200/80 dark:border-slate-800 pb-3">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-base font-bold text-slate-900 dark:text-white">
                    {currentProviderConfig.name}
                  </h3>
                  <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${currentProviderConfig.colorClass.badge}`}>
                    {currentProviderConfig.badge}
                  </span>
                </div>
                <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                  {currentProviderConfig.tagline}
                </p>
              </div>

              {/* Set as Active Engine Button */}
              <div>
                {isTabActiveProvider ? (
                  <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-indigo-100 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300 text-xs font-bold border border-indigo-200 dark:border-indigo-800">
                    <CheckCircle2 className="w-3.5 h-3.5 text-indigo-600 dark:text-indigo-400" />
                    Default Engine
                  </span>
                ) : (
                  <button
                    type="button"
                    onClick={() => handleSetActive(activeTabProvider)}
                    className="px-3 py-1.5 rounded-xl bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-200 border border-slate-300 dark:border-slate-700 hover:border-indigo-500 text-xs font-semibold shadow-xs transition-colors"
                  >
                    Set as Active Engine
                  </button>
                )}
              </div>
            </div>

            {/* Model Selector */}
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 flex items-center justify-between">
                <span>Selected Model</span>
                {currentProviderConfig.supportsAudioDirectly && (
                  <span className="text-[11px] text-indigo-600 dark:text-indigo-400 font-medium">
                    ⚡ Supports Direct Audio Multimodal
                  </span>
                )}
              </label>
              <div className="relative">
                <select
                  value={settings.selectedModel[activeTabProvider] || currentProviderConfig.defaultModel}
                  onChange={(e) => handleModelChange(e.target.value)}
                  className="w-full appearance-none px-3.5 py-2.5 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-xs sm:text-sm font-medium focus:outline-hidden focus:ring-2 focus:ring-indigo-500 pr-10"
                >
                  {currentProviderConfig.supportedModels.map((m) => (
                    <option key={m} value={m}>
                      {m}
                    </option>
                  ))}
                </select>
                <ChevronDown className="w-4 h-4 text-slate-400 absolute right-3 top-3 pointer-events-none" />
              </div>
            </div>

            {/* API Key Input */}
            <div className="space-y-1.5">
              <div className="flex items-center justify-between">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
                  <Key className="w-3.5 h-3.5 text-slate-400" />
                  <span>API Key</span>
                </label>
                <a
                  href={currentProviderConfig.docsUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-xs text-indigo-600 dark:text-indigo-400 hover:underline flex items-center gap-1 font-medium"
                >
                  <span>Get API key</span>
                  <ExternalLink className="w-3 h-3" />
                </a>
              </div>

              <div className="relative flex items-center">
                <input
                  type={showKeyPlaintext ? 'text' : 'password'}
                  placeholder={currentProviderConfig.placeholder}
                  value={inputKey}
                  onChange={(e) => {
                    setInputKey(e.target.value);
                    setTestingStatus('untested');
                    setValidationMessage(null);
                  }}
                  className="w-full px-3.5 py-2.5 pr-10 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-xs sm:text-sm font-mono focus:outline-hidden focus:ring-2 focus:ring-indigo-500"
                />
                <button
                  type="button"
                  onClick={() => setShowKeyPlaintext(!showKeyPlaintext)}
                  className="absolute right-3 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
                  title={showKeyPlaintext ? 'Hide key' : 'Show key'}
                >
                  {showKeyPlaintext ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>

              {/* Status and Feedback */}
              {validationMessage && (
                <div
                  className={`p-2.5 rounded-xl text-xs flex items-start gap-2 ${
                    testingStatus === 'valid'
                      ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800'
                      : 'bg-red-50 text-red-700 dark:bg-red-950/40 dark:text-red-300 border border-red-200 dark:border-red-800'
                  }`}
                >
                  {testingStatus === 'valid' ? (
                    <CheckCircle2 className="w-4 h-4 flex-shrink-0 mt-0.5" />
                  ) : (
                    <AlertCircle className="w-4 h-4 flex-shrink-0 mt-0.5" />
                  )}
                  <span className="flex-1 font-medium">{validationMessage}</span>
                </div>
              )}
            </div>

            {/* Action Buttons for this Provider */}
            <div className="flex flex-wrap items-center justify-between gap-2 pt-2">
              <button
                type="button"
                onClick={handleTestConnection}
                disabled={testingStatus === 'validating'}
                className="flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-200 border border-slate-300 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-750 transition-colors shadow-xs disabled:opacity-50"
              >
                {testingStatus === 'validating' ? (
                  <>
                    <Loader2 className="w-3.5 h-3.5 animate-spin text-indigo-600" />
                    <span>Testing...</span>
                  </>
                ) : (
                  <>
                    <Zap className="w-3.5 h-3.5 text-amber-500" />
                    <span>Test Connection</span>
                  </>
                )}
              </button>

              <div className="flex items-center gap-2">
                {isKeySaved && (
                  <button
                    type="button"
                    onClick={handleRemoveKey}
                    className="flex items-center gap-1 px-3 py-2 rounded-xl text-xs font-medium text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40 border border-transparent transition-colors"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>Remove</span>
                  </button>
                )}

                <button
                  type="button"
                  onClick={handleSaveKey}
                  className="flex items-center gap-1.5 px-4 py-2 rounded-xl text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white shadow-xs transition-colors"
                >
                  {justSaved ? (
                    <>
                      <Check className="w-3.5 h-3.5" />
                      <span>Saved!</span>
                    </>
                  ) : (
                    <>
                      <Save className="w-3.5 h-3.5" />
                      <span>Save Key</span>
                    </>
                  )}
                </button>
              </div>
            </div>
          </div>

          {/* 4. Advanced / Custom Proxy Configuration Accordion */}
          <div className="border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden">
            <button
              type="button"
              onClick={() => setShowAdvanced(!showAdvanced)}
              className="w-full px-4 py-3 bg-slate-50/60 dark:bg-slate-900/40 flex items-center justify-between text-xs font-bold text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800/60 transition-colors"
            >
              <div className="flex items-center gap-2">
                <Server className="w-4 h-4 text-slate-400" />
                <span>Custom Proxy / Enterprise Base URL (Optional)</span>
              </div>
              <ChevronDown className={`w-4 h-4 transition-transform ${showAdvanced ? 'rotate-180' : ''}`} />
            </button>

            {showAdvanced && (
              <div className="p-4 space-y-3 bg-white dark:bg-slate-900 border-t border-slate-200 dark:border-slate-800">
                <p className="text-xs text-slate-500">
                  Override standard API endpoints for OpenAI-compatible proxies, Ollama, LiteLLM, or corporate gateways.
                </p>
                <div className="flex gap-2">
                  <input
                    type="url"
                    placeholder="https://my-proxy.internal.lab/v1"
                    value={customProxyUrl}
                    onChange={(e) => setCustomProxyUrl(e.target.value)}
                    className="flex-1 px-3.5 py-2 rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-xs font-mono focus:outline-hidden focus:ring-2 focus:ring-indigo-500"
                  />
                  <button
                    type="button"
                    onClick={handleSaveProxy}
                    className="px-3.5 py-2 rounded-xl bg-slate-800 text-white dark:bg-slate-700 text-xs font-semibold hover:bg-slate-700 transition-colors"
                  >
                    Save URL
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* 5. Security Notice Banner */}
          <div className="p-4 rounded-2xl bg-indigo-50/50 dark:bg-indigo-950/20 border border-indigo-100 dark:border-indigo-900/40 flex items-start gap-3">
            <ShieldCheck className="w-5 h-5 text-indigo-600 dark:text-indigo-400 flex-shrink-0 mt-0.5" />
            <div className="text-xs text-slate-600 dark:text-slate-300 space-y-1">
              <p className="font-semibold text-slate-900 dark:text-white">
                Zero-Knowledge Local Storage
              </p>
              <p>
                Your API keys are stored only in your local browser storage (<code className="font-mono text-[11px] bg-indigo-100 dark:bg-indigo-900/60 px-1 py-0.5 rounded">localStorage</code>). LabCalc Pro does not host or forward your keys to any intermediary servers.
              </p>
            </div>
          </div>
        </div>

        {/* Modal Footer */}
        <div className="p-4 sm:p-5 border-t border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-900/50 flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs text-slate-500">
            <span>Active:</span>
            <span className="font-bold text-slate-800 dark:text-slate-200">
              {AI_PROVIDERS[settings.activeProvider].name}
            </span>
            <span>({settings.selectedModel[settings.activeProvider]})</span>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="px-5 py-2 rounded-xl text-xs font-semibold bg-slate-900 dark:bg-white text-white dark:text-slate-900 hover:opacity-90 transition-opacity"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};

export default AiSettingsModal;
