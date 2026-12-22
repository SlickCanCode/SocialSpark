'use client';

import React, { useEffect, useRef } from 'react';

export interface WaveformBarsProps {
  readFrequencyData: (buffer: Uint8Array<ArrayBuffer>) => boolean;
  barCount?: number;
  activeColor?: string;
  idleColor?: string;
  simulateWhenIdle?: boolean;
  className?: string;
}

export function WaveformBars({
  readFrequencyData,
  barCount = 28,
  activeColor = '#f6b93b',
  idleColor = 'rgba(130, 130, 130, 0.45)',
  simulateWhenIdle = false,
  className = 'w-full max-w-[340px] h-[54px]',
}: WaveformBarsProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const dpr = window.devicePixelRatio || 1;
    canvas.width = canvas.clientWidth * dpr;
    canvas.height = canvas.clientHeight * dpr;

    const levels = new Array<number>(barCount).fill(0);
    const freqBuffer = new Uint8Array(new ArrayBuffer(128));
    let rafId = 0;

    const loop = () => {
      const hasMicData = readFrequencyData(freqBuffer);
      const isActive = hasMicData || simulateWhenIdle;

      if (!hasMicData && simulateWhenIdle) {
        const now = performance.now() / 1000;
        for (let j = 0; j < freqBuffer.length; j++) {
          freqBuffer[j] = Math.max(
            0,
            Math.round(
              70 +
                Math.sin(now * 4.2 + j * 0.45) *
                  85 *
                  Math.abs(Math.sin(now * 1.6 + j * 0.2))
            )
          );
        }
      }

      ctx.clearRect(0, 0, canvas.width, canvas.height);
      const W = canvas.width;
      const H = canvas.height;
      const gap = W / barCount;
      const bw = gap * 0.5;
      ctx.fillStyle = isActive ? activeColor : idleColor;

      for (let i = 0; i < barCount; i++) {
        const target =
          (freqBuffer[1 + Math.floor(i * 1.4)] / 255) *
          (0.55 + 0.45 * Math.sin((Math.PI * (i + 0.5)) / barCount));
        levels[i] += (target - levels[i]) * 0.35;
        const h = Math.max(5 * dpr, levels[i] * H);
        const x = i * gap + (gap - bw) / 2;
        const y = (H - h) / 2;
        ctx.beginPath();
        if (typeof ctx.roundRect === 'function') {
          ctx.roundRect(x, y, bw, h, bw / 2);
        } else {
          ctx.rect(x, y, bw, h);
        }
        ctx.fill();
      }
      rafId = requestAnimationFrame(loop);
    };

    loop();
    return () => cancelAnimationFrame(rafId);
  }, [readFrequencyData, barCount, activeColor, idleColor, simulateWhenIdle]);

  return <canvas ref={canvasRef} className={className} aria-hidden="true" />;
}
