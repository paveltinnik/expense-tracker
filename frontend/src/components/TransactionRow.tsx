import { useFinanceStore } from '../store/financeStore';
import { useModalStore } from '../store/modalStore';
import { fmtMoney, fmtDate } from '../lib/format';
import type { Transaction } from '../types';

interface TransactionRowProps {
    transaction: Transaction;
    onDelete: (id: string) => void;
}

/* Категория и аккаунт приходят вложенными объектами; на случай,
   если где-то остались плоские поля — делаем fallback */
const getCategory = (t: any, cats: any[]) =>
    t.category ?? cats.find((c) => String(c.id) === String(t.categoryId));

const getAccount = (t: any, accs: any[]) =>
    t.account ?? accs.find((a) => String(a.id) === String(t.accountId));

const getType = (t: any): 'INCOME' | 'EXPENSE' =>
    String(t.category?.type ?? t.type ?? 'EXPENSE').toUpperCase() === 'INCOME'
        ? 'INCOME' : 'EXPENSE';

export function TransactionRow({ transaction: t, onDelete }: TransactionRowProps) {
    const categories = useFinanceStore((s) => s.categories);
    const accounts = useFinanceStore((s) => s.accounts);
    const openModal = useModalStore((s) => s.open);

    const cat = getCategory(t, categories);
    const acc = getAccount(t, accounts);
    const isIncome = getType(t) === 'INCOME';

    return (
        <div className="txn">
            <div
                className="txn-icon"
                style={{ background: cat?.color ? cat.color + '22' : 'var(--surface-2)' }}
            >
                {cat?.icon || (isIncome ? '💰' : '💸')}
            </div>
            <div className="txn-info">
                <div className="txn-desc">{t.description || 'Untitled'}</div>
                <div className="txn-meta">
                    <span>{cat?.name || 'Uncategorized'}</span>
                    <span className="dot-sep" />
                    <span>{fmtDate(t.occurredAt)}</span>
                    {acc && (
                        <>
                            <span className="dot-sep" />
                            <span className="acc-name">{acc.name}</span>
                        </>
                    )}
                </div>
            </div>
            <div className={`txn-amount ${isIncome ? 'income' : 'expense'}`}>
                {isIncome ? '+' : '−'}
                {fmtMoney(Math.abs(t.amount))}
            </div>
            <div className="txn-actions">
                <button
                    className="icon-btn"
                    onClick={() => openModal('transaction', t.id)}
                    title="Edit"
                >
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                        <path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7" />
                        <path d="M18.5 2.5a2.12 2.12 0 013 3L12 15l-4 1 1-4z" />
                    </svg>
                </button>
                <button
                    className="icon-btn"
                    onClick={() => onDelete(t.id)}
                    title="Delete"
                >
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                        <polyline points="3 6 5 6 21 6" />
                        <path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2" />
                    </svg>
                </button>
            </div>
        </div>
    );
}
