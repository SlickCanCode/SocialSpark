'use client';

import React, { useEffect, useRef } from 'react';
import { Chip } from '@/components/ui/Chip';

export interface TargetAudienceQuestionProps {
  value: string;
  placeholder: string;
  examples: readonly string[];
  label: string;
  onChange: (value: string) => void;
}

export function TargetAudienceQuestion({
  value,
  placeholder,
  examples,
  label,
  onChange,
}: TargetAudienceQuestionProps) {
  const textareaRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    if (window.matchMedia('(pointer: fine)').matches) {
      const timer = setTimeout(() => {
        textareaRef.current?.focus({ preventScroll: true });
      }, 400);
      return () => clearTimeout(timer);
    }
  }, []);

  const handleExampleClick = (example: string) => {
    const trimmed = value.trim();
    const nextValue = trimmed ? `${trimmed} ${example}` : example;
    onChange(nextValue);
    textareaRef.current?.focus();
  };

  return (
    <div className="mt-5">
      <textarea
        ref={textareaRef}
        rows={5}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        aria-label={label}
        className="w-full min-h-[130px] resize-y leading-[1.5] bg-bg text-ink border border-line rounded-[12px] py-[13px] px-3.5 transition-[border-color,box-shadow] duration-200 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute"
      />
      <div className="flex flex-wrap gap-2 mt-3">
        {examples.map((example) => (
          <Chip
            key={example}
            selected={false}
            onClick={() => handleExampleClick(example)}
          >
            {example}
          </Chip>
        ))}
      </div>
    </div>
  );
}
