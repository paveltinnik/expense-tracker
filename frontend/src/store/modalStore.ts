import { create } from 'zustand';
import type { CategoryType } from '../types';

type ModalType = 'transaction' | 'account' | 'category' | null;

interface ModalState {
    type: ModalType;
    id: string | null;
    presetType?: CategoryType;
    open: (type: ModalType, id?: string | null, presetType?: CategoryType) => void;
    close: () => void;
}

export const useModalStore = create<ModalState>((set) => ({
    type: null,
    id: null,
    presetType: undefined,
    open: (type, id = null, presetType) => set({ type, id, presetType }),
    close: () => set({ type: null, id: null, presetType: undefined }),
}));