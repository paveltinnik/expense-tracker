import type { User } from '../types';

export function fmtMoney(n: number, currency = 'USD'): string {
    return new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency,
        maximumFractionDigits: 2,
    }).format(n || 0);
}

export function fmtDate(d: string): string {
    return new Date(d).toLocaleDateString('en-US', {
        month: 'short',
        day: 'numeric',
        year: 'numeric',
    });
}

export function fmtShortDate(d: string | Date): string {
    return new Date(d).toLocaleDateString('en-US', {
        month: 'short',
        day: 'numeric',
    });
}

export function displayName(u: User | null | undefined): string {
    if (!u) return 'User';
    return u.name || u.login || u.email || u.username || 'User';
}

export function displayId(u: User | null | undefined): string {
    if (!u) return '';
    return u.login || u.email || u.username || (u.id != null ? `#${u.id}` : '');
}

export const CATEGORY_ICONS = [
    '🍔','🚗','🛍️','🏠','💡','🎬','💊','✈️','🎓','💰',
    '🎁','💼','☕','🍕','🏋️','📱','🎵','🐾','💳','📚',
];

export const CATEGORY_COLORS = [
    '#6366f1','#8b5cf6','#ec4899','#ef4444','#f59e0b','#10b981',
    '#06b6d4','#3b82f6','#84cc16','#14b8a6','#f97316','#a855f7',
];