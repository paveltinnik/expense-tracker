import { useState, useMemo } from 'react';
import { useFinanceStore } from '../store/financeStore';
import { TransactionRow } from '../components/TransactionRow';
import { EmptyState } from '../components/EmptyState';
import { toast } from '../components/Toast';
import type { CategoryType, Transaction } from '../types';

type TypeFilter = 'all' | CategoryType;

/** Read flat or nested — tolerant to either response shape. */
const txType = (t: Transaction): CategoryType => {
    const raw = String((t as any).category?.type ?? t.type ?? 'EXPENSE');
    return raw.toUpperCase() === 'INCOME' ? 'INCOME' : 'EXPENSE';
};
const txAccountId = (t: Transaction): string =>
    String((t as any).account?.id ?? t.accountId ?? '');
const txCategoryId = (t: Transaction): string =>
    String((t as any).category?.id ?? t.categoryId ?? '');

export function TransactionsPage() {
    const { accounts, categories, transactions, deleteTransaction } = useFinanceStore();

    const [search, setSearch] = useState('');
    const [typeFilter, setTypeFilter] = useState<TypeFilter>('all');
    const [accountFilter, setAccountFilter] = useState('all');
    const [categoryFilter, setCategoryFilter] = useState('all');

    const filtered = useMemo(() => {
        return transactions.filter((t) => {
            if (typeFilter !== 'all' && txType(t) !== typeFilter) return false;
            if (accountFilter !== 'all' && txAccountId(t) !== accountFilter) return false;
            if (categoryFilter !== 'all' && txCategoryId(t) !== categoryFilter) return false;
            return !(search && !(t.description || '').toLowerCase().includes(search.toLowerCase()));

        });
    }, [transactions, typeFilter, accountFilter, categoryFilter, search]);

    const onDelete = async (id: string) => {
        if (!confirm('Delete this transaction?')) return;
        try {
            await deleteTransaction(id);
            toast('Transaction deleted');
        } catch (err) {
            toast((err as Error).message, 'error');
        }
    };

    return (
        <>
            <div className="filters">
                <div className="filter-search">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                        <circle cx="11" cy="11" r="7" /><path d="M21 21l-4.35-4.35" />
                    </svg>
                    <input
                        className="input" placeholder="Search transactions…"
                        value={search} onChange={(e) => setSearch(e.target.value)}
                    />
                </div>
                <div className="chip-group">
                    {(['all', 'INCOME', 'EXPENSE'] as const).map((t) => (
                        <button
                            key={t}
                            className={`chip ${typeFilter === t ? 'active' : ''}`}
                            onClick={() => setTypeFilter(t)}
                        >
                            {t === 'all' ? 'All' : t === 'INCOME' ? 'Income' : 'Expense'}
                        </button>
                    ))}
                </div>
                <select className="input" style={{ maxWidth: 200 }}
                        value={accountFilter} onChange={(e) => setAccountFilter(e.target.value)}>
                    <option value="all">All accounts</option>
                    {accounts.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
                </select>
                <select className="input" style={{ maxWidth: 200 }}
                        value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
                    <option value="all">All categories</option>
                    {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
            </div>

            <div className="txn-list">
                {filtered.length === 0 ? (
                    <EmptyState title="No transactions match" subtitle="Try changing your filters." />
                ) : (
                    filtered.map((t) => <TransactionRow key={t.id} transaction={t} onDelete={onDelete} />)
                )}
            </div>
        </>
    );
}