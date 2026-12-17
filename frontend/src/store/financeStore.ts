import {create} from 'zustand';
import {accountService} from '../services/accountService';
import {categoryService} from '../services/categoryService';
import {transactionService} from '../services/transactionService';
import type {
    Account, Category, Transaction, CategoryType,
    AccountInput, CategoryInput, TransactionInput, UpdateAccountInput,
} from '../types';

/**
 * The backend returns transactions with nested `account` and `category` objects
 * (TransactionResponse). The frontend reads flat `accountId`, `categoryId`, `type`
 * throughout. Normalize here once so every consumer can use flat fields.
 */
function normalizeTransaction(raw: any): Transaction {
    const accountId = raw.account?.id ?? raw.accountId ?? '';
    const categoryId = raw.category?.id ?? raw.categoryId ?? '';
    const type: CategoryType =
        (raw.category?.type ?? raw.type ?? 'EXPENSE').toString().toUpperCase() === 'INCOME'
            ? 'INCOME'
            : 'EXPENSE';

    return {
        ...raw,
        accountId,
        categoryId,
        type,
    } as Transaction;
}

const sortTxns = (list: Transaction[]): Transaction[] =>
    [...list].sort((a, b) => (b.occurredAt || '').localeCompare(a.occurredAt || ''));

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
    updateAccount: (id: string, input: UpdateAccountInput) => Promise<void>;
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
        set({loading: true, error: null});
        try {
            const [accounts, categories, rawTxns] = await Promise.all([
                accountService.list().catch(() => [] as Account[]),
                categoryService.list().catch(() => [] as Category[]),
                transactionService.list().catch(() => [] as Transaction[]),
            ]);

            const transactions = sortTxns(
                (rawTxns || []).map(normalizeTransaction)
            );

            set({accounts, categories, transactions, loading: false, loaded: true});
        } catch (e) {
            set({loading: false, loaded: true, error: (e as Error).message});
        }
    },

    reset: () =>
        set({
            accounts: [], categories: [], transactions: [],
            loading: false, loaded: false, error: null,
        }),

    addAccount: async (input) => {
        await accountService.create(input);
        await get().loadAll();
    },
    updateAccount: async (id, input) => {
        await accountService.update(id, input);
        await get().loadAll();
    },
    deleteAccount: async (id) => {
        await accountService.remove(id);
        await get().loadAll();
    },

    addCategory: async (input) => {
        await categoryService.create(input);
        await get().loadAll();
    },
    updateCategory: async (id, input) => {
        await categoryService.update(id, input);
        await get().loadAll();
    },
    deleteCategory: async (id) => {
        await categoryService.remove(id);
        await get().loadAll();
    },

    addTransaction: async (input) => {
        await transactionService.create(input);
        await get().loadAll();
    },
    updateTransaction: async (id, input) => {
        await transactionService.update(id, input);
        await get().loadAll();
    },
    deleteTransaction: async (id) => {
        await transactionService.remove(id);
        await get().loadAll();
    },
}));