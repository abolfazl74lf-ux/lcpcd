/**
 * lab_calc_storage_export.js
 * 
 * Production-ready ES6 Module for Persistent IndexedDB & LocalStorage Storage,
 * Multi-Session History Management, and Multi-Format Laboratory Export (PDF, Markdown, CSV)
 * in LabCalc Pro's Smart Lab Tape Calculator.
 * 
 * 100% English Language.
 * 
 * @module lab_calc_storage_export
 */

import { CalculationSession, CalculationStep, formatLabNumber } from './lab_calc_engine.js';

// =============================================================================
// 1. Storage Layer (IndexedDB with LocalStorage Mirroring)
// =============================================================================

export const DB_NAME = 'LabCalc_Database';
export const DB_VERSION = 1;
export const SESSIONS_STORE = 'calculator_sessions';
export const LOCAL_SESSIONS_INDEX_KEY = 'labcalc_pro_sessions_index';
export const LOCAL_CURRENT_SESSION_KEY = 'labcalc_pro_tape_session';

/**
 * Storage service managing local laboratory calculation sessions in IndexedDB
 * and localStorage with dual-layer persistence.
 */
export class LabCalcStorage {
    /**
     * @param {Object} [config]
     * @param {string} [config.dbName=DB_NAME]
     * @param {number} [config.dbVersion=DB_VERSION]
     */
    constructor(config = {}) {
        this.dbName = config.dbName || DB_NAME;
        this.dbVersion = config.dbVersion || DB_VERSION;
        this._dbPromise = null;
        this._autoSaveTimer = null;
    }

    /**
     * Singleton instance accessor.
     * @returns {LabCalcStorage}
     */
    static getInstance(config) {
        if (!LabCalcStorage._instance) {
            LabCalcStorage._instance = new LabCalcStorage(config);
        }
        return LabCalcStorage._instance;
    }

    /**
     * Opens or retrieves the IndexedDB instance, configuring object stores & indices.
     * @returns {Promise<IDBDatabase>}
     */
    async getDatabase() {
        if (this._dbPromise) {
            return this._dbPromise;
        }

        this._dbPromise = new Promise((resolve, reject) => {
            if (typeof indexedDB === 'undefined') {
                reject(new Error('IndexedDB is not supported in this runtime environment.'));
                return;
            }

            const request = indexedDB.open(this.dbName, this.dbVersion);

            request.onupgradeneeded = (event) => {
                const db = event.target.result;
                if (!db.objectStoreNames.contains(SESSIONS_STORE)) {
                    const store = db.createObjectStore(SESSIONS_STORE, { keyPath: 'id' });
                    store.createIndex('updatedAt', 'updatedAt', { unique: false });
                    store.createIndex('sessionTitle', 'sessionTitle', { unique: false });
                    store.createIndex('createdAt', 'createdAt', { unique: false });
                }
            };

            request.onsuccess = (event) => {
                resolve(event.target.result);
            };

            request.onerror = (event) => {
                this._dbPromise = null;
                reject(new Error(`Failed to open IndexedDB [${this.dbName}]: ${event.target.error?.message}`));
            };
        });

        return this._dbPromise;
    }

    /**
     * Executes a Promise-wrapped IndexedDB transaction.
     * @private
     */
    async _runTx(mode, callback) {
        try {
            const db = await this.getDatabase();
            return new Promise((resolve, reject) => {
                const tx = db.transaction([SESSIONS_STORE], mode);
                const store = tx.objectStore(SESSIONS_STORE);

                let result;
                tx.oncomplete = () => resolve(result);
                tx.onerror = () => reject(tx.error || new Error('IndexedDB transaction failed'));
                tx.onabort = () => reject(tx.error || new Error('Transaction was aborted'));

                try {
                    result = callback(store, tx);
                } catch (err) {
                    tx.abort();
                    reject(err);
                }
            });
        } catch (err) {
            // Re-throw so callers can fallback to localStorage
            throw err;
        }
    }

    /**
     * Saves a calculation session to IndexedDB and mirrors it to localStorage.
     * 
     * @param {CalculationSession|Object} session
     * @returns {Promise<Object>} The stored session metadata record.
     */
    async saveSession(session) {
        if (!session || !session.id) {
            throw new Error('saveSession: invalid session object (missing id)');
        }

        const serialized = session.toJSON ? session.toJSON() : { ...session };
        const now = Date.now();

        // Calculate final step result snippet for quick preview in history
        let finalResultSnippet = '—';
        if (Array.isArray(serialized.steps) && serialized.steps.length > 0) {
            for (let i = serialized.steps.length - 1; i >= 0; i--) {
                const step = serialized.steps[i];
                if (step.isValid && step.evaluatedValue !== null && !Number.isNaN(step.evaluatedValue)) {
                    const formattedNum = formatLabNumber(step.evaluatedValue);
                    const unitStr = step.unit && step.unit !== 'none' ? ` ${step.unit}` : '';
                    finalResultSnippet = `${step.variableName || 'R' + (i + 1)} = ${formattedNum}${unitStr}`.trim();
                    break;
                } else if (!step.isValid) {
                    finalResultSnippet = `${step.variableName || 'R' + (i + 1)}: Error`;
                    break;
                }
            }
        }

        const dateStr = new Date(serialized.updatedAt || now).toLocaleString('en-US', {
            year: 'numeric',
            month: 'short',
            day: 'numeric',
            hour: '2-digit',
            minute: '2-digit'
        });

        const record = {
            id: serialized.id,
            sessionTitle: (serialized.sessionTitle || 'Untitled Lab Tape').trim(),
            createdAt: serialized.createdAt || now,
            updatedAt: serialized.updatedAt || now,
            metadata: serialized.metadata || {},
            steps: Array.isArray(serialized.steps) ? serialized.steps : [],
            stepCount: Array.isArray(serialized.steps) ? serialized.steps.length : 0,
            finalResult: finalResultSnippet,
            dateString: dateStr
        };

        // 1. Try saving to IndexedDB
        try {
            await this._runTx('readwrite', (store) => {
                store.put(record);
            });
        } catch (idbErr) {
            console.warn('[LabCalcStorage] IndexedDB put failed, continuing with localStorage:', idbErr);
        }

        // 2. Mirror into LocalStorage
        try {
            if (typeof localStorage !== 'undefined') {
                localStorage.setItem(`labcalc_session_${record.id}`, JSON.stringify(record));
                localStorage.setItem(LOCAL_CURRENT_SESSION_KEY, JSON.stringify(record));

                // Update index list
                const index = this._getLocalIndex();
                const existingIdx = index.findIndex((item) => item.id === record.id);
                const summary = {
                    id: record.id,
                    sessionTitle: record.sessionTitle,
                    date: dateStr,
                    stepCount: record.stepCount,
                    updatedAt: record.updatedAt,
                    createdAt: record.createdAt,
                    finalResult: record.finalResult
                };

                if (existingIdx >= 0) {
                    index[existingIdx] = summary;
                } else {
                    index.unshift(summary);
                }

                // Sort newest first
                index.sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
                localStorage.setItem(LOCAL_SESSIONS_INDEX_KEY, JSON.stringify(index));
            }
        } catch (lsErr) {
            console.warn('[LabCalcStorage] LocalStorage sync failed:', lsErr);
        }

        return record;
    }

    /**
     * Schedules a debounced auto-save (default 500ms).
     * 
     * @param {CalculationSession} session
     * @param {number} [delay=500] Milliseconds to debounce
     * @param {Function} [onSaved] Callback invoked with saved record
     */
    scheduleAutoSave(session, delay = 500, onSaved = null) {
        if (this._autoSaveTimer) {
            clearTimeout(this._autoSaveTimer);
        }

        this._autoSaveTimer = setTimeout(async () => {
            try {
                const record = await this.saveSession(session);
                if (typeof onSaved === 'function') {
                    onSaved(record);
                }
            } catch (err) {
                console.error('[LabCalcStorage] Auto-save failed:', err);
            }
        }, delay);
    }

    /**
     * Cancels any pending auto-save timeout.
     */
    cancelAutoSave() {
        if (this._autoSaveTimer) {
            clearTimeout(this._autoSaveTimer);
            this._autoSaveTimer = null;
        }
    }

    /**
     * Loads a session by its ID (IndexedDB first, fallback to localStorage).
     * 
     * @param {string} sessionId
     * @returns {Promise<CalculationSession|null>}
     */
    async loadSession(sessionId) {
        if (!sessionId) return null;

        let record = null;

        // Try IndexedDB
        try {
            record = await this._runTx('readonly', (store) => {
                return new Promise((resolve, reject) => {
                    const req = store.get(sessionId);
                    req.onsuccess = () => resolve(req.result || null);
                    req.onerror = () => reject(req.error);
                });
            });
        } catch (_err) {
            // fallback
        }

        // Fallback to localStorage
        if (!record && typeof localStorage !== 'undefined') {
            try {
                const raw = localStorage.getItem(`labcalc_session_${sessionId}`);
                if (raw) {
                    record = JSON.parse(raw);
                }
            } catch (_err) {}
        }

        if (!record) return null;
        return CalculationSession.fromJSON(record);
    }

    /**
     * Retrieves a list of all stored sessions sorted by updatedAt descending.
     * 
     * @returns {Promise<Array<{ id: string, sessionTitle: string, date: string, stepCount: number, updatedAt: number, finalResult: string }>>}
     */
    async getAllSessionsList() {
        let list = [];

        // 1. Try IndexedDB
        try {
            list = await this._runTx('readonly', (store) => {
                return new Promise((resolve, reject) => {
                    const req = store.getAll();
                    req.onsuccess = () => {
                        const items = (req.result || []).map((item) => ({
                            id: item.id,
                            sessionTitle: item.sessionTitle || 'Untitled Lab Tape',
                            date: item.dateString || new Date(item.updatedAt || Date.now()).toLocaleDateString('en-US'),
                            stepCount: item.stepCount || (item.steps ? item.steps.length : 0),
                            updatedAt: item.updatedAt || 0,
                            createdAt: item.createdAt || 0,
                            finalResult: item.finalResult || '—'
                        }));
                        items.sort((a, b) => b.updatedAt - a.updatedAt);
                        resolve(items);
                    };
                    req.onerror = () => reject(req.error);
                });
            });
        } catch (_err) {
            list = [];
        }

        // 2. If IndexedDB returned nothing or failed, use localStorage index
        if (!list || list.length === 0) {
            list = this._getLocalIndex();
        }

        // 3. If still empty, check if there's a cached current session in localStorage
        if (list.length === 0 && typeof localStorage !== 'undefined') {
            try {
                const rawCurrent = localStorage.getItem(LOCAL_CURRENT_SESSION_KEY);
                if (rawCurrent) {
                    const parsed = JSON.parse(rawCurrent);
                    if (parsed && parsed.id) {
                        const summary = {
                            id: parsed.id,
                            sessionTitle: parsed.sessionTitle || 'Solution Preparation & Lab Stoichiometry',
                            date: new Date(parsed.updatedAt || Date.now()).toLocaleDateString('en-US'),
                            stepCount: Array.isArray(parsed.steps) ? parsed.steps.length : 0,
                            updatedAt: parsed.updatedAt || Date.now(),
                            createdAt: parsed.createdAt || Date.now(),
                            finalResult: '—'
                        };
                        list.push(summary);
                        this._saveLocalIndex(list);
                    }
                }
            } catch (_) {}
        }

        return list;
    }

    /**
     * Deletes a session from IndexedDB and localStorage.
     * 
     * @param {string} sessionId
     * @returns {Promise<boolean>}
     */
    async deleteSession(sessionId) {
        if (!sessionId) return false;

        // Delete from IndexedDB
        try {
            await this._runTx('readwrite', (store) => {
                store.delete(sessionId);
            });
        } catch (_err) {}

        // Delete from LocalStorage
        try {
            if (typeof localStorage !== 'undefined') {
                localStorage.removeItem(`labcalc_session_${sessionId}`);
                const index = this._getLocalIndex().filter((s) => s.id !== sessionId);
                this._saveLocalIndex(index);
            }
        } catch (_err) {}

        return true;
    }

    /**
     * Clears all stored calculation sessions.
     * @returns {Promise<boolean>}
     */
    async clearAllSessions() {
        try {
            await this._runTx('readwrite', (store) => {
                store.clear();
            });
        } catch (_err) {}

        try {
            if (typeof localStorage !== 'undefined') {
                const index = this._getLocalIndex();
                index.forEach((s) => localStorage.removeItem(`labcalc_session_${s.id}`));
                localStorage.removeItem(LOCAL_SESSIONS_INDEX_KEY);
            }
        } catch (_err) {}

        return true;
    }

    /**
     * Helper to read localStorage index.
     * @private
     */
    _getLocalIndex() {
        if (typeof localStorage === 'undefined') return [];
        try {
            const raw = localStorage.getItem(LOCAL_SESSIONS_INDEX_KEY);
            if (raw) {
                const parsed = JSON.parse(raw);
                if (Array.isArray(parsed)) return parsed;
            }
        } catch (_) {}
        return [];
    }

    /**
     * Helper to write localStorage index.
     * @private
     */
    _saveLocalIndex(index) {
        if (typeof localStorage === 'undefined') return;
        try {
            localStorage.setItem(LOCAL_SESSIONS_INDEX_KEY, JSON.stringify(index));
        } catch (_) {}
    }
}

// Global storage singleton
export const storage = LabCalcStorage.getInstance();

// =============================================================================
// 2. Export Modules: PDF, Markdown, CSV (English)
// =============================================================================

const JSPDF_CDN = 'https://cdnjs.cloudflare.com/ajax/libs/jspdf/2.5.1/jspdf.umd.min.js';
const JSPDF_AUTOTABLE_CDN = 'https://cdnjs.cloudflare.com/ajax/libs/jspdf-autotable/3.8.2/jspdf.plugin.autotable.min.js';

let jsPdfLoadPromise = null;

export async function ensureJsPdfLoaded() {
    if (typeof window === 'undefined') {
        throw new Error('jsPDF requires a browser DOM environment.');
    }

    if (window.jspdf && window.jspdf.jsPDF) {
        return window.jspdf;
    }
    if (window.jsPDF) {
        return { jsPDF: window.jsPDF };
    }

    if (jsPdfLoadPromise) {
        return jsPdfLoadPromise;
    }

    jsPdfLoadPromise = new Promise(async (resolve, reject) => {
        try {
            await loadScriptIfNotPresent(JSPDF_CDN, () => Boolean(window.jspdf || window.jsPDF));
            await loadScriptIfNotPresent(JSPDF_AUTOTABLE_CDN, () => {
                const jspdfObj = window.jspdf?.jsPDF || window.jsPDF;
                return Boolean(jspdfObj?.API?.autoTable);
            });
            const resolved = window.jspdf || { jsPDF: window.jsPDF };
            resolve(resolved);
        } catch (err) {
            jsPdfLoadPromise = null;
            reject(new Error(`Failed to load jsPDF library: ${err.message}`));
        }
    });

    return jsPdfLoadPromise;
}

function loadScriptIfNotPresent(src, testFn) {
    if (testFn()) return Promise.resolve();

    return new Promise((resolve, reject) => {
        const existing = document.querySelector(`script[src="${src}"]`);
        if (existing) {
            existing.addEventListener('load', () => resolve());
            existing.addEventListener('error', (e) => reject(e));
            return;
        }

        const script = document.createElement('script');
        script.type = 'text/javascript';
        script.src = src;
        script.async = true;
        script.onload = () => resolve();
        script.onerror = (err) => reject(err);
        document.head.appendChild(script);
    });
}

/**
 * Generates and triggers download of a professional Laboratory Report PDF in English.
 */
export async function exportToLabReportPDF(session, options = {}) {
    if (!session) throw new Error('exportToLabReportPDF: session is required');

    const {
        operatorName = 'Lab Technician / Chemist',
        notes = '',
        autoDownload = true
    } = options;

    const jspdfModule = await ensureJsPdfLoaded();
    const { jsPDF } = jspdfModule;
    const doc = new jsPDF({
        orientation: 'portrait',
        unit: 'mm',
        format: 'a4'
    });

    const pageWidth = doc.internal.pageSize.getWidth();
    const pageHeight = doc.internal.pageSize.getHeight();
    const margin = 14;

    const title = session.sessionTitle || 'Laboratory Calculation Tape';
    const dateStr = new Date(session.updatedAt || Date.now()).toLocaleString('en-US', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    });

    // 1. Header Banner
    doc.setFillColor(22, 31, 42); // #161F2A
    doc.rect(0, 0, pageWidth, 38, 'F');

    // Accent line
    doc.setFillColor(0, 210, 211); // #00D2D3
    doc.rect(0, 36, pageWidth, 2, 'F');

    // Title & Brand
    doc.setTextColor(255, 255, 255);
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(16);
    doc.text('LabCalc Pro - Smart Lab Tape Report', margin, 14);

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(11);
    doc.setTextColor(203, 213, 225);
    doc.text(`Experiment: ${title}`, margin, 22);

    doc.setFontSize(9);
    doc.setTextColor(131, 149, 167);
    doc.text(`Generated: ${dateStr}   |   Operator: ${operatorName}   |   Session ID: ${session.id}`, margin, 30);

    // 2. Build AutoTable Data
    const tableHeaders = [['#', 'Ref', 'Description / Title', 'Formula Expression', 'Result', 'Unit']];
    const steps = session.steps || [];
    const tableBody = steps.map((s, idx) => {
        const stepNum = String(idx + 1);
        const ref = s.variableName || `R${idx + 1}`;
        const desc = s.title || '—';
        const expr = s.rawExpression || '—';
        const res = !s.isValid 
            ? (s.errorMessage ? `Error: ${s.errorMessage}` : 'Error')
            : (s.evaluatedValue !== null ? formatLabNumber(s.evaluatedValue) : '—');
        const unit = s.unit && s.unit !== 'none' ? s.unit : '—';
        return [stepNum, ref, desc, expr, res, unit];
    });

    // 3. Render Table
    if (typeof doc.autoTable === 'function') {
        doc.autoTable({
            startY: 44,
            head: tableHeaders,
            body: tableBody,
            margin: { left: margin, right: margin },
            theme: 'grid',
            headStyles: {
                fillColor: [30, 38, 50],
                textColor: [0, 210, 211],
                fontStyle: 'bold',
                fontSize: 9.5,
                halign: 'center'
            },
            bodyStyles: {
                textColor: [30, 41, 59],
                fontSize: 9,
                valign: 'middle'
            },
            columnStyles: {
                0: { halign: 'center', cellWidth: 10 },
                1: { halign: 'center', cellWidth: 14, fontStyle: 'bold', textColor: [0, 168, 169] },
                2: { halign: 'left', cellWidth: 'auto' },
                3: { halign: 'left', font: 'courier', cellWidth: 'auto' },
                4: { halign: 'right', fontStyle: 'bold', cellWidth: 28 },
                5: { halign: 'center', cellWidth: 20 }
            },
            alternateRowStyles: {
                fillColor: [248, 250, 252]
            }
        });
    }

    // 4. Bottom Summary Highlight
    const finalY = doc.lastAutoTable ? doc.lastAutoTable.finalY + 10 : 150;
    
    let finalHighlight = 'None';
    for (let i = steps.length - 1; i >= 0; i--) {
        const st = steps[i];
        if (st.isValid && st.evaluatedValue !== null && !Number.isNaN(st.evaluatedValue)) {
            finalHighlight = `${st.variableName} = ${formatLabNumber(st.evaluatedValue)} ${st.unit !== 'none' ? st.unit : ''}`.trim();
            break;
        }
    }

    if (finalY + 30 < pageHeight) {
        doc.setFillColor(240, 253, 250);
        doc.setDrawColor(0, 210, 211);
        doc.setLineWidth(0.5);
        doc.roundedRect(margin, finalY, pageWidth - (margin * 2), 22, 3, 3, 'FD');

        doc.setFont('helvetica', 'bold');
        doc.setFontSize(10);
        doc.setTextColor(15, 118, 110);
        doc.text('FINAL TARGET CALCULATION RESULT:', margin + 4, finalY + 8);

        doc.setFontSize(13);
        doc.setTextColor(13, 78, 73);
        doc.text(finalHighlight, margin + 4, finalY + 16);
    }

    // 5. Footer (Page numbers)
    const pageCount = doc.internal.getNumberOfPages();
    for (let i = 1; i <= pageCount; i++) {
        doc.setPage(i);
        doc.setFontSize(8);
        doc.setTextColor(148, 163, 184);
        doc.text(
            `LabCalc Pro - Smart Lab Tape   |   Page ${i} of ${pageCount}`,
            pageWidth / 2,
            pageHeight - 8,
            { align: 'center' }
        );
    }

    const safeTitle = (title.replace(/[^\w\d-_]/g, '_').substring(0, 30)) || 'Lab_Report';
    const filename = `${safeTitle}_${Date.now()}.pdf`;

    if (autoDownload) {
        doc.save(filename);
    }

    const blob = doc.output('blob');
    return { doc, blob, filename };
}

/**
 * Generates formatted English Markdown ready for Obsidian / Notion / GitHub / OneNote laboratory notebooks.
 */
export function exportToMarkdown(session, options = {}) {
    if (!session) return '';

    const title = session.sessionTitle || 'Lab Calculation Tape';
    const dateFormatted = new Date(session.updatedAt || Date.now()).toLocaleString('en-US');
    const steps = session.steps || [];

    let finalStepText = '—';
    for (let i = steps.length - 1; i >= 0; i--) {
        const st = steps[i];
        if (st.isValid && st.evaluatedValue !== null && !Number.isNaN(st.evaluatedValue)) {
            finalStepText = `**${st.variableName}** = **${formatLabNumber(st.evaluatedValue)}** ${st.unit !== 'none' ? `\`${st.unit}\`` : ''}`;
            break;
        }
    }

    let md = '';
    md += `# 🧪 ${title}\n\n`;
    md += `> **LabCalc Pro — Smart Lab Tape Calculator**\n`;
    md += `> **Date:** ${dateFormatted} | **Session ID:** \`${session.id}\`\n\n`;

    md += `## 📋 Calculation Steps\n\n`;
    md += `| Step | Ref | Title | Formula Expression | Result | Unit |\n`;
    md += `| :---: | :---: | :--- | :---: | :---: | :---: |\n`;

    steps.forEach((step, idx) => {
        const stepNum = idx + 1;
        const ref = step.variableName || `R${stepNum}`;
        const desc = step.title ? step.title.replace(/\|/g, '\\|') : '—';
        const expr = step.rawExpression ? `\`${step.rawExpression.replace(/\|/g, '\\|')}\`` : '—';
        const res = !step.isValid 
            ? `⚠️ *Error: ${step.errorMessage || 'Invalid'}*`
            : `**${formatLabNumber(step.evaluatedValue)}**`;
        const unit = step.unit && step.unit !== 'none' ? step.unit : '—';

        md += `| ${stepNum} | **${ref}** | ${desc} | ${expr} | ${res} | ${unit} |\n`;
    });

    md += `\n---\n\n`;
    md += `### 🎯 Final Target Result\n\n`;
    md += `> ${finalStepText}\n\n`;
    md += `*Report generated by LabCalc Pro — Smart Laboratory Calculation Suite*\n`;

    return md;
}

/**
 * Generates and triggers download of an RFC-4180 compliant CSV file in English.
 */
export function exportToCSV(session, options = {}) {
    if (!session) return '';

    const { autoDownload = true } = options;
    const title = session.sessionTitle || 'Lab_Tape';
    const steps = session.steps || [];

    const rows = [
        ['Step', 'Variable', 'Title', 'Expression', 'Result', 'Unit', 'Timestamp']
    ];

    steps.forEach((s, idx) => {
        rows.push([
            idx + 1,
            s.variableName || `R${idx + 1}`,
            s.title || '',
            s.rawExpression || '',
            s.isValid && s.evaluatedValue !== null ? formatLabNumber(s.evaluatedValue) : (s.errorMessage || 'Error'),
            s.unit !== 'none' ? s.unit : '',
            new Date(session.updatedAt || Date.now()).toISOString()
        ]);
    });

    const csvContent = '\uFEFF' + rows.map((row) => {
        return row.map((field) => {
            const str = String(field !== null && field !== undefined ? field : '');
            if (str.includes(',') || str.includes('"') || str.includes('\n')) {
                return `"${str.replace(/"/g, '""')}"`;
            }
            return str;
        }).join(',');
    }).join('\r\n');

    if (autoDownload && typeof document !== 'undefined') {
        const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        const safeName = title.replace(/[^\w\d-_]/g, '_').substring(0, 30) || 'Lab_Tape';
        link.setAttribute('href', url);
        link.setAttribute('download', `${safeName}_${Date.now()}.csv`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    }

    return csvContent;
}

// =============================================================================
// 3. Modals: Export Action Sheet & Sessions History Modal (English)
// =============================================================================

/**
 * Displays Export Action Sheet modal in English.
 */
export function openExportActionSheet(session, options = {}) {
    let modal = document.getElementById('labExportActionSheetModal');
    if (!modal) {
        modal = document.createElement('div');
        modal.id = 'labExportActionSheetModal';
        modal.className = 'modal-backdrop';
        modal.setAttribute('aria-hidden', 'true');
        modal.setAttribute('role', 'dialog');
        document.body.appendChild(modal);
    }

    const { onToast = console.log } = options;
    const title = session.sessionTitle || 'Lab Calculation Tape';
    const totalSteps = session.steps ? session.steps.length : 0;

    modal.innerHTML = `
        <div class="modal-dialog export-sheet-dialog">
            <div class="modal-header">
                <div class="modal-title">
                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
                        <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path>
                        <polyline points="7 10 12 15 17 10"></polyline>
                        <line x1="12" y1="15" x2="12" y2="3"></line>
                    </svg>
                    <span>Export Calculation Tape</span>
                </div>
                <button class="modal-close-btn" id="btnCloseExportSheet" aria-label="Close">✕</button>
            </div>
            <div class="modal-body export-sheet-body">
                <div class="export-session-summary">
                    <div class="export-summary-title">${escapeHtml(title)}</div>
                    <div class="export-summary-meta">Contains <strong>${totalSteps}</strong> calculation steps • Saved: ${new Date(session.updatedAt || Date.now()).toLocaleDateString('en-US')}</div>
                </div>

                <div class="export-options-grid">
                    <!-- Option 1: PDF Report -->
                    <button class="export-action-card" id="btnExportPdfCard">
                        <div class="export-card-icon pdf">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                <polyline points="14 2 14 8 20 8"></polyline>
                                <line x1="16" y1="13" x2="8" y2="13"></line>
                                <line x1="16" y1="17" x2="8" y2="17"></line>
                                <polyline points="10 9 9 9 8 9"></polyline>
                            </svg>
                        </div>
                        <div class="export-card-info">
                            <div class="export-card-title">Official Laboratory Report (PDF)</div>
                            <div class="export-card-desc">Auto-generated formatted letterhead document with steps table and final target result</div>
                        </div>
                        <div class="export-card-badge">PDF</div>
                    </button>

                    <!-- Option 2: Copy Markdown -->
                    <button class="export-action-card" id="btnExportMarkdownCard">
                        <div class="export-card-icon md">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect>
                                <line x1="7" y1="15" x2="7" y2="9"></line>
                                <polyline points="7 9 10 13 13 9"></polyline>
                                <line x1="13" y1="15" x2="13" y2="9"></line>
                                <polyline points="17 12 17 15 15 15"></polyline>
                            </svg>
                        </div>
                        <div class="export-card-info">
                            <div class="export-card-title">Copy Markdown Format</div>
                            <div class="export-card-desc">Formatted for Notion, Obsidian, GitHub, and OneNote lab notebooks</div>
                        </div>
                        <div class="export-card-badge">Copy</div>
                    </button>

                    <!-- Option 3: Download CSV -->
                    <button class="export-action-card" id="btnExportCsvCard">
                        <div class="export-card-icon csv">
                            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                <polyline points="14 2 14 8 20 8"></polyline>
                                <path d="M8 13h2a1 1 0 0 1 1 1v1a1 1 0 0 1-1 1H8"></path>
                                <path d="M14 17h2a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1h-2"></path>
                            </svg>
                        </div>
                        <div class="export-card-info">
                            <div class="export-card-title">Download Data (CSV / Excel)</div>
                            <div class="export-card-desc">RFC-4180 compliant spreadsheet with UTF-8 BOM encoding for Excel</div>
                        </div>
                        <div class="export-card-badge">CSV</div>
                    </button>
                </div>

                <!-- Markdown Live Preview Drawer -->
                <div class="export-preview-box">
                    <div class="export-preview-header">
                        <span>Export Text Preview:</span>
                    </div>
                    <textarea id="exportPreviewTextarea" class="export-preview-textarea" readonly></textarea>
                </div>
            </div>
        </div>
    `;

    const textarea = modal.querySelector('#exportPreviewTextarea');
    if (textarea) {
        textarea.value = exportToMarkdown(session);
    }

    const close = () => {
        modal.classList.remove('open');
        modal.setAttribute('aria-hidden', 'true');
    };

    modal.querySelector('#btnCloseExportSheet')?.addEventListener('click', close);
    modal.addEventListener('click', (e) => {
        if (e.target === modal) close();
    });

    // 1. PDF Click
    modal.querySelector('#btnExportPdfCard')?.addEventListener('click', async () => {
        try {
            onToast('Generating laboratory PDF report...', 'info');
            await exportToLabReportPDF(session);
            onToast('PDF report downloaded successfully', 'success');
            close();
        } catch (err) {
            console.error('PDF error:', err);
            onToast(`Error generating PDF: ${err.message}`, 'error');
        }
    });

    // 2. Markdown Click
    modal.querySelector('#btnExportMarkdownCard')?.addEventListener('click', () => {
        const mdText = exportToMarkdown(session);
        if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
            navigator.clipboard.writeText(mdText).then(() => {
                onToast('Markdown text copied to clipboard', 'success');
                close();
            }).catch(() => {
                textarea?.select();
                document.execCommand('copy');
                onToast('Markdown copied to clipboard', 'success');
                close();
            });
        } else {
            textarea?.select();
            document.execCommand('copy');
            onToast('Markdown copied to clipboard', 'success');
            close();
        }
    });

    // 3. CSV Click
    modal.querySelector('#btnExportCsvCard')?.addEventListener('click', () => {
        try {
            exportToCSV(session);
            onToast('CSV data file downloaded successfully', 'success');
            close();
        } catch (err) {
            onToast(`Error generating CSV: ${err.message}`, 'error');
        }
    });

    modal.classList.add('open');
    modal.setAttribute('aria-hidden', 'false');
}

/**
 * Displays Sessions History Modal to view, load, create, or delete saved calculations.
 * 100% English.
 * 
 * @param {CalculationSession} currentSession
 * @param {Function} onSelectSession (loadedSession) => void
 * @param {Object} [options]
 * @param {Function} [options.onNewSession]
 * @param {Function} [options.onToast]
 */
export async function openSessionsHistoryModal(currentSession, onSelectSession, options = {}) {
    let modal = document.getElementById('labSessionsHistoryModal');
    if (!modal) {
        modal = document.createElement('div');
        modal.id = 'labSessionsHistoryModal';
        modal.className = 'modal-backdrop';
        modal.setAttribute('aria-hidden', 'true');
        modal.setAttribute('role', 'dialog');
        document.body.appendChild(modal);
    }

    const { onToast = console.log, onNewSession = null } = options;

    modal.innerHTML = `
        <div class="modal-dialog sessions-history-dialog">
            <div class="modal-header">
                <div class="modal-title">
                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
                        <circle cx="12" cy="12" r="9"></circle>
                        <polyline points="12 7 12 12 15 15"></polyline>
                    </svg>
                    <span>Calculation Sessions History</span>
                </div>
                <div style="display: flex; align-items: center; gap: 8px;">
                    <button class="action-btn" id="btnHistoryNewSession" title="Create New Session" style="height: 32px; padding: 0 10px; font-size: 12px; background: rgba(0, 210, 211, 0.15); color: #00D2D3; border: 1px solid rgba(0, 210, 211, 0.3); border-radius: 6px; cursor: pointer; display: flex; align-items: center; gap: 4px;">
                        <span>+ New Tape</span>
                    </button>
                    <button class="modal-close-btn" id="btnCloseHistoryModal" aria-label="Close">✕</button>
                </div>
            </div>
            <div class="modal-body sessions-history-body" id="sessionsHistoryBody">
                <div style="text-align:center; padding: 24px; color: var(--text-muted);">Loading sessions from database...</div>
            </div>
        </div>
    `;

    const close = () => {
        modal.classList.remove('open');
        modal.setAttribute('aria-hidden', 'true');
    };

    modal.querySelector('#btnCloseHistoryModal')?.addEventListener('click', close);
    modal.addEventListener('click', (e) => {
        if (e.target === modal) close();
    });

    modal.querySelector('#btnHistoryNewSession')?.addEventListener('click', () => {
        close();
        if (typeof onNewSession === 'function') {
            onNewSession();
        } else {
            const newBtn = document.getElementById('btnNewSession');
            if (newBtn) newBtn.click();
        }
    });

    modal.classList.add('open');
    modal.setAttribute('aria-hidden', 'false');

    // Load sessions from Storage
    try {
        const sessions = await storage.getAllSessionsList();
        const bodyEl = modal.querySelector('#sessionsHistoryBody');
        if (!bodyEl) return;

        if (sessions.length === 0) {
            bodyEl.innerHTML = `
                <div class="unit-empty-search" style="text-align: center; padding: 32px 16px;">
                    <div style="font-size: 36px; margin-bottom: 8px;">📁</div>
                    <div style="font-weight: 600; font-size: 15px; color: var(--text-primary); margin-bottom: 4px;">No saved calculation sessions yet</div>
                    <div style="font-size: 12px; color: var(--text-muted); max-width: 320px; margin: 0 auto 16px;">
                        Calculation tapes are automatically saved as you enter formulas and calculate steps.
                    </div>
                    <button id="btnEmptyCreateNew" class="btn-primary-start" style="display: inline-flex; align-items: center; justify-content: center; height: 38px; padding: 0 16px; border-radius: 8px; background: #00D2D3; color: #0B141E; font-weight: bold; border: none; cursor: pointer;">
                        Create First Session
                    </button>
                </div>
            `;

            bodyEl.querySelector('#btnEmptyCreateNew')?.addEventListener('click', () => {
                close();
                if (typeof onNewSession === 'function') onNewSession();
                else document.getElementById('btnNewSession')?.click();
            });
            return;
        }

        bodyEl.innerHTML = `
            <div class="history-list-container">
                ${sessions.map((s) => {
                    const isCurrent = currentSession && s.id === currentSession.id;
                    return `
                    <div class="history-session-card ${isCurrent ? 'current' : ''}" data-session-id="${s.id}">
                        <div class="history-card-header">
                            <span class="history-session-title">${escapeHtml(s.sessionTitle)}</span>
                            ${isCurrent ? '<span class="history-current-badge">Active Tape</span>' : ''}
                        </div>
                        <div class="history-card-meta">
                            <span>📅 ${s.date}</span>
                            <span>🔢 ${s.stepCount} ${s.stepCount === 1 ? 'step' : 'steps'}</span>
                            <span>🎯 ${escapeHtml(s.finalResult)}</span>
                        </div>
                        <div class="history-card-actions">
                            <button class="btn-load-session" data-action="load" data-id="${s.id}">
                                ${isCurrent ? 'Current' : 'Open & Switch'}
                            </button>
                            <button class="btn-delete-session" data-action="delete" data-id="${s.id}" title="Delete session">
                                Delete
                            </button>
                        </div>
                    </div>
                `;
                }).join('')}
            </div>
        `;

        bodyEl.addEventListener('click', async (e) => {
            const loadBtn = e.target.closest('[data-action="load"]');
            if (loadBtn) {
                const sId = loadBtn.dataset.id;
                try {
                    const loaded = await storage.loadSession(sId);
                    if (loaded && typeof onSelectSession === 'function') {
                        onSelectSession(loaded);
                        onToast(`Switched to: "${loaded.sessionTitle}"`, 'success');
                        close();
                    }
                } catch (err) {
                    onToast('Error loading session', 'error');
                }
                return;
            }

            const delBtn = e.target.closest('[data-action="delete"]');
            if (delBtn) {
                const sId = delBtn.dataset.id;
                if (confirm('Are you sure you want to delete this calculation session?')) {
                    await storage.deleteSession(sId);
                    onToast('Session deleted', 'info');
                    // Refresh history modal
                    openSessionsHistoryModal(currentSession, onSelectSession, options);
                }
            }
        });
    } catch (err) {
        const bodyEl = modal.querySelector('#sessionsHistoryBody');
        if (bodyEl) {
            bodyEl.innerHTML = `<div style="color:var(--color-danger); padding:20px; text-align:center;">Database error: ${err.message}</div>`;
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

if (typeof window !== 'undefined') {
    window.LabCalcStorage = LabCalcStorage;
    window.labCalcStorage = storage;
    window.exportToLabReportPDF = exportToLabReportPDF;
    window.exportToMarkdown = exportToMarkdown;
    window.exportToCSV = exportToCSV;
    window.openExportActionSheet = openExportActionSheet;
    window.openSessionsHistoryModal = openSessionsHistoryModal;
}

export default {
    LabCalcStorage,
    storage,
    exportToLabReportPDF,
    exportToMarkdown,
    exportToCSV,
    openExportActionSheet,
    openSessionsHistoryModal,
    ensureJsPdfLoaded
};
