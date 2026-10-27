/**
 * ReferenceCategoryManager.js
 * 
 * Production-ready Vanilla JS / ES6 Nested Category Management Engine
 * for the "Scientific Reference Center" in LabCalc Pro.
 * 
 * Supports infinite depth hierarchical trees, breadcrumb trails, cycle detection,
 * recursive statistics, cascading deletions, paper relocation, and reactive subscriptions.
 *
 * @module ReferenceCategoryManager
 */

/**
 * Curated LabCalc Pro theme color tag palette.
 */
export const LAB_CALC_ACCENT_COLORS = [
    '#06B6D4', // Cyan
    '#3B82F6', // Blue
    '#10B981', // Emerald
    '#8B5CF6', // Purple
    '#F59E0B', // Amber
    '#0284C7', // Sky Blue
    '#059669', // Deep Emerald
    '#EC4899', // Pink
    '#14B8A6', // Teal
    '#6366F1'  // Indigo
];

/**
 * Initial curated default scientific categories.
 * Set to empty array to ensure no mock/dummy categories appear by default.
 */
export const DEFAULT_INITIAL_CATEGORIES = [];

export class CategoryError extends Error {
    constructor(message, code) {
        super(message);
        this.name = 'CategoryError';
        this.code = code;
    }
}

/**
 * Nested Category Management Engine
 */
export class ReferenceCategoryManager {
    /**
     * @param {Object} [config]
     * @param {string} [config.dbName='LabCalc_Reference_Center_DB']
     * @param {number} [config.dbVersion=3]
     */
    constructor(config = {}) {
        this.dbName = config.dbName || 'LabCalc_Reference_Center_DB';
        this.dbVersion = config.dbVersion || 3;
        this._dbPromise = null;
        this._subscribers = new Set();
        this._isSeeded = false;
    }

    /**
     * Singleton instance accessor.
     */
    static getInstance(config) {
        if (!ReferenceCategoryManager._instance) {
            ReferenceCategoryManager._instance = new ReferenceCategoryManager(config);
        }
        return ReferenceCategoryManager._instance;
    }

    // =========================================================================
    // 1. Reactive State Update & Listener System
    // =========================================================================

    /**
     * Subscribes to category and paper movement updates.
     * @param {Function} listener Receives ({ event: string, data: any, tree: Array })
     * @returns {Function} Unsubscribe function
     */
    subscribe(listener) {
        if (typeof listener !== 'function') {
            throw new TypeError('Subscriber listener must be a function');
        }
        this._subscribers.add(listener);
        return () => {
            this._subscribers.delete(listener);
        };
    }

    /**
     * Broadcasts state update to all registered listeners and window CustomEvent.
     * @private
     */
    async _notifySubscribers(eventType, payload) {
        let currentTree = null;
        try {
            currentTree = await this.getCategoryTree();
        } catch (_err) {
            // Non-blocking if tree construction fails
        }

        const notification = {
            event: eventType,
            data: payload,
            tree: currentTree,
            timestamp: new Date().toISOString()
        };

        for (const listener of this._subscribers) {
            try {
                listener(notification);
            } catch (err) {
                console.error('[ReferenceCategoryManager] Listener error:', err);
            }
        }

        // Dispatch DOM CustomEvent for browser components / WebViews
        if (typeof window !== 'undefined' && typeof window.dispatchEvent === 'function') {
            try {
                window.dispatchEvent(new CustomEvent('labcalc:categories-updated', {
                    detail: notification
                }));
            } catch (_e) {
                // Ignore DOM dispatch error in non-DOM test runners
            }
        }
    }

    // =========================================================================
    // 2. Database Connection & Default Seeding
    // =========================================================================

    /**
     * Opens or accesses the shared IndexedDB instance.
     * @returns {Promise<IDBDatabase>}
     */
    async getDatabase() {
        if (this._dbPromise) {
            return this._dbPromise;
        }

        this._dbPromise = new Promise((resolve, reject) => {
            if (typeof indexedDB === 'undefined') {
                reject(new CategoryError('IndexedDB is not available in this environment', 'NO_INDEXED_DB'));
                return;
            }

            const request = indexedDB.open(this.dbName, this.dbVersion);

            request.onupgradeneeded = (event) => {
                const db = event.target.result;

                // Ensure papers store exists
                if (!db.objectStoreNames.contains('papers')) {
                    const papersStore = db.createObjectStore('papers', { keyPath: 'id' });
                    papersStore.createIndex('title', 'title', { unique: false });
                    papersStore.createIndex('doi', 'doi', { unique: false });
                    papersStore.createIndex('categoryId', 'categoryId', { unique: false });
                    papersStore.createIndex('uploadDate', 'uploadDate', { unique: false });
                }

                // Ensure paper_text_index store exists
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

                // Ensure categories store exists
                if (!db.objectStoreNames.contains('categories')) {
                    const categoriesStore = db.createObjectStore('categories', { keyPath: 'id' });
                    categoriesStore.createIndex('parentId', 'parentId', { unique: false });
                    categoriesStore.createIndex('name', 'name', { unique: false });
                    categoriesStore.createIndex('createdAt', 'createdAt', { unique: false });
                }

                // Ensure paper_highlights store exists
                if (!db.objectStoreNames.contains('paper_highlights')) {
                    const highlightsStore = db.createObjectStore('paper_highlights', { keyPath: 'id' });
                    highlightsStore.createIndex('paperId', 'paperId', { unique: false });
                    highlightsStore.createIndex('pageNumber', 'pageNumber', { unique: false });
                    highlightsStore.createIndex('paper_page', ['paperId', 'pageNumber'], { unique: false });
                    highlightsStore.createIndex('createdAt', 'createdAt', { unique: false });
                }
            };

            request.onsuccess = async (event) => {
                const db = event.target.result;
                try {
                    await this._seedInitialCategoriesIfEmpty(db);
                } catch (e) {
                    console.warn('[ReferenceCategoryManager] Seeding warning:', e);
                }
                resolve(db);
            };

            request.onerror = (event) => {
                reject(new CategoryError('Failed to open categories database', 'IDB_OPEN_ERROR'));
            };
        });

        return this._dbPromise;
    }

    /**
     * Seeds initial default categories if the store is empty.
     * @private
     */
    async _seedInitialCategoriesIfEmpty(db) {
        this._isSeeded = true;
        // Never seed default or mock categories; folders must start empty
        return Promise.resolve();
    }

    /**
     * Executes a Promise-wrapped transaction.
     * @private
     */
    async _transaction(storeNames, mode, callback) {
        const db = await this.getDatabase();
        return new Promise((resolve, reject) => {
            const tx = db.transaction(storeNames, mode);
            const stores = storeNames.length === 1
                ? tx.objectStore(storeNames[0])
                : storeNames.map((name) => tx.objectStore(name));

            let result;
            tx.oncomplete = () => resolve(result);
            tx.onerror = () => reject(tx.error);
            tx.onabort = () => reject(tx.error || new Error('Transaction aborted'));

            try {
                result = callback(tx, stores);
            } catch (err) {
                tx.abort();
                reject(err);
            }
        });
    }

    // =========================================================================
    // 3. Core Category CRUD Operations
    // =========================================================================

    /**
     * Creates a new nested category.
     * 
     * @param {string} name Category display name
     * @param {string|null} [parentId=null] ID of parent category or null for root
     * @param {string|null} [colorTag=null] Hex color code
     * @returns {Promise<Object>} Created category record
     */
    async createCategory(name, parentId = null, colorTag = null) {
        const trimmedName = (name || '').trim();
        if (!trimmedName) {
            throw new CategoryError('Category name cannot be empty', 'INVALID_NAME');
        }

        // Validate parentId if provided
        if (parentId) {
            const parent = await this.getCategoryById(parentId);
            if (!parent) {
                throw new CategoryError(`Parent category "${parentId}" does not exist`, 'PARENT_NOT_FOUND');
            }
        }

        // Check for duplicate name under same parent
        const existingSiblings = await this.getChildrenCategories(parentId);
        if (existingSiblings.some((cat) => cat.name.toLowerCase() === trimmedName.toLowerCase())) {
            throw new CategoryError(`A category named "${trimmedName}" already exists at this level`, 'DUPLICATE_NAME');
        }

        const id = `cat_${Date.now()}_${Math.random().toString(36).substring(2, 7)}`;
        const chosenColor = colorTag || LAB_CALC_ACCENT_COLORS[Math.floor(Math.random() * LAB_CALC_ACCENT_COLORS.length)];

        const category = {
            id,
            name: trimmedName,
            parentId: parentId || null,
            colorTag: chosenColor,
            createdAt: new Date().toISOString()
        };

        await this._transaction(['categories'], 'readwrite', (tx, store) => {
            store.put(category);
        });

        await this._notifySubscribers('CATEGORY_CREATED', category);
        return category;
    }

    /**
     * Renames an existing category.
     * 
     * @param {string} categoryId
     * @param {string} newName
     * @returns {Promise<Object>} Updated category
     */
    async renameCategory(categoryId, newName) {
        const trimmed = (newName || '').trim();
        if (!trimmed) {
            throw new CategoryError('Category name cannot be empty', 'INVALID_NAME');
        }

        const category = await this.getCategoryById(categoryId);
        if (!category) {
            throw new CategoryError(`Category "${categoryId}" not found`, 'NOT_FOUND');
        }

        // Check duplicate name among siblings
        const siblings = await this.getChildrenCategories(category.parentId);
        if (siblings.some((s) => s.id !== categoryId && s.name.toLowerCase() === trimmed.toLowerCase())) {
            throw new CategoryError(`Another category named "${trimmed}" already exists at this level`, 'DUPLICATE_NAME');
        }

        category.name = trimmed;

        await this._transaction(['categories'], 'readwrite', (tx, store) => {
            store.put(category);
        });

        await this._notifySubscribers('CATEGORY_RENAMED', category);
        return category;
    }

    /**
     * Updates category properties (name, parentId, colorTag) with cycle detection.
     * 
     * @param {string} categoryId
     * @param {Object} updates { name?, parentId?, colorTag? }
     * @returns {Promise<Object>}
     */
    async updateCategory(categoryId, updates = {}) {
        const category = await this.getCategoryById(categoryId);
        if (!category) {
            throw new CategoryError(`Category "${categoryId}" not found`, 'NOT_FOUND');
        }

        // If parentId is changing, perform Cycle Detection
        if (updates.parentId !== undefined && updates.parentId !== category.parentId) {
            const targetParentId = updates.parentId;
            if (targetParentId === categoryId) {
                throw new CategoryError('A category cannot be its own parent', 'CYCLE_DETECTED');
            }

            if (targetParentId !== null) {
                // Verify target parent exists
                const targetParent = await this.getCategoryById(targetParentId);
                if (!targetParent) {
                    throw new CategoryError(`Target parent category "${targetParentId}" does not exist`, 'PARENT_NOT_FOUND');
                }

                // Verify target parent is not a descendant of categoryId
                const descendantIds = await this.getSubCategoryIds(categoryId, false);
                if (descendantIds.includes(targetParentId)) {
                    throw new CategoryError('Cannot move a category into one of its own subcategories (cycle detected)', 'CYCLE_DETECTED');
                }
            }
            category.parentId = targetParentId;
        }

        if (updates.name !== undefined) {
            const trimmed = updates.name.trim();
            if (!trimmed) throw new CategoryError('Name cannot be empty', 'INVALID_NAME');
            category.name = trimmed;
        }

        if (updates.colorTag !== undefined && updates.colorTag) {
            category.colorTag = updates.colorTag;
        }

        await this._transaction(['categories'], 'readwrite', (tx, store) => {
            store.put(category);
        });

        await this._notifySubscribers('CATEGORY_UPDATED', category);
        return category;
    }

    /**
     * Deletes a category with customizable deletion strategy:
     * - 'cascade': Recursively deletes all subcategories and their paper records.
     * - 'move_to_root': Reparents all direct subcategories to root (null) and unbinds papers to root/null.
     * - 'move_to_parent': Reparents subcategories and papers to deleted category's parent.
     * 
     * @param {string} categoryId
     * @param {Object} [options]
     * @param {'cascade'|'move_to_root'|'move_to_parent'} [options.strategy='move_to_root']
     * @returns {Promise<{ deletedCategoryIds: string[], affectedPapersCount: number }>}
     */
    async deleteCategory(categoryId, options = {}) {
        const strategy = options.strategy || 'move_to_root';
        const target = await this.getCategoryById(categoryId);
        if (!target) {
            throw new CategoryError(`Category "${categoryId}" not found`, 'NOT_FOUND');
        }

        const allCategories = await this.getAllCategories();
        const descendantIds = this._collectDescendantIdsSync(categoryId, allCategories);
        const categoriesToDelete = strategy === 'cascade' ? [categoryId, ...descendantIds] : [categoryId];

        let affectedPapersCount = 0;

        await this._transaction(['categories', 'papers', 'paper_text_index'], 'readwrite', (tx, [catStore, paperStore, textIndexStore]) => {
            // 1. Handle subcategories
            if (strategy === 'move_to_root') {
                for (const cat of allCategories) {
                    if (cat.parentId === categoryId) {
                        cat.parentId = null;
                        catStore.put(cat);
                    }
                }
            } else if (strategy === 'move_to_parent') {
                for (const cat of allCategories) {
                    if (cat.parentId === categoryId) {
                        cat.parentId = target.parentId;
                        catStore.put(cat);
                    }
                }
            }

            // 2. Delete target categories
            for (const id of categoriesToDelete) {
                catStore.delete(id);
            }

            // 3. Handle papers
            const paperCursor = paperStore.openCursor();
            paperCursor.onsuccess = (e) => {
                const cursor = e.target.result;
                if (cursor) {
                    const paper = cursor.value;
                    if (categoriesToDelete.includes(paper.categoryId)) {
                        affectedPapersCount++;
                        if (strategy === 'cascade') {
                            // Delete paper & text index
                            paperStore.delete(paper.id);
                            // Delete associated text index
                            const textIdx = textIndexStore.index('paperId');
                            const textReq = textIdx.openKeyCursor(IDBKeyRange.only(paper.id));
                            textReq.onsuccess = (te) => {
                                const tCursor = te.target.result;
                                if (tCursor) {
                                    textIndexStore.delete(tCursor.primaryKey);
                                    tCursor.continue();
                                }
                            };
                        } else if (strategy === 'move_to_parent') {
                            paper.categoryId = target.parentId;
                            paperStore.put(paper);
                        } else {
                            // move_to_root
                            paper.categoryId = null;
                            paperStore.put(paper);
                        }
                    }
                    cursor.continue();
                }
            };
        });

        const result = {
            deletedCategoryIds: categoriesToDelete,
            affectedPapersCount
        };

        await this._notifySubscribers('CATEGORY_DELETED', result);
        return result;
    }

    // =========================================================================
    // 4. Paper Movement Between Categories
    // =========================================================================

    /**
     * Moves a single paper to a new category.
     * 
     * @param {string} paperId
     * @param {string|null} newCategoryId
     * @returns {Promise<Object>} Updated paper
     */
    async movePaper(paperId, newCategoryId) {
        if (newCategoryId !== null) {
            const cat = await this.getCategoryById(newCategoryId);
            if (!cat) {
                throw new CategoryError(`Destination category "${newCategoryId}" not found`, 'NOT_FOUND');
            }
        }

        let updatedPaper = null;

        await this._transaction(['papers'], 'readwrite', (tx, paperStore) => {
            const req = paperStore.get(paperId);
            req.onsuccess = () => {
                const paper = req.result;
                if (!paper) {
                    throw new CategoryError(`Paper "${paperId}" not found`, 'PAPER_NOT_FOUND');
                }
                paper.categoryId = newCategoryId;
                paperStore.put(paper);
                updatedPaper = paper;
            };
        });

        await this._notifySubscribers('PAPER_MOVED', {
            paperId,
            newCategoryId,
            paper: updatedPaper
        });

        if (typeof window !== 'undefined' && typeof window.dispatchEvent === 'function') {
            try {
                window.dispatchEvent(new CustomEvent('labcalc:paper-moved', {
                    detail: { paperId, newCategoryId }
                }));
            } catch (_e) {}
        }

        return updatedPaper;
    }

    /**
     * Batch moves multiple papers to a target category in a single transaction.
     * 
     * @param {string[]} paperIds
     * @param {string|null} newCategoryId
     * @returns {Promise<number>} Number of moved papers
     */
    async batchMovePapers(paperIds, newCategoryId) {
        if (!Array.isArray(paperIds) || paperIds.length === 0) return 0;

        if (newCategoryId !== null) {
            const cat = await this.getCategoryById(newCategoryId);
            if (!cat) {
                throw new CategoryError(`Destination category "${newCategoryId}" not found`, 'NOT_FOUND');
            }
        }

        let movedCount = 0;

        await this._transaction(['papers'], 'readwrite', (tx, paperStore) => {
            for (const pid of paperIds) {
                const req = paperStore.get(pid);
                req.onsuccess = () => {
                    const paper = req.result;
                    if (paper) {
                        paper.categoryId = newCategoryId;
                        paperStore.put(paper);
                        movedCount++;
                    }
                };
            }
        });

        await this._notifySubscribers('PAPERS_BATCH_MOVED', {
            paperIds,
            newCategoryId,
            count: movedCount
        });

        return movedCount;
    }

    // =========================================================================
    // 5. Tree Traversal, Breadcrumb Trails & Statistics
    // =========================================================================

    /**
     * Retrieves all categories flat from IndexedDB.
     * @returns {Promise<Array<Object>>}
     */
    async getAllCategories() {
        return this._transaction(['categories'], 'readonly', (tx, store) => {
            return new Promise((resolve, reject) => {
                const req = store.getAll();
                req.onsuccess = () => {
                    const dummyNames = [
                        'analytical chemistry', 'spectroscopy', 'ft-ir & raman',
                        '1h & 13c nmr', 'synthesis & protocols', 'organic synthesis', 'safety & sds'
                    ];
                    const items = (req.result || []).filter(c => {
                        const name = (c.name || '').toLowerCase();
                        return !c.id.startsWith('cat_') && !dummyNames.includes(name);
                    });
                    resolve(items);
                };
                req.onerror = () => reject(req.error);
            });
        });
    }

    /**
     * Retrieves a single category by ID.
     * @param {string} categoryId
     * @returns {Promise<Object|null>}
     */
    async getCategoryById(categoryId) {
        if (!categoryId) return null;
        return this._transaction(['categories'], 'readonly', (tx, store) => {
            return new Promise((resolve, reject) => {
                const req = store.get(categoryId);
                req.onsuccess = () => resolve(req.result || null);
                req.onerror = () => reject(req.error);
            });
        });
    }

    /**
     * Retrieves immediate children of a given parentId.
     * @param {string|null} parentId
     * @returns {Promise<Array<Object>>}
     */
    async getChildrenCategories(parentId) {
        const all = await this.getAllCategories();
        return all.filter((c) => c.parentId === parentId);
    }

    /**
     * Recursively retrieves all descendant subcategory IDs.
     * 
     * @param {string} categoryId
     * @param {boolean} [includeSelf=true]
     * @returns {Promise<string[]>}
     */
    async getSubCategoryIds(categoryId, includeSelf = true) {
        const all = await this.getAllCategories();
        const descendantIds = this._collectDescendantIdsSync(categoryId, all);
        return includeSelf ? [categoryId, ...descendantIds] : descendantIds;
    }

    /**
     * Internal synchronous helper to collect descendant IDs from a pre-fetched list.
     * @private
     */
    _collectDescendantIdsSync(categoryId, allCategories) {
        const result = [];
        const queue = [categoryId];

        while (queue.length > 0) {
            const current = queue.shift();
            for (const cat of allCategories) {
                if (cat.parentId === current && !result.includes(cat.id)) {
                    result.push(cat.id);
                    queue.push(cat.id);
                }
            }
        }
        return result;
    }

    /**
     * Returns the breadcrumb trail navigation array from root down to categoryId.
     * Example: [{ id: null, name: 'All References' }, { id: 'c1', name: 'Organic Chem' }, { id: 'c2', name: 'Catalysis' }]
     * 
     * @param {string|null} categoryId
     * @returns {Promise<Array<{ id: string|null, name: string, colorTag?: string }>>}
     */
    async getBreadcrumbTrail(categoryId) {
        const breadcrumbs = [
            { id: null, name: 'All References', colorTag: '#38BDF8' }
        ];

        if (!categoryId) {
            return breadcrumbs;
        }

        const all = await this.getAllCategories();
        const catMap = new Map(all.map((c) => [c.id, c]));

        const path = [];
        let curr = catMap.get(categoryId);

        // Guard against cycles in traversal
        const visited = new Set();
        while (curr && !visited.has(curr.id)) {
            visited.add(curr.id);
            path.unshift({
                id: curr.id,
                name: curr.name,
                colorTag: curr.colorTag
            });
            curr = curr.parentId ? catMap.get(curr.parentId) : null;
        }

        return [...breadcrumbs, ...path];
    }

    /**
     * Builds and returns the complete nested category tree with direct and recursive paper counts.
     * 
     * @returns {Promise<Array<Object>>} Root category nodes with nested `children` arrays
     */
    async getCategoryTree() {
        const [categories, papers] = await Promise.all([
            this.getAllCategories(),
            this._getAllPapersMetadata()
        ]);

        // 1. Calculate direct paper counts per category
        const directCounts = new Map();
        for (const paper of papers) {
            const catId = paper.categoryId || null;
            directCounts.set(catId, (directCounts.get(catId) || 0) + 1);
        }

        // 2. Map categories into tree node objects
        const nodeMap = new Map();
        for (const cat of categories) {
            nodeMap.set(cat.id, {
                id: cat.id,
                name: cat.name,
                parentId: cat.parentId,
                colorTag: cat.colorTag,
                createdAt: cat.createdAt,
                directPaperCount: directCounts.get(cat.id) || 0,
                totalPaperCount: directCounts.get(cat.id) || 0,
                children: []
            });
        }

        // 3. Assemble nested children
        const rootNodes = [];
        for (const cat of categories) {
            const node = nodeMap.get(cat.id);
            if (cat.parentId && nodeMap.has(cat.parentId)) {
                nodeMap.get(cat.parentId).children.push(node);
            } else {
                rootNodes.push(node);
            }
        }

        // 4. Compute recursive paper counts (bottom-up aggregation)
        const computeRecursiveCounts = (node) => {
            let total = node.directPaperCount;
            for (const child of node.children) {
                total += computeRecursiveCounts(child);
            }
            node.totalPaperCount = total;
            return total;
        };

        for (const root of rootNodes) {
            computeRecursiveCounts(root);
        }

        return rootNodes;
    }

    /**
     * Calculates the total recursive paper count for a given category.
     * 
     * @param {string|null} categoryId
     * @returns {Promise<number>}
     */
    async getPaperCountRecursive(categoryId) {
        if (categoryId === null) {
            const papers = await this._getAllPapersMetadata();
            return papers.length;
        }

        const subCategoryIds = await this.getSubCategoryIds(categoryId, true);
        const papers = await this._getAllPapersMetadata();
        return papers.filter((p) => subCategoryIds.includes(p.categoryId)).length;
    }

    /**
     * Internal helper to fetch all papers metadata.
     * @private
     */
    async _getAllPapersMetadata() {
        return this._transaction(['papers'], 'readonly', (tx, store) => {
            return new Promise((resolve, reject) => {
                const req = store.getAll();
                req.onsuccess = () => resolve(req.result || []);
                req.onerror = () => reject(req.error);
            });
        });
    }
}

if (typeof window !== 'undefined') {
    window.ReferenceCategoryManager = ReferenceCategoryManager;
    window.CategoryError = CategoryError;
    window.DEFAULT_INITIAL_CATEGORIES = DEFAULT_INITIAL_CATEGORIES;
    window.LAB_CALC_ACCENT_COLORS = LAB_CALC_ACCENT_COLORS;
}

export default ReferenceCategoryManager;
