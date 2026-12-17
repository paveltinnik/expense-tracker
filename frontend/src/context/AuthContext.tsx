import {
    createContext, useContext, useState, useCallback, useMemo, useEffect,
    type ReactNode,
} from 'react';
import { api, setCredentials, clearCredentials, restoreCredentials } from '../lib/api';
import { useFinanceStore } from '../store/financeStore';
import type { User } from '../types';

interface AuthContextValue {
    user: User | null;
    loading: boolean;
    login: (login: string, password: string) => Promise<void>;
    logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
    const [user, setUser] = useState<User | null>(null);
    const [loading, setLoading] = useState(true);
    const resetFinance = useFinanceStore((s) => s.reset);

    useEffect(() => {
        let cancelled = false;
        (async () => {
            if (restoreCredentials()) {
                try {
                    const me = await api<User>('/auth/me', { allow401: true });
                    if (!cancelled) setUser(me);
                } catch {
                    clearCredentials();
                }
            }
            if (!cancelled) setLoading(false);
        })();
        return () => {
            cancelled = true;
        };
    }, []);

    const login = useCallback(async (loginStr: string, password: string) => {
        setCredentials(loginStr, password);
        try {
            const me = await api<User>('/auth/me');
            setUser(me);
        } catch (e) {
            clearCredentials();
            throw e;
        }
    }, []);

    const logout = useCallback(() => {
        clearCredentials();
        setUser(null);
        resetFinance();
    }, [resetFinance]);

    const value = useMemo(
        () => ({ user, loading, login, logout }),
        [user, loading, login, logout]
    );

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
    const ctx = useContext(AuthContext);
    if (!ctx) throw new Error('useAuth must be used within AuthProvider');
    return ctx;
}