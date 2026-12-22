import React from 'react';

export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  radius?: 'lg' | 'md' | 'sm';
}

export function Card({
  radius = 'lg',
  className = '',
  children,
  ...props
}: CardProps) {
  const radiusClass =
    radius === 'lg'
      ? 'rounded-[24px]'
      : radius === 'md'
        ? 'rounded-[20px]'
        : 'rounded-[16px]';

  return (
    <div
      className={`bg-card border border-line ${radiusClass} ${className}`}
      {...props}
    >
      {children}
    </div>
  );
}
