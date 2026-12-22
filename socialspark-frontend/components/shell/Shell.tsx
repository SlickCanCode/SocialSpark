'use client';

import React, { useState } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { Icon } from '@/components/ui/Icon';
import { Toast } from '@/components/ui/Toast';
import { logoutAccount } from '@/lib/api/auth';
import { showTestData } from '@/lib/dev-mode';
import { APP_ROUTES, NAV_ITEMS, type NavTab } from '@/lib/routes';

export type { NavTab };

export interface ShellProps {
  active?: NavTab;
  flush?: boolean;
  onNav?: (
    label: string
  ) => ((event: React.MouseEvent<HTMLAnchorElement>) => void) | undefined;
  children: React.ReactNode;
}

export function Shell({
  active = 'Home',
  flush = false,
  onNav = () => undefined,
  children,
}: ShellProps) {
  const router = useRouter();
  const [loggingOut, setLoggingOut] = useState(false);
  const [navToast, setNavToast] = useState('');

  const handleLogout = async () => {
    if (loggingOut) return;
    setLoggingOut(true);
    try {
      await logoutAccount();
    } catch {
      // Clear client flow to login even if session was already expired
    } finally {
      router.replace(APP_ROUTES.login);
    }
  };

  const handleItemClick =
    (label: NavTab, ready: boolean) =>
    (event: React.MouseEvent<HTMLAnchorElement>) => {
      if (!ready) {
        event.preventDefault();
        setNavToast(`${label} is coming soon`);
        setTimeout(() => setNavToast(''), 2200);
        return;
      }
      onNav(label)?.(event);
    };

  return (
    <div className="min-h-dvh bg-bg-product text-ink text-[15px] leading-[1.5]">
      <aside className="fixed left-0 right-0 bottom-0 z-20 pt-2 px-2.5 pb-[calc(8px+env(safe-area-inset-bottom))] bg-card/82 backdrop-blur-[18px] border-t border-line min-[900px]:top-0 min-[900px]:right-auto min-[900px]:bottom-auto min-[900px]:w-[232px] min-[900px]:h-dvh min-[900px]:py-7 min-[900px]:px-4 min-[900px]:border-t-0 min-[900px]:border-r min-[900px]:border-line min-[900px]:bg-card min-[900px]:flex min-[900px]:flex-col">
        <Link
          href={APP_ROUTES.dashboard}
          className="hidden min-[900px]:flex items-center gap-2.5 mx-2 mb-7 font-serif font-medium text-[22px] leading-[1.1] tracking-[-0.02em] text-ink no-underline"
        >
          <Image
            src="/assets/logo.svg"
            alt=""
            width={32}
            height={32}
            className="rounded-[9px] block"
          />
          <span>socialSpark</span>
        </Link>
        <nav aria-label="Primary" className="flex justify-around min-[900px]:flex-col min-[900px]:gap-1">
          {NAV_ITEMS.map(({ label, href, icon, ready }) => {
            const isActive = label === active;
            return (
              <Link
                key={label}
                href={ready ? href : '#'}
                aria-current={isActive ? 'page' : undefined}
                aria-disabled={!ready || undefined}
                onClick={isActive ? undefined : handleItemClick(label, ready)}
                className={`relative flex flex-col min-[900px]:flex-row items-center justify-center min-[900px]:justify-start gap-0.5 min-[900px]:gap-3 py-1.5 px-2.5 min-[900px]:py-[11px] min-[900px]:px-3 min-h-[44px] text-[11px] min-[900px]:text-[15px] font-medium rounded-[14px] no-underline transition-[color,transform] duration-200 active:scale-[0.92] ${
                  isActive
                    ? "text-ink min-[900px]:bg-soft before:content-[''] before:absolute before:-top-[9px] before:w-[22px] before:h-[3px] before:rounded-[3px] before:bg-gold min-[900px]:before:hidden"
                    : ready
                      ? 'text-mute hover:text-ink'
                      : 'text-mute/65 hover:text-mute'
                }`}
              >
                <Icon name={icon} className="w-6 h-6" />
                <span>{label}</span>
              </Link>
            );
          })}
          <button
            type="button"
            disabled={loggingOut}
            onClick={() => void handleLogout()}
            aria-label="Log out"
            className="min-[900px]:hidden relative flex flex-col items-center justify-center gap-0.5 py-1.5 px-2.5 min-h-[44px] text-[11px] font-medium rounded-[14px] bg-transparent border-0 text-mute hover:text-ink cursor-pointer transition-[color,transform] duration-200 active:scale-[0.92] disabled:opacity-40"
          >
            <Icon name="logOut" className="w-6 h-6" />
            <span>Log out</span>
          </button>
        </nav>
        <button
          type="button"
          disabled={loggingOut}
          onClick={() => void handleLogout()}
          className="hidden min-[900px]:flex items-center gap-3 mt-auto py-[11px] px-3 min-h-[44px] text-[15px] font-medium rounded-[14px] bg-transparent border-0 text-mute hover:text-ink hover:bg-soft cursor-pointer transition-[color,background-color] duration-200 disabled:opacity-40"
        >
          <Icon name="logOut" className="w-5 h-5" />
          <span>{loggingOut ? 'Logging out…' : 'Log out'}</span>
        </button>
      </aside>
      <main
        className={
          flush
            ? 'h-dvh flex flex-col pb-[calc(62px+env(safe-area-inset-bottom))] min-[900px]:pb-0 min-[900px]:ml-[232px]'
            : 'pt-[max(20px,env(safe-area-inset-top))] px-[18px] pb-[calc(108px+env(safe-area-inset-bottom))] min-[900px]:ml-[232px] min-[900px]:pt-10 min-[900px]:px-12 min-[900px]:pb-16'
        }
      >
        {showTestData && (
          <p className="mx-auto mb-4 max-w-[900px] rounded-lg border border-line bg-soft px-3 py-2 text-sm text-ink">
            <strong>Test data</strong> · Home, Journal, and Ideas preview. Saved test data resets when the dev server stops.
          </p>
        )}
        {children}
      </main>
      <Toast message={navToast} />
    </div>
  );
}
