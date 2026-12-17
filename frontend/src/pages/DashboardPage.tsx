import {useEffect, useMemo, useState, useSyncExternalStore} from 'react';
import {
    Chart as ChartJS, CategoryScale, LinearScale, PointElement, LineElement,
    ArcElement, Filler, Tooltip, Legend,
    type ScriptableContext, type TooltipItem
} from 'chart.js';
import {Line, Doughnut} from 'react-chartjs-2';
import {useFinanceStore} from '../store/financeStore';
import {useAuth} from '../context/AuthContext';
import {StatCard} from '../components/StatCard';
import {TransactionRow} from '../components/TransactionRow';
import {EmptyState} from '../components/EmptyState';
import {toast} from '../components/Toast';
import {fmtMoney, fmtShortDate, displayName} from '../lib/format';
import {categoryColor} from '../lib/colors';

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, ArcElement, Filler, Tooltip, Legend);

type AnyTx = {
    id: string;
    accountId?: string;
    account?: { id: string; name?: string; currency?: string };
    categoryId?: string;
    category?: {
        id: string;
        name?: string;
        type?: string;
        icon?: string;
        color?: string;
    };
    type?: string;
};

const txAccountId = (t: AnyTx) => String(t.account?.id ?? t.accountId ?? '');
const txCategoryId = (t: AnyTx) => String(t.category?.id ?? t.categoryId ?? '');

const txType = (t: AnyTx): 'INCOME' | 'EXPENSE' => {
    const raw = String(t.category?.type ?? t.type ?? 'EXPENSE');
    return raw.toUpperCase() === 'INCOME' ? 'INCOME' : 'EXPENSE';
};

/* Дата occurrence: Instant с временем → берём первые 10 символов (YYYY-MM-DD) */
const txDay = (t: { occurredAt: string }) => String(t.occurredAt).slice(0, 10);

/* Локальный ключ дня — toISOString() уводил бы день назад в UTC+7 после 17:00 */
const localDayKey = (d: Date) =>
    `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

const useIsDark = () => {
    const subscribe = (cb: () => void) => {
        const o = new MutationObserver(cb);
        o.observe(document.documentElement, {attributes: true, attributeFilter: ['data-theme']});
        return () => o.disconnect();
    };
    const getSnapshot = () => document.documentElement.getAttribute('data-theme') === 'dark';
    return useSyncExternalStore(subscribe, getSnapshot, getSnapshot);
};

export function DashboardPage() {
    const {user} = useAuth();
    const {accounts, categories, transactions, loading, deleteTransaction} = useFinanceStore();

    const [selectedAccountId, setSelectedAccountId] = useState<string>(() => accounts[0]?.id ?? '');

    // If the selected account disappears (deleted) or accounts first load — reset to first.
    useEffect(() => {
        if (!accounts.some((a) => a.id === selectedAccountId)) {
            setSelectedAccountId(accounts[0]?.id ?? '');
        }
    }, [accounts, selectedAccountId]);

    const selectedAccount = useMemo(
        () => accounts.find((a) => a.id === selectedAccountId),
        [accounts, selectedAccountId]
    );

    const filteredTransactions = useMemo(
        () => selectedAccountId
            ? transactions.filter((t) => txAccountId(t) === selectedAccountId)
            : [],
        [transactions, selectedAccountId]
    );

    const totals = useMemo(() => {
        let income = 0;
        let expense = 0;

        for (const t of filteredTransactions) {
            const amt = Math.abs(Number(t.amount) || 0);
            if (txType(t) === 'INCOME') income += amt;
            else expense += amt;
        }

        const balance = Number(selectedAccount?.balance) || 0;

        return {income, expense, balance};
    }, [filteredTransactions, selectedAccount]);

    const monthTx = useMemo(() => {
        const monthPrefix = localDayKey(new Date()).slice(0, 7); // 'YYYY-MM'
        return filteredTransactions.filter((t) => txDay(t).startsWith(monthPrefix));
    }, [filteredTransactions]);

    const recent = filteredTransactions.slice(0, 6);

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
            <div style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'flex-end',
                gap: 16,
                marginBottom: 20,
                flexWrap: 'wrap',
            }}>
                <div>
                    <div style={{fontSize: 13, color: 'var(--text-muted)', fontWeight: 500}}>
                        {new Date().getHours() < 12 ? 'Good morning' : new Date().getHours() < 18 ? 'Good afternoon' : 'Good evening'},
                    </div>
                    <div style={{fontSize: 26, fontWeight: 800, letterSpacing: '-.8px'}}>
                        {displayName(user).split(/\s+/)[0]} 👋
                    </div>
                </div>

                <div className="field" style={{marginBottom: 0, minWidth: 220}}>
                    <label>Account</label>
                    <select
                        className="input"
                        value={selectedAccountId}
                        onChange={(e) => setSelectedAccountId(e.target.value)}
                        disabled={accounts.length === 0}
                    >
                        {accounts.length === 0 && <option value="">No accounts</option>}
                        {accounts.map((a) => (
                            <option key={a.id} value={a.id}>
                                {a.name}
                            </option>
                        ))}
                    </select>
                </div>
            </div>

            <div className="stats-grid">
                <StatCard
                    label="Total Balance"
                    value={fmtMoney(totals.balance, selectedAccount?.currency || 'USD')}
                    tone="blue"
                    icon={<WalletIcon/>}
                    meta={selectedAccount ? selectedAccount.name : 'No account selected'}
                />
                <StatCard
                    label="Income"
                    value={fmtMoney(totals.income, selectedAccount?.currency || 'USD')}
                    tone="green"
                    icon={<ArrowDownIcon/>}
                    valueClass="positive"
                    meta={`${monthTx.filter((t) => txType(t) === 'INCOME').length} this month`}
                />
                <StatCard
                    label="Expenses"
                    value={fmtMoney(-totals.expense || 0, selectedAccount?.currency || 'USD')}
                    tone="red"
                    icon={<ArrowUpIcon/>}
                    valueClass="negative"
                    meta={`${monthTx.filter((t) => txType(t) === 'EXPENSE').length} this month`}
                />
            </div>

            <div className="dash-grid">
                <div className="card">
                    <div className="card-head">
                        <div>
                            <div className="card-title">Cash flow</div>
                            <div className="card-sub">Last 30 days</div>
                        </div>
                    </div>
                    <div className="chart-wrap">
                        <CashFlowChart transactions={filteredTransactions} categories={categories}/>
                    </div>
                </div>
                <div className="card">
                    <div className="card-head">
                        <div>
                            <div className="card-title">Spending by category</div>
                            <div className="card-sub">Current month</div>
                        </div>
                    </div>
                    <div className="donut-wrap">
                        <DonutChart monthTx={monthTx}/>
                    </div>
                </div>
            </div>

            <div className="card">
                <div className="card-head">
                    <div>
                        <div className="card-title">Recent transactions</div>
                        <div className="card-sub">Your latest activity</div>
                    </div>
                </div>
                <div className="txn-list" style={{border: 'none'}}>
                    {loading && transactions.length === 0 ? (
                        <EmptyState title="Loading…" subtitle="Fetching your transactions."/>
                    ) : recent.length === 0 ? (
                        <EmptyState title="No transactions yet" subtitle="Add your first transaction to get started."/>
                    ) : (
                        recent.map((t) => <TransactionRow key={t.id} transaction={t} onDelete={onDelete}/>)
                    )}
                </div>
            </div>
        </>
    );
}

function CashFlowChart({transactions, categories}: {
    transactions: import('../types').Transaction[];
    categories: { id: string; type: string }[];
}) {
    const isDark = useIsDark();

    const data = useMemo(() => {
        const days = 30;
        const labels: string[] = [];
        const values: number[] = [];
        const now = new Date();
        for (let i = days - 1; i >= 0; i--) {
            const d = new Date(now);
            d.setDate(d.getDate() - i);
            const key = localDayKey(d);
            labels.push(fmtShortDate(d));
            values.push(
                transactions
                    .filter((t) => txDay(t) === key)
                    .reduce((s, t) => {
                        const amt = Math.abs(Number(t.amount) || 0);
                        return s + (txType(t) === 'INCOME' ? amt : -amt);
                    }, 0)
            );
        }
        let acc = 0;
        const running = values.map((v) => (acc += v));
        return {labels, running};
    }, [transactions, categories]);

    const gridColor = isDark ? 'rgba(148,163,184,.12)' : 'rgba(100,116,139,.12)';
    const textColor = isDark ? '#8b96ad' : '#64748b';

    return (
        <Line
            data={useMemo(() => ({
                labels: data.labels,
                datasets: [{
                    data: data.running,
                    borderColor: '#6366f1',
                    backgroundColor: (ctx: ScriptableContext<'line'>) => {
                        const {chartArea, ctx: c} = ctx.chart;
                        if (!chartArea) return 'transparent';
                        const g = c.createLinearGradient(0, chartArea.top, 0, chartArea.bottom);
                        g.addColorStop(0, 'rgba(99,102,241,.28)');
                        g.addColorStop(1, 'rgba(99,102,241,0)');
                        return g;
                    },
                    fill: true, tension: 0.4, borderWidth: 2.5,
                    pointRadius: 0, pointHoverRadius: 5,
                }],
            }), [data.labels, data.running])}
            options={{
                responsive: true, maintainAspectRatio: false,
                plugins: {
                    legend: {display: false},
                    tooltip: {
                        backgroundColor: isDark ? '#131a2e' : '#0b1220',
                        padding: 10, cornerRadius: 8, displayColors: false,
                        callbacks: {
                            label: (c: TooltipItem<'line'>) => fmtMoney(c.parsed.y ?? 0),
                        },
                    },
                },
                scales: {
                    x: {grid: {display: false}, ticks: {color: textColor, font: {size: 10}, maxTicksLimit: 6}},
                    y: {
                        grid: {color: gridColor}, border: {display: false},
                        ticks: {
                            color: textColor, font: {size: 10},
                            callback: (v: string | number) => fmtMoney(Number(v)).replace(/\.00$/, ''),
                        },
                    },
                },
            }}
        />
    );
}

function DonutChart({monthTx}: { monthTx: import('../types').Transaction[] }) {
    const categories = useFinanceStore((s) => s.categories);
    const isDark = useIsDark();

    const {labels, values, colors, total} = useMemo(() => {
        const byCat: Record<string, number> = {};

        monthTx
            .filter((t) => txType(t) === 'EXPENSE')
            .forEach((t) => {
                const id = txCategoryId(t);
                byCat[id] = (byCat[id] || 0) + Math.abs(Number(t.amount) || 0);
            });

        const entries = Object.entries(byCat)
            .sort((a, b) => b[1] - a[1])
            .slice(0, 6);

        return {
            labels: entries.map(([id]) =>
                categories.find((c) => String(c.id) === id)?.name || 'Other'
            ),
            values: entries.map(([, v]) => v),
            colors: entries.map(([id]) => {
                const cat = categories.find((c) => String(c.id) === id);
                return (cat as any)?.color || categoryColor(id);
            }),
            total: monthTx
                .filter((t) => txType(t) === 'EXPENSE')
                .reduce((s, t) => s + Math.abs(Number(t.amount) || 0), 0),
        };
    }, [monthTx, categories]);

    if (values.length === 0) {
        return <EmptyState title="No spending yet" subtitle="Your donut chart will appear here."/>;
    }

    return (
        <div style={{position: 'relative', width: '100%', height: '100%'}}>
            <Doughnut
                data={{
                    labels,
                    datasets: [{data: values, backgroundColor: colors, borderWidth: 0, spacing: 2, borderRadius: 6}],
                }}
                options={{
                    responsive: true, maintainAspectRatio: false, cutout: '72%',
                    plugins: {
                        legend: {display: false},
                        tooltip: {
                            backgroundColor: isDark ? '#131a2e' : '#0b1220',
                            padding: 10, cornerRadius: 8,
                            callbacks: {
                                label: (c: {
                                    label?: string;
                                    parsed: number
                                }) => `${c.label}: ${fmtMoney(c.parsed)}`
                            },
                        },
                    },
                }}
            />
            <div className="donut-center">
                <div className="donut-center-inner">
                    <div className="lbl">Spent</div>
                    <div className="val">{fmtMoney(total)}</div>
                </div>
            </div>
        </div>
    );
}

function WalletIcon() {
    return (
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
             strokeLinecap="round">
            <rect x="2" y="5" width="20" height="14" rx="3"/>
            <path d="M2 10h20"/>
        </svg>
    );
}

function ArrowDownIcon() {
    return (
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
             strokeLinecap="round">
            <line x1="12" y1="5" x2="12" y2="19"/>
            <polyline points="19 12 12 19 5 12"/>
        </svg>
    );
}

function ArrowUpIcon() {
    return (
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
             strokeLinecap="round">
            <line x1="12" y1="19" x2="12" y2="5"/>
            <polyline points="5 12 12 5 19 12"/>
        </svg>
    );
}