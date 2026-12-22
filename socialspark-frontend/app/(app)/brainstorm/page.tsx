import type { Metadata } from 'next';
import { Brainstorm } from '@/components/brainstorm/Brainstorm';

export const metadata: Metadata = {
  title: 'Brainstorm · SocialSpark',
};

export default function BrainstormPage() {
  return <Brainstorm />;
}
