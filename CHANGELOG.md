# Changelog

All notable changes to Dhikra. Versions follow the app's `versionName` (`versionCode` in brackets).

## 1.1 (2) — 2026-11-28

### New

- **Main view, refocused.** Three cards at the top: what to do *now*, what comes *next*, and the
  sections whose time has passed but are *not finished yet* (folded until opened).
- **Progress over time.** The progress card switches between the day, the week, the month and the
  year, with a small chart of each day (or month). Every day's progress is kept on the phone.
- **Program tab.** The program is shown read-only, with an *Edit* button floating in the corner.
  A bar of prayer times sits on top (the current one marked in gold); swipe up and down to move
  between them. Finished sections are gold-tinted with a green edge, the section whose time has
  come glows softly in green, the rest wait in grey.
- **The day follows the prayers.** A program's day now runs from Fajr to the next Fajr: night
  sections (such as Qiyam al-Layl) belong to the day they follow. If the day turns while you are
  in a section, you can finish it; the app moves on to the new day once you leave.
- **Calendar.** A Hijri (Umm al-Qura) calendar with the Gregorian dates, from the main menu: swipe
  between months, or tap the month to pick another.
- **Reminders collection.** The random reminders now live in their own place in the library
  («Reminders»), apart from the other texts. A Quran reminder can start from any word of its first
  ayah, and is titled by its surah and ayat.
- **Each program has its own library.** Editing a text in your own program no longer changes the
  built-in program. New programs start with a copy of the built-in library.
- **Share and import Dhikra files.** Share your program, your favourites, your reminders, or any
  library texts as a `.dhikra` file; importing shows what is new and lets you choose what to keep
  when something differs.
- **Library viewer.** Any library text or group opens full screen to read, share or edit.
- **Favourites** open on their own in the reading view (read-only, nothing to check off), and are
  switched between Quran, du'a and dhikr from a bar at the bottom.
- **Group editing in place**, from the full-screen reader: the group's texts, order, repetitions and
  how many are required, next to the text itself.
- **Reset a section's progress** from its menu.
- **About** screen, with credits.

### Improved

- **Prayer card.** The day's line now zooms in on Fajr–Isha (the night squeezed at its ends), shows
  the next day's times after Isha, and lights the time left until the next prayer — the same span
  the countdown counts down. The current prayer's elapsed time is shown too.
- **Prayer-time widget.** More readable, compact (fits one row), a live countdown in the last hour,
  and the same zoomed line as the app.
- **Calendar widget.** Full weekday names, larger and clearer dates, and a month picker.
- **Prayer-end reminder** (30 minutes before a prayer's time ends) is now about the prayer itself,
  and only comes if that prayer's step is not checked off yet. Its setting moved to the prayer
  times' settings.
- **Random reminders** can have their own sound, and are spread evenly over your chosen hours.
- **Reading view.** The text is centred (du'a and dhikr in bold), long notes fold, the opening line
  (basmala, isti'adha) shows on the first page only, and a group's position reads right to left.
- **Library** texts and groups are sorted by title.
- **Cleaner screens.** Settings, prayer times, the calendar, the editor, the library screens and
  the section view open as clean pages, without a green bar. Settings are all on one page.
- **Popups** share one header and a full-width row of buttons; text fields are lighter and uniform.
- **Section reminders** read right to left in Arabic.
- **Prayer times** require a city (chosen once), so every time shown is right for you.

### Removed

- The hadith collection: hadiths used by a program became notes in it.
- «Continue yesterday's program»: a section still open when the day ends simply goes on.

### Fixed

- The «Import» button of the import review could not be pressed.
- Random reminders crowded together near the end of the day.
- The status-bar icons were dark over the reading view's dark background.
- Small layout fixes (overlapping prayer times on the line, the prayer bar's height, and more).

## 1.0 (1) — 2026-11-20

First release.
