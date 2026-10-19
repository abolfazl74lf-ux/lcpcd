/**
 * Multi-Provider AI Configuration & Key Vault Types
 * LabCalc Pro
 */

export type AIProviderId = 'gemini' | 'openai' | 'anthropic' | 'openrouter' | 'groq';

export interface AIProviderConfig {
  id: AIProviderId;
  name: string;
  badge: string;
  tagline: string;
  defaultModel: string;
  supportedModels: string[];
  docsUrl: string;
  keyPrefix?: string;
  placeholder: string;
  supportsAudioDirectly: boolean; // e.g. Gemini supports raw audio inlineData; others require speech-to-text
  colorClass: {
    badge: string;
    border: string;
    ring: string;
    bg: string;
  };
}

export interface StoredAPIKeys {
  gemini?: string;
  openai?: string;
  anthropic?: string;
  openrouter?: string;
  groq?: string;
}

export interface AIUserSettings {
  activeProvider: AIProviderId;
  selectedModel: Record<AIProviderId, string>;
  keys: StoredAPIKeys;
  customBaseUrl?: string; // Optional custom proxy / enterprise gateway
  lastUpdated?: number;
}

export type KeyValidationStatus = 'untested' | 'validating' | 'valid' | 'invalid';

export interface KeyValidationResult {
  valid: boolean;
  message: string;
  testedAt: number;
}

export const AI_PROVIDERS: Record<AIProviderId, AIProviderConfig> = {
  gemini: {
    id: 'gemini',
    name: 'Google Gemini',
    badge: 'Recommended',
    tagline: 'Direct raw audio multimodal extraction & high-speed reasoning',
    defaultModel: 'gemini-1.5-flash',
    supportedModels: [
      'gemini-1.5-flash',
      'gemini-1.5-pro',
      'gemini-2.0-flash-exp'
    ],
    docsUrl: 'https://aistudio.google.com/app/apikey',
    keyPrefix: 'AIza',
    placeholder: 'AIzaSy...',
    supportsAudioDirectly: true,
    colorClass: {
      badge: 'bg-indigo-100 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300 border-indigo-200 dark:border-indigo-800',
      border: 'border-indigo-500/50',
      ring: 'ring-indigo-500',
      bg: 'from-indigo-600 to-purple-600'
    }
  },
  openai: {
    id: 'openai',
    name: 'OpenAI GPT',
    badge: 'Industry Standard',
    tagline: 'High-accuracy structured outputs & laboratory reasoning',
    defaultModel: 'gpt-4o-mini',
    supportedModels: [
      'gpt-4o-mini',
      'gpt-4o',
      'gpt-4-turbo'
    ],
    docsUrl: 'https://platform.openai.com/api-keys',
    keyPrefix: 'sk-',
    placeholder: 'sk-proj-...',
    supportsAudioDirectly: false,
    colorClass: {
      badge: 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800',
      border: 'border-emerald-500/50',
      ring: 'ring-emerald-500',
      bg: 'from-emerald-600 to-teal-600'
    }
  },
  anthropic: {
    id: 'anthropic',
    name: 'Anthropic Claude',
    badge: 'High Precision',
    tagline: 'Rigorous chemical reaction analysis & scientific synthesis',
    defaultModel: 'claude-3-5-sonnet-latest',
    supportedModels: [
      'claude-3-5-sonnet-latest',
      'claude-3-5-haiku-latest',
      'claude-3-opus-latest'
    ],
    docsUrl: 'https://console.anthropic.com/settings/keys',
    keyPrefix: 'sk-ant-',
    placeholder: 'sk-ant-api03-...',
    supportsAudioDirectly: false,
    colorClass: {
      badge: 'bg-amber-100 text-amber-700 dark:bg-amber-950 dark:text-amber-300 border-amber-200 dark:border-amber-800',
      border: 'border-amber-500/50',
      ring: 'ring-amber-500',
      bg: 'from-amber-600 to-orange-600'
    }
  },
  openrouter: {
    id: 'openrouter',
    name: 'OpenRouter',
    badge: 'Multi-Model Router',
    tagline: 'Unified API routing across 100+ open-source and proprietary models',
    defaultModel: 'google/gemini-2.0-flash-exp:free',
    supportedModels: [
      'google/gemini-2.0-flash-exp:free',
      'anthropic/claude-3.5-sonnet',
      'meta-llama/llama-3.3-70b-instruct',
      'deepseek/deepseek-chat'
    ],
    docsUrl: 'https://openrouter.ai/keys',
    keyPrefix: 'sk-or-',
    placeholder: 'sk-or-v1-...',
    supportsAudioDirectly: false,
    colorClass: {
      badge: 'bg-blue-100 text-blue-700 dark:bg-blue-950 dark:text-blue-300 border-blue-200 dark:border-blue-800',
      border: 'border-blue-500/50',
      ring: 'ring-blue-500',
      bg: 'from-blue-600 to-cyan-600'
    }
  },
  groq: {
    id: 'groq',
    name: 'Groq Cloud',
    badge: 'Ultra Fast (LPU)',
    tagline: 'Sub-second inference speed for rapid stoichiometry & balance checks',
    defaultModel: 'llama-3.3-70b-versatile',
    supportedModels: [
      'llama-3.3-70b-versatile',
      'mixtral-8x7b-32768',
      'gemma2-9b-it'
    ],
    docsUrl: 'https://console.groq.com/keys',
    keyPrefix: 'gsk_',
    placeholder: 'gsk_...',
    supportsAudioDirectly: false,
    colorClass: {
      badge: 'bg-rose-100 text-rose-700 dark:bg-rose-950 dark:text-rose-300 border-rose-200 dark:border-rose-800',
      border: 'border-rose-500/50',
      ring: 'ring-rose-500',
      bg: 'from-rose-600 to-pink-600'
    }
  }
};
