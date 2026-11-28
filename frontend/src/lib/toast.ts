import { useSyncExternalStore } from 'react';

export type ToastTone = 'error' | 'success' | 'info';
export type Toast = { id: number; tone: ToastTone; title: string; message?: string };

let toasts: Toast[] = [];
let nextId = 1;
const listeners = new Set<() => void>();
const emit = () => listeners.forEach((l) => l());

export function dismissToast(id: number) {
  toasts = toasts.filter((t) => t.id !== id);
  emit();
}

function push(tone: ToastTone, title: string, message?: string, timeout = 6000) {
  const id = nextId++;
  // Evita empilhar o mesmo aviso várias vezes seguidas.
  toasts = [
    ...toasts.filter((t) => !(t.title === title && t.message === message)),
    { id, tone, title, message },
  ].slice(-4);
  emit();
  if (timeout > 0) setTimeout(() => dismissToast(id), timeout);
  return id;
}

/** Avisos flutuantes (canto inferior direito). */
export const notify = {
  error: (title: string, message?: string) => push('error', title, message),
  success: (title: string, message?: string) => push('success', title, message, 4000),
  info: (title: string, message?: string) => push('info', title, message),
};

export function useToasts() {
  return useSyncExternalStore(
    (l) => {
      listeners.add(l);
      return () => listeners.delete(l);
    },
    () => toasts,
  );
}
