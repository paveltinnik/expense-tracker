import { useUIStore } from '../store/uiStore';
import { useModalStore } from '../store/modalStore';

interface TopbarProps {
    title: string;
    subtitle?: string;
}

export function Topbar({ title, subtitle }: TopbarProps) {
    const toggleMobileMenu = useUIStore((s) => s.toggleMobileMenu);
    const openModal = useModalStore((s) => s.open);

    return (
        <header className="topbar">
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <button className="icon-btn mobile-only" onClick={toggleMobileMenu} aria-label="Menu">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                        <line x1="3" y1="6" x2="21" y2="6" />
                        <line x1="3" y1="12" x2="21" y2="12" />
                        <line x1="3" y1="18" x2="21" y2="18" />
                    </svg>
                </button>
                <div>
                    <h1>{title}</h1>
                    {subtitle && <div className="sub">{subtitle}</div>}
                </div>
            </div>
            <div className="topbar-actions">
                <button className="btn btn-primary" onClick={() => openModal('transaction')}>
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round">
                        <line x1="12" y1="5" x2="12" y2="19" />
                        <line x1="5" y1="12" x2="19" y2="12" />
                    </svg>
                    Add transaction
                </button>
            </div>
        </header>
    );
}