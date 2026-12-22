import type { ReactNode } from 'react';
import type { Idea, IdeaSource } from '@/lib/api/ideas';

const sourceLabels: Record<IdeaSource['kind'], string> = {
  journal: 'Journal',
  brainstorm: 'Brainstorm',
  brand: 'Brand setup',
};

export function IdeaCard({ idea, children }: { idea: Idea; children?: ReactNode }) {
  const sourceKinds = [...new Set(idea.sources.map(source => sourceLabels[source.kind]))];

  return (
    <article className="rounded-[20px] border border-line bg-card p-4 min-[700px]:p-5">
      <h3 className="font-serif text-[24px] font-medium leading-tight text-ink">{idea.title}</h3>
      <p className="mt-2 text-sm leading-relaxed text-mute">{idea.angle}</p>
      {idea.sources.length > 0 && (
        <details className="mt-3 border-t border-line">
          <summary className="min-h-11 cursor-pointer rounded-md py-3 text-sm font-medium text-ink">
            From {sourceKinds.join(' + ')}
          </summary>
          <ul className="space-y-3 pb-3">
            {idea.sources.map(source => (
              <li key={source.id} className="rounded-xl bg-soft p-3 text-sm">
                <p className="font-medium text-ink">{sourceLabels[source.kind]} · {source.title}</p>
                {source.excerpt && <p className="mt-1 leading-relaxed text-mute">{source.excerpt}</p>}
              </li>
            ))}
          </ul>
        </details>
      )}
      {children}
    </article>
  );
}
