'use client';

import { useEffect, useState } from 'react';
import { useReducedMotion } from './useReducedMotion';

export interface TypewriterState {
  typed: string;
  remaining: string;
}

export function useTypewriter(
  text: string,
  delay = 0,
  speed = 16
): TypewriterState {
  const reducedMotion = useReducedMotion();
  const [progress, setProgress] = useState<{ text: string; index: number }>({
    text,
    index: 0,
  });

  useEffect(() => {
    if (reducedMotion) {
      return;
    }

    let cancelled = false;
    let timerId: ReturnType<typeof setTimeout>;

    const startTimeout = setTimeout(() => {
      let current = 0;
      const step = () => {
        if (cancelled) return;
        current += 1;
        setProgress({ text, index: current });
        if (current < text.length) {
          timerId = setTimeout(step, speed);
        }
      };
      step();
    }, delay + 250);

    return () => {
      cancelled = true;
      clearTimeout(startTimeout);
      clearTimeout(timerId);
    };
  }, [text, delay, speed, reducedMotion]);

  if (reducedMotion) {
    return { typed: text, remaining: '' };
  }

  const activeIndex = progress.text === text ? progress.index : 0;

  return {
    typed: text.slice(0, activeIndex),
    remaining: text.slice(activeIndex),
  };
}
