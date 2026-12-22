'use client';

import React, { useEffect, useRef, useState } from 'react';
import { CapturedIdeaCard } from '@/components/brainstorm/CapturedIdeaCard';
import { ChatComposer } from '@/components/brainstorm/ChatComposer';
import { VoiceCallModal } from '@/components/brainstorm/VoiceCallModal';
import { Shell } from '@/components/shell/Shell';
import { AvatarPortrait } from '@/components/ui/Avatar';
import { Icon } from '@/components/ui/Icon';
import { Toast } from '@/components/ui/Toast';
import { formatInTimeZone, useTimeZone } from '@/hooks/useTimeZone';
import {
  brainstormSessions as seedSessions,
  completeVoiceCallSession,
  saveCapturedIdea,
  sendBrainstormMessage,
} from '@/lib/mocks/workspace';
import type { BrainstormInputMode, BrainstormSession } from '@/types';

export interface BrainstormProps {
  preview?: boolean;
}

export function Brainstorm({ preview = false }: BrainstormProps) {
  const timeZone = useTimeZone();
  const [sessions, setSessions] =
    useState<BrainstormSession[]>(seedSessions);
  const [activeSessionId, setActiveSessionId] = useState<string>(
    seedSessions[0]?.id ?? 'bs-1'
  );
  const [historyOpen, setHistoryOpen] = useState(false);
  const [callOpen, setCallOpen] = useState(false);
  const [aiThinking, setAiThinking] = useState(false);
  const [toast, setToast] = useState('');

  const threadEndRef = useRef<HTMLDivElement>(null);

  const activeSession =
    sessions.find((s) => s.id === activeSessionId) ?? sessions[0];
  const messages = activeSession?.messages ?? [];

  const flash = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(''), 2400);
  };

  const handleNav =
    (label: string) => (event: React.MouseEvent<HTMLAnchorElement>) => {
      if (!preview) return;
      event.preventDefault();
      flash(`${label} arrives in the next round`);
    };

  useEffect(() => {
    threadEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }, [messages.length, aiThinking, activeSessionId]);

  useEffect(() => {
    if (!historyOpen) return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setHistoryOpen(false);
      }
    };
    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [historyOpen]);

  const handleNewChat = () => {
    const existingEmpty = sessions.find((s) => s.messages.length === 0);
    if (existingEmpty) {
      setActiveSessionId(existingEmpty.id);
      setHistoryOpen(false);
      return;
    }

    const newId = 'bs-' + Date.now();
    const freshSession: BrainstormSession = {
      id: newId,
      title: 'New brainstorm',
      updatedAt: new Date().toISOString(),
      messages: [],
    };
    setSessions((prev) => [freshSession, ...prev]);
    setActiveSessionId(newId);
    setHistoryOpen(false);
  };

  const handleSendMessage = async (payload: {
    text: string;
    via: BrainstormInputMode;
    durationSec?: number;
  }) => {
    if (!activeSession) return;
    const targetSessionId = activeSession.id;
    const turnCount = messages.filter((m) => m.sender === 'user').length;

    const { userMessage, aiMessage } = await sendBrainstormMessage(
      {
        sessionId: targetSessionId,
        text: payload.text,
        via: payload.via,
        durationSec: payload.durationSec,
      },
      turnCount
    );

    setSessions((prev) =>
      prev.map((session) => {
        if (session.id !== targetSessionId) return session;
        const nextTitle =
          session.title === 'New brainstorm' || session.messages.length === 0
            ? payload.text.slice(0, 36) +
              (payload.text.length > 36 ? '…' : '')
            : session.title;
        return {
          ...session,
          title: nextTitle,
          updatedAt: userMessage.createdAt,
          messages: [...session.messages, userMessage],
        };
      })
    );

    setAiThinking(true);
    setTimeout(() => {
      setAiThinking(false);
      setSessions((prev) =>
        prev.map((session) =>
          session.id === targetSessionId
            ? {
                ...session,
                updatedAt: aiMessage.createdAt,
                messages: [...session.messages, aiMessage],
              }
            : session
        )
      );
    }, 600);
  };

  const handleEndVoiceCall = async (result: {
    durationSec: number;
    transcript: string;
  }) => {
    setCallOpen(false);
    if (!activeSession) return;
    const targetSessionId = activeSession.id;
    const summaryMsg = await completeVoiceCallSession(result);

    setSessions((prev) =>
      prev.map((session) => {
        if (session.id !== targetSessionId) return session;
        const nextTitle =
          session.title === 'New brainstorm' || session.messages.length === 0
            ? result.transcript.trim()
              ? result.transcript.trim().slice(0, 36)
              : 'Voice call brainstorm'
            : session.title;
        return {
          ...session,
          title: nextTitle,
          updatedAt: summaryMsg.createdAt,
          messages: [...session.messages, summaryMsg],
        };
      })
    );
    flash('Idea captured from your call.');
  };

  const handleSaveIdea = async (ideaId: string) => {
    await saveCapturedIdea(ideaId);
    setSessions((prev) =>
      prev.map((session) => ({
        ...session,
        messages: session.messages.map((msg) =>
          msg.capturedIdea?.id === ideaId
            ? {
                ...msg,
                capturedIdea: { ...msg.capturedIdea, saved: true },
              }
            : msg
        ),
      }))
    );
    flash('Saved to Ideas.');
  };

  return (
    <Shell active="Brainstorm" flush onNav={handleNav}>
      <header className="flex-none flex items-center justify-between px-4 py-3 border-b border-line bg-bg-product/85 backdrop-blur-md">
        <div className="flex items-center gap-2.5 max-w-[760px] w-full mx-auto justify-between">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setHistoryOpen(true)}
              aria-label="Conversation history"
              title="Conversation history"
              className="w-9 h-9 rounded-full grid place-items-center bg-transparent text-mute hover:text-ink hover:bg-soft border-0 cursor-pointer transition-transform duration-150 active:scale-95"
            >
              <Icon name="history" className="w-5 h-5" />
            </button>

            <div className="flex items-center gap-2.5">
              <div className="relative">
                <AvatarPortrait
                  variant="standing"
                  alt="socialSpark"
                  sizeClass="w-9 h-9"
                  className="bg-soft border border-line"
                />
                <span className="absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full bg-gold border-2 border-bg-product" />
              </div>
              <span className="font-serif font-medium text-[19px] tracking-[-0.02em] leading-none">
                socialSpark
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setCallOpen(true)}
              className="h-9 px-3.5 rounded-full border-0 bg-gold text-[#0a0a0a] text-[13px] font-semibold inline-flex items-center gap-1.5 cursor-pointer transition-transform duration-150 active:scale-95"
            >
              <Icon name="phone" className="w-4 h-4" />
              <span>Voice call</span>
            </button>

            <button
              type="button"
              onClick={handleNewChat}
              aria-label="New conversation"
              title="New conversation"
              className="w-9 h-9 rounded-full grid place-items-center bg-card border border-line text-mute hover:text-ink cursor-pointer transition-transform duration-150 active:scale-95"
            >
              <Icon name="plus" className="w-4 h-4" />
            </button>
          </div>
        </div>
      </header>

      <div
        aria-hidden={!historyOpen}
        className={`fixed inset-0 min-[900px]:left-[232px] z-40 flex bg-black/40 backdrop-blur-[2px] transition-opacity duration-[220ms] ease-[cubic-bezier(0.23,1,0.32,1)] ${
          historyOpen
            ? 'opacity-100 pointer-events-auto'
            : 'opacity-0 pointer-events-none'
        }`}
        onClick={(event) => {
          if (event.target === event.currentTarget) {
            setHistoryOpen(false);
          }
        }}
      >
        <aside
          role="dialog"
          aria-modal="true"
          aria-label="Conversation history"
          className={`w-[min(300px,82vw)] h-full bg-card border-r border-line p-4 flex flex-col justify-between transition-transform duration-[220ms] ease-[cubic-bezier(0.32,0.72,0,1)] ${
            historyOpen ? 'translate-x-0' : '-translate-x-full'
          }`}
        >
          <div className="flex flex-col min-h-0 flex-1">
            <div className="flex items-center justify-between gap-2 pb-3 border-b border-line">
              <span className="font-serif font-medium text-[18px] tracking-[-0.02em]">
                History
              </span>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={handleNewChat}
                  aria-label="Start new brainstorm"
                  className="h-8 px-3 rounded-full border border-line bg-bg text-ink text-[12px] font-semibold inline-flex items-center gap-1 cursor-pointer hover:border-ink"
                >
                  <Icon name="plus" className="w-3.5 h-3.5" />
                  New
                </button>
                <button
                  type="button"
                  onClick={() => setHistoryOpen(false)}
                  aria-label="Close history"
                  className="w-8 h-8 rounded-full grid place-items-center bg-transparent border-0 text-mute hover:text-ink cursor-pointer"
                >
                  <Icon name="x" className="w-4 h-4" />
                </button>
              </div>
            </div>

            <div className="mt-3 space-y-1 overflow-y-auto flex-1">
              {sessions.map((session) => {
                const isCurrent = session.id === activeSession?.id;
                const hasIdea = session.messages.some((m) =>
                  Boolean(m.capturedIdea)
                );
                const dateLabel = formatInTimeZone(
                  session.updatedAt,
                  { month: 'short', day: 'numeric' },
                  timeZone
                );

                return (
                  <button
                    key={session.id}
                    type="button"
                    onClick={() => {
                      setActiveSessionId(session.id);
                      setHistoryOpen(false);
                    }}
                    className={`w-full text-left py-2.5 px-3 rounded-[14px] border-0 flex items-center justify-between gap-2 cursor-pointer transition-colors duration-150 ${
                      isCurrent
                        ? 'bg-soft text-ink font-medium'
                        : 'bg-transparent text-mute hover:bg-soft/60 hover:text-ink'
                    }`}
                  >
                    <span className="text-[14px] truncate flex items-center gap-1.5 min-w-0">
                      {hasIdea && (
                        <span
                          className="text-gold text-[11px] flex-none"
                          aria-hidden="true"
                        >
                          ✦
                        </span>
                      )}
                      <span className="truncate">{session.title}</span>
                    </span>
                    <small className="text-[11px] text-mute flex-none">
                      {dateLabel}
                    </small>
                  </button>
                );
              })}
            </div>
          </div>
        </aside>
      </div>

      <div className="flex-1 overflow-y-auto px-4 py-6">
        <div className="max-w-[720px] w-full mx-auto">
          {messages.length === 0 ? (
            <div className="flex flex-col items-center justify-center text-center py-16 animate-fade-in">
              <AvatarPortrait
                variant="standing"
                alt="socialSpark"
                priority
                sizeClass="w-20 h-20"
                className="bg-card border border-line mb-4"
              />
              <h1 className="font-serif font-medium text-[28px] tracking-[-0.02em] leading-[1.15]">
                Talk an idea through.
              </h1>
              <p className="text-mute text-[14px] max-w-[34ch] mt-1.5">
                Start a quick voice call or send a thought below. I’ll ask the
                questions and save the concept.
              </p>
              <button
                type="button"
                onClick={() => setCallOpen(true)}
                className="mt-6 h-11 px-5 rounded-full border-0 bg-gold text-[#0a0a0a] font-semibold text-[14px] inline-flex items-center gap-2 cursor-pointer transition-transform duration-150 active:scale-95"
              >
                <Icon name="phone" className="w-4 h-4" />
                Start a voice call
              </button>
            </div>
          ) : (
            <div className="space-y-6">
              {messages.map((message) => {
                const isAi = message.sender === 'ai';

                return (
                  <div
                    key={message.id}
                    className={`flex gap-3 ${
                      isAi ? 'items-start' : 'justify-end'
                    }`}
                  >
                    {isAi && (
                      <AvatarPortrait
                        variant="standing"
                        alt="socialSpark"
                        sizeClass="w-7 h-7"
                        className="flex-none bg-card border border-line mt-1"
                      />
                    )}

                    <div
                      className={
                        isAi
                          ? 'flex-1 min-w-0 max-w-[60ch]'
                          : 'max-w-[80%] rounded-[20px_20px_4px_20px] bg-ink text-bg py-2.5 px-4 text-[15px] leading-[1.5]'
                      }
                    >
                      <p
                        className={
                          isAi
                            ? 'font-serif text-[18px] leading-[1.6] text-ink'
                            : ''
                        }
                      >
                        {message.text}
                      </p>

                      {message.capturedIdea && (
                        <CapturedIdeaCard
                          idea={message.capturedIdea}
                          onSave={(id) => void handleSaveIdea(id)}
                        />
                      )}
                    </div>
                  </div>
                );
              })}

              {aiThinking && (
                <div className="flex items-center gap-3 animate-fade-in">
                  <AvatarPortrait
                    variant="standing"
                    alt="socialSpark"
                    sizeClass="w-7 h-7"
                    className="flex-none bg-card border border-line"
                  />
                  <span className="w-2 h-2 rounded-full bg-gold animate-pulse-dot" />
                </div>
              )}

              <div ref={threadEndRef} />
            </div>
          )}
        </div>
      </div>

      <div className="flex-none px-4 pt-2 pb-3 bg-bg-product">
        <div className="max-w-[720px] w-full mx-auto">
          <ChatComposer
            disabled={aiThinking}
            onSendMessage={(payload) => void handleSendMessage(payload)}
            onStartVoiceCall={() => setCallOpen(true)}
          />
        </div>
      </div>

      {callOpen && (
        <VoiceCallModal
          onEndCall={(result) => void handleEndVoiceCall(result)}
          onDismiss={() => setCallOpen(false)}
        />
      )}

      <Toast message={toast} />
    </Shell>
  );
}
