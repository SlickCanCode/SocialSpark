'use client';

/*
  Front-door auth guard for all (app) routes.
  Verifies the session against GET /api/v1/brand (which transparently refreshes
  an expired access cookie via apiRequest). Unauthenticated users (401) are
  redirected to /login; transient server/network failures render a retry state
  instead of leaking mock data.
*/

import React, { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { AvatarPortrait } from '@/components/ui/Avatar';
import { getBrandProfile } from '@/lib/api/brand';
import { ApiError } from '@/lib/http';

type GuardStatus = 'checking' | 'authenticated' | 'error';

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const [status, setStatus] = useState<GuardStatus>('checking');
  const [errorMessage, setErrorMessage] = useState('');
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let active = true;

    getBrandProfile()
      .then(() => {
        if (active) setStatus('authenticated');
      })
      .catch((error) => {
        if (!active) return;
        if (error instanceof ApiError && error.status === 401) {
          router.replace('/login');
          return;
        }
        setErrorMessage(
          error instanceof ApiError
            ? error.message
            : 'Could not reach SocialSpark. Check your connection and try again.'
        );
        setStatus('error');
      });

    return () => {
      active = false;
    };
  }, [attempt, router]);

  const handleRetry = () => {
    setStatus('checking');
    setErrorMessage('');
    setAttempt((n) => n + 1);
  };

  if (status === 'authenticated') {
    return <>{children}</>;
  }

  return (
    <div className="[--bg:var(--bg-surface)] min-h-dvh flex flex-col items-center justify-center px-6 bg-bg text-ink text-center">
      <div className="relative mb-5 grid size-16 place-items-center">
        {status === 'checking' && (
          <span
            aria-hidden="true"
            className="absolute -inset-[5px] rounded-full bg-[conic-gradient(from_0deg,transparent_0deg,transparent_250deg,rgba(246,185,59,0.16)_300deg,#f6b93b_360deg)] [mask-image:radial-gradient(farthest-side,transparent_calc(100%_-_2px),#000_calc(100%_-_1px))] motion-safe:animate-[spin_3.2s_linear_infinite]"
          />
        )}
        <AvatarPortrait
          variant="standing"
          alt="SocialSpark"
          priority
          sizeClass="size-16"
          className="bg-soft border border-line"
        />
      </div>
      {status === 'error' ? (
        <div className="max-w-[360px] animate-fade-in">
          <h1 className="font-serif font-medium text-[26px] tracking-[-0.02em] leading-[1.15]">
            Connection interrupted
          </h1>
          <p className="text-mute text-[14px] mt-2">{errorMessage}</p>
          <button
            type="button"
            onClick={handleRetry}
            className="mt-6 inline-flex items-center justify-center h-11 px-6 rounded-[14px] bg-ink text-bg font-semibold text-[14px] cursor-pointer border-0"
          >
            Try again
          </button>
        </div>
      ) : (
        <div className="animate-fade-in" role="status">
          <p className="text-mute text-[14px]">Loading your workspace…</p>
        </div>
      )}
    </div>
  );
}
