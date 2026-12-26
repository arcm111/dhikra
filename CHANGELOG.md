# Changelog

All notable changes to Dhikra. Versions follow the app's `versionName` (`versionCode` in brackets).

## Unreleased

### New

- **The main view, the day at a glance.** Under the header, the program
  followed on a card of its own (its sections, steps and about how long a day takes), then the
  sections due now («الآن»), a little more compact than before, then the others not done yet,
  in two cards like it, folded until tapped: those later today, and those whose time has passed. The program card opens the
  program on a screen of its own, with its sections by prayer time and «تعديل». The header's title
  is «برنامجي»; the program is changed from the menu («تغيير البرنامج»).
- **The main view, tidied.** The cards in the header and on the page share the same edges (on wide
  screens too), spacing, icon size and outline. On a phone on its side, the header scrolls
  with the page.
- **The day and its prayer, in the main view's header.** A card with the prayer going on and the hour it
  began, the Hijri date, the weekday and the moon in its phase; a bar filling towards the next
  prayer's hour (in orange in the last hour); and today's occasions (fasts too) or the next one and
  when it comes. It opens the calendar. The date is no longer under the program's name.
- **Progress in detail.** The progress card in the header no longer has the day/week/month/year bar:
  tapping it opens «تقدّمك», with the card and its periods, then today's sections by prayer time,
  each with its steps done (gold once finished), a tap opening the section.
- **The calendar, tidied.** One card with the month, its days and a key; an occasion, a recommended
  fast and missed prayers are each a dot under the day, today filled in green. The day picked shows what it
  holds right under the month, then the month's occasions.
- **The prayer tab, all of the prayer times.** The times page is merged into it: today's times with
  their alerts, and the gear to their settings (a page of their own). The city is under the title:
  tapped, it changes, or adds others to look at (a card each in the header, swiped). The compass is beside
  the menu, and fills the screen. The calendar is no longer on it.
- **The prayers at a glance, on the prayer tab.** The prayers left to make up, how early today's
  were, and today's five prayers each on its time split in thirds, a dot where it was prayed.
  Tapping it opens the calendar.
- **Prayer timing by thirds.** The «توقيت الصلاة» widget no longer sorts prayers into «أول الوقت /
  في الوقت / متأخرة»: its chart runs from the time's start through its thirds to its end, each
  prayer's dot in the green of its third (the lighter the earlier), and on top how many fell in each
  third, and how many were missed.
- **The floating recitation box, as the counter's.** The surah's name only, then three lines of its
  text, each ayah closed by its number's rosette: the line recited in focus, the ones about it
  fading, the text gliding on line by line. Stop is the × on top.
- **Quran reader.** Its surah's name centred on top; closing a surah opened from the Quran tab goes
  back to the tab (with its green header). The surahs' side bar lights the letter the list is at,
  large beside it while scrolling; the order is an icon beside the search.
- **Light bar at the bottom** of the main view.
- **Status bar icons** stay light on every page with a green header, whatever page came before.
- **Back to the section from a finished floating counter.** Once a step's count is reached, its
  floating counter turns gold with a return arrow: a tap opens the section to go on.
- **Step count right to left.** In Arabic, the section's «٥/٩» (shown when there are too many steps
  for their boxes) reads right to left, the count on the right.
- **Follow a recitation from the microphone.** The listen button now asks what to listen to: the
  microphone (a recitation heard around the phone, or your own; only its permission is asked) or
  the apps, as before. The reader no longer has a button back to the surahs: Back goes there.
- **Reminders are ayat.** A new reminder is a Quran passage of up to eight ayat, picked as its first
  ayah and how many from it (two lists); no «the whole surah», no description. The notification
  shows the ayat alone. Their cards look like a section's steps, with a bell on a gold box; the
  app's own ones have no «copy to change» (the debug app, for now, lets them be edited).
- **One search box everywhere.** The same lower, softly rounded box on every page, header and popup.
- **Editing on a screen of its own.** «تعديل» opens the program over the whole screen: its card, then
  every prayer time one under the other, its name and time over its sections and a tile to add one.
  Cancel puts everything back; save (or back) keeps it. A section opens full screen too, its steps
  numbered on a timeline as in the section, saved from the top: its name, icon, time and description
  are asked for then. Its bar, on the app's green, has five kinds: a single item, several, a title, a
  message and a subsection; a single item or several open their kinds (Quran, dhikr, du'a, task)
  in the bar itself; one picked, its drawer rises in the bar's place, on the same green, with the
  section's own cards: a tap unfolds one, all it reads and «أضف إلى القسم». «+» beside the search
  writes a new one, on the reader's night; it then waits first in its drawer, unfolded.
- **A simpler section editor.** Its steps look as they do in the section, each with ⠿ dots to drag it
  by. Under them, a bar of what can be added: Quran, dhikr, dua, groups, a task, a heading, a message,
  a subsection. A tap on one opens a drawer of its cards, in alphabetical order (then Hisn al-Muslim's
  and the surahs), with a search under them and «+» to write a new one. Tap a card to add it at the
  end, or hold it and drop it where it goes. Drag a step onto the bin to take it out of the section
  (with Undo); tap it for its editor, whose ⋮ menu has the rest (duplicate, move to top, group...).
- **The prayers in every program.** The section after each prayer starts with the prayer itself, to
  check off: in the three built-in programs, in your own ones that did not have it, and in those you
  import. Nothing else in them changes. A new program starts with a section after each of the five
  prayers, with only the prayer in it.
- **One prayer for all your programs.** Check a prayer off in one program and it is checked off in all
  of them, the one you switch to too: whichever you follow, the day's record is the same.
- **How early you pray.** When you check a prayer off is kept, against its time: early in its time
  (its first half hour, and first quarter), on time (before half its time has passed) or delayed.
  The new widget «توقيت الصلاة» draws it as a line over the day, the week, the month or the year, with
  the period's overall timing. Kept on the phone only, from the day you update.
- **Missed prayers.** A prayer still unchecked when its time ends is kept as missed. Its day has a red
  dot in the calendar; tap the day, then each prayer once you have made
  it up. Kept on the phone only, from the day you update.
- **Follow a recitation.** Play a recitation in your browser or another app and tap the sound waves
  in the Quran: the surah opens where it is being recited, its ayah lit and in it the word being
  said, and the pages turn with it, on to the next surah. Turn a page yourself and it waits for you to go back. The recognition runs on
  the phone: only other apps' sound is heard, and nothing is saved or sent. Needs Android 10, and an
  app that lets its sound be heard. Choose the app to listen to when you start
  (or all of them), and tap its name in the strip while listening to change it.

- **The ayah over your other apps.** Leave the app while it follows a recitation and the ayah being
  recited floats over the app playing it: its surah and number, the word being said lit, scrolling on
  to the next ayah. Make its text larger or smaller, drag it out of the way, go back to the app, or
  stop. It needs the permission to show over other apps, and can be turned off in Settings.
- **Pause and play the recitation from Dhikra.** The floating ayah and the Quran reader have a button
  that pauses the app playing the recitation, and plays it again. It works as a headset's button does,
  and leaves alone an app other than the one you chose.
- **Build a section by drag and drop.** A new section starts empty: tap + and a list opens under it,
  with one search over your library, Hisn al-Muslim and whole surahs. Tap + to add, or hold an item
  and drag it to its place. Tap several to gather them in a basket: set one count for all or one for
  each, group them under a title, and add or drag them in together. Sections you already have are
  edited the same way.
- **The counter follows you.** Leave the app while counting and the counter goes on floating over
  your other apps, then gives way to the full screen when you come back. It needs the permission to
  show over other apps, and can be turned off in Settings.

### Changed

- **Collections.** Your favourites are now the first of the sections, and the row of texts opened last
  is gone.

### Fixed

- **Qibla compass, indoors.** Changing the saved location moves the compass's map to it at once.

## 1.2 (3) — 2026-12-06

### New

- **The Holy Quran.** A full mushaf reader: find a surah by name or number (sorted by letter or by
  number), continue where you left off, and bookmark pages.
- **Qibla compass.** The direction and distance to Makkah, how far to turn, and how well the
  compass is working (calibrate with a figure 8, or with the sun). Without a compass, the sun
  guides you: the time it stands toward the qibla, and the time shadows point to it.
- **Indoor qibla.** Indoors, where wiring and steel disturb a compass, save your places (home,
  mosque, work) and align the phone once — with a wall picked on a map of building outlines or a
  satellite image, or with a known qibla such as the prayer mat; the gyroscope then keeps the
  direction. The internet and location are used only while setting up a place, and the location
  permission can be given up from the compass once done.
- **Adhkar and du'a** from «Hisn al-Muslim»: browse and search by occasion or text, and add any
  dhikr to your favourites or to a section of your program.
- **Purification and prayer guide.** Wudu, ghusl, tayammum, wiping over khuffs, the prayer's
  conditions, pillars and steps, prostration of forgetfulness, the rawatib, witr, qiyam al-layl,
  Jumu'ah and istikhara — step by step, each with its ruling and its evidence from the Quran and
  hadith (with grading). Follow the steps one by one, bookmark, search, copy and share, and, if
  you allow it, fetch a hadith's explanation from HadeethEnc.com. Steps still being reviewed are
  marked «Under review».
- **Occasions in the calendar.** The Islamic year's occasions and the recommended fasts are marked
  on the calendar, with this month's and the coming occasions listed. Expected dates (set by moon
  sighting) are marked as such, and occasions not all Muslims observe can be hidden.
- **Occasion reminders**, the evening before each occasion.
- **Adjust the Hijri date** by a day, where the month begins earlier or later by moon sighting.
- **Daily counter over the lock screen.** While the counter is open, a screen that sleeps by itself
  wakes back onto it, still locked, to carry on counting.

### Improved

- **Floating counter** can be tucked away at the edge of the screen, and brought back with a tap.
- **Grouped notifications:** several Dhikra reminders at once are gathered into one.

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
