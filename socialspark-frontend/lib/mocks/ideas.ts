import { setTimeout } from 'node:timers/promises';
import type { Idea, IdeaSource } from '@/lib/api/ideas';

const generated = new Map<string, Idea>();
const saved = new Map<string, Idea>();

const brainstorm: IdeaSource = {
  id: 'demo-brainstorm',
  kind: 'brainstorm',
  title: 'How to show the work behind the work',
  excerpt: 'The small decisions that go into a project explain its value better than the final screenshot alone.',
};

const brand: IdeaSource = {
  id: 'demo-brand',
  kind: 'brand',
  title: 'Demo Creator’s brand setup',
  excerpt: 'I share practical lessons from working with clients and building a creative business in public.',
};

function json(value: unknown, status = 200) {
  return Response.json(value, { status, headers: { 'Cache-Control': 'no-store' } });
}

export function listMockSavedIdeas() {
  return [...saved.values()].reverse();
}

export async function mockIdeasResponse(request: Request, path: string, journal: IdeaSource) {
  if (request.method === 'GET' && path === 'brand/ideas/library') {
    return json(listMockSavedIdeas());
  }

  if (request.method === 'POST' && path === 'brand/ideas/generate') {
    const body = await request.json().catch(() => null);
    if (body?.count !== 1 && body?.count !== 3) {
      return json({ message: 'Choose one idea or three ideas.' }, 400);
    }

    const samples = [
      {
        title: 'One thing I’d explain sooner to a client',
        angle: 'Pick a moment from the journal entry and show how a clearer explanation could help another creator in the same situation.',
        sources: [journal],
      },
      {
        title: 'The advice I needed for my first client project',
        angle: 'Share one lesson from building a creative business and explain how a first-time freelancer could apply it this week.',
        sources: [brand],
      },
      {
        title: 'The decision you can’t see in the finished work',
        angle: 'Connect a real client moment to the invisible decisions behind a project. Help readers recognize one part of their process worth sharing.',
        sources: [journal, brainstorm],
      },
    ];
    const previous = typeof body.afterId === 'string' ? generated.get(body.afterId) : undefined;
    const previousIndex = samples.findIndex(sample => sample.title === previous?.title);
    const selected = body.count === 3 ? samples : [samples[(previousIndex + 1) % samples.length]];

    await setTimeout(650);
    const ideas = selected.map(sample => ({ ...sample, id: crypto.randomUUID() }));
    for (const idea of ideas) generated.set(idea.id, idea);
    return json(ideas);
  }

  if (request.method === 'POST' && path === 'brand/ideas/save') {
    const body = await request.json().catch(() => null);
    const idea = typeof body?.id === 'string' ? generated.get(body.id) : undefined;
    if (!idea) return json({ message: 'That suggestion expired. Generate another idea to save it.' }, 404);
    const alreadySaved = saved.has(idea.id);
    saved.set(idea.id, idea);
    return json(idea, alreadySaved ? 200 : 201);
  }

  return json({ message: 'This Ideas action is unavailable.' }, 404);
}
