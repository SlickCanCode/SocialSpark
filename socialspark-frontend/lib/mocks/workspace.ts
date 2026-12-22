/*
  Isolated demo fixtures and local stubs for the Brainstorm screen
  that is not yet wired to backend endpoints. Live API modules must never
  import from this file.
*/

import type {
  BrainstormInputMode,
  BrainstormMessage,
  BrainstormSession,
  CapturedIdea,
} from '@/types';

export const brainstormStarters: readonly string[] = [
  'Something my industry gets wrong',
  'A lesson from a client this week',
  'Why I changed how I work',
  'A mistake I made early on',
];

export const brainstormCallPrompts: readonly string[] = [
  'I’m listening. Tell me what’s been on your mind today, even if it feels half-formed.',
  'That’s a strong angle. What happened right before you realised that?',
  'If a friend in your industry asked for your honest advice on this, what would you tell them first?',
  'Got it. I can already see a clear story in this—keep going or tap Capture idea whenever you’re ready.',
];

export const brainstormSessions: BrainstormSession[] = [
  {
    id: 'bs-1',
    title: 'Showing the messy middle',
    updatedAt: '2026-10-12T09:15:00Z',
    messages: [
      {
        id: 'm-1',
        sender: 'ai',
        text: 'Hey Ayo. In your journal on Friday you mentioned people always message you about the messy parts of your process. Want to talk that through and turn it into a concept?',
        createdAt: '2026-10-12T09:12:00Z',
      },
      {
        id: 'm-2',
        sender: 'user',
        text: 'Yes. Founders always wait until a launch looks polished before they post, and by then nobody feels part of the story.',
        createdAt: '2026-10-12T09:13:00Z',
        via: 'voice-note',
        durationSec: 14,
      },
      {
        id: 'm-3',
        sender: 'ai',
        text: '“By then nobody feels part of the story” is a great hook. What’s one unfinished thing on your desk right now that you’d normally hide?',
        createdAt: '2026-10-12T09:13:30Z',
        capturedIdea: {
          id: 'ci-1',
          title: 'Why polished launches fall flat',
          body: 'When you only share the finished result, your audience only sees an announcement. Share the rough draft on your desk so they root for the outcome.',
          pillar: 'Behind the scenes · Process & making-of',
          saved: true,
        },
      },
    ],
  },
  {
    id: 'bs-2',
    title: 'Pricing and the fear of saying a number',
    updatedAt: '2026-10-08T16:40:00Z',
    messages: [
      {
        id: 'm-201',
        sender: 'ai',
        text: 'We talked on a 3-minute voice call about why freelancers undercharge out of fear.',
        createdAt: '2026-10-08T16:37:00Z',
        via: 'call',
        durationSec: 194,
        capturedIdea: {
          id: 'ci-2',
          title: 'Three myths about pricing your work',
          body: 'You said most freelancers undercharge out of fear. Break down the three beliefs behind it and what to do instead.',
          pillar: 'Opinions & takes · Myths busted',
          saved: true,
        },
      },
    ],
  },
];

export interface SendBrainstormInput {
  sessionId: string;
  text: string;
  via: BrainstormInputMode;
  durationSec?: number;
}

const FOLLOW_UP_REPLIES: ReadonlyArray<{
  reply: string;
  ideaTitle: string;
  ideaPillar: string;
}> = [
  {
    reply:
      'There’s a clear angle right there. Most people think they need a textbook answer, but your lived experience is the proof. I’ve shaped this into an idea card below—what’s one specific moment that proved this to you?',
    ideaTitle: 'The honest version nobody posts about',
    ideaPillar: 'Storytelling · Lessons learned',
  },
  {
    reply:
      'That’s worth saying out loud. Your audience struggles with that exact tension every week. I captured the core concept for you—want to push the takeaway one step further?',
    ideaTitle: 'What I stopped doing to stay consistent',
    ideaPillar: 'Opinions & takes · What I believe',
  },
];

export async function sendBrainstormMessage(
  input: SendBrainstormInput,
  turnCount: number
): Promise<{ userMessage: BrainstormMessage; aiMessage: BrainstormMessage }> {
  const now = new Date().toISOString();
  const userMessage: BrainstormMessage = {
    id: 'u-' + Date.now(),
    sender: 'user',
    text: input.text,
    createdAt: now,
    via: input.via,
    durationSec: input.durationSec,
  };

  const template = FOLLOW_UP_REPLIES[turnCount % FOLLOW_UP_REPLIES.length];
  const snippet =
    input.text.length > 140 ? input.text.slice(0, 137) + '…' : input.text;

  const capturedIdea: CapturedIdea = {
    id: 'ci-' + (Date.now() + 1),
    title: template.ideaTitle,
    body: `Built from your thought: “${snippet}” — frame it around the moment your perspective shifted and the one action your audience can take today.`,
    pillar: template.ideaPillar,
    saved: false,
  };

  const aiMessage: BrainstormMessage = {
    id: 'ai-' + (Date.now() + 1),
    sender: 'ai',
    text: template.reply,
    createdAt: new Date(Date.now() + 1000).toISOString(),
    capturedIdea,
  };

  return { userMessage, aiMessage };
}

export async function completeVoiceCallSession(params: {
  durationSec: number;
  transcript: string;
}): Promise<BrainstormMessage> {
  const cleanTranscript = params.transcript.trim();
  const summaryBody = cleanTranscript
    ? `From your voice call: “${cleanTranscript.slice(0, 150)}${cleanTranscript.length > 150 ? '…' : ''}” — turn this spoken reflection into a direct story for your audience.`
    : 'You talked through what your audience really needs to hear this week and why honest, unpolished stories build more trust than perfection.';

  return {
    id: 'call-' + Date.now(),
    sender: 'ai',
    text: cleanTranscript
      ? `Great call. Here’s what we talked through: “${cleanTranscript}” — I’ve distilled the main concept below so you can save it to your ideas.`
      : 'Great call. I pulled out the strongest concept from our conversation so nothing gets lost.',
    createdAt: new Date().toISOString(),
    via: 'call',
    durationSec: Math.max(1, params.durationSec),
    capturedIdea: {
      id: 'ci-call-' + Date.now(),
      title: 'A story worth telling out loud',
      body: summaryBody,
      pillar: 'Storytelling · My journey',
      saved: true,
    },
  };
}

export async function saveCapturedIdea(
  ideaId: string
): Promise<{ id: string; saved: true }> {
  return { id: ideaId, saved: true };
}
