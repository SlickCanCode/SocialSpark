'use client';

import React from 'react';
import { ChipPicker } from '@/components/auth/ChipPicker';
import { GOALS_OPTIONS } from '@/components/auth/onboardingReducer';

export interface BrandGoalQuestionProps {
  selectedGoals: string[];
  goalText: string;
  placeholder: string;
  onToggleGoal: (goal: string) => void;
  onAddGoal: (goal: string) => void;
  onChangeGoalText: (text: string) => void;
}

export function BrandGoalQuestion({
  selectedGoals,
  goalText,
  placeholder,
  onToggleGoal,
  onAddGoal,
  onChangeGoalText,
}: BrandGoalQuestionProps) {
  return (
    <div className="mt-5">
      <ChipPicker
        baseOptions={GOALS_OPTIONS}
        selected={selectedGoals}
        placeholder="+ Add a goal"
        onToggle={onToggleGoal}
        onAdd={onAddGoal}
      />
      <textarea
        rows={3}
        value={goalText}
        onChange={(event) => onChangeGoalText(event.target.value)}
        placeholder={placeholder}
        aria-label="Goal details"
        className="w-full min-h-[96px] mt-4 resize-y leading-[1.5] bg-bg text-ink border border-line rounded-[12px] py-[13px] px-3.5 transition-[border-color,box-shadow] duration-200 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute"
      />
    </div>
  );
}
