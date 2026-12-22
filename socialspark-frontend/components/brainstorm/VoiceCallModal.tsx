'use client';

import React, { useEffect, useState } from 'react';
import { AvatarPortrait } from '@/components/ui/Avatar';
import { Icon } from '@/components/ui/Icon';
import { WaveformBars } from '@/components/ui/WaveformBars';
import { useTypewriter } from '@/hooks/useTypewriter';
import { useVoiceRecorder } from '@/hooks/useVoiceRecorder';
import { brainstormCallPrompts } from '@/lib/mocks/workspace';
import { formatDuration } from '@/lib/format';

export interface VoiceCallModalProps {
  onEndCall: (result: { durationSec: number; transcript: string }) => void;
  onDismiss: () => void;
}

export function VoiceCallModal({
  onEndCall,
  onDismiss,
}: VoiceCallModalProps) {
  const [callSeconds, setCallSeconds] = useState(0);
  const [isMuted, setIsMuted] = useState(false);

  const {
    text,
    interim,
    getInterimSnapshot,
    readFrequencyData,
    start,
    stop,
  } = useVoiceRecorder();

  const promptIndex = Math.min(
    Math.floor(callSeconds / 12),
    brainstormCallPrompts.length - 1
  );
  const currentPrompt = brainstormCallPrompts[promptIndex];
  const { typed, remaining } = useTypewriter(currentPrompt, 100);

  useEffect(() => {
    const startTimer = setTimeout(() => {
      void start();
    }, 150);
    const interval = setInterval(() => {
      setCallSeconds((prev) => prev + 1);
    }, 1000);
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        stop();
        onDismiss();
      }
    };
    document.addEventListener('keydown', handleKeyDown);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    return () => {
      clearTimeout(startTimer);
      clearInterval(interval);
      document.removeEventListener('keydown', handleKeyDown);
      document.body.style.overflow = prevOverflow;
      stop();
    };
  }, [start, stop, onDismiss]);

  const handleToggleMute = () => {
    if (isMuted) {
      setIsMuted(false);
      void start();
    } else {
      setIsMuted(true);
      stop();
    }
  };

  const handleEnd = () => {
    const pending = getInterimSnapshot();
    const fullTranscript = (text + ' ' + pending).trim();
    stop();
    onEndCall({
      durationSec: Math.max(1, callSeconds),
      transcript: fullTranscript,
    });
  };

  const liveTranscript = (text + (interim ? ' ' + interim : '')).trim();

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Voice call with socialSpark"
      className="fixed inset-0 z-50 flex flex-col justify-between bg-stage text-white px-6 pt-[max(24px,env(safe-area-inset-top))] pb-[max(32px,env(safe-area-inset-bottom))] overflow-hidden animate-fade-in before:content-[''] before:absolute before:left-1/2 before:top-1/2 before:w-[min(88vw,460px)] before:aspect-square before:-translate-x-1/2 before:-translate-y-1/2 before:bg-[radial-gradient(closest-side,rgba(246,185,59,0.24),transparent_72%)] before:pointer-events-none"
    >
      <header className="relative z-10 flex items-center justify-between max-w-[520px] w-full mx-auto">
        <div className="flex items-center gap-2 text-[13px] text-[#a8a8b0]">
          <span
            className={`w-2 h-2 rounded-full ${
              isMuted ? 'bg-[#6a6a70]' : 'bg-gold animate-pulse-dot'
            }`}
          />
          <span className="font-medium text-white">socialSpark</span>
          <span>·</span>
          <span className="tabular-nums">{formatDuration(callSeconds)}</span>
        </div>

        <button
          type="button"
          onClick={() => {
            stop();
            onDismiss();
          }}
          aria-label="Close voice call"
          className="w-10 h-10 rounded-full grid place-items-center bg-white/8 text-[#c9c9cf] border-0 cursor-pointer transition-transform duration-150 hover:text-white active:scale-95"
        >
          <Icon name="x" className="w-5 h-5" />
        </button>
      </header>

      <div className="relative z-10 flex flex-col items-center justify-center flex-1 max-w-[420px] w-full mx-auto text-center">
        <div className="relative mb-7 animate-float">
          <div
            aria-hidden="true"
            className={`absolute -inset-3 rounded-full border border-gold/35 ${
              isMuted ? 'opacity-0' : 'animate-pulse-ring'
            }`}
          />
          <AvatarPortrait
            variant="standing"
            alt="socialSpark"
            priority
            sizeClass="w-[136px] h-[136px]"
            className="bg-white/6 border border-white/15"
          />
        </div>

        <p
          aria-live="polite"
          className="font-serif text-[20px] leading-[1.45] text-white"
        >
          <span>{typed}</span>
          <span aria-hidden="true" className="invisible">
            {remaining}
          </span>
        </p>

        {liveTranscript && (
          <p className="mt-4 text-[14px] text-[#9a9aa3] line-clamp-2">
            “{liveTranscript}”
          </p>
        )}
      </div>

      <footer className="relative z-10 flex flex-col items-center gap-6 max-w-[420px] w-full mx-auto">
        <WaveformBars
          readFrequencyData={readFrequencyData}
          simulateWhenIdle={!isMuted}
          className="w-full max-w-[220px] h-9"
        />

        <div className="flex items-center justify-center gap-6">
          <button
            type="button"
            onClick={handleToggleMute}
            aria-label={isMuted ? 'Unmute microphone' : 'Mute microphone'}
            aria-pressed={isMuted}
            className={`w-14 h-14 rounded-full border grid place-items-center cursor-pointer transition-transform duration-150 active:scale-95 ${
              isMuted
                ? 'bg-white text-[#0a0a0a] border-white'
                : 'bg-white/10 text-white border-white/15'
            }`}
          >
            <Icon name={isMuted ? 'micOff' : 'mic'} className="w-6 h-6" />
          </button>

          <button
            type="button"
            onClick={handleEnd}
            aria-label="End call"
            className="w-16 h-16 rounded-full border-0 bg-error text-white grid place-items-center cursor-pointer transition-transform duration-150 active:scale-95"
          >
            <Icon name="phoneOff" className="w-6 h-6" />
          </button>
        </div>
      </footer>
    </div>
  );
}
