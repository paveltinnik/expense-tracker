import { create } from 'zustand';

type Theme = 'light' | 'dark';

interface UIState {
    mobileMenuOpen: boolean;
    theme: Theme;
    toggleMobileMenu: () => void;
    closeMobileMenu: () => void;
    toggleTheme: () => void;
}

const initialTheme: Theme =
    (typeof window !== 'undefined' && localStorage.getItem('fluxo_theme')) === 'dark'
        ? 'dark'
        : 'light';

export const useUIStore = create<UIState>((set) => ({
    mobileMenuOpen: false,
    theme: initialTheme,
    toggleMobileMenu: () => set((s) => ({ mobileMenuOpen: !s.mobileMenuOpen })),
    closeMobileMenu: () => set({ mobileMenuOpen: false }),
    toggleTheme: () =>
        set((s) => {
            const next: Theme = s.theme === 'dark' ? 'light' : 'dark';
            localStorage.setItem('fluxo_theme', next);
            return { theme: next };
        }),
}));