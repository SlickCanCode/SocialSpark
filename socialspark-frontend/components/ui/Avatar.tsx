import React from 'react';
import Image from 'next/image';

export type AvatarVariant =
  | 'standing'
  | 'celebrate'
  | 'zen'
  | 'onboarding';

const AVATAR_SOURCES: Record<
  AvatarVariant,
  { src: string; width: number; height: number }
> = {
  standing: { src: '/assets/pose-standing.webp', width: 680, height: 920 },
  celebrate: { src: '/assets/pose-celebrate.webp', width: 720, height: 920 },
  zen: { src: '/assets/pose-zen.webp', width: 700, height: 900 },
  onboarding: {
    src: '/assets/avatar-onboarding.webp',
    width: 680,
    height: 920,
  },
};

export interface AvatarProps {
  variant: AvatarVariant;
  alt?: string;
  className?: string;
  priority?: boolean;
  style?: React.CSSProperties;
}

/**
 * Renders the 3D SocialSpark character.
 * Never mirrors or flips the character so the shirt wordmark always reads forward.
 */
export function Avatar({
  variant,
  alt = '',
  className = '',
  priority = false,
  style,
}: AvatarProps) {
  const asset = AVATAR_SOURCES[variant];

  return (
    <Image
      src={asset.src}
      alt={alt}
      width={asset.width}
      height={asset.height}
      priority={priority}
      unoptimized
      className={className}
      style={style}
    />
  );
}

export interface AvatarPortraitProps {
  variant?: AvatarVariant;
  alt?: string;
  sizeClass?: string;
  className?: string;
  priority?: boolean;
}

/**
 * Circular portrait crop that centers the character's head and glasses
 * in the middle of the circle with generous headroom above his hair.
 */
export function AvatarPortrait({
  variant = 'standing',
  alt = 'socialSpark',
  sizeClass = 'w-9 h-9',
  className = '',
  priority = false,
}: AvatarPortraitProps) {
  const asset = AVATAR_SOURCES[variant];

  return (
    <div
      className={`relative overflow-hidden rounded-full select-none ${sizeClass} ${className}`}
    >
      <Image
        src={asset.src}
        alt={alt}
        width={asset.width}
        height={asset.height}
        priority={priority}
        unoptimized
        className="absolute left-1/2 top-[8%] w-[145%] max-w-none h-auto -translate-x-[46%]"
      />
    </div>
  );
}
