const ACCOUNT_STYLES = ['primary', 'green', 'orange', 'pink', 'blue', 'dark'] as const;
export type AccountStyle = (typeof ACCOUNT_STYLES)[number];

const CATEGORY_PALETTE = [
    '#6366f1', // indigo
    '#8b5cf6', // violet
    '#ec4899', // pink
    '#ef4444', // red
    '#f59e0b', // amber
    '#10b981', // emerald
    '#06b6d4', // cyan
    '#3b82f6', // blue
    '#84cc16', // lime
    '#14b8a6', // teal
    '#f97316', // orange
    '#a855f7', // purple
] as const;

/** djb2-style 32-bit string hash — stable across browsers and sessions. */
function hash(s: string): number {
    let h = 5381;
    for (let i = 0; i < s.length; i++) {
        h = ((h << 5) + h + s.charCodeAt(i)) >>> 0;
    }
    return h;
}

export function accountColor(id: string): AccountStyle {
    return ACCOUNT_STYLES[hash(id) % ACCOUNT_STYLES.length];
}

export function categoryColor(id: string): string {
    return CATEGORY_PALETTE[hash(id) % CATEGORY_PALETTE.length];
}

// add to colors.ts
const CATEGORY_ICONS = ['🍔', '🚗', '🛍️', '🏠', '💡', '🎬', '💊', '✈️', '🎓', '💰', '🎁', '💼', '☕', '🍕', '🏋️', '📱', '🎵', '🐾', '💳', '📚'];

export function categoryIcon(id: string, name?: string): string {
    // Prefer something stable — the name usually reads better than a random emoji
    const lower = (name || '').toLowerCase();
    if (lower.includes('salary')) return '💰';
    if (lower.includes('freel')) return '💼';
    if (lower.includes('invest')) return '📈';
    if (lower.includes('gift')) return '🎁';
    if (lower.includes('food') || lower.includes('grocer')) return '🍔';
    if (lower.includes('transport') || lower.includes('uber') || lower.includes('gas')) return '🚗';
    if (lower.includes('housing') || lower.includes('rent')) return '🏠';
    if (lower.includes('utilit') || lower.includes('electric')) return '💡';
    if (lower.includes('health')) return '💊';
    if (lower.includes('entertain') || lower.includes('netflix')) return '🎬';
    if (lower.includes('shop')) return '🛍️';
    if (lower.includes('educa')) return '🎓';
    if (lower.includes('travel')) return '✈️';
    if (lower.includes('opening')) return '💵';
    if (lower.includes('debt')) return '💳';
    return CATEGORY_ICONS[hash(id) % CATEGORY_ICONS.length];
}