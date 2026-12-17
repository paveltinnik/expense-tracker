import {useMemo} from 'react';
import {useFinanceStore} from '../store/financeStore';
import {useModalStore} from '../store/modalStore';
import {toast} from '../components/Toast';
import {fmtMoney} from '../lib/format';
import {accountColor} from '../lib/colors';

export function AccountsPage() {
    const {accounts, deleteAccount} = useFinanceStore();
    const openModal = useModalStore((s) => s.open);

    const total = useMemo(
        () => accounts.reduce((s, a) => s + Number(a.balance || 0), 0),
        [accounts]
    );

    const onDelete = async (id: string) => {
        const acc = accounts.find((a) => a.id === id);
        if (!confirm(
            `Delete "${acc?.name}" and ALL its transactions?\n\nThis cannot be undone.`
        )) return;
        try {
            await deleteAccount(id);
            toast('Account and all transactions deleted');
        } catch (err) {
            toast((err as Error).message, 'error');
        }
    };

    return (
        <>
            <div className="card" style={{
                marginBottom: 20, display: 'flex', justifyContent: 'space-between',
                alignItems: 'center', flexWrap: 'wrap', gap: 16,
            }}>
                <div>
                    <div className="card-sub">Net worth across all accounts</div>
                    <div style={{fontSize: 30, fontWeight: 800, letterSpacing: '-1px', marginTop: 4}}>
                        {fmtMoney(total)}
                    </div>
                </div>
                <button className="btn btn-primary" onClick={() => openModal('account')}>
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5"
                         strokeLinecap="round">
                        <line x1="12" y1="5" x2="12" y2="19"/>
                        <line x1="5" y1="12" x2="19" y2="12"/>
                    </svg>
                    New account
                </button>
            </div>

            <div className="accounts-grid">
                {accounts.map((a) => (
                    <div key={a.id} className={`account-card ${(a as any).color || accountColor(a.id)}`}>
                        <div className="account-head">
                            <div>
                                <div className="account-label">{a.currency || 'USD'}</div>
                                <div className="account-name">{a.name}</div>
                            </div>
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="white" strokeWidth="2"
                                 strokeLinecap="round" opacity=".8">
                                <rect x="2" y="5" width="20" height="14" rx="3"/>
                                <path d="M2 10h20"/>
                            </svg>
                        </div>
                        <div className="account-balance">{fmtMoney(a.balance, a.currency)}</div>
                        <div className="account-actions">
                            <button className="icon-btn" onClick={() => openModal('account', a.id)} title="Edit">
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     strokeWidth="2" strokeLinecap="round">
                                    <path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7"/>
                                    <path d="M18.5 2.5a2.12 2.12 0 013 3L12 15l-4 1 1-4z"/>
                                </svg>
                            </button>
                            <button className="icon-btn" onClick={() => onDelete(a.id)} title="Delete">
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                     strokeWidth="2" strokeLinecap="round">
                                    <polyline points="3 6 5 6 21 6"/>
                                    <path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
                                </svg>
                            </button>
                        </div>
                    </div>
                ))}
                <div className="add-account-card" onClick={() => openModal('account')}>
                    <div>
                        <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                             strokeWidth="2" strokeLinecap="round">
                            <line x1="12" y1="5" x2="12" y2="19"/>
                            <line x1="5" y1="12" x2="19" y2="12"/>
                        </svg>
                        <div><span>Add account</span></div>
                    </div>
                </div>
            </div>
        </>
    );
}