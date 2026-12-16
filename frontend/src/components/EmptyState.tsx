interface EmptyStateProps {
    title: string;
    subtitle: string;
}

export function EmptyState({ title, subtitle }: EmptyStateProps) {
    return (
        <div className="empty">
            <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round">
                <rect x="3" y="6" width="18" height="14" rx="2" />
                <path d="M3 10h18" />
                <path d="M8 3v3M16 3v3" />
            </svg>
            <h3>{title}</h3>
            <p>{subtitle}</p>
        </div>
    );
}