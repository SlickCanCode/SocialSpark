export type IdeaSourceType = 'journal' | 'conversation' | 'brand';

export interface ContentIdea {
  id: string;
  title: string;
  body: string;
  source: {
    type: IdeaSourceType;
    label: string;
  };
}

export type EntryVia = 'voice' | 'text';

export interface JournalEntry {
  id: string;
  title?: string;
  body: string;
  via?: EntryVia;
  createdAt: string;
}

export type SupportedPlatform =
  | 'Instagram'
  | 'TikTok'
  | 'X'
  | 'LinkedIn'
  | 'YouTube'
  | 'Facebook';

export interface ApprovedContent {
  id: string;
  title: string;
  platform: SupportedPlatform;
  when: string;
}

export type MetricKey = 'ideas' | 'drafts' | 'journals';

export interface Metrics {
  totals: Record<MetricKey, number>;
  week: Record<MetricKey, [number, number]>;
  knows: {
    score: number;
    prev: number;
  };
}

export interface OnboardingAnswers {
  brand: string;
  what: string;
  niche: string[];
  audience: string;
  types: string[];
  pillars: Record<string, string[]>;
  goals: string[];
  goalText: string;
  platforms: string[];
}

export type BrainstormInputMode = 'text' | 'voice-note' | 'call';

export interface CapturedIdea {
  id: string;
  title: string;
  body: string;
  pillar: string;
  saved: boolean;
}

export interface BrainstormMessage {
  id: string;
  sender: 'ai' | 'user';
  text: string;
  createdAt: string;
  via?: BrainstormInputMode;
  durationSec?: number;
  capturedIdea?: CapturedIdea;
}

export interface BrainstormSession {
  id: string;
  title: string;
  updatedAt: string;
  messages: BrainstormMessage[];
}

/* ---------- Backend DTO Types ---------- */

export interface AuthAccountMetadata {
  brandId?: string;
  email?: string;
  accessExpiresAt?: string;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface BrandProfilePatch {
  name?: string;
  description?: string;
  website?: string;
  targetAudience?: string;
  niches?: string[];
  goals?: string[];
  challenges?: string[];
}

export interface BrandProfile extends BrandProfilePatch {
  id?: string;
}

export interface BrandPillarDto {
  id: string;
  name: string;
  description?: string;
  contentTypeId?: string | null;
}

export interface BrandContentTypeDto {
  id: string;
  name: string;
  description?: string;
  pillarIds?: string[];
}

export type ChannelPlatformEnum =
  | 'INSTAGRAM'
  | 'TIKTOK'
  | 'YOUTUBE'
  | 'LINKEDIN'
  | 'X'
  | 'FACEBOOK'
  | 'THREADS'
  | 'PINTEREST'
  | 'OTHER';

export interface BrandChannelDto {
  id?: string;
  platform: ChannelPlatformEnum;
  handle?: string | null;
}

export interface StrategyResponseDto {
  contentTypes: BrandContentTypeDto[];
  pillars: BrandPillarDto[];
}

export interface DashboardData {
  viewedThrough: string;
  user: {
    name: string;
  };
  hello: {
    streak: number;
    newIdeas: number;
    lastJournalDays: number | null;
  };
  knows: {
    score: number;
    prev: number;
  };
  totals: Record<MetricKey, number>;
  week: Record<MetricKey, [number, number]>;
  ideas: ContentIdea[];
  approved: ApprovedContent[];
}
