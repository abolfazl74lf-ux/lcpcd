/**
 * Top Publishers Scientific Deep-Search Hub for LabCalc Pro
 * Standalone Component & Query Generator Engine
 */

(function (root, factory) {
    if (typeof define === 'function' && define.amd) {
        define([], factory);
    } else if (typeof module === 'object' && module.exports) {
        module.exports = factory();
    } else {
        root.PublisherSearchHub = factory();
    }
}(typeof self !== 'undefined' ? self : this, function () {
    'use strict';

    const STORAGE_KEY_HISTORY = 'labcalc_deepsearch_history';
    const STORAGE_KEY_MODE = 'labcalc_deepsearch_mode'; // 'dork' | 'direct'
    const MAX_HISTORY = 5;

    // Default suggestions if user history is empty
    const DEFAULT_SUGGESTIONS = [
        'hydrogel crosslinking',
        'organocatalysis',
        'metal-organic framework',
        'asymmetric synthesis',
        'perovskite solar cells'
    ];

    const PUBLISHERS = [
        {
            id: 'sciencedirect',
            name: 'ScienceDirect / Elsevier',
            shortName: 'ScienceDirect',
            icon: '🧪',
            tag: 'Elsevier',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#EA580C',
                badgeText: '#FFFFFF',
                hoverBorder: '#EA580C'
            },
            getUrl: function (query, mode) {
                if (mode === 'dork') {
                    return `https://www.google.com/search?q=${encodeURIComponent(query + ' site:sciencedirect.com')}`;
                }
                return `https://www.sciencedirect.com/search?qs=${encodeURIComponent(query)}`;
            }
        },
        {
            id: 'acs',
            name: 'ACS Publications',
            shortName: 'ACS Pubs',
            icon: '🔬',
            tag: 'American Chem Society',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#2563EB',
                badgeText: '#FFFFFF',
                hoverBorder: '#2563EB'
            },
            getUrl: function (query, mode) {
                if (mode === 'dork') {
                    return `https://www.google.com/search?q=${encodeURIComponent(query + ' site:pubs.acs.org')}`;
                }
                return `https://pubs.acs.org/action/doSearch?AllField=${encodeURIComponent(query)}`;
            }
        },
        {
            id: 'wiley',
            name: 'Wiley Online Library',
            shortName: 'Wiley',
            icon: '📑',
            tag: 'John Wiley & Sons',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#7C3AED',
                badgeText: '#FFFFFF',
                hoverBorder: '#7C3AED'
            },
            getUrl: function (query, mode) {
                if (mode === 'dork') {
                    return `https://www.google.com/search?q=${encodeURIComponent(query + ' site:onlinelibrary.wiley.com')}`;
                }
                return `https://onlinelibrary.wiley.com/action/doSearch?AllField=${encodeURIComponent(query)}`;
            }
        },
        {
            id: 'springer_nature',
            name: 'SpringerLink / Nature',
            shortName: 'Springer Nature',
            icon: '🌿',
            tag: 'Nature & Springer',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#059669',
                badgeText: '#FFFFFF',
                hoverBorder: '#059669'
            },
            getUrl: function (query, mode) {
                if (mode === 'dork') {
                    return `https://www.google.com/search?q=${encodeURIComponent(query + ' site:springer.com OR site:nature.com')}`;
                }
                return `https://link.springer.com/search?query=${encodeURIComponent(query)}`;
            }
        },
        {
            id: 'rsc',
            name: 'RSC (Royal Society of Chem)',
            shortName: 'RSC Pubs',
            icon: '⚛️',
            tag: 'Royal Soc Chemistry',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#0284C7',
                badgeText: '#FFFFFF',
                hoverBorder: '#0284C7'
            },
            getUrl: function (query, mode) {
                if (mode === 'dork') {
                    return `https://www.google.com/search?q=${encodeURIComponent(query + ' site:pubs.rsc.org')}`;
                }
                return `https://pubs.rsc.org/en/results?searchtext=${encodeURIComponent(query)}`;
            }
        },
        {
            id: 'pubmed',
            name: 'PubMed / NCBI',
            shortName: 'PubMed',
            icon: '🌐',
            tag: 'NIH / NLM',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#0D9488',
                badgeText: '#FFFFFF',
                hoverBorder: '#0D9488'
            },
            getUrl: function (query) {
                return `https://pubmed.ncbi.nlm.nih.gov/?term=${encodeURIComponent(query)}`;
            }
        },
        {
            id: 'scholar',
            name: 'Google Scholar',
            shortName: 'Scholar',
            icon: '🎓',
            tag: 'Citations & Index',
            theme: {
                bg: '#FFFFFF',
                border: '#E2E8F0',
                text: '#0F172A',
                badgeBg: '#4F46E5',
                badgeText: '#FFFFFF',
                hoverBorder: '#4F46E5'
            },
            getUrl: function (query) {
                return `https://scholar.google.com/scholar?q=${encodeURIComponent(query)}`;
            }
        }
    ];

    class PublisherSearchHub {
        /**
         * @param {Object} options
         * @param {string|HTMLElement} options.container - Container selector or DOM element
         * @param {Function} [options.onQueryExecuted] - Optional callback
         */
        constructor(options = {}) {
            this.container = typeof options.container === 'string'
                ? document.querySelector(options.container)
                : (options.container || null);

            this.onQueryExecuted = options.onQueryExecuted || null;

            // Load persisted search mode ('dork' or 'direct')
            this.mode = localStorage.getItem(STORAGE_KEY_MODE) || 'dork';

            // History from localStorage
            this.history = this.loadHistory();

            if (this.container) {
                this.render();
            }
        }

        loadHistory() {
            try {
                const stored = localStorage.getItem(STORAGE_KEY_HISTORY);
                if (stored) {
                    const parsed = JSON.parse(stored);
                    if (Array.isArray(parsed) && parsed.length > 0) {
                        return parsed.slice(0, MAX_HISTORY);
                    }
                }
            } catch (e) {
                console.warn('Could not read deep-search history:', e);
            }
            return [...DEFAULT_SUGGESTIONS];
        }

        saveHistory(query) {
            const trimmed = (query || '').trim();
            if (!trimmed) return;

            // Remove duplicates
            const updated = [trimmed, ...this.history.filter(item => item.toLowerCase() !== trimmed.toLowerCase())]
                .slice(0, MAX_HISTORY);

            this.history = updated;
            try {
                localStorage.setItem(STORAGE_KEY_HISTORY, JSON.stringify(updated));
            } catch (e) {
                console.warn('Could not save deep-search history:', e);
            }
            this.renderHistoryTags();
        }

        clearHistory() {
            this.history = [];
            try {
                localStorage.removeItem(STORAGE_KEY_HISTORY);
            } catch (e) {}
            this.renderHistoryTags();
        }

        setMode(newMode) {
            this.mode = newMode === 'direct' ? 'direct' : 'dork';
            try {
                localStorage.setItem(STORAGE_KEY_MODE, this.mode);
            } catch (e) {}
            this.updateModeUI();
        }

        getQuery() {
            const input = this.container?.querySelector('.deepsearch-input');
            return input ? input.value.trim() : '';
        }

        setQuery(text) {
            const input = this.container?.querySelector('.deepsearch-input');
            if (input) {
                input.value = text;
                this.toggleClearButton(text.length > 0);
                input.focus();
            }
        }

        toggleClearButton(show) {
            const clearBtn = this.container?.querySelector('.deepsearch-clear-btn');
            if (clearBtn) {
                clearBtn.style.display = show ? 'flex' : 'none';
            }
        }

        executeSearch(publisherId) {
            const query = this.getQuery();
            if (!query) {
                this.flashInputWarning();
                return;
            }

            const publisher = PUBLISHERS.find(p => p.id === publisherId);
            if (!publisher) return;

            const url = publisher.getUrl(query, this.mode);
            this.saveHistory(query);

            if (this.onQueryExecuted) {
                this.onQueryExecuted({ query, publisher, mode: this.mode, url });
            }

            window.open(url, '_blank', 'noopener,noreferrer');
        }

        executeSearchAll() {
            const query = this.getQuery();
            if (!query) {
                this.flashInputWarning();
                return;
            }

            const confirmModal = this.container?.querySelector('.deepsearch-confirm-modal');
            if (confirmModal) {
                confirmModal.classList.add('active');
            } else {
                this.proceedSearchAll(query);
            }
        }

        proceedSearchAll(query) {
            // Top 3 target databases: ScienceDirect, ACS Publications, Google Scholar
            const topPublishers = [
                PUBLISHERS.find(p => p.id === 'sciencedirect'),
                PUBLISHERS.find(p => p.id === 'acs'),
                PUBLISHERS.find(p => p.id === 'scholar')
            ].filter(Boolean);

            this.saveHistory(query);

            topPublishers.forEach((pub, index) => {
                const url = pub.getUrl(query, this.mode);
                // Stagger slightly so mobile browsers don't suppress multiple popups
                setTimeout(() => {
                    window.open(url, '_blank', 'noopener,noreferrer');
                }, index * 120);
            });
        }

        flashInputWarning() {
            const inputWrapper = this.container?.querySelector('.deepsearch-bar-wrapper');
            const input = this.container?.querySelector('.deepsearch-input');
            if (inputWrapper) {
                inputWrapper.classList.add('shake-warning');
                setTimeout(() => inputWrapper.classList.remove('shake-warning'), 600);
            }
            if (input) {
                input.focus();
            }
        }

        render() {
            if (!this.container) return;

            this.container.innerHTML = `
                <div class="deepsearch-hub-card">
                    <!-- Hub Header -->
                    <div class="deepsearch-header">
                        <div class="deepsearch-title-group">
                            <span class="deepsearch-icon-badge">🌐</span>
                            <div>
                                <h3 class="deepsearch-heading">Top Publishers Scientific Deep-Search Hub</h3>
                                <p class="deepsearch-subheading">One-click targeted scientific query indexing & publisher retrieval</p>
                            </div>
                        </div>

                        <!-- Mode Toggle -->
                        <div class="deepsearch-mode-selector" title="Switch between Google site: filtering and direct publisher search">
                            <button type="button" class="mode-btn ${this.mode === 'dork' ? 'active' : ''}" data-mode="dork">
                                <span>Google Dork (site:...)</span>
                            </button>
                            <button type="button" class="mode-btn ${this.mode === 'direct' ? 'active' : ''}" data-mode="direct">
                                <span>Direct Internal</span>
                            </button>
                        </div>
                    </div>

                    <!-- Search Input Bar -->
                    <div class="deepsearch-bar-wrapper">
                        <div class="deepsearch-search-icon">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                                <circle cx="11" cy="11" r="8"></circle>
                                <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                            </svg>
                        </div>
                        <input 
                            type="text" 
                            class="deepsearch-input" 
                            placeholder="Enter keywords, compound, reaction (e.g., hydrogel crosslinking)..."
                            autocomplete="off"
                            spellcheck="false"
                        />
                        <button type="button" class="deepsearch-clear-btn" title="Clear input" style="display: none;">
                            &times;
                        </button>
                    </div>

                    <!-- Recent Searches / History Tags -->
                    <div class="deepsearch-history-row">
                        <div class="history-label">
                            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <circle cx="12" cy="12" r="10"></circle>
                                <polyline points="12 6 12 12 16 14"></polyline>
                            </svg>
                            <span>Recent / Quick:</span>
                        </div>
                        <div class="deepsearch-history-tags" id="deepsearch_tags_container"></div>
                        <button type="button" class="clear-history-link" title="Clear history">Clear</button>
                    </div>

                    <!-- Publisher Chips Grid -->
                    <div class="deepsearch-publishers-grid">
                        ${PUBLISHERS.map(pub => `
                            <button 
                                type="button" 
                                class="publisher-chip-btn" 
                                data-publisher-id="${pub.id}"
                                style="--chip-bg: ${pub.theme.bg}; --chip-border: ${pub.theme.border}; --chip-text: ${pub.theme.text};"
                            >
                                <span class="pub-icon">${pub.icon}</span>
                                <div class="pub-details">
                                    <span class="pub-name">${pub.shortName}</span>
                                    <span class="pub-tag" style="background: ${pub.theme.badgeBg}; color: ${pub.theme.badgeText};">${pub.tag}</span>
                                </div>
                                <svg class="pub-external-arrow" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
                                    <path d="M7 17L17 7M17 7H7M17 7V17"/>
                                </svg>
                            </button>
                        `).join('')}

                        <!-- Search All / Multi-Tab Button -->
                        <button type="button" class="publisher-chip-btn search-all-chip-btn">
                            <span class="pub-icon">⚡</span>
                            <div class="pub-details">
                                <span class="pub-name">Search Top 3 (Multi-Tab)</span>
                                <span class="pub-tag multi-tag">Elsevier + ACS + Scholar</span>
                            </div>
                            <svg class="pub-external-arrow" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
                                <path d="M7 17L17 7M17 7H7M17 7V17"/>
                            </svg>
                        </button>
                    </div>

                    <!-- Confirmation Modal for Multi-Tab -->
                    <div class="deepsearch-confirm-modal">
                        <div class="confirm-modal-box">
                            <div class="confirm-modal-header">
                                <span style="font-size: 22px;">⚡</span>
                                <h4>Open Top 3 Scientific Databases?</h4>
                            </div>
                            <p>This will simultaneously launch ScienceDirect, ACS Publications, and Google Scholar in 3 separate tabs for your current search query.</p>
                            <div class="confirm-modal-actions">
                                <button type="button" class="btn-modal-cancel">Cancel</button>
                                <button type="button" class="btn-modal-confirm">Launch All 3 Tabs</button>
                            </div>
                        </div>
                    </div>
                </div>
            `;

            this.injectStyles();
            this.bindEvents();
            this.renderHistoryTags();
            this.updateModeUI();
        }

        renderHistoryTags() {
            const container = this.container?.querySelector('#deepsearch_tags_container');
            if (!container) return;

            container.innerHTML = '';
            if (this.history.length === 0) {
                container.innerHTML = '<span class="no-history-hint">No recent searches</span>';
                return;
            }

            this.history.forEach(item => {
                const tag = document.createElement('span');
                tag.className = 'history-chip';
                tag.textContent = item;
                tag.title = `Click to search "${item}"`;
                tag.addEventListener('click', () => {
                    this.setQuery(item);
                });
                container.appendChild(tag);
            });
        }

        updateModeUI() {
            const buttons = this.container?.querySelectorAll('.mode-btn');
            buttons?.forEach(btn => {
                const isSelected = btn.dataset.mode === this.mode;
                btn.classList.toggle('active', isSelected);
            });

            // Update placeholder note if desired
            const input = this.container?.querySelector('.deepsearch-input');
            if (input) {
                if (this.mode === 'dork') {
                    input.setAttribute('title', 'Google Dork Mode: query will be formatted with site:<publisher_domain>');
                } else {
                    input.setAttribute('title', 'Direct Mode: query will be submitted to the publisher\'s internal search engine');
                }
            }
        }

        bindEvents() {
            const input = this.container.querySelector('.deepsearch-input');
            const clearBtn = this.container.querySelector('.deepsearch-clear-btn');
            const modeBtns = this.container.querySelectorAll('.mode-btn');
            const publisherBtns = this.container.querySelectorAll('.publisher-chip-btn[data-publisher-id]');
            const searchAllBtn = this.container.querySelector('.search-all-chip-btn');
            const clearHistoryLink = this.container.querySelector('.clear-history-link');

            // Modal elements
            const modal = this.container.querySelector('.deepsearch-confirm-modal');
            const modalCancel = this.container.querySelector('.btn-modal-cancel');
            const modalConfirm = this.container.querySelector('.btn-modal-confirm');

            input?.addEventListener('input', () => {
                this.toggleClearButton(input.value.length > 0);
            });

            input?.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') {
                    e.preventDefault();
                    // By default on enter, trigger Scholar or ScienceDirect
                    this.executeSearch('sciencedirect');
                }
            });

            clearBtn?.addEventListener('click', () => {
                if (input) {
                    input.value = '';
                    this.toggleClearButton(false);
                    input.focus();
                }
            });

            modeBtns.forEach(btn => {
                btn.addEventListener('click', () => {
                    this.setMode(btn.dataset.mode);
                });
            });

            publisherBtns.forEach(btn => {
                btn.addEventListener('click', () => {
                    this.executeSearch(btn.dataset.publisherId);
                });
            });

            searchAllBtn?.addEventListener('click', () => {
                this.executeSearchAll();
            });

            modalCancel?.addEventListener('click', () => {
                modal?.classList.remove('active');
            });

            modalConfirm?.addEventListener('click', () => {
                modal?.classList.remove('active');
                const query = this.getQuery();
                if (query) {
                    this.proceedSearchAll(query);
                }
            });

            clearHistoryLink?.addEventListener('click', () => {
                this.clearHistory();
            });
        }

        injectStyles() {
            if (document.getElementById('deepsearch_hub_styles')) return;

            const style = document.createElement('style');
            style.id = 'deepsearch_hub_styles';
            style.textContent = `
                .deepsearch-hub-card {
                    background: #FFFFFF;
                    border: 1px solid #E2E8F0;
                    border-radius: 16px;
                    padding: 20px;
                    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05), 0 10px 15px -3px rgba(0, 0, 0, 0.03);
                    position: relative;
                    margin-bottom: 20px;
                    box-sizing: border-box;
                    color: #0F172A;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                }

                .deepsearch-header {
                    display: flex;
                    align-items: center;
                    justify-content: space-between;
                    flex-wrap: wrap;
                    gap: 12px;
                    margin-bottom: 16px;
                }

                .deepsearch-title-group {
                    display: flex;
                    align-items: center;
                    gap: 12px;
                }

                .deepsearch-icon-badge {
                    width: 40px;
                    height: 40px;
                    background: #E0F2FE;
                    border: 1px solid #BAE6FD;
                    border-radius: 12px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    font-size: 20px;
                    flex-shrink: 0;
                }

                .deepsearch-heading {
                    margin: 0;
                    font-size: 16px;
                    font-weight: 700;
                    color: #0F172A;
                    letter-spacing: -0.2px;
                }

                .deepsearch-subheading {
                    margin: 2px 0 0 0;
                    font-size: 12px;
                    color: #64748B;
                }

                /* Mode Selector Toggle */
                .deepsearch-mode-selector {
                    display: inline-flex;
                    background: #F1F5F9;
                    padding: 3px;
                    border-radius: 10px;
                    border: 1px solid #E2E8F0;
                }

                .mode-btn {
                    background: transparent;
                    border: none;
                    color: #64748B;
                    font-size: 12px;
                    font-weight: 600;
                    padding: 6px 12px;
                    border-radius: 8px;
                    cursor: pointer;
                    transition: all 0.18s ease;
                }

                .mode-btn:hover {
                    color: #0F172A;
                }

                .mode-btn.active {
                    background: #FFFFFF;
                    color: #0284C7;
                    font-weight: 700;
                    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
                }

                /* Search Bar */
                .deepsearch-bar-wrapper {
                    display: flex;
                    align-items: center;
                    background: #F8FAFC;
                    border: 1.5px solid #CBD5E1;
                    border-radius: 12px;
                    padding: 0 14px;
                    transition: all 0.2s ease;
                }

                .deepsearch-bar-wrapper:focus-within {
                    background: #FFFFFF;
                    border-color: #0284C7;
                    box-shadow: 0 0 0 3px rgba(2, 132, 199, 0.15);
                }

                .deepsearch-bar-wrapper.shake-warning {
                    border-color: #EF4444;
                    animation: deepsearch-shake 0.4s ease-in-out;
                }

                @keyframes deepsearch-shake {
                    0%, 100% { transform: translateX(0); }
                    20%, 60% { transform: translateX(-6px); }
                    40%, 80% { transform: translateX(6px); }
                }

                .deepsearch-search-icon {
                    color: #0284C7;
                    display: flex;
                    align-items: center;
                    margin-right: 10px;
                    flex-shrink: 0;
                }

                .deepsearch-input {
                    flex: 1;
                    background: transparent;
                    border: none;
                    outline: none;
                    color: #0F172A;
                    font-size: 14px;
                    padding: 12px 0;
                    min-width: 0;
                }

                .deepsearch-input::placeholder {
                    color: #94A3B8;
                    font-size: 13px;
                }

                .deepsearch-clear-btn {
                    background: #E2E8F0;
                    border: none;
                    color: #64748B;
                    width: 22px;
                    height: 22px;
                    border-radius: 50%;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    cursor: pointer;
                    font-size: 14px;
                    line-height: 1;
                    padding: 0;
                    transition: all 0.15s ease;
                }

                .deepsearch-clear-btn:hover {
                    background: #EF4444;
                    color: #FFFFFF;
                }

                /* History Row */
                .deepsearch-history-row {
                    display: flex;
                    align-items: center;
                    gap: 8px;
                    margin-top: 10px;
                    margin-bottom: 16px;
                    overflow-x: auto;
                    padding-bottom: 4px;
                    scrollbar-width: none;
                }
                .deepsearch-history-row::-webkit-scrollbar {
                    display: none;
                }

                .history-label {
                    display: flex;
                    align-items: center;
                    gap: 4px;
                    font-size: 11px;
                    color: #64748B;
                    font-weight: 600;
                    white-space: nowrap;
                    flex-shrink: 0;
                }

                .deepsearch-history-tags {
                    display: flex;
                    align-items: center;
                    gap: 6px;
                    flex-wrap: nowrap;
                }

                .history-chip {
                    display: inline-block;
                    background: #F1F5F9;
                    border: 1px solid #E2E8F0;
                    color: #475569;
                    font-size: 11px;
                    font-weight: 500;
                    padding: 4px 10px;
                    border-radius: 6px;
                    cursor: pointer;
                    white-space: nowrap;
                    transition: all 0.15s ease;
                }

                .history-chip:hover {
                    background: #E0F2FE;
                    border-color: #0284C7;
                    color: #0369A1;
                }

                .clear-history-link {
                    background: transparent;
                    border: none;
                    color: #94A3B8;
                    font-size: 11px;
                    cursor: pointer;
                    padding: 2px 4px;
                    text-decoration: underline;
                    white-space: nowrap;
                    margin-left: auto;
                }
                .clear-history-link:hover {
                    color: #EF4444;
                }

                .no-history-hint {
                    font-size: 11px;
                    color: #94A3B8;
                    font-style: italic;
                }

                /* Publisher Chips Grid */
                .deepsearch-publishers-grid {
                    display: grid;
                    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
                    gap: 12px;
                }

                .publisher-chip-btn {
                    display: flex;
                    align-items: center;
                    gap: 10px;
                    background: #FFFFFF;
                    border: 1px solid #E2E8F0;
                    border-radius: 12px;
                    padding: 10px 14px;
                    cursor: pointer;
                    text-align: left;
                    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
                    position: relative;
                    overflow: hidden;
                    outline: none;
                    box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
                }

                .publisher-chip-btn:hover {
                    transform: translateY(-2px);
                    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
                    border-color: #0284C7;
                }

                .publisher-chip-btn:active {
                    transform: translateY(0);
                }

                .pub-icon {
                    font-size: 20px;
                    flex-shrink: 0;
                }

                .pub-details {
                    display: flex;
                    flex-direction: column;
                    flex: 1;
                    min-width: 0;
                }

                .pub-name {
                    font-size: 13px;
                    font-weight: 700;
                    color: #0F172A;
                    white-space: nowrap;
                    overflow: hidden;
                    text-overflow: ellipsis;
                }

                .pub-tag {
                    display: inline-block;
                    font-size: 10px;
                    font-weight: 600;
                    padding: 2px 6px;
                    border-radius: 4px;
                    margin-top: 3px;
                    width: fit-content;
                    max-width: 100%;
                    white-space: nowrap;
                    overflow: hidden;
                    text-overflow: ellipsis;
                }

                .pub-external-arrow {
                    color: #94A3B8;
                    flex-shrink: 0;
                    transition: transform 0.15s ease, color 0.15s ease;
                }

                .publisher-chip-btn:hover .pub-external-arrow {
                    transform: translate(2px, -2px);
                    color: #0284C7;
                }

                /* Search All Button Special Style */
                .search-all-chip-btn {
                    background: linear-gradient(135deg, #FFF7ED, #FEF2F2) !important;
                    border: 1px solid #FDBA74 !important;
                }

                .search-all-chip-btn .pub-name {
                    color: #C2410C !important;
                }

                .multi-tag {
                    background: #DC2626 !important;
                    color: #FFFFFF !important;
                }

                /* Confirm Modal */
                .deepsearch-confirm-modal {
                    position: absolute;
                    inset: 0;
                    background: rgba(15, 23, 42, 0.45);
                    border-radius: 16px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    padding: 16px;
                    opacity: 0;
                    pointer-events: none;
                    transition: opacity 0.2s ease;
                    z-index: 50;
                }

                .deepsearch-confirm-modal.active {
                    opacity: 1;
                    pointer-events: auto;
                }

                .confirm-modal-box {
                    background: #FFFFFF;
                    border: 1px solid #E2E8F0;
                    border-radius: 16px;
                    padding: 20px;
                    max-width: 360px;
                    text-align: center;
                    box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04);
                }

                .confirm-modal-header {
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    gap: 8px;
                    margin-bottom: 10px;
                }

                .confirm-modal-header h4 {
                    margin: 0;
                    font-size: 15px;
                    color: #0F172A;
                }

                .confirm-modal-box p {
                    font-size: 13px;
                    color: #64748B;
                    margin: 0 0 18px 0;
                    line-height: 1.5;
                }

                .confirm-modal-actions {
                    display: flex;
                    gap: 10px;
                    justify-content: center;
                }

                .btn-modal-cancel {
                    background: #F1F5F9;
                    color: #475569;
                    border: 1px solid #CBD5E1;
                    font-size: 12px;
                    font-weight: 600;
                    padding: 8px 16px;
                    border-radius: 8px;
                    cursor: pointer;
                }

                .btn-modal-confirm {
                    background: linear-gradient(135deg, #EA580C, #DC2626);
                    color: #FFFFFF;
                    border: none;
                    font-size: 12px;
                    font-weight: 700;
                    padding: 8px 16px;
                    border-radius: 8px;
                    cursor: pointer;
                    box-shadow: 0 2px 8px rgba(234, 88, 12, 0.3);
                }

                @media (max-width: 600px) {
                    .deepsearch-publishers-grid {
                        grid-template-columns: 1fr;
                    }
                    .deepsearch-header {
                        flex-direction: column;
                        align-items: flex-start;
                    }
                    .deepsearch-mode-selector {
                        align-self: flex-start;
                    }
                }
            `;
            document.head.appendChild(style);
        }
    }

    return PublisherSearchHub;
}));
