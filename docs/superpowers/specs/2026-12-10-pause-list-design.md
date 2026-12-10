# Pause list you can see and change (short design)

**Why:** Work's home chip says "Social apps pause 3 s", but which apps that means is a hidden built-in list
(Instagram, Facebook, TikTok, X, Snapchat, YouTube, Reddit). WhatsApp isn't on it, so it opened at once, and the
only place to change the pause is under "More options" without showing that list. The user asked for a way to
customise it.

**Goals:** what pauses is visible and editable in one place; the chip names the apps and leads there; adding a
messenger is one tap. **Non-goals:** pausing launches from notifications or other apps (not possible for a launcher).
**Anti-goal:** a chip or list that claims an app pauses when it doesn't, or the reverse.

**Approaches considered:** (1) add WhatsApp to the hidden social list: still hidden, and wrong for people who work
in WhatsApp; (2) drop the social group and store only explicit apps: newly installed social apps would stop being
caught; (3, chosen) keep the group live until the user edits the list, then turn it into explicit apps, so removing
one works and the list shows exactly what pauses.

**Design (user approved the proposal):**
- Space editor: "Pause before opening" moves out of More options. It lists every app that pauses: explicit apps plus
  installed apps of the Space's pause groups. Removing a group app turns the group into explicit apps, minus that one.
  Installed messengers (WhatsApp, Telegram, Signal, Messenger) not yet paused show as "Pause WhatsApp too". Length
  slider stays.
- Home chip (Work's Mono theme): names the apps that pause ("Instagram, YouTube +2 pause 3 s"), hidden when none,
  tap opens the Space editor.
- Messengers stay off Work's default list (builder's call, stated to the user; one tap to add).
