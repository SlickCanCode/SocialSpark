import React from 'react';

export interface ToastProps {
  message: string;
}

export function Toast({ message }: ToastProps) {
  if (!message) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="fixed left-1/2 bottom-[calc(92px+env(safe-area-inset-bottom))] min-[900px]:bottom-8 -translate-x-1/2 z-30 py-2.5 px-4 rounded-full bg-ink text-bg text-[14px] whitespace-nowrap animate-up"
    >
      {message}
    </div>
  );
}
