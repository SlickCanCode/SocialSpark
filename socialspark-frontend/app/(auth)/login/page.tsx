import React, { Suspense } from 'react';
import type { Metadata } from 'next';
import { AuthFlow } from '@/components/auth/AuthFlow';

export const metadata: Metadata = {
  title: 'Log in · SocialSpark',
};

export default function LoginPage() {
  return (
    <Suspense fallback={null}>
      <AuthFlow initialMode="login" />
    </Suspense>
  );
}
