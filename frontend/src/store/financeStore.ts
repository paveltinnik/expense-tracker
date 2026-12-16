import { create } from 'zustand';
import { accountService } from '../services/accountService';
import { categoryService } from '../services/categoryService';
import { transactionService } from '../services/transactionService';
import type {
    Account, Category, Transaction, CategoryType,
    AccountInput, CategoryInput, TransactionInput,
} from '../types';

/**
 * The backend derives a transaction's type from its category
 * (Transaction.type = Category.type) but may not include it in the
 * response DTO. We enrich here so every component can rely on `t.type`.
 */
function enrichWithType(
    transactions: Transaction[],
    categories: Category[]
): Transaction[] {
    const catMap = new Map(categories.map((c) => [c.id, c]));
    return transactions.map((t) => ({
        ...t,
        type:
            t.type ??                                   // trust backend if present
            (catMap.get(t.categoryId)?.type as CategoryType | undefined) ??
            'EXPENSE',                                  // last-resort default
    }));
}

const sortTxns = (list: Transaction[]): Transaction[] =>
    [...list].sort((a, b) =>
        (b.occurredAt || '').localeCompare(a.occurredAt || '')
    );

interface FinanceState {
    accounts: Account[];
    categories: Category[];
    transactions: Transaction[];
    loading: boolean;
    loaded: boolean;
    error: string | null;
    loadAll: () => Promise<void>;
    reset: () => void;
    addAccount: (input: AccountInput) => Promise<void>;
    updateAccount: (id: string, input: AccountInput) => Promise<void>;
    deleteAccount: (id: string) => Promise<void>;
    addCategory: (input: CategoryInput) => Promise<void>;
    updateCategory: (id: string, input: CategoryInput) => Promise<void>;
    deleteCategory: (id: string) => Promise<void>;
    addTransaction: (input: TransactionInput) => Promise<void>;
    updateTransaction: (id: string, input: Partial<TransactionInput>) => Promise<void>;
    deleteTransaction: (id: string) => Promise<void>;
}

export const useFinanceStore = create<FinanceState>((set, get) => ({
    accounts: [],
    categories: [],
    transactions: [],
    loading: false,
    loaded: false,
    error: null,

    loadAll: async () => {
        set({ loading: true, error: null });
        try {
            const [accounts, categories, rawTxns] = await Promise.all([
                accountService.list().catch(() => [] as Account[]),
                categoryService.list().catch(() => [] as Category[]),
                transactionService.list().catch(() => [] as Transaction[]),
            ]);
            // ── enrich happens once here; every component gets correct `type` ──
            const transactions = sortTxns(enrichWithType(rawTxns, categories));
            set({ accounts, categories, transactions, loading: false, loaded: true });
        } catch (e) {
            set({ loading: false, loaded: true, error: (e as Error).message });
        }
    },

    reset: () =>
        set({
            accounts: [], categories: [], transactions: [],
            loading: false, loaded: false, error: null,
        }),

    addAccount: async (input) => { await accountService.create(input); await get().loadAll(); },
    updateAccount: async (id, input) => { await accountService.update(id, input); await get().loadAll(); },
    deleteAccount: async (id) => { await accountService.remove(id); await get().loadAll(); },

    addCategory: async (input) => { await categoryService.create(input); await get().loadAll(); },
    updateCategory: async (id, input) => { await categoryService.update(id, input); await get().loadAll(); },
    deleteCategory: async (id) => { await categoryService.remove(id); await get().loadAll(); },

    addTransaction: async (input) => { await transactionService.create(input); await get().loadAll(); },
    updateTransaction: async (id, input) => { await transactionService.update(id, input); await get().loadAll(); },
    deleteTransaction: async (id) => { await transactionService.remove(id); await get().loadAll(); },
}));