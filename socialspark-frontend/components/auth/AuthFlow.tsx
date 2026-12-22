'use client';

import React, { useEffect, useReducer, useRef, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import {
  AuthForm,
  type AuthMode,
  getAuthSpeech,
} from '@/components/auth/AuthForm';
import {
  AuthStage,
  type StagePoseKey,
} from '@/components/auth/AuthStage';
import { OnboardingDone } from '@/components/auth/OnboardingDone';
import {
  initialOnboardingState,
  isQuestionAnswered,
  ONBOARDING_QUESTIONS,
  ONBOARDING_SECTIONS,
  onboardingReducer,
} from '@/components/auth/onboardingReducer';
import { BrandGoalQuestion } from '@/components/auth/questions/BrandGoalQuestion';
import { ContentTypesPillarsQuestion } from '@/components/auth/questions/ContentTypesPillarsQuestion';
import { NicheQuestion } from '@/components/auth/questions/NicheQuestion';
import { PreferredPlatformsQuestion } from '@/components/auth/questions/PreferredPlatformsQuestion';
import { TargetAudienceQuestion } from '@/components/auth/questions/TargetAudienceQuestion';
import { WhatBrandDoesQuestion } from '@/components/auth/questions/WhatBrandDoesQuestion';
import { Button } from '@/components/ui/Button';
import { useReducedMotion } from '@/hooks/useReducedMotion';
import { getBrandProfile, saveOnboardingStep } from '@/lib/api/brand';
import { ApiError } from '@/lib/http';

type FlowView = 'auth' | 'onboarding' | 'done';

const QUESTION_POSE_KEYS: readonly StagePoseKey[] = [
  'q0',
  'q1',
  'q2',
  'q3',
  'q4',
  'q5',
];

export interface AuthFlowProps {
  initialMode?: AuthMode;
}

export function AuthFlow({ initialMode = 'login' }: AuthFlowProps) {
  const router = useRouter();
  const searchParams = useSearchParams();
  const startInOnboarding =
    initialMode === 'signup' && searchParams.get('onboarding') === '1';
  const reducedMotion = useReducedMotion();
  const panelRef = useRef<HTMLElement>(null);

  const [mode, setMode] = useState<AuthMode>(initialMode);
  const [firstSpeech, setFirstSpeech] = useState(!startInOnboarding);
  const [view, setView] = useState<FlowView>(
    startInOnboarding ? 'onboarding' : 'auth'
  );
  const [questionIndex, setQuestionIndex] = useState(0);
  const [direction, setDirection] = useState<1 | -1>(1);
  const [isLeaving, setIsLeaving] = useState(false);
  const [stepSaving, setStepSaving] = useState(false);
  const [stepError, setStepError] = useState('');

  const [state, dispatch] = useReducer(
    onboardingReducer,
    initialOnboardingState
  );

  useEffect(() => {
    if (!startInOnboarding) return;
    let active = true;
    getBrandProfile()
      .then((profile) => {
        if (!active) return;
        if (profile.name) {
          dispatch({ type: 'SET_BRAND', brand: profile.name });
        }
      })
      .catch((error) => {
        if (!active) return;
        if (error instanceof ApiError && error.status === 401) {
          router.replace('/login');
        }
      });
    return () => {
      active = false;
    };
  }, [startInOnboarding, router]);

  const handleSwitchMode = (nextMode: AuthMode) => {
    setFirstSpeech(false);
    setMode(nextMode);
  };

  const handleAuthSuccess = (brandName: string) => {
    if (mode === 'login') {
      router.push('/dashboard');
      return;
    }
    dispatch({ type: 'SET_BRAND', brand: brandName });
    setFirstSpeech(false);
    setQuestionIndex(0);
    setDirection(1);
    setView('onboarding');
    panelRef.current?.scrollTo(0, 0);
  };

  const goToQuestion = (nextIndex: number) => {
    setStepError('');
    const dir: 1 | -1 = nextIndex > questionIndex ? 1 : -1;
    setDirection(dir);
    panelRef.current?.scrollTo({
      top: 0,
      behavior: reducedMotion ? 'auto' : 'smooth',
    });

    if (reducedMotion) {
      setQuestionIndex(nextIndex);
      return;
    }

    setIsLeaving(true);
    setTimeout(() => {
      setIsLeaving(false);
      setQuestionIndex(nextIndex);
    }, 200);
  };

  const advanceStep = () => {
    if (questionIndex === 5) {
      setView('done');
      panelRef.current?.scrollTo(0, 0);
    } else {
      goToQuestion(questionIndex + 1);
    }
  };

  const handleContinue = async () => {
    setStepError('');
    setStepSaving(true);
    try {
      await saveOnboardingStep(questionIndex, state);
      advanceStep();
    } catch (error) {
      const msg =
        error instanceof ApiError
          ? error.message
          : 'Could not save this step. Check your connection or skip for now.';
      setStepError(msg);
    } finally {
      setStepSaving(false);
    }
  };

  const handleSkip = () => {
    setStepError('');
    advanceStep();
  };

  const currentQuestion = ONBOARDING_QUESTIONS[questionIndex];
  const currentSectionIndex = currentQuestion.section;
  const currentSection = ONBOARDING_SECTIONS[currentSectionIndex];
  const stepInSection = questionIndex % 3;
  const answered = isQuestionAnswered(state, questionIndex);

  const stageSpeech =
    view === 'auth'
      ? getAuthSpeech(mode)
      : view === 'onboarding'
        ? currentQuestion.speech
        : 'That’s everything I need. Your first ideas are already brewing.';

  const stagePoseKey: StagePoseKey =
    view === 'auth'
      ? mode
      : view === 'onboarding'
        ? QUESTION_POSE_KEYS[questionIndex]
        : 'done';

  const continueButtonText =
    questionIndex === 2
      ? `Continue to ${ONBOARDING_SECTIONS[1].title}`
      : questionIndex === 5
        ? 'Complete setup'
        : 'Continue';

  return (
    <div className="[--bg:var(--bg-surface)] grid grid-cols-1 grid-rows-[240px_1fr] min-[861px]:grid-cols-[5fr_6fr] min-[861px]:grid-rows-1 h-dvh overflow-hidden bg-bg text-ink text-[15px] leading-[1.55]">
      <AuthStage
        speech={stageSpeech}
        speechDelay={view === 'auth' && firstSpeech ? 600 : 0}
        poseKey={stagePoseKey}
        showBurst={view === 'done'}
      />

      <main ref={panelRef} className="overflow-auto bg-bg">
        <div className="w-[min(100%,480px)] mx-auto pt-7 px-5 pb-10 min-[861px]:pt-11 min-[861px]:px-6 min-[861px]:pb-12 min-h-full flex flex-col justify-start min-[861px]:justify-center">
          {view === 'auth' && (
            <AuthForm
              mode={mode}
              onSwitchMode={handleSwitchMode}
              onSuccess={handleAuthSuccess}
            />
          )}

          {view === 'onboarding' && (
            <section className="block animate-view-in">
              <span className="inline-block text-[13px] font-semibold py-[5px] px-3 rounded-full bg-soft">
                Section {currentSectionIndex + 1} of 2
              </span>
              <div
                key={currentSectionIndex}
                className="pb-[22px] border-b border-line animate-view-in"
              >
                <p className="font-semibold mt-[18px]">
                  {currentSection.title}
                </p>
                <p className="text-mute mt-0.5">{currentSection.intro}</p>
              </div>

              <div className="flex items-center gap-3.5 mt-[22px] mb-[26px] text-[13px] font-semibold text-mute">
                <div className="flex-1 flex gap-1.5">
                  {[0, 1, 2].map((segIdx) => {
                    const isDone = segIdx < stepInSection;
                    const isCurrent = segIdx === stepInSection;
                    return (
                      <i
                        key={segIdx}
                        className={`flex-1 h-1 rounded-[4px] relative overflow-hidden ${
                          isDone ? 'bg-ink' : 'bg-line'
                        } ${
                          isCurrent
                            ? "after:content-[''] after:absolute after:inset-0 after:bg-gold after:origin-left after:animate-fill"
                            : ''
                        }`}
                      />
                    );
                  })}
                </div>
                <span>{stepInSection + 1}/3</span>
              </div>

              <div
                key={questionIndex}
                className={`transition-[opacity,transform] duration-200 ${
                  direction === 1 ? '[--d:1]' : '[--d:-1]'
                } ${
                  isLeaving
                    ? 'opacity-0 [transform:translateX(calc(var(--d,1)*-16px))]'
                    : 'animate-question-in'
                }`}
              >
                <h2 className="font-serif font-medium text-[clamp(25px,2.6vw,31px)] leading-[1.15] tracking-[-0.015em]">
                  {currentQuestion.title}
                </h2>
                <p className="text-mute mt-2">{currentQuestion.description}</p>

                {currentQuestion.key === 'what' && (
                  <WhatBrandDoesQuestion
                    value={state.what}
                    placeholder={currentQuestion.placeholder ?? ''}
                    examples={currentQuestion.examples ?? []}
                    label={currentQuestion.title}
                    onChange={(what) => dispatch({ type: 'SET_WHAT', what })}
                  />
                )}

                {currentQuestion.key === 'niche' && (
                  <NicheQuestion
                    selected={state.niche}
                    onToggle={(item) => dispatch({ type: 'TOGGLE_NICHE', item })}
                    onAdd={(item) => dispatch({ type: 'ADD_NICHE', item })}
                  />
                )}

                {currentQuestion.key === 'audience' && (
                  <TargetAudienceQuestion
                    value={state.audience}
                    placeholder={currentQuestion.placeholder ?? ''}
                    examples={currentQuestion.examples ?? []}
                    label={currentQuestion.title}
                    onChange={(audience) =>
                      dispatch({ type: 'SET_AUDIENCE', audience })
                    }
                  />
                )}

                {currentQuestion.key === 'types' && (
                  <ContentTypesPillarsQuestion
                    types={state.types}
                    pillars={state.pillars}
                    activeTopic={state.activeTopic}
                    justDoneTopic={state.justDoneTopic}
                    onOpenTopic={(topic) =>
                      dispatch({ type: 'OPEN_TOPIC', topic })
                    }
                    onTogglePillar={(topic, pillar) =>
                      dispatch({ type: 'TOGGLE_PILLAR', topic, pillar })
                    }
                    onAddPillar={(topic, pillar) =>
                      dispatch({ type: 'ADD_PILLAR', topic, pillar })
                    }
                    onCompleteTopic={(topic) =>
                      dispatch({ type: 'COMPLETE_TOPIC', topic })
                    }
                    onCancelTopic={(topic) =>
                      dispatch({ type: 'CANCEL_TOPIC', topic })
                    }
                    onRemoveTopic={(topic) =>
                      dispatch({ type: 'REMOVE_TOPIC', topic })
                    }
                  />
                )}

                {currentQuestion.key === 'goal' && (
                  <BrandGoalQuestion
                    selectedGoals={state.goals}
                    goalText={state.goalText}
                    placeholder={currentQuestion.placeholder ?? ''}
                    onToggleGoal={(item) =>
                      dispatch({ type: 'TOGGLE_GOAL', item })
                    }
                    onAddGoal={(item) => dispatch({ type: 'ADD_GOAL', item })}
                    onChangeGoalText={(goalText) =>
                      dispatch({ type: 'SET_GOAL_TEXT', goalText })
                    }
                  />
                )}

                {currentQuestion.key === 'platforms' && (
                  <PreferredPlatformsQuestion
                    selected={state.platforms}
                    onToggle={(item) =>
                      dispatch({ type: 'TOGGLE_PLATFORM', item })
                    }
                    onAdd={(item) => dispatch({ type: 'ADD_PLATFORM', item })}
                  />
                )}
              </div>

              {stepError && (
                <p
                  role="alert"
                  aria-live="polite"
                  className="text-error text-[13px] mt-4"
                >
                  {stepError}
                </p>
              )}

              <div className="mt-[30px]">
                <Button
                  variant="primary"
                  type="button"
                  disabled={!answered}
                  loading={stepSaving}
                  onClick={() => void handleContinue()}
                >
                  {continueButtonText}
                </Button>
                <div className="flex justify-between mt-3.5 min-h-[22px]">
                  {questionIndex > 0 ? (
                    <button
                      type="button"
                      disabled={stepSaving}
                      onClick={() => goToQuestion(questionIndex - 1)}
                      className="bg-transparent border-0 text-mute hover:text-ink text-[14px] cursor-pointer underline underline-offset-[3px] transition-colors duration-200 disabled:opacity-40"
                    >
                      Back
                    </button>
                  ) : (
                    <span />
                  )}
                  {(!answered || Boolean(stepError)) && (
                    <button
                      type="button"
                      disabled={stepSaving}
                      onClick={handleSkip}
                      className="bg-transparent border-0 text-mute hover:text-ink text-[14px] cursor-pointer underline underline-offset-[3px] transition-colors duration-200 disabled:opacity-40"
                    >
                      Skip for now
                    </button>
                  )}
                </div>
              </div>
            </section>
          )}

          {view === 'done' && <OnboardingDone answers={state} />}
        </div>
      </main>
    </div>
  );
}
