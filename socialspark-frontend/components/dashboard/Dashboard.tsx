'use client';

import React, { useEffect, useRef, useState, useSyncExternalStore } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { IdeaGenerator } from '@/components/ideas/IdeaGenerator';
import { Button } from '@/components/ui/Button';
import { Shell } from '@/components/shell/Shell';
import { AvatarPortrait } from '@/components/ui/Avatar';
import { Icon, type IconName } from '@/components/ui/Icon';
import { Toast } from '@/components/ui/Toast';
import { useTimeZone } from '@/hooks/useTimeZone';
import { fetchDashboardData, markDashboardSeen } from '@/lib/api/dashboard';
import { ApiError } from '@/lib/http';
import { APP_ROUTES } from '@/lib/routes';
import type {
  DashboardData,
  IdeaSourceType,
  MetricKey,
  SupportedPlatform,
} from '@/types';

const SOURCE_META: Record<
  IdeaSourceType,
  { icon: IconName; label: string }
> = {
  journal: { icon: 'book', label: 'From your journal' },
  conversation: { icon: 'chat', label: 'From a conversation' },
  brand: { icon: 'spark', label: 'From your brand context' },
};

const PLATFORM_META: Record<
  SupportedPlatform,
  { abbr: string; bgClass: string }
> = {
  Instagram: { abbr: 'IG', bgClass: 'bg-[#d62976]' },
  TikTok: { abbr: 'TT', bgClass: 'bg-[#111111]' },
  X: { abbr: 'X', bgClass: 'bg-[#111111]' },
  LinkedIn: { abbr: 'in', bgClass: 'bg-[#0a66c2]' },
  YouTube: { abbr: 'YT', bgClass: 'bg-[#e0201b]' },
  Facebook: { abbr: 'f', bgClass: 'bg-[#1877f2]' },
};

const METRIC_NAMES: Record<MetricKey, string> = {
  ideas: 'ideas',
  drafts: 'drafts',
  journals: 'journal entries',
};

const METRIC_CARDS: ReadonlyArray<{ label: string; key: MetricKey }> = [
  { label: 'Ideas discovered', key: 'ideas' },
  { label: 'Content drafts', key: 'drafts' },
  { label: 'Journal entries', key: 'journals' },
];

const QUICK_ACTIONS: ReadonlyArray<{
  label: string;
  sub: string;
  href: string;
  icon: IconName;
  ready: boolean;
}> = [
  {
    label: 'Generate an idea',
    sub: 'Coming soon',
    href: '/ideas',
    icon: 'bulb',
    ready: false,
  },
  {
    label: 'Record a journal entry',
    sub: 'Capture a thought while it’s fresh',
    href: APP_ROUTES.journal + '?record=1',
    icon: 'mic',
    ready: true,
  },
];

function Delta({
  current,
  previous,
  unit = '',
}: {
  current: number;
  previous: number;
  unit?: string;
}) {
  const diff = current - previous;
  if (diff === 0) {
    return (
      <span className="text-[13px] font-semibold text-mute">
        • 0{unit} vs last week
      </span>
    );
  }
  const isUp = diff > 0;
  return (
    <span
      className={`text-[13px] font-semibold ${
        isUp ? 'text-up' : 'text-mute'
      }`}
    >
      {isUp ? '▲' : '▼'} {Math.abs(diff)}
      {unit} vs last week
    </span>
  );
}

function formatJournalPrompt(lastJournalDays: number | null): string {
  if (lastJournalDays === null) {
    return 'You haven’t recorded a journal entry yet. Got two minutes?';
  }
  if (lastJournalDays === 0) {
    return 'Your last journal was today. Got two minutes?';
  }
  if (lastJournalDays === 1) {
    return 'Your last journal was yesterday. Got two minutes?';
  }
  return `Your last journal was ${lastJournalDays} days ago. Got two minutes?`;
}

function subscribeNoop(): () => void {
  return () => {};
}

function getGreetingSnapshot(): string {
  const hour = new Date().getHours();
  return hour < 12
    ? 'Good morning'
    : hour < 18
      ? 'Good afternoon'
      : 'Good evening';
}

function getGreetingServerSnapshot(): string {
  return 'Welcome back';
}

export interface DashboardProps {
  preview?: boolean;
}

export function Dashboard({ preview = false }: DashboardProps) {
  const router = useRouter();
  const greeting = useSyncExternalStore(
    subscribeNoop,
    getGreetingSnapshot,
    getGreetingServerSnapshot
  );
  const timeZone = useTimeZone();
  const [data, setData] = useState<DashboardData | null>(null);
  const [loadError, setLoadError] = useState('');
  const [attempt, setAttempt] = useState(0);
  const [toast, setToast] = useState('');
  const [generatingIdea, setGeneratingIdea] = useState(false);
  const seenSentRef = useRef(false);

  useEffect(() => {
    if (!data || seenSentRef.current) return;
    const timer = setTimeout(() => {
      seenSentRef.current = true;
      void markDashboardSeen(data.viewedThrough, timeZone).catch(() => {
        // Acknowledge again on the next dashboard visit if this request fails.
      });
    }, 1000);
    return () => clearTimeout(timer);
  }, [data, timeZone]);

  useEffect(() => {
    let active = true;

    fetchDashboardData(timeZone)
      .then((liveData) => {
        if (active) setData(liveData);
      })
      .catch((error) => {
        if (!active) return;
        if (error instanceof ApiError && error.status === 401) {
          router.replace('/login');
          return;
        }
        setLoadError(
          error instanceof ApiError
            ? error.message
            : 'Could not load your dashboard. Check your connection and try again.'
        );
      });

    return () => {
      active = false;
    };
  }, [timeZone, attempt, router]);

  const handleRetry = () => {
    setLoadError('');
    setAttempt((n) => n + 1);
  };

  const showComingSoon =
    (label: string) => (event: React.MouseEvent<HTMLAnchorElement>) => {
      event.preventDefault();
      setToast(`${label} is coming soon`);
      setTimeout(() => setToast(''), 2200);
    };

  const handleNav =
    (label: string) => (event: React.MouseEvent<HTMLAnchorElement>) => {
      if (!preview) return;
      event.preventDefault();
      setToast(`${label} arrives in the next round`);
      setTimeout(() => setToast(''), 2200);
    };

  if (!data) {
    return (
      <Shell active="Home" onNav={handleNav}>
        <div className="max-w-[900px] mx-auto">
          {loadError ? (
            <section
              role="alert"
              className="rounded-[24px] bg-card border border-line p-8 text-center"
            >
              <h1 className="font-serif font-medium text-[26px] tracking-[-0.02em] leading-[1.15]">
                Couldn’t load your dashboard
              </h1>
              <p className="text-mute text-[14px] mt-2">{loadError}</p>
              <button
                type="button"
                onClick={handleRetry}
                className="mt-5 inline-flex items-center justify-center h-11 px-6 rounded-[14px] bg-ink text-bg font-semibold text-[14px] cursor-pointer border-0"
              >
                Try again
              </button>
            </section>
          ) : (
            <div className="grid gap-3.5 motion-safe:animate-pulse" aria-busy="true" aria-label="Loading dashboard">
              <div className="rounded-[26px] bg-soft h-[230px]" />
              <div className="grid grid-cols-3 gap-2.5">
                <div className="rounded-[20px] bg-soft h-[116px]" />
                <div className="rounded-[20px] bg-soft h-[116px]" />
                <div className="rounded-[20px] bg-soft h-[116px]" />
              </div>
              <div className="rounded-[24px] bg-soft h-[120px]" />
            </div>
          )}
        </div>
        <Toast message={toast} />
      </Shell>
    );
  }

  const { user, hello, knows, totals, week, ideas, approved } = data;

  const increasedKeys = (Object.keys(METRIC_NAMES) as MetricKey[])
    .filter((k) => week[k][0] > week[k][1])
    .map((k) => METRIC_NAMES[k]);

  const whyText = increasedKeys.length
    ? 'More ' +
      (increasedKeys.length > 1
        ? increasedKeys.slice(0, -1).join(', ') +
          ' and ' +
          increasedKeys[increasedKeys.length - 1]
        : increasedKeys[0]) +
      ' than last week.'
    : 'A little more this week will grow it.';

  return (
    <Shell active="Home" onNav={handleNav}>
      <div className="max-w-[900px] mx-auto">
        <section className="flex items-center justify-between gap-4 rounded-[24px] bg-hero-dark p-4 text-white min-[700px]:p-6">
          <div>
            <h1 className="font-serif text-[30px] font-medium leading-tight">{greeting}, {user.name}</h1>
            {hello.newIdeas > 0 && (
              <p className="mt-1 text-sm text-gold">
                {hello.newIdeas === 1 ? '1 new idea' : hello.newIdeas + ' new ideas'} since your last visit
              </p>
            )}
          </div>
          <AvatarPortrait alt="" priority sizeClass="size-14 min-[700px]:size-16" className="shrink-0" />
        </section>

        <div className="grid grid-cols-2 gap-3 mt-3.5">
          {QUICK_ACTIONS.map(({ label, sub, href, icon, ready }, index) => {
            const isPrimary = index === 0;
            if (isPrimary) {
              return (
                <Button
                  key={label}
                  onClick={() => setGeneratingIdea(true)}
                  className="h-auto min-h-20 rounded-[20px] px-3 py-3.5 text-sm"
                >
                  <span className="grid size-9 shrink-0 place-items-center rounded-xl bg-gold text-stage">
                    <Icon name={icon} className="size-6" />
                  </span>
                  {label}
                </Button>
              );
            }
            return (
              <Link
                key={label}
                href={ready ? href : '#'}
                onClick={ready ? handleNav(label) : showComingSoon(label)}
                aria-disabled={!ready || undefined}
                className={`flex flex-col gap-2.5 py-3.5 px-3 min-[700px]:p-[18px] rounded-[20px] border font-semibold text-[14px] leading-[1.25] no-underline ${
                  isPrimary
                    ? 'bg-ink text-bg border-ink'
                    : 'bg-card text-ink border-line'
                }`}
              >
                <span
                  className={`w-9 h-9 rounded-[12px] grid place-items-center ${
                    isPrimary ? 'bg-gold text-stage' : 'bg-soft text-ink'
                  }`}
                >
                  <Icon name={icon} className="w-6 h-6" />
                </span>
                {label}
                <small
                  className={`font-normal text-[13px] ${
                    isPrimary ? 'text-current opacity-70' : 'text-mute'
                  }`}
                >
                  {sub}
                </small>
              </Link>
            );
          })}
        </div>

        <section className="mt-8">
          <div className="flex justify-between items-baseline mb-3.5">
            <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[24px]">
              Fresh ideas for you
            </h2>
            <Link
              href={APP_ROUTES.ideas}
              className="text-[14px] text-mute no-underline hover:text-ink"
            >
              See all
            </Link>
          </div>
          {ideas.length === 0 ? (
            <div className="rounded-[24px] bg-card border border-line p-6 flex flex-col min-[700px]:flex-row items-start min-[700px]:items-center justify-between gap-4">
              <div>
                <h3 className="font-serif font-medium text-[20px] leading-[1.15]">
                  Your first ideas are one story away
                </h3>
                <p className="text-mute text-[14px] mt-1">
                  {formatJournalPrompt(hello.lastJournalDays)}
                </p>
              </div>
            </div>
          ) : (
            <div className="flex gap-3 overflow-x-auto snap-x snap-mandatory -mx-[18px] pt-0.5 px-[18px] pb-2 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden min-[900px]:grid min-[900px]:grid-cols-3 min-[900px]:overflow-visible min-[900px]:m-0 min-[900px]:p-0">
              {ideas.map((idea) => {
                const sourceInfo = SOURCE_META[idea.source.type];
                return (
                  <article
                    key={idea.id}
                    className="group flex-[0_0_84%] min-[900px]:flex-none snap-center flex flex-col gap-2.5 p-[18px] rounded-[24px] bg-card border border-line transition-[transform,box-shadow] duration-250 hover:-translate-y-[3px] hover:shadow-[0_18px_36px_-20px_rgba(0,0,0,0.45)]"
                  >
                    <span className="self-start inline-flex items-center gap-1.5 py-1 px-2.5 rounded-full bg-soft text-[12px] font-medium text-mute">
                      <Icon name={sourceInfo.icon} className="w-3.5 h-3.5" />
                      {sourceInfo.label} · {idea.source.label}
                    </span>
                    <h3 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[22px]">
                      {idea.title}
                    </h3>
                    <p className="text-mute line-clamp-3">{idea.body}</p>
                    <Link
                      href="#"
                      onClick={showComingSoon('Content creation')}
                      className="mt-auto pt-1.5 font-semibold text-[14px] text-ink no-underline"
                    >
                      Make a draft{' '}
                      <span className="inline-block transition-transform duration-200 group-hover:translate-x-1">
                        →
                      </span>
                    </Link>
                  </article>
                );
              })}
            </div>
          )}
        </section>

        <section
          className="flex gap-4 items-center mt-3.5 p-[18px] rounded-[24px] bg-card border border-line"
        >
          <div className="relative w-[84px] h-[84px] flex-none">
            <svg viewBox="0 0 84 84" className="-rotate-90 w-full h-full">
              <circle
                className="fill-none stroke-[7] stroke-soft"
                cx="42"
                cy="42"
                r="34"
              />
              <circle
                className="fill-none stroke-[7] stroke-gold [stroke-linecap:round]"
                cx="42"
                cy="42"
                r="34"
                strokeDasharray={`${knows.score * 2.136} 214`}
              />
            </svg>
            <b className="absolute inset-0 grid place-items-center font-serif font-medium text-[24px]">
              {knows.score}%
            </b>
          </div>
          <div>
            <h3 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[21px] mb-0.5">
              SocialSpark knows you
            </h3>
            <Delta current={knows.score} previous={knows.prev} unit=" pts" />
            <p className="text-mute text-[14px] mt-1">{whyText}</p>
            {hello.streak > 0 && <p className="text-sm text-mute">{hello.streak}-day streak</p>}
          </div>
        </section>

        <div className="grid grid-cols-3 gap-2.5 mt-2.5">
          {METRIC_CARDS.map(({ label, key }) => {
            return (
              <div
                key={key}
                className="py-3.5 px-3 rounded-[20px] bg-card border border-line"
              >
                <b className="block font-serif font-medium text-[34px] leading-none">
                  {totals[key]}
                </b>
                <span className="block text-[13px] mt-2 leading-[1.3]">
                  {label}
                </span>
                <small className="text-mute text-[12px]">
                  {week[key][0]} this week
                </small>
              </div>
            );
          })}
        </div>

        <section className="mt-8">
          <div className="flex justify-between items-baseline mb-3.5">
            <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.1] text-[24px]">
              Recently approved
            </h2>
          </div>
          {approved.length === 0 ? (
            <div className="rounded-[20px] bg-card border border-line p-5 text-[14px] text-mute">
              No approved posts yet. Once you approve a draft, it will show up here.
            </div>
          ) : (
            <div className="grid gap-2.5">
              {approved.map((item) => {
                const platformMeta = PLATFORM_META[item.platform];
                return (
                  <Link
                    key={item.id}
                    href="#"
                    onClick={showComingSoon('Content')}
                    className="flex items-center gap-3.5 p-3.5 rounded-[20px] bg-card border border-line text-ink no-underline transition-[transform,border-color] duration-200 hover:border-ink active:scale-[0.985]"
                  >
                    <span
                      className={`w-10 h-10 rounded-[12px] grid place-items-center text-white text-[13px] font-semibold flex-none ${platformMeta.bgClass}`}
                    >
                      {platformMeta.abbr}
                    </span>
                    <div className="flex-1 min-w-0">
                      <h3 className="font-sans font-semibold text-[15px] leading-[1.3] tracking-normal">
                        {item.title}
                      </h3>
                      <small className="text-mute">
                        Approved {item.when} · {item.platform}
                      </small>
                    </div>
                    <span className="text-up">
                      <Icon name="check" className="w-6 h-6" />
                    </span>
                  </Link>
                );
              })}
            </div>
          )}
        </section>
      </div>
      {generatingIdea && (
        <IdeaGenerator
          initialCount={1}
          onClose={() => setGeneratingIdea(false)}
          onSaved={() => setAttempt(value => value + 1)}
          showLibraryLink
        />
      )}
      <Toast message={toast} />
    </Shell>
  );
}
