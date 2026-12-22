import React from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { PlatformsMap } from '@/components/marketing/PlatformsMap';
import { Avatar } from '@/components/ui/Avatar';

const HOW_IT_WORKS_ITEMS: ReadonlyArray<{ title: string; body: string }> = [
  {
    title: 'Brainstorm out loud',
    body: 'Talk an idea through. It asks the questions that draw out what you really think, then saves the concept so nothing gets lost.',
  },
  {
    title: 'Journal your journey',
    body: 'Write down what happened today. SocialSpark spots the stories in it that are worth sharing.',
  },
  {
    title: 'Find content you didn’t think was possible',
    body: 'It connects your experience, beliefs and journal to angles you would never have thought to post about.',
  },
  {
    title: 'Knows you better every day',
    body: 'The more you use it, the more it understands who you are, so the digital version of your brand does the content work for you.',
  },
];

const ROADMAP_ITEMS: ReadonlyArray<{ title: string; body: string }> = [
  {
    title: 'Auto-publishing',
    body: 'Post across all your platforms without leaving SocialSpark.',
  },
  {
    title: 'Social media audits',
    body: 'See what’s working on your accounts and what to change.',
  },
  {
    title: 'Visual content',
    body: 'Carousels, pictures and videos made from your ideas.',
  },
  {
    title: 'Video editing',
    body: 'Cut and polish your videos in the same place you plan them.',
  },
];

export function LandingPage() {
  return (
    <div className="[--bg:var(--bg-surface)] bg-bg text-ink text-[16px] leading-[1.6] overflow-x-hidden">
      <header className="bg-stage text-white overflow-hidden relative">
        <div className="max-w-[1120px] mx-auto px-6">
          <nav
            aria-label="Marketing"
            className="flex justify-between items-center h-[84px]"
          >
            <Link
              href="/"
              className="flex items-center gap-2.5 font-serif font-medium text-[22px] text-white no-underline"
            >
              <Image
                src="/assets/logo.svg"
                alt=""
                width={36}
                height={36}
                className="rounded-[9px] shadow-[0_0_0_1px_rgba(255,255,255,0.2)]"
              />
              socialSpark
            </Link>
            <div className="flex items-center gap-[22px]">
              <Link
                href="/login"
                className="hidden min-[901px]:inline no-underline text-[15px] text-[#c9c9cf] hover:text-white"
              >
                Log in
              </Link>
              <Link
                href="/signup"
                className="inline-flex items-center h-12 px-6 rounded-full font-semibold no-underline bg-white text-[#0a0a0a] transition-[transform,box-shadow] duration-250 hover:-translate-y-0.5 hover:shadow-[0_12px_30px_-8px_rgba(246,185,59,0.6)]"
              >
                Start free beta
              </Link>
            </div>
          </nav>

          <div className="grid grid-cols-1 min-[901px]:grid-cols-[1.05fr_0.95fr] items-end gap-6 min-h-0 min-[901px]:min-h-[calc(100svh-84px)]">
            <div className="self-center pt-6 pb-10 min-[901px]:pt-0 min-[901px]:pb-16">
              <h1 className="font-serif font-medium text-[clamp(42px,5.8vw,78px)] leading-[1.02] tracking-[-0.03em]">
                Turn your everyday work into post ideas.
              </h1>
              <p className="text-[#b4b4bc] text-[19px] mt-[22px] mb-8 max-w-[44ch]">
                Record a quick journal entry about what happened today. SocialSpark finds the story, lesson, or insight you can share.
              </p>
              <div className="flex items-center gap-[26px] flex-wrap">
                <Link
                  href="/signup"
                  className="inline-flex items-center h-12 px-6 rounded-full font-semibold no-underline bg-white text-[#0a0a0a] transition-[transform,box-shadow] duration-250 hover:-translate-y-0.5 hover:shadow-[0_12px_30px_-8px_rgba(246,185,59,0.6)]"
                >
                  Start free beta
                </Link>
                <a
                  href="#how"
                  className="text-[#d6d6dc] underline underline-offset-4"
                >
                  See how it works
                </a>
              </div>
              <small className="block mt-4 text-[#85858e]">
                Free while we’re in beta.
              </small>
            </div>

            <div className="relative flex justify-center">
              <div className="absolute left-1/2 -bottom-[20%] w-[130%] aspect-square -translate-x-1/2 bg-[radial-gradient(closest-side,rgba(246,185,59,0.32),rgba(246,185,59,0.06)_55%,transparent_72%)]" />
              <Avatar
                variant="standing"
                alt="The SocialSpark assistant"
                priority
                className="relative h-[440px] min-[901px]:h-[min(80vh,680px)] w-auto"
              />
              <div className="absolute left-[2%] bottom-[18%] w-[210px] min-[901px]:-left-[2%] min-[901px]:bottom-[30%] min-[901px]:w-[250px] py-4 px-[18px] rounded-[18px] bg-white/9 border border-white/16 backdrop-blur-[14px] grid gap-1">
                <b className="text-[13px] text-gold">Example from a journal entry</b>
                <span className="font-serif font-normal text-[18px] leading-[1.25]">
                  What a client’s uncomfortable question taught me about pricing
                </span>
                <i className="text-[12px] text-[#9a9aa3] not-italic mt-1">
                  “A client asked why my price changed. I realised I’d never explained what they were paying for.”
                </i>
              </div>
            </div>
          </div>
        </div>
      </header>

      <section id="how" className="py-[clamp(72px,10vw,128px)]">
        <div className="max-w-[1120px] mx-auto px-6 grid grid-cols-1 min-[901px]:grid-cols-[1fr_1.15fr] gap-[clamp(32px,7vw,96px)] items-start">
          <div>
            <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.08] text-[clamp(32px,4.4vw,56px)]">
              Stop hunting for the perfect prompt.
            </h2>
            <p className="text-mute text-[18px] mt-4 max-w-[46ch]">
              Most AI writers start from a blank box every time. SocialSpark
              starts from you.
            </p>
          </div>
          <ul className="list-none p-0">
            {HOW_IT_WORKS_ITEMS.map(({ title, body }) => (
              <li
                key={title}
                className="group flex gap-[18px] py-[26px] border-t border-line last:border-b"
              >
                <span className="flex-none w-[22px] h-[22px] mt-[3px] bg-gold [clip-path:polygon(50%_0,59%_41%,100%_50%,59%_59%,50%_100%,41%_59%,0_50%,41%_41%)] text-[0px] transition-transform duration-600 ease-spring group-hover:rotate-90 group-hover:scale-125 group-active:rotate-90 group-active:scale-125">
                  ✦
                </span>
                <div>
                  <h3 className="font-serif font-medium tracking-[-0.02em] leading-[1.08] text-[25px]">
                    {title}
                  </h3>
                  <p className="text-mute mt-1.5 max-w-[48ch]">{body}</p>
                </div>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="py-[clamp(72px,10vw,128px)] bg-stage text-white text-center overflow-hidden">
        <div className="max-w-[1120px] mx-auto px-6">
          <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.08] text-[clamp(32px,4.4vw,56px)]">
            One brain, every platform.
          </h2>
          <p className="text-[#a8a8b0] text-[18px] mt-4 max-w-[46ch] mx-auto">
            Your digital brand turns what it knows about you into the right
            format for each place you post.
          </p>
          <PlatformsMap />
        </div>
      </section>

      <section className="py-[clamp(72px,10vw,128px)]">
        <div className="max-w-[1120px] mx-auto px-6">
          <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.08] text-[clamp(32px,4.4vw,56px)]">
            What’s coming next.
          </h2>
          <p className="text-mute text-[18px] mt-4 max-w-[46ch]">
            You’re joining early. Here’s what we’re building after the beta.
          </p>
          <div className="grid grid-cols-1 min-[521px]:grid-cols-2 min-[901px]:grid-cols-4 gap-7 mt-12">
            {ROADMAP_ITEMS.map(({ title, body }) => (
              <div key={title} className="border-t border-ink pt-[18px]">
                <span className="inline-block text-[12px] font-semibold py-[3px] px-2.5 rounded-full bg-soft">
                  Coming soon
                </span>
                <h3 className="font-serif font-medium tracking-[-0.02em] leading-[1.08] text-[24px] mt-2.5 mb-1.5">
                  {title}
                </h3>
                <p className="text-mute text-[15px]">{body}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="pt-[clamp(72px,10vw,128px)] pb-0 bg-stage text-white overflow-hidden relative">
        <div className="absolute left-1/4 -bottom-[35%] w-[90%] aspect-square -translate-x-1/2 bg-[radial-gradient(closest-side,rgba(246,185,59,0.32),rgba(246,185,59,0.06)_55%,transparent_72%)]" />
        <div className="max-w-[1120px] mx-auto px-6 grid grid-cols-1 min-[901px]:grid-cols-[0.9fr_1.1fr] items-center gap-8">
          <Avatar
            variant="celebrate"
            alt="The SocialSpark assistant celebrating"
            className="relative h-[380px] min-[901px]:h-[min(72vh,600px)] w-auto mx-auto"
          />
          <div className="pb-[clamp(48px,8vw,96px)]">
            <h2 className="font-serif font-medium tracking-[-0.02em] leading-[1.08] text-[clamp(34px,4.8vw,62px)]">
              Be one of our first test users.
            </h2>
            <p className="text-[#a8a8b0] text-[18px] mt-4 max-w-[46ch]">
              SocialSpark is in beta. Join free, tell it about your brand, and
              help us shape what it becomes.
            </p>
            <div className="flex items-center gap-[26px] flex-wrap mt-[30px]">
              <Link
                href="/signup"
                className="inline-flex items-center h-12 px-6 rounded-full font-semibold no-underline bg-white text-[#0a0a0a] transition-[transform,box-shadow] duration-250 hover:-translate-y-0.5 hover:shadow-[0_12px_30px_-8px_rgba(246,185,59,0.6)]"
              >
                Start free beta
              </Link>
            </div>
            <small className="block mt-3.5 text-[#85858e]">
              Free while we’re in beta. Setup takes about three minutes.
            </small>
          </div>
        </div>
      </section>

      <footer className="bg-stage py-7 text-[14px] text-[#85858e] border-t border-[#1d1d20]">
        <div className="max-w-[1120px] mx-auto px-6 flex justify-between items-center">
          <span>© 2026 SocialSpark</span>
          <span>Less time, more visibility.</span>
        </div>
      </footer>
    </div>
  );
}
