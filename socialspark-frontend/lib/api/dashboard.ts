/*
  Dashboard API client (GET /api/v1/dashboard) and response normalization.
*/

import { apiRequest } from '@/lib/http';
import type {
  DashboardData,
  IdeaSourceType,
  SupportedPlatform,
} from '@/types';

interface RawDashboardResponse {
  viewedThrough: string;
  user?: { name?: string };
  hello?: {
    streak?: number;
    newIdeas?: number;
    lastJournalDays?: number | null;
  };
  knows?: { score?: number; prev?: number };
  totals?: { ideas?: number; drafts?: number; journals?: number };
  week?: {
    ideas?: number[];
    drafts?: number[];
    journals?: number[];
  };
  ideas?: Array<{
    id: string;
    title: string;
    body: string;
    source?: { type?: string; label?: string };
  }>;
  approved?: Array<{
    id: string;
    title: string;
    platform?: string;
    when?: string;
  }>;
}

function normalizeIdeaSourceType(raw?: string): IdeaSourceType {
  const lower = (raw || '').toLowerCase();
  if (lower === 'journal') return 'journal';
  if (lower === 'conversation' || lower === 'brainstorm') return 'conversation';
  return 'brand';
}

const DISPLAY_PLATFORM_MAP: Readonly<Record<string, SupportedPlatform>> = {
  instagram: 'Instagram',
  tiktok: 'TikTok',
  x: 'X',
  linkedin: 'LinkedIn',
  youtube: 'YouTube',
  facebook: 'Facebook',
};

function normalizeSupportedPlatform(raw?: string): SupportedPlatform {
  return (
    DISPLAY_PLATFORM_MAP[(raw || '').trim().toLowerCase()] ?? 'Instagram'
  );
}

function formatApprovedWhen(rawWhen?: string, timeZone = 'UTC'): string {
  if (!rawWhen) return 'Recently';
  const parsed = new Date(rawWhen);
  if (Number.isNaN(parsed.getTime())) {
    return rawWhen;
  }
  const now = new Date();
  const diffDays = Math.floor(
    (now.getTime() - parsed.getTime()) / 86_400_000
  );
  if (diffDays <= 0) return 'Today';
  if (diffDays === 1) return 'Yesterday';
  return parsed.toLocaleString('en-US', {
    timeZone,
    month: 'short',
    day: 'numeric',
  });
}

function toWeekTuple(arr?: number[]): [number, number] {
  return [Number(arr?.[0] ?? 0), Number(arr?.[1] ?? 0)];
}

export async function fetchDashboardData(
  timeZone?: string
): Promise<DashboardData> {
  const query = timeZone
    ? `?timeZone=${encodeURIComponent(timeZone)}`
    : '';
  const raw = await apiRequest<RawDashboardResponse>(`/dashboard${query}`);

  return {
    viewedThrough: raw.viewedThrough,
    user: {
      name: raw.user?.name || 'there',
    },
    hello: {
      streak: Number(raw.hello?.streak ?? 0),
      newIdeas: Number(raw.hello?.newIdeas ?? 0),
      lastJournalDays:
        raw.hello?.lastJournalDays === null ||
        raw.hello?.lastJournalDays === undefined
          ? null
          : Number(raw.hello.lastJournalDays),
    },
    knows: {
      score: Number(raw.knows?.score ?? 0),
      prev: Number(raw.knows?.prev ?? 0),
    },
    totals: {
      ideas: Number(raw.totals?.ideas ?? 0),
      drafts: Number(raw.totals?.drafts ?? 0),
      journals: Number(raw.totals?.journals ?? 0),
    },
    week: {
      ideas: toWeekTuple(raw.week?.ideas),
      drafts: toWeekTuple(raw.week?.drafts),
      journals: toWeekTuple(raw.week?.journals),
    },
    ideas: (raw.ideas ?? []).map((item) => ({
      id: String(item.id),
      title: item.title,
      body: item.body,
      source: {
        type: normalizeIdeaSourceType(item.source?.type),
        label: item.source?.label || 'Your brand context',
      },
    })),
    approved: (raw.approved ?? []).map((item) => ({
      id: String(item.id),
      title: item.title,
      platform: normalizeSupportedPlatform(item.platform),
      when: formatApprovedWhen(item.when, timeZone),
    })),
  };
}

export async function markDashboardSeen(viewedThrough: string, timeZone: string): Promise<void> {
  const query = new URLSearchParams({ timeZone, viewedThrough });
  await apiRequest<void>(`/dashboard/seen?${query}`, {
    method: 'POST',
  });
}
