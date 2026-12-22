'use client';

import React, { useEffect, useRef, useState } from 'react';
import { Avatar } from '@/components/ui/Avatar';

const DIAGRAM_PATHS: ReadonlyArray<{ d: string; delayClass: string }> = [
  { d: 'M500 120V204', delayClass: '[animation-delay:0s]' },
  { d: 'M290 248H330V176H500', delayClass: '[animation-delay:0.55s]' },
  { d: 'M290 385H330V248', delayClass: '[animation-delay:1.1s]' },
  { d: 'M710 248H670V176H500', delayClass: '[animation-delay:1.65s]' },
  { d: 'M710 385H670V248', delayClass: '[animation-delay:2.2s]' },
];

interface PlatformCardItem {
  title: string;
  description: string;
  desktopPosClass: string;
  mobileLayoutClass: string;
  delayClass: string;
  icons: React.ReactNode;
}

const PLATFORM_CARDS: readonly PlatformCardItem[] = [
  {
    title: 'Instagram & Facebook',
    description: 'Video scripts, write-ups, carousel ideas and post ideas',
    desktopPosClass:
      'min-[901px]:absolute min-[901px]:left-[33%] min-[901px]:top-[1.5%] min-[901px]:w-[34%]',
    mobileLayoutClass: 'col-span-full min-[901px]:col-auto',
    delayClass: 'delay-[0ms]',
    icons: (
      <>
        <svg viewBox="0 0 36 36" className="w-[34px] h-[34px]" aria-hidden="true">
          <defs>
            <linearGradient id="ig" x1="0" y1="1" x2="1" y2="0">
              <stop offset="0" stopColor="#feda75" />
              <stop offset=".5" stopColor="#d62976" />
              <stop offset="1" stopColor="#4f5bd5" />
            </linearGradient>
          </defs>
          <rect width="36" height="36" rx="10" fill="url(#ig)" />
          <rect
            x="9"
            y="9"
            width="18"
            height="18"
            rx="5.5"
            fill="none"
            stroke="#fff"
            strokeWidth="2"
          />
          <circle
            cx="18"
            cy="18"
            r="4.2"
            fill="none"
            stroke="#fff"
            strokeWidth="2"
          />
          <circle cx="23.2" cy="12.8" r="1.2" fill="#fff" />
        </svg>
        <svg viewBox="0 0 36 36" className="w-[34px] h-[34px]" aria-hidden="true">
          <circle cx="18" cy="18" r="18" fill="#1877f2" />
          <path
            d="M20 30V20h3.3l.5-4H20v-2.4c0-1.1.4-1.9 2-1.9h2V8.2c-.4 0-1.6-.2-3-.2-3 0-5 1.8-5 5.1V16h-3.3v4H16v10z"
            fill="#fff"
          />
        </svg>
      </>
    ),
  },
  {
    title: 'TikTok',
    description: 'Video scripts and content ideas',
    desktopPosClass:
      'min-[901px]:absolute min-[901px]:left-[3.5%] min-[901px]:top-[27%] min-[901px]:w-[25.5%]',
    mobileLayoutClass:
      "max-[900px]:after:content-[''] max-[900px]:after:absolute max-[900px]:after:top-1/2 max-[900px]:after:-right-[22px] max-[900px]:after:w-[22px] max-[900px]:after:h-0.5 max-[900px]:after:bg-white/20",
    delayClass: 'delay-[150ms]',
    icons: (
      <svg viewBox="0 0 36 36" className="w-[34px] h-[34px]" aria-hidden="true">
        <defs>
          <path
            id="tk"
            d="M19.500 9v12.500a3.200 3.200 0 1 1-3.200-3.200M19.500 9c.4 2.700 2 4.300 4.800 4.600"
            fill="none"
            strokeWidth="2.600"
          />
        </defs>
        <rect width="36" height="36" rx="10" fill="#000" stroke="#333" />
        <use href="#tk" stroke="#25f4ee" x="-1" y="-1" />
        <use href="#tk" stroke="#fe2c55" x="1" y="1" />
        <use href="#tk" stroke="#fff" />
      </svg>
    ),
  },
  {
    title: 'X',
    description: 'Posts and ideas',
    desktopPosClass:
      'min-[901px]:absolute min-[901px]:left-[71%] min-[901px]:top-[27%] min-[901px]:w-[25.5%]',
    mobileLayoutClass:
      "max-[900px]:after:content-[''] max-[900px]:after:absolute max-[900px]:after:top-1/2 max-[900px]:after:-left-[22px] max-[900px]:after:w-[22px] max-[900px]:after:h-0.5 max-[900px]:after:bg-white/20",
    delayClass: 'delay-[300ms]',
    icons: (
      <svg viewBox="0 0 36 36" className="w-[34px] h-[34px]" aria-hidden="true">
        <rect width="36" height="36" rx="10" fill="#000" stroke="#333" />
        <path
          d="M10 10l16 16M26 10L10 26"
          stroke="#fff"
          strokeWidth="2.6"
          strokeLinecap="round"
        />
      </svg>
    ),
  },
  {
    title: 'LinkedIn',
    description: 'Write-ups',
    desktopPosClass:
      'min-[901px]:absolute min-[901px]:left-[3.5%] min-[901px]:top-[46%] min-[901px]:w-[25.5%]',
    mobileLayoutClass:
      "max-[900px]:after:content-[''] max-[900px]:after:absolute max-[900px]:after:top-1/2 max-[900px]:after:-right-[22px] max-[900px]:after:w-[22px] max-[900px]:after:h-0.5 max-[900px]:after:bg-white/20",
    delayClass: 'delay-[450ms]',
    icons: (
      <svg viewBox="0 0 36 36" className="w-[34px] h-[34px]" aria-hidden="true">
        <rect width="36" height="36" rx="8" fill="#0a66c2" />
        <text
          x="18"
          y="25"
          textAnchor="middle"
          fontFamily="Arial,sans-serif"
          fontWeight="700"
          fontSize="17"
          fill="#fff"
        >
          in
        </text>
      </svg>
    ),
  },
  {
    title: 'YouTube',
    description: 'Video scripts and ideas',
    desktopPosClass:
      'min-[901px]:absolute min-[901px]:left-[71%] min-[901px]:top-[46%] min-[901px]:w-[25.5%]',
    mobileLayoutClass:
      "max-[900px]:after:content-[''] max-[900px]:after:absolute max-[900px]:after:top-1/2 max-[900px]:after:-left-[22px] max-[900px]:after:w-[22px] max-[900px]:after:h-0.5 max-[900px]:after:bg-white/20",
    delayClass: 'delay-[600ms]',
    icons: (
      <svg viewBox="0 0 36 36" className="w-[34px] h-[34px]" aria-hidden="true">
        <rect y="6" width="36" height="24" rx="7" fill="#f00" />
        <path d="M15 12.5v11l9.500-5.500z" fill="#fff" />
      </svg>
    ),
  },
];

export function PlatformsMap() {
  const mapRef = useRef<HTMLDivElement>(null);
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const el = mapRef.current;
    if (!el) return;

    if (!('IntersectionObserver' in window)) {
      const rafId = requestAnimationFrame(() => setVisible(true));
      return () => cancelAnimationFrame(rafId);
    }

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting) {
          setVisible(true);
          observer.disconnect();
        }
      },
      { threshold: 0.25 }
    );

    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  return (
    <div
      ref={mapRef}
      id="map"
      className="relative max-w-[1000px] mt-9 min-[901px]:mt-14 mx-auto grid grid-cols-2 gap-y-[22px] gap-x-[44px] min-[901px]:block min-[901px]:aspect-[1000/720] text-left max-[900px]:before:content-[''] max-[900px]:before:absolute max-[900px]:before:left-1/2 max-[900px]:before:top-0 max-[900px]:before:bottom-[296px] max-[900px]:before:w-0.5 max-[900px]:before:-ml-px max-[900px]:before:[background:linear-gradient(#f6b93b,#f6b93b)_0_-40px/100%_36px_no-repeat,rgba(255,255,255,0.2)] max-[900px]:before:animate-line-pulse max-[900px]:after:content-[''] max-[900px]:after:absolute max-[900px]:after:left-1/2 max-[900px]:after:bottom-[291px] max-[900px]:after:w-2.5 max-[900px]:after:h-2.5 max-[900px]:after:-ml-[5px] max-[900px]:after:rounded-full max-[900px]:after:bg-gold max-[900px]:after:shadow-[0_0_0_6px_rgba(246,185,59,0.18)]"
    >
      <svg
        className="hidden min-[901px]:block absolute inset-0 w-full h-full overflow-visible"
        viewBox="0 0 1000 720"
        aria-hidden="true"
      >
        {DIAGRAM_PATHS.map(({ d }, idx) => (
          <path
            key={`base-${idx}`}
            d={d}
            className="fill-none stroke-white/20 stroke-[1.5] [vector-effect:non-scaling-stroke] [stroke-linejoin:round]"
          />
        ))}
        {DIAGRAM_PATHS.map(({ d, delayClass }, idx) => (
          <path
            key={`pulse-${idx}`}
            d={d}
            className={`fill-none stroke-gold stroke-2 [vector-effect:non-scaling-stroke] [stroke-linejoin:round] [stroke-dasharray:18_700] animate-path-run ${delayClass}`}
          />
        ))}
        <circle cx="500" cy="176" r="5" fill="#f6b93b" />
      </svg>

      <div className="hidden min-[901px]:block absolute left-1/2 top-[18%] w-[60%] aspect-square -translate-x-1/2 bg-[radial-gradient(closest-side,rgba(246,185,59,0.2),transparent_70%)]" />

      <div className="relative h-[300px] col-span-full order-9 min-[901px]:order-none min-[901px]:col-auto min-[901px]:absolute min-[901px]:left-0 min-[901px]:right-0 min-[901px]:bottom-0 min-[901px]:h-[72.2%] animate-float-lg">
        <Avatar
          variant="zen"
          alt="The SocialSpark assistant meditating"
          className="absolute left-1/2 bottom-0 h-full w-auto max-w-none -translate-x-1/2 drop-shadow-[0_30px_40px_rgba(0,0,0,0.5)]"
        />
      </div>

      {PLATFORM_CARDS.map(
        ({
          title,
          description,
          desktopPosClass,
          mobileLayoutClass,
          delayClass,
          icons,
        }) => (
          <div
            key={title}
            className={`relative z-10 py-4 px-[18px] rounded-[18px] bg-[#161618] border border-[#2c2c31] hover:border-gold transition-[opacity,transform,border-color] duration-700 ease-entrance ${delayClass} ${desktopPosClass} ${mobileLayoutClass} ${
              visible ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-4'
            }`}
          >
            <div className="flex gap-2 mb-2.5">{icons}</div>
            <h3 className="font-sans font-semibold text-[17px] tracking-normal text-white leading-[1.08]">
              {title}
            </h3>
            <p className="text-[#a0a0a8] text-[14px] leading-[1.45] mt-1">
              {description}
            </p>
          </div>
        )
      )}
    </div>
  );
}
