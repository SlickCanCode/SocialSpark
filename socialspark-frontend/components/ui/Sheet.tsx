'use client';

import { type ReactNode, useEffect, useRef } from 'react';

export interface SheetProps {
  onClose: () => void;
  tall?: boolean;
  label: string;
  children: ReactNode;
}

export function Sheet({ onClose, tall = false, label, children }: SheetProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const panelRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    const opener = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    dialog.showModal();

    const initialFocus = panelRef.current?.querySelector<HTMLElement>('[data-sheet-initial-focus]');
    (initialFocus ?? panelRef.current)?.focus({ preventScroll: true });

    return () => {
      dialog.close();
      document.body.style.overflow = previousOverflow;
      if (opener instanceof HTMLElement && opener.isConnected) opener.focus({ preventScroll: true });
    };
  }, []);

  return (
    <dialog
      ref={dialogRef}
      aria-label={label}
      onCancel={(event) => { event.preventDefault(); onClose(); }}
      onClick={(event) => { if (event.target === event.currentTarget) onClose(); }}
      className="fixed inset-0 m-0 h-dvh max-h-none w-full max-w-none bg-transparent p-0 text-ink open:flex open:items-end open:justify-center min-[700px]:open:items-center"
    >
      <div
        ref={panelRef}
        tabIndex={-1}
        className={'w-full min-[700px]:w-[min(680px,92vw)] max-h-[94dvh] min-[700px]:max-h-[90dvh] overflow-auto overscroll-contain bg-bg rounded-t-[28px] min-[700px]:rounded-[28px] px-5 pb-[calc(24px+env(safe-area-inset-bottom))] min-[700px]:px-9 min-[700px]:pb-8 outline-none ' +
          (tall ? 'min-h-[88dvh] min-[700px]:min-h-0 min-[700px]:h-[min(760px,90dvh)]' : '')}
      >
        {children}
      </div>
    </dialog>
  );
}
