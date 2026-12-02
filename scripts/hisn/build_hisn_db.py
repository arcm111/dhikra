#!/usr/bin/env python3
"""
Builds app/src/main/assets/hisn.db — Hisn al-Muslim (حصن المسلم, by Sa'id ibn Wahf al-Qahtani) for
the app's library of adhkar and du'a by occasion — from the HisnElmoslem app's database
(muslimpack/HisnElmoslem_App, GPL-3.0, see LICENSE-HisnElmoslem here):

    curl -L -o hisn_elmoslem.db \\
      https://raw.githubusercontent.com/muslimpack/HisnElmoslem_App/<COMMIT>/hisnelmoslem/assets/db/hisn_elmoslem.db
    python3 -I scripts/hisn/build_hisn_db.py hisn_elmoslem.db

Kept: the chapters (occasions) and their texts — count, virtue, source and grading — without the
audio, the author's introduction left out. Each chapter is put under one of THEMES (by purpose).
The Quran passages the source names by reference (QuranText[(sura:from:to),…]) are written out from
the app's own Quran text (assets/quran.db). A text is typed: Quran (wholly a passage), du'a (it asks:
«اللهم», «ربنا», «رب…»), else dhikr.
"""
import re
import sqlite3
import sys
import unicodedata
from pathlib import Path

SOURCE_COMMIT = "1a2d45bfbdc572482ecaf72f358fe7f787cde294"
ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "app/src/main/assets/hisn.db"
QURAN = ROOT / "app/src/main/assets/quran.db"

# The themes, in order: (key, Arabic, English, the source's chapter ids).
THEMES = [
    ("day", "الصباح والمساء والنوم", "Morning, evening and sleep", [3, 29, 30, 31, 32, 33, 34, 110, 111]),
    ("prayer", "الصلاة", "Prayer", [17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 35, 36]),
    ("home", "البيت والمسجد", "Home and mosque", [12, 13, 14, 15, 16]),
    ("purity", "الطهارة واللباس", "Purity and clothing", [4, 5, 6, 7, 8, 9, 10, 11]),
    ("food", "الطعام والصيام", "Food and fasting", [68, 69, 70, 71, 72, 73, 74, 75, 76]),
    ("travel", "السفر والطريق", "Travel and the road", [95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105]),
    ("dhikr", "الذكر والاستغفار", "Remembrance and forgiveness", [2, 47, 129, 130, 131, 107, 132]),
    ("distress", "الهم والكرب", "Worry and hardship", [37, 38, 39, 40, 41, 42, 44, 46, 49, 56]),
    ("protection", "التحصين والرقية", "Protection", [43, 45, 48, 51, 88, 92, 94, 125, 126, 128]),
    ("illness", "المرض والموت", "Illness and death", [52, 53, 54, 55, 133, 57, 58, 59, 60, 61, 62, 83, 124]),
    ("nature", "المطر والطبيعة", "Rain and nature", [63, 64, 65, 134, 135, 66, 67]),
    ("family", "الأسرة والمناسبات", "Family and occasions", [50, 79, 80, 81, 106, 122, 123]),
    ("people", "المجالس والمعاملة", "Company and dealings", [77, 78, 82, 84, 85, 86, 87, 89, 90, 91, 93, 108, 109, 112, 113, 114]),
    ("hajj", "الحج والعمرة", "Hajj and Umrah", [115, 116, 117, 118, 119, 120, 121, 127]),
]
LEFT_OUT = {1}  # the author's introduction

QURAN_REF = re.compile(r"QuranText\[([^\]]*)\]")
BASMALA_WORDS = 4


def bare(text: str) -> str:
    """A text as the app searches it (ArabicText.searchKey): no marks or tatweel, the alif, hamza,
    ta marbuta and alif maqsura forms made one, digits Latin, spaces single."""
    out = []
    for c in (text or "").lower():
        if c == "ـ" or unicodedata.category(c) == "Mn":
            continue
        if c.isdigit():
            c = str(unicodedata.digit(c, 0)) if unicodedata.digit(c, None) is not None else c
        out.append({"أ": "ا", "إ": "ا", "آ": "ا", "ٱ": "ا", "ة": "ه", "ى": "ي", "ؤ": "و", "ئ": "ي"}.get(c, c))
    return re.sub(r"\s+", " ", "".join(out)).strip()


def quran_text(quran, refs: str, inline: bool) -> str:
    """The passages of «(sura:from:to),…»: each ayah followed by its number «(n)» (a whole surah
    opening on its basmala, on a line of its own); [inline]: within other words, in ﴿…﴾."""
    parts = []
    for sura, first, last in re.findall(r"\((\d+):(\d+):(\d+)\)", refs):
        sura, first, last = int(sura), int(first), int(last)
        rows = quran.execute("SELECT aya, text FROM ayah WHERE sura = ? AND aya BETWEEN ? AND ? ORDER BY aya", (sura, first, last)).fetchall()
        if len(rows) != last - first + 1:
            sys.exit(f"Quran passage {sura}:{first}-{last} not found")
        ayat = []
        basmala = ""
        for aya, text in rows:
            if aya == 1 and sura not in (1, 9):
                words = text.split(" ")
                basmala, text = " ".join(words[:BASMALA_WORDS]), " ".join(words[BASMALA_WORDS:])
            ayat.append(f"{text} ({aya})")
        body = " ".join(ayat)
        if inline:
            parts.append("﴿" + body + "﴾")
        else:
            parts.append((basmala + "\n" if basmala else "") + body)
    return ("\n\n" if not inline else " ").join(parts)


def type_of(content: str, quran_only: bool) -> str:
    if quran_only:
        return "quran"
    b = bare(content).strip()
    asks = b.startswith("ربنا") or b.startswith("رب ") or "اللهم" in b[:120]
    return "dua" if asks else "dhikr"


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    src = sqlite3.connect(f"file:{sys.argv[1]}?mode=ro", uri=True)
    quran = sqlite3.connect(f"file:{QURAN}?mode=ro", uri=True)
    themed = {cid: key for key, _, _, ids in THEMES for cid in ids}
    chapters = src.execute('SELECT id, "order", name FROM titles ORDER BY "order"').fetchall()
    missing = [(cid, name) for cid, _, name in chapters if cid not in themed and cid not in LEFT_OUT]
    if missing:
        sys.exit(f"chapters without a theme: {missing}")

    OUT.unlink(missing_ok=True)
    out = sqlite3.connect(OUT)
    out.executescript("""
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE theme (id INTEGER PRIMARY KEY, key TEXT NOT NULL, name_ar TEXT NOT NULL, name_en TEXT NOT NULL);
        CREATE TABLE chapter (id INTEGER PRIMARY KEY, theme INTEGER NOT NULL, ord INTEGER NOT NULL, name TEXT NOT NULL, search TEXT NOT NULL);
        CREATE TABLE text (id INTEGER PRIMARY KEY, chapter INTEGER NOT NULL, ord INTEGER NOT NULL, type TEXT NOT NULL,
            content TEXT NOT NULL, count INTEGER NOT NULL, fadl TEXT, source TEXT, grade TEXT, search TEXT NOT NULL);
        CREATE INDEX text_chapter ON text (chapter, ord);
    """)
    out.execute("INSERT INTO meta VALUES ('source', 'muslimpack/HisnElmoslem_App')")
    out.execute("INSERT INTO meta VALUES ('commit', ?)", (SOURCE_COMMIT,))
    for i, (key, ar, en, _) in enumerate(THEMES, start=1):
        out.execute("INSERT INTO theme VALUES (?, ?, ?, ?)", (i, key, ar, en))
    theme_id = {key: i for i, (key, *_rest) in enumerate(THEMES, start=1)}
    texts = 0
    for cid, order, name in chapters:
        if cid in LEFT_OUT:
            continue
        out.execute("INSERT INTO chapter VALUES (?, ?, ?, ?, ?)", (cid, theme_id[themed[cid]], order, name.strip(), bare(name)))
        rows = src.execute('SELECT id, "order", content, count, fadl, source, hokm FROM contents WHERE titleId = ? ORDER BY "order"', (cid,)).fetchall()
        for tid, tord, content, count, fadl, source, hokm in rows:
            content = (content or "").strip()
            quran_only = bool(QURAN_REF.fullmatch(content))
            text = QURAN_REF.sub(lambda m: quran_text(quran, m.group(1), inline=not quran_only), content).strip()
            if not text:
                continue
            out.execute(
                "INSERT INTO text VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                (tid, cid, tord, type_of(text, quran_only), text, max(1, count or 1),
                 (fadl or "").strip() or None, (source or "").strip() or None, (hokm or "").strip() or None, bare(text)),
            )
            texts += 1
    out.commit()
    out.execute("VACUUM")
    out.close()
    n = sqlite3.connect(OUT).execute("SELECT count(*) FROM chapter").fetchone()[0]
    print(f"Wrote {OUT.relative_to(ROOT)}: {len(THEMES)} themes, {n} chapters, {texts} texts, {OUT.stat().st_size} bytes")


if __name__ == "__main__":
    main()
