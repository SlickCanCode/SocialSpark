import { setTimeout } from 'node:timers/promises';
import { listMockSavedIdeas, mockIdeasResponse } from './ideas';

interface Entry {
  id: string;
  title: string | null;
  body: string;
  occurredAt: string;
  source: 'TEXT' | 'VOICE';
}

const journalPath = 'brand/journal-entries';
const day = 86_400_000;
const entries: Entry[] = [{
  id: 'sample-entry',
  title: 'A client asked about pricing',
  body: 'A client asked what changed in my pricing. Explaining the work behind the price made the conversation easier.',
  occurredAt: new Date(Date.now() - day).toISOString(),
  source: 'TEXT',
}];

const sampleIdeas = [{
  id: 'sample-idea',
  title: 'What a client’s pricing question taught me',
  body: 'Explain the work behind your price using a moment from a recent conversation.',
  source: { type: 'journal', label: 'A client asked about pricing' },
}];

function json(value: unknown, status = 200) {
  return Response.json(value, { status, headers: { 'Cache-Control': 'no-store' } });
}

async function saveEntry(request: Request, previous?: Entry) {
  const data = await request.json().catch(() => null);
  if (!data || typeof data.body !== 'string' || !data.body.trim() || data.body.length > 30_000
      || typeof data.occurredAt !== 'string' || !Number.isFinite(Date.parse(data.occurredAt))
      || (data.title != null && (typeof data.title !== 'string' || data.title.length > 200))) {
    return json({ message: 'Enter a journal entry with a valid date and up to 30,000 characters.' }, 400);
  }

  const entry: Entry = {
    id: previous?.id ?? crypto.randomUUID(),
    title: data.title ?? null,
    body: data.body,
    occurredAt: data.occurredAt,
    source: data.source === 'VOICE' ? 'VOICE' : previous?.source ?? 'TEXT',
  };
  if (previous) Object.assign(previous, entry);
  else entries.unshift(entry);

  return json(entry, previous ? 200 : 201);
}

export async function mockUiResponse(request: Request, path: string): Promise<Response> {
  if (path === 'brand/ideas' || path.startsWith('brand/ideas/')) {
    const journal = entries[0];
    return mockIdeasResponse(request, path, {
      id: journal.id,
      kind: 'journal',
      title: journal.title?.trim() || 'Untitled journal entry',
      excerpt: journal.body.length > 240 ? journal.body.slice(0, 240).trimEnd() + '…' : journal.body,
    });
  }

  const route = request.method + ' ' + path;
  switch (route) {
    case 'GET brand':
      return json({ name: 'Demo Creator' });
    case 'GET auth/providers':
      return json({ google: false });
    case 'GET auth/csrf':
      return json({ token: 'local-preview' });
    case 'GET dashboard': {
      const savedIdeas = listMockSavedIdeas().map(idea => {
        const source = idea.sources[0];
        return {
          id: idea.id, title: idea.title, body: idea.angle,
          source: { type: source.kind === 'brainstorm' ? 'conversation' : source.kind, label: source.title },
        };
      });
      const recentIdeas = savedIdeas.length > 0 ? savedIdeas : sampleIdeas;
      return json({
        viewedThrough: new Date().toISOString(),
        user: { name: 'Demo Creator' },
        hello: { streak: 2, newIdeas: recentIdeas.length, lastJournalDays: 1 },
        knows: { score: 35, prev: 30 },
        totals: { ideas: recentIdeas.length, journals: entries.length, drafts: 0 },
        week: { ideas: [recentIdeas.length, 0], journals: [entries.length, 0], drafts: [0, 0] },
        ideas: recentIdeas.slice(0, 3),
        approved: [],
      });
    }
    case 'POST dashboard/seen':
      return new Response(null, { status: 204 });
    case 'GET ' + journalPath:
      return json(entries);
    case 'POST ' + journalPath:
      return saveEntry(request);
    case 'POST ' + journalPath + '/transcribe':
      if (!request.headers.get('content-type')?.startsWith('multipart/form-data')) {
        return json({ message: 'Attach a recording to test transcription.' }, 400);
      }
      await setTimeout(450);
      return json({ text: 'This is a sample transcript. Try editing it before saving the test journal entry.' });
  }

  if (request.method === 'PUT' && path.startsWith(journalPath + '/')) {
    const previous = entries.find(entry => entry.id === path.slice(journalPath.length + 1));
    if (previous) return saveEntry(request, previous);
  }

  return json({ message: 'This action is unavailable in UI-only mode. Start dev:full to use the backend.' }, 404);
}
