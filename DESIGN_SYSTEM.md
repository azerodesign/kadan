# Design System 3 · Snapshot 6

DESIGN.md remains the visual authority. Use the semantic Material color scheme and LocalAppearance for contrast, glass and art treatment. Fredoka carries headings and metrics, Manrope controls, Sentient long notes. Keep danger explicit and separate from ordinary disclosure controls.

ExperienceControls.kt implements shared actions, choices, badges and grouped surfaces. KadanSettingsSheet retains its entry point but opens full screen. Preserve back navigation, swipe routes and IME behavior when adding a destination. ThemePicker draws miniature screens from each actual palette. WidgetOptions hosts RemoteViews without dispatching its pending intents. Launcher dimensions can differ from the preview.

ProfileBanner uses local Experience Kit art. The banner selection stays on this device. LocalOverview counts completed records and days on this device. No focus total is inferred from running timers. A theme change must preserve the route. Production acceptance requires reading with enlarged text, small screens, gesture and three-button insets, TalkBack and both launcher styles.
