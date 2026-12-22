'use client';

import React from 'react';
import { Icon } from '@/components/ui/Icon';
import type { CapturedIdea } from '@/types';

export interface CapturedIdeaCardProps {
  idea: CapturedIdea;
  onSave: (ideaId: string) => void;
}

export function CapturedIdeaCard({ idea, onSave }: CapturedIdeaCardProps) {
  return (
    <div className="mt-3 p-4 rounded-[20px] bg-card border border-line animate-grow">
      <div className="flex items-center justify-between gap-3">
        <span className="inline-flex items-center gap-1.5 text-[12px] font-semibold text-mute">
          <span className="text-gold" aria-hidden="true">
            ✦
          </span>
          Idea captured
        </span>

        {idea.saved ? (
          <span className="inline-flex items-center gap-1 text-[12px] font-semibold text-up">
            <Icon name="check" className="w-3.5 h-3.5" />
            Saved
          </span>
        ) : (
          <button
            type="button"
            onClick={() => onSave(idea.id)}
            className="h-7 px-3 rounded-full border-0 bg-ink text-bg text-[12px] font-semibold cursor-pointer transition-transform duration-150 active:scale-95"
          >
            Save idea
          </button>
        )}
      </div>

      <h3 className="font-serif font-medium tracking-[-0.02em] leading-[1.2] text-[19px] text-ink mt-2">
        {idea.title}
      </h3>
      <p className="text-mute text-[14px] leading-[1.5] mt-1">{idea.body}</p>
    </div>
  );
}
