'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { AvatarPortrait } from '@/components/ui/Avatar';
import { Button } from '@/components/ui/Button';
import { Icon } from '@/components/ui/Icon';
import { Sheet } from '@/components/ui/Sheet';
import { generateIdeas, saveIdea, type Idea, type IdeaCount } from '@/lib/api/ideas';
import { ApiError } from '@/lib/http';
import { APP_ROUTES } from '@/lib/routes';
import { IdeaCard } from './IdeaCard';

type SaveState = { status: 'saving' | 'saved' } | { status: 'failed'; message: string; retryable: boolean };

export function IdeaGenerator({
  initialCount, onClose, onSaved, showLibraryLink = false,
}: {
  initialCount: IdeaCount;
  onClose: () => void;
  onSaved?: (idea: Idea) => void;
  showLibraryLink?: boolean;
}) {
  const [request, setRequest] = useState<{ count: IdeaCount; afterId?: string }>({ count: initialCount });
  const [ideas, setIdeas] = useState<Idea[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saves, setSaves] = useState<Record<string, SaveState>>({});

  useEffect(() => {
    const controller = new AbortController();
    // An effect discarded before it starts should not issue a paid request.
    queueMicrotask(() => {
      if (controller.signal.aborted) return;
      void generateIdeas(request.count, controller.signal, request.afterId).then(
        result => {
          if (controller.signal.aborted) return;
          setIdeas(result);
          setLoading(false);
        },
        (failure: unknown) => {
          if (controller.signal.aborted) return;
          setError(failure instanceof ApiError ? failure.message : 'Ideas couldn’t be generated. Try again.');
          setLoading(false);
        },
      );
    });
    return () => controller.abort();
  }, [request]);

  function start(count: IdeaCount, afterId?: string) {
    setLoading(true);
    setError('');
    setRequest({ count, afterId });
  }

  async function save(id: string) {
    setSaves(current => ({ ...current, [id]: { status: 'saving' } }));
    try {
      const savedIdea = await saveIdea(id);
      setSaves(current => ({ ...current, [id]: { status: 'saved' } }));
      onSaved?.(savedIdea);
    } catch (failure) {
      const message = failure instanceof ApiError ? failure.message : 'This idea couldn’t be saved.';
      const retryable = !(failure instanceof ApiError && [404, 409].includes(failure.status));
      setSaves(current => ({ ...current, [id]: { status: 'failed', message, retryable } }));
    }
  }

  const status = loading
    ? request.count === 1 ? 'Finding an idea…' : 'Finding three ideas…'
    : error ? '' : ideas.length === 1 ? '1 idea ready' : '3 ideas ready';

  return (
    <Sheet label="Generate ideas" onClose={onClose} tall>
      <header className="flex items-center justify-between gap-3 border-b border-line py-4">
        <h2 className="font-serif text-[28px] font-medium text-ink">Generate ideas</h2>
        <Button type="button" variant="icon" aria-label="Close ideas" data-sheet-initial-focus onClick={onClose}>
          <Icon name="x" className="size-5" />
        </Button>
      </header>
      <div className="flex min-h-16 items-center gap-3 py-2">
        {loading && (
          <div aria-hidden="true" className="relative shrink-0 p-1">
            <AvatarPortrait alt="" sizeClass="size-9" />
            <span className="absolute inset-0 rounded-full border-2 border-gold border-r-transparent motion-safe:animate-status-spin" />
          </div>
        )}
        <p role="status" className="text-sm text-mute">{status}</p>
      </div>
      {error && (
        <div className="mb-4 rounded-xl border border-line bg-soft p-3">
          <p role="alert" className="text-sm text-ink">{error}</p>
          <Button variant="text" onClick={() => start(request.count, request.afterId)}>Retry generation</Button>
        </div>
      )}
      <ul className="space-y-3">
        {ideas.map(idea => {
          const saveState = saves[idea.id];
          return (
            <li key={idea.id}>
              <IdeaCard idea={idea}>
                {saveState?.status === 'saved' ? (
                  <p role="status" className="flex min-h-11 items-center gap-2 text-sm font-medium text-ink">
                    <Icon name="check" className="size-4" /> Saved to Ideas
                  </p>
                ) : saveState?.status === 'failed' && !saveState.retryable ? null : (
                  <Button variant="save" loading={saveState?.status === 'saving'} onClick={() => void save(idea.id)}>
                    {saveState?.status === 'failed' ? 'Retry save' : 'Save idea'}
                  </Button>
                )}
                {saveState?.status === 'failed' && (
                  <p role="alert" className="mt-2 text-sm text-ink">{saveState.message}</p>
                )}
              </IdeaCard>
            </li>
          );
        })}
      </ul>
      {ideas.length > 0 && (
        <div className="mt-4 flex flex-wrap items-center gap-x-3">
          <Button variant="text" disabled={loading} onClick={() => start(1, ideas[0]?.id)}>Try another</Button>
          <Button variant="text" disabled={loading} onClick={() => start(3)}>Generate several</Button>
          {showLibraryLink && (
            <Link href={APP_ROUTES.ideas} onClick={onClose} className="inline-flex min-h-11 items-center px-2 text-sm font-medium text-ink underline underline-offset-4">
              View saved ideas
            </Link>
          )}
        </div>
      )}
    </Sheet>
  );
}
