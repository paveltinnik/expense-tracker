const API_BASE = import.meta.env.VITE_API_BASE || '/api/v1';
const STORAGE_KEY = 'fluxo_creds';

let credentials: string | null = null;

function utf8ToBase64(str: string): string {
    const bytes = new TextEncoder().encode(str);
    let binary = '';
    for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
    return btoa(binary);
}

export function setCredentials(login: string, password: string): void {
    credentials = utf8ToBase64(`${login}:${password}`);
    sessionStorage.setItem(STORAGE_KEY, credentials);
}

export function restoreCredentials(): boolean {
    const stored = sessionStorage.getItem(STORAGE_KEY);
    if (stored) {
        credentials = stored;
        return true;
    }
    return false;
}

export function clearCredentials(): void {
    credentials = null;
    sessionStorage.removeItem(STORAGE_KEY);
}

export function hasCredentials(): boolean {
    return !!credentials;
}

export interface ApiError extends Error {
    status?: number;
}

interface ApiOptions extends RequestInit {
    skipAuth?: boolean;
    allow401?: boolean;
}

export async function api<T>(path: string, opts: ApiOptions = {}): Promise<T> {
    const { skipAuth, allow401, headers: extraHeaders, ...rest } = opts;
    const headers: Record<string, string> = {
        'Content-Type': 'application/json',
        ...((extraHeaders as Record<string, string>) || {}),
    };
    if (credentials && !skipAuth) headers['Authorization'] = `Basic ${credentials}`;

    const res = await fetch(API_BASE + path, { ...rest, headers });

    if (res.status === 401 && !allow401 && !skipAuth) {
        clearCredentials();
        if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
            window.location.replace('/login');
        }
        const err = new Error('Unauthorized') as ApiError;
        err.status = 401;
        throw err;
    }

    if (!res.ok) {
        let msg = `Request failed (${res.status})`;
        try {
            const body = await res.json();
            msg = body.message || body.error || msg;
        } catch {
            /* ignore */
        }
        const err = new Error(msg) as ApiError;
        err.status = res.status;
        throw err;
    }

    if (res.status === 204) return null as T;
    const text = await res.text();
    return text ? (JSON.parse(text) as T) : (null as T);
}