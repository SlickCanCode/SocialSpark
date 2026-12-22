'use client';

import { useCallback, useEffect, useRef, useState } from 'react';

const MAX_SECONDS = 300;
const MAX_BYTES = 8 * 1024 * 1024;
const FORMATS = ['audio/webm;codecs=opus', 'audio/mp4', 'audio/webm'];

export function useJournalRecording(onRecordingComplete: (audio: Blob) => void) {
  const session = useRef<AbortController | null>(null);
  const recorder = useRef<MediaRecorder | null>(null);
  const analyser = useRef<AnalyserNode | null>(null);
  const [recording, setRecording] = useState<Blob | null>(null);
  const [status, setStatus] = useState<'idle' | 'starting' | 'recording' | 'stopping'>('idle');
  const [seconds, setSeconds] = useState(0);
  const [error, setError] = useState('');

  useEffect(() => () => {
    session.current?.abort();
  }, []);

  const readFrequencyData = useCallback((buffer: Uint8Array<ArrayBuffer>) => {
    const currentAnalyser = analyser.current;
    if (!currentAnalyser) return false;
    currentAnalyser.getByteFrequencyData(buffer);
    return true;
  }, []);

  function discard() {
    setRecording(null);
    setError('');
  }

  function stop() {
    if (recorder.current?.state !== 'recording') return;
    setStatus('stopping');
    recorder.current.stop();
  }

  async function start() {
    if (session.current) return;
    setError('');
    if (typeof MediaRecorder === 'undefined' || !navigator.mediaDevices?.getUserMedia) {
      setError('Recording is unavailable in this browser. You can type your entry.');
      return;
    }
    const mimeType = FORMATS.find((format) => MediaRecorder.isTypeSupported(format));
    if (!mimeType) {
      setError('This browser cannot record a supported audio format. You can type your entry.');
      return;
    }

    const pending = new AbortController();
    session.current = pending;
    setSeconds(0);
    setStatus('starting');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const releaseMic = () => stream.getTracks().forEach((track) => track.stop());
      if (pending.signal.aborted) {
        releaseMic();
        return;
      }
      pending.signal.addEventListener('abort', releaseMic, { once: true });
      const media = new MediaRecorder(stream, { mimeType, audioBitsPerSecond: 64_000 });
      // Metering is optional. Recording still works if Web Audio is unavailable.
      if (typeof AudioContext !== 'undefined') {
        try {
          const context = new AudioContext();
          pending.signal.addEventListener('abort', () => {
            analyser.current = null;
            void context.close().catch(() => {});
          }, { once: true });
          const meter = context.createAnalyser();
          meter.fftSize = 256;
          meter.smoothingTimeConstant = 0.75;
          context.createMediaStreamSource(stream).connect(meter);
          analyser.current = meter;
          void context.resume().catch(() => {});
        } catch {
          analyser.current = null;
        }
      }
      const chunks: Blob[] = [];
      let bytes = 0;
      let failed = false;
      const startedAt = performance.now();
      const ticker = setInterval(() => {
        const elapsed = Math.floor((performance.now() - startedAt) / 1000);
        setSeconds(Math.min(elapsed, MAX_SECONDS));
        if (elapsed >= MAX_SECONDS) stop();
      }, 250);
      pending.signal.addEventListener('abort', () => {
        clearInterval(ticker);
        if (media.state !== 'inactive') media.stop();
      }, { once: true });

      media.ondataavailable = ({ data }) => {
        if (pending.signal.aborted || failed || !data.size) return;
        bytes += data.size;
        if (bytes > MAX_BYTES) {
          failed = true;
          setError('This recording exceeded 8 MB. Try a shorter clip.');
          stop();
          return;
        }
        chunks.push(data);
      };
      media.onerror = () => {
        failed = true;
        if (!pending.signal.aborted) setError('Recording was interrupted. Please try again.');
      };
      media.onstop = () => {
        if (pending.signal.aborted) return;
        pending.abort();
        session.current = null;
        recorder.current = null;
        setStatus('idle');
        if (failed) return;
        if (!bytes) {
          setError('No audio was captured. Please try again.');
          return;
        }
        const audio = new Blob(chunks, { type: media.mimeType });
        setRecording(audio);
        onRecordingComplete(audio);
      };

      media.start(1000);
      discard();
      recorder.current = media;
      setStatus('recording');
    } catch {
      const alreadyCancelled = pending.signal.aborted;
      pending.abort();
      session.current = null;
      recorder.current = null;
      if (!alreadyCancelled) {
        setStatus('idle');
        setError('Could not start recording. Check microphone access or type your entry.');
      }
    }
  }

  return { recording, status, seconds, error, start, stop, discard, readFrequencyData };
}
