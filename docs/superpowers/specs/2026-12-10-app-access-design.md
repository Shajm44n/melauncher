# Per-Space ways of opening apps — design

Asked: "each space should have a different way of accessing the apps. One can be spiral one, line scroll another
add drawer etc etc. find what suits the space use case."

## Idea
How you reach the full app list becomes part of a Space's personality, separate from its look (theme). Swipe up on
home (or tap the search bar) opens the Space's style. Every style is drawn in the Space's theme colours and fonts.
Typing a name always works: the search field sits at the top of every style except the wheel, and once something is
typed, results show as a plain list. Hidden apps still only appear when their full name is typed.

## Styles (`Space.appAccess: AppAccess?`, null = the Space's default)

| Style | What it is | Default for | Why |
|---|---|---|---|
| LIST | Line scroll A–Z, letter headers, an A–Z rail on the right to jump | Work | You know what you want; find it by name, fast |
| DRAWER | A sheet slides up over home: grid of big icons with names | Family, Travel | Familiar to anyone in the family who picks up the phone |
| SPIRAL | Apps along a spiral, home apps at the centre; drag around (or up/down) to wind it | Daily routine | Playful, matches the art clock; a calm start to the day |
| SEARCH | Only a search field and the keyboard; nothing to browse | Focus, Detox | No scrolling, so no drifting into apps |
| WHEEL | A vertical wheel, one big name in the centre; flick to turn, tap to open | Sleep, Workout | Easy one-handed in the dark or mid-workout |
| TILES | Two big tiles per row, large names | Drive | Big targets, read at a glance |

Custom Spaces default by theme: Black text → LIST, Glass → DRAWER, Art → SPIRAL, Night → WHEEL, Mono → LIST.

## Editor
Look section: "Open apps as" with a chip per style and one line saying what it is.

## Order
All styles list the Space's visible apps by name. The spiral puts the Space's home apps first (at the centre).

## Limits
The style changes only the launcher's own app list; the phone's recents and settings are unchanged.
