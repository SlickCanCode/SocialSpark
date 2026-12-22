'use client';

/*
  OAuth callback landing page (/auth/callback).
  1. Checks ?error=... first so failed Google sign-ins never fall through to an
     existing session or duplicate refresh.
  2. Verifies the newly issued session cookie once via getBrandProfile() (which
     already handles 401 refresh inside apiRequest).
  3. Routes new Google accounts (?onboarding=1) into onboarding, returning
     accounts to /dashboard.
*/

import React, { Suspense, useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { AvatarPortrait } from '@/components/ui/Avatar';
import { getBrandProfile } from '@/lib/api/brand';

function AuthCallbackInner() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const oauthError = searchParams.get('error');
  const needsOnboarding = searchParams.get('onboarding') === '1';

  const [error, setError] = useState(
    oauthError
      ? 'Google sign-in was cancelled or could not be completed. Please try again.'
      : ''
  );

  useEffect(() => {
    if (oauthError) return;
    let active = true;

    const verifySession = async () => {
      try {
        await getBrandProfile();
        if (!active) return;
        router.replace(needsOnboarding ? '/signup?onboarding=1' : '/dashboard');
      } catch {
        if (!active) return;
        setError('We couldn’t verify your sign-in session. Please try again.');
      }
    };

    void verifySession();
    return () => {
      active = false;
    };
  }, [oauthError, needsOnboarding, router]);

  return (
    <div className="[--bg:var(--bg-surface)] min-h-dvh flex flex-col items-center justify-center px-6 bg-bg text-ink text-center">
      <AvatarPortrait
        variant="standing"
        alt="socialSpark"
        priority
        sizeClass="w-16 h-16"
        className="bg-soft border border-line mb-5"
      />
      {error ? (
        <div className="max-w-[360px] animate-fade-in">
          <h1 className="font-serif font-medium text-[26px] tracking-[-0.02em] leading-[1.15]">
            Sign-in interrupted
          </h1>
          <p className="text-mute text-[14px] mt-2">{error}</p>
          <Link
            href="/login"
            className="mt-6 inline-flex items-center justify-center h-11 px-6 rounded-[14px] bg-ink text-bg font-semibold text-[14px] no-underline"
          >
            Back to log in
          </Link>
        </div>
      ) : (
        <div className="animate-fade-in">
          <h1 className="font-serif font-medium text-[26px] tracking-[-0.02em] leading-[1.15]">
            Signing you in…
          </h1>
          <p className="text-mute text-[14px] mt-1.5">
            {needsOnboarding
              ? 'Taking you to brand setup.'
              : 'Taking you to your dashboard.'}
          </p>
        </div>
      )}
    </div>
  );
}

export default function AuthCallbackPage() {
  return (
    <Suspense
      fallback={
        <div className="[--bg:var(--bg-surface)] min-h-dvh flex flex-col items-center justify-center px-6 bg-bg text-ink text-center">
          <p className="text-mute text-[14px]">Signing you in…</p>
        </div>
      }
    >
      <AuthCallbackInner />
    </Suspense>
  );
}
