import type { ReactNode } from 'react';

interface StatCardProps {
    label: string;
    value: string;
    tone: 'blue' | 'green' | 'red' | 'amber';
    icon: ReactNode;
    meta: string;
    valueClass?: string;
}

export function StatCard({ label, value, tone, icon, meta, valueClass = '' }: StatCardProps) {
    return (
        <div className="stat-card">
            <div className="stat-head">
                <span className="stat-label">{label}</span>
                <span className={`stat-icon ${tone}`}>{icon}</span>
            </div>
            <div className={`stat-value ${valueClass}`}>{value}</div>
            <div className="stat-meta">{meta}</div>
        </div>
    );
}