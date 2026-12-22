/*
  Single route registry for SocialSpark.
  Tracks which app routes actually exist so navigation and quick actions never
  send users to dead 404 pages while upcoming sections are still being built.
*/

import type { IconName } from '@/components/ui/Icon';

export const APP_ROUTES = {
  landing: '/',
  login: '/login',
  signup: '/signup',
  authCallback: '/auth/callback',
  dashboard: '/dashboard',
  ideas: '/ideas',
  journal: '/journal',
  brainstorm: '/brainstorm',
} as const;

export type NavTab = 'Home' | 'Ideas' | 'Journal' | 'Brainstorm' | 'Create';

export interface NavItemConfig {
  label: NavTab;
  href: string;
  icon: IconName;
  ready: boolean;
}

export const NAV_ITEMS: readonly NavItemConfig[] = [
  { label: 'Home', href: APP_ROUTES.dashboard, icon: 'home', ready: true },
  { label: 'Ideas', href: APP_ROUTES.ideas, icon: 'bulb', ready: true },
  { label: 'Journal', href: APP_ROUTES.journal, icon: 'book', ready: true },
  {
    label: 'Brainstorm',
    href: APP_ROUTES.brainstorm,
    icon: 'chat',
    ready: true,
  },
  { label: 'Create', href: '/content', icon: 'spark', ready: false },
];
