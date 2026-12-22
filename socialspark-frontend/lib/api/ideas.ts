import { apiRequest } from '@/lib/http';

export interface IdeaSource {
  id: string;
  kind: 'journal' | 'brainstorm' | 'brand';
  title: string;
  excerpt: string;
}

export interface Idea {
  id: string;
  title: string;
  angle: string;
  sources: IdeaSource[];
}

export type IdeaCount = 1 | 3;

const path = '/brand/ideas';

export function fetchSavedIdeas(signal: AbortSignal) {
  return apiRequest<Idea[]>(path + '/library', { signal });
}

export function generateIdeas(count: IdeaCount, signal: AbortSignal, afterId?: string) {
  return apiRequest<Idea[]>(path + '/generate', { method: 'POST', body: { count, afterId }, signal, timeoutMs: 45_000 });
}

export function saveIdea(id: string) {
  return apiRequest<Idea>(path + '/save', { method: 'POST', body: { id } });
}
