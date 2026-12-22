'use client';

import { useSyncExternalStore } from 'react';

function subscribeNoop(): () => void {
  return () => {};
}

function getTimeZoneSnapshot(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
}

function getTimeZoneServerSnapshot(): string {
  return 'UTC';
}

export function useTimeZone(): string {
  return useSyncExternalStore(
    subscribeNoop,
    getTimeZoneSnapshot,
    getTimeZoneServerSnapshot
  );
}

export function formatInTimeZone(
  iso: string,
  options: Intl.DateTimeFormatOptions,
  timeZone: string
): string {
  return new Date(iso).toLocaleString('en-US', {
    timeZone,
    ...options,
  });
}
