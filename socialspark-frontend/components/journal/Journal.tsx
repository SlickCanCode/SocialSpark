'use client';

import React, { useEffect, useState } from 'react';
import { Composer } from '@/components/journal/Composer';
import { Reader } from '@/components/journal/Reader';
import { Shell } from '@/components/shell/Shell';
import { Avatar } from '@/components/ui/Avatar';
import { Button } from '@/components/ui/Button';
import { Icon } from '@/components/ui/Icon';
import { Toast } from '@/components/ui/Toast';
import { formatInTimeZone, useTimeZone } from '@/hooks/useTimeZone';
import { createJournalEntry, listJournalEntries, updateJournalEntry, type JournalEntryDraft, type NewJournalEntry } from '@/lib/api/journal';
import type { JournalEntry } from '@/types';

const STAGGER_DELAY_CLASSES = [
  '[animation-delay:0ms]',
  '[animation-delay:80ms]',
  '[animation-delay:160ms]',
  '[animation-delay:240ms]',
  '[animation-delay:320ms]',
  '[animation-delay:400ms]',
  '[animation-delay:480ms]',
] as const;

function getStaggerClass(index: number): string {
  return (
    STAGGER_DELAY_CLASSES[index] ??
    STAGGER_DELAY_CLASSES[STAGGER_DELAY_CLASSES.length - 1]
  );
}

export interface JournalProps {
  preview?: boolean;
  startRecordingEntry?: boolean;
}

export function Journal({ preview = false, startRecordingEntry = false }: JournalProps) {
  const timeZone = useTimeZone();
  const [list, setList] = useState<JournalEntry[]>([]);
  const [loadState, setLoadState] = useState<'loading' | 'ready' | 'error'>('loading');
  const [loadError, setLoadError] = useState('');
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    listJournalEntries(request.signal).then((entries) => {
      if (request.signal.aborted) return;
      setList((current) => [...current.filter((entry) => !entries.some(({ id }) => id === entry.id)), ...entries]);
      setLoadState('ready');
    }).catch((error) => {
      if (request.signal.aborted) return;
      setLoadError(error instanceof Error ? error.message : 'Could not load your journal.');
      setLoadState('error');
    });
    return () => request.abort();
  }, [attempt]);
  const [openModal, setOpenModal] = useState<string | null>(startRecordingEntry ? 'new' : null);
  const [toast, setToast] = useState('');

  const flash = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(''), 2400);
  };

  const handleNav =
    (label: string) => (event: React.MouseEvent<HTMLAnchorElement>) => {
      if (!preview) return;
      event.preventDefault();
      flash(`${label} arrives in the next round`);
    };

  const handleAdd = async (data: NewJournalEntry) => {
    const saved = await createJournalEntry(data);
    setList((prev) => [saved, ...prev]);
    setOpenModal(null);
    flash('Journal entry saved.');
  };

  const handleUpdate = async (entry: JournalEntry, patch: JournalEntryDraft) => {
    const saved = await updateJournalEntry(entry, patch);
    setList((prev) => prev.map((item) => item.id === saved.id ? saved : item));
    flash('Journal entry updated.');
  };

  const groups: Array<{ monthLabel: string; items: JournalEntry[] }> = [];
  list.forEach((entry) => {
    const monthLabel = formatInTimeZone(
      entry.createdAt,
      { month: 'long', year: 'numeric' },
      timeZone
    );
    const lastGroup = groups[groups.length - 1];
    if (!lastGroup || lastGroup.monthLabel !== monthLabel) {
      groups.push({ monthLabel, items: [entry] });
    } else {
      lastGroup.items.push(entry);
    }
  });

  const activeEntry = list.find((item) => item.id === openModal);

  return (
    <Shell active="Journal" onNav={handleNav}>
      <div className="max-w-[900px] mx-auto">
        <header className="mt-2 mx-0.5 mb-[18px] animate-up">
          <h1 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[36px]">
            Journal
          </h1>
          <p className="text-mute text-[14px] mt-1">
            {loadState === 'ready' && (list.length === 1 ? '1 entry' : list.length + ' entries')}
          </p>
        </header>

        <section
          className={`relative overflow-hidden grid grid-cols-[auto_1fr] min-[700px]:grid-cols-[auto_1fr_auto] gap-y-1.5 gap-x-4 items-center p-5 min-[700px]:py-6 min-[700px]:px-7 rounded-[26px] bg-hero-dark text-white animate-up ${getStaggerClass(1)} before:content-[''] before:absolute before:-left-[15%] before:-top-[70%] before:w-[80%] before:aspect-square before:bg-[radial-gradient(closest-side,rgba(246,185,59,0.3),transparent_70%)]`}
        >
          <Avatar
            variant="zen"
            alt=""
            priority
            className="relative w-[88px] h-[88px] rounded-full object-cover object-[50%_12%] bg-white/7 animate-float"
          />
          <div className="relative">
            <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[24px]">
              Say it out loud
            </h2>
            <p className="text-[#b4b4bc] text-[14px] mt-1">
              Talk for a minute. I’ll write it down for you.
            </p>
          </div>
          <div className="relative col-span-full min-[700px]:col-auto flex items-center gap-[18px] mt-3 min-[700px]:mt-0 flex-wrap">
            <Button
              variant="voice"
              type="button"
              disabled={loadState !== 'ready'}
              onClick={() => setOpenModal('new')}
            >
              <Icon name="mic" className="w-5 h-5" />
              Record a voice note
            </Button>
            <button
              type="button"
              disabled={loadState !== 'ready'}
              onClick={() => setOpenModal('type')}
              className="bg-transparent border-0 text-[#c9c9cf] font-sans text-[14px] cursor-pointer underline underline-offset-4 hover:text-white min-h-[44px]"
            >
              or type instead
            </button>
          </div>
        </section>

        {loadState === 'loading' ? (
          <p role="status" className="text-mute text-sm mt-4">Loading your journal…</p>
        ) : loadState === 'error' ? (
          <div role="alert" className="mt-4 text-sm">
            <p>{loadError}</p>
            <Button variant="primary" type="button" onClick={() => {
              setLoadState('loading');
              setAttempt((value) => value + 1);
            }}>Try again</Button>
          </div>
        ) : groups.length > 0 ? (
          groups.map(({ monthLabel, items }, groupIndex) => (
            <div
              key={monthLabel}
              className={`animate-up ${getStaggerClass(2 + groupIndex)}`}
            >
              <h2 className="font-sans font-semibold text-[13px] tracking-normal text-mute mt-7 mx-1 mb-2.5">
                {monthLabel}
              </h2>
              <div className="bg-card border border-line rounded-[24px] overflow-hidden">
                {items.map((entry, idx) => (
                  <button
                    key={entry.id}
                    type="button"
                    onClick={() => setOpenModal(entry.id)}
                    className={`flex gap-4 items-start w-full text-left py-4 px-[18px] bg-transparent border-0 ${
                      idx === 0 ? '' : 'border-t border-line'
                    } text-ink font-sans cursor-pointer transition-colors duration-200 hover:bg-soft active:bg-soft`}
                  >
                    <span className="flex-none w-10 text-center">
                      <b className="block font-serif font-medium text-[28px] leading-none">
                        {formatInTimeZone(
                          entry.createdAt,
                          { day: 'numeric' },
                          timeZone
                        )}
                      </b>
                      <small className="text-[12px] text-mute">
                        {formatInTimeZone(
                          entry.createdAt,
                          { weekday: 'short' },
                          timeZone
                        )}
                      </small>
                    </span>
                    <span className="flex-1 min-w-0">
                      {entry.title && (
                        <h3 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[19px] mb-[3px]">
                          {entry.title}
                        </h3>
                      )}
                      <p className="text-mute text-[14px] line-clamp-2">
                        {entry.body}
                      </p>
                    </span>
                    {entry.via === 'voice' && (
                      <span className="text-mute mt-1" title="Voice note">
                        <Icon name="mic" className="w-4 h-4" />
                      </span>
                    )}
                  </button>
                ))}
              </div>
            </div>
          ))
        ) : (
          <p className="text-mute text-[14px] mt-4">
            No entries yet. Your first one is a minute away.
          </p>
        )}
      </div>

      {(openModal === 'new' || openModal === 'type') && (
        <Composer
          onSave={handleAdd}
          onClose={() => setOpenModal(null)}
          typing={openModal === 'type'}
        />
      )}

      {activeEntry && (
        <Reader
          key={activeEntry.id}
          entry={activeEntry}
          timeZone={timeZone}
          onClose={() => setOpenModal(null)}
          onSave={(patch) => handleUpdate(activeEntry, patch)}
        />
      )}

      <Toast message={toast} />
    </Shell>
  );
}
