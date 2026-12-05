"""Shared helpers for the guide's content tools: Arabic match keys and the hadith dataset.

The dataset is fawazahmed0/hadith-api (Unlicense), pinned to SOURCE_COMMIT. Its Arabic text comes
mostly from sunnah.com; each hadith is one text (isnad and matn together).
"""
import json
import os
import re
import unicodedata
import urllib.request

SOURCE_COMMIT = "df57907be35291c91ad6a6691180e22ca9920784"
COLLECTIONS = {
    "bukhari": "البخاري",
    "muslim": "مسلم",
    "abudawud": "أبو داود",
    "tirmidhi": "الترمذي",
    "nasai": "النسائي",
    "ibnmajah": "ابن ماجه",
}
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets", "guide")
CACHE = os.path.join(ROOT, "build", "tmp-claude", "hadith-src")

# Al-Albani's grades as the dataset gives them (English), in Arabic. Anything else stops the build:
# a new wording is looked at before it is shown. Weak gradings are never accepted as evidence.
ALBANI_GRADES = {
    "sahih": "صحيح",
    "hasan": "حسن",
    "hasan sahih": "حسن صحيح",
    "sahih lighairihi": "صحيح لغيره",
    "hasan lighairihi": "حسن لغيره",
}


def match_key(text):
    """Text for matching an excerpt to a hadith: no tashkeel or tatweel, letter variants unified,
    punctuation and marks as single spaces. (Mirrors ArabicText.matchKey in the app.)"""
    out = []
    for c in text:
        if c == "ـ" or unicodedata.category(c) in ("Mn", "Cf"):
            continue
        if c in "أإآٱ":
            c = "ا"
        elif c == "ة":
            c = "ه"
        elif c == "ى":
            c = "ي"
        elif c == "ؤ":
            c = "و"
        elif c == "ئ":
            c = "ي"
        out.append(c if c.isalnum() else " ")
    return re.sub(r"\s+", " ", "".join(out)).strip()


def sunnah_ref(collection, entry):
    """The sunnah.com reference of a dataset entry: Muslim's sub-numbers ("8.01") as letters (8a)."""
    n = str(entry.get("arabicnumber") if collection == "muslim" else entry["hadithnumber"])
    if collection == "muslim":
        if "." in n:
            whole, sub = n.split(".")
            n = whole + chr(ord("a") + int(sub) - 1)
    elif n.endswith(".0"):
        n = n[:-2]
    return f"{collection}:{n}"


def load(collection):
    """The whole Arabic edition (downloaded once, at the pinned commit)."""
    path = os.path.join(CACHE, f"ara-{collection}.json")
    if not os.path.exists(path):
        os.makedirs(CACHE, exist_ok=True)
        url = f"https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@{SOURCE_COMMIT}/editions/ara-{collection}.min.json"
        urllib.request.urlretrieve(url, path)
    with open(path, encoding="utf-8") as f:
        return json.load(f)["hadiths"]


def albani(entry):
    """Al-Albani's grade in Arabic, or None when the dataset has none."""
    for g in entry.get("grades", []):
        if g.get("name") == "Al-Albani":
            return g.get("grade", "").strip()
    return None


def grade_ar(collection, entry):
    """The grade shown with a hadith: Bukhari and Muslim are sahih; the Sunan by al-Albani's grade.
    Raises for a missing, weak or unknown grading."""
    if collection in ("bukhari", "muslim"):
        return "صحيح", None
    g = albani(entry)
    if not g:
        raise ValueError("no grade by al-Albani in the dataset")
    ar = ALBANI_GRADES.get(g.lower())
    if not ar:
        raise ValueError(f"grade not accepted: {g!r}")
    return ar, "الألباني"
