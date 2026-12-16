import { useState, type FormEvent } from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { api } from '../lib/api';
import { toast } from '../components/Toast';

type Tab = 'login' | 'register';

export function LoginPage() {
    const { login, user, loading } = useAuth();
    const [tab, setTab] = useState<Tab>('login');
    const [error, setError] = useState<string | null>(null);
    const [busy, setBusy] = useState(false);

    if (loading) {
        return <div style={{ padding: 40, textAlign: 'center' }}>Loading…</div>;
    }
    if (user) return <Navigate to="/" replace />;

    const handleLogin = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setError(null);
        setBusy(true);
        const data = new FormData(e.currentTarget);
        const loginVal = String(data.get('login') || '').trim();
        const password = String(data.get('password') || '');
        try {
            await login(loginVal, password);
        } catch (err) {
            const msg = (err as Error).message;
            setError(msg.includes('401') || msg.includes('Unauthorized')
                ? 'Invalid login or password'
                : msg);
        } finally {
            setBusy(false);
        }
    };

    const handleRegister = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setError(null);
        setBusy(true);
        const data = new FormData(e.currentTarget);
        const loginVal = String(data.get('login') || '').trim();
        const password = String(data.get('password') || '');
        try {
            await api('/auth/register', {
                method: 'POST',
                skipAuth: true,
                body: JSON.stringify({ login: loginVal, password }),
            });
            await login(loginVal, password);
            toast('Account created · 15 starter categories added', 'info');
        } catch (err) {
            setError((err as Error).message);
        } finally {
            setBusy(false);
        }
    };

    return (
        <div id="auth-screen">
            <div className="auth-hero">
                <div className="auth-logo">
                    <div className="auth-logo-icon">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round">
                            <path d="M3 3v18h18" />
                            <path d="M7 14l4-4 4 4 6-6" />
                        </svg>
                    </div>
                    Fluxo
                </div>
                <div style={{ zIndex: 1 }}>
                    <h1>Take control of<br />your money.</h1>
                    <p>Track expenses, manage multiple accounts, and see exactly where your money goes — all in one beautiful dashboard.</p>
                </div>
                <div className="auth-features">
                    <div className="auth-feature">
            <span className="dot">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round">
                <path d="M20 6L9 17l-5-5" />
              </svg>
            </span>Real-time balance tracking
                    </div>
                    <div className="auth-feature">
            <span className="dot">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round">
                <path d="M20 6L9 17l-5-5" />
              </svg>
            </span>15 default categories on sign-up
                    </div>
                    <div className="auth-feature">
            <span className="dot">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round">
                <path d="M20 6L9 17l-5-5" />
              </svg>
            </span>Multi-account support
                    </div>
                </div>
            </div>
            <div className="auth-form-wrap">
                <div className="auth-card">
                    <div className="auth-tabs">
                        <button className={`auth-tab ${tab === 'login' ? 'active' : ''}`}
                                onClick={() => { setTab('login'); setError(null); }}>Sign in</button>
                        <button className={`auth-tab ${tab === 'register' ? 'active' : ''}`}
                                onClick={() => { setTab('register'); setError(null); }}>Create account</button>
                    </div>
                    {error && <div className="auth-error">{error}</div>}
                    {tab === 'login' ? (
                        <form onSubmit={handleLogin}>
                            <h2>Welcome back</h2>
                            <p className="sub">Sign in to continue to your dashboard.</p>
                            <div className="field">
                                <label>Login</label>
                                <input name="login" type="text" className="input"
                                       placeholder="you@example.com" required autoComplete="username" />
                            </div>
                            <div className="field">
                                <label>Password</label>
                                <input name="password" type="password" className="input"
                                       placeholder="••••••••" required autoComplete="current-password" />
                            </div>
                            <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
                                {busy ? 'Signing in…' : 'Sign in'}
                            </button>
                        </form>
                    ) : (
                        <form onSubmit={handleRegister}>
                            <h2>Get started</h2>
                            <p className="sub">We'll set up 15 starter categories for you automatically.</p>
                            <div className="field">
                                <label>Login</label>
                                <input name="login" type="text" className="input"
                                       placeholder="you@example.com" required autoComplete="username" />
                            </div>
                            <div className="field">
                                <label>Password</label>
                                <input name="password" type="password" className="input"
                                       placeholder="At least 6 characters" required minLength={6} autoComplete="new-password" />
                            </div>
                            <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
                                {busy ? 'Creating…' : 'Create account'}
                            </button>
                        </form>
                    )}
                </div>
            </div>
        </div>
    );
}