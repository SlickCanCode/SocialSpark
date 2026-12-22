'use client';

import React, { useState } from 'react';
import { ChipPicker } from '@/components/auth/ChipPicker';
import { CONTENT_TYPES_PILLARS } from '@/components/auth/onboardingReducer';
import { Button } from '@/components/ui/Button';
import { Chip } from '@/components/ui/Chip';

export interface ContentTypesPillarsQuestionProps {
  types: string[];
  pillars: Record<string, string[]>;
  activeTopic: string | null;
  justDoneTopic: string | null;
  onOpenTopic: (topic: string) => void;
  onTogglePillar: (topic: string, pillar: string) => void;
  onAddPillar: (topic: string, pillar: string) => void;
  onCompleteTopic: (topic: string) => void;
  onCancelTopic: (topic: string) => void;
  onRemoveTopic: (topic: string) => void;
}

export function ContentTypesPillarsQuestion({
  types,
  pillars,
  activeTopic,
  justDoneTopic,
  onOpenTopic,
  onTogglePillar,
  onAddPillar,
  onCompleteTopic,
  onCancelTopic,
  onRemoveTopic,
}: ContentTypesPillarsQuestionProps) {
  const [customType, setCustomType] = useState('');

  const completedTopics = types.filter((t) => t !== activeTopic);
  const availablePresetTopics = Object.keys(CONTENT_TYPES_PILLARS).filter(
    (t) => !types.includes(t)
  );

  const activePillars = activeTopic ? (pillars[activeTopic] ?? []) : [];
  const isNewTopic = activeTopic ? !types.includes(activeTopic) : true;

  const handleAddTypeKeyDown = (
    event: React.KeyboardEvent<HTMLInputElement>
  ) => {
    if (event.key !== 'Enter') return;
    event.preventDefault();
    const trimmed = customType.trim();
    if (!trimmed) return;
    setCustomType('');
    onOpenTopic(trimmed);
  };

  return (
    <div className="mt-5">
      {completedTopics.length > 0 && (
        <div className="grid gap-2.5 mb-1.5">
          {completedTopics.map((topic) => {
            const isJustDone = topic === justDoneTopic;
            const topicPillars = pillars[topic] ?? [];
            return (
              <div
                key={topic}
                className={`py-3.5 px-4 border border-line rounded-[16px] bg-bg ${
                  isJustDone ? 'animate-grow' : ''
                }`}
              >
                <div className="flex items-center gap-2.5">
                  <span
                    className={`w-5 h-5 rounded-full bg-gold text-[#0a0a0a] grid place-items-center text-[12px] font-bold flex-none ${
                      isJustDone ? 'animate-chip-pop' : ''
                    }`}
                  >
                    ✓
                  </span>
                  <b className="flex-1 text-[14px] font-semibold">{topic}</b>
                  <button
                    type="button"
                    onClick={() => onOpenTopic(topic)}
                    className="bg-transparent border-0 text-mute text-[13px] cursor-pointer underline underline-offset-[3px] transition-colors duration-200 hover:text-ink"
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    onClick={() => onRemoveTopic(topic)}
                    className="bg-transparent border-0 text-mute text-[13px] cursor-pointer underline underline-offset-[3px] transition-colors duration-200 hover:text-ink"
                  >
                    Remove
                  </button>
                </div>
                <div className="flex flex-wrap gap-1.5 mt-2.5">
                  {topicPillars.map((pillar) => (
                    <span
                      key={pillar}
                      className="text-[13px] py-[3px] px-2.5 rounded-full bg-soft"
                    >
                      {pillar}
                    </span>
                  ))}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {activeTopic ? (
        <div className="mt-4 p-4 border border-line rounded-[16px] bg-soft animate-grow">
          <b className="text-[14px] font-semibold">Pillars for {activeTopic}</b>
          <p className="text-mute text-[14px] mt-0.5">
            Pick one or more, or add your own.
          </p>
          <ChipPicker
            baseOptions={CONTENT_TYPES_PILLARS[activeTopic] ?? []}
            selected={activePillars}
            placeholder="+ Your own pillar"
            onToggle={(pillar) => onTogglePillar(activeTopic, pillar)}
            onAdd={(pillar) => onAddPillar(activeTopic, pillar)}
            className="mt-2.5"
          />
          <Button
            variant="primary"
            type="button"
            disabled={activePillars.length === 0}
            onClick={() => onCompleteTopic(activeTopic)}
            className="h-11 mt-[18px]"
          >
            Done with {activeTopic}
          </Button>
          <div className="flex justify-center mt-3">
            <button
              type="button"
              onClick={() => onCancelTopic(activeTopic)}
              className="bg-transparent border-0 text-mute text-[14px] cursor-pointer underline underline-offset-[3px] transition-colors duration-200 hover:text-ink"
            >
              {isNewTopic ? 'Cancel' : 'Discard topic'}
            </button>
          </div>
        </div>
      ) : (
        <>
          <p
            className={`text-[13px] font-semibold ${
              completedTopics.length > 0 ? 'mt-5' : 'mt-0'
            }`}
          >
            {completedTopics.length > 0
              ? 'Add another content type, or continue when you’re ready.'
              : 'Choose a content type to start.'}
          </p>
          <div className="flex flex-wrap gap-2 mt-3">
            {availablePresetTopics.map((topic) => (
              <Chip
                key={topic}
                selected={false}
                onClick={() => onOpenTopic(topic)}
              >
                {topic}
              </Chip>
            ))}
            <input
              type="text"
              value={customType}
              onChange={(event) => setCustomType(event.target.value)}
              onKeyDown={handleAddTypeKeyDown}
              placeholder="+ Add a type"
              maxLength={30}
              aria-label="Add a content type"
              className="h-9 w-[140px] focus:w-[190px] rounded-full border border-dashed border-line bg-transparent text-ink text-[14px] px-3.5 transition-[width,border-color,box-shadow] duration-250 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute"
            />
          </div>
        </>
      )}
    </div>
  );
}
