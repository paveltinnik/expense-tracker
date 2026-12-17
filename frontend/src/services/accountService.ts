// src/services/accountService.ts
import { api } from '../lib/api';
import type { Account, AccountInput, UpdateAccountInput } from '../types';

export const accountService = {
    list: () => api<Account[]>('/accounts'),
    get: (id: string) => api<Account>(`/accounts/${id}`),
    create: (body: AccountInput) =>
        api<Account>('/accounts', { method: 'POST', body: JSON.stringify(body) }),
    update: (id: string, body: UpdateAccountInput) =>
        api<Account>(`/accounts/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
    remove: (id: string) => api<void>(`/accounts/${id}`, { method: 'DELETE' }),
};