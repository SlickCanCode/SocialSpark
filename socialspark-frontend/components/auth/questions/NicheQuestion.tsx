'use client';

import React from 'react';
import { ChipPicker } from '@/components/auth/ChipPicker';
import { NICHES_OPTIONS } from '@/components/auth/onboardingReducer';

export interface NicheQuestionProps {
  selected: string[];
  onToggle: (item: string) => void;
  onAdd: (item: string) => void;
}

export function NicheQuestion({
  selected,
  onToggle,
  onAdd,
}: NicheQuestionProps) {
  return (
    <div className="mt-5">
      <ChipPicker
        baseOptions={NICHES_OPTIONS}
        selected={selected}
        placeholder="+ Add your own niche"
        onToggle={onToggle}
        onAdd={onAdd}
      />
    </div>
  );
}
