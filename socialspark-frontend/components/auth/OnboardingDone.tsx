'use client';

import React, { useState } from 'react';
import { useRouter } from 'next/navigation';
import { Button } from '@/components/ui/Button';
import type { OnboardingAnswers } from '@/types';

export interface OnboardingDoneProps {
  answers: OnboardingAnswers;
}

export function OnboardingDone({ answers }: OnboardingDoneProps) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);

  const allPillars = answers.types.flatMap(
    (type) => answers.pillars[type] ?? []
  );
  const combinedGoal = [...answers.goals, answers.goalText.trim()]
    .filter(Boolean)
    .join(', ');

  const summaryRows: ReadonlyArray<[string, string]> = [
    ['Niche', answers.niche.join(', ') || 'Skipped'],
    ['Pillars', allPillars.length > 0 ? allPillars.join(', ') : 'Skipped'],
    ['Goal', combinedGoal || 'Skipped'],
    ['Platforms', answers.platforms.join(', ') || 'Skipped'],
  ];

  const handleGoToDashboard = () => {
    setBusy(true);
    router.push('/dashboard');
  };

  return (
    <section className="block animate-view-in">
      <h1 className="font-serif font-medium text-[clamp(30px,3.4vw,40px)] leading-[1.08] tracking-[-0.02em]">
        You’re all set{answers.brand ? `, ${answers.brand}` : ''}.
      </h1>
      <p className="text-mute mt-2">
        I have what I need to start shaping your first week of content.
      </p>

      <dl className="grid grid-cols-[auto_1fr] gap-y-2.5 gap-x-[18px] my-[26px] p-[18px] border border-line rounded-[16px] bg-soft text-[14px]">
        {summaryRows.map(([label, value]) => (
          <React.Fragment key={label}>
            <dt className="text-mute">{label}</dt>
            <dd className="font-medium">{value}</dd>
          </React.Fragment>
        ))}
      </dl>

      <Button
        variant="primary"
        type="button"
        loading={busy}
        onClick={handleGoToDashboard}
      >
        Go to my dashboard
      </Button>
    </section>
  );
}
