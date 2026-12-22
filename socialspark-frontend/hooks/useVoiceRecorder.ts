'use client';

import { useCallback, useEffect, useRef, useState } from 'react';

interface SpeechRecognitionAlternative {
  readonly transcript: string;
  readonly confidence: number;
}

interface SpeechRecognitionResult {
  readonly isFinal: boolean;
  readonly length: number;
  [index: number]: SpeechRecognitionAlternative;
}

interface SpeechRecognitionResultList {
  readonly length: number;
  [index: number]: SpeechRecognitionResult;
}

interface SpeechRecognitionEvent extends Event {
  readonly resultIndex: number;
  readonly results: SpeechRecognitionResultList;
}

interface SpeechRecognitionInstance extends EventTarget {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((event: SpeechRecognitionEvent) => void) | null;
  onend: (() => void) | null;
  start(): void;
  stop(): void;
}

type SpeechRecognitionConstructor = new () => SpeechRecognitionInstance;

interface WindowWithSpeech extends Window {
  SpeechRecognition?: SpeechRecognitionConstructor;
  webkitSpeechRecognition?: SpeechRecognitionConstructor;
  webkitAudioContext?: typeof AudioContext;
}

function finalizeSentence(raw: string): string {
  const s = raw.trim();
  if (!s) return '';
  return (
    s.charAt(0).toUpperCase() +
    s.slice(1) +
    (/[.!?]$/.test(s) ? '' : '.')
  );
}

interface RecorderRuntime {
  on: boolean;
  usedVoice: boolean;
  interimText: string;
  getFrequencyData: ((buffer: Uint8Array<ArrayBuffer>) => void) | null;
  sr: SpeechRecognitionInstance | null;
  stream: MediaStream | null;
  ctx: AudioContext | null;
  timer: ReturnType<typeof setInterval> | null;
}

export interface UseVoiceRecorderResult {
  text: string;
  setText: React.Dispatch<React.SetStateAction<string>>;
  interim: string;
  isRecording: boolean;
  seconds: number;
  note: string;
  usedVoice: boolean;
  getInterimSnapshot: () => string;
  readFrequencyData: (buffer: Uint8Array<ArrayBuffer>) => boolean;
  start: () => Promise<void>;
  stop: () => void;
}

export function useVoiceRecorder(): UseVoiceRecorderResult {
  const [text, setText] = useState('');
  const [interim, setInterim] = useState('');
  const [isRecording, setIsRecording] = useState(false);
  const [seconds, setSeconds] = useState(0);
  const [note, setNote] = useState('');
  const [usedVoice, setUsedVoice] = useState(false);

  const runtimeRef = useRef<RecorderRuntime>({
    on: false,
    usedVoice: false,
    interimText: '',
    getFrequencyData: null,
    sr: null,
    stream: null,
    ctx: null,
    timer: null,
  });

  const updateInterim = useCallback((val: string) => {
    runtimeRef.current.interimText = val;
    setInterim(val);
  }, []);

  const stop = useCallback(() => {
    const r = runtimeRef.current;
    r.on = false;
    if (r.timer) {
      clearInterval(r.timer);
      r.timer = null;
    }
    try {
      r.sr?.stop();
    } catch {
      // Ignore if already stopped
    }
    r.stream?.getTracks().forEach((track) => track.stop());
    void r.ctx?.close?.();

    if (r.interimText) {
      const pending = r.interimText;
      setText((prev) => (prev ? prev + ' ' : '') + pending);
    }
    r.getFrequencyData = null;
    r.sr = null;
    r.stream = null;
    r.ctx = null;
    updateInterim('');
    setIsRecording(false);
  }, [updateInterim]);

  const start = useCallback(async () => {
    const r = runtimeRef.current;
    setNote('');
    r.on = true;
    r.usedVoice = true;
    setUsedVoice(true);

    try {
      if (!navigator.mediaDevices?.getUserMedia) {
        throw new Error('no mic');
      }
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const win = window as unknown as WindowWithSpeech;
      const AudioCtx = window.AudioContext || win.webkitAudioContext;
      if (!AudioCtx) {
        stream.getTracks().forEach((track) => track.stop());
        throw new Error('no audio context');
      }

      const ctx = new AudioCtx();
      const analyser = ctx.createAnalyser();
      void ctx.resume?.();
      analyser.fftSize = 256;
      analyser.smoothingTimeConstant = 0.7;
      ctx.createMediaStreamSource(stream).connect(analyser);

      r.getFrequencyData = (buffer: Uint8Array<ArrayBuffer>) => {
        analyser.getByteFrequencyData(buffer);
      };
      r.stream = stream;
      r.ctx = ctx;

      const SR = win.SpeechRecognition || win.webkitSpeechRecognition;
      if (SR) {
        const sr = new SR();
        sr.continuous = true;
        sr.interimResults = true;
        sr.lang = navigator.language || 'en-US';
        sr.onresult = (event: SpeechRecognitionEvent) => {
          let finalTranscript = '';
          let partialTranscript = '';
          for (let i = event.resultIndex; i < event.results.length; i++) {
            const result = event.results[i];
            if (result.isFinal) {
              finalTranscript += result[0].transcript;
            } else {
              partialTranscript += result[0].transcript;
            }
          }
          if (finalTranscript) {
            setText(
              (prev) =>
                (prev && !/\s$/.test(prev) ? prev + ' ' : prev) +
                finalizeSentence(finalTranscript)
            );
          }
          updateInterim(partialTranscript);
        };
        sr.onend = () => {
          if (r.on) {
            try {
              sr.start();
            } catch {
              // Ignore restart error
            }
          }
        };
        sr.start();
        r.sr = sr;
      } else {
        stop();
        setNote(
          'Live transcription isn’t supported in this browser. Try Chrome or Safari, or type your entry.'
        );
        return;
      }
    } catch {
      stop();
      setNote('Allow microphone access to record, or type your entry.');
      return;
    }

    setIsRecording(true);
    setSeconds(0);
    r.timer = setInterval(() => {
      setSeconds((s) => s + 1);
    }, 1000);
  }, [stop, updateInterim]);

  useEffect(() => {
    return () => {
      stop();
    };
  }, [stop]);

  const readFrequencyData = useCallback(
    (buffer: Uint8Array<ArrayBuffer>): boolean => {
      const fn = runtimeRef.current.getFrequencyData;
      if (fn) {
        fn(buffer);
        return true;
      }
      buffer.fill(0);
      return false;
    },
    []
  );

  const getInterimSnapshot = useCallback(
    () => runtimeRef.current.interimText,
    []
  );

  return {
    text,
    setText,
    interim,
    isRecording,
    seconds,
    note,
    usedVoice,
    getInterimSnapshot,
    readFrequencyData,
    start,
    stop,
  };
}
