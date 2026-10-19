/**
 * Voice Lab Copilot Types & Schemas
 * LabCalc Pro - Analytical Chemistry Voice-to-Action Engine
 */

export type LabNoteCategory =
  | 'observation'
  | 'procedure'
  | 'safety_alert'
  | 'measurement'
  | 'Observation'
  | 'Procedure'
  | 'Safety_Alert'
  | 'Calculation_Result'
  | string;

export interface ToolInputField {
  fieldKey: string;
  value: number | string;
  unit?: string;
}

export interface UpdateLabToolPayload {
  toolId: string;
  inputs: ToolInputField[];
}

export interface CreateLabNotePayload {
  title: string;
  content: string;
  category: LabNoteCategory;
  tags: string[];
}

export interface LabNote extends CreateLabNotePayload {
  id: string;
  timestamp: number;
  source: 'voice' | 'manual';
  rawAudioDurationSec?: number;
}

export type ChemicalCalculationCategory =
  | 'buffer'
  | 'solution_prep'
  | 'titration'
  | 'stoichiometry'
  | 'dilution'
  | 'general_chem';

export interface ChemicalReagentNeeded {
  reagentName: string;
  amount: number;
  unit: string;
  notes?: string;
}

export interface ChemicalCalculationResult {
  title: string;
  category: ChemicalCalculationCategory | string;
  reagentsNeeded: ChemicalReagentNeeded[];
  stepByStepProcedure: string[];
  formulasAndCalculations?: string[];
  safetyAlert?: string;
  relatedAppRoute?: string;
}

export type CopilotActionType = 'displayChemicalCalculation' | 'createLabNote' | 'updateLabTool';

export interface CopilotActionResult {
  actionType: CopilotActionType;
  displayChemicalCalculation?: ChemicalCalculationResult;
  updateLabTool?: UpdateLabToolPayload;
  createLabNote?: CreateLabNotePayload;
  rawResponseText?: string;
  timestamp: number;
  executionStatus: 'success' | 'warning' | 'error';
  executionMessage?: string;
}

export type CopilotStatus = 
  | 'idle'
  | 'recording'
  | 'processing'
  | 'executed'
  | 'error';

export interface KnownLabTool {
  id: string;
  name: string;
  persianName: string;
  category: string;
  route: string;
  fieldKeys: { key: string; label: string; defaultUnit: string }[];
}

export const KNOWN_LAB_TOOLS: Record<string, KnownLabTool> = {
  normality: {
    id: 'normality',
    name: 'Normality & Equivalent Weight Calculator',
    persianName: 'محاسبه‌گر نرمالیته و وزن معادل',
    category: 'Solution Chemistry',
    route: '/tools/normality',
    fieldKeys: [
      { key: 'molar_mass', label: 'Molar Mass (Mw)', defaultUnit: 'g/mol' },
      { key: 'n_factor', label: 'n-Factor (Valence)', defaultUnit: 'eq/mol' },
      { key: 'normality', label: 'Target Normality', defaultUnit: 'N' },
      { key: 'volume', label: 'Target Volume', defaultUnit: 'mL' },
      { key: 'reagent', label: 'Reagent Name', defaultUnit: 'text' }
    ]
  },
  titration: {
    id: 'titration',
    name: 'Titration & Neutralization Calculator',
    persianName: 'محاسبه‌گر تیتراسیون و خنثی‌سازی',
    category: 'Analytical Chemistry',
    route: '/tools/titration',
    fieldKeys: [
      { key: 'analyte_volume', label: 'Analyte Volume (Va)', defaultUnit: 'mL' },
      { key: 'analyte_concentration', label: 'Analyte Concentration (Ca)', defaultUnit: 'M' },
      { key: 'titrant_concentration', label: 'Titrant Concentration (Ct)', defaultUnit: 'M' },
      { key: 'titrant_volume', label: 'Titrant Volume (Vt)', defaultUnit: 'mL' }
    ]
  },
  stoichiometry: {
    id: 'stoichiometry',
    name: 'Universal Stoichiometry & Yield',
    persianName: 'استوکیومتری جامع و بازده واکنش',
    category: 'Chemical Reactions',
    route: '/tools/stoichiometry',
    fieldKeys: [
      { key: 'mass', label: 'Substance Mass', defaultUnit: 'g' },
      { key: 'moles', label: 'Moles', defaultUnit: 'mol' },
      { key: 'formula', label: 'Chemical Formula', defaultUnit: 'formula' },
      { key: 'percent_yield', label: 'Percent Yield', defaultUnit: '%' }
    ]
  },
  ph_calculator: {
    id: 'ph_calculator',
    name: 'pH, pOH & [H+] Calculator',
    persianName: 'محاسبه‌گر pH و غلظت یون هیدروژن',
    category: 'Solution Chemistry',
    route: '/tools/ph-calculator',
    fieldKeys: [
      { key: 'ph', label: 'pH Value', defaultUnit: 'pH' },
      { key: 'h_concentration', label: 'Hydrogen Ion [H+]', defaultUnit: 'mol/L' },
      { key: 'temperature', label: 'Temperature', defaultUnit: '°C' }
    ]
  },
  pka_determination: {
    id: 'pka_determination',
    name: 'pKa / pKb Multi-Method Suite',
    persianName: 'مجموعه تعیین تجربی pKa / pKb',
    category: 'Solution Chemistry',
    route: '/tools/pka',
    fieldKeys: [
      { key: 'pka', label: 'pKa Value', defaultUnit: 'pKa' },
      { key: 'measured_ph', label: 'Measured pH', defaultUnit: 'pH' },
      { key: 'initial_concentration', label: 'Initial Concentration', defaultUnit: 'M' }
    ]
  }
};
