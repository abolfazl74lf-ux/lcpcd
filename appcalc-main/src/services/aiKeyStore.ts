/**
 * Secure Local Storage & API Key Vault Service
 * LabCalc Pro
 *
 * All keys remain strictly client-side in the user's browser localStorage.
 * No intermediary servers or logging proxies are contacted.
 */

import {
  AIProviderId,
  AIUserSettings,
  AI_PROVIDERS,
  KeyValidationResult
} from '../types/aiConfig';

declare const process: any;

const STORAGE_KEY = 'labcalc_ai_settings';

const DEFAULT_SETTINGS: AIUserSettings = {
  activeProvider: 'gemini',
  selectedModel: {
    gemini: AI_PROVIDERS.gemini.defaultModel,
    openai: AI_PROVIDERS.openai.defaultModel,
    anthropic: AI_PROVIDERS.anthropic.defaultModel,
    openrouter: AI_PROVIDERS.openrouter.defaultModel,
    groq: AI_PROVIDERS.groq.defaultModel
  },
  keys: {}
};

/**
 * Retrieves the AI settings from localStorage with fallback to environment variables
 */
export function getAISettings(): AIUserSettings {
  if (typeof window === 'undefined' || !window.localStorage) {
    return DEFAULT_SETTINGS;
  }

  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    let settings: AIUserSettings = raw ? JSON.parse(raw) : { ...DEFAULT_SETTINGS };

    // Ensure selectedModel has defaults for all providers
    settings.selectedModel = {
      ...DEFAULT_SETTINGS.selectedModel,
      ...(settings.selectedModel || {})
    };

    // Ensure keys object exists
    settings.keys = settings.keys || {};

    // Backward compatibility: check legacy gemini_api_key in localStorage
    if (!settings.keys.gemini) {
      const legacyGeminiKey = window.localStorage.getItem('gemini_api_key') || window.localStorage.getItem('GEMINI_API_KEY');
      if (legacyGeminiKey && legacyGeminiKey.trim()) {
        settings.keys.gemini = legacyGeminiKey.trim();
      }
    }

    // Check process.env fallbacks if available
    if (typeof process !== 'undefined' && process.env) {
      if (!settings.keys.gemini && process.env.GEMINI_API_KEY) {
        settings.keys.gemini = process.env.GEMINI_API_KEY;
      }
      if (!settings.keys.openai && process.env.OPENAI_API_KEY) {
        settings.keys.openai = process.env.OPENAI_API_KEY;
      }
      if (!settings.keys.anthropic && process.env.ANTHROPIC_API_KEY) {
        settings.keys.anthropic = process.env.ANTHROPIC_API_KEY;
      }
      if (!settings.keys.openrouter && process.env.OPENROUTER_API_KEY) {
        settings.keys.openrouter = process.env.OPENROUTER_API_KEY;
      }
      if (!settings.keys.groq && process.env.GROQ_API_KEY) {
        settings.keys.groq = process.env.GROQ_API_KEY;
      }
    }

    return settings;
  } catch (err) {
    console.error('Failed to parse AI settings from localStorage:', err);
    return DEFAULT_SETTINGS;
  }
}

/**
 * Persists the AI settings object to localStorage
 */
export function saveAISettings(settings: AIUserSettings): void {
  if (typeof window === 'undefined' || !window.localStorage) return;

  try {
    const updated = {
      ...settings,
      lastUpdated: Date.now()
    };
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));

    // Also sync gemini key to legacy storage for backward compatibility
    if (settings.keys.gemini) {
      window.localStorage.setItem('gemini_api_key', settings.keys.gemini);
    } else {
      window.localStorage.removeItem('gemini_api_key');
    }
  } catch (err) {
    console.error('Failed to save AI settings to localStorage:', err);
  }
}

/**
 * Updates or sets an API key for a given provider
 */
export function saveApiKey(provider: AIProviderId, key: string): void {
  const current = getAISettings();
  const cleaned = key.trim();
  if (cleaned) {
    current.keys[provider] = cleaned;
  } else {
    delete current.keys[provider];
  }
  saveAISettings(current);
}

/**
 * Updates selected model for a given provider
 */
export function saveModel(provider: AIProviderId, model: string): void {
  const current = getAISettings();
  current.selectedModel[provider] = model;
  saveAISettings(current);
}

/**
 * Sets the active AI provider
 */
export function setActiveProvider(provider: AIProviderId): void {
  const current = getAISettings();
  current.activeProvider = provider;
  saveAISettings(current);
}

/**
 * Clears the stored key for a provider
 */
export function clearKey(provider: AIProviderId): void {
  const current = getAISettings();
  delete current.keys[provider];
  saveAISettings(current);
}

/**
 * Updates optional custom base URL (e.g. self-hosted Ollama, enterprise proxy)
 */
export function setCustomBaseUrl(url?: string): void {
  const current = getAISettings();
  current.customBaseUrl = url?.trim() || undefined;
  saveAISettings(current);
}

/**
 * Returns the currently active provider, its configured key, and chosen model
 */
export function getActiveKey(): {
  provider: AIProviderId;
  key: string | null;
  model: string;
  config: typeof AI_PROVIDERS[AIProviderId];
} {
  const settings = getAISettings();
  const provider = settings.activeProvider;
  const config = AI_PROVIDERS[provider];
  const key = settings.keys[provider] || null;
  const model = settings.selectedModel[provider] || config.defaultModel;

  return { provider, key, model, config };
}

/**
 * Exports settings as JSON (optionally masking sensitive key material)
 */
export function exportSettings(masked: boolean = true): string {
  const settings = getAISettings();
  if (!masked) {
    return JSON.stringify(settings, null, 2);
  }

  const maskedKeys: Record<string, string> = {};
  for (const [p, k] of Object.entries(settings.keys)) {
    if (k) {
      maskedKeys[p] = k.length > 8 ? `${k.slice(0, 4)}...${k.slice(-4)}` : '••••••••';
    }
  }

  return JSON.stringify(
    {
      ...settings,
      keys: maskedKeys
    },
    null,
    2
  );
}

/**
 * Asynchronously validates an API key by making a lightweight ping to the official endpoint
 */
export async function validateApiKey(
  provider: AIProviderId,
  key: string,
  customBaseUrl?: string
): Promise<KeyValidationResult> {
  const testedAt = Date.now();
  const trimmedKey = key.trim();

  if (!trimmedKey) {
    return {
      valid: false,
      message: 'Key is empty. Please enter an API key.',
      testedAt
    };
  }

  try {
    switch (provider) {
      case 'gemini': {
        const url = `https://generativelanguage.googleapis.com/v1beta/models?key=${encodeURIComponent(trimmedKey)}`;
        const res = await fetch(url, { method: 'GET' });
        if (res.ok) {
          return { valid: true, message: 'Google Gemini key verified successfully.', testedAt };
        }
        const data = await res.json().catch(() => ({}));
        const err = data.error?.message || `HTTP ${res.status}`;
        return { valid: false, message: `Gemini verification failed: ${err}`, testedAt };
      }

      case 'openai': {
        const base = customBaseUrl || 'https://api.openai.com/v1';
        const res = await fetch(`${base}/models`, {
          method: 'GET',
          headers: {
            Authorization: `Bearer ${trimmedKey}`
          }
        });
        if (res.ok) {
          return { valid: true, message: 'OpenAI API key verified successfully.', testedAt };
        }
        const data = await res.json().catch(() => ({}));
        const err = data.error?.message || `HTTP ${res.status}`;
        return { valid: false, message: `OpenAI verification failed: ${err}`, testedAt };
      }

      case 'openrouter': {
        const res = await fetch('https://openrouter.ai/api/v1/auth/key', {
          method: 'GET',
          headers: {
            Authorization: `Bearer ${trimmedKey}`
          }
        });
        if (res.ok) {
          return { valid: true, message: 'OpenRouter API key verified successfully.', testedAt };
        }
        return { valid: false, message: `OpenRouter returned HTTP ${res.status}`, testedAt };
      }

      case 'groq': {
        const res = await fetch('https://api.groq.com/openai/v1/models', {
          method: 'GET',
          headers: {
            Authorization: `Bearer ${trimmedKey}`
          }
        });
        if (res.ok) {
          return { valid: true, message: 'Groq API key verified successfully.', testedAt };
        }
        const data = await res.json().catch(() => ({}));
        const err = data.error?.message || `HTTP ${res.status}`;
        return { valid: false, message: `Groq verification failed: ${err}`, testedAt };
      }

      case 'anthropic': {
        // Direct browser calls to Anthropic API are blocked by CORS policy unless proxy is used
        if (customBaseUrl) {
          const res = await fetch(`${customBaseUrl}/v1/models`, {
            headers: { 'x-api-key': trimmedKey }
          });
          if (res.ok) {
            return { valid: true, message: 'Anthropic proxy connection verified.', testedAt };
          }
        }
        // Format check if no proxy configured
        if (trimmedKey.startsWith('sk-ant-') && trimmedKey.length > 30) {
          return {
            valid: true,
            message: 'Anthropic key format valid (Direct browser CORS proxy optional).',
            testedAt
          };
        }
        return {
          valid: false,
          message: 'Key format does not appear to match standard Anthropic format (starts with sk-ant-).',
          testedAt
        };
      }

      default:
        return { valid: false, message: 'Unknown provider', testedAt };
    }
  } catch (networkErr: unknown) {
    const msg = networkErr instanceof Error ? networkErr.message : 'Network error';
    return {
      valid: false,
      message: `Verification error: ${msg}. Check network or CORS proxy.`,
      testedAt
    };
  }
}
