import { NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useUIStore } from '../store/uiStore';
import { displayName, displayId } from '../lib/format';

const NAV_ITEMS = [
    {
        to: '/',
        label: 'Dashboard',
        end: true,
        icon: (
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                <rect x="3" y="3" width="7" height="9" rx="1.5" />
                <rect x="14" y="3" width="7" height="5" rx="1.5" />
                <rect x="14" y="12" width="7" height="9" rx="1.5" />
                <rect x="3" y="16" width="7" height="5" rx="1.5" />
            </svg>
        ),
    },
    {
        to: '/transactions',
        label: 'Transactions',
        icon: (
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                <path d="M7 16V4M7 4L3 8M7 4l4 4M17 8v12M17 20l4-4M17 20l-4-4" />
            </svg>
        ),
    },
    {
        to: '/accounts',
        label: 'Accounts',
        icon: (
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                <rect x="2" y="5" width="20" height="14" rx="3" />
                <path d="M2 10h20" />
            </svg>
        ),
    },
    {
        to: '/categories',
        label: 'Categories',
        icon: (
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                <path d="M20.59 13.41l-7.17 7.17a2 2 0 01-2.83 0L2 12V2h10l8.59 8.59a2 2 0 010 2.82z" />
                <line x1="7" y1="7" x2="7.01" y2="7" />
            </svg>
        ),
    },
];

export function Sidebar() {
    const { user, logout } = useAuth();
    const mobileOpen = useUIStore((s) => s.mobileMenuOpen);
    const closeMobileMenu = useUIStore((s) => s.closeMobileMenu);
    const theme = useUIStore((s) => s.theme);
    const toggleTheme = useUIStore((s) => s.toggleTheme);

    const name = displayName(user);
    const initials = name.split(/\s+/).map((w) => w[0]).join('').slice(0, 2).toUpperCase() || 'U';

    return (
        <>
            {mobileOpen && <div className="backdrop" onClick={closeMobileMenu} />}
            <aside className={`sidebar ${mobileOpen ? 'open' : ''}`}>
                <div className="brand">
                    <div className="brand-icon">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round">
                            <path d="M3 3v18h18" />
                            <path d="M7 14l4-4 4 4 6-6" />
                        </svg>
                    </div>
                    <span className="brand-text">Fluxo</span>
                </div>
                <nav className="nav">
                    {NAV_ITEMS.map((item) => (
                        <NavLink
                            key={item.to}
                            to={item.to}
                            end={item.end}
                            onClick={closeMobileMenu}
                            className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                        >
                            {item.icon}
                            {item.label}
                        </NavLink>
                    ))}
                </nav>
                <div className="sidebar-footer">
                    <button className="nav-item" onClick={toggleTheme}>
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                            <path d="M21 12.79A9 9 0 1111.21 3 7 7 0 0021 12.79z" />
                        </svg>
                        <span>{theme === 'dark' ? 'Light mode' : 'Dark mode'}</span>
                    </button>
                    <div className="user-card">
                        <div className="avatar">{initials}</div>
                        <div className="user-info">
                            <div className="user-name">{name}</div>
                            <div className="user-email">{displayId(user)}</div>
                        </div>
                        <button className="icon-btn" title="Sign out" onClick={logout}>
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                                <path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4" />
                                <polyline points="16 17 21 12 16 7" />
                                <line x1="21" y1="12" x2="9" y2="12" />
                            </svg>
                        </button>
                    </div>
                </div>
            </aside>
        </>
    );
}