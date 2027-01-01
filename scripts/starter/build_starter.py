#!/usr/bin/env python3
"""Writes the app's built-in programs: three by how long a day of them takes, and Hisn al-Muslim's.

Reads app/src/main/resources/default_program.json and writes it back with:
- the morning & evening adhkar of the open dataset Seen-Arabic/Morning-And-Evening-Adhkar-DB
  (MIT, vendored in adhkar-db/ at commit DATASET_COMMIT) as library entries `me_<order>`, except
  where the library already has the same text (then that entry is used) or the text is Quran
  (then the bundled Quran reference entries are used: Quran text is never copied);
- the subsection «أذكار بعد الصلاة» (BLOCK_ID), read after each of the five prayers, the prayer itself
  a task before it;
- three built-in programs, each adding to the one before: `"beginner"` (after each prayer; the
  one a first launch follows), `"starter"` (the intermediate one: the morning, evening and sleep
  adhkar too) and `"advanced"` (Duha, thanks, a Quran wird and the night prayer too);
- the program of the day's adhkar of Hisn al-Muslim, `"hisn"`: the book's texts, counts and order (as
  hisn.db has them), the ones the library already has word for word read from it;
- the texts only the advanced one and Hisn's read (HISN_TEXTS, from the app's hisn.db; QURAN_TEXTS, references);
- the Quran passages of quran-reminders.json (QURAN_REMINDERS) as library entries `q_<sura>_<ayah>`
  (or the library's own entry for the same ayat), listed under `"reminders"`: the texts the random
  reminders pick from until the user picks their own.
Every other program, and every library text, group or subsection neither these programs nor the
reminders read, is dropped (the detailed program «برنامج المرحلة الثانية» is kept in
backup/second-stage-program/).

Re-runnable: what an earlier run added is dropped first, so it can run again on its own output, on
a store copied from the phone (whose programs each have their own library: the starter's is used),
or after the dataset is updated.

Usage: python3 -I scripts/starter/build_starter.py
"""
import json
import re
import sys
from pathlib import Path

DATASET_COMMIT = "29d7623fede52eca835a789025dfda866e8cfe44"
ROOT = Path(__file__).resolve().parents[2]
STORE = ROOT / "app/src/main/resources/default_program.json"
DATASET = Path(__file__).resolve().parent / "adhkar-db/ar.json"
QURAN_REMINDERS = Path(__file__).resolve().parent / "quran-reminders.json"
QURAN_DB = ROOT / "app/src/main/assets/quran.db"
QURAN_PREFIX = "q_"

HISN_DB = ROOT / "app/src/main/assets/hisn.db"

BEGINNER_ID = "beginner"
BEGINNER_NAME = "برنامج المبتدئ"
STARTER_ID = "starter"  # The intermediate one: its id is the one of the versions with it alone.
STARTER_NAME = "البرنامج المتوسط"
ADVANCED_ID = "advanced"
ADVANCED_NAME = "البرنامج المتقدم"
HISN_ID = "hisn"
HISN_NAME = "برنامج حصن المسلم"
BUILT_IN = (BEGINNER_ID, STARTER_ID, ADVANCED_ID, HISN_ID)
BLOCK_ID = "block_baad_salat"
HISN_BLOCK_ID = "block_hisn_baad_salat"
ENTRY_PREFIX = "me_"

# Dataset texts that are Quran: the step reads the bundled Quran (entry or group) instead.
QURAN = {
    2: ("entry", "ayat_al_kursi"),       # آية الكرسي
    3: ("entry", "2da8f77b3cc3"),        # آمن الرسول (البقرة ٢٨٥ - ٢٨٦)
    4: ("group", "group_muawwidhat"),    # الإخلاص، الفلق، الناس (×٣ each, one step)
    5: None,                             # read in order 4's step
    6: None,
}

# Type and title of the dataset texts the library doesn't have yet (anything else is an error).
NEW_ENTRIES = {
    1: ("dhikr", "الحمد لله وحده"),
    16: ("dua", "اللهم عافني في بدني، اللهم إني أعوذ بك من الكفر والفقر"),
    29: ("dhikr", "اللهم صل وسلم على نبينا محمد"),
    33: ("dhikr", "أستغفر الله وأتوب إليه"),
}

# The advanced program's and Hisn's texts from hisn.db: the entry's id («hisn_<id>», as the app names a Hisn
# text it keeps, when it is whole), the text's id there, the title, and what to leave out of the
# text's end: directions for the reader, not words to say (they are the step's note instead).
HISN_TEXTS = {
    "hisn_15": (15, "الحمد لله الذي أحيانا", ""),
    "tahlil_taarra": (16, "الذكر عند الاستيقاظ من الليل", "ويدعو وإن أراد يتوضأ ويصلي"),
    "hisn_49": (49, "دعاء التهجد", ""),
    "hisn_157": (157, "دعاء القنوت", ""),
    "subhan_malik_quddus": (160, "سبحان الملك القدوس",
                            "والثالثة يجهر بها ويمد بها صوته يقول: [رب الملائكة والروح]"),
    "hisn_237": (237, "رب اغفر لي وتب علي", ""),
    "hisn_76": (76, "اللهم أعني على ذكرك وشكرك", ""),
    "hisn_318": (318, "اللهم أنت السلام، ومنك السلام", ""),
    "hisn_341": (341, "اللهم لا مانع لما أعطيت", ""),
    "hisn_85": (85, "لا إله إلا الله، ولا نعبد إلا إياه", ""),
    "tahlil_yuhyi": (89, "لا إله إلا الله وحده، يحيي ويميت", "(بعد صلاة المغرب والصبح)"),
    "hisn_141": (141, "اللهم إنك خلقت نفسي", ""),
    "hisn_145": (145, "اللهم رب السماوات السبع", ""),
    "hisn_146": (146, "الحمد لله الذي أطعمنا وسقانا", ""),
    "hisn_149": (149, "اللهم أسلمت نفسي إليك", ""),
    "hisn_158": (158, "اللهم إني أعوذ برضاك من سخطك", ""),
}

# Their Quran passages: id, (reference, title).
QURAN_TEXTS = {
    "q_3_190_200": ("3:190-200", "خواتيم سورة آل عمران"),
    "q_46_15_w22": ("46:15@22", "رب أوزعني أن أشكر نعمتك"),
    "q_32_1_30": ("32:1-30", "سورة السجدة"),
    "q_67_1_30": ("67:1-30", "سورة الملك"),
}

# The book's morning and evening adhkar that are Quran: the step reads the bundled Quran instead.
HISN_QURAN = {
    93: ("entry", "ayat_al_kursi"), 117: ("entry", "ayat_al_kursi"),
    94: ("group", "group_muawwidhat"), 118: ("group", "group_muawwidhat"),
}
HISN_MORNING, HISN_EVENING = 29, 30  # Their chapters in hisn.db.


def norm(text: str) -> str:
    """A text without tashkeel, punctuation or spelling variants, for comparing two wordings."""
    text = re.sub(r"[ؐ-ًؚ-ٰٟۖ-ۭـ]", "", text)
    text = text.replace("صلى الله عليه وسلم", "ﷺ")
    text = re.sub("[أإآٱ]", "ا", text).replace("ى", "ي").replace("ة", "ه").replace("ؤ", "و").replace("ئ", "ي")
    text = re.sub(r"[^ء-ي\s]", " ", text)
    return " ".join(text.split())


def fadl(item: dict) -> str:
    """The virtue of a dataset text, without the ayah reference some start with."""
    return re.sub(r"^\[[^\]]*\]\s*", "", (item.get("fadl") or "").strip())


def with_starter_library(store: dict) -> dict:
    """A store whose programs each have their own library (the app's, since version 2) as one of
    the shared library at the top (version 1): the starter's own, the only one kept."""
    programs = store.get("programs", [])
    if not any("library" in p for p in programs):
        return store
    own = next((p for p in programs if p["id"] == STARTER_ID), None)
    if own is None:
        sys.exit(f"no program {STARTER_ID} to take the library from")
    shared = {key: own.get(key, []) for key in ("library", "groups", "blocks")}
    for program in programs:
        for key in ("library", "groups", "blocks"):
            program.pop(key, None)
    # In the version 1 order, so a store copied back from the phone writes the same file.
    head = {"format": store.get("format"), "version": 1, "active": store.get("active")}
    rest = {k: v for k, v in store.items() if k not in head}
    return {**head, **shared, **rest}


def without_reminder_marks(store: dict) -> dict:
    """The app marks its reminders' texts in the library ("reminder": true, and a copy «…_reminder»
    of a text the program reads); the default lists them under "reminders" instead (rebuilt below)."""
    store["library"] = [e for e in store.get("library", []) if not e["id"].endswith("_reminder")]
    for entry in store["library"]:
        entry.pop("reminder", None)
    return store


def main() -> None:
    store = json.loads(STORE.read_text(encoding="utf-8"))
    store = with_starter_library(store)
    store = without_reminder_marks(store)
    dataset = sorted(json.loads(DATASET.read_text(encoding="utf-8")), key=lambda x: x["order"])

    # What an earlier run added.
    store["programs"] = [p for p in store["programs"] if p["id"] not in BUILT_IN]
    store.setdefault("groups", [])
    store["blocks"] = [b for b in store.get("blocks", []) if b["id"] not in (BLOCK_ID, HISN_BLOCK_ID)]
    used = json.dumps([store["programs"], store.get("groups", []), store["blocks"]], ensure_ascii=False)
    store["library"] = [
        e for e in store["library"]
        if e["id"] not in HISN_TEXTS and e["id"] not in QURAN_TEXTS
        and (not e["id"].startswith(ENTRY_PREFIX) or f'"{e["id"]}"' in used)
    ]
    library = {e["id"]: e for e in store["library"]}
    groups = {g["id"]: g for g in store.get("groups", [])}
    by_text = {}
    for entry in store["library"]:
        if "text" in entry:
            by_text.setdefault(norm(entry["text"]), entry["id"])

    # The dataset's texts as library entries.
    steps_of = {}  # dataset order -> step (without id)
    report = []
    for item in dataset:
        order = item["order"]
        note = fadl(item)
        if order in QURAN:
            target = QURAN[order]
            if target is None:
                continue
            kind, ref = target
            known = library if kind == "entry" else groups
            if ref not in known:
                sys.exit(f"order {order}: missing Quran {kind} {ref}")
            ref_type = known[ref]["type"]
            steps_of[order] = {"type": ref_type, kind: ref, "count": 1 if kind == "group" else item["count"], "note": note}
            report.append(f"  {order:>2} quran  -> {kind} {ref}")
            continue
        entry_id = by_text.get(norm(item["content"]))
        if entry_id is not None:
            report.append(f"  {order:>2} reuse  -> {entry_id} ({library[entry_id]['title']})")
        else:
            if order not in NEW_ENTRIES:
                sys.exit(f"order {order}: new text without a title in NEW_ENTRIES: {item['content'][:60]}")
            entry_type, title = NEW_ENTRIES[order]
            entry_id = f"{ENTRY_PREFIX}{order}"
            entry = {
                "id": entry_id,
                "type": entry_type,
                "title": title,
                "description": item["source"].strip().lstrip("،, ").strip(),
                "text": item["content"].strip(),
            }
            store["library"].append(entry)
            library[entry_id] = entry
            by_text[norm(entry["text"])] = entry_id
            report.append(f"  {order:>2} NEW    -> {entry_id} ({title})")
        steps_of[order] = {"type": library[entry_id]["type"], "entry": entry_id, "count": item["count"], "note": note}

    def adhkar(prefix: str, kinds: set) -> list:
        steps = []
        for item in dataset:
            step = steps_of.get(item["order"])
            if step is None or item["type"] not in kinds:
                continue
            steps.append(clean({"id": f"{prefix}_{item['order']}", **step}))
        return steps

    # The subsection read after each prayer.
    for needed in ("istighfar", "adhkar_baad_salam", "ayat_al_kursi"):
        if needed not in library:
            sys.exit(f"missing entry {needed}")
    for needed in ("group_tasbih_salat", "dada18cc2c8e", "group_muawwidhat", "group_tasbih_nawm"):
        if needed not in groups:
            sys.exit(f"missing group {needed}")
    store["blocks"].append({
        "id": BLOCK_ID,
        "title": "أذكار بعد الصلاة",
        "items": [
            {"id": "bs_istighfar", "type": "dhikr", "entry": "istighfar", "count": 3},
            {"id": "bs_salam", "type": "dhikr", "entry": "adhkar_baad_salam"},
            {"id": "bs_tasbih", "type": "dhikr", "group": "group_tasbih_salat",
             "note": "من سبّح الله في دبر كل صلاة ثلاثًا وثلاثين، وحمد الله ثلاثًا وثلاثين، وكبّر الله ثلاثًا "
                     "وثلاثين، فتلك تسعة وتسعون، وقال تمام المئة: لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على "
                     "كل شيء قدير، غُفرت خطاياه وإن كانت مثل زبد البحر. (رواه مسلم)"},
            {"id": "bs_kursi", "type": "quran", "entry": "ayat_al_kursi",
             "note": "من قرأ آية الكرسي دبر كل صلاة مكتوبة لم يمنعه من دخول الجنة إلا أن يموت. (رواه النسائي في الكبرى)"},
            {"id": "bs_muawwidhat", "type": "quran", "group": "dada18cc2c8e",
             "note": "تقرأ مرة واحدة بعد الصلوات، وثلاثاً بعد الفجر والمغرب"},
        ],
    })

    for needed in ("dua_bismika_amutu", "dua_qini", "dua_bismika_rabbi", "2da8f77b3cc3"):
        if needed not in library:
            sys.exit(f"missing entry {needed}")

    def after_prayer(prefix: str, key: str, name: str, reminder: str) -> dict:
        return {
            "id": f"{prefix}_{key}", "title": f"بعد صلاة {name}", "icon": "🕌", "reminder": reminder, "prayer": key,
            "items": [
                # The prayer itself, to check off (the id data/PrayerTasks.kt gives it in a stored program).
                {"id": f"{prefix}_{key}_salat", "type": "task", "title": f"صلاة {name}"},
                {"id": f"{prefix}_{key}_adhkar", "type": "heading", "block": BLOCK_ID},
            ],
        }

    def beginner(prefix: str) -> dict:
        """The sections after the five prayers, by prayer."""
        return {
            "fajr": after_prayer(prefix, "fajr", "الفجر", "05:00"),
            "dhuhr": after_prayer(prefix, "dhuhr", "الظهر", "12:00"),
            "asr": after_prayer(prefix, "asr", "العصر", "15:30"),
            "maghrib": after_prayer(prefix, "maghrib", "المغرب", "18:00"),
            "isha": after_prayer(prefix, "isha", "العشاء", "19:30"),
        }

    def sabah(prefix: str) -> dict:
        return {            "id": f"{prefix}_sabah", "title": "أذكار الصباح", "icon": "☀️", "reminder": "05:15", "prayer": "fajr",
            "offset": 15, "note": "وقتها من بعد صلاة الفجر إلى طلوع الشمس",
            "items": adhkar(f"{prefix}_sabah", {0, 1}),
        }

    def masaa(prefix: str) -> dict:
        return {
            "id": f"{prefix}_masaa", "title": "أذكار المساء", "icon": "🌙", "reminder": "15:45", "prayer": "asr",
            "offset": 15, "note": "وقتها من بعد صلاة العصر إلى غروب الشمس",
            "items": adhkar(f"{prefix}_masaa", {0, 2}),
        }

    def nawm(prefix: str) -> dict:
        return {
            "id": f"{prefix}_nawm", "title": "أذكار النوم", "icon": "🌙", "reminder": "22:30",
            "items": [
                {"id": f"{prefix}_nawm_kursi", "type": "quran", "entry": "ayat_al_kursi",
                 "note": "إذا أويت إلى فراشك فاقرأ آية الكرسي، لن يزال عليك من الله حافظ، ولا يقربك شيطان حتى تصبح. (رواه البخاري)"},
                {"id": f"{prefix}_nawm_baqara", "type": "quran", "entry": "2da8f77b3cc3",
                 "note": "من قرأ بالآيتين من آخر سورة البقرة في ليلة كفتاه. (متفق عليه)"},
                {"id": f"{prefix}_nawm_muawwidhat", "type": "quran", "group": "group_muawwidhat",
                 "note": "يجمع كفيه ثم ينفث فيهما ويقرأ المعوذات، ثم يمسح بهما ما استطاع من جسده، يبدأ برأسه "
                         "ووجهه وما أقبل من جسده، يفعل ذلك ثلاث مرات. (رواه البخاري)"},
                {"id": f"{prefix}_nawm_tasbih", "type": "dhikr", "group": "group_tasbih_nawm",
                 "note": "إذا أخذتما مضاجعكما فكبّرا أربعًا وثلاثين، وسبّحا ثلاثًا وثلاثين، واحمدا ثلاثًا وثلاثين، "
                         "فهو خير لكما من خادم. (متفق عليه)"},
                {"id": f"{prefix}_nawm_amutu", "type": "dua", "entry": "dua_bismika_amutu"},
                {"id": f"{prefix}_nawm_qini", "type": "dua", "entry": "dua_qini", "count": 3},
                {"id": f"{prefix}_nawm_janbi", "type": "dua", "entry": "dua_bismika_rabbi"},
            ],
        }

    def intermediate(prefix: str) -> list:
        prayers = beginner(prefix)
        return [
            prayers["fajr"], sabah(prefix), prayers["dhuhr"], prayers["asr"], masaa(prefix),
            prayers["maghrib"], prayers["isha"], nawm(prefix),
        ]

    # The advanced program: the intermediate one's sections, and these.
    add_hisn_texts(store)
    duha = {
        "id": "ad_duha", "title": "صلاة الضحى", "icon": "☀️", "reminder": "07:30", "prayer": "sunrise",
        "offset": 20, "note": "وقتها من ارتفاع الشمس بعد الشروق إلى قبيل الظهر",
        "items": [
            {"id": "ad_duha_salat", "type": "task", "title": "صلاة الضحى", "text": "ركعتان أو أكثر، تسلّم من كل ركعتين"},
            {"id": "ad_duha_istighfar", "type": "dua", "entry": "hisn_237", "count": 100},
        ],
    }
    shukr = {
        "id": "ad_shukr", "title": "صلاة الشكر والدعاء", "icon": "🤲", "reminder": "07:50", "prayer": "sunrise",
        "offset": 40,
        "items": [
            {"id": "ad_shukr_salat", "type": "task", "title": "ركعتان شكرًا لله", "text": "صلاة تطوع بنية شكر الله على نعمه"},
            {"id": "ad_shukr_ainni", "type": "dua", "entry": "hisn_76"},
            {"id": "ad_shukr_awzini", "type": "quran", "entry": "q_46_15_w22"},
            {"id": "ad_shukr_dua", "type": "task", "title": "الدعاء", "text": "ادعُ بما شئت من خيري الدنيا والآخرة"},
        ],
    }
    quran = {
        "id": "ad_quran", "title": "ورد القرآن", "icon": "📖", "reminder": "21:00",
        "items": [{"id": "ad_quran_wird", "type": "task", "title": "ورد القرآن اليومي", "text": "اقرأ ما تيسر من القرآن"}],
    }
    qiyam = {
        "id": "ad_qiyam", "title": "قيام الليل والوتر", "icon": "🌙", "reminder": "04:00", "prayer": "fajr",
        "offset": -60, "note": "وقته من بعد صلاة العشاء إلى طلوع الفجر، وأفضله ثلث الليل الآخر",
        "items": [
            {"id": "ad_qiyam_ahyana", "type": "dhikr", "entry": "hisn_15"},
            {"id": "ad_qiyam_taarra", "type": "dhikr", "entry": "tahlil_taarra",
             "note": "من قال ذلك غُفِرَ له، فإن دعا استجيب له، فإن قام فتوضأ ثم صلى قُبلت صلاته"},
            {"id": "ad_qiyam_imran", "type": "quran", "entry": "q_3_190_200"},
            {"id": "ad_qiyam_khafifa", "type": "task", "title": "ركعتان خفيفتان", "text": "يفتتح بهما قيام الليل"},
            {"id": "ad_qiyam_tahajjud", "type": "dua", "entry": "hisn_49", "note": "كان النبي ﷺ يقوله إذا قام من الليل يتهجد"},
            {"id": "ad_qiyam_salat", "type": "task", "title": "صلاة القيام", "text": "ما تيسر، ركعتين ركعتين"},
            {"id": "ad_qiyam_witr", "type": "task", "title": "صلاة الوتر", "text": "أقلها ركعة، وتُجعل آخر صلاة الليل"},
            {"id": "ad_qiyam_qunut", "type": "dua", "entry": "hisn_157", "note": "يُقال في قنوت الوتر"},
            {"id": "ad_qiyam_malik", "type": "dhikr", "entry": "subhan_malik_quddus", "count": 3,
             "note": "بعد السلام من الوتر، ويمد صوته بالثالثة ويجهر بها"},
        ],
    }
    def hisn_adhkar(prefix: str, chapter: int) -> list:
        """The morning's or the evening's adhkar as the book has them: its order and counts, each text
        the library's own (all of them are there word for word; anything else is an error)."""
        steps = []
        for text_id, content, count, note in hisn_chapter(chapter):
            if text_id in HISN_QURAN:
                kind, ref = HISN_QURAN[text_id]
                step = {"type": "quran", kind: ref, "count": 1 if kind == "group" else count}
            else:
                ref = by_text.get(norm(content))
                if ref is None:
                    sys.exit(f"Hisn text {text_id} is not in the library: {content[:60]}")
                step = {"type": library[ref]["type"], "entry": ref, "count": count}
            steps.append(clean({"id": f"{prefix}_{text_id}", **step, "note": note or ""}))
        return steps

    def hisn_after(key: str, name: str, reminder: str) -> dict:
        """The section after a prayer: the prayer, the book's adhkar after it, and what is said after it alone."""
        twice = key in ("fajr", "maghrib")
        section = after_prayer("hm", key, name, reminder)
        section["items"][1]["block"] = HISN_BLOCK_ID
        section["items"].append(
            {"id": f"hm_{key}_muawwidhat", "type": "quran", "group": "group_muawwidhat" if twice else "dada18cc2c8e",
             "note": "بعد كل صلاة مرة واحدة، وبعد صلاة المغرب والفجر ثلاث مرات"})
        if twice:
            section["items"].append(
                {"id": f"hm_{key}_yuhyi", "type": "dhikr", "entry": "tahlil_yuhyi", "count": 10, "note": "بعد صلاة المغرب والصبح"})
        if key == "fajr":
            section["items"].append(
                {"id": "hm_fajr_ilm", "type": "dua", "entry": "dua_ilm_nafi", "note": "بعد السلام من صلاة الفجر"})
        return section

    store["blocks"].append({
        "id": HISN_BLOCK_ID,
        "title": "أذكار بعد السلام (حصن المسلم)",
        "items": [
            {"id": "hs_istighfar", "type": "dhikr", "entry": "istighfar", "count": 3},
            {"id": "hs_salam", "type": "dua", "entry": "hisn_318"},
            {"id": "hs_tahlil", "type": "dhikr", "entry": "tahlil_wahdahu", "count": 3},
            {"id": "hs_mani", "type": "dua", "entry": "hisn_341"},
            {"id": "hs_nabudu", "type": "dhikr", "entry": "hisn_85"},
            {"id": "hs_tasbih", "type": "dhikr", "group": "group_tasbih_salat",
             "note": "من قال ذلك دبر كل صلاة غُفرت خطاياه وإن كانت مثل زبد البحر"},
            {"id": "hs_kursi", "type": "quran", "entry": "ayat_al_kursi",
             "note": "من قرأها دبر كل صلاة لم يمنعه من دخول الجنة إلا أن يموت"},
        ],
    })
    hisn_morning = {**sabah("hm"), "items": hisn_adhkar("hm_sabah", HISN_MORNING)}
    hisn_evening = {**masaa("hm"), "items": hisn_adhkar("hm_masaa", HISN_EVENING)}
    witr = {
        "id": "hm_witr", "title": "صلاة الوتر", "icon": "🌙", "reminder": "20:30", "prayer": "isha", "offset": 60,
        "note": "وقتها من بعد صلاة العشاء إلى طلوع الفجر",
        "items": [
            {"id": "hm_witr_salat", "type": "task", "title": "صلاة الوتر", "text": "أقلها ركعة، وتُجعل آخر صلاة الليل"},
            {"id": "hm_witr_qunut", "type": "dua", "entry": "hisn_157", "note": "يُقال في قنوت الوتر"},
            {"id": "hm_witr_rida", "type": "dua", "entry": "hisn_158", "note": "يُقال في قنوت الوتر"},
            {"id": "hm_witr_malik", "type": "dhikr", "entry": "subhan_malik_quddus", "count": 3,
             "note": "بعد السلام من الوتر، ويمد صوته بالثالثة ويجهر بها"},
        ],
    }
    bed = {step["id"].removeprefix("hm_nawm_"): step for step in nawm("hm")["items"]}
    hisn_sleep = {
        **nawm("hm"),
        "items": [
            bed["muawwidhat"], bed["kursi"], bed["baqara"], bed["janbi"],
            {"id": "hm_nawm_khalaqta", "type": "dua", "entry": "hisn_141"},
            {**bed["qini"], "note": "كان ﷺ إذا أراد أن يرقد وضع يده اليمنى تحت خده ثم يقولها"},
            bed["amutu"], bed["tasbih"],
            {"id": "hm_nawm_samawat", "type": "dua", "entry": "hisn_145"},
            {"id": "hm_nawm_atamana", "type": "dhikr", "entry": "hisn_146"},
            {"id": "hm_nawm_ghayb", "type": "dua", "entry": "dua_alim_ghayb"},
            {"id": "hm_nawm_sajda", "type": "quran", "entry": "q_32_1_30", "note": "كان ﷺ لا ينام حتى يقرأ السجدة وتبارك"},
            {"id": "hm_nawm_mulk", "type": "quran", "entry": "q_67_1_30"},
            {"id": "hm_nawm_aslamtu", "type": "dua", "entry": "hisn_149",
             "note": "إذا أخذت مضجعك فتوضأ وضوءك للصلاة، ثم اضطجع على شقك الأيمن، ثم قلها، واجعلها آخر ما تقول، فإن مُتَّ مُتَّ على الفطرة"},
        ],
    }
    fajr, morning, *middle, isha, sleep = intermediate("ad")
    programs = [
        {"id": BEGINNER_ID, "name": BEGINNER_NAME, "sections": list(beginner("bg").values())},
        {"id": STARTER_ID, "name": STARTER_NAME, "sections": intermediate("st")},
        {"id": ADVANCED_ID, "name": ADVANCED_NAME,
         "sections": [fajr, morning, duha, shukr, *middle, isha, quran, sleep, qiyam]},
        {"id": HISN_ID, "name": HISN_NAME,
         "sections": [
             hisn_after("fajr", "الفجر", "05:00"), hisn_morning, hisn_after("dhuhr", "الظهر", "12:00"),
             hisn_after("asr", "العصر", "15:30"), hisn_evening, hisn_after("maghrib", "المغرب", "18:00"),
             hisn_after("isha", "العشاء", "19:30"), witr, hisn_sleep,
         ]},
    ]
    # These are the only built-in programs, with only what they read.
    dropped = [p["name"] for p in store["programs"]]
    store["programs"] = programs
    store["active"] = BEGINNER_ID
    before = {k: len(store.get(k, [])) for k in ("library", "groups", "blocks")}
    prune(store)
    reminders = add_quran_reminders(store)

    STORE.write_text(json.dumps(store, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Dataset {DATASET_COMMIT[:10]}: {len(dataset)} texts")
    print("\n".join(report))
    for program in programs:
        print(f"{program['name']}:")
        for section in program["sections"]:
            print(f"  {section['title']}: {len(section['items'])} steps")
    if dropped:
        print(f"  dropped programs: {dropped}")
    for k, n in before.items():
        print(f"  {k}: {n} -> {len(store[k])}")
    print(f"  reminders: {len(reminders)} Quran passages")
    print(f"Wrote {STORE.relative_to(ROOT)}: programs {[p['id'] for p in store['programs']]}, active {store['active']}")


def hisn_chapter(chapter: int) -> list:
    """A chapter of hisn.db: each text's id, wording, count and virtue, in the book's order."""
    import sqlite3
    hisn = sqlite3.connect(f"file:{HISN_DB}?mode=ro", uri=True)
    return hisn.execute("SELECT id, content, count, fadl FROM text WHERE chapter = ? ORDER BY ord", (chapter,)).fetchall()


def add_hisn_texts(store: dict) -> None:
    """Adds the texts of HISN_TEXTS, with their takhreej, and the passages of QURAN_TEXTS to the library."""
    import sqlite3
    hisn = sqlite3.connect(f"file:{HISN_DB}?mode=ro", uri=True)
    for entry_id, (text_id, title, left_out) in HISN_TEXTS.items():
        row = hisn.execute("SELECT type, content, source, grade FROM text WHERE id = ?", (text_id,)).fetchone()
        if row is None:
            sys.exit(f"no text {text_id} in {HISN_DB.name}")
        kind, text, source, grade = row
        if left_out:
            words, count = text.split(), len(left_out.split())
            if norm(" ".join(words[-count:])) != norm(left_out):
                sys.exit(f"text {text_id} of {HISN_DB.name} no longer ends with: {left_out}")
            text = " ".join(words[:-count]).rstrip("، ")
        description = " ".join(x for x in (source, f"({grade})" if grade else "") if x)
        store["library"].append({"id": entry_id, "type": kind, "title": title, "description": description, "text": text.strip()})
    names = dict(sqlite3.connect(f"file:{QURAN_DB}?mode=ro", uri=True).execute("SELECT sura, name FROM surah"))
    for entry_id, (ref, title) in QURAN_TEXTS.items():
        sura, ayat = ref.split(":")
        span = arabic_digits(ayat.split("@")[0].replace("-", " - "))
        store["library"].append({
            "id": entry_id, "type": "quran", "title": title, "description": f"سورة {names[int(sura)]} ({span})", "quran": ref,
        })


def prune(store: dict) -> None:
    """Keeps only the texts, groups and subsections the store's programs read."""
    groups = {g["id"]: g for g in store.get("groups", [])}
    blocks = {b["id"]: b for b in store.get("blocks", [])}
    entry_ids, group_ids, block_ids = set(), set(), set()

    def read(steps: list) -> None:
        for step in steps:
            if step.get("entry"):
                entry_ids.add(step["entry"])
            if step.get("group") in groups:
                group_ids.add(step["group"])
                entry_ids.update(item["entry"] for item in groups[step["group"]]["items"])
            if step.get("block") in blocks and step["block"] not in block_ids:
                block_ids.add(step["block"])
                read(blocks[step["block"]]["items"])

    for program in store["programs"]:
        for section in program["sections"]:
            read(section["items"])
    store["library"] = [e for e in store["library"] if e["id"] in entry_ids]
    store["groups"] = [g for g in store.get("groups", []) if g["id"] in group_ids]
    store["blocks"] = [b for b in store.get("blocks", []) if b["id"] in block_ids]
    missing = entry_ids - {e["id"] for e in store["library"]}
    if missing:
        sys.exit(f"steps read missing texts: {sorted(missing)}")


def arabic_digits(value) -> str:
    return str(value).translate(str.maketrans("0123456789", "٠١٢٣٤٥٦٧٨٩"))


def add_quran_reminders(store: dict) -> list:
    """
    Adds the passages of QURAN_REMINDERS to the library — a reference to their ayat, titled by their
    opening words, without a description (a reminder shows its ayat alone) — reusing the library's own
    entry for the same ayat (left as it is: a program's text), and lists them as the store's
    "reminders". Returns their ids.
    """
    import sqlite3
    db = sqlite3.connect(QURAN_DB)
    counts = dict(db.execute("SELECT sura, ayat FROM surah"))
    by_ref = {e["quran"]: e["id"] for e in store["library"] if e.get("type") == "quran" and e.get("quran")}
    ids = []
    for item in json.loads(QURAN_REMINDERS.read_text(encoding="utf-8")):
        ref = item["quran"]
        # "2:255", "3:190-200", from a word inside the first ayah: "2:255@5", "2:255@5-257", and to a
        # word inside the last: "2:255@5-257@8" (as the app writes a reminder cut at both ends).
        sura, ayat = ref.split(":")
        first, _, last = ayat.partition("-")
        first, _, word = first.partition("@")
        last, _, end = last.partition("@")
        sura, first, last, word, end = int(sura), int(first), int(last or first), int(word or 1), int(end or 0)
        if not (sura in counts and 1 <= first <= last <= counts[sura] and word >= 1 and end >= 0):
            sys.exit(f"bad Quran reference: {ref}")
        entry_id = by_ref.get(ref)
        if entry_id is None:
            entry_id = QURAN_PREFIX + "_".join(str(n) for n in ([sura, first] if first == last else [sura, first, last]))
            if word > 1:
                entry_id += f"_w{word}"
            if end > 0:
                entry_id += f"_e{end}"
            store["library"].append({
                "id": entry_id,
                "type": "quran",
                "title": item["title"],
                "quran": ref,
            })
            by_ref[ref] = entry_id
        if entry_id not in ids:
            ids.append(entry_id)
    store["reminders"] = ids
    return ids


def clean(step: dict) -> dict:
    """A step without empty notes or a count of one."""
    return {k: v for k, v in step.items() if not (k == "note" and not v) and not (k == "count" and v == 1)}


if __name__ == "__main__":
    main()
