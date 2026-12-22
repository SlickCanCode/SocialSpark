'use client';

import React from 'react';
import { ChipPicker } from '@/components/auth/ChipPicker';
import { PLATFORMS_OPTIONS } from '@/components/auth/onboardingReducer';

export interface PreferredPlatformsQuestionProps {
  selected: string[];
  onToggle: (platform: string) => void;
  onAdd: (platform: string) => void;
}

export function PreferredPlatformsQuestion({
  selected,
  onToggle,
  onAdd,
}: PreferredPlatformsQuestionProps) {
  return (
    <div className="mt-5">
      <ChipPicker
        baseOptions={PLATFORMS_OPTIONS}
        selected={selected}
        placeholder="+ Add a platform"
        onToggle={onToggle}
        onAdd={onAdd}
      />
    </div>
  );
}
