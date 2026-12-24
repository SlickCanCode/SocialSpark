'use client';

import React, { useRef, useState } from 'react';
import { Button } from '@/components/ui/Button';
import {
  getGoogleOAuthUrl,
  isGoogleSignInAvailable,
  loginAccount,
  registerAccount,
} from '@/lib/api/auth';
import { ApiError } from '@/lib/http';

export type AuthMode = 'login' | 'signup';

const AUTH_COPY: Record<
  AuthMode,
  {
    heading: string;
    subtext: string;
    submitLabel: string;
    googleLabel: string;
    switchPrompt: string;
    switchAction: string;
    speech: string;
  }
> = {
  login: {
    heading: 'Welcome back',
    subtext: 'Pick up where your content left off.',
    submitLabel: 'Log in',
    googleLabel: 'Continue with Google',
    switchPrompt: 'New to SocialSpark?',
    switchAction: 'Create an account',
    speech: 'Good to see you again. Your next post is already half written.',
  },
  signup: {
    heading: 'Create your account',
    subtext:
      'Setup takes about three minutes, then your first ideas are waiting.',
    submitLabel: 'Create account',
    googleLabel: 'Sign up with Google',
    switchPrompt: 'Already have an account?',
    switchAction: 'Log in',
    speech:
      'Hi! I’m your new social media manager. Tell me about your brand and I’ll do the heavy lifting.',
  },
};

export function getAuthSpeech(mode: AuthMode): string {
  return AUTH_COPY[mode].speech;
}

export interface AuthFormProps {
  mode: AuthMode;
  onSwitchMode: (nextMode: AuthMode) => void;
  onSuccess: (brandName: string) => void;
}

export function AuthForm({
  mode,
  onSwitchMode,
  onSuccess,
}: AuthFormProps) {
  const isSignup = mode === 'signup';
  const copy = AUTH_COPY[mode];

  const [brandName, setBrandName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [invalidField, setInvalidField] = useState<
    'brand' | 'email' | 'password' | null
  >(null);
  const [googleBusy, setGoogleBusy] = useState(false);
  const [googleMessage, setGoogleMessage] = useState('');
  const [submitBusy, setSubmitBusy] = useState(false);

  const brandRef = useRef<HTMLInputElement>(null);
  const emailRef = useRef<HTMLInputElement>(null);
  const passwordRef = useRef<HTMLInputElement>(null);

  const handleModeToggle = () => {
    setErrorMessage('');
    setInvalidField(null);
    onSwitchMode(mode === 'login' ? 'signup' : 'login');
  };

  const handleGoogleClick = async () => {
    setGoogleBusy(true);
    setGoogleMessage('');
    try {
      if (await isGoogleSignInAvailable()) {
        window.location.assign(getGoogleOAuthUrl());
        return;
      }
      setGoogleMessage('Google sign-in is unavailable. Continue with email.');
    } catch {
      setGoogleMessage('Could not connect to Google sign-in. Try again or continue with email.');
    }
    setGoogleBusy(false);
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    let msg = '';
    let badField: 'brand' | 'email' | 'password' | null = null;
    let badInput: HTMLInputElement | null = null;

    if (isSignup && !brandName.trim()) {
      msg = 'Add your brand name to continue.';
      badField = 'brand';
      badInput = brandRef.current;
    } else if (!/^\S+@\S+\.\S+$/.test(email.trim())) {
      msg = 'Enter a valid email, like you@brand.com.';
      badField = 'email';
      badInput = emailRef.current;
    } else if (isSignup && password.length < 12) {
      msg = 'Use at least 12 characters for your password.';
      badField = 'password';
      badInput = passwordRef.current;
    } else if (!isSignup && password.length === 0) {
      msg = 'Enter your password to continue.';
      badField = 'password';
      badInput = passwordRef.current;
    }

    setInvalidField(badField);
    setErrorMessage(msg);

    if (badInput) {
      badInput.focus();
      return;
    }

    setSubmitBusy(true);
    try {
      if (isSignup) {
        await registerAccount({
          name: brandName.trim(),
          email: email.trim(),
          password,
        });
      } else {
        await loginAccount({
          email: email.trim(),
          password,
        });
      }
      onSuccess(isSignup ? brandName.trim() : '');
    } catch (error) {
      if (error instanceof ApiError) {
        setErrorMessage(error.message);
        if (error.fieldErrors?.name) {
          setInvalidField('brand');
          brandRef.current?.focus();
        } else if (error.fieldErrors?.email) {
          setInvalidField('email');
          emailRef.current?.focus();
        } else if (error.fieldErrors?.password) {
          setInvalidField('password');
          passwordRef.current?.focus();
        }
      } else {
        setErrorMessage(
          'Could not reach the server. Check your connection and try again.'
        );
      }
    } finally {
      setSubmitBusy(false);
    }
  };

  return (
    <section className="block animate-view-in">
      <div key={mode} className="animate-sw-in">
        <h1 className="font-serif font-medium text-[clamp(30px,3.4vw,40px)] leading-[1.08] tracking-[-0.02em]">
          {copy.heading}
        </h1>
        <p className="text-mute mt-2">{copy.subtext}</p>
        <div className="h-[26px]" />

        <Button
          variant="outline"
          type="button"
          loading={googleBusy}
          onClick={() => void handleGoogleClick()}
        >
          <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
            <path
              fill="#4285F4"
              d="M22.6 12.2c0-.8-.1-1.5-.2-2.2H12v4.2h5.9a5 5 0 0 1-2.2 3.3v2.7h3.5c2.1-1.9 3.4-4.7 3.4-8z"
            />
            <path
              fill="#34A853"
              d="M12 23c3 0 5.4-1 7.2-2.7l-3.5-2.7c-1 .7-2.2 1-3.7 1-2.8 0-5.2-1.9-6-4.500H2.400v2.800A11 11 0 0 0 12 23z"
            />
            <path
              fill="#FBBC05"
              d="M6 14a6.6 6.6 0 0 1 0-4.200V7H2.400a11 11 0 0 0 0 9.800L6 14z"
            />
            <path
              fill="#EA4335"
              d="M12 5.400c1.6 0 3 .6 4.2 1.600l3.1-3.100A11 11 0 0 0 2.4 7L6 9.800c.8-2.6 3.2-4.4 6-4.400z"
            />
          </svg>
          <span>{copy.googleLabel}</span>
        </Button>
        <p role="status" className="text-mute text-sm">{googleMessage}</p>

        <div className="flex items-center gap-3 text-mute text-[13px] my-5 before:content-[''] before:flex-1 before:h-px before:bg-line after:content-[''] after:flex-1 after:h-px after:bg-line">
          or
        </div>

        <form onSubmit={handleSubmit} noValidate>
          <div
            className={`grid transition-[grid-template-rows,opacity] duration-450 ease-entrance ${
              isSignup ? 'grid-rows-[1fr] opacity-100' : 'grid-rows-[0fr] opacity-0'
            }`}
          >
            <div className="overflow-clip [overflow-clip-margin:6px] min-h-0">
              <label className="block mb-3.5">
                <span className="block text-[13px] font-medium mb-1.5">
                  Brand name
                </span>
                <input
                  ref={brandRef}
                  type="text"
                  autoComplete="organization"
                  placeholder="e.g. Ada’s Bakehouse"
                  disabled={!isSignup}
                  value={brandName}
                  onChange={(event) => setBrandName(event.target.value)}
                  aria-invalid={invalidField === 'brand'}
                  className={`w-full bg-bg text-ink border rounded-[12px] py-[13px] px-3.5 transition-[border-color,box-shadow] duration-200 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute ${
                    invalidField === 'brand' ? 'border-error' : 'border-line'
                  }`}
                />
              </label>
            </div>
          </div>

          <label className="block mb-3.5">
            <span className="block text-[13px] font-medium mb-1.5">Email</span>
            <input
              ref={emailRef}
              type="email"
              autoComplete="email"
              placeholder="you@brand.com"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              aria-invalid={invalidField === 'email'}
              className={`w-full bg-bg text-ink border rounded-[12px] py-[13px] px-3.5 transition-[border-color,box-shadow] duration-200 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute ${
                invalidField === 'email' ? 'border-error' : 'border-line'
              }`}
            />
          </label>

          <label className="block mb-3.5">
            <span className="block text-[13px] font-medium mb-1.5">
              Password
            </span>
            <div className="relative">
              <input
                ref={passwordRef}
                type={showPassword ? 'text' : 'password'}
                autoComplete={isSignup ? 'new-password' : 'current-password'}
                placeholder={isSignup ? 'At least 12 characters' : 'Your password'}
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                aria-invalid={invalidField === 'password'}
                className={`w-full bg-bg text-ink border rounded-[12px] py-[13px] pl-3.5 pr-16 transition-[border-color,box-shadow] duration-200 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute ${
                  invalidField === 'password' ? 'border-error' : 'border-line'
                }`}
              />
              <button
                type="button"
                aria-label="Show or hide password"
                onClick={() => setShowPassword((prev) => !prev)}
                className="absolute right-3.5 top-1/2 -translate-y-1/2 bg-transparent border-0 text-mute hover:text-ink text-[13px] font-semibold cursor-pointer no-underline"
              >
                {showPassword ? 'Hide' : 'Show'}
              </button>
            </div>
          </label>

          <p
            role="alert"
            aria-live="polite"
            className="text-error text-[13px] min-h-[20px] -mt-1 mb-2.5"
          >
            {errorMessage}
          </p>

          <Button variant="primary" type="submit" loading={submitBusy}>
            {copy.submitLabel}
          </Button>
        </form>

        <p className="text-center text-mute mt-[22px] text-[14px]">
          <span>{copy.switchPrompt}</span>{' '}
          <button
            type="button"
            onClick={handleModeToggle}
            className="bg-transparent border-0 text-ink font-semibold text-[14px] cursor-pointer underline underline-offset-[3px]"
          >
            {copy.switchAction}
          </button>
        </p>
      </div>
    </section>
  );
}
