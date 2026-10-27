/**
 * lab_calc_controller.js
 * 
 * Production-ready ES6 Interactive Controller for the "Smart Lab Tape Calculator"
 * in LabCalc Pro. Connects UI elements, the reactive Math Engine (lab_calc_engine.js),
 * and the Lab Unit Selector (unit_selector.js).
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
    storage,
    openExportActionSheet,
    openSessionsHistoryModal,
    exportToLabReportPDF,
    exportToMarkdown,
    exportToCSV
} from './lab_calc_storage_export.js';

const STORAGE_SESSION_KEY = 'labcalc_pro_tape_session';

/**
 * Controller class coordinating the Tape Calculator UI, reactive cascade updates,
 * keypad input stream, constants menu, unit selection, and toast notifications.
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
        this.isAutoPromptUnit = true; // Auto prompt unit modal upon pressing '='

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
            // Default authentic Chemistry titration lab preparation session
            this.session = new CalculationSession({
                sessionTitle: this.dom.sessionTitleInput?.value || 'تهیه محلول و استوکیومتری آزمایشگاهی',
                steps: [
                    {
                        title: 'جرم مولی پتاسیم پرمنگنات (KMnO4)',
                        rawExpression: '39.098 + 54.938 + (4 * 15.999)',
                        unit: 'g/mol'
                    },
                    {
                        title: 'مول مورد نیاز برای 500 میلی‌لیتر محلول 0.02M',
                        rawExpression: '0.02 * 0.500',
                        unit: 'mol'
                    },
                    {
                        title: 'جرم لازم بر حسب گرم (R1 * R2)',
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
     * Persists session to IndexedDB (debounced 500ms) and localStorage backup.
     * @private
     */
    _saveSessionToStorage() {
        if (!this.session) return;

        // 1. Debounced IndexedDB persistence (LabCalc_Database / calculator_sessions)
        try {
            storage.scheduleAutoSave(this.session, 500);
        } catch (_idbErr) {
            console.warn('[LabCalcController] IDB schedule auto-save error:', _idbErr);
        }

        // 2. Synchronous fast fallback to localStorage
        try {
            if (typeof localStorage !== 'undefined') {
                localStorage.setItem(STORAGE_SESSION_KEY, JSON.stringify(this.session.toJSON()));
            }
        } catch (_err) {
            // Safe ignore for storage quota limits
        }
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
     * Constructs a single DOM card element for a step.
     * @private
     */
    _createCardElement(step, index) {
        const card = document.createElement('article');
        const isActive = index === this.activeStepIndex;
        const hasError = !step.isValid;

        card.className = `tape-card ${isActive ? 'active-step' : ''} ${hasError ? 'has-error' : ''}`;
        card.dataset.stepIndex = index;
        card.dataset.stepId = step.id;

        const displayResult = !step.isValid 
            ? `خطا: ${step.errorMessage || 'محاسبه نامعتبر'}`
            : (step.evaluatedValue !== null ? formatLabNumber(step.evaluatedValue) : '—');

        const unitDisplay = step.unit && step.unit !== 'none' ? step.unit : 'انتخاب واحد';

        card.innerHTML = `
            <header class="card-header">
                <span class="var-badge clickable" data-click-var="${step.variableName}" title="لمس جهت درج ${step.variableName} در فرمول فعلی">
                    ${step.variableName}
                </span>
                <input 
                    type="text" 
                    class="card-title-input" 
                    value="${escapeHtml(step.title || '')}" 
                    placeholder="عنوان مرحله (اختیاری)..."
                    data-edit-title="${index}"
                    aria-label="عنوان مرحله ${step.variableName}"
                />
                <button class="card-btn-copy" data-copy-step="${index}" title="کپی کردن نتیجه ${step.variableName}" aria-label="کپی">
                    <svg viewBox="0 0 24 24"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"></rect><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path></svg>
                </button>
                <button class="card-btn-delete" data-delete-step="${index}" title="حذف این مرحله" aria-label="حذف">✕</button>
            </header>
            <div class="card-body" data-card-body="${index}">
                <div class="expression-row">
                    <div 
                        class="expr-text" 
                        dir="ltr" 
                        contenteditable="true" 
                        spellcheck="false"
                        data-edit-expr="${index}"
                        title="جهت ویرایش فرمول کلیک کنید"
                    >${escapeHtml(step.rawExpression || '')}</div>
                </div>
                <div class="result-row">
                    <span class="equals-sign">=</span>
                    <div class="result-display clickable" data-click-val="${step.variableName}" title="لمس جهت درج ${step.variableName} در فرمول">
                        <span class="result-number" dir="ltr">${displayResult}</span>
                    </div>
                </div>
            </div>
            <footer class="card-footer">
                <button class="unit-badge-btn ${step.unit !== 'none' ? 'has-unit' : ''}" data-unit-step="${index}" title="انتخاب یا تغییر واحد">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <circle cx="12" cy="12" r="10"></circle>
                        <polyline points="12 6 12 12 16 14"></polyline>
                    </svg>
                    <span class="unit-text">${escapeHtml(unitDisplay)}</span>
                </button>
                <div class="card-actions-right">
                    <button class="use-next-btn" data-use-ref="${step.variableName}" title="استفاده از ${step.variableName} در مرحله بعد">
                        <svg viewBox="0 0 24 24">
                            <polyline points="9 18 15 12 9 6"></polyline>
                        </svg>
                        <span>ارجاع به ${step.variableName}</span>
                    </button>
                </div>
            </footer>
        `;

        return card;
    }

    /**
     * Renders empty state card when tape has 0 steps.
     * @private
     */
    _renderEmptyState() {
        this.dom.tapeContainer.innerHTML = `
            <div class="tape-empty-state">
                <div class="empty-state-icon">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <rect x="4" y="2" width="16" height="20" rx="2"></rect>
                        <line x1="8" y1="6" x2="16" y2="6"></line>
                        <line x1="8" y1="10" x2="16" y2="10"></line>
                        <line x1="8" y1="14" x2="12" y2="14"></line>
                    </svg>
                </div>
                <div class="empty-state-title">نوار محاسبات آزمایشگاه خالی است</div>
                <div class="empty-state-desc">اولین فرمول یا آزمایش خود را با صفحه‌کلید پایین وارد کرده و کلید محاسبه (=) را لمس کنید.</div>
                <button class="btn-primary-start" id="btnStartFirstStep">
                    <span>+ شروع مرحله اول</span>
                </button>
            </div>
        `;

        document.getElementById('btnStartFirstStep')?.addEventListener('click', () => {
            this.setDraftMode();
            this.dom.keypadEl?.scrollIntoView({ behavior: 'smooth' });
        });
    }

    /**
     * Performs a surgical DOM update on existing cards without destroying DOM nodes.
     * Flashes changed cards with a subtle green/cyan indicator.
     * 
     * @param {Set<number>|Array<number>} affectedIndices List of step indices that changed value.
     */
    updateCardsSurgically(affectedIndices = []) {
        if (!this.dom.tapeContainer) return;
        const affectedSet = new Set(affectedIndices);

        this.session.steps.forEach((step, idx) => {
            const card = this.dom.tapeContainer.querySelector(`[data-step-index="${idx}"]`);
            if (!card) return;

            // Update error state
            card.classList.toggle('has-error', !step.isValid);

            // Update formula text if not currently focused
            const exprEl = card.querySelector(`[data-edit-expr="${idx}"]`);
            if (exprEl && document.activeElement !== exprEl) {
                exprEl.textContent = step.rawExpression || '';
            }

            // Update result value
            const resEl = card.querySelector('.result-number');
            if (resEl) {
                const display = !step.isValid 
                    ? `خطا: ${step.errorMessage || 'محاسبه نامعتبر'}`
                    : (step.evaluatedValue !== null ? formatLabNumber(step.evaluatedValue) : '—');
                resEl.textContent = display;
            }

            // Update unit
            const unitText = card.querySelector('.unit-text');
            if (unitText) {
                unitText.textContent = step.unit && step.unit !== 'none' ? step.unit : 'انتخاب واحد';
            }

            // Flash visual feedback if changed
            if (affectedSet.has(idx)) {
                card.classList.remove('flash-recalc');
                // Force reflow
                void card.offsetWidth;
                card.classList.add('flash-recalc');
            }
        });
    }

    // =========================================================================
    // 2. Draft Mode, Active Target & Formula Stream
    // =========================================================================

    /**
     * Puts input into draft mode for a new step at the end of the tape.
     */
    setDraftMode() {
        this.activeStepIndex = -1;
        const nextNum = this.session.steps.length + 1;
        const nextVar = `R${nextNum}`;

        if (this.dom.targetBadge) {
            this.dom.targetBadge.textContent = nextVar;
            this.dom.targetBadge.classList.remove('editing-existing');
        }

        // Unhighlight any existing card
        this.dom.tapeContainer?.querySelectorAll('.tape-card').forEach((c) => {
            c.classList.remove('active-step');
        });

        this.activeExpression = '';
        this._updateLiveDisplay();
        this._updatePrevTokenLabel();
    }

    /**
     * Targets an existing card for editing via the bottom dock.
     * @param {number} index
     */
    targetExistingStep(index) {
        if (index < 0 || index >= this.session.steps.length) return;
        this.activeStepIndex = index;
        const step = this.session.steps[index];

        if (this.dom.targetBadge) {
            this.dom.targetBadge.textContent = step.variableName;
            this.dom.targetBadge.classList.add('editing-existing');
        }

        this.activeExpression = step.rawExpression || '';
        this.activeUnit = step.unit || 'none';

        // Highlight card
        this.dom.tapeContainer?.querySelectorAll('.tape-card').forEach((c, i) => {
            c.classList.toggle('active-step', i === index);
        });

        this._updateLiveDisplay();
        this._updatePrevTokenLabel();
    }

    /**
     * Appends a string token to the active formula input and updates preview.
     * @param {string} token
     */
    appendToken(token) {
        if (!token) return;
        this.activeExpression += token;
        this._updateLiveDisplay();
    }

    /**
     * Removes the last character or symbol from the active formula input.
     */
    backspace() {
        if (!this.activeExpression) return;
        this.activeExpression = this.activeExpression.slice(0, -1);
        this._updateLiveDisplay();
    }

    /**
     * Clears the current active formula input.
     */
    clearActiveInput() {
        this.activeExpression = '';
        this._updateLiveDisplay();
    }

    /**
     * Updates live formula display and computes real-time evaluation preview.
     * @private
     */
    _updateLiveDisplay() {
        if (this.dom.formulaDisplay) {
            this.dom.formulaDisplay.textContent = this.activeExpression;
        }

        // Auto-scroll formula container horizontally to end
        if (this.dom.formulaContainer) {
            this.dom.formulaContainer.scrollLeft = this.dom.formulaContainer.scrollWidth;
        }

        const trimmed = this.activeExpression.trim();
        if (!trimmed) {
            if (this.dom.livePreviewVal) this.dom.livePreviewVal.textContent = '—';
            this.dom.livePreviewBadge?.classList.remove('error');
            return;
        }

        try {
            const scope = this.session.getVariableMap();
            const evaluated = evaluateExpression(trimmed, scope);
            if (this.dom.livePreviewVal) {
                this.dom.livePreviewVal.textContent = formatLabNumber(evaluated);
            }
            this.dom.livePreviewBadge?.classList.remove('error');
        } catch (_err) {
            if (this.dom.livePreviewVal) {
                this.dom.livePreviewVal.textContent = 'خطا';
            }
            this.dom.livePreviewBadge?.classList.add('error');
        }
    }

    /**
     * Updates the PREV label on the keypad to reflect previous variable name.
     * @private
     */
    _updatePrevTokenLabel() {
        if (!this.dom.prevVarLabel) return;
        const total = this.session.steps.length;
        if (this.activeStepIndex > 0) {
            this.dom.prevVarLabel.textContent = `R${this.activeStepIndex}`;
        } else if (this.activeStepIndex === 0) {
            this.dom.prevVarLabel.textContent = 'R1';
        } else if (total > 0) {
            this.dom.prevVarLabel.textContent = `R${total}`;
        } else {
            this.dom.prevVarLabel.textContent = 'R1';
        }
    }

    // =========================================================================
    // 3. Calculation & Step Creation Flow (Req 2)
    // =========================================================================

    /**
     * Triggered when '=' is pressed.
     * 1. Evaluates current formula.
     * 2. Creates/updates step with sequential variable name (R1, R2, ...).
     * 3. Prompts the unit selector modal.
     * 4. Renders card and auto-scrolls.
     * 5. Clears active input for next step.
     */
    executeCalculation() {
        const raw = this.activeExpression.trim();
        if (!raw) {
            this.showToast('لطفاً ابتدا فرمول یا مقداری برای محاسبه وارد کنید', 'info');
            return;
        }

        if (this.activeStepIndex >= 0 && this.activeStepIndex < this.session.steps.length) {
            // Updating an existing step
            const targetIndex = this.activeStepIndex;
            const step = this.session.steps[targetIndex];
            const oldVal = step.evaluatedValue;

            step.rawExpression = raw;
            const summary = this.session.recalculate();
            this._saveSessionToStorage();

            this.updateCardsSurgically([targetIndex]);
            this.showToast(`مرحله ${step.variableName} به‌روزرسانی شد`, 'success');

            // Move to next step or draft mode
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

        const newStepIndex = this.session.steps.length - 1;

        // Auto-prompt unit selector modal for scientific completeness
        if (this.isAutoPromptUnit) {
            setTimeout(() => {
                openUnitSelector(newStepIndex, newStep.unit, (selectedUnit) => {
                    if (this.session.steps[newStepIndex]) {
                        this.session.steps[newStepIndex].unit = selectedUnit;
                        this.activeUnit = selectedUnit;
                        this._saveSessionToStorage();
                        this.updateCardsSurgically([newStepIndex]);
                    }
                });
            }, 180);
        }

        this.showToast(`مرحله ${newStep.variableName} محاسبه شد`, 'success');
        this.clearActiveInput();
        this.setDraftMode();
    }

    // =========================================================================
    // 4. Inline Card Editing & Reactive Update (Req 3)
    // =========================================================================

    /**
     * Handles inline expression edit completion.
     * Updates dependent downstream cards without a full DOM re-render.
     * 
     * @param {number} stepIndex
     * @param {string} newExpression
     */
    commitInlineExpressionEdit(stepIndex, newExpression) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        const step = this.session.steps[stepIndex];
        const trimmed = (newExpression || '').trim();

        if (step.rawExpression === trimmed) return; // No change

        // Snapshot previous values of all steps to detect which ones changed
        const snapshotBefore = this.session.steps.map((s) => ({
            value: s.evaluatedValue,
            valid: s.isValid,
            error: s.errorMessage
        }));

        step.rawExpression = trimmed;
        this.session.recalculate();
        this._saveSessionToStorage();

        // Determine which cards were affected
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

        // Always include edited card in flash feedback
        if (!affectedIndices.includes(stepIndex)) {
            affectedIndices.push(stepIndex);
        }

        this.updateCardsSurgically(affectedIndices);

        if (affectedIndices.length > 1) {
            this.showToast(`محاسبات زنجیره‌ای به‌روزرسانی شد (${affectedIndices.length} مرحله)`, 'success');
        } else {
            this.showToast(`مرحله ${step.variableName} محاسبه شد`, 'success');
        }
    }

    /**
     * Updates card title inline.
     * @param {number} stepIndex
     * @param {string} newTitle
     */
    commitInlineTitleEdit(stepIndex, newTitle) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        this.session.steps[stepIndex].title = (newTitle || '').trim();
        this._saveSessionToStorage();
    }

    // =========================================================================
    // 5. Card Actions: Delete & Clipboard Copy (Req 4)
    // =========================================================================

    /**
     * Deletes a step, re-indexes variables, recalculates dependencies, and re-renders.
     * @param {number} stepIndex
     */
    deleteStep(stepIndex) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        const step = this.session.steps[stepIndex];
        const varName = step.variableName;

        this.session.removeStep(stepIndex);
        this._saveSessionToStorage();
        this.renderAllCards();
        this.setDraftMode();

        this.showToast(`مرحله ${varName} حذف شد`, 'info');
    }

    /**
     * Copies step evaluated result to system clipboard.
     * @param {number} stepIndex
     */
    copyStepValue(stepIndex) {
        if (stepIndex < 0 || stepIndex >= this.session.steps.length) return;
        const step = this.session.steps[stepIndex];

        if (!step.isValid || step.evaluatedValue === null || Number.isNaN(step.evaluatedValue)) {
            this.showToast('مرحله انتخاب شده نتیجه معتبری ندارد', 'error');
            return;
        }

        const valueToCopy = String(step.evaluatedValue);
        if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
            navigator.clipboard.writeText(valueToCopy)
                .then(() => {
                    this.showToast(`مقدار ${step.variableName} (${formatLabNumber(step.evaluatedValue)}) در حافظه کپی شد`, 'success');
                })
                .catch(() => {
                    this._fallbackCopyText(valueToCopy);
                });
        } else {
            this._fallbackCopyText(valueToCopy);
        }
    }

    /**
     * Fallback clipboard copy via textarea element.
     * @private
     */
    _fallbackCopyText(text) {
        const ta = document.createElement('textarea');
        ta.value = text;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        try {
            document.execCommand('copy');
            this.showToast('مقدار در حافظه کپی شد', 'success');
        } catch (_err) {
            this.showToast('عدم دسترسی به حافظه موقت (Clipboard)', 'error');
        }
        ta.remove();
    }

    // =========================================================================
    // 6. Event Bindings: Keypad, Top Bar, and Card Interactions
    // =========================================================================

    /**
     * Binds keypad tap interactions.
     * @private
     */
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

            // Keypad actions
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
                        const step = this.session.steps[targetIdx];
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

    /**
     * Binds tape container delegated clicks and inline edits.
     * @private
     */
    _bindTapeContainerEvents() {
        if (!this.dom.tapeContainer) return;

        // Delegated clicks
        this.dom.tapeContainer.addEventListener('click', (e) => {
            // Delete button (✕)
            const deleteBtn = e.target.closest('[data-delete-step]');
            if (deleteBtn) {
                const idx = parseInt(deleteBtn.dataset.deleteStep, 10);
                this.deleteStep(idx);
                return;
            }

            // Copy button
            const copyBtn = e.target.closest('[data-copy-step]');
            if (copyBtn) {
                const idx = parseInt(copyBtn.dataset.copyStep, 10);
                this.copyStepValue(idx);
                return;
            }

            // Clicking Variable Badge or Result Value directly inserts identifier (e.g. R1, R2) into active expression!
            const varBadge = e.target.closest('[data-click-var]');
            if (varBadge) {
                const varToken = varBadge.dataset.clickVar;
                this.appendToken(varToken);
                this.showToast(`متغیر ${varToken} درج شد`, 'info', 1200);
                return;
            }

            const valDisplay = e.target.closest('[data-click-val]');
            if (valDisplay) {
                const varToken = valDisplay.dataset.clickVal;
                this.appendToken(varToken);
                this.showToast(`متغیر ${varToken} درج شد`, 'info', 1200);
                return;
            }

            // "Use in next step" button
            const useRefBtn = e.target.closest('[data-use-ref]');
            if (useRefBtn) {
                const varToken = useRefBtn.dataset.useRef;
                this.appendToken(`${varToken} * `);
                this.showToast(`ارجاع به ${varToken} درج شد`, 'info', 1200);
                return;
            }

            // Unit button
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

            // Card body click targets step
            const bodyEl = e.target.closest('[data-card-body]');
            if (bodyEl && !e.target.closest('[contenteditable="true"]')) {
                const idx = parseInt(bodyEl.dataset.cardBody, 10);
                this.targetExistingStep(idx);
            }
        });

        // Inline Title Input
        this.dom.tapeContainer.addEventListener('input', (e) => {
            const titleInput = e.target.closest('[data-edit-title]');
            if (titleInput) {
                const idx = parseInt(titleInput.dataset.editTitle, 10);
                this.commitInlineTitleEdit(idx, titleInput.value);
            }
        });

        // Inline Expression Contenteditable blur and enter handling
        this.dom.tapeContainer.addEventListener('keydown', (e) => {
            const exprEl = e.target.closest('[data-edit-expr]');
            if (exprEl && e.key === 'Enter') {
                e.preventDefault();
                exprEl.blur(); // Triggers blur listener to commit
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

    /**
     * Binds top bar control buttons.
     * @private
     */
    _bindTopBarActions() {
        // Session Title
        if (this.dom.sessionTitleInput) {
            this.dom.sessionTitleInput.addEventListener('input', (e) => {
                this.session.sessionTitle = e.target.value;
                this._saveSessionToStorage();
            });
        }

        // Back to Dashboard (Android Bridge, Web History, or SPA)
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
            if (confirm('جلسه محاسباتی جدید ایجاد شود؟ تمام مراحل پاک خواهند شد.')) {
                localStorage.removeItem(STORAGE_SESSION_KEY);
                this.session = new CalculationSession({
                    sessionTitle: 'جلسه محاسباتی آزمایشگاه'
                });
                this._saveSessionToStorage();
                this.renderAllCards();
                this.setDraftMode();
                this.showToast('جلسه محاسباتی جدید آماده است', 'info');
            }
        });

        // Clear All
        document.getElementById('btnClearAll')?.addEventListener('click', () => {
            if (confirm('تمام مراحل نوار محاسبات پاک شوند؟')) {
                this.session.clearSteps();
                this._saveSessionToStorage();
                this.renderAllCards();
                this.setDraftMode();
                this.showToast('نوار محاسبات پاکسازی شد', 'info');
            }
        });

        // History of Sessions (IndexedDB)
        document.getElementById('btnHistory')?.addEventListener('click', () => {
            openSessionsHistoryModal(
                this.session,
                (loadedSession) => {
                    this.session = loadedSession;
                    if (this.dom.sessionTitleInput) {
                        this.dom.sessionTitleInput.value = this.session.sessionTitle;
                    }
                    this._saveSessionToStorage();
                    this.renderAllCards();
                    this.setDraftMode();
                },
                {
                    onToast: (msg, type) => this.showToast(msg, type)
                }
            );
        });

        // Multi-format Export Action Sheet (PDF, Markdown, CSV)
        document.getElementById('btnExport')?.addEventListener('click', () => {
            openExportActionSheet(this.session, {
                onToast: (msg, type) => this.showToast(msg, type)
            });
        });
    }

    /**
     * Binds constants picker modal and export dialogs.
     * @private
     */
    _bindModals() {
        const constModal = document.getElementById('constModal');
        if (constModal) {
            constModal.addEventListener('click', (e) => {
                const btn = e.target.closest('[data-insert-const]');
                if (btn) {
                    const cToken = btn.dataset.insertConst;
                    this.appendToken(cToken);
                    this.closeModal('constModal');
                    this.showToast(`ثابت علمی ${cToken} درج شد`, 'info', 1200);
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

    /**
     * Opens scientific constants modal.
     */
    openConstantsModal() {
        this.openModal('constModal');
    }

    /**
     * Generates markdown summary and opens export modal.
     */
    openExportModal() {
        let md = `# ${this.session.sessionTitle || 'نوار محاسبات آزمایشگاه'}\n`;
        md += `تاریخ ثبت: ${new Date(this.session.updatedAt).toLocaleString('fa-IR')}\n\n`;
        md += `| متغیر | عنوان آزمایش / مرحله | فرمول محاسباتی | نتیجه | واحد |\n`;
        md += `| :---: | :--- | :---: | :---: | :---: |\n`;

        this.session.steps.forEach((s) => {
            md += `| **${s.variableName}** | ${s.title || '—'} | \`${s.rawExpression || '—'}\` | **${s.formattedResult}** | ${s.unit !== 'none' ? s.unit : '—'} |\n`;
        });

        const textarea = document.getElementById('exportTextarea');
        if (textarea) textarea.value = md;

        this.openModal('exportModal');
    }

    openModal(id) {
        document.getElementById(id)?.classList.add('open');
    }

    closeModal(id) {
        document.getElementById(id)?.classList.remove('open');
    }

    /**
     * Handles physical hardware / desktop keyboard input.
     * @private
     */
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

// Helper to escape HTML characters in dynamic strings
function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

/**
 * Convenience entry point to instantiate and boot the calculator controller.
 * @param {Object} [options]
 * @returns {LabCalcController}
 */
export function initLabCalculator(options = {}) {
    const controller = new LabCalcController(options);
    controller.init();
    return controller;
}

// Global browser window attachment for Android WebViews
if (typeof window !== 'undefined') {
    window.LabCalcController = LabCalcController;
    window.initLabCalculator = initLabCalculator;
}

export default LabCalcController;
