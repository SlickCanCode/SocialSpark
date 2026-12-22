'use client';

import { useEffect, useState } from 'react';
import { Shell } from '@/components/shell/Shell';
import { Button } from '@/components/ui/Button';
import { fetchSavedIdeas, type Idea, type IdeaCount } from '@/lib/api/ideas';
import { IdeaCard } from './IdeaCard';
import { IdeaGenerator } from './IdeaGenerator';

export function IdeasLibrary() {
  const [ideas, setIdeas] = useState<Idea[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const [count, setCount] = useState<IdeaCount | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    void fetchSavedIdeas(controller.signal).then(
      result => {
        if (!controller.signal.aborted) {
          setIdeas(current => {
            const loadedIds = new Set(result.map(idea => idea.id));
            return [...(current ?? []).filter(idea => !loadedIds.has(idea.id)), ...result];
          });
        }
      },
      () => {
        if (!controller.signal.aborted) setFailed(true);
      },
    );
    return () => controller.abort();
  }, [attempt]);

  function addSaved(idea: Idea) {
    setIdeas(current => [idea, ...(current ?? []).filter(existing => existing.id !== idea.id)]);
  }

  return (
    <Shell active="Ideas">
      <div className="mx-auto max-w-[680px] pb-8">
        <header className="mb-6">
          <h1 className="font-serif text-[40px] font-medium leading-tight text-ink">Ideas</h1>
          <div className="mt-4 grid gap-2 min-[480px]:grid-cols-2">
            <Button onClick={() => setCount(1)}>Generate an idea</Button>
            <Button variant="outline" onClick={() => setCount(3)}>Generate several</Button>
          </div>
        </header>
        <section aria-labelledby="saved-ideas">
          <h2 id="saved-ideas" className="mb-3 font-serif text-[26px] font-medium text-ink">Saved ideas</h2>
          {failed && (
            <div className="mb-3 rounded-xl border border-line bg-soft p-3">
              <p role="alert" className="text-sm text-ink">Couldn’t load your saved ideas.</p>
              <Button variant="text" onClick={() => { setFailed(false); setAttempt(value => value + 1); }}>
                Retry loading
              </Button>
            </div>
          )}
          {!failed && ideas === null && <p role="status" className="text-sm text-mute">Loading saved ideas…</p>}
          {!failed && ideas?.length === 0 && (
            <p className="rounded-[20px] border border-line bg-card p-5 text-sm text-mute">
              Ideas you save will appear here.
            </p>
          )}
          {ideas && ideas.length > 0 && (
            <ul className="space-y-3">
              {ideas.map(idea => <li key={idea.id}><IdeaCard idea={idea} /></li>)}
            </ul>
          )}
        </section>
      </div>
      {count !== null && (
        <IdeaGenerator initialCount={count} onClose={() => setCount(null)} onSaved={addSaved} />
      )}
    </Shell>
  );
}
