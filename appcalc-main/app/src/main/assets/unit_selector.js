/**
 * unit_selector.js
 * 
 * Production-ready ES6 Module for the "Lab Unit Selector" component
 * in the Smart Lab Tape Calculator (LabCalc Pro).
 * 
 * 100% English Language.
 * 
 * Features:
 * - Dynamic bottom-sheet / centered responsive modal.
 * - Categorized library: Mass, Volume, Concentration, Energy, Pressure, Special.
 * - Custom arbitrary unit input (e.g., "drops/min", "rpm", "g/L").
 * - Persistent "Recent Units" tracker (remembers last 4 units via localStorage).
 * - Real-time unit search/filter input.
 * - Accessible keyboard navigation & mobile touch optimization.
 * 
 * @module unit_selector
 */

// =============================================================================
// 1. Categorized Unit Library
// =============================================================================

export const RECENT_UNITS_KEY = 'labcalc_recent_units';
export const DEFAULT_RECENT_UNITS = ['g/mol', 'M (mol/L)', 'mL', 'mol'];

export const UNIT_CATEGORIES = Object.freeze([
    {
        id: 'mass',
        nameEn: 'Mass & Weight',
        icon: '⚖️',
        units: [
            { value: 'g', label: 'g (grams)', desc: 'Grams' },
            { value: 'mg', label: 'mg (milligrams)', desc: 'Milligrams' },
            { value: 'µg', label: 'µg (micrograms)', desc: 'Micrograms' },
            { value: 'kg', label: 'kg (kilograms)', desc: 'Kilograms' },
            { value: 'lb', label: 'lb (pounds)', desc: 'Pounds' }
        ]
    },
    {
        id: 'volume',
        nameEn: 'Volume & Capacity',
        icon: '🧪',
        units: [
            { value: 'mL', label: 'mL (milliliters)', desc: 'Milliliters' },
            { value: 'L', label: 'L (liters)', desc: 'Liters' },
            { value: 'µL', label: 'µL (microliters)', desc: 'Microliters' },
            { value: 'cm³', label: 'cm³ (cubic centimeters)', desc: 'Cubic centimeters' }
        ]
    },
    {
        id: 'conc',
        nameEn: 'Concentration & Substance',
        icon: '🔬',
        units: [
            { value: 'mol', label: 'mol (moles)', desc: 'Amount of substance' },
            { value: 'mmol', label: 'mmol (millimoles)', desc: 'Millimoles' },
            { value: 'µmol', label: 'µmol (micromoles)', desc: 'Micromoles' },
            { value: 'M (mol/L)', label: 'M (mol/L)', desc: 'Molarity' },
            { value: 'mM', label: 'mM (millimolar)', desc: 'Millimolar' },
            { value: 'µM', label: 'µM (micromolar)', desc: 'Micromolar' },
            { value: 'N (Normal)', label: 'N (Normality)', desc: 'Equivalents per liter' },
            { value: 'ppm', label: 'ppm (parts per million)', desc: 'Mass / volume ratio' },
            { value: 'ppb', label: 'ppb (parts per billion)', desc: 'Ultra-trace ratio' },
            { value: '% (w/v)', label: '% (w/v)', desc: 'Weight / volume percent' },
            { value: '% (w/w)', label: '% (w/w)', desc: 'Weight / weight percent' },
            { value: '% (v/v)', label: '% (v/v)', desc: 'Volume / volume percent' }
        ]
    },
    {
        id: 'energy',
        nameEn: 'Thermodynamics & Energy',
        icon: '🔥',
        units: [
            { value: 'J', label: 'J (Joules)', desc: 'Joules' },
            { value: 'kJ', label: 'kJ (kilojoules)', desc: 'Kilojoules' },
            { value: 'kJ/mol', label: 'kJ/mol', desc: 'Enthalpy / Bond energy' },
            { value: 'cal', label: 'cal (calories)', desc: 'Calories' },
            { value: 'kcal', label: 'kcal (kilocalories)', desc: 'Kilocalories' },
            { value: 'K', label: 'K (Kelvin)', desc: 'Absolute temperature' },
            { value: '°C', label: '°C (Celsius)', desc: 'Degrees Celsius' }
        ]
    },
    {
        id: 'pressure',
        nameEn: 'Pressure & Physical',
        icon: '🧭',
        units: [
            { value: 'atm', label: 'atm (atmosphere)', desc: 'Standard atmosphere' },
            { value: 'bar', label: 'bar', desc: 'Bar' },
            { value: 'mmHg / Torr', label: 'mmHg / Torr', desc: 'Millimeters of mercury' },
            { value: 'Pa', label: 'Pa (Pascals)', desc: 'Pascals' },
            { value: 'kPa', label: 'kPa (kilopascals)', desc: 'Kilopascals' }
        ]
    },
    {
        id: 'special',
        nameEn: 'Dimensionless & Special',
        icon: '✨',
        units: [
            { value: 'none', label: 'none (dimensionless)', desc: 'Pure ratio or dimensionless value' },
            { value: 'pH', label: 'pH', desc: 'Acidity / Basicity' },
            { value: '%', label: '% (percent)', desc: 'Percentage' },
            { value: 'g/mol', label: 'g/mol (molar mass)', desc: 'Standard molar mass' }
        ]
    }
]);

export const ALL_PREDEFINED_UNITS = UNIT_CATEGORIES.flatMap((c) => c.units.map((u) => u.value));

// =============================================================================
// 2. Storage Helpers: Recent Units
// =============================================================================

export function getRecentUnits() {
    try {
        if (typeof localStorage === 'undefined') return [...DEFAULT_RECENT_UNITS];
        const raw = localStorage.getItem(RECENT_UNITS_KEY);
        if (!raw) return [...DEFAULT_RECENT_UNITS];
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed) && parsed.length > 0) {
            return parsed.slice(0, 4);
        }
    } catch (_err) {}
    return [...DEFAULT_RECENT_UNITS];
}

export function addRecentUnit(unit) {
    if (!unit || typeof unit !== 'string') return;
    const clean = unit.trim();
    if (!clean) return;

    try {
        if (typeof localStorage === 'undefined') return;
        const current = getRecentUnits().filter((u) => u.toLowerCase() !== clean.toLowerCase());
        current.unshift(clean);
        const updated = current.slice(0, 4);
        localStorage.setItem(RECENT_UNITS_KEY, JSON.stringify(updated));
    } catch (_err) {}
}

// =============================================================================
// 3. Modal DOM Structure & Component State
// =============================================================================

export class LabUnitSelectorModal {
    constructor() {
        this.isOpen = false;
        this.currentStepId = null;
        this.currentUnit = 'none';
        this.onSelectCallback = null;
        this.searchQuery = '';
        this.activeCategory = 'all';

        this.modalEl = null;
        this._handleKeyDown = this._handleKeyDown.bind(this);
    }

    ensureMounted() {
        if (this.modalEl && document.body.contains(this.modalEl)) {
            return;
        }

        const existing = document.getElementById('labUnitSelectorModal');
        if (existing) {
            this.modalEl = existing;
            this._bindEvents();
            return;
        }

        const modalMarkup = document.createElement('div');
        modalMarkup.id = 'labUnitSelectorModal';
        modalMarkup.className = 'modal-backdrop unit-selector-backdrop';
        modalMarkup.setAttribute('aria-hidden', 'true');
        modalMarkup.setAttribute('role', 'dialog');
        modalMarkup.setAttribute('aria-modal', 'true');
        modalMarkup.setAttribute('aria-labelledby', 'unitModalTitle');

        modalMarkup.innerHTML = `
            <div class="modal-dialog unit-selector-dialog">
                <!-- Header -->
                <div class="modal-header">
                    <div class="modal-title" id="unitModalTitle">
                        <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
                            <path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path>
                            <polyline points="3.27 6.96 12 12.01 20.73 6.96"></polyline>
                            <line x1="12" y1="22.08" x2="12" y2="12"></line>
                        </svg>
                        <span>Select Laboratory Unit</span>
                    </div>
                    <button class="modal-close-btn" id="unitModalCloseBtn" aria-label="Close">✕</button>
                </div>

                <!-- Search Input Bar -->
                <div class="unit-search-bar">
                    <div class="unit-search-container">
                        <svg class="unit-search-icon" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
                            <circle cx="11" cy="11" r="8"></circle>
                            <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                        </svg>
                        <input 
                            type="text" 
                            id="unitSearchInput" 
                            class="unit-search-input" 
                            placeholder="Search units (e.g. mL, mol, g/mol, ppm, °C)..." 
                            dir="ltr"
                            autocomplete="off"
                        />
                        <button class="unit-search-clear-btn" id="unitSearchClearBtn" aria-label="Clear search">✕</button>
                    </div>
                </div>

                <!-- Recent Units Strip -->
                <div class="unit-recent-container" id="unitRecentContainer">
                    <div class="unit-recent-label">
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <polyline points="12 8 12 12 14 14"></polyline>
                            <path d="M3.05 11a9 9 0 1 1 .5 4m-.5 5v-5h5"></path>
                        </svg>
                        <span>Recent Units:</span>
                    </div>
                    <div class="unit-recent-chips" id="unitRecentChips"></div>
                </div>

                <!-- Category Tabs Navigation -->
                <div class="unit-tabs-nav" id="unitTabsNav" role="tablist">
                    <button class="unit-tab-btn active" data-tab="all" role="tab" aria-selected="true">
                        <span>All Units</span>
                    </button>
                    ${UNIT_CATEGORIES.map(
                        (cat) => `
                        <button class="unit-tab-btn" data-tab="${cat.id}" role="tab" aria-selected="false">
                            <span class="unit-tab-icon">${cat.icon}</span>
                            <span>${cat.nameEn}</span>
                        </button>
                    `
                    ).join('')}
                </div>

                <!-- Scrollable Body with Categorized Units -->
                <div class="unit-modal-body" id="unitModalBody">
                    <!-- Dynamic Units Grid rendered by JS -->
                </div>

                <!-- Custom Unit Input Row -->
                <div class="unit-custom-footer">
                    <div class="unit-custom-label">Custom Unit:</div>
                    <div class="unit-custom-group">
                        <input 
                            type="text" 
                            id="customUnitInput" 
                            class="unit-custom-input" 
                            placeholder="e.g. drops/min, rpm, g/L, nm..." 
                            dir="ltr"
                            autocomplete="off"
                        />
                        <button id="btnApplyCustomUnit" class="btn-apply-custom">
                            <span>Apply Unit</span>
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
                                <polyline points="20 6 9 17 4 12"></polyline>
                            </svg>
                        </button>
                    </div>
                </div>
            </div>
        `;

        document.body.appendChild(modalMarkup);
        this.modalEl = modalMarkup;
        this._bindEvents();
    }

    _bindEvents() {
        if (!this.modalEl) return;

        this.modalEl.addEventListener('click', (e) => {
            if (e.target === this.modalEl) {
                this.close();
            }
        });

        const closeBtn = this.modalEl.querySelector('#unitModalCloseBtn');
        if (closeBtn) {
            closeBtn.addEventListener('click', () => this.close());
        }

        const searchInput = this.modalEl.querySelector('#unitSearchInput');
        const clearBtn = this.modalEl.querySelector('#unitSearchClearBtn');

        if (searchInput) {
            searchInput.addEventListener('input', (e) => {
                this.searchQuery = e.target.value.trim().toLowerCase();
                clearBtn?.classList.toggle('visible', this.searchQuery.length > 0);
                this.renderUnitsGrid();
            });

            searchInput.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') {
                    const firstChip = this.modalEl.querySelector('.unit-selectable-chip');
                    if (firstChip) {
                        this.selectUnit(firstChip.dataset.unitValue);
                    } else if (searchInput.value.trim()) {
                        this.selectUnit(searchInput.value.trim());
                    }
                }
            });
        }

        if (clearBtn) {
            clearBtn.addEventListener('click', () => {
                if (searchInput) {
                    searchInput.value = '';
                    searchInput.focus();
                }
                this.searchQuery = '';
                clearBtn.classList.remove('visible');
                this.renderUnitsGrid();
            });
        }

        const tabsNav = this.modalEl.querySelector('#unitTabsNav');
        if (tabsNav) {
            tabsNav.addEventListener('click', (e) => {
                const btn = e.target.closest('.unit-tab-btn');
                if (!btn) return;
                this.activeCategory = btn.dataset.tab;
                tabsNav.querySelectorAll('.unit-tab-btn').forEach((b) => {
                    const isActive = b.dataset.tab === this.activeCategory;
                    b.classList.toggle('active', isActive);
                    b.setAttribute('aria-selected', isActive ? 'true' : 'false');
                });
                this.renderUnitsGrid();
            });
        }

        const bodyEl = this.modalEl.querySelector('#unitModalBody');
        if (bodyEl) {
            bodyEl.addEventListener('click', (e) => {
                const chip = e.target.closest('.unit-selectable-chip');
                if (chip) {
                    const val = chip.dataset.unitValue;
                    this.selectUnit(val);
                }
            });
        }

        const recentEl = this.modalEl.querySelector('#unitRecentChips');
        if (recentEl) {
            recentEl.addEventListener('click', (e) => {
                const chip = e.target.closest('.unit-recent-chip');
                if (chip) {
                    this.selectUnit(chip.dataset.unitValue);
                }
            });
        }

        const customInput = this.modalEl.querySelector('#customUnitInput');
        const applyBtn = this.modalEl.querySelector('#btnApplyCustomUnit');

        const handleCustomSubmit = () => {
            const val = customInput?.value?.trim();
            if (val) {
                this.selectUnit(val);
            }
        };

        if (applyBtn) {
            applyBtn.addEventListener('click', handleCustomSubmit);
        }

        if (customInput) {
            customInput.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') {
                    handleCustomSubmit();
                }
            });
        }
    }

    renderRecentUnits() {
        const recentChipsContainer = this.modalEl?.querySelector('#unitRecentChips');
        if (!recentChipsContainer) return;

        const recents = getRecentUnits();
        if (recents.length === 0) {
            this.modalEl.querySelector('#unitRecentContainer')?.classList.add('hidden');
            return;
        }

        this.modalEl.querySelector('#unitRecentContainer')?.classList.remove('hidden');
        recentChipsContainer.innerHTML = recents
            .map((unit) => {
                const isSelected = this.isUnitMatch(unit, this.currentUnit);
                return `
                <button class="unit-recent-chip ${isSelected ? 'selected' : ''}" data-unit-value="${escapeHtml(unit)}" title="Recent unit">
                    <span>${escapeHtml(unit)}</span>
                </button>
            `;
            })
            .join('');
    }

    isUnitMatch(u1, u2) {
        if (!u1 || !u2) return false;
        const norm1 = u1.toLowerCase().trim();
        const norm2 = u2.toLowerCase().trim();
        return norm1 === norm2;
    }

    renderUnitsGrid() {
        const bodyEl = this.modalEl?.querySelector('#unitModalBody');
        if (!bodyEl) return;

        const query = this.searchQuery;
        const categoryFilter = this.activeCategory;

        let categoriesToRender = UNIT_CATEGORIES;
        if (categoryFilter !== 'all') {
            categoriesToRender = UNIT_CATEGORIES.filter((c) => c.id === categoryFilter);
        }

        let html = '';
        let totalUnitsMatched = 0;

        for (const cat of categoriesToRender) {
            let matchedUnits = cat.units;
            if (query) {
                matchedUnits = cat.units.filter((u) => {
                    return (
                        u.value.toLowerCase().includes(query) ||
                        u.label.toLowerCase().includes(query) ||
                        u.desc.toLowerCase().includes(query)
                    );
                });
            }

            if (matchedUnits.length === 0) continue;
            totalUnitsMatched += matchedUnits.length;

            html += `
                <section class="unit-category-section" data-cat-id="${cat.id}">
                    <div class="unit-category-header">
                        <span class="unit-cat-icon">${cat.icon}</span>
                        <h4 class="unit-cat-title">${cat.nameEn}</h4>
                    </div>
                    <div class="unit-chips-flow">
                        ${matchedUnits
                            .map((unit) => {
                                const isSelected = this.isUnitMatch(unit.value, this.currentUnit);
                                return `
                                <button 
                                    class="unit-selectable-chip ${isSelected ? 'selected' : ''}" 
                                    data-unit-value="${escapeHtml(unit.value)}"
                                    title="${escapeHtml(unit.desc)}"
                                >
                                    <span class="unit-chip-val" dir="ltr">${escapeHtml(unit.value)}</span>
                                    <span class="unit-chip-desc">${escapeHtml(unit.desc)}</span>
                                </button>
                            `;
                            })
                            .join('')}
                    </div>
                </section>
            `;
        }

        if (totalUnitsMatched === 0) {
            html = `
                <div class="unit-empty-search">
                    <div class="unit-empty-search-icon">🔍</div>
                    <div class="unit-empty-search-text">No standard units found matching "${escapeHtml(query)}".</div>
                    <div class="unit-empty-search-sub">You can apply this term as a <strong>custom unit</strong> in the box below.</div>
                </div>
            `;
            const customInput = this.modalEl.querySelector('#customUnitInput');
            if (customInput && !customInput.value.trim()) {
                customInput.value = this.searchQuery;
            }
        }

        bodyEl.innerHTML = html;
    }

    _handleKeyDown(e) {
        if (!this.isOpen) return;

        if (e.key === 'Escape') {
            e.preventDefault();
            this.close();
            return;
        }

        if (e.key === 'ArrowRight' || e.key === 'ArrowLeft' || e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            const chips = Array.from(this.modalEl.querySelectorAll('.unit-selectable-chip, .unit-recent-chip'));
            if (chips.length === 0) return;

            const activeElement = document.activeElement;
            const currentIndex = chips.indexOf(activeElement);

            if (currentIndex === -1) {
                if (activeElement !== this.modalEl.querySelector('#unitSearchInput')) {
                    chips[0].focus();
                }
            } else {
                let nextIndex = currentIndex;
                if (e.key === 'ArrowRight' || e.key === 'ArrowDown') {
                    nextIndex = (currentIndex + 1) % chips.length;
                } else {
                    nextIndex = (currentIndex - 1 + chips.length) % chips.length;
                }
                chips[nextIndex]?.focus();
                e.preventDefault();
            }
        }
    }

    open(stepId, currentUnit = 'none', onSelectCallback = null) {
        this.ensureMounted();

        this.currentStepId = stepId;
        this.currentUnit = currentUnit || 'none';
        this.onSelectCallback = onSelectCallback;
        this.searchQuery = '';
        this.activeCategory = 'all';

        const searchInput = this.modalEl.querySelector('#unitSearchInput');
        if (searchInput) searchInput.value = '';
        const customInput = this.modalEl.querySelector('#customUnitInput');
        if (customInput) customInput.value = '';
        this.modalEl.querySelector('#unitSearchClearBtn')?.classList.remove('visible');

        this.modalEl.querySelectorAll('.unit-tab-btn').forEach((b) => {
            const isAll = b.dataset.tab === 'all';
            b.classList.toggle('active', isAll);
            b.setAttribute('aria-selected', isAll ? 'true' : 'false');
        });

        this.renderRecentUnits();
        this.renderUnitsGrid();

        this.isOpen = true;
        this.modalEl.classList.add('open');
        this.modalEl.setAttribute('aria-hidden', 'false');

        window.addEventListener('keydown', this._handleKeyDown);

        setTimeout(() => {
            if (window.innerWidth > 600 && searchInput) {
                searchInput.focus();
            }
        }, 150);
    }

    selectUnit(unit) {
        if (!unit) return;
        const normalized = unit === 'none' || unit.startsWith('None') ? 'none' : unit.trim();

        if (normalized !== 'none') {
            addRecentUnit(normalized);
        }

        this._updateCardBadgeInDOM(normalized);

        if (typeof this.onSelectCallback === 'function') {
            try {
                this.onSelectCallback(normalized, this.currentStepId);
            } catch (err) {
                console.error('[UnitSelector] Error in select callback:', err);
            }
        }

        this.close();
    }

    close() {
        if (!this.isOpen) return;
        this.isOpen = false;
        if (this.modalEl) {
            this.modalEl.classList.remove('open');
            this.modalEl.setAttribute('aria-hidden', 'true');
        }
        window.removeEventListener('keydown', this._handleKeyDown);
    }

    _updateCardBadgeInDOM(unit) {
        if (this.currentStepId === null || this.currentStepId === undefined) return;
        const card = document.querySelector(`[data-card-index="${this.currentStepId}"]`);
        if (!card) return;

        const unitBadge = card.querySelector('.unit-badge');
        if (unitBadge) {
            unitBadge.textContent = unit !== 'none' ? unit : 'none';
        }

        const resultUnit = card.querySelector('.result-unit');
        if (resultUnit) {
            if (unit !== 'none') {
                resultUnit.textContent = unit;
                resultUnit.style.display = 'inline-block';
            } else {
                resultUnit.style.display = 'none';
            }
        }
    }
}

export const unitSelectorModal = new LabUnitSelectorModal();

export function openUnitSelector(stepId, currentUnit = 'none', onSelectCallback = null) {
    unitSelectorModal.open(stepId, currentUnit, onSelectCallback);
}

export function closeUnitSelector() {
    unitSelectorModal.close();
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

if (typeof window !== 'undefined') {
    window.LabUnitSelector = {
        open: openUnitSelector,
        close: closeUnitSelector,
        UNIT_CATEGORIES,
        getRecentUnits,
        addRecentUnit,
        DEFAULT_RECENT_UNITS
    };
    window.openUnitSelector = openUnitSelector;
    window.closeUnitSelector = closeUnitSelector;
}

export default {
    openUnitSelector,
    closeUnitSelector,
    UNIT_CATEGORIES,
    getRecentUnits,
    addRecentUnit,
    DEFAULT_RECENT_UNITS
};
