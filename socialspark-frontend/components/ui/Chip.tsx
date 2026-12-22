import React from 'react';

export interface ChipProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  selected?: boolean;
}

export function Chip({
  selected = false,
  className = '',
  children,
  ...props
}: ChipProps) {
  return (
    <button
      type="button"
      aria-pressed={selected}
      className={`h-9 rounded-full border text-[14px] px-3.5 cursor-pointer transition-all duration-250 ease-entrance active:scale-95 ${
        selected
          ? 'bg-ink text-bg border-ink'
          : 'bg-bg text-ink border-line hover:border-ink'
      } ${className}`}
      {...props}
    >
      {selected && (
        <span
          aria-hidden="true"
          className="text-gold mr-1.5 text-[11px] inline-block animate-chip-pop"
        >
          ✦
        </span>
      )}
      {children}
    </button>
  );
}
