"""Writes app/src/main/assets/guide/evidence.json: only the hadiths and verses the content cites,
copied from the pinned dataset (and the app's own Quran text). Never edit evidence.json by hand.

    python3 -I tools/guide/build_evidence.py
"""
import json
import os
import sqlite3
import sys

sys.path.insert(0, os.path.dirname(__file__))
from common import ASSETS, COLLECTIONS, ROOT, SOURCE_COMMIT, grade_ar, load, sunnah_ref  # noqa: E402
from content import evidence_items, key_of, sections  # noqa: E402

errors = []
wanted = {}
for _, section in sections():
    for step in section["steps"]:
        for where, ev in evidence_items(step):
            wanted.setdefault(key_of(ev), []).append((where, ev))

out = {}
by_collection = {}
for key, uses in sorted(wanted.items()):
    where, ev = uses[0]
    if ev["type"] == "quran":
        continue
    col = ev["collection"]
    if col not in COLLECTIONS:
        errors.append(f"{where}: unknown collection {col}")
        continue
    if col not in by_collection:
        by_collection[col] = {str(e["hadithnumber"]): e for e in load(col)}
    for w, e2 in uses:
        if str(e2["dataset_id"]) != str(ev["dataset_id"]):
            errors.append(f"{w}: {key} cited with dataset_id {e2['dataset_id']} and {ev['dataset_id']} elsewhere")
    entry = by_collection[col].get(str(ev["dataset_id"]))
    if entry is None:
        errors.append(f"{where}: {col} has no hadith with dataset_id {ev['dataset_id']}")
        continue
    if sunnah_ref(col, entry) != key:
        errors.append(f"{where}: dataset_id {ev['dataset_id']} is {sunnah_ref(col, entry)} on sunnah.com, not {key}")
        continue
    if not entry["text"].strip():
        errors.append(f"{where}: {key} has no text in the dataset")
        continue
    try:
        grade, grader = grade_ar(col, entry)
    except ValueError as e:
        errors.append(f"{where}: {key}: {e}")
        continue
    item = {
        "dataset": "fawazahmed0",
        "collection": col,
        "dataset_id": str(entry["hadithnumber"]),
        "number": key.split(":", 1)[1],
        "text_ar": entry["text"].strip(),
        "grade_ar": grade,
    }
    if grader:
        item["grader_ar"] = grader
    out[key] = item

quran = sqlite3.connect(os.path.join(ROOT, "app", "src", "main", "assets", "quran.db"))
for key, uses in sorted(wanted.items()):
    if not key.startswith("quran:"):
        continue
    sura, aya = map(int, key.split(":")[1:])
    row = quran.execute("select a.text, s.name from ayah a join surah s on s.sura = a.sura where a.sura = ? and a.aya = ?", (sura, aya)).fetchone()
    if not row:
        errors.append(f"{uses[0][0]}: no verse {key}")
        continue
    out[key] = {"verse_key": f"{sura}:{aya}", "surah_ar": row[1], "text_ar": row[0]}

# HadeethEnc links (tools/guide/link_hadeethenc.py), for the optional online explanation.
links_path = os.path.join(os.path.dirname(__file__), "hadeethenc_map.json")
if os.path.exists(links_path):
    with open(links_path, encoding="utf-8") as f:
        links = json.load(f)
    for key, link in links.items():
        if link and key in out:
            out[key]["hadeethenc_id"] = link["id"]

if errors:
    print("\n".join(errors), file=sys.stderr)
    sys.exit(1)
doc = {"meta": {"hadith_source": "fawazahmed0/hadith-api", "hadith_commit": SOURCE_COMMIT,
                "quran_source": "Tanzil (app quran.db)", "generated_by": "tools/guide/build_evidence.py"},
       "evidence": out}
with open(os.path.join(ASSETS, "evidence.json"), "w", encoding="utf-8") as f:
    json.dump(doc, f, ensure_ascii=False, indent=1, sort_keys=True)
    f.write("\n")
print(f"evidence.json: {len(out)} items ({sum(1 for k in out if not k.startswith('quran:'))} hadiths)")
