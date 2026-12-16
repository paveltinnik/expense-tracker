import { useEffect } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import { useFinanceStore } from './store/financeStore';
import { useUIStore } from './store/uiStore';
import { Sidebar } from './components/Sidebar';
import { Topbar } from './components/Topbar';
import { ModalRoot } from './components/Modals';

const titles: Record<string, [string, string]> = {
    '/': ['Dashboard', 'Overview of your finances'],
    '/transactions': ['Transactions', 'All your income and spending'],
    '/accounts': ['Accounts', 'Manage your wallets and cards'],
    '/categories': ['Categories', 'Organize your transactions'],
};

export function App() {
    const { user, loading } = useAuth();
    const loadAll = useFinanceStore((s) => s.loadAll);
    const loaded = useFinanceStore((s) => s.loaded);
    const theme = useUIStore((s) => s.theme);
    const location = useLocation();

    useEffect(() => {
        document.documentElement.setAttribute('data-theme', theme);
    }, [theme]);

    useEffect(() => {
        if (user && !loaded) loadAll();
    }, [user, loaded, loadAll]);

    if (loading) {
        return <div style={{ padding: 40, textAlign: 'center' }}>Loading…</div>;
    }
    if (!user) {
        return <Navigate to="/login" replace />;
    }

    const [title, subtitle] = titles[location.pathname] || ['Fluxo', ''];

    return (
        <div id="app">
            <Sidebar />
            <div className="main">
                <Topbar title={title} subtitle={subtitle} />
                <div className="content">
                    <Outlet />
                </div>
            </div>
            <ModalRoot />
        </div>
    );
}