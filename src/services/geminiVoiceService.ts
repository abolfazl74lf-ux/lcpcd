/**
 * Gemini Voice Service for LabCalc Pro
 * Direct Chemistry Calculation & Protocol Engine using Gemini Function Calling
 */

import {
  CopilotActionResult,
  ChemicalCalculationResult,
  CreateLabNotePayload,
  LabNoteCategory
} from '../types/voiceCopilot';
import { getAISettings } from './aiKeyStore';
import { blobToCleanBase64, detectSafeMimeType } from '../utils/audioUtils';

declare const process: any;

export interface DispatchVoiceAudioOptions {
  audioBlob?: Blob;
  base64Audio?: string;
  mimeType?: string;
  apiKey?: string;
  modelName?: string;
}

const DEFAULT_MODEL = 'gemini-1.5-flash';
const API_BASE_URL = 'https://generativelanguage.googleapis.com/v1beta/models';

/**
 * Resolves the active Gemini API key from parameters, settings vault, environment, or localStorage
 */
export function getActiveGeminiApiKey(customKey?: string): string {
  if (customKey && customKey.trim().length > 0) {
    return customKey.trim();
  }

  // Check centralized AI settings vault
  const aiSettings = getAISettings();
  if (aiSettings.keys.gemini && aiSettings.keys.gemini.trim().length > 0) {
    return aiSettings.keys.gemini.trim();
  }

  // Check window / local storage
  if (typeof window !== 'undefined' && window.localStorage) {
    const stored =
      window.localStorage.getItem('gemini_api_key') ||
      window.localStorage.getItem('GEMINI_API_KEY');
    if (stored && stored.trim().length > 0) {
      return stored.trim();
    }
  }

  // Check Node / Vite / Webpack environment
  if (typeof process !== 'undefined' && process.env) {
    const envKey =
      process.env.GEMINI_API_KEY ||
      process.env.REACT_APP_GEMINI_API_KEY ||
      process.env.VITE_GEMINI_API_KEY;
    if (envKey && envKey.trim().length > 0) {
      return envKey.trim();
    }
  }

  return '';
}

/**
 * Function Declarations for Direct Chemistry Calculations & Lab Notes
 */
export const VOICE_TOOLS_DECLARATIONS = [
  {
    name: 'displayChemicalCalculation',
    description:
      'Calculates chemical quantities directly and generates an actionable laboratory preparation protocol.',
    parameters: {
      type: 'OBJECT',
      properties: {
        title: {
          type: 'STRING',
          description:
            "e.g., 'Preparation of 0.05 M Acetate Buffer (pH 4.75)' or 'Titration Equivalence Point Calculation'"
        },
        category: {
          type: 'STRING',
          enum: [
            'buffer',
            'solution_prep',
            'titration',
            'stoichiometry',
            'dilution',
            'general_chem'
          ]
        },
        reagentsNeeded: {
          type: 'ARRAY',
          items: {
            type: 'OBJECT',
            properties: {
              reagentName: {
                type: 'STRING',
                description: "e.g., 'Sodium Acetate Trihydrate', 'Glacial Acetic Acid'"
              },
              amount: { type: 'NUMBER' },
              unit: { type: 'STRING', description: 'g, mg, mL, L' },
              notes: {
                type: 'STRING',
                description: "e.g., 'MW: 136.08 g/mol' or 'Purity: 99.5%, Density: 1.05 g/mL'"
              }
            },
            required: ['reagentName', 'amount', 'unit']
          }
        },
        stepByStepProcedure: {
          type: 'ARRAY',
          items: { type: 'STRING' },
          description: 'Step-by-step practical instructions to prepare the solution in the lab.'
        },
        formulasAndCalculations: {
          type: 'ARRAY',
          items: { type: 'STRING' },
          description: 'LaTeX or text math formulas explaining how the values were derived.'
        },
        safetyAlert: {
          type: 'STRING',
          description: "Crucial lab safety warning (e.g., 'Add acid to water, wear nitrile gloves')."
        },
        relatedAppRoute: {
          type: 'STRING',
          description:
            "Optional internal route (e.g., '/solutions/buffer') if user wants to inspect manual tools."
        }
      },
      required: ['title', 'category', 'reagentsNeeded', 'stepByStepProcedure']
    }
  },
  {
    name: 'createLabNote',
    description: 'Saves lab observations, experimental data, or thoughts into the notebook.',
    parameters: {
      type: 'OBJECT',
      properties: {
        title: { type: 'STRING' },
        content: { type: 'STRING' },
        category: { type: 'STRING', enum: ['observation', 'protocol', 'alert'] }
      },
      required: ['title', 'content']
    }
  }
];

export const GEMINI_LAB_TOOLS = [
  {
    functionDeclarations: VOICE_TOOLS_DECLARATIONS
  }
];

export const GUIDING_PROMPT = `You are the Senior Lab Consultant and Chemistry Engine inside LabCalc Pro.
Listen to the user's voice command (Persian, English, or mixed lab terminology).
- If the user asks for a chemical calculation (buffer preparation, solution recipe, stoichiometry, dilution, normality, etc.):
  DO NOT ask the user to navigate or fill forms.
  SOLVE IT DIRECTLY with high chemical precision:
  1. For Buffers: Use Henderson-Hasselbalch equation (pH = pKa + log([A-]/[HA])). Use standard pKa values (Acetate ~4.76, Phosphate pKa2 ~7.2, Tris ~8.06). Calculate exact masses and volumes for the given concentration and total volume.
  2. For Solutions: Calculate grams using Molarity * Volume * Molar Mass. If liquid reagent, convert to mL using density and assay percentage.
  3. Formulate clear, concise steps in the response language (Persian if user spoke Persian).
  Always execute the 'displayChemicalCalculation' function call.
- If the user is dictating observations or raw notes, execute 'createLabNote'.`;

/**
 * Sends an audio Blob or pre-encoded base64 payload to the Gemini API using multimodal inlineData and Function Calling.
 */
export async function dispatchVoiceAudioToGemini(
  optionsOrBlob: DispatchVoiceAudioOptions | Blob,
  optionalApiKey?: string
): Promise<CopilotActionResult> {
  let audioBlob: Blob | undefined;
  let base64Audio: string | undefined;
  let mimeType: string | undefined;
  let customKey: string | undefined = optionalApiKey;
  let modelName: string | undefined;

  if (optionsOrBlob instanceof Blob) {
    audioBlob = optionsOrBlob;
  } else {
    audioBlob = optionsOrBlob.audioBlob;
    base64Audio = optionsOrBlob.base64Audio;
    mimeType = optionsOrBlob.mimeType;
    customKey = optionsOrBlob.apiKey || optionalApiKey;
    modelName = optionsOrBlob.modelName;
  }

  // Determine active model from settings if not specified
  const aiSettings = getAISettings();
  const activeModel = modelName || aiSettings.selectedModel?.gemini || DEFAULT_MODEL;

  // Resolve API Key
  const apiKey = getActiveGeminiApiKey(customKey);
  if (!apiKey) {
    throw new Error(
      'Gemini API Key is missing. Please configure your key in the AI Key Vault or Secrets panel.'
    );
  }

  // Ensure clean Base64 data & safe MIME type
  let cleanBase64 = base64Audio || '';
  let cleanMime = mimeType || 'audio/webm';

  if (audioBlob) {
    cleanMime = detectSafeMimeType(audioBlob);
    cleanBase64 = await blobToCleanBase64(audioBlob);
  } else if (cleanBase64) {
    if (cleanBase64.includes(',')) {
      cleanBase64 = cleanBase64.split(',')[1];
    }
    cleanBase64 = cleanBase64.trim();
  }

  if (!cleanBase64 || cleanBase64.length === 0) {
    throw new Error('No audio data captured. Please hold the record button and speak clearly into your microphone.');
  }

  const requestUrl = `${API_BASE_URL}/${activeModel}:generateContent?key=${encodeURIComponent(apiKey)}`;

  // Construct Multimodal Payload
  const requestBody = {
    contents: [
      {
        role: 'user',
        parts: [
          {
            inlineData: {
              mimeType: cleanMime,
              data: cleanBase64
            }
          },
          {
            text: GUIDING_PROMPT
          }
        ]
      }
    ],
    tools: GEMINI_LAB_TOOLS,
    toolConfig: {
      functionCallingConfig: {
        mode: 'AUTO'
      }
    }
  };

  let response: Response;
  try {
    response = await fetch(requestUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(requestBody)
    });
  } catch (netErr: unknown) {
    const msg = netErr instanceof Error ? netErr.message : 'Network failure';
    throw new Error(`Failed to connect to Gemini API: ${msg}`);
  }

  if (!response.ok) {
    const errorText = await response.text();
    let parsedMessage = errorText;
    try {
      const errJson = JSON.parse(errorText);
      if (errJson.error && errJson.error.message) {
        parsedMessage = errJson.error.message;
      }
    } catch {
      // Keep raw message
    }

    if (response.status === 429) {
      throw new Error('Gemini API rate limit or quota exceeded (HTTP 429). Please wait before trying again.');
    }
    if (response.status === 400 && parsedMessage.includes('API_KEY_INVALID')) {
      throw new Error('Invalid Gemini API Key provided. Please verify your credentials in the AI Key Vault.');
    }
    throw new Error(`Gemini API Error (${response.status}): ${parsedMessage}`);
  }

  const data = await response.json();
  const candidate = data.candidates?.[0];

  if (!candidate || !candidate.content || !candidate.content.parts) {
    throw new Error('No intelligible response received from Gemini for this audio.');
  }

  const parts = candidate.content.parts;
  let functionCallPart: { functionCall: { name: string; args: Record<string, unknown> } } | null = null;
  let textPart: string = '';

  for (const p of parts) {
    if (p.functionCall) {
      functionCallPart = p;
      break;
    }
    if (p.text) {
      textPart += p.text;
    }
  }

  const timestamp = Date.now();

  // 1. Direct Chemistry Calculation Protocol: displayChemicalCalculation
  if (
    functionCallPart &&
    functionCallPart.functionCall.name === 'displayChemicalCalculation'
  ) {
    const args = functionCallPart.functionCall.args as unknown as ChemicalCalculationResult;
    return {
      actionType: 'displayChemicalCalculation',
      displayChemicalCalculation: {
        title: String(args.title || 'Chemical Preparation Protocol'),
        category: String(args.category || 'general_chem'),
        reagentsNeeded: Array.isArray(args.reagentsNeeded) ? args.reagentsNeeded : [],
        stepByStepProcedure: Array.isArray(args.stepByStepProcedure)
          ? args.stepByStepProcedure
          : [],
        formulasAndCalculations: Array.isArray(args.formulasAndCalculations)
          ? args.formulasAndCalculations
          : [],
        safetyAlert: args.safetyAlert ? String(args.safetyAlert) : undefined,
        relatedAppRoute: args.relatedAppRoute ? String(args.relatedAppRoute) : undefined
      },
      rawResponseText: textPart,
      timestamp,
      executionStatus: 'success',
      executionMessage: `Calculated protocol: ${args.title}`
    };
  }

  // 2. Handled Function Call: createLabNote
  if (functionCallPart && functionCallPart.functionCall.name === 'createLabNote') {
    const args = functionCallPart.functionCall.args as unknown as CreateLabNotePayload;
    return {
      actionType: 'createLabNote',
      createLabNote: {
        title: String(args.title || 'Laboratory Observation'),
        content: String(args.content || ''),
        category: (args.category as LabNoteCategory) || 'observation',
        tags: Array.isArray(args.tags) ? args.tags : ['Voice Note']
      },
      rawResponseText: textPart,
      timestamp,
      executionStatus: 'success',
      executionMessage: `Logged laboratory note: "${args.title}".`
    };
  }

  // 3. Fallback: If model returned text without calling a function
  if (textPart.trim().length > 0) {
    return {
      actionType: 'createLabNote',
      createLabNote: {
        title: 'Voice Observation Log',
        content: textPart.trim(),
        category: 'observation',
        tags: ['Voice Note', 'Direct Speech']
      },
      rawResponseText: textPart,
      timestamp,
      executionStatus: 'success',
      executionMessage: 'Saved voice transcript as laboratory observation.'
    };
  }

  throw new Error(
    'Could not identify a clear chemistry action from the voice input. Please try speaking again.'
  );
}

/**
 * Direct alias for sending audio blob
 */
export const sendAudioToGemini = dispatchVoiceAudioToGemini;
