/**
 * ReferenceStorageService.js
 * 
 * Production-ready ES6 Module for the "Scientific Reference Center" in LabCalc Pro.
 * Provides client-side ingestion, PDF.js extraction, automated title heuristic,
 * non-blocking full-text indexing, and native IndexedDB persistence.
 *
 * @module ReferenceStorageService
 */

/**
 * Custom error class for PDF processing and validation failures.
 */
export class PdfProcessingError extends Error {
    constructor(message, code, cause = null) {
        super(message);
        this.name = 'PdfProcessingError';
        this.code = code; // e.g., 'CORRUPTED_PDF', 'PASSWORD_PROTECTED', 'INVALID_FORMAT', 'INDEX_FAILED'
        this.cause = cause;
    }
}

/**
 * Common English and scientific stop words filtered from the keyword index.
 */
const STOP_WORDS = new Set([
    'a', 'about', 'above', 'after', 'again', 'against', 'all', 'am', 'an', 'and', 'any', 'are', 'aren',
    'as', 'at', 'be', 'because', 'been', 'before', 'being', 'below', 'between', 'both', 'but', 'by',
    'can', 'cannot', 'could', 'did', 'do', 'does', 'doing', 'down', 'during', 'each', 'few', 'for',
    'from', 'further', 'had', 'has', 'have', 'having', 'he', 'her', 'here', 'hers', 'herself', 'him',
    'himself', 'his', 'how', 'i', 'if', 'in', 'into', 'is', 'it', 'its', 'itself', 'let', 'me', 'more',
    'most', 'my', 'myself', 'no', 'nor', 'not', 'of', 'off', 'on', 'once', 'only', 'or', 'other',
    'ought', 'our', 'ours', 'ourselves', 'out', 'over', 'own', 'same', 'she', 'should', 'so', 'some',
    'such', 'than', 'that', 'the', 'their', 'theirs', 'them', 'themselves', 'then', 'there', 'these',
    'they', 'this', 'those', 'through', 'to', 'too', 'under', 'until', 'up', 'very', 'was', 'we',
    'were', 'what', 'when', 'where', 'which', 'while', 'who', 'whom', 'why', 'with', 'would', 'you',
    'your', 'yours', 'yourself', 'yourselves', 'et', 'al', 'fig', 'table', 'vol', 'page', 'pp', 'doi'
]);

/**
 * Blacklisted phrases and generic software export names rejected during metadata title extraction.
 */
const GENERIC_TITLE_BLACKLIST = [
    'untitled',
    'microsoft word',
    'powerpoint',
    'document',
    'scan',
    'scanner',
    'print',
    'printer',
    'adobe acrobat',
    'adobe pdf',
    'latex',
    'writer',
    'export',
    'default',
    'sample',
    'temp',
    'pdf',
    'preview',
    'layout 1',
    'sheet 1',
    'presentation',
    'author accepted manuscript'
];

/**
 * Yield execution to the browser event loop to maintain 60 FPS UI responsiveness.
 */
const yieldToMainThread = () => {
    return new Promise((resolve) => {
        if (typeof requestAnimationFrame === 'function') {
            requestAnimationFrame(() => resolve());
        } else {
            setTimeout(resolve, 0);
        }
    });
};

/**
 * Service managing client-side ingestion, PDF extraction, full-text indexing,
 * and persistent storage using IndexedDB.
 */
export class ReferenceStorageService {
    /**
     * @param {Object} [config]
     * @param {string} [config.dbName='LabCalc_Reference_Center_DB']
     * @param {number} [config.dbVersion=1]
     * @param {string} [config.pdfJsCdn='https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js']
     * @param {string} [config.pdfJsWorker='https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js']
     */
    constructor(config = {}) {
        this.dbName = config.dbName || 'LabCalc_Reference_Center_DB';
        this.dbVersion = config.dbVersion || 4;
        this.pdfJsCdn = config.pdfJsCdn || './pdf.min.js';
        this.pdfJsWorker = config.pdfJsWorker || './pdf.worker.min.js';
        this._dbPromise = null;
        this._pdfJsPromise = null;
    }

    /**
     * Converts any input (Blob, File, ArrayBuffer, Uint8Array, base64) into an ArrayBuffer safely.
     * @param {any} input
     * @returns {Promise<ArrayBuffer|null>}
     */
    async toArrayBuffer(input) {
        if (!input) return null;
        if (input instanceof ArrayBuffer) return input;
        if (input.buffer instanceof ArrayBuffer) {
            return input.buffer.slice(input.byteOffset, input.byteOffset + input.byteLength);
        }
        if (typeof input.arrayBuffer === 'function') {
            try {
                return await input.arrayBuffer();
            } catch (_e) {}
        }
        if (input instanceof Blob) {
            return new Promise((resolve) => {
                const reader = new FileReader();
                reader.onload = () => resolve(reader.result);
                reader.onerror = () => resolve(null);
                reader.readAsArrayBuffer(input);
            });
        }
        if (typeof input === 'string') {
            try {
                const clean = input.includes(',') ? input.split(',')[1] : input;
                const binary = atob(clean);
                const bytes = new Uint8Array(binary.length);
                for (let i = 0; i < binary.length; i++) {
                    bytes[i] = binary.charCodeAt(i);
                }
                return bytes.buffer;
            } catch (_strErr) {}
        }
        return null;
    }

    /**
     * Converts any input into a Blob safely.
     * @param {any} input
     * @param {string} [mimeType='application/pdf']
     * @returns {Blob|null}
     */
    toBlob(input, mimeType = 'application/pdf') {
        if (!input) return null;
        if (input instanceof Blob) return input;
        if (input instanceof ArrayBuffer || (input && input.buffer instanceof ArrayBuffer)) {
            return new Blob([input], { type: mimeType });
        }
        return null;
    }

    /**
     * Singleton instance accessor.
     */
    static getInstance(config) {
        if (!ReferenceStorageService._instance) {
            ReferenceStorageService._instance = new ReferenceStorageService(config);
        }
        return ReferenceStorageService._instance;
    }

    // =========================================================================
    // 1. PDF.js CDN Loader & Document Parser
    // =========================================================================

    _setupPdfWorker(pdfjs) {
        if (!pdfjs || !pdfjs.GlobalWorkerOptions) return;
        if (!pdfjs.GlobalWorkerOptions.workerSrc) {
            pdfjs.GlobalWorkerOptions.workerSrc = this.pdfJsWorker || './pdf.worker.min.js';
        }
    }

    /**
     * Dynamically loads the official lightweight PDF.js library if not already present.
     * @returns {Promise<Object>} The global `pdfjsLib` object.
     */
    async ensurePdfJsLoaded() {
        if (typeof window === 'undefined') {
            throw new Error('ReferenceStorageService requires a browser DOM environment.');
        }

        if (window.pdfjsLib) {
            this._setupPdfWorker(window.pdfjsLib);
            return window.pdfjsLib;
        }

        if (this._pdfJsPromise) {
            return this._pdfJsPromise;
        }

        this._pdfJsPromise = new Promise((resolve, reject) => {
            let checks = 0;
            const timer = setInterval(() => {
                if (window.pdfjsLib) {
                    clearInterval(timer);
                    this._setupPdfWorker(window.pdfjsLib);
                    resolve(window.pdfjsLib);
                    return;
                }
                checks++;
                if (checks >= 15) {
                    clearInterval(timer);
                    const existingScript = document.querySelector(`script[src*="pdf.min.js"]`);
                    if (existingScript && window.pdfjsLib) {
                        this._setupPdfWorker(window.pdfjsLib);
                        resolve(window.pdfjsLib);
                    } else if (!existingScript) {
                        const script = document.createElement('script');
                        script.type = 'text/javascript';
                        script.src = this.pdfJsCdn;
                        script.async = true;
                        script.onload = () => {
                            if (window.pdfjsLib) {
                                this._setupPdfWorker(window.pdfjsLib);
                                resolve(window.pdfjsLib);
                            } else {
                                reject(new PdfProcessingError('PDF.js library loaded without global pdfjsLib instance', 'CDN_LOAD_ERROR'));
                            }
                        };
                        script.onerror = () => {
                            // Fallback to CDN if local script failed
                            const cdnScript = document.createElement('script');
                            cdnScript.src = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js';
                            cdnScript.onload = () => {
                                if (window.pdfjsLib) {
                                    this._setupPdfWorker(window.pdfjsLib);
                                    resolve(window.pdfjsLib);
                                } else {
                                    reject(new PdfProcessingError('Failed to load PDF.js from CDN fallback', 'CDN_LOAD_ERROR'));
                                }
                            };
                            cdnScript.onerror = (err) => reject(new PdfProcessingError('Failed to load PDF.js', 'CDN_LOAD_ERROR', err));
                            document.head.appendChild(cdnScript);
                        };
                        document.head.appendChild(script);
                    } else {
                        reject(new PdfProcessingError('PDF.js script present but pdfjsLib not defined', 'CDN_LOAD_ERROR'));
                    }
                }
            }, 100);
        });

        return this._pdfJsPromise;
    }

    /**
     * Validates that the input is a valid Blob/File and verifies PDF magic bytes (%PDF-).
     * @param {Blob|File|ArrayBuffer} fileBlob
     * @returns {Promise<ArrayBuffer>}
     */
    async validateAndReadPdfBuffer(fileBlob) {
        const buffer = await this.toArrayBuffer(fileBlob);
        if (!buffer || buffer.byteLength < 32) {
            throw new PdfProcessingError('File is too small to be a valid PDF document', 'CORRUPTED_PDF');
        }

        const headerBytes = new Uint8Array(buffer.slice(0, 5));
        const headerString = String.fromCharCode(...headerBytes);

        if (headerString !== '%PDF-') {
            throw new PdfProcessingError('Invalid PDF signature: missing "%PDF-" magic header', 'INVALID_FORMAT');
        }

        return buffer;
    }

    /**
     * Loads a PDF Document with robust error handling for password-protection, corruption, etc.
     * @param {ArrayBuffer} buffer
     * @returns {Promise<Object>} PDFDocumentProxy
     */
    async loadPdfDocument(buffer) {
        const pdfjs = await this.ensurePdfJsLoaded();
        // NEVER pass original ArrayBuffer directly to PDF.js worker; clone with slice(0) so caller's buffer is never detached!
        let data;
        if (buffer instanceof ArrayBuffer) {
            data = new Uint8Array(buffer.slice(0));
        } else if (buffer && buffer.buffer instanceof ArrayBuffer) {
            data = new Uint8Array(buffer.buffer.slice(buffer.byteOffset, buffer.byteOffset + buffer.byteLength));
        } else {
            data = buffer;
        }

        if (pdfjs.GlobalWorkerOptions && !pdfjs.GlobalWorkerOptions.workerSrc) {
            pdfjs.GlobalWorkerOptions.workerSrc = this.pdfJsWorker || './pdf.worker.min.js';
        }

        try {
            const loadingTask = pdfjs.getDocument({
                data: data,
                isEvalSupported: false
            });
            return await loadingTask.promise;
        } catch (err) {
            console.warn('[ReferenceStorageService] First loadTask attempt error:', err);
            // Fallback retry
            try {
                const retryData = (buffer instanceof ArrayBuffer) ? new Uint8Array(buffer.slice(0)) : buffer;
                const retryTask = pdfjs.getDocument({
                    data: retryData,
                    isEvalSupported: false,
                    useSystemFonts: true
                });
                return await retryTask.promise;
            } catch (err2) {
                if (err.name === 'PasswordException') {
                    throw new PdfProcessingError('Password protected PDF documents are not supported for automated indexing', 'PASSWORD_PROTECTED', err);
                } else if (err.name === 'InvalidPDFException' || err.message?.includes('Invalid PDF structure')) {
                    throw new PdfProcessingError('Corrupted PDF: Document structure cannot be parsed', 'CORRUPTED_PDF', err);
                } else if (err.name === 'MissingPDFException') {
                    throw new PdfProcessingError('PDF document stream is missing or empty', 'MISSING_PDF', err);
                }
                throw new PdfProcessingError(`Failed to parse PDF document: ${err.message}`, 'PARSING_ERROR', err);
            }
        }
    }

    // =========================================================================
    // 2. Automated Title Extraction Algorithm
    // =========================================================================

    /**
     * Sanitizes string by stripping file extensions, HTML entities, and control characters.
     * @param {string} rawString
     * @returns {string}
     */
    sanitizeString(rawString) {
        if (!rawString || typeof rawString !== 'string') return '';
        return rawString
            .replace(/[\x00-\x1F\x7F]/g, ' ')
            .replace(/\s+/g, ' ')
            .replace(/^["'(\[{]+|[)"'\]}]+$/g, '')
            .trim();
    }

    /**
     * Checks if a title candidate is a generic placeholder or software export tag.
     * @param {string} candidate
     * @returns {boolean}
     */
    isGenericTitle(candidate) {
        if (!candidate || candidate.length < 4) return true;
        const normalized = candidate.toLowerCase().trim();
        for (const generic of GENERIC_TITLE_BLACKLIST) {
            if (
                normalized === generic ||
                normalized.startsWith(generic + ' ') ||
                normalized.startsWith(generic + '-') ||
                normalized.startsWith(generic + '_') ||
                normalized.startsWith(generic + ':') ||
                normalized.endsWith(' ' + generic) ||
                (generic.includes(' ') && normalized.includes(generic))
            ) {
                return true;
            }
        }
        // Must contain at least one alphabetic character sequence
        if (!/[a-zA-Z]{3,}/.test(candidate)) return true;
        return false;
    }

    /**
     * Cleans an original filename as the final fallback.
     * @param {string} filename
     * @returns {string}
     */
    cleanFilenameAsTitle(filename) {
        if (!filename) return 'Untitled Scientific Reference';
        let clean = filename.replace(/\?.*$/, '').replace(/#.*$/, ''); // strip queries and hashes
        clean = clean.replace(/\.[^/.]+$/, ''); // strip extension
        clean = decodeURIComponent(clean);
        clean = clean.replace(/[_\-]+/g, ' ').replace(/\s+/g, ' ').trim();
        // Capitalize words
        clean = clean.replace(/\b\w/g, (c) => c.toUpperCase());
        return clean || 'Untitled Scientific Reference';
    }

    /**
     * Fetches bibliographic metadata from CrossRef API for a given DOI.
     * @param {string} rawDoi
     * @returns {Promise<{ title?: string, authors?: string, journal?: string, year?: number, doi?: string } | null>}
     */
    async fetchCrossRefByDoi(rawDoi) {
        if (!rawDoi) return null;
        const cleanDoi = rawDoi.trim().replace(/^https?:\/\/(dx\.)?doi\.org\//i, '').replace(/[.,;)]+$/, '');
        if (!cleanDoi.startsWith('10.')) return null;

        try {
            const controller = new AbortController();
            const timeout = setTimeout(() => controller.abort(), 6000);
            const res = await fetch(`https://api.crossref.org/works/${encodeURIComponent(cleanDoi)}`, {
                signal: controller.signal,
                headers: { 'Accept': 'application/json' }
            });
            clearTimeout(timeout);
            if (!res.ok) return null;
            const data = await res.json();
            const work = data.message;
            if (!work) return null;

            let title = '';
            if (Array.isArray(work.title) && work.title.length > 0) {
                title = work.title[0].replace(/<\/?[^>]+(>|$)/g, '').replace(/\s+/g, ' ').trim();
            }

            let authors = '';
            if (Array.isArray(work.author) && work.author.length > 0) {
                authors = work.author.map(a => {
                    if (a.given && a.family) return `${a.given} ${a.family}`;
                    return a.family || a.name || '';
                }).filter(Boolean).join(', ');
            }

            let journal = '';
            if (Array.isArray(work['container-title']) && work['container-title'].length > 0) {
                journal = work['container-title'][0].replace(/<\/?[^>]+(>|$)/g, '').trim();
            } else if (Array.isArray(work['short-container-title']) && work['short-container-title'].length > 0) {
                journal = work['short-container-title'][0].trim();
            }

            let year = undefined;
            const dateParts = work['published-print']?.['date-parts']?.[0] || 
                              work['published-online']?.['date-parts']?.[0] || 
                              work['created']?.['date-parts']?.[0];
            if (dateParts && dateParts[0]) {
                year = parseInt(dateParts[0], 10);
            }

            return {
                title: title || undefined,
                authors: authors || undefined,
                journal: journal || undefined,
                year: year || undefined,
                doi: cleanDoi
            };
        } catch (_e) {
            return null;
        }
    }

    /**
     * Searches CrossRef by bibliographic candidate query (title / header snippet).
     * @param {string} candidateQuery
     * @returns {Promise<{ title?: string, authors?: string, journal?: string, year?: number, doi?: string } | null>}
     */
    async searchCrossRefByTitle(candidateQuery) {
        if (!candidateQuery || candidateQuery.trim().length < 8) return null;
        try {
            const controller = new AbortController();
            const timeout = setTimeout(() => controller.abort(), 6000);
            const url = `https://api.crossref.org/works?query.bibliographic=${encodeURIComponent(candidateQuery.trim())}&rows=1`;
            const res = await fetch(url, {
                signal: controller.signal,
                headers: { 'Accept': 'application/json' }
            });
            clearTimeout(timeout);
            if (!res.ok) return null;
            const data = await res.json();
            const item = data.message?.items?.[0];
            if (!item) return null;

            let title = '';
            if (Array.isArray(item.title) && item.title.length > 0) {
                title = item.title[0].replace(/<\/?[^>]+(>|$)/g, '').replace(/\s+/g, ' ').trim();
            }

            const sim = this.calculateTitleSimilarity(candidateQuery, title);
            if (sim < 0.35) return null;

            let authors = '';
            if (Array.isArray(item.author) && item.author.length > 0) {
                authors = item.author.map(a => {
                    if (a.given && a.family) return `${a.given} ${a.family}`;
                    return a.family || a.name || '';
                }).filter(Boolean).join(', ');
            }

            let journal = '';
            if (Array.isArray(item['container-title']) && item['container-title'].length > 0) {
                journal = item['container-title'][0].replace(/<\/?[^>]+(>|$)/g, '').trim();
            }

            let year = undefined;
            const dateParts = item['published-print']?.['date-parts']?.[0] || 
                              item['published-online']?.['date-parts']?.[0] || 
                              item['created']?.['date-parts']?.[0];
            if (dateParts && dateParts[0]) {
                year = parseInt(dateParts[0], 10);
            }

            return {
                title: title || undefined,
                authors: authors || undefined,
                journal: journal || undefined,
                year: year || undefined,
                doi: item.DOI || undefined
            };
        } catch (_e) {
            return null;
        }
    }

    /**
     * Calculates Jaccard/Dice token similarity between candidate title and reference title.
     * @param {string} str1
     * @param {string} str2
     * @returns {number}
     */
    calculateTitleSimilarity(str1, str2) {
        if (!str1 || !str2) return 0;
        const words1 = new Set(str1.toLowerCase().replace(/[^\w\s]/g, '').split(/\s+/).filter(w => w.length > 2));
        const words2 = new Set(str2.toLowerCase().replace(/[^\w\s]/g, '').split(/\s+/).filter(w => w.length > 2));
        if (words1.size === 0 || words2.size === 0) return 0;
        let shared = 0;
        for (const w of words1) {
            if (words2.has(w)) shared++;
        }
        return (2.0 * shared) / (words1.size + words2.size);
    }

    /**
     * Comprehensive Mendeley-Style extraction pipeline:
     * 1. Extracts metadata, DOIs from Page 1 & 2
     * 2. CrossRef lookup by DOI
     * 3. Font-size heuristic + CrossRef bibliographic title query fallback
     * 4. Page-by-page text extraction for full-text indexing
     *
     * @param {Object} pdfDoc PDFDocumentProxy
     * @param {string} originalFilename
     * @returns {Promise<{ title: string, authors: string, journal: string, year: number|string, doi: string, totalPages: number, pagesText: Array<{ pageNumber: number, text: string }> }>}
     */
    async extractFullPdfMetadataAndText(pdfDoc, originalFilename) {
        const totalPages = pdfDoc.numPages || 1;
        let foundDoi = '';
        let extractedTitle = '';
        let extractedAuthors = '';
        let extractedJournal = '';
        let extractedYear = '';
        const pagesText = [];

        // Step 1: Scan Pages 1 & 2 text and collect full text of all pages
        let page1Text = '';
        let page2Text = '';
        let page1TextContent = null;
        let page1Viewport = null;

        for (let pNum = 1; pNum <= totalPages; pNum++) {
            try {
                const page = await pdfDoc.getPage(pNum);
                const content = await page.getTextContent({ normalizeWhitespace: true });
                const rawText = content.items.map(i => i.str).join(' ').replace(/\s+/g, ' ').trim();
                pagesText.push({ pageNumber: pNum, text: rawText });

                if (pNum === 1) {
                    page1Text = rawText;
                    page1TextContent = content;
                    page1Viewport = page.getViewport({ scale: 1.0 });
                } else if (pNum === 2) {
                    page2Text = rawText;
                }
                page.cleanup();
            } catch (_err) {}
        }

        // Check PDF metadata
        try {
            const meta = await pdfDoc.getMetadata().catch(() => null);
            if (meta?.info) {
                const infoStr = JSON.stringify(meta.info);
                const metaDoiMatch = infoStr.match(/\b(10\.\d{4,9}\/[-._;()/:A-Za-z0-9]+)\b/i);
                if (metaDoiMatch) {
                    foundDoi = metaDoiMatch[1].replace(/[.,;)]+$/, '');
                }
                if (meta.info.Author) {
                    extractedAuthors = this.sanitizeString(meta.info.Author);
                }
                if (meta.info.Title && !this.isGenericTitle(meta.info.Title)) {
                    extractedTitle = this.sanitizeString(meta.info.Title);
                }
            }
        } catch (_mErr) {}

        // Check text of Page 1 & 2 for DOI
        if (!foundDoi) {
            const combinedText = `${page1Text} ${page2Text}`;
            const doiMatch = combinedText.match(/\b(10\.\d{4,9}\/[-._;()/:A-Za-z0-9]+)\b/i);
            if (doiMatch) {
                foundDoi = doiMatch[1].replace(/[.,;)]+$/, '');
            }
        }

        // Step 2: Primary Mendeley Method - CrossRef Lookup via DOI
        if (foundDoi) {
            const crossRefMeta = await this.fetchCrossRefByDoi(foundDoi);
            if (crossRefMeta) {
                if (crossRefMeta.title) extractedTitle = crossRefMeta.title;
                if (crossRefMeta.authors) extractedAuthors = crossRefMeta.authors;
                if (crossRefMeta.journal) extractedJournal = crossRefMeta.journal;
                if (crossRefMeta.year) extractedYear = crossRefMeta.year;
                if (crossRefMeta.doi) foundDoi = crossRefMeta.doi;
            }
        }

        // Step 3: Font-Size Heuristic & CrossRef Title Fallback (When no DOI or missing title)
        if (!extractedTitle || this.isGenericTitle(extractedTitle)) {
            let candidateTitle = '';
            let candidateAuthors = '';

            if (page1TextContent && page1Viewport) {
                try {
                    const pageHeight = page1Viewport.height;
                    const items = [];

                    for (const item of page1TextContent.items) {
                        const str = (item.str || '').trim();
                        if (!str) continue;

                        const transform = item.transform; // [scaleX, skewY, skewX, scaleY, transX, transY]
                        const fontSize = Math.hypot(transform[0], transform[1]) || Math.abs(transform[0]) || item.height || 0;
                        const x = transform[4];
                        const y = transform[5]; // 0,0 is bottom-left

                        // Filter out top running headers/footers
                        if (y > pageHeight * 0.90 || y < pageHeight * 0.08) continue;
                        // Filter out typical journal header strings, ISSN, page numbers (e.g. 0233-0238)
                        if (/^(issn|vol\.|no\.|pp\.|doi:|published|received|accepted|©|\d{3,4}-\d{3,4})/i.test(str)) continue;
                        if (/\b\d{4}-\d{4}\b/.test(str)) continue; // e.g., 0233-0238
                        if (/^\[.+\]$/.test(str) || /journal of|russian journal|pleiades|springer|elsevier|wiley/i.test(str)) {
                            if (!extractedJournal && str.length > 5) {
                                extractedJournal = str.replace(/[\[\]]/g, '').trim();
                            }
                            continue;
                        }

                        items.push({ str, fontSize, x, y });
                    }

                    if (items.length > 0) {
                        // Group into lines by Y baseline
                        const linesMap = [];
                        const sortedY = [...items].sort((a, b) => b.y - a.y);
                        for (const it of sortedY) {
                            let line = linesMap.find(l => Math.abs(l.y - it.y) <= 4.0);
                            if (!line) {
                                line = { y: it.y, items: [], maxFont: 0 };
                                linesMap.push(line);
                            }
                            line.items.push(it);
                            if (it.fontSize > line.maxFont) line.maxFont = it.fontSize;
                        }

                        const lines = linesMap.map(l => {
                            l.items.sort((a, b) => a.x - b.x);
                            return {
                                text: l.items.map(i => i.str).join(' ').trim(),
                                fontSize: l.maxFont,
                                y: l.y
                            };
                        }).filter(l => l.text.length > 3 && !this.isGenericTitle(l.text));

                        if (lines.length > 0) {
                            const maxFont = Math.max(...lines.map(l => l.fontSize));
                            const titleLines = lines.filter(l => l.fontSize >= maxFont * 0.85 && l.y >= pageHeight * 0.40);
                            if (titleLines.length > 0) {
                                candidateTitle = titleLines.map(l => l.text).join(' ').replace(/\s+/g, ' ').trim();
                                const minTitleY = Math.min(...titleLines.map(l => l.y));
                                const authorLines = lines.filter(l => l.y < minTitleY && l.y >= minTitleY - 80 && l.fontSize < maxFont * 0.85);
                                if (authorLines.length > 0) {
                                    candidateAuthors = authorLines.map(l => l.text).join(', ').replace(/\s+/g, ' ').trim();
                                }
                            }
                        }
                    }
                } catch (_hErr) {}
            }

            if (candidateTitle && !this.isGenericTitle(candidateTitle)) {
                extractedTitle = candidateTitle;
                if (!extractedAuthors && candidateAuthors) {
                    extractedAuthors = candidateAuthors;
                }

                // Query CrossRef with candidate title
                const biblioMeta = await this.searchCrossRefByTitle(candidateTitle);
                if (biblioMeta) {
                    if (biblioMeta.title) extractedTitle = biblioMeta.title;
                    if (biblioMeta.authors) extractedAuthors = biblioMeta.authors;
                    if (biblioMeta.journal) extractedJournal = biblioMeta.journal;
                    if (biblioMeta.year) extractedYear = biblioMeta.year;
                    if (biblioMeta.doi && !foundDoi) foundDoi = biblioMeta.doi;
                }
            }
        }

        // Final fallbacks
        if (!extractedTitle || this.isGenericTitle(extractedTitle)) {
            extractedTitle = this.cleanFilenameAsTitle(originalFilename);
        }
        if (!extractedAuthors) {
            extractedAuthors = 'Local Research Paper';
        }

        return {
            title: extractedTitle,
            authors: extractedAuthors,
            journal: extractedJournal,
            year: extractedYear,
            doi: foundDoi,
            totalPages,
            pagesText
        };
    }

    /**
     * Extracts title using the 3-tier algorithm:
     * 1. Metadata info.Title (validated & non-generic)
     * 2. Visual Font-Size Heuristic on Page 1 (highest font size line block)
     * 3. Cleaned filename fallback
     *
     * @param {Object} pdfDoc PDFDocumentProxy
     * @param {string} originalFilename
     * @returns {Promise<string>} Extracted title
     */
    async extractDocumentTitle(pdfDoc, originalFilename) {
        // --- ATTEMPT 1: PDF Document Metadata ---
        try {
            const meta = await pdfDoc.getMetadata();
            if (meta && meta.info && meta.info.Title) {
                const candidate = this.sanitizeString(meta.info.Title);
                if (!this.isGenericTitle(candidate)) {
                    return candidate;
                }
            }
        } catch (_metaErr) {
            // Ignore metadata errors and proceed to visual heuristic
        }

        // --- ATTEMPT 2: Visual Font-Size Heuristic on Page 1 ---
        try {
            const page1 = await pdfDoc.getPage(1);
            const textContent = await page1.getTextContent({ normalizeWhitespace: true });
            const viewport = page1.getViewport({ scale: 1.0 });
            const pageHeight = viewport.height;

            const textItems = [];

            for (const item of textContent.items) {
                if (!item.str || !item.str.trim()) continue;

                const str = item.str.trim();
                const transform = item.transform; // [scaleX, skewY, skewX, scaleY, transX, transY]
                
                // Computed font size: Math.hypot(transform[0], transform[1]) handles rotations
                const fontSize = Math.hypot(transform[0], transform[1]) || Math.abs(transform[0]) || item.height || 0;
                const x = transform[4];
                const y = transform[5]; // In PDF coordinates, (0,0) is bottom-left

                // Filter out running headers at absolute top edge (y > 90% of page height)
                if (y > pageHeight * 0.90) {
                    continue;
                }

                // Filter out running footers/copyright at bottom edge (y < 8% of page height)
                if (y < pageHeight * 0.08) {
                    continue;
                }

                // Filter out lines that look like DOIs, URLs, or dates at the top
                if (/^(https?:\/\/|doi\.org|10\.\d{4,}\/|accepted|received|published)/i.test(str)) {
                    continue;
                }

                // Skip single standalone characters (unless bullet/symbol)
                if (str.length < 2 && !/[A-Za-z0-9]/.test(str)) {
                    continue;
                }

                textItems.push({ str, fontSize, x, y });
            }

            if (textItems.length > 0) {
                // Group text items into lines based on baseline Y within a 3.0pt tolerance
                const lineBuckets = [];
                const sortedByY = [...textItems].sort((a, b) => b.y - a.y); // top-to-bottom

                for (const item of sortedByY) {
                    let bucket = lineBuckets.find((b) => Math.abs(b.y - item.y) <= 3.5);
                    if (!bucket) {
                        bucket = { y: item.y, items: [], maxFontSize: 0 };
                        lineBuckets.push(bucket);
                    }
                    bucket.items.push(item);
                    if (item.fontSize > bucket.maxFontSize) {
                        bucket.maxFontSize = item.fontSize;
                    }
                }

                // Reconstruct each line by sorting items by X coordinate
                const lines = lineBuckets.map((bucket) => {
                    bucket.items.sort((a, b) => a.x - b.x);
                    const lineText = bucket.items.map((i) => i.str).join(' ').trim();
                    return {
                        text: lineText,
                        fontSize: bucket.maxFontSize,
                        y: bucket.y
                    };
                }).filter((l) => l.text.length > 3 && !this.isGenericTitle(l.text));

                if (lines.length > 0) {
                    // Find the highest font size in the document
                    const maxFontSize = Math.max(...lines.map((l) => l.fontSize));

                    // Title is typically the block with font size within 15% of max font size
                    const titleCandidates = lines.filter((l) => l.fontSize >= maxFontSize * 0.88);

                    if (titleCandidates.length > 0) {
                        // If multiple lines make up the title (wrapped title), group contiguous lines
                        const titleText = titleCandidates
                            .map((l) => l.text)
                            .join(' ')
                            .replace(/\s+/g, ' ')
                            .trim();

                        const sanitized = this.sanitizeString(titleText);
                        if (!this.isGenericTitle(sanitized) && sanitized.length >= 5) {
                            return sanitized;
                        }
                    }
                }
            }
        } catch (_heuristicErr) {
            // Fall through to fallback attempt
        }

        // --- ATTEMPT 3: Cleaned Original Filename Fallback ---
        return this.cleanFilenameAsTitle(originalFilename);
    }

    /**
     * Extracts DOI and Authors from metadata or first page text content.
     * @param {Object} pdfDoc
     * @returns {Promise<{ doi: string, authors: string }>}
     */
    async extractMetadataAttributes(pdfDoc) {
        let doi = '';
        let authors = '';

        try {
            const meta = await pdfDoc.getMetadata();
            if (meta && meta.info) {
                if (meta.info.Author) {
                    authors = this.sanitizeString(meta.info.Author);
                }
            }

            // Page 1 scanning for DOI pattern
            const page1 = await pdfDoc.getPage(1);
            const content = await page1.getTextContent();
            const fullText = content.items.map((i) => i.str).join(' ');
            
            const doiMatch = fullText.match(/\b10\.\d{4,9}\/[-._;()/:A-Za-z0-9]+\b/);
            if (doiMatch) {
                doi = doiMatch[0].replace(/[.,;)]+$/, ''); // Strip trailing punctuation
            }
        } catch (_err) {
            // Non-critical metadata extraction failure
        }

        return { doi, authors };
    }

    // =========================================================================
    // 3. Full-Text Indexing Engine
    // =========================================================================

    /**
     * Tokenizes a raw string into unique normalized search keywords.
     * @param {string} text
     * @returns {string[]}
     */
    tokenizeKeywords(text) {
        if (!text) return [];
        const words = text
            .toLowerCase()
            .replace(/[^\w\s-]/g, ' ')
            .split(/\s+/);

        const uniqueKeywords = new Set();
        for (const word of words) {
            const clean = word.replace(/^-+|-+$/g, '');
            if (clean.length >= 3 && !STOP_WORDS.has(clean) && !/^\d+$/.test(clean)) {
                uniqueKeywords.add(clean);
            }
        }
        return Array.from(uniqueKeywords);
    }

    /**
     * Indexes all pages of the document sequentially, yielding execution to
     * maintain 60 FPS UI responsiveness.
     *
     * @param {Object} pdfDoc PDFDocumentProxy
     * @param {string} paperId
     * @param {Function} [onProgress] Callback receiving { current, total, phase, percent }
     * @returns {Promise<Array<{ paperId: string, pageNumber: number, textContent: string, tokenizedKeywords: string[] }>>}
     */
    async indexDocumentPages(pdfDoc, paperId, onProgress = null) {
        const totalPages = pdfDoc.numPages;
        const pageIndexRecords = [];

        for (let pageNum = 1; pageNum <= totalPages; pageNum++) {
            const page = await pdfDoc.getPage(pageNum);
            const textContent = await page.getTextContent({ normalizeWhitespace: true });
            
            const rawPageString = textContent.items
                .map((item) => item.str)
                .join(' ')
                .replace(/\s+/g, ' ')
                .trim();

            const normalizedText = rawPageString.toLowerCase();
            const tokenizedKeywords = this.tokenizeKeywords(rawPageString);

            pageIndexRecords.push({
                paperId,
                pageNumber: pageNum,
                textContent: normalizedText,
                tokenizedKeywords
            });

            // Cleanup page resources in PDF.js
            page.cleanup();

            if (typeof onProgress === 'function') {
                onProgress({
                    current: pageNum,
                    total: totalPages,
                    phase: 'indexing',
                    percent: Math.round((pageNum / totalPages) * 100)
                });
            }

            // Non-blocking yield to maintain 60 FPS
            await yieldToMainThread();
        }

        return pageIndexRecords;
    }

    // =========================================================================
    // 4. Native IndexedDB Storage Layer
    // =========================================================================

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

                // Object Store 1: papers
                if (!db.objectStoreNames.contains('papers')) {
                    const papersStore = db.createObjectStore('papers', { keyPath: 'id' });
                    papersStore.createIndex('title', 'title', { unique: false });
                    papersStore.createIndex('doi', 'doi', { unique: false });
                    papersStore.createIndex('categoryId', 'categoryId', { unique: false });
                    papersStore.createIndex('uploadDate', 'uploadDate', { unique: false });
                }

                // Object Store 2: paper_text_index
                if (!db.objectStoreNames.contains('paper_text_index')) {
                    const indexStore = db.createObjectStore('paper_text_index', {
                        keyPath: 'id',
                        autoIncrement: true
                    });
                    indexStore.createIndex('paperId', 'paperId', { unique: false });
                    indexStore.createIndex('pageNumber', 'pageNumber', { unique: false });
                    indexStore.createIndex('paper_page', ['paperId', 'pageNumber'], { unique: false });
                    indexStore.createIndex('tokenizedKeywords', 'tokenizedKeywords', {
                        unique: false,
                        multiEntry: true
                    });
                }

                // Object Store 3: categories
                if (!db.objectStoreNames.contains('categories')) {
                    const categoriesStore = db.createObjectStore('categories', { keyPath: 'id' });
                    categoriesStore.createIndex('parentId', 'parentId', { unique: false });
                    categoriesStore.createIndex('name', 'name', { unique: false });
                    categoriesStore.createIndex('createdAt', 'createdAt', { unique: false });
                }

                // Object Store 4: paper_highlights
                if (!db.objectStoreNames.contains('paper_highlights')) {
                    const highlightsStore = db.createObjectStore('paper_highlights', { keyPath: 'id' });
                    highlightsStore.createIndex('paperId', 'paperId', { unique: false });
                    highlightsStore.createIndex('pageNumber', 'pageNumber', { unique: false });
                    highlightsStore.createIndex('paper_page', ['paperId', 'pageNumber'], { unique: false });
                    highlightsStore.createIndex('createdAt', 'createdAt', { unique: false });
                }

                // Object Store 5: pdf_binaries (dedicated raw binary storage keyed by paperId)
                if (!db.objectStoreNames.contains('pdf_binaries')) {
                    db.createObjectStore('pdf_binaries', { keyPath: 'paperId' });
                }
            };

            request.onsuccess = (event) => {
                resolve(event.target.result);
            };

            request.onerror = (event) => {
                reject(new PdfProcessingError('Failed to open IndexedDB database', 'IDB_OPEN_ERROR', event.target.error));
            };
        });

        return this._dbPromise;
    }

    /**
     * Executes a Promise-wrapped IndexedDB transaction.
     * @param {string[]} storeNames
     * @param {IDBTransactionMode} mode 'readonly' | 'readwrite'
     * @param {Function} callback (transaction, stores) => Promise<any>
     * @returns {Promise<any>}
     */
    async runTransaction(storeNames, mode, callback) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            const tx = db.transaction(storeNames, mode);
            const stores = storeNames.length === 1
                ? tx.objectStore(storeNames[0])
                : storeNames.map((name) => tx.objectStore(name));

            let result;
            tx.oncomplete = () => resolve(result);
            tx.onerror = () => reject(tx.error);
            tx.onabort = () => reject(tx.error || new Error('Transaction was aborted'));

            try {
                result = callback(tx, stores);
            } catch (err) {
                tx.abort();
                reject(err);
            }
        });
    }

    // =========================================================================
    // 5. High-Level Ingestion & CRUD APIs
    // =========================================================================

    /**
     * Fallback text and metadata extractor that operates directly on raw PDF binary bytes
     * without requiring an external PDF.js worker or network connectivity.
     * @param {ArrayBuffer} buffer
     * @param {string} originalFilename
     * @returns {{ title: string, authors: string, totalPages: number, pagesText: Array<{ pageNumber: number, text: string }> }}
     */
    extractTextFromRawBuffer(buffer, originalFilename) {
        let title = this.cleanFilenameAsTitle(originalFilename);
        let authors = 'Local Research Paper';
        const pagesText = [];

        try {
            const bytes = new Uint8Array(buffer);
            let binaryStr = '';
            const chunkSize = 65536;
            const maxScan = Math.min(bytes.length, 1048576);
            for (let i = 0; i < maxScan; i += chunkSize) {
                binaryStr += String.fromCharCode.apply(null, bytes.subarray(i, Math.min(bytes.length, i + chunkSize)));
            }

            const titleMatch = binaryStr.match(/\/Title\s*\(([^)]+)\)/i);
            if (titleMatch && titleMatch[1] && !this.isGenericTitle(titleMatch[1])) {
                title = this.sanitizeString(titleMatch[1]);
            }
            const authorMatch = binaryStr.match(/\/Author\s*\(([^)]+)\)/i);
            if (authorMatch && authorMatch[1]) {
                authors = this.sanitizeString(authorMatch[1]);
            }

            const extractedChunks = [];
            const btRegex = /BT[\s\S]*?ET/g;
            let btMatch;
            while ((btMatch = btRegex.exec(binaryStr)) !== null) {
                const block = btMatch[0];
                const tjRegex = /\(([^)]+)\)\s*(?:Tj|'|")/g;
                let tjMatch;
                while ((tjMatch = tjRegex.exec(block)) !== null) {
                    if (tjMatch[1].trim().length > 1) {
                        extractedChunks.push(tjMatch[1].replace(/\\([()\\])/g, '$1').trim());
                    }
                }
                const arrayRegex = /\[([^\]]+)\]\s*TJ/g;
                let arrMatch;
                while ((arrMatch = arrayRegex.exec(block)) !== null) {
                    const inner = arrMatch[1];
                    const subTj = /\(([^)]+)\)/g;
                    let subMatch;
                    let assembled = '';
                    while ((subMatch = subTj.exec(inner)) !== null) {
                        assembled += subMatch[1].replace(/\\([()\\])/g, '$1');
                    }
                    if (assembled.trim().length > 1) {
                        extractedChunks.push(assembled.trim());
                    }
                }
            }

            const rawFullText = extractedChunks.join(' ').replace(/\s+/g, ' ').trim();
            if (rawFullText.length > 20) {
                pagesText.push({ pageNumber: 1, text: rawFullText });
            } else {
                pagesText.push({ pageNumber: 1, text: `${title} ${originalFilename}` });
            }
        } catch (_rawErr) {
            pagesText.push({ pageNumber: 1, text: `${title} ${originalFilename}` });
        }

        return {
            title,
            authors,
            totalPages: Math.max(1, pagesText.length),
            pagesText
        };
    }

    /**
     * Ingests, processes, extracts title, and indexes a PDF file into IndexedDB.
     * Guaranteed to work offline even if PDF.js CDN is unavailable.
     * 
     * @param {File|Blob} fileBlob
     * @param {Object} [options]
     * @param {string} [options.categoryId='general']
     * @param {string} [options.customTitle]
     * @param {Function} [options.onProgress]
     * @returns {Promise<Object>} The stored paper metadata record.
     */
    async ingestPdf(fileBlob, options = {}) {
        const {
            categoryId = 'general',
            folderId = categoryId,
            customTitle = null,
            onProgress = null
        } = options;

        const paperId = `paper_${Date.now()}_${Math.random().toString(36).substring(2, 9)}`;
        const filename = (fileBlob && fileBlob.name) ? fileBlob.name : 'scientific_paper.pdf';

        if (typeof onProgress === 'function') {
            onProgress({ current: 0, total: 100, phase: 'validating', percent: 10 });
        }

        let totalPages = 1;
        let title = customTitle || this.cleanFilenameAsTitle(filename);
        let doi = '';
        let authors = 'Local Research Paper';
        let journal = '';
        let year = '';
        let pagesText = [];
        let indexRecords = [];
        let buffer = null;
        let actualBlob = null;

        // Attempt Mendeley-style PDF.js analysis with robust fallback
        try {
            buffer = await this.toArrayBuffer(fileBlob);
            actualBlob = this.toBlob(fileBlob) || this.toBlob(buffer);

            if (typeof onProgress === 'function') {
                onProgress({ current: 0, total: 100, phase: 'parsing', percent: 25 });
            }

            let pdfDoc = null;
            if (buffer) {
                try {
                    pdfDoc = await this.loadPdfDocument(buffer);
                } catch (docErr) {
                    console.warn('[ReferenceStorageService] PDF.js load error:', docErr);
                }
            }

            if (pdfDoc) {
                totalPages = pdfDoc.numPages || 1;
                const extracted = await this.extractFullPdfMetadataAndText(pdfDoc, filename);

                title = customTitle || extracted.title || title;
                authors = extracted.authors || authors;
                journal = extracted.journal || '';
                year = extracted.year || '';
                doi = extracted.doi || '';
                pagesText = extracted.pagesText || [];

                // Create text index records for fast search
                for (const p of pagesText) {
                    indexRecords.push({
                        id: `${paperId}_page_${p.pageNumber}`,
                        paperId,
                        pageNumber: p.pageNumber,
                        textContent: (p.text || '').toLowerCase(),
                        tokenizedKeywords: this.tokenizeKeywords(p.text || '')
                    });
                }
            } else if (buffer) {
                // Raw binary text extraction fallback (offline or without worker)
                const fallbackExtracted = this.extractTextFromRawBuffer(buffer, filename);
                totalPages = fallbackExtracted.totalPages || 1;
                title = customTitle || fallbackExtracted.title || title;
                authors = fallbackExtracted.authors || authors;
                pagesText = fallbackExtracted.pagesText || [];
                for (const p of pagesText) {
                    indexRecords.push({
                        id: `${paperId}_page_${p.pageNumber}`,
                        paperId,
                        pageNumber: p.pageNumber,
                        textContent: (p.text || '').toLowerCase(),
                        tokenizedKeywords: this.tokenizeKeywords(p.text || '')
                    });
                }
            }
        } catch (_err) {
            console.warn('[ReferenceStorageService] PDF extraction fallback:', _err);
        }

        const byteSize = (actualBlob && actualBlob.size) ? actualBlob.size : ((buffer && buffer.byteLength) ? buffer.byteLength : 0);
        const sizeMb = (byteSize / (1024 * 1024)).toFixed(1);
        const formattedSize = byteSize > 1024 * 1024 
            ? `${sizeMb} MB` 
            : `${Math.max(1, Math.round(byteSize / 1024))} KB`;
        const formattedDate = new Date().toLocaleDateString(undefined, {
            month: 'short',
            day: 'numeric',
            year: 'numeric'
        });

        // Ensure non-detached ArrayBuffer clone for storage
        const bufferToStore = (buffer && buffer.byteLength > 0) ? buffer.slice(0) : null;

        // Step 4: Fix Binary Persistence in IndexedDB for Future Uploads
        // Store raw Uint8Array/ArrayBuffer directly in dedicated pdf_binaries store & cache
        if (bufferToStore) {
            try {
                await this.savePdfBinary(paperId, bufferToStore);
            } catch (binErr) {
                console.warn('[ReferenceStorageService] Dedicated pdf_binaries save warning:', binErr);
            }
        }

        // Atomic Storage in IndexedDB
        const paperRecord = {
            id: paperId,
            name: filename,
            title,
            doi,
            authors,
            journal,
            year,
            categoryId: folderId || categoryId,
            folderId: folderId || categoryId,
            fileBlob: actualBlob,
            fileData: bufferToStore, // Guaranteed non-detached ArrayBuffer
            size: formattedSize,
            fileSize: byteSize,
            dateAdded: formattedDate,
            uploadDate: new Date().toISOString(),
            totalPages,
            pagesText
        };

        await this.savePaper(paperRecord);

        if (indexRecords.length > 0) {
            try {
                await this.runTransaction(['paper_text_index'], 'readwrite', (tx, textIndexStore) => {
                    for (const record of indexRecords) {
                        textIndexStore.put(record);
                    }
                });
                console.log(`[ReferenceStorageService] Successfully indexed ${indexRecords.length} pages for paper ${paperId}`);
            } catch (_dbError) {
                console.warn('[ReferenceStorageService] Text index insertion warning:', _dbError);
            }
        }

        if (typeof onProgress === 'function') {
            onProgress({ current: totalPages, total: totalPages, phase: 'completed', percent: 100 });
        }

        return paperRecord;
    }

    /**
     * Re-analyzes an existing stored paper by parsing its PDF content and querying CrossRef.
     * @param {string} paperId
     * @returns {Promise<Object>} Updated paper record
     */
    async reanalyzePaper(paperId) {
        const paper = await this.getPaperById(paperId);
        if (!paper) throw new Error('Paper not found in storage');
        const fileContent = paper.fileData || paper.fileBlob;
        if (!fileContent) throw new Error('PDF file binary content is missing');

        const buffer = await this.toArrayBuffer(fileContent);
        if (!buffer || buffer.byteLength === 0) throw new Error('Unable to read PDF binary data');

        let pdfDoc = null;
        try {
            pdfDoc = await this.loadPdfDocument(buffer.slice(0));
        } catch (_e) {
            console.warn('[ReferenceStorageService] Re-analyze loadPdfDocument error:', _e);
        }

        let extracted;
        if (pdfDoc) {
            extracted = await this.extractFullPdfMetadataAndText(pdfDoc, paper.name || 'scientific_paper.pdf');
        } else {
            extracted = this.extractTextFromRawBuffer(buffer.slice(0), paper.name || 'scientific_paper.pdf');
        }

        paper.title = extracted.title || paper.title;
        paper.authors = extracted.authors || paper.authors;
        paper.journal = extracted.journal || paper.journal || '';
        paper.year = extracted.year || paper.year || '';
        paper.doi = extracted.doi || paper.doi || '';
        paper.totalPages = extracted.totalPages || paper.totalPages || 1;
        paper.pagesText = extracted.pagesText || paper.pagesText || [];
        paper.fileData = (buffer && buffer.byteLength > 0) ? buffer.slice(0) : null;
        if (!paper.fileBlob && paper.fileData) {
            paper.fileBlob = this.toBlob(paper.fileData);
        }

        await this.savePaper(paper);

        // Re-index pages in paper_text_index
        if (extracted.pagesText && extracted.pagesText.length > 0) {
            try {
                await this.runTransaction(['paper_text_index'], 'readwrite', (tx, textIndexStore) => {
                    for (const p of extracted.pagesText) {
                        textIndexStore.put({
                            id: `${paperId}_page_${p.pageNumber}`,
                            paperId,
                            pageNumber: p.pageNumber,
                            textContent: (p.text || '').toLowerCase(),
                            tokenizedKeywords: this.tokenizeKeywords(p.text || '')
                        });
                    }
                });
                console.log(`[ReferenceStorageService] Re-indexed ${extracted.pagesText.length} pages for paper ${paperId}`);
            } catch (_idxErr) {
                console.warn('[ReferenceStorageService] Reindex transaction warning:', _idxErr);
            }
        }

        return paper;
    }

    /**
     * Checks all stored papers and repairs/indexes any that were previously saved
     * without full-text indices.
     */
    async ensureAllPapersIndexed() {
        try {
            const papers = await this.getAllPapers();
            for (const paper of papers) {
                const hasFile = !!(paper.fileBlob || paper.fileData);
                const hasExtractedPages = Array.isArray(paper.pagesText) && paper.pagesText.length > 0 &&
                    (paper.pagesText.length > 1 || (paper.pagesText[0].text || '').length > 60);

                if (hasFile && !hasExtractedPages) {
                    try {
                        console.log(`[ReferenceStorageService] Auto-indexing paper ${paper.id}: "${paper.title}"`);
                        await this.reanalyzePaper(paper.id);
                    } catch (reErr) {
                        console.warn(`[ReferenceStorageService] Auto-indexing failed for ${paper.id}:`, reErr);
                    }
                } else if (hasExtractedPages) {
                    // Make sure paper_text_index has all pages recorded
                    try {
                        await this.runTransaction(['paper_text_index'], 'readwrite', (tx, textIndexStore) => {
                            for (const p of paper.pagesText) {
                                textIndexStore.put({
                                    id: `${paper.id}_page_${p.pageNumber}`,
                                    paperId: paper.id,
                                    pageNumber: p.pageNumber,
                                    textContent: (p.text || '').toLowerCase(),
                                    tokenizedKeywords: this.tokenizeKeywords(p.text || '')
                                });
                            }
                        });
                    } catch (_tErr) {
                        console.warn('[ReferenceStorageService] Index verify put warning:', _tErr);
                    }
                }
            }
        } catch (_err) {
            console.warn('[ReferenceStorageService] ensureAllPapersIndexed warning:', _err);
        }
    }

    /**
     * Performs full-text search across indexed paper pages.
     * 
     * @param {string} query
     * @param {Object} [options]
     * @param {string} [options.categoryId]
     * @param {number} [options.limit=25]
     * @returns {Promise<Array<{ paper: Object, matches: Array<{ pageNumber: number, snippet: string, score: number }>, totalScore: number }>>}
     */
    async search(query, options = {}) {
        if (!query || !query.trim()) return [];
        const cleanQuery = query.toLowerCase().trim();
        const searchTerms = this.tokenizeKeywords(cleanQuery);

        if (searchTerms.length === 0) return [];

        const db = await this.getDatabase();

        // 1. Fetch matching text index entries via tokenizedKeywords index
        const matchesByPaper = new Map();

        await new Promise((resolve, reject) => {
            const tx = db.transaction(['paper_text_index'], 'readonly');
            const store = tx.objectStore('paper_text_index');
            const index = store.index('tokenizedKeywords');

            let completedTerms = 0;

            for (const term of searchTerms) {
                const request = index.getAll(IDBKeyRange.only(term));
                request.onsuccess = () => {
                    const results = request.result || [];
                    for (const record of results) {
                        const { paperId, pageNumber, textContent } = record;
                        if (!matchesByPaper.has(paperId)) {
                            matchesByPaper.set(paperId, new Map());
                        }
                        const pageMap = matchesByPaper.get(paperId);
                        if (!pageMap.has(pageNumber)) {
                            // Compute snippet and term occurrences
                            const snippet = this.generateTextSnippet(textContent, term);
                            pageMap.set(pageNumber, { pageNumber, snippet, score: 0 });
                        }
                        const pageEntry = pageMap.get(pageNumber);
                        pageEntry.score += 1;
                    }

                    completedTerms++;
                    if (completedTerms === searchTerms.length) {
                        resolve();
                    }
                };
                request.onerror = () => reject(request.error);
            }
        });

        if (matchesByPaper.size === 0) return [];

        // 2. Fetch paper metadata
        const results = [];
        const papersList = await this.getAllPapers();
        const papersMap = new Map(papersList.map((p) => [p.id, p]));

        for (const [paperId, pageMap] of matchesByPaper.entries()) {
            const paper = papersMap.get(paperId);
            if (!paper) continue;

            if (options.categoryId && paper.categoryId !== options.categoryId) {
                continue;
            }

            const matches = Array.from(pageMap.values()).sort((a, b) => b.score - a.score);
            const totalScore = matches.reduce((sum, m) => sum + m.score, 0);

            results.push({
                paper,
                matches,
                totalScore
            });
        }

        results.sort((a, b) => b.totalScore - a.totalScore);
        return results.slice(0, options.limit || 25);
    }

    /**
     * Generates a context snippet around the first occurrence of a search keyword.
     * @param {string} textContent
     * @param {string} term
     * @returns {string}
     */
    generateTextSnippet(textContent, term) {
        if (!textContent) return '';
        const idx = textContent.indexOf(term);
        if (idx === -1) {
            return textContent.substring(0, 140) + '...';
        }
        const start = Math.max(0, idx - 60);
        const end = Math.min(textContent.length, idx + term.length + 60);
        return (start > 0 ? '...' : '') + textContent.substring(start, end).trim() + (end < textContent.length ? '...' : '');
    }

    /**
     * Stores or updates a paper record in IndexedDB permanently.
     * Guards against detached ArrayBuffers and structured clone exceptions.
     * @param {Object} paperRecord
     * @returns {Promise<Object>}
     */
    async savePaper(paperRecord) {
        const db = await this.getDatabase();
        const safeRecord = { ...paperRecord };

        // Ensure fileData is not a detached ArrayBuffer
        if (safeRecord.fileData) {
            if (safeRecord.fileData.byteLength === 0 || !safeRecord.fileData.byteLength) {
                delete safeRecord.fileData;
            } else if (safeRecord.fileData instanceof ArrayBuffer) {
                try {
                    safeRecord.fileData = safeRecord.fileData.slice(0);
                } catch (_sErr) {
                    delete safeRecord.fileData;
                }
            }
        }

        return new Promise((resolve, reject) => {
            const tx = db.transaction(['papers'], 'readwrite');
            const store = tx.objectStore('papers');
            try {
                store.put(safeRecord);
            } catch (putErr) {
                // If structured clone fails due to detached buffer or serialization bug, remove fileData and retry
                try {
                    delete safeRecord.fileData;
                    store.put(safeRecord);
                } catch (retryErr) {
                    reject(retryErr);
                    return;
                }
            }
            tx.oncomplete = () => resolve(paperRecord);
            tx.onerror = () => reject(tx.error);
            tx.onabort = () => reject(tx.error || new Error('Transaction aborted'));
        });
    }

    /**
     * Retrieves all paper metadata records sorted descending by upload date.
     * @returns {Promise<Array<Object>>}
     */
    async getAllPapers() {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            const tx = db.transaction(['papers'], 'readonly');
            const store = tx.objectStore('papers');
            const request = store.getAll();

            request.onsuccess = () => {
                const papers = (request.result || []).map((p) => {
                    const sizeMb = p.fileSize ? (p.fileSize / (1024 * 1024)).toFixed(1) : null;
                    const defaultSize = sizeMb ? (parseFloat(sizeMb) < 0.1 ? `${Math.round(p.fileSize / 1024)} KB` : `${sizeMb} MB`) : '1.0 MB';
                    return {
                        ...p,
                        id: p.id,
                        name: p.name || p.title || 'Untitled Reference',
                        title: p.title || p.name || 'Untitled Reference',
                        doi: p.doi || '',
                        authors: p.authors || 'Local Research Paper',
                        journal: p.journal || '',
                        year: p.year || '',
                        pagesText: p.pagesText || [],
                        categoryId: p.categoryId || p.folderId || 'general',
                        folderId: p.folderId || p.categoryId || 'general',
                        fileSize: p.fileSize || (p.fileBlob ? p.fileBlob.size : 0),
                        size: p.size || defaultSize,
                        dateAdded: p.dateAdded || (p.uploadDate ? new Date(p.uploadDate).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) : 'Recently'),
                        uploadDate: p.uploadDate || new Date().toISOString(),
                        totalPages: p.totalPages || 1,
                        fileBlob: p.fileBlob || p.fileData,
                        fileData: p.fileData || p.fileBlob
                    };
                });
                papers.sort((a, b) => new Date(b.uploadDate || 0) - new Date(a.uploadDate || 0));
                resolve(papers);
            };
            request.onerror = () => reject(request.error);
        });
    }

    /**
     * Retrieves a paper record including its underlying File/Blob.
     * @param {string} paperId
     * @returns {Promise<Object|null>}
     */
    async getPaperById(paperId) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            const tx = db.transaction(['papers'], 'readonly');
            const store = tx.objectStore('papers');
            const request = store.get(paperId);

            request.onsuccess = () => resolve(request.result || null);
            request.onerror = () => reject(request.error);
        });
    }

    /**
     * Stores the raw PDF binary directly in the dedicated 'pdf_binaries' IndexedDB store
     * and in-memory cache window._pdfBinaryCache, completely separate from JSON.stringify.
     * @param {string} paperId
     * @param {any} binaryData (ArrayBuffer, Uint8Array, Blob, File)
     * @returns {Promise<Uint8Array|null>}
     */
    async savePdfBinary(paperId, binaryData) {
        if (!paperId || !binaryData) return null;
        let uint8 = null;
        if (binaryData instanceof Uint8Array) {
            uint8 = binaryData;
        } else if (binaryData instanceof ArrayBuffer) {
            uint8 = new Uint8Array(binaryData);
        } else if (binaryData.buffer instanceof ArrayBuffer) {
            uint8 = new Uint8Array(binaryData.buffer, binaryData.byteOffset, binaryData.byteLength);
        } else {
            const buf = await this.toArrayBuffer(binaryData);
            if (buf) uint8 = new Uint8Array(buf);
        }
        if (!uint8 || uint8.byteLength === 0) return null;

        if (typeof window !== 'undefined') {
            window._pdfBinaryCache = window._pdfBinaryCache || {};
            window._pdfBinaryCache[paperId] = uint8;
        }

        try {
            const db = await this.getDatabase();
            if (db.objectStoreNames.contains('pdf_binaries')) {
                await new Promise((resolve, reject) => {
                    const tx = db.transaction(['pdf_binaries'], 'readwrite');
                    const store = tx.objectStore('pdf_binaries');
                    store.put({
                        paperId: paperId,
                        data: uint8,
                        size: uint8.byteLength,
                        updatedAt: Date.now()
                    });
                    tx.oncomplete = () => resolve(true);
                    tx.onerror = () => reject(tx.error);
                });
            }
        } catch (e) {
            console.warn('[ReferenceStorageService] Could not persist to pdf_binaries store:', e);
        }
        return uint8;
    }

    /**
     * Retrieves the raw PDF binary for a given paper ID.
     * Checks in-memory cache, then dedicated pdf_binaries store, then fallback stores.
     * @param {string} paperId
     * @returns {Promise<ArrayBuffer|null>}
     */
    async getPdfBinary(paperId) {
        if (!paperId) return null;
        // 1. Check in-memory cache
        if (typeof window !== 'undefined' && window._pdfBinaryCache && window._pdfBinaryCache[paperId]) {
            const cached = window._pdfBinaryCache[paperId];
            if (cached instanceof Uint8Array) {
                return cached.buffer.slice(cached.byteOffset, cached.byteOffset + cached.byteLength);
            }
            if (cached instanceof ArrayBuffer) return cached.slice(0);
        }

        // 2. Check dedicated pdf_binaries IndexedDB store
        try {
            const db = await this.getDatabase();
            if (db.objectStoreNames.contains('pdf_binaries')) {
                const record = await new Promise((resolve) => {
                    const tx = db.transaction(['pdf_binaries'], 'readonly');
                    const store = tx.objectStore('pdf_binaries');
                    const req = store.get(paperId);
                    req.onsuccess = () => resolve(req.result || null);
                    req.onerror = () => resolve(null);
                });
                if (record && record.data) {
                    const uint8 = (record.data instanceof Uint8Array) ? record.data : new Uint8Array(record.data);
                    if (typeof window !== 'undefined') {
                        window._pdfBinaryCache = window._pdfBinaryCache || {};
                        window._pdfBinaryCache[paperId] = uint8;
                    }
                    return uint8.buffer.slice(uint8.byteOffset, uint8.byteOffset + uint8.byteLength);
                }
            }
        } catch (dbErr) {
            console.warn('[ReferenceStorageService] Error getting from pdf_binaries:', dbErr);
        }

        // 3. Fallback to getRawPdfBuffer
        const rawBuf = await this.getRawPdfBuffer(paperId);
        if (rawBuf && typeof window !== 'undefined') {
            window._pdfBinaryCache = window._pdfBinaryCache || {};
            window._pdfBinaryCache[paperId] = new Uint8Array(rawBuf);
        }
        return rawBuf;
    }

    /**
     * Re-links or attaches an original PDF file binary to an existing paper.
     * Saves binary in dedicated IndexedDB store and memory cache.
     * @param {string} paperId
     * @param {File|Blob|ArrayBuffer} fileOrBuffer
     * @returns {Promise<boolean>}
     */
    async attachPdfBinary(paperId, fileOrBuffer) {
        if (!paperId || !fileOrBuffer) return false;
        try {
            const buf = await this.toArrayBuffer(fileOrBuffer);
            if (!buf || buf.byteLength === 0) return false;
            await this.savePdfBinary(paperId, buf);

            // Also update the paper record if found
            const paper = await this.getPaperById(paperId);
            if (paper) {
                paper.fileData = buf.slice(0);
                paper.fileBlob = this.toBlob(buf);
                await this.savePaper(paper);
            }
            return true;
        } catch (err) {
            console.warn('[ReferenceStorageService] Failed attaching PDF binary:', err);
            return false;
        }
    }

    /**
     * Directly retrieves the raw ArrayBuffer for a given paper ID.
     * Guaranteed to return a fresh non-detached ArrayBuffer or null.
     * @param {string} paperId
     * @returns {Promise<ArrayBuffer|null>}
     */
    async getRawPdfBuffer(paperId) {
        if (!paperId) return null;
        try {
            const paper = await this.getPaperById(paperId);
            if (!paper) return null;
            if (paper.fileData && paper.fileData instanceof ArrayBuffer && paper.fileData.byteLength > 0) {
                return paper.fileData.slice(0);
            }
            if (paper.fileData && ArrayBuffer.isView(paper.fileData)) {
                return paper.fileData.buffer.slice(paper.fileData.byteOffset, paper.fileData.byteOffset + paper.fileData.byteLength);
            }
            if (paper.fileBlob) {
                return await this.toArrayBuffer(paper.fileBlob);
            }
            return null;
        } catch (err) {
            console.warn('[ReferenceStorageService] Error retrieving raw PDF buffer:', err);
            return null;
        }
    }

    /**
     * Deletes a paper and all of its associated text index entries.
     * @param {string} paperId
     * @returns {Promise<boolean>}
     */
    async deletePaper(paperId) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            const tx = db.transaction(['papers', 'paper_text_index'], 'readwrite');
            const papersStore = tx.objectStore('papers');
            const indexStore = tx.objectStore('paper_text_index');

            papersStore.delete(paperId);

            const index = indexStore.index('paperId');
            const cursorReq = index.openKeyCursor(IDBKeyRange.only(paperId));

            cursorReq.onsuccess = (e) => {
                const cursor = e.target.result;
                if (cursor) {
                    indexStore.delete(cursor.primaryKey);
                    cursor.continue();
                }
            };

            tx.oncomplete = () => {
                // Asynchronously remove associated highlights if present
                if (db.objectStoreNames.contains('paper_highlights')) {
                    const hlTx = db.transaction(['paper_highlights'], 'readwrite');
                    const hlStore = hlTx.objectStore('paper_highlights');
                    const hlIdx = hlStore.index('paperId');
                    const hlReq = hlIdx.openKeyCursor(IDBKeyRange.only(paperId));
                    hlReq.onsuccess = (e) => {
                        const cur = e.target.result;
                        if (cur) {
                            hlStore.delete(cur.primaryKey);
                            cur.continue();
                        }
                    };
                }
                // Also remove dedicated PDF binary if present
                if (db.objectStoreNames.contains('pdf_binaries')) {
                    try {
                        const binTx = db.transaction(['pdf_binaries'], 'readwrite');
                        binTx.objectStore('pdf_binaries').delete(paperId);
                    } catch (_bErr) {}
                }
                if (typeof window !== 'undefined' && window._pdfBinaryCache) {
                    delete window._pdfBinaryCache[paperId];
                }
                resolve(true);
            };
            tx.onerror = () => reject(tx.error);
        });
    }

    // =========================================================================
    // 5. PDF Highlight Annotations System
    // =========================================================================

    /**
     * Saves or updates a highlight annotation in IndexedDB.
     * @param {Object} annotation
     * @returns {Promise<Object>}
     */
    async saveHighlight(annotation) {
        if (!annotation || !annotation.id || !annotation.paperId) {
            throw new Error('Invalid highlight annotation: id and paperId are required.');
        }
        const record = {
            id: annotation.id,
            paperId: annotation.paperId,
            pageNumber: Number(annotation.pageNumber) || 1,
            text: annotation.text || '',
            rects: annotation.rects || [],
            color: annotation.color || '#FEF08A',
            createdAt: annotation.createdAt || Date.now()
        };

        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            const tx = db.transaction(['paper_highlights'], 'readwrite');
            const store = tx.objectStore('paper_highlights');
            const req = store.put(record);
            req.onsuccess = () => resolve(record);
            req.onerror = () => reject(req.error);
        });
    }

    /**
     * Retrieves all highlights for a specific paper and page number.
     * @param {string} paperId
     * @param {number} pageNumber
     * @returns {Promise<Array>}
     */
    async getHighlightsForPage(paperId, pageNumber) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            if (!db.objectStoreNames.contains('paper_highlights')) {
                resolve([]);
                return;
            }
            const tx = db.transaction(['paper_highlights'], 'readonly');
            const store = tx.objectStore('paper_highlights');
            const index = store.index('paper_page');
            const req = index.getAll(IDBKeyRange.only([paperId, Number(pageNumber)]));
            req.onsuccess = () => resolve(req.result || []);
            req.onerror = () => reject(req.error);
        });
    }

    /**
     * Retrieves all highlights for a given paper across all pages.
     * @param {string} paperId
     * @returns {Promise<Array>}
     */
    async getHighlightsForPaper(paperId) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            if (!db.objectStoreNames.contains('paper_highlights')) {
                resolve([]);
                return;
            }
            const tx = db.transaction(['paper_highlights'], 'readonly');
            const store = tx.objectStore('paper_highlights');
            const index = store.index('paperId');
            const req = index.getAll(IDBKeyRange.only(paperId));
            req.onsuccess = () => resolve(req.result || []);
            req.onerror = () => reject(req.error);
        });
    }

    /**
     * Deletes a highlight annotation by its ID.
     * @param {string} highlightId
     * @returns {Promise<boolean>}
     */
    async deleteHighlight(highlightId) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            if (!db.objectStoreNames.contains('paper_highlights')) {
                resolve(false);
                return;
            }
            const tx = db.transaction(['paper_highlights'], 'readwrite');
            const store = tx.objectStore('paper_highlights');
            const req = store.delete(highlightId);
            req.onsuccess = () => resolve(true);
            req.onerror = () => reject(req.error);
        });
    }

    /**
     * Generates an ephemeral Object URL for viewing the PDF in an iframe or viewer.
     * @param {Blob|File} fileBlob
     * @returns {string}
     */
    createPdfObjectUrl(fileBlob) {
        if (!fileBlob || typeof URL === 'undefined') return '';
        return URL.createObjectURL(fileBlob);
    }

    /**
     * Revokes an ephemeral Object URL.
     * @param {string} url
     */
    revokePdfObjectUrl(url) {
        if (url && typeof URL === 'undefined') {
            URL.revokeObjectURL(url);
        }
    }
}

if (typeof window !== 'undefined') {
    window.ReferenceStorageService = ReferenceStorageService;
    window.PdfProcessingError = PdfProcessingError;
}

export default ReferenceStorageService;
