/**
 * lab_calc_controller.js
 * 
 * Production-ready ES6 Interactive Controller for the "Smart Lab Tape Calculator"
 * in LabCalc Pro. Connects UI elements, the reactive Math Engine (lab_calc_engine.js),
 * the Lab Unit Selector (unit_selector.js), and Persistent Storage & Multi-Session History (lab_calc_storage_export.js).
 * 
 * 100% English Language.
 * 
 * @module lab_calc_controller
 */

import {
    CalculationSession,
    CalculationStep,
    SCIENTIFIC_CONSTANTS,
    LAB_MATH_FUNCTIONS,
    evaluateExpression,
    recalculateSession,
    detectDependencies,
    safeRound,
    formatLabNumber
} from './lab_calc_engine.js';

import {
    openUnitSelector,
    closeUnitSelector,
    getRecentUnits,
    addRecentUnit
} from './unit_selector.js';

import {
    storage as labStorage,
    openSessionsHistoryModal,
    openExportActionSheet,
    exportToMarkdown
} from './lab_calc_storage_export.js';

const STORAGE_SESSION_KEY = 'labcalc_pro_tape_session';

/**
 * Controller class coordinating the Tape Calculator UI, reactive cascade updates,
 * keypad input stream, constants menu, unit selection, multiple sessions history, and toasts.
 */
export class LabCalcController {
    /**
     * @param {Object} [options]
     * @param {string} [options.containerId='calcTapeContainer']
     * @param {string} [options.formulaDisplayId='activeFormulaDisplay']
     * @param {string} [options.livePreviewId='livePreviewVal']
     * @param {string} [options.targetBadgeId='activeTargetBadge']
     * @param {string} [options.sessionTitleId='sessionTitleInput']
     */
    constructor(options = {}) {
        this.options = options;

        // Reactive Session & State
        this.session = null;
        this.activeStepIndex = -1; // -1 denotes drafting a new step at bottom
        this.activeExpression = '';
        this.activeUnit = 'none';
        this.isLogBase10 = true;
        this.isAutoPromptUnit = false; // Prompt when requested

        // DOM Element References (resolved on mount)
        this.dom = {
            appShell: null,
            tapeContainer: null,
            formulaDisplay: null,
            formulaContainer: null,
            livePreviewVal: null,
            livePreviewBadge: null,
            targetBadge: null,
            sessionTitleInput: null,
            bottomDock: null,
            keypadEl: null,
            prevVarLabel: null,
            logKeyLabel: null,
            toastContainer: null
        };

        this._boundKeyDown = this._handleGlobalKeyDown.bind(this);
    }

    /**
     * Initializes the controller, mounts DOM listeners, and boots the session.
     */
    init() {
        this._resolveDomElements();
        this._initToastContainer();
        this._loadOrCreateSession();
        this._bindTopBarActions();
        this._bindKeypadEvents();
        this._bindTapeContainerEvents();
        this._bindModals();

        window.addEventListener('keydown', this._boundKeyDown);

        this.renderAllCards();
        this.setDraftMode();
    }

    /**
     * Finds and caches DOM elements.
     * @private
     */
    _resolveDomElements() {
        this.dom.appShell = document.getElementById('appShell') || document.body;
        this.dom.tapeContainer = document.getElementById(this.options.containerId || 'calcTapeContainer');
        this.dom.formulaDisplay = document.getElementById(this.options.formulaDisplayId || 'activeFormulaDisplay');
        this.dom.formulaContainer = document.getElementById('activeFormulaContainer');
        this.dom.livePreviewVal = document.getElementById(this.options.livePreviewId || 'livePreviewVal');
        this.dom.livePreviewBadge = document.getElementById('livePreviewBadge');
        this.dom.targetBadge = document.getElementById(this.options.targetBadgeId || 'activeTargetBadge');
        this.dom.sessionTitleInput = document.getElementById(this.options.sessionTitleId || 'sessionTitleInput');
        this.dom.bottomDock = document.getElementById('bottomDock');
        this.dom.keypadEl = document.getElementById('scientificKeypad');
        this.dom.prevVarLabel = document.getElementById('prevVarLabel');
        this.dom.logKeyLabel = document.getElementById('logKeyLabel');
    }

    /**
     * Injects floating toast container if not already in document.
     * @private
     */
    _initToastContainer() {
        let toastBox = document.getElementById('labCalcToastContainer');
        if (!toastBox) {
            toastBox = document.createElement('div');
            toastBox.id = 'labCalcToastContainer';
            toastBox.className = 'lab-toast-container';
            toastBox.setAttribute('aria-live', 'polite');
            document.body.appendChild(toastBox);
        }
        this.dom.toastContainer = toastBox;
    }

    /**
     * Displays a sleek floating toast notification.
     * 
     * @param {string} message Text message to display.
     * @param {'info'|'success'|'error'} [type='info'] Visual state.
     * @param {number} [duration=2500] Milliseconds before auto-dismiss.
     */
    showToast(message, type = 'info', duration = 2500) {
        if (!this.dom.toastContainer) return;

        const toast = document.createElement('div');
        toast.className = `lab-toast ${type}`;

        const iconSvg = type === 'success' 
            ? `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"></polyline></svg>`
            : type === 'error'
            ? `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="8" x2="12" y2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>`
            : `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="16" x2="12" y2="12"></line><line x1="12" y1="8" x2="12.01" y2="8"></line></svg>`;

        toast.innerHTML = `${iconSvg}<span>${message}</span>`;
        this.dom.toastContainer.appendChild(toast);

        setTimeout(() => {
            toast.style.animation = 'toastExit 200ms cubic-bezier(0.4, 0, 1, 1) forwards';
            setTimeout(() => toast.remove(), 210);
        }, duration);
    }

    /**
     * Loads session from localStorage or creates an authentic initial lab calculation session.
     * @private
     */
    _loadOrCreateSession() {
        let loaded = null;
        try {
            const raw = localStorage.getItem(STORAGE_SESSION_KEY);
            if (raw) {
                const parsed = JSON.parse(raw);
                if (parsed && Array.isArray(parsed.steps) && parsed.steps.length > 0) {
                    loaded = CalculationSession.fromJSON(parsed);
                }
            }
        } catch (_err) {
            console.warn('[LabCalcController] Failed to parse cached session:', _err);
        }

        if (loaded) {
            this.session = loaded;
            if (this.dom.sessionTitleInput) {
                this.dom.sessionTitleInput.value = this.session.sessionTitle;
            }
        } else {
            // Default authentic Chemistry solution preparation session in English
            this.session = new CalculationSession({
                sessionTitle: this.dom.sessionTitleInput?.value || 'Solution Preparation & Lab Stoichiometry',
                steps: [
                    {
                        title: 'Molar mass of Potassium Permanganate (KMnO4)',
                        rawExpression: '39.098 + 54.938 + (4 * 15.999)',
                        unit: 'g/mol'
                    },
                    {
                        title: 'Moles required for 500 mL of 0.02 M solution',
                        rawExpression: '0.02 * 0.500',
                        unit: 'mol'
                    },
                    {
                        title: 'Required mass in grams (R1 * R2)',
                        rawExpression: 'R1 * R2',
                        unit: 'g'
                    }
                ]
            });
        }

        this.session.recalculate();
        this._saveSessionToStorage();
    }

    /**
     * Persists session to IndexedDB and localStorage mirror.
     * @private
     */
    _saveSessionToStorage() {
        if (!this.session) return;

        try {
            if (labStorage && typeof labStorage.scheduleAutoSave === 'function') {
                labStorage.scheduleAutoSave(this.session, 300);
            }
        } catch (_idbErr) {}

        try {
            if (typeof localStorage !== 'undefined') {
                localStorage.setItem(STORAGE_SESSION_KEY, JSON.stringify(this.session.toJSON()));
            }
        } catch (_err) {}
    }

    // =========================================================================
    // 1. Rendering & DOM Updates
    // =========================================================================

    /**
     * Full re-render of all step cards on the tape.
     */
    renderAllCards() {
        if (!this.dom.tapeContainer) return;
        this.dom.tapeContainer.innerHTML = '';

        if (!this.session || this.session.steps.length === 0) {
            this._renderEmptyState();
            this._updatePrevTokenLabel();
            return;
        }

        this.session.steps.forEach((step, idx) => {
            const card = this._createCardElement(step, idx);
            this.dom.tapeContainer.appendChild(card);
        });

        this._updatePrevTokenLabel();
    }

    /**
     * Renders clean empty state in English when tape has no calculation steps.
     * @private
     */
    _renderEmptyState() {
        const emptyEl = document.createElement('div');
        emptyEl.className = 'tape-empty-state';
        emptyEl.innerHTML = `
            <div class="empty-icon-ring">
                <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M4 3h16a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z"></path>
                    <line x1="8" y1="8" x2="16" y2="8"></line>
                    <line x1="8" y1="12" x2="16" y2="12"></line>
                    <line x1="8" y1="16" x2="12" y2="16"></line>
                </svg>
            </div>
            <h3 class="empty-title">Ready for Laboratory Calculations</h3>
            <p class="empty-desc">Enter formulas, constants, or units below and press <strong>= Calculate</strong>. Each step is assigned a reference variable (R1, R2, R3...) for sequential calculations.</p>
        `;
        this.dom.tapeContainer.appendChild(emptyEl);
    }

    /**
     * Builds DOM element for an individual calculation card.
     * @private
     */
    _createCardElement(step, index) {
        const card = document.createElement('article');
        card.className = `tape-card ${step.isValid ? '' : 'has-error'} ${index === this.activeStepIndex ? 'active' : ''}`;
        card.dataset.cardIndex = String(index);
        card.setAttribute('role', 'listitem');

        const stepNumber = index + 1;
        const varName = step.variableName || `R${stepNumber}`;
        const hasUnit = step.unit && step.unit !== 'none';
        const formattedVal = step.isValid ? formatLabNumber(step.evaluatedValue) : 'Error';

        card.innerHTML = `
            <div class="card-header">
                <div class="card-identity">
                    <span class="var-badge" data-click-var="${varName}" title="Click to insert reference ${varName}">
                        ${varName}
                    </span>
                    <input 
                        type="text" 
                        class="card-title-input" 
                        data-edit-title="${index}" 
                        value="${escapeHtml(step.title || '')}" 
                        placeholder="Step description (e.g. Molar mass, Titrant volume)..."
                        aria-label="Step title"
                    />
                </div>
                <div class="card-actions">
                    <button class="unit-badge" data-unit-step="${index}" title="Select unit for ${varName}">
                        ${hasUnit ? escapeHtml(step.unit) : 'none'}
                    </button>
                    <button class="card-icon-btn" data-copy-step="${index}" title="Copy value to clipboard" aria-label="Copy">
                        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2">
                            <rect x="9" y="9" width="13" height="13" rx="2" ry="2"></rect>
                            <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path>
                        </svg>
                    </button>
                    <button class="card-icon-btn danger" data-delete-step="${index}" title="Delete step ${varName}" aria-label="Delete">
                        ✕
                    </button>
                </div>
            </div>

            <div class="card-body" data-card-body="${index}">
                <div 
                    class="formula-line" 
                    data-edit-expr="${index}" 
                    contenteditable="true" 
                    spellcheck="false" 
                    dir="ltr"
                    title="Click to edit formula"
                >${escapeHtml(step.rawExpression || '')}</div>

                <div class="result-line">
                    <span class="equals-symbol">=</span>
                    <span class="result-number" data-click-val="${varName}" dir="ltr" title="Click to insert ${varName}">
                        ${step.isValid ? formattedVal : `<span class="error-text">${escapeHtml(step.errorMessage || 'Invalid')}</span>`}
                    </span>
                    <span class="result-unit" style="${hasUnit ? 'display:inline-block;' : 'display:none;'}">
                        ${hasUnit ? escapeHtml(step.unit) : ''}
                    </span>
                </div>
            </div>
        `;

        return card;
    }

    /**
     * Surgically updates specific cards without recreating the whole list.
     * @param {number[]} indices
     */
    updateCardsSurgically(indices) {
        if (!this.dom.tapeContainer || !this.session) return;

        indices.forEach((idx) => {
            const step = this.session.steps[idx];
            if (!step) return;

            const existingCard = this.dom.tapeContainer.querySelector(`[data-card-index="${idx}"]`);
            if (existingCard) {
                const newCard = this._createCardElement(step, idx);
                newCard.classList.add('flash-update');
                this.dom.tapeContainer.replaceChild(newCard, existingCard);
                setTimeout(() => newCard.classList.remove('flash-update'), 600);
            }
        });

        this._updatePrevTokenLabel();
    }

    /**
     * Updates label on the keypad PREV button (e.g. R1, R2, ANS).
     * @private
     */
    _updatePrevTokenLabel() {
        if (!this.dom.prevVarLabel) return;
        if (!this.session || this.session.steps.length === 0) {
            this.dom.prevVarLabel.textContent = 'R1';
        } else if (this.activeStepIndex > 0) {
            this.dom.prevVarLabel.textContent = `R${this.activeStepIndex}`;
        } else {
            this.dom.prevVarLabel.textContent = `R${this.session.steps.length}`;
        }
    }

    // =========================================================================
    // 2. Draft vs Target Existing Step Mode
    // =========================================================================

    /**
     * Puts the calculator in Draft Mode (ready to add a new step at bottom).
     */
    setDraftMode() {
        this.activeStepIndex = -1;
        this.activeExpression = '';
        this.activeUnit = 'none';

        const nextVarName = `R${(this.session ? this.session.steps.length : 0) + 1}`;
        if (this.dom.targetBadge) {
            this.dom.targetBadge.innerHTML = `<span>${nextVarName}</span>`;
            this.dom.targetBadge.title = `Active Target: New Step ${nextVarName}`;
        }

        // Remove active class from cards
        this.dom.tapeContainer?.querySelectorAll('.tape-card.active').forEach((c) => {
            c.classList.remove('active');
        });

        this._updateLiveDisplay();
        this._updatePrevTokenLabel();
    }

    /**
     * Targets an existing card for editing via keypad.
     * @param {number} index
     */
    targetExistingStep(index) {
        if (!this.session || index < 0 || index >= this.session.steps.length) return;

        this.activeStepIndex = index;
        const step = this.session.steps[index];
        this.activeExpression = step.rawExpression;
        this.activeUnit = step.unit;

        if (this.dom.targetBadge) {
            this.dom.targetBadge.innerHTML = `<span>${step.variableName}</span>`;
            this.dom.targetBadge.title = `Active Target: Editing ${step.variableName}`;
        }

        // Highlight active card
        this.dom.tapeContainer?.querySelectorAll('.tape-card').forEach((c, idx) => {
            c.classList.toggle('active', idx === index);
        });

        this._updateLiveDisplay();
        this._updatePrevTokenLabel();
    }

    // =========================================================================
    // 3. Keypad & Input Handling
    // =========================================================================

    appendToken(token) {
        if (!token) return;
        this.activeExpression += token;
        this._updateLiveDisplay();
    }

    backspace() {
        if (!this.activeExpression) return;
        this.activeExpression = this.activeExpression.slice(0, -1);
        this._updateLiveDisplay();
    }

    clearActiveInput() {
        this.activeExpression = '';
        this._updateLiveDisplay();
    }

    /**
     * Evaluates live expression preview.
     * @private
     */
    _updateLiveDisplay() {
        if (this.dom.formulaDisplay) {
            this.dom.formulaDisplay.textContent = this.activeExpression;
        }

        if (!this.dom.livePreviewVal) return;

        const trimmed = this.activeExpression.trim();
        if (!trimmed) {
            this.dom.livePreviewVal.textContent = '—';
            return;
        }

        try {
            // Build current scope of valid results up to active step
            const scope = {};
            if (this.session) {
                const limit = this.activeStepIndex >= 0 ? this.activeStepIndex : this.session.steps.length;
                for (let i = 0; i < limit; i++) {
                    const st = this.session.steps[i];
                    if (st.isValid && st.evaluatedValue !== null) {
                        scope[st.variableName] = st.evaluatedValue;
                    }
                }
            }

            const previewRes = evaluateExpression(trimmed, scope);
            this.dom.livePreviewVal.textContent = previewRes !== null ? formatLabNumber(previewRes) : '—';
        } catch (_err) {
            this.dom.livePreviewVal.textContent = '...';
        }
    }

    /**
     * Submits the active formula for calculation (= button).
     */
    executeCalculation() {
        const raw = this.activeExpression.trim();
        if (!raw) {
            this.showToast('Please enter a formula or value to calculate', 'info');
            return;
        }

        if (this.activeStepIndex >= 0 && this.activeStepIndex < this.session.steps.length) {
            // Updating an existing step
            const targetIndex = this.activeStepIndex;
            const step = this.session.steps[targetIndex];

            step.rawExpression = raw;
            this.session.recalculate();
            this._saveSessionToStorage();

            this.updateCardsSurgically([targetIndex]);
            this.showToast(`Step ${step.variableName} updated`, 'success');

            if (targetIndex === this.session.steps.length - 1) {
                this.setDraftMode();
            } else {
                this.targetExistingStep(targetIndex + 1);
            }
            return;
        }

        // Creating a new step at bottom
        let unitToAssign = this.activeUnit !== 'none' ? this.activeUnit : 'none';

        // Auto-inherit unit from previous step if relevant
        if (unitToAssign === 'none' && this.session.steps.length > 0) {
            const lastStep = this.session.steps[this.session.steps.length - 1];
            if (lastStep.unit && lastStep.unit !== 'none') {
                unitToAssign = lastStep.unit;
            }
        }

        const newStep = this.session.addStep({
            title: '',
            rawExpression: raw,
            unit: unitToAssign
        });

        this._saveSessionToStorage();
        this.renderAllCards();

        // Scroll to newly added card
        setTimeout(() => {
            if (this.dom.tapeContainer) {
                this.dom.tapeContainer.scrollTo({
                    top: this.dom.tapeContainer.scrollHeight,
                    behavior: 'smooth'
                });
            }
        }, 60);

        this.showToast(`Step ${newStep.variableName} calculated`, 'success');
        this.clearActiveInput();
        this.setDraftMode();
    }

    // =========================================================================
    // 4. Inline Card Editing & Reactive Update
    // =========================================================================

    commitInlineExpressionEdit(stepIndex, newExpression) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        const step = this.session.steps[stepIndex];
        const trimmed = (newExpression || '').trim();

        if (step.rawExpression === trimmed) return;

        const snapshotBefore = this.session.steps.map((s) => ({
            value: s.evaluatedValue,
            valid: s.isValid,
            error: s.errorMessage
        }));

        step.rawExpression = trimmed;
        this.session.recalculate();
        this._saveSessionToStorage();

        const affectedIndices = [];
        this.session.steps.forEach((s, idx) => {
            const before = snapshotBefore[idx];
            if (
                before.value !== s.evaluatedValue ||
                before.valid !== s.isValid ||
                before.error !== s.errorMessage
            ) {
                affectedIndices.push(idx);
            }
        });

        if (!affectedIndices.includes(stepIndex)) {
            affectedIndices.push(stepIndex);
        }

        this.updateCardsSurgically(affectedIndices);

        if (affectedIndices.length > 1) {
            this.showToast(`Cascade calculations updated (${affectedIndices.length} steps)`, 'success');
        } else {
            this.showToast(`Step ${step.variableName} calculated`, 'success');
        }
    }

    commitInlineTitleEdit(stepIndex, newTitle) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        this.session.steps[stepIndex].title = (newTitle || '').trim();
        this._saveSessionToStorage();
    }

    // =========================================================================
    // 5. Card Actions: Delete & Clipboard Copy
    // =========================================================================

    deleteStep(stepIndex) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        const step = this.session.steps[stepIndex];
        const varName = step.variableName;

        this.session.removeStep(stepIndex);
        this._saveSessionToStorage();
        this.renderAllCards();
        this.setDraftMode();

        this.showToast(`Step ${varName} deleted`, 'info');
    }

    copyStepValue(stepIndex) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        const step = this.session.steps[stepIndex];

        if (!step.isValid || step.evaluatedValue === null || Number.isNaN(step.evaluatedValue)) {
            this.showToast('Selected step has no valid result to copy', 'error');
            return;
        }

        const valueToCopy = String(step.evaluatedValue);
        if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
            navigator.clipboard.writeText(valueToCopy)
                .then(() => {
                    this.showToast(`Value of ${step.variableName} (${formatLabNumber(step.evaluatedValue)}) copied to clipboard`, 'success');
                })
                .catch(() => {
                    this._fallbackCopyText(valueToCopy);
                });
        } else {
            this._fallbackCopyText(valueToCopy);
        }
    }

    _fallbackCopyText(text) {
        const ta = document.createElement('textarea');
        ta.value = text;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        try {
            document.execCommand('copy');
            this.showToast('Value copied to clipboard', 'success');
        } catch (_err) {
            this.showToast('Unable to access clipboard', 'error');
        }
        ta.remove();
    }

    // =========================================================================
    // 6. Multiple Sessions Management
    // =========================================================================

    /**
     * Creates a new blank calculation tape, saving the old one first.
     */
    createNewSession() {
        // Save current session first so nothing is lost
        this._saveSessionToStorage();

        // Instantiate new clean session
        this.session = new CalculationSession({
            sessionTitle: 'Untitled Lab Tape'
        });

        // Save new session immediately
        this._saveSessionToStorage();

        if (this.dom.sessionTitleInput) {
            this.dom.sessionTitleInput.value = this.session.sessionTitle;
        }

        this.renderAllCards();
        this.setDraftMode();
        this.showToast('New calculation tape created', 'info');
    }

    /**
     * Opens the Sessions History modal to load or switch between tapes.
     */
    openSessionsHistory() {
        this._saveSessionToStorage();

        openSessionsHistoryModal(
            this.session,
            (loadedSession) => {
                this.session = loadedSession;
                this.session.recalculate();
                this._saveSessionToStorage();

                if (this.dom.sessionTitleInput) {
                    this.dom.sessionTitleInput.value = this.session.sessionTitle;
                }

                this.renderAllCards();
                this.setDraftMode();
            },
            {
                onNewSession: () => this.createNewSession(),
                onToast: (msg, type) => this.showToast(msg, type)
            }
        );
    }

    // =========================================================================
    // 7. Event Bindings: Keypad, Top Bar, and Card Interactions
    // =========================================================================

    _bindKeypadEvents() {
        if (!this.dom.keypadEl) return;

        this.dom.keypadEl.addEventListener('click', (e) => {
            const btn = e.target.closest('.key-btn');
            if (!btn) return;

            // Direct insertion (digits, operators, parentheses)
            if (btn.dataset.insert) {
                this.appendToken(btn.dataset.insert);
                return;
            }

            const action = btn.dataset.action;
            switch (action) {
                case 'calculate':
                    this.executeCalculation();
                    break;
                case 'backspace':
                    this.backspace();
                    break;
                case 'clear-input':
                    this.clearActiveInput();
                    break;
                case 'toggle-log':
                    if (this.isLogBase10) {
                        this.appendToken('log(');
                    } else {
                        this.appendToken('ln(');
                    }
                    this.isLogBase10 = !this.isLogBase10;
                    if (this.dom.logKeyLabel) {
                        this.dom.logKeyLabel.textContent = this.isLogBase10 ? 'log' : 'ln';
                    }
                    break;
                case 'insert-prev': {
                    let prevToken = 'R1';
                    if (this.activeStepIndex > 0) {
                        prevToken = `R${this.activeStepIndex}`;
                    } else if (this.session.steps.length > 0) {
                        prevToken = `R${this.session.steps.length}`;
                    }
                    this.appendToken(prevToken);
                    break;
                }
                case 'negate':
                    if (this.activeExpression) {
                        this.activeExpression = `(-1 * (${this.activeExpression}))`;
                    } else {
                        this.activeExpression = '-';
                    }
                    this._updateLiveDisplay();
                    break;
                case 'pick-const':
                    this.openConstantsModal();
                    break;
                case 'pick-unit': {
                    const targetIdx = this.activeStepIndex >= 0 ? this.activeStepIndex : this.session.steps.length - 1;
                    const curUnit = targetIdx >= 0 ? this.session.steps[targetIdx]?.unit : this.activeUnit;
                    openUnitSelector(targetIdx, curUnit, (u) => {
                        this.activeUnit = u;
                        if (targetIdx >= 0 && this.session.steps[targetIdx]) {
                            this.session.steps[targetIdx].unit = u;
                            this._saveSessionToStorage();
                            this.updateCardsSurgically([targetIdx]);
                        }
                    });
                    break;
                }
                case 'edit-title': {
                    const targetIdx = this.activeStepIndex >= 0 ? this.activeStepIndex : this.session.steps.length - 1;
                    if (targetIdx >= 0 && this.session.steps[targetIdx]) {
                        const titleInput = this.dom.tapeContainer?.querySelector(`[data-edit-title="${targetIdx}"]`);
                        if (titleInput) {
                            titleInput.focus();
                            titleInput.select();
                        }
                    }
                    break;
                }
            }
        });

        // Toggle Keypad Collapse
        const toggleBtn = document.getElementById('btnToggleKeypad');
        if (toggleBtn) {
            toggleBtn.addEventListener('click', () => {
                this.dom.bottomDock?.classList.toggle('collapsed');
            });
        }
    }

    _bindTapeContainerEvents() {
        if (!this.dom.tapeContainer) return;

        this.dom.tapeContainer.addEventListener('click', (e) => {
            const deleteBtn = e.target.closest('[data-delete-step]');
            if (deleteBtn) {
                const idx = parseInt(deleteBtn.dataset.deleteStep, 10);
                this.deleteStep(idx);
                return;
            }

            const copyBtn = e.target.closest('[data-copy-step]');
            if (copyBtn) {
                const idx = parseInt(copyBtn.dataset.copyStep, 10);
                this.copyStepValue(idx);
                return;
            }

            const varBadge = e.target.closest('[data-click-var]');
            if (varBadge) {
                const varToken = varBadge.dataset.clickVar;
                this.appendToken(varToken);
                this.showToast(`Variable ${varToken} inserted`, 'info', 1200);
                return;
            }

            const valDisplay = e.target.closest('[data-click-val]');
            if (valDisplay) {
                const varToken = valDisplay.dataset.clickVal;
                this.appendToken(varToken);
                this.showToast(`Variable ${varToken} inserted`, 'info', 1200);
                return;
            }

            const unitBtn = e.target.closest('[data-unit-step]');
            if (unitBtn) {
                const idx = parseInt(unitBtn.dataset.unitStep, 10);
                const currentUnit = this.session.steps[idx]?.unit || 'none';
                openUnitSelector(idx, currentUnit, (selectedUnit) => {
                    if (this.session.steps[idx]) {
                        this.session.steps[idx].unit = selectedUnit;
                        this._saveSessionToStorage();
                        this.updateCardsSurgically([idx]);
                    }
                });
                return;
            }

            const bodyEl = e.target.closest('[data-card-body]');
            if (bodyEl && !e.target.closest('[contenteditable="true"]')) {
                const idx = parseInt(bodyEl.dataset.cardBody, 10);
                this.targetExistingStep(idx);
            }
        });

        this.dom.tapeContainer.addEventListener('input', (e) => {
            const titleInput = e.target.closest('[data-edit-title]');
            if (titleInput) {
                const idx = parseInt(titleInput.dataset.editTitle, 10);
                this.commitInlineTitleEdit(idx, titleInput.value);
            }
        });

        this.dom.tapeContainer.addEventListener('keydown', (e) => {
            const exprEl = e.target.closest('[data-edit-expr]');
            if (exprEl && e.key === 'Enter') {
                e.preventDefault();
                exprEl.blur();
            }
        });

        this.dom.tapeContainer.addEventListener('blur', (e) => {
            const exprEl = e.target.closest('[data-edit-expr]');
            if (exprEl) {
                const idx = parseInt(exprEl.dataset.editExpr, 10);
                this.commitInlineExpressionEdit(idx, exprEl.innerText);
            }
        }, true);
    }

    _bindTopBarActions() {
        if (this.dom.sessionTitleInput) {
            this.dom.sessionTitleInput.addEventListener('input', (e) => {
                this.session.sessionTitle = e.target.value;
                this._saveSessionToStorage();
            });
        }

        // Back to Dashboard
        document.getElementById('btnBackToDashboard')?.addEventListener('click', () => {
            if (window.AndroidBridge && typeof window.AndroidBridge.closeCalculator === 'function') {
                window.AndroidBridge.closeCalculator();
            } else if (window.history.length > 1) {
                window.history.back();
            } else {
                window.location.href = 'index.html';
            }
        });

        // New Session
        document.getElementById('btnNewSession')?.addEventListener('click', () => {
            if (this.session.steps.length === 0 || confirm('Create a new calculation tape? Current tape will be saved to your History.')) {
                this.createNewSession();
            }
        });

        // Clear All
        document.getElementById('btnClearAll')?.addEventListener('click', () => {
            if (confirm('Clear all steps from this calculation tape?')) {
                this.session.clearSteps();
                this._saveSessionToStorage();
                this.renderAllCards();
                this.setDraftMode();
                this.showToast('Calculation tape cleared', 'info');
            }
        });

        // History of Sessions
        document.getElementById('btnHistory')?.addEventListener('click', () => {
            this.openSessionsHistory();
        });

        // Export Dialog
        document.getElementById('btnExport')?.addEventListener('click', () => {
            openExportActionSheet(this.session, {
                onToast: (msg, type) => this.showToast(msg, type)
            });
        });
    }

    _bindModals() {
        const constModal = document.getElementById('constModal');
        if (constModal) {
            constModal.addEventListener('click', (e) => {
                const btn = e.target.closest('[data-insert-const]');
                if (btn) {
                    const cToken = btn.dataset.insertConst;
                    this.appendToken(cToken);
                    this.closeModal('constModal');
                    this.showToast(`Constant ${cToken} inserted`, 'info', 1200);
                }
            });
        }

        // Generic close triggers
        document.querySelectorAll('[data-close-modal]').forEach((b) => {
            b.addEventListener('click', () => this.closeModal(b.dataset.closeModal));
        });

        document.querySelectorAll('.modal-backdrop').forEach((m) => {
            m.addEventListener('click', (e) => {
                if (e.target === m) this.closeModal(m.id);
            });
        });
    }

    openConstantsModal() {
        this.openModal('constModal');
    }

    openModal(id) {
        document.getElementById(id)?.classList.add('open');
    }

    closeModal(id) {
        document.getElementById(id)?.classList.remove('open');
    }

    _handleGlobalKeyDown(e) {
        if (document.activeElement?.tagName === 'INPUT' || document.activeElement?.tagName === 'TEXTAREA' || document.activeElement?.getAttribute('contenteditable') === 'true') {
            return;
        }

        if (e.key >= '0' && e.key <= '9') {
            this.appendToken(e.key);
        } else if (['+', '-', '*', '/', '(', ')', '.', '^'].includes(e.key)) {
            this.appendToken(e.key);
        } else if (e.key === 'Backspace') {
            this.backspace();
        } else if (e.key === 'Enter') {
            e.preventDefault();
            this.executeCalculation();
        } else if (e.key === 'Escape') {
            this.closeModal('constModal');
            this.closeModal('exportModal');
            closeUnitSelector();
        }
    }
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

export function initLabCalculator(options = {}) {
    if (window.__labCalcControllerInstance) {
        return window.__labCalcControllerInstance;
    }
    const controller = new LabCalcController(options);
    controller.init();
    window.__labCalcControllerInstance = controller;
    return controller;
}

if (typeof window !== 'undefined') {
    window.LabCalcController = LabCalcController;
    window.initLabCalculator = initLabCalculator;

    const autoBoot = () => {
        if (!window.__labCalcControllerInstance && document.getElementById('calcTapeContainer')) {
            initLabCalculator();
        }
    };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', autoBoot);
    } else {
        autoBoot();
    }
}

export default LabCalcController;
