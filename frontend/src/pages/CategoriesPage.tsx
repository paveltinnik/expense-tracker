import { useFinanceStore } from '../store/financeStore';
import { useModalStore } from '../store/modalStore';
import { toast } from '../components/Toast';
import type { Category } from '../types';
import {categoryColor, categoryIcon} from '../lib/colors';

export function CategoriesPage() {
    const { categories, deleteCategory } = useFinanceStore();
    const openModal = useModalStore((s) => s.open);

    const incomeCats = categories.filter((c) => c.type === 'INCOME');
    const expenseCats = categories.filter((c) => c.type === 'EXPENSE');

    const onDelete = async (id: string) => {
        if (!confirm('Delete this category?')) return;
        try {
            await deleteCategory(id);
            toast('Category deleted');
        } catch (err) {
            toast((err as Error).message, 'error');
        }
    };

    const catCard = (c: Category) => (
        <div key={c.id} className="category-card">
            <div className="category-emoji" style={{ background: ((c as any).color || categoryColor(c.id)) + '22' }}>
                {/*{c.icon || '📁'}*/}
                {c?.icon || categoryIcon(c?.id || '', c?.name)}
            </div>
            <div className="category-info">
                <div className="category-name">{c.name}</div>
                <div
                    className="category-type"
                    style={{ color: c.type === 'INCOME' ? 'var(--success)' : 'var(--danger)' }}
                >{c.type}</div>
            </div>
            <div className="txn-actions">
                <button className="icon-btn" onClick={() => openModal('category', c.id)} title="Edit">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                        <path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7" />
                        <path d="M18.5 2.5a2.12 2.12 0 013 3L12 15l-4 1 1-4z" />
                    </svg>
                </button>
                <button className="icon-btn" onClick={() => onDelete(c.id)} title="Delete">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                        <polyline points="3 6 5 6 21 6" />
                        <path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2" />
                    </svg>
                </button>
            </div>
        </div>
    );

    return (
        <>
            <div className="card" style={{
                marginBottom: 20, display: 'flex', justifyContent: 'space-between',
                alignItems: 'center', flexWrap: 'wrap', gap: 16,
            }}>
                <div>
                    <div className="card-title">All categories</div>
                    <div className="card-sub">
                        {categories.length} categor{categories.length !== 1 ? 'ies' : 'y'} · {incomeCats.length} income, {expenseCats.length} expense
                    </div>
                </div>
                <button className="btn btn-primary" onClick={() => openModal('category')}>
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round">
                        <line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" />
                    </svg>
                    New category
                </button>
            </div>

            <div className="card-title" style={{ marginBottom: 12, fontSize: 14 }}>Expense</div>
            <div className="categories-grid" style={{ marginBottom: 24 }}>
                {expenseCats.map(catCard)}
                <div className="add-category-card" onClick={() => openModal('category', null, 'EXPENSE')}>
                    <div>
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                            <line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" />
                        </svg>
                        <div><span>Add expense category</span></div>
                    </div>
                </div>
            </div>

            <div className="card-title" style={{ marginBottom: 12, fontSize: 14 }}>Income</div>
            <div className="categories-grid">
                {incomeCats.map(catCard)}
                <div className="add-category-card" onClick={() => openModal('category', null, 'INCOME')}>
                    <div>
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                            <line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" />
                        </svg>
                        <div><span>Add income category</span></div>
                    </div>
                </div>
            </div>
        </>
    );
}