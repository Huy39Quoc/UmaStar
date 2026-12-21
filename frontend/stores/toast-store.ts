"use client";

import { create } from "zustand";

export type ToastVariant = "success" | "error" | "warning" | "info";

export interface ToastItem {
  id: string;
  variant: ToastVariant;
  title: string;
  description?: string;
  durationMs: number;
}

interface ToastState {
  items: ToastItem[];
  push: (
    item: Omit<ToastItem, "id" | "durationMs"> & { durationMs?: number },
  ) => string;
  dismiss: (id: string) => void;
  clear: () => void;
}

const DEFAULT_DURATION_MS = 4500;

export const useToastStore = create<ToastState>((set) => ({
  items: [],

  push: ({ durationMs = DEFAULT_DURATION_MS, ...rest }) => {
    const id =
      typeof crypto !== "undefined" && "randomUUID" in crypto
        ? crypto.randomUUID()
        : `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;

    set((state) => ({
      items: [...state.items.slice(-4), { ...rest, id, durationMs }],
    }));

    if (durationMs > 0 && typeof window !== "undefined") {
      window.setTimeout(() => {
        set((state) => ({
          items: state.items.filter((t) => t.id !== id),
        }));
      }, durationMs);
    }

    return id;
  },

  dismiss: (id) =>
    set((state) => ({
      items: state.items.filter((t) => t.id !== id),
    })),

  clear: () => set({ items: [] }),
}));

/** Imperative toast helpers callable from components, services, or handlers */
export const toast = {
  success: (title: string, description?: string, durationMs?: number) =>
    useToastStore.getState().push({
      variant: "success",
      title,
      description,
      durationMs,
    }),
  error: (title: string, description?: string, durationMs?: number) =>
    useToastStore.getState().push({
      variant: "error",
      title,
      description,
      durationMs,
    }),
  warning: (title: string, description?: string, durationMs?: number) =>
    useToastStore.getState().push({
      variant: "warning",
      title,
      description,
      durationMs,
    }),
  info: (title: string, description?: string, durationMs?: number) =>
    useToastStore.getState().push({
      variant: "info",
      title,
      description,
      durationMs,
    }),
};
