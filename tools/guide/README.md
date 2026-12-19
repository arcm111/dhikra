# Guide content tools

The purification and prayer guide (`app/src/main/assets/guide/`) is hand-written JSON whose evidence
is copied by script from a pinned hadith dataset, never typed in.

| File | Written by |
|---|---|
| `topics.json`, `sections/*.json` | hand (drafts, then reviewed) |
| `evidence.json` | `build_evidence.py` only |
| `tools/guide/content_report.md` | `validate_content.py` |

## Workflow

1. Find the hadith by its words (tashkeel and hamza forms don't matter):
   `python3 -I tools/guide/find.py bukhari "دعا باناء فافرغ على كفيه"` (or `all`, or `muslim,abudawud`).
   It prints the sunnah.com reference, the dataset id and al-Albani's grade (for the Sunan).
2. Cite it in a step: `collection`, `dataset_id` (the `id=` printed) and `sunnah_ref`, with the
   phrase that is the evidence as `excerpt_ar`. `"show": true` makes that phrase (cut from the source,
   with its tashkeel) the words shown on the step, for adhkar.
3. `python3 -I tools/guide/build_evidence.py` writes `evidence.json`. It fails on a wrong id, a
   reference that doesn't match the id, an empty text, or a Sunan hadith without an accepted grading
   by al-Albani (weak ones are refused).
4. `python3 -I tools/guide/validate_content.py` checks everything and writes the report;
   `--release` also fails on any step not `reviewed`.

5. Optional: `python3 -I tools/guide/link_hadeethenc.py` (online) matches the cited hadiths to
   HadeethEnc.com entries by wording and writes `hadeethenc_map.json`; run `build_evidence.py`
   again to fold the links in. Each link is shown in the report ("HadeethEnc <id>") for review.
   The app fetches an entry's explanation only when the user asks, after agreeing once.

Steps not `reviewed` ship with a «قيد المراجعة» (under review) badge, and steps without evidence
with «بلا دليل بعد»; the release build does not wait for them. `GuideTest` (unit tests) repeats the evidence checks on what the app bundles.

## Schema notes (beyond the brief)

- `ruling` may be `null` (no chip) where scholars differ; say so neutrally in `notes_ar`. `shart`
  (condition) is accepted besides fard, wajib, sunnah, mustahab, makruh, mubtil.
- A section with `"walkthrough": true` gets the one-step-per-screen mode; `"counter": true` opens
  its steps in the reader with the bead counter (each to its `repeat`), counts kept only meanwhile.
- `"table": "prayers" | "rawatib"` shows `rawatib.json` above a section's steps.
- A step's `"link": "qibla"` adds a button to the qibla compass.
- A step's `"figure": "salah.ruku"` shows that drawing (faceless outline figures on a dark panel):
  large in the step-by-step mode, small on its card. The drawings are in
  `app/src/main/java/.../ui/guide/GuideFigures.kt` (bones as SVG paths in a 120×120 box);
  `validate_content.py` fails on a name it doesn't have.
- Several `"show": true` excerpts of one step are shown joined (a text cut by an aside).
- Quran evidence is `{ "type": "quran", "verse_key": "5:6" }`; its text comes from the app's
  `quran.db` (Tanzil). Excerpts are matched against the Uthmani spelling without marks (e.g.
  `الصلوه`), so copy them from `find.py`-style output, not from memory.
- The dataset gives isnad and matn as one text, so evidence.json holds it whole (`text_ar`).

## Source

fawazahmed0/hadith-api (Unlicense), commit pinned in `common.py`; its Arabic text is mostly from
sunnah.com. Muslim's sunnah.com numbers come from the dataset's `arabicnumber` ("8.01" → `8a`).
