# SocialSpark UI instructions

Read [PRODUCT-DESIGN.md](PRODUCT-DESIGN.md) before changing the frontend. Use shared components in `socialspark-frontend/components/ui` and semantic tokens in `app/globals.css`. Review narrow mobile layouts, keyboard focus, reduced motion, and loading and failure states. Keep development previews visible with their documented availability.

Run `npm run check:design`, `npm run lint`, and `npm run typecheck` from `socialspark-frontend`. Fix new design findings at the source. The existing baseline can only be pruned when an implementation removes findings.

Get the product owner's explicit approval before changing the design brief, visual system rules, exception baseline, design checker or workflow, or repository ownership rules. A feature request is authorization to implement the feature using the design system.
