# Kadan — Design System

> Kadan Ember · Proposed v1.0 · Cross-platform visual specification

## 1. Product identity

Kadan is a productivity companion that helps people turn intention into action. Its personality is energetic, confident, approachable, and focused. Preserve the existing cat mascot and orange rebranding. The mascot supports the experience rather than dominating it.

## 2. Art direction

Dark Luminous UI: warm, localized illumination inside dark surfaces, inspired by the supplied light-and-shadow card reference. Light should feel directional and contained, not like a generic gradient overlay. Combine editorial typography, restrained depth, generous whitespace, and clear information hierarchy.

Do not imitate the reference literally. Translate its lighting principles into Kadan's own identity.

## 3. Official dark tokens (v3.2.3-snapshot.1)

Dark mode is 90% neutral charcoal and 10% Ember orange. The palette below is the source of truth and is implemented as `EmberTokens` in `ui/theme/Color.kt`. Feature screens must reference these tokens, never local hex values.

| Token | Value | Purpose |
|---|---|---|
| background | #101014 | Main dark canvas |
| surface | #19191F | Standard card |
| surface-raised | #23232B | Elevated surface, sheets, nav bar |
| primary | #FF7835 | Brand accent, for emphasis only |
| accent-pressed | #E85D1F | Gradient end for buttons and accents |
| ember | #C34B18 | Deep illumination inside glows, never small text |
| accent-soft | #FFA26B | Soft accent label/icon on charcoal |
| on-accent | #2A1508 | Text and icons drawn on top of orange fills |
| text-primary | #F5F5F7 | Main text |
| text-secondary | #A1A1AA | Supporting text |
| border | #2E2E36 | Subtle separation |
| success | #75C99A | Completed state |
| danger | #F07878 | Destructive state |

Orange marks active state, primary CTA, progress and highlight only. Cards, sheets, navigation and list rows stay neutral charcoal. Do not paint a surface orange just to carry it; use it for one focal element per viewport.

### Token rules

- White on #FF7835 reaches only 2.4:1. Any text, icon or check inside an orange fill uses `on-accent` (6.6:1 on primary, 4.9:1 on accent-pressed).
- Comparisons of secondary or decorative content on charcoal use `text-secondary`; never lower it below #A1A1AA.
- Light mode keeps warm off-white surfaces and is not an inverted copy of dark. Stage 3 does not change it.
- Semantic colors (success, danger) carry meaning only. They are not decoration.
- Heatmap and progress ramps stay on the Ember hue: neutral raised step, then progressively brighter orange. Brown-shifted steps are not allowed.

Use semantic tokens rather than hardcoded colors in feature screens. Provide light and dark theme tokens separately; light mode should use warm off-white surfaces and restrained orange accents, not inverted glow effects.

## 4. Typography and layout

- Typography (v3.2.3-snapshot.1): Fredoka heading/large numerals/streak, Manrope UI, Sentient only Knote editor/reading. Local fonts + licenses in assets/licenses; centralized tokens in ui/theme/Type.kt, scalable sp text.
- Suggested sizes: display 32–40, heading 24, section 18–20, body 15–16, metadata 12–13 logical units.
- Use tabular numerals for timers and statistics.
- Spacing scale: 4, 8, 12, 16, 20, 24, 32, 40, 48.
- Radius scale: 12 for controls, 18 for standard cards, 24–28 for featured cards; pill shapes only where meaningful.
- Mobile: single-column content with optional two-column compact cards. Desktop: responsive sidebar and content grid; do not simply stretch mobile screens.
- Respect safe areas, keyboard navigation, text scaling, and platform touch targets (48dp Android, 44pt iOS).

## 5. Luminous surface recipe

Build a reusable LuminousCard primitive with these layers, back to front:

1. Opaque charcoal base.
2. Broad warm radial falloff, anchored at one edge or corner.
3. Smaller, brighter accent-soft hotspot near that edge.
4. Subtle inner edge highlight and optional static fine grain.
5. Foreground content, unaffected by blur.

Example gradient stops (normalized): 0.00 accent-soft, 0.15 primary, 0.38 ember, 0.72 dark warm surface, 1.00 base. The glow uses ember (#C34B18) at low alpha, never a brown surface wash. Reduce intensity or move the hotspot outside the bounds until text contrast passes. This is a starting recipe, not a mandatory gradient for every card.

Clip lighting to the card. Avoid large external shadows, white outlines, rainbow gradients, and uniform neon borders. Use one dominant light source per surface. Keep most of the card dark. Limit strong illumination to one or two focal elements per viewport.

Expose variants: `neutral`, `ember`, `active`, `completed`, with parameters for light origin, intensity, and radius. Neutral cards should have no decorative glow.

## 6. Components

| Component | Visual treatment | Behavior |
|---|---|---|
| FocusCard | Featured ember light from bottom, clear timer | Start, resume, stop; active state is unmistakable |
| ProgressCard | Restrained corner light, large percentage | Accurate progress and completed/total label |
| StreakCard | Warm highlight, compact chart | Accessible day labels and values |
| KnoteCard | Quiet surface, optional small lit accent | Preview and quick capture |
| TaskRow | Neutral surface, clear checkbox | Complete, edit, reorder where supported |
| AmbientButton | Solid orange primary with on-accent ink, or neutral secondary | Press, focus, disabled, loading states |
| Navigation | Charcoal bar, orange pill only for the active destination | Clear active destination; preserve native back behavior |
| Dialog / Sheet | Opaque elevated surface | Clear actions, accessible dismissal |

Icons: Font Awesome Free regular (navigation/secondary) + solid (active/primary/status) via KadanIcons registry. Reserve custom 3D mascot artwork for onboarding, meaningful empty states, and celebrations. Avoid decorative oversized icons in everyday task lists.

## 7. Screen direction

### Home
Prioritize today's tasks and the next meaningful action. One featured FocusCard, compact progress/streak summaries, then a clean task list. Do not turn the dashboard into a wall of equally prominent cards.

### Focus session
The timer is the hero. Keep controls and session status visible. Active lighting may gently breathe; pause decorative motion when backgrounded or reduced motion is enabled. Never imply a session is complete before the native core confirms it.

### Tasks and calendar
Use neutral surfaces, strong alignment, clear date hierarchy, and compact interaction patterns. Orange marks selection or priority, not every row.

### Knote
Reading and writing come first. Keep the editor quiet and free of distracting glow.

### Desktop
Use a responsive workspace with sidebar navigation, task/content area, and optional contextual panel. Support keyboard shortcuts and visible focus states. Maintain the same brand tokens, not necessarily identical mobile layouts.

## 8. Motion

- Press feedback: 100–150 ms; ordinary transitions: 180–280 ms; expressive transitions: 300–450 ms.
- Prefer opacity and transform animations; use spring motion selectively.
- No perpetual decorative animation on ordinary screens.
- Respect reduced-motion preferences. Never flash or pulse rapidly.
- Do not let animation delay task completion or navigation.

## 9. Implementation guidance

- Existing Android Compose: use custom Canvas/Brush radial gradients, clipping, and reusable composables; avoid unnecessary dependency changes.
- Future React Native: use shared TypeScript tokens, Skia where advanced rendering is justified, Reanimated for motion, and Gesture Handler where needed. Start with simple rendering before adding shaders.
- Desktop React: CSS layered radial gradients, pseudo-elements, and optional Motion. Tauri is a candidate runtime, not a design requirement.
- Keep Kotlin native services, alarms, blockers, widgets, and persistence intact during UI work. iOS requires its own supported native implementations.
- Share semantic tokens and platform-independent logic; do not assume every UI component can be shared across mobile and desktop.
- Avoid per-frame allocations, unnecessary blur layers, and costly full-screen effects. Profile on real target devices.

## 10. Accessibility and quality gates

- Target WCAG AA contrast: 4.5:1 for normal text, 3:1 for large text and relevant non-text controls. Check contrast over the brightest part of gradients.
- Do not communicate status by color alone. Provide labels, icons, or other cues.
- Support screen readers, large text, reduced motion, keyboard focus, and empty/error/loading states.
- Verify small and large mobile layouts, desktop resizing, and both themes where implemented.
- Benchmark scrolling, startup, and focus-session behavior against the existing build. Do not claim performance improvements without measurements.
- Preserve existing functionality and data; test native integration before release.

## 11. Instructions for coding agents

Read this file before creating or modifying UI. Inspect existing architecture and brand assets first. Reuse existing tokens and primitives where compatible. Build a small component showcase with neutral and luminous variants before redesigning screens. Compare screenshots against the reference principles and test on target devices. Do not rewrite the application, add major dependencies, or migrate frameworks solely to implement this design without owner approval.

Reject generic Material-style defaults, AI dashboard clutter, excessive glassmorphism, random gradients, unnecessary animation, and decoration that competes with tasks. Prefer clarity over spectacle.

When reporting work, identify changed components, screenshots or visual evidence, tests performed, unresolved limitations, and deviations from this specification.
