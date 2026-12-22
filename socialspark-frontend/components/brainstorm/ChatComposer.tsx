'use client';

import React, { useState } from 'react';
import { Icon } from '@/components/ui/Icon';
import { WaveformBars } from '@/components/ui/WaveformBars';
import { useVoiceRecorder } from '@/hooks/useVoiceRecorder';
import { formatDuration } from '@/lib/format';
import type { BrainstormInputMode } from '@/types';

export interface ChatComposerProps {
  disabled?: boolean;
  onSendMessage: (payload: {
    text: string;
    via: BrainstormInputMode;
    durationSec?: number;
  }) => void;
  onStartVoiceCall: () => void;
}

export function ChatComposer({
  disabled = false,
  onSendMessage,
  onStartVoiceCall,
}: ChatComposerProps) {
  const [inputText, setInputText] = useState('');
  const [voiceMode, setVoiceMode] = useState(false);

  const {
    text: voiceText,
    setText: setVoiceText,
    interim,
    isRecording,
    seconds,
    getInterimSnapshot,
    readFrequencyData,
    start,
    stop,
  } = useVoiceRecorder();

  const handleStartVoiceNote = () => {
    setVoiceText('');
    setVoiceMode(true);
    void start();
  };

  const handleCancelVoiceNote = () => {
    stop();
    setVoiceText('');
    setVoiceMode(false);
  };

  const handleFinishVoiceNote = () => {
    const pending = getInterimSnapshot();
    const combined = (voiceText + ' ' + pending).trim();
    const recordedSec = Math.max(1, seconds);
    stop();
    setVoiceText('');
    setVoiceMode(false);
    if (!combined) return;
    onSendMessage({
      text: combined,
      via: 'voice-note',
      durationSec: recordedSec,
    });
  };

  const handleSendText = (event?: React.FormEvent) => {
    event?.preventDefault();
    const trimmed = inputText.trim();
    if (!trimmed || disabled) return;
    onSendMessage({
      text: trimmed,
      via: 'text',
    });
    setInputText('');
  };

  const handleKeyDown = (event: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      handleSendText();
    }
  };

  const liveVoicePreview = (voiceText + (interim ? ' ' + interim : '')).trim();

  if (voiceMode) {
    return (
      <div className="flex items-center gap-3 py-2 px-3 rounded-[26px] bg-card border border-ink">
        <button
          type="button"
          onClick={handleCancelVoiceNote}
          aria-label="Cancel voice note"
          className="flex-none w-10 h-10 rounded-full grid place-items-center bg-soft text-mute hover:text-ink border-0 cursor-pointer"
        >
          <Icon name="x" className="w-5 h-5" />
        </button>

        <div className="flex-1 min-w-0 flex items-center gap-3">
          <WaveformBars
            readFrequencyData={readFrequencyData}
            simulateWhenIdle={isRecording}
            barCount={20}
            className="w-24 h-7 flex-none"
          />
          <span className="text-[14px] text-ink truncate">
            {liveVoicePreview || 'Listening…'}
          </span>
          <span className="ml-auto text-[12px] font-semibold text-mute tabular-nums">
            {formatDuration(seconds)}
          </span>
        </div>

        <button
          type="button"
          onClick={handleFinishVoiceNote}
          aria-label="Send voice note"
          className="flex-none w-10 h-10 rounded-full grid place-items-center bg-ink text-bg border-0 cursor-pointer transition-transform duration-150 active:scale-95"
        >
          <Icon name="send" className="w-4 h-4" />
        </button>
      </div>
    );
  }

  return (
    <form
      onSubmit={handleSendText}
      className="flex items-end gap-2 py-1.5 px-2 rounded-[26px] bg-card border border-line focus-within:border-ink transition-colors duration-200"
    >
      <textarea
        rows={1}
        value={inputText}
        onChange={(event) => setInputText(event.target.value)}
        onKeyDown={handleKeyDown}
        placeholder="Message socialSpark…"
        aria-label="Message socialSpark"
        className="flex-1 max-h-[120px] min-h-[40px] py-2 pl-3 pr-1 bg-transparent border-0 resize-none text-ink text-[15px] leading-[1.45] outline-0 placeholder:text-mute [field-sizing:content]"
      />

      <button
        type="button"
        onClick={handleStartVoiceNote}
        aria-label="Transcribe voice note"
        className="flex-none w-10 h-10 rounded-full grid place-items-center bg-transparent text-mute hover:text-ink border-0 cursor-pointer transition-transform duration-150 active:scale-95"
      >
        <Icon name="mic" className="w-5 h-5" />
      </button>

      {inputText.trim() ? (
        <button
          type="submit"
          disabled={disabled}
          aria-label="Send message"
          className="flex-none w-10 h-10 rounded-full grid place-items-center bg-ink text-bg border-0 cursor-pointer transition-transform duration-150 active:scale-95 disabled:opacity-30"
        >
          <Icon name="send" className="w-4 h-4" />
        </button>
      ) : (
        <button
          type="button"
          onClick={onStartVoiceCall}
          aria-label="Start voice call"
          className="flex-none h-10 px-3.5 rounded-full border-0 bg-gold text-[#0a0a0a] font-semibold text-[13px] inline-flex items-center gap-1.5 cursor-pointer transition-transform duration-150 active:scale-95"
        >
          <Icon name="phone" className="w-4 h-4" />
          <span>Call</span>
        </button>
      )}
    </form>
  );
}
