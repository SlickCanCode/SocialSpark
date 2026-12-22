'use client';

import React from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { Avatar } from '@/components/ui/Avatar';
import { useReducedMotion } from '@/hooks/useReducedMotion';
import { useTypewriter } from '@/hooks/useTypewriter';

export type StagePoseKey =
  | 'login'
  | 'signup'
  | 'q0'
  | 'q1'
  | 'q2'
  | 'q3'
  | 'q4'
  | 'q5'
  | 'done';

const POSE_CLASSES: Record<StagePoseKey, string> = {
  login:
    '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(0%,0%)_rotate(0deg)_scale(1)]',
  done: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(0%,0%)_rotate(0deg)_scale(1)]',
  signup:
    '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(3%,3%)_rotate(-2deg)_scale(1.1)]',
  q0: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(-3%,6%)_rotate(0deg)_scale(1.45)]',
  q1: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(6%,5%)_rotate(-3deg)_scale(1.35)]',
  q2: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(-2%,10%)_rotate(1deg)_scale(1.6)]',
  q3: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(0%,3%)_rotate(0deg)_scale(1.2)]',
  q4: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(-6%,6%)_rotate(3deg)_scale(1.4)]',
  q5: '[transform:translateX(-50%)] min-[861px]:[transform:translateX(-50%)_translate(-3%,4%)_rotate(-1deg)_scale(1.3)]',
};

const SPARK_BURST_CLASSES: readonly string[] = [
  '[--x:195px] [--y:-42px] text-[18px] [animation-delay:0ms]',
  '[--x:162px] [--y:48px] text-[14px] [animation-delay:40ms]',
  '[--x:110px] [--y:128px] text-[22px] [animation-delay:90ms]',
  '[--x:24px] [--y:165px] text-[16px] [animation-delay:20ms]',
  '[--x:-68px] [--y:140px] text-[20px] [animation-delay:120ms]',
  '[--x:-155px] [--y:82px] text-[13px] [animation-delay:60ms]',
  '[--x:-210px] [--y:-12px] text-[19px] [animation-delay:150ms]',
  '[--x:-190px] [--y:-108px] text-[15px] [animation-delay:30ms]',
  '[--x:-135px] [--y:-185px] text-[23px] [animation-delay:180ms]',
  '[--x:-45px] [--y:-225px] text-[17px] [animation-delay:70ms]',
  '[--x:48px] [--y:-218px] text-[12px] [animation-delay:210ms]',
  '[--x:138px] [--y:-172px] text-[21px] [animation-delay:110ms]',
  '[--x:185px] [--y:-115px] text-[15px] [animation-delay:140ms]',
  '[--x:92px] [--y:-195px] text-[18px] [animation-delay:230ms]',
];

export interface AuthStageProps {
  speech: string;
  speechDelay?: number;
  poseKey: StagePoseKey;
  showBurst?: boolean;
}

export function AuthStage({
  speech,
  speechDelay = 0,
  poseKey,
  showBurst = false,
}: AuthStageProps) {
  const { typed, remaining } = useTypewriter(speech, speechDelay);
  const reducedMotion = useReducedMotion();

  return (
    <aside className="relative bg-stage overflow-hidden text-white before:content-[''] before:absolute before:left-1/2 before:-bottom-[18%] before:w-[110%] before:aspect-square before:-translate-x-1/2 before:bg-[radial-gradient(closest-side,rgba(246,185,59,0.3),rgba(246,185,59,0.06)_55%,transparent_72%)] before:animate-glow">
      <Link href="/" aria-label="SocialSpark home">
        <Image
          src="/assets/logo.svg"
          alt="SocialSpark"
          width={40}
          height={40}
          className="absolute top-4 left-4 w-[34px] h-[34px] min-[861px]:top-[26px] min-[861px]:left-[28px] min-[861px]:w-10 min-[861px]:h-10 rounded-[11px] shadow-[0_0_0_1px_rgba(255,255,255,0.2)] z-10"
        />
      </Link>

      <div
        aria-live="polite"
        className="absolute z-10 left-4 right-auto m-0 top-16 w-[57%] text-[16px] py-3 px-4 min-[861px]:top-[6%] min-[861px]:left-0 min-[861px]:right-0 min-[861px]:mx-auto min-[861px]:w-[min(82%,380px)] min-[861px]:text-[19px] min-[861px]:py-4 min-[861px]:px-5 bg-white text-[#0a0a0a] rounded-[22px] font-serif font-normal leading-[1.3] shadow-[0_20px_50px_-20px_rgba(246,185,59,0.45)] transition-[opacity,transform] duration-500 ease-spring after:content-[''] after:absolute after:w-4 after:h-4 after:bg-white after:rounded-[3px] after:right-[-6px] after:top-1/2 after:-translate-y-1/2 after:rotate-45 min-[861px]:after:right-auto min-[861px]:after:top-auto min-[861px]:after:left-1/2 min-[861px]:after:-bottom-[7px] min-[861px]:after:-translate-x-1/2 min-[861px]:after:translate-y-0"
      >
        <span>{typed}</span>
        <span aria-hidden="true" className="invisible">
          {remaining}
        </span>
      </div>

      <div className="absolute left-auto right-0 w-[46%] h-[350px] -bottom-[150px] min-[861px]:left-0 min-[861px]:right-0 min-[861px]:w-auto min-[861px]:bottom-0 min-[861px]:h-[78%] animate-stage-rise">
        <div className="absolute inset-0 animate-float">
          <Avatar
            variant="onboarding"
            alt="Your SocialSpark assistant"
            priority
            className={`absolute left-1/2 bottom-0 h-full w-auto max-w-none origin-[50%_14%] transition-transform duration-[1100ms] ease-entrance drop-shadow-[0_30px_40px_rgba(0,0,0,0.5)] ${POSE_CLASSES[poseKey]}`}
          />
        </div>
      </div>

      {showBurst &&
        !reducedMotion &&
        SPARK_BURST_CLASSES.map((cls, index) => (
          <span
            key={index}
            aria-hidden="true"
            className={`absolute left-1/2 top-[52%] text-gold pointer-events-none opacity-0 z-20 animate-burst ${cls}`}
          >
            ✦
          </span>
        ))}
    </aside>
  );
}
