/**
 * lab_calc_engine.js
 * 
 * Production-ready ES6 Module for the "Smart Lab Tape Calculator" in LabCalc Pro.
 * Provides a reactive step-by-step laboratory calculation engine, scientific constants,
 * robust AST expression parsing with math.js integration, dependency tracking,
 * and error-isolated cascading recalculation.
 * 
 * @module lab_calc_engine
 */

// =============================================================================
// 1. Predefined Scientific & Laboratory Constants
// =============================================================================

/**
 * Standard scientific constants injected into every calculation scope.
 * Values are based on CODATA 2018 / IUPAC recommended standards.
 */
export const SCIENTIFIC_CONSTANTS = Object.freeze({
    // Core constants requested
    NA: 6.02214076e23,          // Avogadro's constant [mol^-1]
    R_gas: 0.082057,            // Ideal gas constant [L·atm/(mol·K)]
    R_si: 8.314462,             // Universal gas constant [J/(mol·K)]
    F_const: 96485.33,          // Faraday constant [C/mol]
    h_const: 6.62607015e-34,    // Planck constant [J·s]
    c_light: 2.99792458e8,      // Speed of light in vacuum [m/s]

    // Additional ubiquitous laboratory & physical constants
    pi: Math.PI,                // Archimedes' constant π
    PI: Math.PI,
    e: Math.E,                  // Euler's number e
    E: Math.E,
    k_B: 1.380649e-23,          // Boltzmann constant [J/K]
    g_acc: 9.80665,             // Standard acceleration due to gravity [m/s^2]
    atm_to_pa: 101325,          // 1 standard atmosphere in Pascals [Pa]
    kw_water: 1.0e-14           // Water autoionization constant at 25°C
});

// =============================================================================
// 2. Mathematical Utility Functions & Safe Rounding
// =============================================================================

/**
 * Common laboratory and mathematical functions available inside expressions.
 */
export const LAB_MATH_FUNCTIONS = Object.freeze({
    sqrt: (x) => {
        if (x < 0) throw new Error(`Invalid sqrt argument: negative value (${x})`);
        return Math.sqrt(x);
    },
    cbrt: (x) => Math.cbrt(x),
    // In chemistry, log(x) conventionally refers to base-10 logarithm (e.g., pH = -log[H+])
    log: (x) => {
        if (x <= 0) throw new Error(`Logarithm domain error: log10(${x}) is undefined for x <= 0`);
        return Math.log10(x);
    },
    log10: (x) => {
        if (x <= 0) throw new Error(`Logarithm domain error: log10(${x}) is undefined for x <= 0`);
        return Math.log10(x);
    },
    ln: (x) => {
        if (x <= 0) throw new Error(`Natural logarithm domain error: ln(${x}) is undefined for x <= 0`);
        return Math.log(x);
    },
    exp: (x) => Math.exp(x),
    abs: (x) => Math.abs(x),
    pow: (x, y) => Math.pow(x, y),
    sin: (x) => Math.sin(x),
    cos: (x) => Math.cos(x),
    tan: (x) => Math.tan(x),
    asin: (x) => {
        if (x < -1 || x > 1) throw new Error(`asin domain error: ${x} not in [-1, 1]`);
        return Math.asin(x);
    },
    acos: (x) => {
        if (x < -1 || x > 1) throw new Error(`acos domain error: ${x} not in [-1, 1]`);
        return Math.acos(x);
    },
    atan: (x) => Math.atan(x),
    round: (x, decimals = 0) => {
        const factor = Math.pow(10, decimals);
        return Math.round((x + Number.EPSILON) * factor) / factor;
    },
    floor: (x) => Math.floor(x),
    ceil: (x) => Math.ceil(x),
    min: (...args) => Math.min(...args),
    max: (...args) => Math.max(...args)
});

/**
 * Safely eliminates floating-point arithmetic noise (e.g., 0.1 + 0.2 = 0.30000000000000004).
 * 
 * @param {number} value Numeric value to round.
 * @param {number} [precision=10] Max decimal digits.
 * @returns {number} Rounded clean numeric value.
 */
export function safeRound(value, precision = 10) {
    if (value === null || value === undefined || Number.isNaN(value)) {
        return NaN;
    }
    if (!Number.isFinite(value)) {
        return value;
    }
    const factor = Math.pow(10, precision);
    return Math.round((value + Number.EPSILON) * factor) / factor;
}

/**
 * Formats a numeric value cleanly for laboratory tape display.
 * Employs scientific notation for very large (> 1e12) or small (< 1e-4) values.
 * 
 * @param {number} value
 * @param {number} [sigFigs=6]
 * @returns {string} Formatted number string.
 */
export function formatLabNumber(value, sigFigs = 6) {
    if (value === null || value === undefined || Number.isNaN(value)) return '—';
    if (!Number.isFinite(value)) return value > 0 ? '∞' : '-∞';
    if (value === 0) return '0';

    const abs = Math.abs(value);
    if (abs >= 1e12 || abs < 1e-4) {
        return value.toExponential(sigFigs - 1).replace('e+', 'e');
    }
    
    // Normal decimal display with trailing zero suppression
    const rounded = safeRound(value, 8);
    return String(rounded);
}

// =============================================================================
// 3. Autonomous Math Evaluation Parser (AST & Recursive Descent)
// =============================================================================

/**
 * Custom error class for calculation and parsing failures.
 */
export class CalculationError extends Error {
    constructor(message, stepIndex = null, token = null) {
        super(message);
        this.name = 'CalculationError';
        this.stepIndex = stepIndex;
        this.token = token;
    }
}

/**
 * Token types recognized by the Lab Expression Lexer.
 */
const TOKEN_TYPES = {
    NUMBER: 'NUMBER',
    IDENTIFIER: 'IDENTIFIER',
    OPERATOR: 'OPERATOR',
    LPAREN: 'LPAREN',
    RPAREN: 'RPAREN',
    COMMA: 'COMMA',
    EOF: 'EOF'
};

/**
 * Lexer for mathematical and chemical laboratory expressions.
 * Automatically inserts implicit multiplication tokens where standard in scientific notation
 * (e.g., `4(15.999)` -> `4 * (15.999)`, `2NA` -> `2 * NA`, `(2)(3)` -> `(2) * (3)`).
 * 
 * @param {string} expr Raw expression string.
 * @returns {Array<{ type: string, value: string|number, pos: number }>}
 */
export function tokenizeExpression(expr) {
    if (!expr || typeof expr !== 'string') return [];
    
    const tokens = [];
    let i = 0;
    const len = expr.length;

    while (i < len) {
        const char = expr[i];

        // 1. Whitespace
        if (/\s/.test(char)) {
            i++;
            continue;
        }

        // 2. Numbers (integers, decimals, and scientific notation: 1.5e-3, 6.022e23)
        if (/[0-9]/.test(char) || (char === '.' && i + 1 < len && /[0-9]/.test(expr[i + 1]))) {
            const startPos = i;
            let numStr = '';
            let hasDot = false;
            let hasExp = false;

            while (i < len) {
                const c = expr[i];
                if (c === '.') {
                    if (hasDot || hasExp) break;
                    hasDot = true;
                    numStr += c;
                    i++;
                } else if (/[0-9]/.test(c)) {
                    numStr += c;
                    i++;
                } else if ((c === 'e' || c === 'E') && !hasExp && i + 1 < len && (/[0-9+-]/.test(expr[i + 1]))) {
                    // Lookahead: must be followed by digits or [+-]digits
                    const nextC = expr[i + 1];
                    if (/[0-9]/.test(nextC) || (/[+-]/.test(nextC) && i + 2 < len && /[0-9]/.test(expr[i + 2]))) {
                        hasExp = true;
                        numStr += c;
                        i++;
                        if (expr[i] === '+' || expr[i] === '-') {
                            numStr += expr[i];
                            i++;
                        }
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            }

            const parsedVal = Number(numStr);
            if (Number.isNaN(parsedVal)) {
                throw new CalculationError(`Invalid numeric literal: "${numStr}"`, null, numStr);
            }

            // Check if previous token needs implicit multiplication
            if (tokens.length > 0) {
                const prev = tokens[tokens.length - 1];
                if (prev.type === TOKEN_TYPES.RPAREN) {
                    tokens.push({ type: TOKEN_TYPES.OPERATOR, value: '*', pos: startPos });
                }
            }

            tokens.push({ type: TOKEN_TYPES.NUMBER, value: parsedVal, raw: numStr, pos: startPos });
            continue;
        }

        // 3. Identifiers & Variables (e.g., R1, NA, R_gas, sqrt, log)
        if (/[a-zA-Z_]/.test(char)) {
            const startPos = i;
            let ident = '';
            while (i < len && /[a-zA-Z0-9_]/.test(expr[i])) {
                ident += expr[i];
                i++;
            }

            // Check if preceded by number or RPAREN -> implicit multiplication (e.g., 2NA, 4R1)
            if (tokens.length > 0) {
                const prev = tokens[tokens.length - 1];
                if (prev.type === TOKEN_TYPES.NUMBER || prev.type === TOKEN_TYPES.RPAREN) {
                    tokens.push({ type: TOKEN_TYPES.OPERATOR, value: '*', pos: startPos });
                }
            }

            tokens.push({ type: TOKEN_TYPES.IDENTIFIER, value: ident, pos: startPos });
            continue;
        }

        // 4. Parentheses
        if (char === '(') {
            // Implicit multiplication: e.g. 4(15.999) or (2)(3)
            if (tokens.length > 0) {
                const prev = tokens[tokens.length - 1];
                if (prev.type === TOKEN_TYPES.NUMBER || prev.type === TOKEN_TYPES.RPAREN) {
                    tokens.push({ type: TOKEN_TYPES.OPERATOR, value: '*', pos: i });
                }
            }
            tokens.push({ type: TOKEN_TYPES.LPAREN, value: '(', pos: i });
            i++;
            continue;
        }

        if (char === ')') {
            tokens.push({ type: TOKEN_TYPES.RPAREN, value: ')', pos: i });
            i++;
            continue;
        }

        // 5. Comma (function argument separator)
        if (char === ',') {
            tokens.push({ type: TOKEN_TYPES.COMMA, value: ',', pos: i });
            i++;
            continue;
        }

        // 6. Power operator `**` or `^`
        if (char === '^') {
            tokens.push({ type: TOKEN_TYPES.OPERATOR, value: '^', pos: i });
            i++;
            continue;
        }

        if (char === '*' && i + 1 < len && expr[i + 1] === '*') {
            tokens.push({ type: TOKEN_TYPES.OPERATOR, value: '^', pos: i });
            i += 2;
            continue;
        }

        // 7. Operators: +, -, *, /, %
        if (['+', '-', '*', '/', '%'].includes(char)) {
            tokens.push({ type: TOKEN_TYPES.OPERATOR, value: char, pos: i });
            i++;
            continue;
        }

        // Unsupported character
        throw new CalculationError(`Unrecognized symbol in expression: '${char}' at index ${i}`, null, char);
    }

    tokens.push({ type: TOKEN_TYPES.EOF, value: '', pos: len });
    return tokens;
}

/**
 * Recursive descent AST parser and evaluator with full operator precedence.
 */
class ExpressionEvaluator {
    constructor(tokens, scope = {}) {
        this.tokens = tokens;
        this.scope = scope;
        this.cursor = 0;
    }

    current() {
        return this.tokens[this.cursor] || { type: TOKEN_TYPES.EOF, value: '' };
    }

    advance() {
        if (this.cursor < this.tokens.length) {
            this.cursor++;
        }
        return this.tokens[this.cursor - 1];
    }

    match(type, value = null) {
        const token = this.current();
        if (token.type === type && (value === null || token.value === value)) {
            this.advance();
            return true;
        }
        return false;
    }

    expect(type, value = null) {
        const token = this.current();
        if (token.type !== type || (value !== null && token.value !== value)) {
            const expectedStr = value ? `'${value}'` : type;
            const gotStr = token.value ? `'${token.value}'` : token.type;
            throw new CalculationError(`Syntax error: expected ${expectedStr} but found ${gotStr} at position ${token.pos}`, null, token.value);
        }
        return this.advance();
    }

    parse() {
        if (this.current().type === TOKEN_TYPES.EOF) {
            return 0;
        }
        const val = this.parseExpression();
        if (this.current().type !== TOKEN_TYPES.EOF) {
            const extra = this.current();
            throw new CalculationError(`Unexpected token '${extra.value}' after expression at position ${extra.pos}`, null, extra.value);
        }
        return val;
    }

    // Precedence Level 1: Addition & Subtraction (+, -)
    parseExpression() {
        let left = this.parseTerm();
        while (this.current().type === TOKEN_TYPES.OPERATOR && ['+', '-'].includes(this.current().value)) {
            const op = this.advance().value;
            const right = this.parseTerm();
            if (op === '+') {
                left = left + right;
            } else {
                left = left - right;
            }
        }
        return left;
    }

    // Precedence Level 2: Multiplication, Division, Modulo (*, /, %)
    parseTerm() {
        let left = this.parsePower();
        while (this.current().type === TOKEN_TYPES.OPERATOR && ['*', '/', '%'].includes(this.current().value)) {
            const op = this.advance().value;
            const right = this.parsePower();
            if (op === '*') {
                left = left * right;
            } else if (op === '/') {
                if (right === 0) {
                    throw new CalculationError('Division by zero', null, '/');
                }
                left = left / right;
            } else if (op === '%') {
                if (right === 0) {
                    throw new CalculationError('Modulo by zero', null, '%');
                }
                left = left % right;
            }
        }
        return left;
    }

    // Precedence Level 3: Power (^) (Right-associative)
    parsePower() {
        let left = this.parseUnary();
        if (this.current().type === TOKEN_TYPES.OPERATOR && this.current().value === '^') {
            this.advance();
            const right = this.parsePower(); // Right-associative recursion
            left = Math.pow(left, right);
        }
        return left;
    }

    // Precedence Level 4: Unary Operators (+, -)
    parseUnary() {
        if (this.current().type === TOKEN_TYPES.OPERATOR && ['+', '-'].includes(this.current().value)) {
            const op = this.advance().value;
            const operand = this.parseUnary();
            return op === '-' ? -operand : +operand;
        }
        return this.parseFactor();
    }

    // Precedence Level 5: Primary factors, function calls, variables, parentheses
    parseFactor() {
        const token = this.current();

        // 1. Numeric literal
        if (token.type === TOKEN_TYPES.NUMBER) {
            this.advance();
            return token.value;
        }

        // 2. Parentheses
        if (token.type === TOKEN_TYPES.LPAREN) {
            this.advance();
            const innerVal = this.parseExpression();
            this.expect(TOKEN_TYPES.RPAREN, ')');
            return innerVal;
        }

        // 3. Identifier: Function call or Variable / Constant
        if (token.type === TOKEN_TYPES.IDENTIFIER) {
            const name = token.value;
            this.advance();

            // Check if this is a function call: identifier followed by '('
            if (this.current().type === TOKEN_TYPES.LPAREN) {
                this.advance(); // consume '('
                const args = [];
                if (this.current().type !== TOKEN_TYPES.RPAREN) {
                    args.push(this.parseExpression());
                    while (this.match(TOKEN_TYPES.COMMA, ',')) {
                        args.push(this.parseExpression());
                    }
                }
                this.expect(TOKEN_TYPES.RPAREN, ')');

                const func = this.scope[name] || LAB_MATH_FUNCTIONS[name] || LAB_MATH_FUNCTIONS[name.toLowerCase()];
                if (typeof func !== 'function') {
                    throw new CalculationError(`Unknown math function: '${name}()'`, null, name);
                }
                try {
                    return func(...args);
                } catch (fnErr) {
                    throw new CalculationError(fnErr.message || `Error in ${name}() function`, null, name);
                }
            }

            // Variable, Step Reference (e.g. R1, R2), or Predefined Constant
            let resolvedVal = undefined;

            if (Object.prototype.hasOwnProperty.call(this.scope, name)) {
                resolvedVal = this.scope[name];
            } else if (Object.prototype.hasOwnProperty.call(this.scope, name.toUpperCase())) {
                resolvedVal = this.scope[name.toUpperCase()];
            } else if (Object.prototype.hasOwnProperty.call(this.scope, name.toLowerCase())) {
                resolvedVal = this.scope[name.toLowerCase()];
            } else if (Object.prototype.hasOwnProperty.call(SCIENTIFIC_CONSTANTS, name)) {
                resolvedVal = SCIENTIFIC_CONSTANTS[name];
            }

            if (resolvedVal === undefined) {
                // Check if variable looks like a step reference (e.g., R3)
                if (/^[rR]\d+$/.test(name)) {
                    throw new CalculationError(`Reference '${name.toUpperCase()}' is undefined or has not been computed yet`, null, name);
                }
                throw new CalculationError(`Undefined symbol or constant: '${name}'`, null, name);
            }

            if (resolvedVal === null || Number.isNaN(resolvedVal)) {
                throw new CalculationError(`Reference '${name.toUpperCase()}' does not have a valid numeric value`, null, name);
            }

            return resolvedVal;
        }

        throw new CalculationError(`Unexpected token '${token.value || token.type}' at position ${token.pos}`, null, token.value);
    }
}

/**
 * Evaluates an expression using either math.js (if globally loaded or passed in options)
 * or the built-in laboratory AST parser.
 * 
 * @param {string} rawExpression Expression to evaluate.
 * @param {Object} [scope={}] Scope dictionary containing variables and constants.
 * @param {Object} [options={}] Optional configuration.
 * @param {Object} [options.mathInstance] Custom math.js instance to use.
 * @returns {number} Evaluated numeric value.
 */
export function evaluateExpression(rawExpression, scope = {}, options = {}) {
    if (!rawExpression || typeof rawExpression !== 'string') {
        throw new CalculationError('Expression must be a non-empty string');
    }

    const trimmed = rawExpression.trim();
    if (!trimmed) {
        throw new CalculationError('Expression is empty');
    }

    // Build complete scope combining constants, math functions, and variables
    const fullScope = {
        ...SCIENTIFIC_CONSTANTS,
        ...LAB_MATH_FUNCTIONS,
        ...scope
    };

    // Ensure all variable names in scope have both uppercase and lowercase aliases
    for (const [k, v] of Object.entries(scope)) {
        fullScope[k.toUpperCase()] = v;
        fullScope[k.toLowerCase()] = v;
    }

    // 1. Attempt using math.js if available
    const math = options.mathInstance || (typeof window !== 'undefined' && window.math) || (typeof globalThis !== 'undefined' && globalThis.math);
    if (math && typeof math.evaluate === 'function') {
        try {
            // Pre-process implicit multiplication that math.js might need
            const result = math.evaluate(trimmed, fullScope);
            if (typeof result === 'number' && Number.isFinite(result)) {
                return safeRound(result, 10);
            }
            if (result && typeof result.toNumber === 'function') {
                return safeRound(result.toNumber(), 10);
            }
        } catch (_mathJsError) {
            // Fall through to autonomous parser for uniform error messages
        }
    }

    // 2. Autonomous Built-in AST Parser
    const tokens = tokenizeExpression(trimmed);
    const evaluator = new ExpressionEvaluator(tokens, fullScope);
    const evaluated = evaluator.parse();

    if (!Number.isFinite(evaluated)) {
        throw new CalculationError('Calculation resulted in non-finite value (Infinity or NaN)');
    }

    return safeRound(evaluated, 10);
}

/**
 * Extracts all variable reference tokens (e.g. `['R1', 'R2']`) present in an expression.
 * 
 * @param {string} rawExpression
 * @returns {string[]} List of unique normalized uppercase variable tokens.
 */
export function detectDependencies(rawExpression) {
    if (!rawExpression || typeof rawExpression !== 'string') return [];
    try {
        const tokens = tokenizeExpression(rawExpression);
        const deps = new Set();
        for (const token of tokens) {
            if (token.type === TOKEN_TYPES.IDENTIFIER && /^[rR]\d+$/.test(token.value)) {
                deps.add(token.value.toUpperCase());
            }
        }
        return Array.from(deps);
    } catch (_err) {
        // Fallback simple regex extraction on syntax error
        const matches = rawExpression.match(/\b[rR]\d+\b/g) || [];
        return Array.from(new Set(matches.map((m) => m.toUpperCase())));
    }
}

// =============================================================================
// 4. Data Models: CalculationStep & CalculationSession
// =============================================================================

/**
 * Represents a single line item / step on the Smart Lab Tape.
 */
export class CalculationStep {
    /**
     * @param {Object} [data]
     * @param {string} [data.id] Unique step identifier.
     * @param {string} [data.title] Descriptive title (e.g., "Molar mass of KMnO4").
     * @param {string} [data.rawExpression] Mathematical expression string.
     * @param {number|null} [data.evaluatedValue] Computed numeric result.
     * @param {string} [data.unit='none'] Unit string (e.g., "g/mol", "M", "mL").
     * @param {string} [data.variableName='R1'] Auto-assigned reference token (e.g., "R1").
     * @param {number} [data.timestamp] Creation or modification timestamp.
     * @param {boolean} [data.isValid=true] Status flag indicating whether evaluation succeeded.
     * @param {string|null} [data.errorMessage=null] Descriptive error message if invalid.
     * @param {string} [data.notes=''] Optional lab annotations.
     */
    constructor({
        id = null,
        title = '',
        rawExpression = '',
        evaluatedValue = null,
        unit = 'none',
        variableName = 'R1',
        timestamp = null,
        isValid = true,
        errorMessage = null,
        notes = ''
    } = {}) {
        this.id = id || `step_${Date.now()}_${Math.random().toString(36).substring(2, 8)}`;
        this.title = title || '';
        this.rawExpression = rawExpression || '';
        this.evaluatedValue = (evaluatedValue !== null && evaluatedValue !== undefined && !Number.isNaN(evaluatedValue))
            ? Number(evaluatedValue)
            : null;
        this.unit = unit || 'none';
        this.variableName = variableName || 'R1';
        this.timestamp = timestamp || Date.now();
        this.isValid = Boolean(isValid);
        this.errorMessage = errorMessage || null;
        this.notes = notes || '';
    }

    /**
     * Cleanly formatted string representation of the evaluated result.
     * @type {string}
     */
    get formattedResult() {
        if (!this.isValid) {
            return this.errorMessage ? `Error: ${this.errorMessage}` : 'Error';
        }
        if (this.evaluatedValue === null || Number.isNaN(this.evaluatedValue)) {
            return '—';
        }
        return formatLabNumber(this.evaluatedValue);
    }

    /**
     * Formatted result appended with the unit (if not 'none').
     * @type {string}
     */
    get displayWithUnit() {
        const res = this.formattedResult;
        if (!this.isValid || res === '—' || res.startsWith('Error:')) {
            return res;
        }
        return this.unit && this.unit !== 'none' ? `${res} ${this.unit}` : res;
    }

    /**
     * Creates a deep copy of this calculation step.
     * @returns {CalculationStep}
     */
    clone() {
        return new CalculationStep({
            id: this.id,
            title: this.title,
            rawExpression: this.rawExpression,
            evaluatedValue: this.evaluatedValue,
            unit: this.unit,
            variableName: this.variableName,
            timestamp: this.timestamp,
            isValid: this.isValid,
            errorMessage: this.errorMessage,
            notes: this.notes
        });
    }

    /**
     * Serializes step to plain JSON-compatible object.
     * @returns {Object}
     */
    toJSON() {
        return {
            id: this.id,
            title: this.title,
            rawExpression: this.rawExpression,
            evaluatedValue: this.evaluatedValue,
            unit: this.unit,
            variableName: this.variableName,
            timestamp: this.timestamp,
            isValid: this.isValid,
            errorMessage: this.errorMessage,
            notes: this.notes
        };
    }
}

/**
 * Holds an interactive lab calculation session (an entire "Tape") with steps and metadata.
 */
export class CalculationSession {
    /**
     * @param {Object} [data]
     * @param {string} [data.id] Unique session identifier.
     * @param {string} [data.sessionTitle='Untitled Lab Tape'] Session header title.
     * @param {number} [data.createdAt] Timestamp of creation.
     * @param {number} [data.updatedAt] Timestamp of last modification.
     * @param {Array<CalculationStep|Object>} [data.steps=[]] Initial calculation steps.
     * @param {Object} [data.metadata={}] Arbitrary session metadata (e.g. experiment ID, notes).
     */
    constructor({
        id = null,
        sessionTitle = 'Untitled Lab Tape',
        createdAt = null,
        updatedAt = null,
        steps = [],
        metadata = {}
    } = {}) {
        this.id = id || `session_${Date.now()}_${Math.random().toString(36).substring(2, 8)}`;
        this.sessionTitle = sessionTitle || 'Untitled Lab Tape';
        const now = Date.now();
        this.createdAt = createdAt || now;
        this.updatedAt = updatedAt || now;
        this.metadata = metadata || {};
        this._listeners = new Set();

        this.steps = [];
        if (Array.isArray(steps)) {
            for (let i = 0; i < steps.length; i++) {
                const s = steps[i];
                const step = s instanceof CalculationStep ? s : new CalculationStep(s);
                step.variableName = `R${i + 1}`;
                this.steps.push(step);
            }
        }
    }

    /**
     * Re-assigns standardized variable tokens (R1, R2, R3...) sequentially to all steps.
     */
    reindexVariables() {
        for (let i = 0; i < this.steps.length; i++) {
            this.steps[i].variableName = `R${i + 1}`;
        }
    }

    /**
     * Appends a new step to the tape and triggers reactive cascade recalculation.
     * 
     * @param {Object} stepOptions
     * @param {string} [stepOptions.title]
     * @param {string} [stepOptions.rawExpression]
     * @param {string} [stepOptions.unit='none']
     * @param {string} [stepOptions.notes='']
     * @returns {CalculationStep} Newly created step.
     */
    addStep(stepOptions = {}) {
        const nextIndex = this.steps.length;
        const newStep = new CalculationStep({
            ...stepOptions,
            variableName: `R${nextIndex + 1}`
        });
        this.steps.push(newStep);
        this.recalculate();
        return newStep;
    }

    /**
     * Inserts a new step at a specified index, re-indexing subsequent variables.
     * 
     * @param {number} index
     * @param {Object} stepOptions
     * @returns {CalculationStep}
     */
    insertStep(index, stepOptions = {}) {
        const clampedIndex = Math.max(0, Math.min(index, this.steps.length));
        const newStep = new CalculationStep(stepOptions);
        this.steps.splice(clampedIndex, 0, newStep);
        this.reindexVariables();
        this.recalculate();
        return newStep;
    }

    /**
     * Updates an existing step's properties and cascades recalculation to all dependent steps.
     * 
     * @param {string|number} stepIdOrIndex Step ID or array index.
     * @param {Object} updates Properties to update ({ title, rawExpression, unit, notes }).
     * @returns {CalculationStep|null} Updated step or null if not found.
     */
    updateStep(stepIdOrIndex, updates = {}) {
        const step = this.getStep(stepIdOrIndex);
        if (!step) return null;

        if (updates.title !== undefined) step.title = updates.title;
        if (updates.rawExpression !== undefined) step.rawExpression = updates.rawExpression;
        if (updates.unit !== undefined) step.unit = updates.unit;
        if (updates.notes !== undefined) step.notes = updates.notes;
        step.timestamp = Date.now();

        this.recalculate();
        return step;
    }

    /**
     * Removes a step from the session and recalculates cascade.
     * 
     * @param {string|number} stepIdOrIndex
     * @returns {boolean} True if removed, false otherwise.
     */
    removeStep(stepIdOrIndex) {
        let index = -1;
        if (typeof stepIdOrIndex === 'number') {
            index = stepIdOrIndex;
        } else {
            index = this.steps.findIndex((s) => s.id === stepIdOrIndex);
        }

        if (index >= 0 && index < this.steps.length) {
            this.steps.splice(index, 1);
            this.reindexVariables();
            this.recalculate();
            return true;
        }
        return false;
    }

    /**
     * Moves a step from one position to another, updating variable ordering and cascading recalculation.
     * 
     * @param {number} fromIndex
     * @param {number} toIndex
     */
    moveStep(fromIndex, toIndex) {
        if (fromIndex < 0 || fromIndex >= this.steps.length || toIndex < 0 || toIndex >= this.steps.length) {
            return;
        }
        const [moved] = this.steps.splice(fromIndex, 1);
        this.steps.splice(toIndex, 0, moved);
        this.reindexVariables();
        this.recalculate();
    }

    /**
     * Clears all steps from the session.
     */
    clearSteps() {
        this.steps = [];
        this.updatedAt = Date.now();
        this._notify({ type: 'clear' });
    }

    /**
     * Retrieves a step by ID or index.
     * 
     * @param {string|number} stepIdOrIndex
     * @returns {CalculationStep|null}
     */
    getStep(stepIdOrIndex) {
        if (typeof stepIdOrIndex === 'number') {
            return this.steps[stepIdOrIndex] || null;
        }
        return this.steps.find((s) => s.id === stepIdOrIndex) || null;
    }

    /**
     * Returns a dictionary map of all currently evaluated variables (e.g. { R1: 158.032, R2: 7.9016 }).
     * @returns {Object.<string, number>}
     */
    getVariableMap() {
        const map = {};
        for (const step of this.steps) {
            if (step.isValid && step.evaluatedValue !== null && !Number.isNaN(step.evaluatedValue)) {
                map[step.variableName] = step.evaluatedValue;
            }
        }
        return map;
    }

    /**
     * Triggers the reactive cascade recalculation on this session.
     * @returns {Object} Recalculation summary.
     */
    recalculate() {
        const summary = recalculateSession(this);
        this._notify({ type: 'recalculate', summary });
        return summary;
    }

    /**
     * Subscribes a listener callback to session mutation and recalculation events.
     * 
     * @param {Function} listener Callback receiving ({ type, summary?, session })
     * @returns {Function} Unsubscribe function.
     */
    subscribe(listener) {
        if (typeof listener === 'function') {
            this._listeners.add(listener);
        }
        return () => this._listeners.delete(listener);
    }

    /**
     * Notifies all registered subscribers.
     * @private
     */
    _notify(event) {
        for (const listener of this._listeners) {
            try {
                listener({ ...event, session: this });
            } catch (err) {
                console.error('[CalculationSession] Listener error:', err);
            }
        }
    }

    /**
     * Serializes session to JSON-compatible object.
     * @returns {Object}
     */
    toJSON() {
        return {
            id: this.id,
            sessionTitle: this.sessionTitle,
            createdAt: this.createdAt,
            updatedAt: this.updatedAt,
            metadata: this.metadata,
            steps: this.steps.map((s) => s.toJSON())
        };
    }

    /**
     * Deserializes a plain JSON object into a reactive CalculationSession instance.
     * 
     * @param {Object} json
     * @returns {CalculationSession}
     */
    static fromJSON(json) {
        if (!json || typeof json !== 'object') {
            return new CalculationSession();
        }
        return new CalculationSession({
            id: json.id,
            sessionTitle: json.sessionTitle,
            createdAt: json.createdAt,
            updatedAt: json.updatedAt,
            metadata: json.metadata || {},
            steps: Array.isArray(json.steps) ? json.steps.map((s) => new CalculationStep(s)) : []
        });
    }

    /**
     * Deep clones this calculation session.
     * @returns {CalculationSession}
     */
    clone() {
        return CalculationSession.fromJSON(this.toJSON());
    }
}

// =============================================================================
// 5. Reactive Cascade Recalculation Engine
// =============================================================================

/**
 * Performs a safe, reactive cascading recalculation across all steps of a session.
 * 
 * Logic & Invariants:
 * 1. Iterates from Step 0 to Step N sequentially.
 * 2. Maintains an accumulated evaluation scope containing:
 *    - All predefined scientific constants (NA, R_gas, R_si, F_const, h_const, c_light).
 *    - Valid evaluated numeric results from all preceding steps (R1, R2, ..., R_{n-1}).
 * 3. Safely validates and re-evaluates expressions:
 *    - Prevents circular self-references (e.g. R2 expression containing R2).
 *    - Detects forward references (e.g. R2 expression referencing R5 before R5 is evaluated).
 * 4. Error Isolation:
 *    - If an error occurs on step n, it is flagged with isValid = false and its specific errorMessage.
 *    - Subsequent steps that DO NOT depend on step n continue to evaluate normally without breaking!
 *    - Subsequent steps that DO depend on step n receive a clean, explanatory dependency error.
 * 
 * @param {CalculationSession} session The session to recalculate.
 * @param {Object} [options={}] Optional evaluation configuration.
 * @returns {{ sessionId: string, totalSteps: number, evaluatedCount: number, errorCount: number, hasErrors: boolean, timestamp: number }}
 */
export function recalculateSession(session, options = {}) {
    if (!session || !Array.isArray(session.steps)) {
        throw new Error('recalculateSession: invalid CalculationSession provided');
    }

    // Cumulative scope holding available variables and constants
    const evaluationScope = {
        ...SCIENTIFIC_CONSTANTS
    };

    // Track the status of each variable token: { valid: boolean, value?: number, error?: string }
    const variableStatus = {};

    let evaluatedCount = 0;
    let errorCount = 0;

    for (let i = 0; i < session.steps.length; i++) {
        const step = session.steps[i];
        const currentVar = `R${i + 1}`;
        step.variableName = currentVar;

        const expr = (step.rawExpression || '').trim();

        // Empty expression handling
        if (!expr) {
            step.evaluatedValue = null;
            step.isValid = true;
            step.errorMessage = null;
            variableStatus[currentVar] = { valid: false, reason: 'empty' };
            continue;
        }

        // 1. Dependency and Reference Inspection
        const dependencies = detectDependencies(expr);
        let dependencyError = null;

        for (const dep of dependencies) {
            // Self-reference check (e.g. R2 using R2)
            if (dep === currentVar) {
                dependencyError = `Circular dependency: step ${currentVar} references itself`;
                break;
            }

            // Forward-reference check (e.g. R2 referencing R5 before R5 exists)
            const depIndexMatch = dep.match(/^[rR](\d+)$/);
            if (depIndexMatch) {
                const depStepNum = parseInt(depIndexMatch[1], 10);
                if (depStepNum > i + 1) {
                    dependencyError = `Forward reference: ${dep} has not been computed yet`;
                    break;
                }
            }

            // Check if dependency is invalid or failed in a previous step
            if (variableStatus[dep]) {
                if (!variableStatus[dep].valid) {
                    const cause = variableStatus[dep].error || 'no valid result';
                    dependencyError = `Dependency error: ${dep} is invalid (${cause})`;
                    break;
                }
            } else if (!Object.prototype.hasOwnProperty.call(evaluationScope, dep)) {
                dependencyError = `Undefined reference: ${dep}`;
                break;
            }
        }

        if (dependencyError) {
            step.evaluatedValue = null;
            step.isValid = false;
            step.errorMessage = dependencyError;
            variableStatus[currentVar] = { valid: false, error: dependencyError };
            errorCount++;
            continue;
        }

        // 2. Safe Evaluation
        try {
            const evaluated = evaluateExpression(expr, evaluationScope, options);

            step.evaluatedValue = evaluated;
            step.isValid = true;
            step.errorMessage = null;

            // Inject successfully calculated variable into cumulative scope
            evaluationScope[currentVar] = evaluated;
            evaluationScope[currentVar.toLowerCase()] = evaluated;

            variableStatus[currentVar] = { valid: true, value: evaluated };
            evaluatedCount++;
        } catch (evalErr) {
            step.evaluatedValue = null;
            step.isValid = false;
            step.errorMessage = evalErr.message || 'Evaluation error';

            variableStatus[currentVar] = { valid: false, error: step.errorMessage };
            errorCount++;
        }
    }

    session.updatedAt = Date.now();

    return {
        sessionId: session.id,
        totalSteps: session.steps.length,
        evaluatedCount,
        errorCount,
        hasErrors: errorCount > 0,
        timestamp: session.updatedAt
    };
}

// =============================================================================
// 6. Factory Helpers & Global Export Registration
// =============================================================================

/**
 * Creates a new CalculationSession instance.
 * @param {string} [title='Untitled Lab Tape']
 * @param {Array<Object>} [initialSteps=[]]
 * @returns {CalculationSession}
 */
export function createSession(title = 'Untitled Lab Tape', initialSteps = []) {
    const session = new CalculationSession({
        sessionTitle: title,
        steps: initialSteps
    });
    session.recalculate();
    return session;
}

/**
 * Creates a new CalculationStep instance.
 * @param {Object} options
 * @returns {CalculationStep}
 */
export function createStep(options = {}) {
    return new CalculationStep(options);
}

// Global browser window & Webview attachment
if (typeof window !== 'undefined') {
    window.LabCalcEngine = {
        SCIENTIFIC_CONSTANTS,
        LAB_MATH_FUNCTIONS,
        CalculationStep,
        CalculationSession,
        CalculationError,
        tokenizeExpression,
        evaluateExpression,
        detectDependencies,
        safeRound,
        formatLabNumber,
        recalculateSession,
        createSession,
        createStep
    };
}

// Default module export
export default {
    SCIENTIFIC_CONSTANTS,
    LAB_MATH_FUNCTIONS,
    CalculationStep,
    CalculationSession,
    CalculationError,
    tokenizeExpression,
    evaluateExpression,
    detectDependencies,
    safeRound,
    formatLabNumber,
    recalculateSession,
    createSession,
    createStep
};
