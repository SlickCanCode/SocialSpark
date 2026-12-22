/*
  Brand profile & onboarding endpoints (/api/v1/brand/*).
  Onboarding strategy (types + pillars) and channels use single atomic PUT
  requests so additions, edits, and removals succeed or roll back together.
*/

import { apiRequest } from '@/lib/http';
import type {
  BrandChannelDto,
  BrandContentTypeDto,
  BrandPillarDto,
  BrandProfile,
  BrandProfilePatch,
  ChannelPlatformEnum,
  OnboardingAnswers,
  StrategyResponseDto,
} from '@/types';

export async function getBrandProfile(): Promise<BrandProfile> {
  return apiRequest<BrandProfile>('/brand');
}

export async function updateBrandProfile(
  patch: BrandProfilePatch
): Promise<BrandProfile> {
  return apiRequest<BrandProfile>('/brand', {
    method: 'PATCH',
    body: patch,
  });
}

export async function listBrandPillars(): Promise<BrandPillarDto[]> {
  return apiRequest<BrandPillarDto[]>('/brand/pillars');
}

export async function listBrandContentTypes(): Promise<BrandContentTypeDto[]> {
  return apiRequest<BrandContentTypeDto[]>('/brand/content-types');
}

export async function listBrandChannels(): Promise<BrandChannelDto[]> {
  return apiRequest<BrandChannelDto[]>('/brand/channels');
}

const PLATFORM_ENUM_MAP: Readonly<Record<string, ChannelPlatformEnum>> = {
  instagram: 'INSTAGRAM',
  tiktok: 'TIKTOK',
  youtube: 'YOUTUBE',
  linkedin: 'LINKEDIN',
  x: 'X',
  facebook: 'FACEBOOK',
  threads: 'THREADS',
  pinterest: 'PINTEREST',
};

function toChannelPlatformEnum(platformLabel: string): ChannelPlatformEnum {
  return PLATFORM_ENUM_MAP[platformLabel.trim().toLowerCase()] ?? 'OTHER';
}

export async function replaceBrandStrategy(
  types: string[],
  pillarsByType: Record<string, string[]>
): Promise<StrategyResponseDto> {
  const contentTypes = types
    .map((rawType) => {
      const name = rawType.trim();
      if (!name) return null;
      const pillars = (pillarsByType[rawType] ?? pillarsByType[name] ?? [])
        .map((p) => p.trim())
        .filter(Boolean);
      return {
        name,
        description: `${name} content`,
        pillars,
      };
    })
    .filter((item): item is NonNullable<typeof item> => item !== null);

  return apiRequest<StrategyResponseDto>('/brand/strategy', {
    method: 'PUT',
    body: { contentTypes },
  });
}

export async function replaceBrandChannels(
  platforms: string[]
): Promise<BrandChannelDto[]> {
  const channels = platforms
    .map((raw) => raw.trim())
    .filter(Boolean)
    .map((label) => {
      const platform = toChannelPlatformEnum(label);
      return {
        platform,
        handle: platform === 'OTHER' ? label : null,
      };
    });

  return apiRequest<BrandChannelDto[]>('/brand/channels', {
    method: 'PUT',
    body: { channels },
  });
}

export async function saveOnboardingStep(
  questionIndex: number,
  answers: OnboardingAnswers
): Promise<void> {
  switch (questionIndex) {
    case 0: {
      const description = answers.what.trim();
      if (!description) return;
      await updateBrandProfile({
        ...(answers.brand.trim() ? { name: answers.brand.trim() } : {}),
        description,
      });
      return;
    }
    case 1: {
      if (answers.niche.length === 0) return;
      await updateBrandProfile({ niches: answers.niche });
      return;
    }
    case 2: {
      const targetAudience = answers.audience.trim();
      if (!targetAudience) return;
      await updateBrandProfile({ targetAudience });
      return;
    }
    case 3: {
      if (answers.types.length === 0) return;
      await replaceBrandStrategy(answers.types, answers.pillars);
      return;
    }
    case 4: {
      const combinedGoals = [
        ...answers.goals,
        ...(answers.goalText.trim() ? [answers.goalText.trim()] : []),
      ];
      if (combinedGoals.length === 0) return;
      await updateBrandProfile({ goals: combinedGoals });
      return;
    }
    case 5: {
      if (answers.platforms.length === 0) return;
      await replaceBrandChannels(answers.platforms);
      return;
    }
  }
}
