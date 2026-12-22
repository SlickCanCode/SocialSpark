# SocialSpark product and design brief

## The creator we serve

SocialSpark is for creators who want to share their journey, build in public, show their skills, and attract buyers. Their work, experience, and everyday observations already contain material for good posts. They need a faster way to notice and develop that material while keeping the quality of what they share.

Journal is for capturing an experience or thought before the creator has a content angle. Brainstorm is for exploring an idea they already have. Both help the creator find a story, lesson, or point of view worth sharing.

## The experience

**Fast to capture, calm to review, conversational when invited.**

- Capture should fit a short gap in the day. Make recording and typing easy to start.
- Review should give the creator space to correct the transcript and decide what to keep.
- Brainstorm should feel like talking to a creative partner. Ask specific questions and use what the creator has shared to help them uncover a worthwhile angle.

The same person may need all three experiences on the same day. Let their action set the pace without asking them to select a mode.

## Who the avatar is

The avatar is SocialSpark itself, an assistant modeled after its builder. He is the builder's most capable self at content creation and social media, brought to life to help the builder and every creator who uses the product. The likeness gives users a personal connection to the person building it.

The assistant has two ways of helping. He can take work off the creator's plate by finding post ideas in their journal and helping shape the ones they choose. He can also think with them when they want to explore an idea in conversation. Capture stays quick even when the creator has no time to chat.

The creator's own experiences, voice, and goals guide the work. The avatar brings a point of view about content and helps each creator find what is worth sharing from their life.

## Visual identity

Keep the current black-and-gold palette, including the near-black stage and amber gold (`#F6B93B`). Keep the existing 3D avatar modeled after the builder, and the existing type pairing of Newsreader and Instrument Sans. These are the visual foundation for future screens.

## Motion

Keep the interface still by default. Use motion only when it tells the user something about the moment or conveys a sentiment. The live waveform shows that SocialSpark is listening. The subtle loading ring shows that work is in progress. Idle floating and staggered entrances need a specific purpose to earn a place.

## Home priorities

1. **Generate an idea** is the primary quick action. The assistant uses what it already knows about the creator to suggest ideas. Support both a single idea for a quick result and multiple ideas for comparison. Decide how users choose between these options when implementing Ideas.
2. **Record a journal entry** is the other quick action. Give the creator immediate access to recording while they are working or an experience is still fresh.

Brainstorm remains available as a workspace for exploring a thought when the creator has more time. It sits outside the Home quick actions.

## Mobile usability and accessibility

Design the phone experience first. A creator using one hand should be able to find the next action quickly, complete it, and return to where they were. Desktop can make use of its extra space.

- Give the current task one clear primary action. Keep the content and controls that matter at that moment in view. Put occasional actions where the creator can still find them.
- Keep navigation predictable and preserve the creator's place when they go back. Make frequently used actions easy to reach and give each control a generous tap target.
- Check the keyboard, safe areas, and scrolling on a narrow phone. Keep the mic, Stop, and Save reachable when the task needs them. Avoid overlapping navigation, hidden fields, and competing scroll areas.
- Show clear feedback for listening, loading, saving, and errors. Preserve typed or transcribed work when retrying. Keep progress understandable with text and honor reduced motion.
- Support readable text, clear contrast, visible keyboard focus, labeled controls, and screen-reader feedback. Dialogs should handle focus on open and return it on close.
- Verify complete journeys on a phone-sized screen, including loading, editing with the keyboard open, going back, and retrying a failed request. Check keyboard and screen-reader access as part of the same work.

## Interface rules

### Color and surfaces

| Role | Use |
| --- | --- |
| Workspace background | Use the existing product background token. Keep Home, Journal, Ideas, and Brainstorm on this quiet base. |
| Cards and focused surfaces | Use the card token for lists and idea cards, and the surface token for forms and editors. Use soft fills and borders for grouping or selection. |
| Near-black stage | Use the existing stage or hero token for the landing hero and focused moments where SocialSpark addresses the creator. Keep routine product screens on the workspace background. |
| Amber gold | Keep `#F6B93B` for voice capture, active listening, the current navigation indicator, and small highlights that signal attention. Gold-filled controls use near-black labels. Use ink text for body copy and small labels on light surfaces. |
| Feedback | Use the existing success and error colors with a status label or icon. Support both theme palettes through shared tokens. |

Use semantic colors from `app/globals.css`. Reuse the shared color roles before adding a new value. Active, selected, disabled, and error states must also be understandable through text, shape, or iconography.

### Typography and layout

| Role | Use |
| --- | --- |
| Marketing headline | Newsreader Medium, approximately 40–48 px on phones, with room to grow on larger screens. |
| App page title | Newsreader Medium, approximately 30–36 px. Use one clear title per screen. |
| Section or idea title | Newsreader Medium, approximately 20–24 px. |
| Journal and assistant prose | Newsreader Regular, approximately 17–19 px with a generous line height. Use it for sustained reading and the assistant's own words. |
| App body, labels, and actions | Instrument Sans, 15–16 px for ordinary copy and controls, semibold for action labels. Use 13–14 px for supporting information. |

Use a shared 4 px spacing scale, with about 16–20 px at phone screen edges and 24–32 px between major sections. Give the main task the first usable space on screen. Keep one dominant scroll area where possible and preserve space for the keyboard and bottom safe area. Use one main action per view or interaction state.

### Controls and navigation

- **Primary action:** A filled ink button on product surfaces or a light filled button on a dark stage. Use a short verb-led label, such as **Generate an idea**, **Continue**, or **Save entry**. Reserve a gold fill for the microphone and voice actions.
- **Secondary action:** An outline button for a clear alternative, or a quiet text action for things like Cancel or Skip. Icon-only controls need an accessible name.
- **Touch and keyboard:** Use a 44 px minimum tap area in the mobile UI. Keep focus visible, including on text fields. Use the same visual and keyboard behavior for equivalent controls.
- **Shape:** Use softly rounded rectangles for standard buttons and cards. Use pills for chips and compact status labels. Reserve circles for controls with a recognizable icon, like the mic or Close.
- **Unavailable features in development:** Keep them where creators expect to find them, including **Ideas** and **Create** in navigation. Use the existing **Coming soon** treatment and avoid opening an unfinished flow. Keep the landing page integrations showcase as a preview of future functionality.
- **Working and finished states:** Keep the control layout stable while busy. Show immediate textual feedback, confirm completion in context, and place retry next to the failure. Preserve draft text and captured audio where retry needs it.

### Motion and the assistant

- Resting screens are still. Avoid continuous floating, staggered card entrances, and count-ups on routine visits.
- Use the live waveform and timer during recording, the subtle avatar ring during a real wait, and a short confirmation when completing a meaningful action. Allow purposeful transitions when they help explain where something opened or went.
- As starting values, keep press and selection feedback around 120–160 ms and contextual transitions around 180–240 ms. Progress can loop only while the task is pending. Respect reduced motion and provide a text state for every meaningful change.
- Use the avatar as a compact cue when SocialSpark welcomes, guides, or talks to the creator. In first person, he can ask a thoughtful question, explain an idea, or offer help. The interface handles confirmations and errors in plain language. Avoid inserting the avatar into every card or repeating his message in nearby copy.

## Approved UI follow-up

1. Fix the shared sheet and make Journal voice-first, with reachable controls, editable transcripts, draft protection, and accessible focus.
2. Simplify Home around **Generate an idea** and **Record a journal entry**. Keep Ideas in navigation, keep unfinished destinations visible as **Coming soon**, and keep Brainstorm in the main navigation.
3. Update the landing page to show the journey from a real moment to a post idea. Keep the existing integrations showcase as a future preview.
4. Carry the same rules into onboarding, loaders, feedback, and Brainstorm. Keep unfinished features visible and identify their actual availability.

The type ranges, spacing, and transition durations are implementation starting points. Use them consistently and check them on a narrow phone before treating them as final.

## Design system enforcement

Use shared primitives and semantic tokens. Run npm run check:design, npm run lint, and npm run typecheck in the frontend. Prune resolved legacy findings with node scripts/check-design.mjs --prune. Approval from the product owner is required for rule and exception changes.

At repository setup, install .github/CODEOWNERS from the provided example with the actual product owner's handle. Require pull requests, Code Owner review, and the SocialSpark design guard status check on the default branch. Dismiss stale approvals and leave contributor and automation accounts out of bypass permissions.
