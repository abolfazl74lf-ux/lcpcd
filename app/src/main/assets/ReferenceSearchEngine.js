/**
 * ReferenceSearchEngine.js
 * 
 * High-Performance Client-Side Full-Text Search Engine for the 
 * "Scientific Reference Center" in LabCalc Pro.
 * 
 * Features:
 * - Exact phrase matching (quoted phrases), multi-term AND logic, wildcard matching.
 * - Contextual snippet generator (~30 words surrounding matches) with XSS sanitization and <mark> tags.
 * - Multi-dimensional filtering by nested category subtree and upload date range.
 * - Built-in 250ms debouncer, LRU query caching, and virtualized list viewport math.
 * 
 * @module ReferenceSearchEngine
 */

import { ReferenceCategoryManager } from './ReferenceCategoryManager.js';

/**
 * Escapes characters for safe regular expression inclusion.
 * @param {string} str
 * @returns {string}
 */
function escapeRegex(str) {
    return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

/**
 * Sanitizes unsafe text against XSS attacks before injecting HTML markup.
 * @param {string} unsafe
 * @returns {string}
 */
export function sanitizeHtml(unsafe) {
    if (!unsafe) return '';
    return unsafe
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

/**
 * Full-Text Search Engine for Scientific Literature.
 */
export class ReferenceSearchEngine {
    /**
     * @param {Object} [config]
     * @param {string} [config.dbName='LabCalc_Reference_Center_DB']
     * @param {number} [config.dbVersion=3]
     * @param {number} [config.cacheSize=50]
     */
    constructor(config = {}) {
        this.dbName = config.dbName || 'LabCalc_Reference_Center_DB';
        this.dbVersion = config.dbVersion || 3;
        this.cacheSize = config.cacheSize || 50;

        this._dbPromise = null;
        this._queryCache = new Map(); // LRU query cache
        this._debounceTimer = null;
        this._categoryManager = ReferenceCategoryManager.getInstance({
            dbName: this.dbName,
            dbVersion: this.dbVersion
        });
    }

    /**
     * Singleton instance accessor.
     */
    static getInstance(config) {
        if (!ReferenceSearchEngine._instance) {
            ReferenceSearchEngine._instance = new ReferenceSearchEngine(config);
        }
        return ReferenceSearchEngine._instance;
    }

    // =========================================================================
    // 1. IndexedDB Access & Database Helpers
    // =========================================================================

    /**
     * Obtains the shared IndexedDB instance.
     * @returns {Promise<IDBDatabase>}
     */
    async getDatabase() {
        if (this._dbPromise) {
            return this._dbPromise;
        }

        this._dbPromise = new Promise((resolve, reject) => {
            if (typeof indexedDB === 'undefined') {
                reject(new Error('IndexedDB is unavailable in this environment'));
                return;
            }

            const request = indexedDB.open(this.dbName, this.dbVersion);

            request.onsuccess = (event) => resolve(event.target.result);
            request.onerror = (event) => reject(event.target.error);
            request.onupgradeneeded = (event) => {
                const db = event.target.result;
                if (!db.objectStoreNames.contains('papers')) {
                    const store = db.createObjectStore('papers', { keyPath: 'id' });
                    store.createIndex('title', 'title', { unique: false });
                    store.createIndex('doi', 'doi', { unique: false });
                    store.createIndex('categoryId', 'categoryId', { unique: false });
                    store.createIndex('uploadDate', 'uploadDate', { unique: false });
                }
                if (!db.objectStoreNames.contains('paper_text_index')) {
                    const idx = db.createObjectStore('paper_text_index', { keyPath: 'id', autoIncrement: true });
                    idx.createIndex('paperId', 'paperId', { unique: false });
                    idx.createIndex('pageNumber', 'pageNumber', { unique: false });
                    idx.createIndex('paper_page', ['paperId', 'pageNumber'], { unique: false });
                    idx.createIndex('tokenizedKeywords', 'tokenizedKeywords', { unique: false, multiEntry: true });
                }
                if (!db.objectStoreNames.contains('categories')) {
                    const categoriesStore = db.createObjectStore('categories', { keyPath: 'id' });
                    categoriesStore.createIndex('parentId', 'parentId', { unique: false });
                    categoriesStore.createIndex('name', 'name', { unique: false });
                    categoriesStore.createIndex('createdAt', 'createdAt', { unique: false });
                }
                if (!db.objectStoreNames.contains('paper_highlights')) {
                    const highlightsStore = db.createObjectStore('paper_highlights', { keyPath: 'id' });
                    highlightsStore.createIndex('paperId', 'paperId', { unique: false });
                    highlightsStore.createIndex('pageNumber', 'pageNumber', { unique: false });
                    highlightsStore.createIndex('paper_page', ['paperId', 'pageNumber'], { unique: false });
                    highlightsStore.createIndex('createdAt', 'createdAt', { unique: false });
                }
            };
        });

        return this._dbPromise;
    }

    // =========================================================================
    // 2. Query Lexer & Syntax Parser
    // =========================================================================

    /**
     * Parses a search query into structured clauses:
     * - Exact phrases (e.g., "infrared spectroscopy")
     * - Wildcard tokens (e.g., spectro*, *carbonyl*)
     * - Regular keywords (e.g., kinetics, nmr)
     * 
     * @param {string} rawQuery
     * @returns {{ phrases: string[], wildcards: Array<{ pattern: string, regex: RegExp }>, terms: string[], allTokens: string[] }}
     */
    parseQuery(rawQuery) {
        if (!rawQuery || typeof rawQuery !== 'string') {
            return { phrases: [], wildcards: [], terms: [], allTokens: [] };
        }

        const phrases = [];
        const wildcards = [];
        const terms = [];
        const allTokens = [];

        // 1. Extract quoted phrases: "..." or '...'
        let sanitized = rawQuery.replace(/["']([^"']+)["']/g, (_match, phrase) => {
            const cleanPhrase = phrase.trim().toLowerCase();
            if (cleanPhrase.length > 0) {
                phrases.push(cleanPhrase);
                allTokens.push(cleanPhrase);
            }
            return ' '; // replace phrase with whitespace in remainder
        });

        // 2. Split remainder by whitespace
        const remainingTokens = sanitized.trim().split(/\s+/).filter(Boolean);

        for (const token of remainingTokens) {
            const lower = token.toLowerCase();
            if (lower.includes('*') || lower.includes('?')) {
                // Wildcard token
                const regexPattern = '^' + escapeRegex(lower)
                    .replace(/\\\*/g, '.*')
                    .replace(/\\\?/g, '.') + '$';
                wildcards.push({
                    pattern: lower,
                    regex: new RegExp(regexPattern, 'i')
                });
                allTokens.push(lower.replace(/[*?]/g, ''));
            } else if (lower.length > 0) {
                terms.push(lower);
                allTokens.push(lower);
            }
        }

        return { phrases, wildcards, terms, allTokens };
    }

    // =========================================================================
    // 3. Core Search Engine & Multi-dimensional Filtering
    // =========================================================================

    /**
     * Executes full-text search with ranking, filtering, and contextual snippets.
     * 
     * @param {string} query Search query string
     * @param {Object} [options]
     * @param {string|null} [options.categoryId=null] Target category ID
     * @param {boolean} [options.includeSubcategories=true] Search folder + subfolders
     * @param {'all'|'7d'|'30d'|'90d'|'365d'|Object} [options.dateFilter='all'] Date range filter
     * @param {number} [options.limit=20] Max results to return
     * @param {number} [options.offset=0] Pagination offset
     * @returns {Promise<{ results: Array<Object>, totalMatches: number, hasMore: boolean, executionTimeMs: number }>}
     */
    async search(query, options = {}) {
        const startTime = (typeof performance !== 'undefined') ? performance.now() : Date.now();

        const {
            categoryId = null,
            includeSubcategories = true,
            dateFilter = 'all',
            limit = 20,
            offset = 0
        } = options;

        const trimmedQuery = (query || '').trim();
        if (!trimmedQuery) {
            return { results: [], totalMatches: 0, hasMore: false, executionTimeMs: 0 };
        }

        // Check LRU Cache
        const cacheKey = JSON.stringify({ query: trimmedQuery, categoryId, includeSubcategories, dateFilter });
        if (this._queryCache.has(cacheKey)) {
            const cachedAll = this._queryCache.get(cacheKey);
            const paged = cachedAll.slice(offset, offset + limit);
            const endTime = (typeof performance !== 'undefined') ? performance.now() : Date.now();
            return {
                results: paged,
                totalMatches: cachedAll.length,
                hasMore: offset + limit < cachedAll.length,
                executionTimeMs: Math.round((endTime - startTime) * 100) / 100
            };
        }

        const parsed = this.parseQuery(trimmedQuery);
        if (parsed.phrases.length === 0 && parsed.wildcards.length === 0 && parsed.terms.length === 0) {
            return { results: [], totalMatches: 0, hasMore: false, executionTimeMs: 0 };
        }

        // 1. Resolve Category Scope
        let allowedCategoryIds = null;
        if (categoryId) {
            if (includeSubcategories) {
                allowedCategoryIds = new Set(await this._categoryManager.getSubCategoryIds(categoryId, true));
            } else {
                allowedCategoryIds = new Set([categoryId]);
            }
        }

        // 2. Fetch Papers and Categories
        const db = await this.getDatabase();
        const [papersMap, categoriesMap] = await Promise.all([
            this._getPapersMap(db),
            this._getCategoriesMap(db)
        ]);

        // 3. Filter Papers by Category and Date
        const eligiblePaperIds = new Set();
        const now = Date.now();
        const dateCutoffMs = this._calculateDateCutoffMs(dateFilter, now);

        for (const [paperId, paper] of papersMap.entries()) {
            if (allowedCategoryIds) {
                const cat = paper.categoryId || paper.folderId;
                if (!cat || !allowedCategoryIds.has(cat)) {
                    continue;
                }
            }

            if (dateCutoffMs > 0) {
                const uploadTimestamp = new Date(paper.uploadDate).getTime();
                if (isNaN(uploadTimestamp) || uploadTimestamp < dateCutoffMs) {
                    continue;
                }
            }

            eligiblePaperIds.add(paperId);
        }

        if (eligiblePaperIds.size === 0) {
            return { results: [], totalMatches: 0, hasMore: false, executionTimeMs: 0 };
        }

        // 4. Query Page Text Index
        const pageMatches = await this._scanTextIndex(db, eligiblePaperIds, parsed, papersMap);

        // 5. Build Result Items with Contextual Snippets
        const scoredResults = [];

        for (const match of pageMatches) {
            const paper = papersMap.get(match.paperId);
            if (!paper) continue;

            const category = categoriesMap.get(paper.categoryId);
            const categoryName = category ? category.name : 'Uncategorized';
            const categoryColor = category ? category.colorTag : '#64748B';

            // Generate contextual snippet (~30 words surrounding primary match)
            const snippetHtml = this.generateContextualSnippet(match.textContent, parsed);

            scoredResults.push({
                paperId: paper.id,
                paperTitle: paper.title,
                doi: paper.doi || '',
                authors: paper.authors || 'Unknown Authors',
                categoryId: paper.categoryId,
                categoryName,
                categoryColor,
                pageNumber: match.pageNumber,
                snippetHtml,
                relevanceScore: Math.round(match.relevanceScore * 10) / 10,
                uploadDate: paper.uploadDate
            });
        }

        // 6. Sort by Relevance Score Descending
        scoredResults.sort((a, b) => b.relevanceScore - a.relevanceScore);

        // Update LRU Cache
        if (this._queryCache.size >= this.cacheSize) {
            const oldestKey = this._queryCache.keys().next().value;
            this._queryCache.delete(oldestKey);
        }
        this._queryCache.set(cacheKey, scoredResults);

        const endTime = (typeof performance !== 'undefined') ? performance.now() : Date.now();
        const paged = scoredResults.slice(offset, offset + limit);

        return {
            results: paged,
            totalMatches: scoredResults.length,
            hasMore: offset + limit < scoredResults.length,
            executionTimeMs: Math.round((endTime - startTime) * 100) / 100
        };
    }

    /**
     * Debounced search entry-point for responsive auto-complete inputs.
     * 
     * @param {string} query
     * @param {Object} [options]
     * @param {number} [delay=250] Milliseconds to debounce
     * @returns {Promise<Object>}
     */
    searchDebounced(query, options = {}, delay = 250) {
        return new Promise((resolve, reject) => {
            if (this._debounceTimer) {
                clearTimeout(this._debounceTimer);
            }
            this._debounceTimer = setTimeout(async () => {
                try {
                    const result = await this.search(query, options);
                    resolve(result);
                } catch (err) {
                    reject(err);
                }
            }, delay);
        });
    }

    // =========================================================================
    // 4. In-Memory & IndexedDB Scan Engine
    // =========================================================================

    /**
     * Scans `paper_text_index` and evaluates parsed terms, phrases, and wildcards.
     * Includes seamless fallback to paper.pagesText if paper_text_index is being rebuilt.
     * @private
     */
    async _scanTextIndex(db, eligiblePaperIds, parsed, papersMap) {
        const results = [];
        const matchedPaperIds = new Set();
        try {
            if (db.objectStoreNames.contains('paper_text_index')) {
                const tx = db.transaction(['paper_text_index'], 'readonly');
                const store = tx.objectStore('paper_text_index');
                const cursorReq = store.openCursor();

                await new Promise((resolve) => {
                    cursorReq.onsuccess = (e) => {
                        const cursor = e.target.result;
                        if (!cursor) {
                            resolve();
                            return;
                        }

                        const record = cursor.value;
                        if (record && eligiblePaperIds.has(record.paperId)) {
                            matchedPaperIds.add(record.paperId);
                            const score = this._evaluatePageMatch(record, parsed, papersMap.get(record.paperId));
                            if (score > 0) {
                                results.push({
                                    paperId: record.paperId,
                                    pageNumber: record.pageNumber,
                                    textContent: record.textContent || '',
                                    relevanceScore: score
                                });
                            }
                        }
                        cursor.continue();
                    };
                    cursorReq.onerror = () => resolve();
                });
            }
        } catch (_txErr) {
            console.warn('[ReferenceSearchEngine] paper_text_index scan warning:', _txErr);
        }

        // Resilient fallback for any eligible papers not present in paper_text_index:
        for (const paperId of eligiblePaperIds) {
            if (matchedPaperIds.has(paperId)) continue;
            const paper = papersMap.get(paperId);
            if (paper && Array.isArray(paper.pagesText) && paper.pagesText.length > 0) {
                for (const p of paper.pagesText) {
                    const record = {
                        paperId,
                        pageNumber: p.pageNumber,
                        textContent: (p.text || '').toLowerCase(),
                        tokenizedKeywords: []
                    };
                    const score = this._evaluatePageMatch(record, parsed, paper);
                    if (score > 0) {
                        results.push({
                            paperId: record.paperId,
                            pageNumber: record.pageNumber,
                            textContent: record.textContent,
                            relevanceScore: score
                        });
                    }
                }
            }
        }

        return results;
    }

    /**
     * Evaluates if a page matches all required clauses (AND semantics) and computes relevance score.
     * @private
     */
    _evaluatePageMatch(record, parsed, paper) {
        const text = record.textContent.toLowerCase();
        let totalScore = 0;

        // 1. Exact Phrase Matching (Quoted strings)
        for (const phrase of parsed.phrases) {
            let count = 0;
            let pos = text.indexOf(phrase);
            while (pos !== -1) {
                count++;
                pos = text.indexOf(phrase, pos + phrase.length);
            }

            if (count === 0) {
                // Must match all phrases (AND logic)
                return 0;
            }

            totalScore += 12.0 * count;
        }

        // 2. Regular Keyword Terms (AND logic)
        for (const term of parsed.terms) {
            let count = 0;
            let pos = text.indexOf(term);
            while (pos !== -1) {
                count++;
                pos = text.indexOf(term, pos + term.length);
            }

            if (count === 0) {
                // Check if term matches paper metadata (title, authors, journal, doi, name)
                const metaText = (
                    (paper?.title || '') + ' ' +
                    (paper?.authors || '') + ' ' +
                    (paper?.journal || '') + ' ' +
                    (paper?.doi || '') + ' ' +
                    (paper?.name || '')
                ).toLowerCase();

                if (metaText.includes(term)) {
                    totalScore += 12.0;
                } else {
                    return 0; // Term absent from page and metadata
                }
            } else {
                totalScore += 2.0 * Math.min(count, 5); // diminishing returns
            }
        }

        // 3. Wildcard Matching (AND logic)
        for (const wildcard of parsed.wildcards) {
            let matched = false;
            // Match against tokenized keywords or raw text
            if (record.tokenizedKeywords && Array.isArray(record.tokenizedKeywords)) {
                for (const kw of record.tokenizedKeywords) {
                    if (wildcard.regex.test(kw)) {
                        matched = true;
                        totalScore += 4.0;
                    }
                }
            }
            if (!matched && wildcard.regex.test(text)) {
                matched = true;
                totalScore += 3.0;
            }
            if (!matched) {
                return 0;
            }
        }

        // 4. Boost for Title Matches
        if (paper && paper.title) {
            const titleLower = paper.title.toLowerCase();
            for (const phrase of parsed.phrases) {
                if (titleLower.includes(phrase)) totalScore += 20.0;
            }
            for (const term of parsed.terms) {
                if (titleLower.includes(term)) totalScore += 10.0;
            }
        }

        return totalScore;
    }

    // =========================================================================
    // 5. Contextual Snippet Generator with Safe Highlighting
    // =========================================================================

    /**
     * Extracts a contextual snippet (~30 words surrounding matches) with XSS-safe <mark> tags.
     * 
     * @param {string} textContent Raw text content of the page
     * @param {Object} parsed Parsed query AST
     * @returns {string} Sanitized HTML snippet with `<mark class="search-highlight">`
     */
    generateContextualSnippet(textContent, parsed) {
        if (!textContent) return '';

        const words = textContent.replace(/\s+/g, ' ').trim().split(' ');
        if (words.length === 0) return '';

        // Collect all highlight targets (phrases first, then terms, then wildcards)
        const highlightTargets = [
            ...parsed.phrases,
            ...parsed.terms,
            ...parsed.wildcards.map((w) => w.pattern.replace(/[*?]/g, ''))
        ].filter((t) => t && t.length >= 2);

        // Find the best match position in the words array
        let bestWordIndex = -1;
        const textLower = textContent.toLowerCase();

        for (const target of highlightTargets) {
            const charIdx = textLower.indexOf(target);
            if (charIdx !== -1) {
                // Approximate word index from character position
                const prefix = textContent.substring(0, charIdx);
                bestWordIndex = prefix.split(/\s+/).length - 1;
                break;
            }
        }

        if (bestWordIndex === -1) {
            bestWordIndex = 0;
        }

        // Window: ~30 words before and ~30 words after
        const start = Math.max(0, bestWordIndex - 30);
        const end = Math.min(words.length, bestWordIndex + 30);

        const snippetWords = words.slice(start, end);
        const rawSnippet = snippetWords.join(' ');

        // Sanitize snippet before adding HTML marks
        let safeSnippet = sanitizeHtml(rawSnippet);

        // Sort highlight targets by length descending to prevent partial replacement bugs
        const sortedTargets = [...highlightTargets].sort((a, b) => b.length - a.length);

        for (const target of sortedTargets) {
            const safeTarget = sanitizeHtml(target);
            const regex = new RegExp(`(${escapeRegex(safeTarget)})`, 'gi');
            safeSnippet = safeSnippet.replace(regex, '<mark class="search-highlight">$1</mark>');
        }

        const prefixEllipsis = start > 0 ? '&hellip; ' : '';
        const suffixEllipsis = end < words.length ? ' &hellip;' : '';

        return prefixEllipsis + safeSnippet + suffixEllipsis;
    }

    // =========================================================================
    // 6. Virtualized List Math Helper for 60 FPS Scrolling
    // =========================================================================

    /**
     * Computes start/end rendering slice for virtualized list containers.
     * 
     * @param {Object} params
     * @param {number} params.totalItems Total results count
     * @param {number} [params.itemHeight=88] Estimated height per result card (px)
     * @param {number} params.containerHeight Viewport height of scroll container (px)
     * @param {number} params.scrollTop Current vertical scroll position (px)
     * @param {number} [params.overscan=3] Number of extra items to render above/below viewport
     * @returns {{ startIndex: number, endIndex: number, totalHeight: number, offsetY: number }}
     */
    computeVirtualization({
        totalItems,
        itemHeight = 88,
        containerHeight = 600,
        scrollTop = 0,
        overscan = 3
    }) {
        const totalHeight = totalItems * itemHeight;
        if (totalItems === 0) {
            return { startIndex: 0, endIndex: 0, totalHeight: 0, offsetY: 0 };
        }

        const rawStart = Math.floor(scrollTop / itemHeight);
        const rawEnd = Math.ceil((scrollTop + containerHeight) / itemHeight);

        const startIndex = Math.max(0, rawStart - overscan);
        const endIndex = Math.min(totalItems, rawEnd + overscan);
        const offsetY = startIndex * itemHeight;

        return {
            startIndex,
            endIndex,
            totalHeight,
            offsetY
        };
    }

    // =========================================================================
    // 7. Internal Cache & Date Utilities
    // =========================================================================

    /**
     * Converts date filter parameter to timestamp cutoff in ms.
     * @private
     */
    _calculateDateCutoffMs(filter, now) {
        if (!filter || filter === 'all') return 0;
        const oneDayMs = 24 * 60 * 60 * 1000;

        switch (filter) {
            case '7d':
                return now - (7 * oneDayMs);
            case '30d':
                return now - (30 * oneDayMs);
            case '90d':
                return now - (90 * oneDayMs);
            case '365d':
                return now - (365 * oneDayMs);
            default:
                if (typeof filter === 'object' && filter.start) {
                    return new Date(filter.start).getTime();
                }
                return 0;
        }
    }

    /**
     * Fetches all papers as a Map.
     * @private
     */
    async _getPapersMap(db) {
        return new Promise((resolve, reject) => {
            const tx = db.transaction(['papers'], 'readonly');
            const store = tx.objectStore('papers');
            const req = store.getAll();

            req.onsuccess = () => {
                const map = new Map();
                for (const paper of (req.result || [])) {
                    map.set(paper.id, paper);
                }
                resolve(map);
            };
            req.onerror = () => reject(req.error);
        });
    }

    /**
     * Fetches all categories as a Map.
     * @private
     */
    async _getCategoriesMap(db) {
        return new Promise((resolve, reject) => {
            const tx = db.transaction(['categories'], 'readonly');
            const store = tx.objectStore('categories');
            const req = store.getAll();

            req.onsuccess = () => {
                const map = new Map();
                for (const cat of (req.result || [])) {
                    map.set(cat.id, cat);
                }
                resolve(map);
            };
            req.onerror = () => reject(req.error);
        });
    }

    /**
     * Clears internal query and database connection caches.
     */
    clearCache() {
        this._queryCache.clear();
    }
}

if (typeof window !== 'undefined') {
    window.ReferenceSearchEngine = ReferenceSearchEngine;
    window.sanitizeHtml = sanitizeHtml;
}

export default ReferenceSearchEngine;
