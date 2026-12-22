import { apiRequest } from '@/lib/http';
import type { EntryVia, JournalEntry } from '@/types';

export interface JournalEntryDraft {
  title: string;
  body: string;
}

export interface NewJournalEntry extends JournalEntryDraft {
  via: EntryVia;
}

interface JournalEntryDto {
  id: string;
  title: string | null;
  body: string;
  occurredAt: string;
  source: 'TEXT' | 'VOICE';
}

const path = '/brand/journal-entries';

function toJournalEntry(entry: JournalEntryDto): JournalEntry {
  return {
    id: entry.id,
    title: entry.title || undefined,
    body: entry.body,
    createdAt: entry.occurredAt,
    via: entry.source === 'VOICE' ? 'voice' : 'text',
  };
}

export async function listJournalEntries(signal: AbortSignal) {
  return (await apiRequest<JournalEntryDto[]>(path, { signal })).map(toJournalEntry);
}

export async function createJournalEntry({ title, body, via }: NewJournalEntry) {
  return toJournalEntry(await apiRequest<JournalEntryDto>(path, {
    method: 'POST',
    body: { title: title || null, body, occurredAt: new Date().toISOString(), source: via.toUpperCase() },
  }));
}

export async function updateJournalEntry(entry: JournalEntry, { title, body }: JournalEntryDraft) {
  return toJournalEntry(await apiRequest<JournalEntryDto>(path + '/' + entry.id, {
    method: 'PUT',
    body: { title: title || null, body, occurredAt: entry.createdAt },
  }));
}

export async function transcribeJournalAudio(audio: Blob, signal: AbortSignal) {
  const form = new FormData();
  form.append('audio', audio, audio.type.startsWith('audio/mp4') ? 'journal.m4a' : 'journal.webm');
  const result = await apiRequest<{ text: string }>(path + '/transcribe', {
    method: 'POST',
    body: form,
    signal,
    timeoutMs: 45_000,
  });
  return result.text;
}
