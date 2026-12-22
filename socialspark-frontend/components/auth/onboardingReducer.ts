import type { OnboardingAnswers } from '@/types';

export type AvatarPoseTuple = readonly [
  scale: number,
  xPercent: number,
  yPercent: number,
  rotateDeg: number,
];

export interface OnboardingQuestionConfig {
  key: 'what' | 'niche' | 'audience' | 'types' | 'goal' | 'platforms';
  section: 0 | 1;
  inputType?: 'textarea';
  title: string;
  description: string;
  placeholder?: string;
  examples?: readonly string[];
  speech: string;
  pose: AvatarPoseTuple;
}

export const ONBOARDING_SECTIONS = [
  {
    title: 'Brand Foundation',
    intro: 'The basics, so I can write in your voice.',
  },
  {
    title: 'Goals & Content Strategy',
    intro: 'Now let’s decide what you’ll post, and why.',
  },
] as const;

export const CONTENT_TYPES_PILLARS: Readonly<Record<string, readonly string[]>> =
  {
    Educational: ['How-tos & tutorials', 'Myths busted', 'Beginner guides'],
    Storytelling: ['My journey', 'Lessons learned', 'Client stories'],
    'Behind the scenes': [
      'A day in my work',
      'Process & making-of',
      'Wins & fails',
    ],
    'Product & offers': [
      'Product demos',
      'Customer results',
      'Launches & promos',
    ],
    'Opinions & takes': ['Hot takes', 'Industry trends', 'What I believe'],
    Community: ['Q&As', 'Polls & questions', 'Shoutouts'],
  };

export const GOALS_OPTIONS: readonly string[] = [
  'Grow my audience',
  'Get more leads & sales',
  'Build authority',
  'Build a community',
  'Stay consistent',
  'Launch something',
];

export const PLATFORMS_OPTIONS: readonly string[] = [
  'Instagram',
  'TikTok',
  'X',
  'LinkedIn',
  'Facebook',
  'YouTube',
  'Threads',
  'Pinterest',
];

export const NICHES_OPTIONS: readonly string[] = [
  'Fitness & wellness',
  'Personal finance',
  'Tech & AI',
  'Food & hospitality',
  'Fashion & beauty',
  'Education & coaching',
  'Faith & life',
  'Real estate',
];

export const ONBOARDING_QUESTIONS: readonly OnboardingQuestionConfig[] = [
  {
    key: 'what',
    section: 0,
    inputType: 'textarea',
    title: 'What does your brand do?',
    description:
      'A sentence or two is plenty: what you offer and who it helps.',
    placeholder:
      'e.g. I help first-time founders turn messy ideas into clear weekly content.',
    examples: [
      'I help ___ to ___.',
      'We sell ___ for ___.',
      'I teach ___ through ___.',
      'I share my journey as a ___.',
    ],
    speech:
      'Let’s start simple. What do you do, in words you’d use with a friend?',
    pose: [1.45, -3, 6, 0],
  },
  {
    key: 'niche',
    section: 0,
    title: 'What’s your niche or area of expertise?',
    description:
      'Choose all that fit, or add your own. These are the topics you want to be known for.',
    speech:
      'Where do you really shine? Pick every lane you cover, or add your own.',
    pose: [1.35, 6, 5, -3],
  },
  {
    key: 'audience',
    section: 0,
    inputType: 'textarea',
    title: 'Who are you creating for?',
    description:
      'Describe your ideal follower or customer: who they are and what they struggle with.',
    placeholder:
      'e.g. Freelance designers in their first two years who feel stuck chasing clients.',
    examples: [
      'Busy professionals who want ___',
      'Small business owners who ___',
      'Students and early-career people ___',
      'Parents who ___',
    ],
    speech:
      'Who should stop scrolling for you? The clearer the picture, the better your ideas.',
    pose: [1.6, -2, 10, 1],
  },
  {
    key: 'types',
    section: 1,
    title: 'What will you create, and what will you talk about?',
    description:
      'Choose your content types, then pick the pillars under each. Pillars are the themes you’ll return to again and again.',
    speech:
      'Now the fun part. What kinds of content will you make, and what themes will they carry?',
    pose: [1.2, 0, 3, 0],
  },
  {
    key: 'goal',
    section: 1,
    title: 'What do you want your content to achieve?',
    description:
      'Choose all that apply, then add detail in your own words if you like.',
    placeholder:
      'e.g. 5,000 followers and 10 client enquiries a month by June.',
    speech: 'What should all this content actually do for you?',
    pose: [1.4, -6, 6, 3],
  },
  {
    key: 'platforms',
    section: 1,
    title: 'Where do you want to post?',
    description: 'Pick your platforms. You can add any we missed.',
    speech: 'Last one! Where do you want to show up?',
    pose: [1.3, -3, 4, -1],
  },
];

export interface OnboardingState extends OnboardingAnswers {
  activeTopic: string | null;
  justDoneTopic: string | null;
}

export const initialOnboardingState: OnboardingState = {
  brand: '',
  what: '',
  niche: [],
  audience: '',
  types: [],
  pillars: {},
  goals: [],
  goalText: '',
  platforms: [],
  activeTopic: null,
  justDoneTopic: null,
};

export type OnboardingAction =
  | { type: 'SET_BRAND'; brand: string }
  | { type: 'SET_WHAT'; what: string }
  | { type: 'TOGGLE_NICHE'; item: string }
  | { type: 'ADD_NICHE'; item: string }
  | { type: 'SET_AUDIENCE'; audience: string }
  | { type: 'OPEN_TOPIC'; topic: string }
  | { type: 'TOGGLE_PILLAR'; topic: string; pillar: string }
  | { type: 'ADD_PILLAR'; topic: string; pillar: string }
  | { type: 'COMPLETE_TOPIC'; topic: string }
  | { type: 'CANCEL_TOPIC'; topic: string }
  | { type: 'REMOVE_TOPIC'; topic: string }
  | { type: 'TOGGLE_GOAL'; item: string }
  | { type: 'ADD_GOAL'; item: string }
  | { type: 'SET_GOAL_TEXT'; goalText: string }
  | { type: 'TOGGLE_PLATFORM'; item: string }
  | { type: 'ADD_PLATFORM'; item: string };

function toggleInList(list: string[], item: string): string[] {
  return list.includes(item)
    ? list.filter((x) => x !== item)
    : [...list, item];
}

function addUniqueToList(list: string[], item: string): string[] {
  return list.includes(item) ? list : [...list, item];
}

export function onboardingReducer(
  state: OnboardingState,
  action: OnboardingAction
): OnboardingState {
  switch (action.type) {
    case 'SET_BRAND':
      return { ...state, brand: action.brand };
    case 'SET_WHAT':
      return { ...state, what: action.what };
    case 'TOGGLE_NICHE':
      return { ...state, niche: toggleInList(state.niche, action.item) };
    case 'ADD_NICHE':
      return { ...state, niche: addUniqueToList(state.niche, action.item) };
    case 'SET_AUDIENCE':
      return { ...state, audience: action.audience };
    case 'OPEN_TOPIC': {
      const existingPillars = state.pillars[action.topic] ?? [];
      return {
        ...state,
        activeTopic: action.topic,
        justDoneTopic: null,
        pillars: {
          ...state.pillars,
          [action.topic]: existingPillars,
        },
      };
    }
    case 'TOGGLE_PILLAR': {
      const current = state.pillars[action.topic] ?? [];
      return {
        ...state,
        pillars: {
          ...state.pillars,
          [action.topic]: toggleInList(current, action.pillar),
        },
      };
    }
    case 'ADD_PILLAR': {
      const current = state.pillars[action.topic] ?? [];
      return {
        ...state,
        pillars: {
          ...state.pillars,
          [action.topic]: addUniqueToList(current, action.pillar),
        },
      };
    }
    case 'COMPLETE_TOPIC': {
      const nextTypes = addUniqueToList(state.types, action.topic);
      return {
        ...state,
        types: nextTypes,
        activeTopic: null,
        justDoneTopic: action.topic,
      };
    }
    case 'CANCEL_TOPIC': {
      const nextTypes = state.types.filter((t) => t !== action.topic);
      return {
        ...state,
        types: nextTypes,
        activeTopic: null,
        justDoneTopic: null,
      };
    }
    case 'REMOVE_TOPIC': {
      return {
        ...state,
        types: state.types.filter((t) => t !== action.topic),
        justDoneTopic: null,
      };
    }
    case 'TOGGLE_GOAL':
      return { ...state, goals: toggleInList(state.goals, action.item) };
    case 'ADD_GOAL':
      return { ...state, goals: addUniqueToList(state.goals, action.item) };
    case 'SET_GOAL_TEXT':
      return { ...state, goalText: action.goalText };
    case 'TOGGLE_PLATFORM':
      return {
        ...state,
        platforms: toggleInList(state.platforms, action.item),
      };
    case 'ADD_PLATFORM':
      return {
        ...state,
        platforms: addUniqueToList(state.platforms, action.item),
      };
  }
}

export function isQuestionAnswered(
  state: OnboardingState,
  questionIndex: number
): boolean {
  switch (questionIndex) {
    case 0:
      return state.what.trim().length > 0;
    case 1:
      return state.niche.length > 0;
    case 2:
      return state.audience.trim().length > 0;
    case 3:
      return state.types.length > 0 && state.activeTopic === null;
    case 4:
      return state.goals.length > 0 || state.goalText.trim().length > 0;
    case 5:
      return state.platforms.length > 0;
    default:
      return false;
  }
}
