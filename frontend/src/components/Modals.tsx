import { useState, useEffect, type FormEvent } from 'react';
import { Modal } from './Modal';
import { toast } from './Toast';
import { useModalStore } from '../store/modalStore';
import { useFinanceStore } from '../store/financeStore';
import {
    CATEGORY_ICONS, CATEGORY_COLORS, fmtMoney,
} from '../lib/format';
import type { CategoryType } from '../types';

export function ModalRoot() {
    const { type, id, presetType, close } = useModalStore();

    if (!type) return null;
    if (type === 'transaction') return <TransactionModal id={id} onClose={close} />;
    if (type === 'account') return <AccountModal id={id} onClose={close} />;
    if (type === 'category') return <CategoryModal id={id} presetType={presetType} onClose={close} />;
    return null;
}

/* ---------------- Transaction Modal ---------------- */
function TransactionModal({ id, onClose }: { id: string | null; onClose: () => void }) {
    const { accounts, categories, transactions, addTransaction, updateTransaction } =
        useFinanceStore();

    /* Сравнение через String — на случай расхождений типов id */
    const existing = id
        ? transactions.find((t) => String(t.id) === String(id))
        : null;
    const isEdit = !!existing;

    /* Категория и аккаунт приходят вложенными объектами; плоские поля — fallback */
    const anyExisting = existing as any;
    const existingCat = anyExisting?.category
        ?? categories.find((c) => String(c.id) === String(anyExisting?.categoryId))
        ?? null;
    const existingAcc = anyExisting?.account
        ?? accounts.find((a) => String(a.id) === String(anyExisting?.accountId))
        ?? null;

    // Тип выводим из категории транзакции — единственный источник правды
    const initialType: CategoryType =
        String(existingCat?.type ?? anyExisting?.type ?? 'EXPENSE').toUpperCase() as CategoryType;

    const [type, setType] = useState<CategoryType>(initialType);
    const [amount, setAmount] = useState(existing ? String(existing.amount) : '');
    const [description, setDescription] = useState(existing?.description ?? '');
    const [categoryId, setCategoryId] = useState(existingCat?.id ?? '');
    const [accountId, setAccountId] = useState(existingAcc?.id ?? accounts[0]?.id ?? '');
    const [date, setDate] = useState(
        existing?.occurredAt?.slice(0, 10) ?? new Date().toISOString().slice(0, 10)
    );
    const [busy, setBusy] = useState(false);

    const filteredCats = categories.filter((c) => c.type === type); 

    useEffect(() => {
        if (!filteredCats.some((c) => c.id === categoryId)) {
            setCategoryId(filteredCats[0]?.id ?? '');
        }
    }, [type, filteredCats, categoryId]);

    const onSubmit = async (e: FormEvent) => {
        e.preventDefault();
        if (!categoryId || !accountId) {
            toast('Please pick an account and a category', 'error');
            return;
        }
        setBusy(true);
        try {
            // The backend expects Instant. Send noon UTC so timezone shifts don't
            // flip the day for users in far-off timezones.
            const occurredAt = new Date(`${date}T12:00:00Z`).toISOString();
            const body = {
                accountId,
                categoryId,                    // ← the ONLY field that determines type
                amount: Math.round(parseFloat(amount) * 100) / 100,
                occurredAt,
                description: description.trim() || null,
            };
            if (isEdit) await updateTransaction(id!, body);
            else await addTransaction(body);
            toast(isEdit ? 'Transaction updated' : 'Transaction added');
            onClose();
        } catch (err) {
            toast((err as Error).message, 'error');
        } finally {
            setBusy(false);
        }
    };

    return (
        <Modal
            open
            onClose={onClose}
            title={isEdit ? 'Edit transaction' : 'New transaction'}
            subtitle={
                isEdit
                    ? 'Update the details below'
                    : 'Record money coming in or going out'
            }
        >
            {accounts.length === 0 || categories.length === 0 ? (
                <div className="auth-error">
                    You need at least one {accounts.length === 0 ? 'account' : 'category'} before
                    adding transactions.
                </div>
            ) : null}

            <form onSubmit={onSubmit}>
                {/* ── Type selector: filters the category list below ── */}
                <div className="form-row">
                    <div className="field">
                        <label>Type</label>
                        <select
                            className="input"
                            value={type}
                            onChange={(e) => setType(e.target.value as CategoryType)}
                        >
                            <option value="EXPENSE">Expense</option>
                            <option value="INCOME">Income</option>
                        </select>
                    </div>
                    <div className="field">
                        <label>Amount</label>
                        <input
                            type="number"
                            step="0.01"
                            min="0"
                            className="input"
                            value={amount}
                            onChange={(e) => setAmount(e.target.value)}
                            placeholder="0.00"
                            required
                        />
                    </div>
                </div>

                <div className="field">
                    <label>Description (optional)</label>
                    <input
                        type="text"
                        className="input"
                        value={description}
                        onChange={(e) => setDescription(e.target.value)}
                        placeholder="e.g. Grocery store"
                    />
                </div>

                <div className="field">
                    <label>Category</label>
                    <select
                        className="input"
                        value={categoryId}
                        onChange={(e) => setCategoryId(e.target.value)}
                        required
                    >
                        {filteredCats.length === 0 ? (
                            <option value="">
                                No {type === 'INCOME' ? 'income' : 'expense'} categories — create one first
                            </option>
                        ) : (
                            filteredCats.map((c) => (
                                <option key={c.id} value={c.id}>
                                    {c.icon} {c.name}
                                </option>
                            ))
                        )}
                    </select>
                    <div
                        style={{
                            fontSize: 12,
                            color: 'var(--text-muted)',
                            marginTop: 6,
                        }}
                    >
                        Showing {filteredCats.length}{' '}
                        {type === 'INCOME' ? 'income' : 'expense'} categor
                        {filteredCats.length === 1 ? 'y' : 'ies'}
                    </div>
                </div>

                <div className="form-row">
                    <div className="field">
                        <label>Account</label>
                        <select
                            className="input"
                            value={accountId}
                            onChange={(e) => setAccountId(e.target.value)}
                            required
                        >
                            {accounts.map((a) => (
                                <option key={a.id} value={a.id}>
                                    {a.name}
                                </option>
                            ))}
                        </select>
                    </div>
                    <div className="field">
                        <label>Date</label>
                        <input
                            type="date"
                            className="input"
                            value={date}
                            onChange={(e) => setDate(e.target.value)}
                            required
                        />
                    </div>
                </div>

                <div className="modal-actions">
                    <button type="button" className="btn btn-ghost" onClick={onClose}>
                        Cancel
                    </button>
                    <button type="submit" className="btn btn-primary" disabled={busy}>
                        {busy
                            ? 'Saving…'
                            : isEdit
                                ? 'Save changes'
                                : `Add ${type === 'INCOME' ? 'income' : 'expense'}`}
                    </button>
                </div>
            </form>
        </Modal>
    );
}

/* ---------------- Account Modal ---------------- */
const ACCOUNT_COLORS = ['primary', 'green', 'orange', 'pink', 'blue', 'dark'] as const;

function AccountModal({ id, onClose }: { id: string | null; onClose: () => void }) {
    const { accounts, addAccount, updateAccount } = useFinanceStore();
    const existing = id ? accounts.find((a) => a.id === id) : null;
    const isEdit = !!existing;

    const [name, setName] = useState(existing?.name || '');
    const [balance, setBalance] = useState(existing ? String(existing.balance) : '0');
    const [currency, setCurrency] = useState(existing?.currency || 'USD');
    const [color, setColor] = useState(existing?.color || 'primary');
    const [busy, setBusy] = useState(false);

    const onSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setBusy(true);
        try {
            const body = { name, balance: parseFloat(balance), currency, color };
            if (isEdit) await updateAccount(id!, body);
            else await addAccount(body);
            toast(isEdit ? 'Account updated' : 'Account created');
            onClose();
        } catch (err) {
            toast((err as Error).message, 'error');
        } finally {
            setBusy(false);
        }
    };

    return (
        <Modal
            open
            onClose={onClose}
            title={isEdit ? 'Edit account' : 'New account'}
            subtitle="Track a wallet, card or bank account"
        >
            <form onSubmit={onSubmit}>
                <div className="field">
                    <label>Account name</label>
                    <input className="input" value={name} onChange={(e) => setName(e.target.value)}
                           placeholder="e.g. Main Checking" required />
                </div>
                <div className="form-row">
                    <div className="field">
                        <label>Balance</label>
                        <input type="number" step="0.01" className="input"
                               value={balance} onChange={(e) => setBalance(e.target.value)} required />
                    </div>
                    <div className="field">
                        <label>Currency</label>
                        <select className="input" value={currency} onChange={(e) => setCurrency(e.target.value)}>
                            {['USD', 'EUR', 'GBP', 'RUB', 'JPY'].map((c) => <option key={c}>{c}</option>)}
                        </select>
                    </div>
                </div>
                <div className="field">
                    <label>Card style</label>
                    <div className="color-picker">
                        {ACCOUNT_COLORS.map((c) => (
                            <button
                                key={c} type="button"
                                className={`color-opt ${color === c ? 'selected' : ''}`}
                                data-color={c}
                                onClick={() => setColor(c)}
                                style={{
                                    background: {
                                        primary: 'linear-gradient(135deg,#6366f1,#8b5cf6)',
                                        green: 'linear-gradient(135deg,#10b981,#059669)',
                                        orange: 'linear-gradient(135deg,#f59e0b,#ef4444)',
                                        pink: 'linear-gradient(135deg,#ec4899,#8b5cf6)',
                                        blue: 'linear-gradient(135deg,#3b82f6,#06b6d4)',
                                        dark: 'linear-gradient(135deg,#1e293b,#0f172a)',
                                    }[c],
                                }}
                            />
                        ))}
                    </div>
                </div>
                <div className="modal-actions">
                    <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
                    <button type="submit" className="btn btn-primary" disabled={busy}>
                        {busy ? 'Saving…' : isEdit ? 'Save' : 'Create account'}
                    </button>
                </div>
            </form>
        </Modal>
    );
}

/* ---------------- Category Modal ---------------- */
function CategoryModal({
                           id, presetType, onClose,
                       }: { id: string | null; presetType?: CategoryType; onClose: () => void }) {
    const { categories, addCategory, updateCategory } = useFinanceStore();
    const existing = id ? categories.find((c) => c.id === id) : null;
    const isEdit = !!existing;

    const [name, setName] = useState(existing?.name || '');
    const [type, setType] = useState<CategoryType>(existing?.type || presetType || 'EXPENSE');
    const [icon, setIcon] = useState(existing?.icon || '🍔');
    const [color, setColor] = useState(existing?.color || '#6366f1');
    const [busy, setBusy] = useState(false);

    const onSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setBusy(true);
        try {
            const body = { name, type, icon, color };
            if (isEdit) await updateCategory(id!, body);
            else await addCategory(body);
            toast(isEdit ? 'Category updated' : 'Category created');
            onClose();
        } catch (err) {
            toast((err as Error).message, 'error');
        } finally {
            setBusy(false);
        }
    };

    return (
        <Modal
            open
            onClose={onClose}
            title={isEdit ? 'Edit category' : 'New category'}
            subtitle="Group similar transactions together"
        >
            <form onSubmit={onSubmit}>
                <div className="field">
                    <label>Category name</label>
                    <input className="input" value={name} onChange={(e) => setName(e.target.value)}
                           placeholder="e.g. Food & Dining" required />
                </div>
                <div className="field">
                    <label>Type</label>
                    <select className="input" value={type} onChange={(e) => setType(e.target.value as CategoryType)}>
                        <option value="EXPENSE">Expense</option>
                        <option value="INCOME">Income</option>
                    </select>
                </div>
                <div className="field">
                    <label>Icon</label>
                    <div className="emoji-picker">
                        {CATEGORY_ICONS.map((e) => (
                            <button
                                key={e} type="button"
                                className={`emoji-opt ${icon === e ? 'selected' : ''}`}
                                onClick={() => setIcon(e)}
                            >{e}</button>
                        ))}
                    </div>
                </div>
                <div className="field">
                    <label>Color</label>
                    <div className="color-picker">
                        {CATEGORY_COLORS.map((cl) => (
                            <button
                                key={cl} type="button"
                                className={`color-opt ${color === cl ? 'selected' : ''}`}
                                onClick={() => setColor(cl)}
                                style={{ background: cl }}
                            />
                        ))}
                    </div>
                </div>
                <div className="modal-actions">
                    <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
                    <button type="submit" className="btn btn-primary" disabled={busy}>
                        {busy ? 'Saving…' : isEdit ? 'Save' : 'Create category'}
                    </button>
                </div>
            </form>
        </Modal>
    );
}