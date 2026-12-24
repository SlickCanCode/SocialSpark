'use client';

import { useEffect, useRef, useState } from 'react';
import { Button } from '@/components/ui/Button';
import { Icon } from '@/components/ui/Icon';
import { Sheet } from '@/components/ui/Sheet';
import { WaveformBars } from '@/components/ui/WaveformBars';
import { useJournalRecording } from '@/hooks/useJournalRecording';
import { transcribeJournalAudio, type NewJournalEntry } from '@/lib/api/journal';
import { formatDuration } from '@/lib/format';

interface ComposerProps {
  onSave: (entry: NewJournalEntry) => Promise<void>;
  onClose: () => void;
  typing?: boolean;
}

export function Composer({ onSave, onClose, typing = false }: ComposerProps) {
  const [typingMode, setTypingMode] = useState(typing);
  const [confirmDiscard, setConfirmDiscard] = useState(false);
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [lastTranscript, setLastTranscript] = useState<Blob | null>(null);
  const [transcribing, setTranscribing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const upload = useRef<AbortController | null>(null);
  const saveInFlight = useRef(false);
  const { recording, status, seconds, error: recordingError, start, stop, discard, readFrequencyData } =
    useJournalRecording((audio) => { void transcribe(audio); });

  useEffect(() => () => upload.current?.abort(), []);

  async function transcribe(audio: Blob) {
    if (upload.current) return;
    const request = new AbortController();
    upload.current = request;
    setError('');
    setTranscribing(true);
    try {
      const text = await transcribeJournalAudio(audio, request.signal);
      if (request.signal.aborted) return;
      setBody((previous) => [previous.trimEnd(), text].filter(Boolean).join('\n\n'));
      setLastTranscript(audio);
    } catch (cause) {
      if (!request.signal.aborted) {
        setError(cause instanceof Error ? cause.message : 'Transcription failed. Try again.');
      }
    } finally {
      upload.current = null;
      if (!request.signal.aborted) setTranscribing(false);
    }
  }

  const hasPendingAudio = Boolean(recording && recording !== lastTranscript);
  const canSave = status === 'idle' && !transcribing && !hasPendingAudio && Boolean(body.trim())
    && body.length <= 30_000 && !saving;

  async function save() {
    if (!canSave || saveInFlight.current) return;
    saveInFlight.current = true;
    setError('');
    setSaving(true);
    try {
      await onSave({ title: title.trim(), body: body.trim(), via: lastTranscript ? 'voice' : 'text' });
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not save your entry. Try again.');
    } finally {
      saveInFlight.current = false;
      setSaving(false);
    }
  }

  function close() {
    if (saveInFlight.current) return;
    if (title.trim() || body.trim() || recording || status !== 'idle') {
      setConfirmDiscard(true);
      return;
    }
    onClose();
  }

  const isRecording = status === 'recording';
  const showEditor = (typingMode || !!lastTranscript) && status === 'idle' && !hasPendingAudio;
  const pendingMessage = isRecording ? 'Recording' :
    status === 'starting' ? 'Waiting for microphone…' :
    status === 'stopping' ? 'Preparing your recording…' : 'Transcribing your recording…';

  return (
    <Sheet onClose={close} tall={showEditor} label="New journal entry">
      <header className="sticky top-0 z-10 flex min-h-16 items-center justify-between gap-3 bg-bg py-2">
        <Button variant="icon" type="button" onClick={close} disabled={saving} aria-label="Close">
          <Icon name="x" className="size-6" />
        </Button>
        <h2 className="font-serif text-xl font-medium">{showEditor ? 'New entry' : 'Record a journal entry'}</h2>
        {showEditor && <Button variant="save" type="button" disabled={!canSave} onClick={save}>{saving ? 'Saving…' : 'Save'}</Button>}
      </header>

      {confirmDiscard && (
        <section aria-label="Discard journal draft" className="my-3 rounded-2xl border border-line bg-soft p-4">
          <p className="font-semibold">Discard this entry?</p>
          <p className="mt-1 text-sm text-mute">Your unsaved text or recording will be lost.</p>
          <div className="mt-3 flex flex-wrap gap-2">
            <Button variant="save" type="button" onClick={() => setConfirmDiscard(false)}>Keep editing</Button>
            <Button variant="text" type="button" onClick={onClose}>Discard entry</Button>
          </div>
        </section>
      )}

      {showEditor ? (
        <>
          {lastTranscript && <p role="status" className="mb-3 text-sm text-mute">Transcript ready. Edit it before saving.</p>}
          <input
            aria-label="Title (optional)"
            className="w-full rounded-lg border border-line bg-card p-3 font-serif text-xl [--editable-font-size:var(--text-xl)] text-ink"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="Title (optional)"
            maxLength={200}
          />
          <textarea
            aria-label="Journal entry body"
            data-sheet-initial-focus={typing || undefined}
            value={body}
            onChange={(event) => setBody(event.target.value)}
            placeholder="What’s on your mind?"
            className="mt-3 block min-h-48 w-full resize-y rounded-lg border border-line bg-card p-3 font-serif text-lg [--editable-font-size:var(--text-lg)] leading-relaxed text-ink"
          />
          {body.length > 30_000 && <p role="alert" className="mt-2 text-sm text-error">Shorten your entry to 30,000 characters before saving.</p>}
        </>
      ) : (
        <div className="grid justify-items-center gap-3 py-5 text-center">
          {(status !== 'idle' || transcribing) && <p role="status" className="text-sm text-mute">{pendingMessage}</p>}
          {isRecording && (
            <>
              <WaveformBars readFrequencyData={readFrequencyData} />
              <p className="text-sm tabular-nums">{formatDuration(seconds)}</p>
              <Button variant="stop" type="button" onClick={stop} aria-label="Stop recording">
                <span className="size-5 rounded bg-current" />
              </Button>
            </>
          )}
          {status === 'idle' && !hasPendingAudio && (
            <>
              <Button variant="mic" type="button" data-sheet-initial-focus onClick={() => { setError(''); void start(); }} aria-label="Start recording">
                <Icon name="mic" className="size-7" />
              </Button>
              <p className="max-w-64 text-sm text-mute">Record up to 5 minutes. Audio is sent to Groq when you stop.</p>
              <Button variant="text" type="button" onClick={() => { setError(''); setTypingMode(true); }}>Type instead</Button>
            </>
          )}
          {hasPendingAudio && !transcribing && recording && (
            <>
              <Button variant="primary" type="button" onClick={() => void transcribe(recording)}>Retry transcription</Button>
              <Button variant="text" type="button" onClick={() => { discard(); setError(''); setTypingMode(true); }}>
                Discard recording and type
              </Button>
            </>
          )}
        </div>
      )}
      {(error || (!showEditor && recordingError)) && <p role="alert" className="mt-3 text-sm text-error">{error || recordingError}</p>}
    </Sheet>
  );
}
