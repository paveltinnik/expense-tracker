import { api } from '../lib/api';
import type { Transaction, TransactionInput } from '../types';

interface DateRange {
    from?: string;   // ISO-8601 Instant, e.g. "2026-01-01T00:00:00Z"
    to?: string;
}

function buildQuery(range?: DateRange): string {
    if (!range || (!range.from && !range.to)) return '';
    const params = new URLSearchParams();
    if (range.from) params.set('from', range.from);
    if (range.to) params.set('to', range.to);
    const qs = params.toString();
    return qs ? `?${qs}` : '';
}

export const transactionService = {
    list: (range?: DateRange) =>
        api<Transaction[]>(`/transactions${buildQuery(range)}`),

    getById: (id: string) =>
        api<Transaction>(`/transactions/${id}`),

    create: (body: TransactionInput) =>
        api<Transaction>('/transactions', {
            method: 'POST',
            body: JSON.stringify(body),
        }),

    // ⚠️ PATCH — not PUT. Spring returns 405 for PUT.
    update: (id: string, body: Partial<TransactionInput>) =>
        api<Transaction>(`/transactions/${id}`, {
            method: 'PATCH',
            body: JSON.stringify(body),
        }),

    remove: (id: string) => api<void>(`/transactions/${id}`, { method: 'DELETE' }),
};