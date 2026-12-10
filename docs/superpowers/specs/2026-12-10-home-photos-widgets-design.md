# Home, photos and widgets

**Asked:** rename Family to something kinder to people without one; make it feel like home with photos from the gallery; widgets in some screens.

## Decisions
- **Name:** Home (chosen by the user). The preset id stays `family` so rules, backups and analytics keep working. Schema 3 renames the Space only if it is still called "Family", and switches its look only if it is still Glass.
- **Hearth look** (`ThemeId.HEARTH`): greeting by hour, time and date, warm frosted panels, people apps as 66 dp round buttons, dock, search. Sections rise in one after another when the Space opens.
- **Photos** (`Space.photos`, up to 12): Android's photo picker (no storage permission), copied into app storage at screen size. Slideshow: 9 s per photo, 1.6 s cross-fade, zoom 1.08 → 1.16 with a drift per photo, tilt parallax, warm veil for legibility. Only the showing and next photo are in memory. The first photo is the lock-screen wallpaper. Photos are kept by pruning and carried in backups.
- **No photos:** a drawn golden-hour scene: low sun, three hills with lit windows, fireflies.
- **Widgets** (`Space.widgets`, up to 4): our own `AppWidgetHost`. Our picker lists home-screen widgets for every profile, grouped by app, with a preview and grid size. Binding uses `bindAppWidgetIdIfAllowed`, else Android's bind dialog; widgets with a configure activity get it. Heights Small 120, Medium 190, Large 270 dp. The widgets take the free middle of home and scroll if they don't fit.
- **Where widgets show:** Hearth, Glass, Monochrome, Art, Frosted. Not Black text or Night: those looks exist for fewer distractions.
- Unused widget ids are freed on start; removing a widget frees its id at once.
