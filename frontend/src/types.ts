export type CategoryType = 'INCOME' | 'EXPENSE';

export interface User {
    id?: number;
    login?: string;
    name?: string;
    email?: string;
    username?: string;
}

export interface Account {
    id: string;
    name: string;
    balance: number;
    currency?: string;
    color?: string;
}

export interface AccountInput {
    name: string;
    balance: number;
    currency?: string;
    color?: string;
}

export interface Category {
    id: string;
    name: string;
    type: CategoryType;
    icon?: string;
    color?: string;
}

export interface CategoryInput {
    name: string;
    type: CategoryType;
    icon?: string;
    color?: string;
}

export interface Transaction {
    id: string;
    categoryId: string;
    accountId: string;
    amount: number;
    description: string | null;
    occurredAt: string;
    type?: CategoryType;   // ← optional: backend may or may not include it
}

export interface TransactionInput {
    accountId: string;
    categoryId: string;
    amount: number;
    occurredAt: string;
    description?: string | null;
}