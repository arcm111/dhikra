"""Reads the guide's hand-written content: topics.json and sections/*.json, every evidence item."""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from common import ASSETS  # noqa: E402

RULINGS = {None, "fard", "rukn", "wajib", "shart", "sunnah", "mustahab", "makruh", "mubtil"}
STATUSES = {"draft", "reviewed", "needs_evidence"}


def load_json(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def topics():
    return load_json(os.path.join(ASSETS, "topics.json"))["topics"]


def sections():
    """Every section file, in topic order: (topic, section)."""
    out = []
    for topic in sorted(topics(), key=lambda t: t["order"]):
        for sid in topic["sections"]:
            out.append((topic, load_json(os.path.join(ASSETS, "sections", sid + ".json"))))
    return out


def evidence_items(step):
    """(where, item) for a step's evidence and its variants'."""
    for ev in step.get("evidence", []):
        yield step["id"], ev
    for v in step.get("variants", []):
        for ev in v.get("evidence", []):
            yield v["id"], ev


def key_of(ev):
    return ev["sunnah_ref"] if ev["type"] == "hadith" else "quran:" + ev["verse_key"]
