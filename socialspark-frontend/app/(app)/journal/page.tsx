import type { Metadata } from 'next';
import { Journal } from '@/components/journal/Journal';

export const metadata: Metadata = {
  title: 'Journal · SocialSpark',
};

export default async function JournalPage({ searchParams }: { searchParams: Promise<{ record?: string | string[] }> }) {
  const { record } = await searchParams;
  return <Journal startRecordingEntry={record === '1'} />;
}
