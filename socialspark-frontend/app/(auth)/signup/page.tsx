import React, { Suspense } from 'react';
import type { Metadata } from 'next';
import { AuthFlow } from '@/components/auth/AuthFlow';

export const metadata: Metadata = {
  title: 'Create your account · SocialSpark',
};

export default function SignupPage() {
  return (
    <Suspense fallback={null}>
      <AuthFlow initialMode="signup" />
    </Suspense>
  );
}
