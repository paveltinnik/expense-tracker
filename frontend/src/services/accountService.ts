import { api } from '../lib/api';
import type { Account, AccountInput } from '../types';

export const accountService = {
    list: () => api<Account[]>('/accounts'),
    create: (body: AccountInput) =>
        api<Account>('/accounts', { method: 'POST', body: JSON.stringify(body) }),
    update: (id: string, body: AccountInput) =>
        api<Account>(`/accounts/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
    remove: (id: string) => api<void>(`/accounts/${id}`, { method: 'DELETE' }),
};