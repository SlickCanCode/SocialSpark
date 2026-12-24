'use client';

import React, { useState } from 'react';
import { Button } from '@/components/ui/Button';
import { Icon } from '@/components/ui/Icon';
import { Sheet } from '@/components/ui/Sheet';
import { formatInTimeZone } from '@/hooks/useTimeZone';
import type { JournalEntryDraft } from '@/lib/api/journal';
import type { JournalEntry } from '@/types';

export interface ReaderProps {
  entry: JournalEntry;
  timeZone: string;
  onClose: () => void;
  onSave: (patch: JournalEntryDraft) => Promise<void>;
}

export function Reader({
  entry,
  timeZone,
  onClose,
  onSave,
}: ReaderProps) {
  const [editing, setEditing] = useState(false);
  const [title, setTitle] = useState(entry.title || '');
  const [body, setBody] = useState(entry.body);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const close = () => { if (!saving) onClose(); };

  const handleCancel = () => {
    setError('');
    setEditing(false);
    setTitle(entry.title || '');
    setBody(entry.body);
  };

  return (
    <Sheet onClose={close} tall={editing} label="Journal entry">
      <div className="flex justify-between items-center gap-3 mb-[18px]">
        <Button
          variant="icon"
          type="button"
          onClick={close}
          aria-label="Close"
        >
          <Icon name="x" className="w-6 h-6" />
        </Button>
        {editing ? (
          <span className="flex items-center gap-3.5">
            <button
              type="button"
              disabled={saving}
              onClick={handleCancel}
              className="bg-transparent border-0 text-mute font-sans cursor-pointer hover:text-ink"
            >
              Cancel
            </button>
            <Button
              variant="save"
              type="button"
              disabled={saving || !body.trim()}
              onClick={async () => {
                setError('');
                setSaving(true);
                try {
                  await onSave({ title: title.trim(), body: body.trim() });
                  setEditing(false);
                } catch (cause) {
                  setError(cause instanceof Error ? cause.message : 'Could not save changes. Try again.');
                } finally {
                  setSaving(false);
                }
              }}
            >
              {saving ? 'Saving…' : 'Save'}
            </Button>
          </span>
        ) : (
          <Button
            variant="icon"
            type="button"
            onClick={() => setEditing(true)}
            aria-label="Edit entry"
          >
            <Icon name="pen" className="w-6 h-6" />
          </Button>
        )}
      </div>

      {error && <p role="alert" className="text-error text-sm">{error}</p>}
      <p className="text-mute text-[13px]">
        {formatInTimeZone(
          entry.createdAt,
          { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' },
          timeZone
        )}{' '}
        ·{' '}
        {formatInTimeZone(
          entry.createdAt,
          { hour: 'numeric', minute: '2-digit' },
          timeZone
        )}
        {entry.via === 'voice' ? ' · Voice note' : ''}
      </p>

      {editing ? (
        <>
          <input
            aria-label="Title (optional)"
            className="w-full font-serif font-medium text-[26px] [--editable-font-size:26px] leading-[1.2] tracking-[-0.02em] bg-transparent border-0 border-b border-line pt-1.5 pb-3 mt-2 text-ink outline-0 placeholder:text-mute"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="Title (optional)"
            maxLength={200}
          />
          <textarea
            aria-label="Journal entry body"
            className="block w-full min-h-[220px] mt-4 font-serif font-normal text-[18px] [--editable-font-size:18px] leading-[1.7] bg-transparent border-0 resize-none text-ink outline-0 placeholder:text-mute [field-sizing:content]"
            maxLength={30000}
            value={body}
            onChange={(event) => setBody(event.target.value)}
          />
        </>
      ) : (
        <>
          {entry.title && (
            <h1 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[34px] mt-2.5 mb-[18px]">
              {entry.title}
            </h1>
          )}
          {entry.body.split(/\n\n+/).map((paragraph, idx) => (
            <p
              key={idx}
              className="font-serif font-normal text-[18px] leading-[1.75] my-3.5 max-w-[62ch]"
            >
              {paragraph}
            </p>
          ))}
          <p className="text-mute text-[13px]">
            {entry.body.trim().split(/\s+/).length} words
          </p>
        </>
      )}
    </Sheet>
  );
}
