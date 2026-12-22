import React from 'react';

export type ButtonVariant = 'primary' | 'outline' | 'voice' | 'save' | 'icon' | 'text' | 'mic' | 'stop';

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  loading?: boolean;
}

export function Button({
  variant = 'primary',
  loading = false,
  disabled,
  className = '',
  children,
  ...props
}: ButtonProps) {
  const isDisabled = disabled || loading;

  const baseStyles: Record<ButtonVariant, string> = {
    primary:
      'relative flex items-center justify-center gap-2.5 w-full h-[50px] rounded-[14px] border border-ink bg-ink text-bg font-semibold cursor-pointer transition-[transform,box-shadow,opacity,border-color] duration-250 hover:enabled:-translate-y-px hover:enabled:shadow-[0_10px_26px_-10px_var(--ink)] active:enabled:scale-[0.985]',
    outline:
      'relative flex items-center justify-center gap-2.5 w-full h-[50px] rounded-[14px] border border-line bg-bg text-ink font-semibold cursor-pointer transition-[transform,box-shadow,opacity,border-color] duration-250 hover:enabled:border-ink active:enabled:scale-[0.985]',
    voice:
      'inline-flex items-center gap-2 h-[46px] px-5 rounded-full border-0 bg-gold text-stage font-semibold cursor-pointer transition-[transform,box-shadow] duration-200 hover:-translate-y-0.5 hover:shadow-[0_10px_26px_-8px_rgba(246,185,59,0.6)] active:scale-[0.97]',
    save:
      'min-h-11 px-5 rounded-full border-0 bg-ink text-bg font-semibold cursor-pointer transition-opacity duration-200 disabled:opacity-30 disabled:cursor-not-allowed',
    icon:
      'size-11 rounded-full grid place-items-center bg-soft border-0 text-ink cursor-pointer',
    text: 'min-h-11 px-2 inline-flex items-center justify-center text-ink font-medium underline underline-offset-4 cursor-pointer',
    mic: 'size-[72px] rounded-full grid place-items-center bg-gold text-stage border-0 cursor-pointer',
    stop: 'size-[72px] rounded-full grid place-items-center bg-ink text-bg border-0 cursor-pointer',
  };

  return (
    <button
      disabled={isDisabled}
      aria-busy={loading || undefined}
      className={`${baseStyles[variant]} disabled:cursor-not-allowed disabled:opacity-45 ${className}`}
      {...props}
    >
      <span
        className={
          'inline-flex items-center gap-2.5'
        }
      >
        {children}
      </span>
      {loading && (
        <span
          aria-hidden="true"
          className="size-4 border-2 border-current border-r-transparent rounded-full motion-safe:animate-status-spin"
        />
      )}
    </button>
  );
}
