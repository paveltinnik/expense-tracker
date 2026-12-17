import { useEffect, useState } from 'react';

type ToastType = 'success' | 'error' | 'info';

interface ToastItem {
    id: number;
    message: string;
    type: ToastType;
}

let nextId = 1;
const listeners: Set<(t: ToastItem) => void> = new Set();

export function toast(message: string, type: ToastType = 'success'): void {
    const item: ToastItem = { id: nextId++, message, type };
    listeners.forEach((fn) => fn(item));
}

export function ToastContainer() {
    const [items, setItems] = useState<ToastItem[]>([]);

    useEffect(() => {
        const handler = (item: ToastItem) => {
            setItems((prev) => [...prev, item]);
            setTimeout(() => {
                setItems((prev) => prev.filter((i) => i.id !== item.id));
            }, 3000);
        };
        listeners.add(handler);
        return () => {
            listeners.delete(handler);
        };
    }, []);

    return (
        <div className="toast-root">
            {items.map((item) => (
                <div key={item.id} className={`toast ${item.type}`}>
                    <ToastIcon type={item.type} />
                    <span>{item.message}</span>
                </div>
            ))}
        </div>
    );
}

function ToastIcon({ type }: { type: ToastType }) {
    if (type === 'success') {
        return (
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#10b981" strokeWidth="3" strokeLinecap="round">
                <path d="M20 6L9 17l-5-5" />
            </svg>
        );
    }
    if (type === 'error') {
        return (
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#ef4444" strokeWidth="3" strokeLinecap="round">
                <line x1="18" y1="6" x2="6" y2="18" />
                <line x1="6" y1="6" x2="18" y2="18" />
            </svg>
        );
    }
    return (
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#6366f1" strokeWidth="3" strokeLinecap="round">
            <circle cx="12" cy="12" r="9" />
            <line x1="12" y1="8" x2="12" y2="12" />
            <line x1="12" y1="16" x2="12.01" y2="16" />
        </svg>
    );
}