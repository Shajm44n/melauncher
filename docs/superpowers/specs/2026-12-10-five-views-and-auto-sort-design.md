# Five views and apps sorted for you — design

Approved by the user on 2026-12-10 from the mockups on the private canvas
"Spaces – five views" (https://claude.ai/artifact/63dsvb6Ksm8mu3coizgUN4): "implement and update app".

## Intent
Every built-in Space must feel like a different phone (look and feel, less distraction),
and setting up must be no hassle: Spaces fills each Space with the right apps itself.

## Goals
1. Five Spaces, five views. Focus and Sleep no longer share Black text: Sleep gets a new
   **Night** view (StandBy-like bedside clock).
2. Each view restyled to its mockup:
   - **Work · Desk (Monochrome):** left-aligned large clock, "Social apps pause N s" chip when the
     Space pauses social apps, light tiles with line glyphs, icon dock, search pill with a glass icon.
   - **Family · Glass:** photo/art backdrop, Space name as a glass pill, "Work mail hidden" chip,
     pinned apps as a 2-column grid of large glass tiles (glyph + label), word dock, glass search.
   - **Daily routine · Art + clock:** as today (search on top, serif clock, spaced words), search
     pill gets the glass icon.
   - **Focus · Black text:** a countdown ring for the Focus session, "left · ends HH:MM", a line that
     notifications are held (when quiet), three apps as large words, "end focus early" (returns to
     the Space you came from); when time is up: "Focus done" and "back to <Space>".
   - **Sleep · Night (new):** dim amber on near-black, huge stacked hour/minute clock, next alarm
     ("Alarm 6:45 · 7 h 57 min of sleep") from the system alarm, a line on who can still reach you,
     up to three big app buttons, phone only in the dock, swipe up for search.
3. **Apps sorted for you.** First run asks once for Usage access ("Let Spaces learn which apps you
   use when"; Skip allowed), then shows "Your apps, sorted" per Space and "Looks good".
   - Last 7 days of foreground time, by local time slot: Work = weekdays 9–18;
     Family = weekday evenings 18–22 and weekends 9–22; Daily routine = 5–9; Sleep = 22–5.
   - Work: top 4 work-slot apps, not social/video/game. Focus: top 3 of those that are productivity.
     Family: top 4 evening/weekend apps. Daily routine: top 4 morning apps. Sleep: up to 3 night
     apps that are audio or the clock.
   - Without usage access (or with too little data for a Space), that Space keeps its role-based
     defaults (today's behaviour), so setup always works.

## Non-goals
Automatic switching by time (stage 3); widgets; contacts or calendar access; Play Store work.

## Anti-goals
Any extra permission prompt beyond the one Usage access step; invented data on screen.

## Approaches
- A. Ask for Usage access once in first run, fall back to roles — **picked by the user**.
- B. Categories only, no permission — rejected by the user's pick (rougher results).

## Constraints
Kotlin + Compose; existing ThemeId/HomeTheme structure; per-Space search and tap-to-close stay.
Focus timer length: Space.focusMinutes (Focus preset 50; 0 = no timer).

## Left to the builder (calls made)
- First run becomes: Home → Pick Spaces → Usage access → Your apps, sorted. The "each Space its
  own look" preview step is dropped to keep setup short (the sorted step names each Space).
- Setup copy says "Change them any time in each Space's settings" (no long-press-to-move yet).
- End of Focus does not switch by itself (that is automatic switching, stage 3).
