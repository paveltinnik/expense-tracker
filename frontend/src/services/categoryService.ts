import { api } from '../lib/api';
import type { Category, CategoryInput } from '../types';

export const categoryService = {
    list: () => api<Category[]>('/categories'),
    create: (body: CategoryInput) =>
        api<Category>('/categories', { method: 'POST', body: JSON.stringify(body) }),
    update: (id: string, body: CategoryInput) =>
        api<Category>(`/categories/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
    remove: (id: string) => api<void>(`/categories/${id}`, { method: 'DELETE' }),
};