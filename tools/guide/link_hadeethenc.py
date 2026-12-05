"""Links the guide's hadiths to HadeethEnc.com entries, for the optional online explanation (شرح).

    python3 -I tools/guide/link_hadeethenc.py

Searches HadeethEnc with each cited excerpt and keeps the candidate whose wording is best found in
our hadith's text (at least MIN_SCORE of its words). Writes tools/guide/hadeethenc_map.json, which
build_evidence.py folds into evidence.json; every link is listed in content_report.md for review.
Only the excerpts are sent (no personal data); the app itself fetches an entry only when asked.
"""
import json
import os
import sys
import time
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(__file__))
from common import ASSETS, match_key  # noqa: E402
from content import evidence_items, key_of, load_json, sections  # noqa: E402

API = "https://hadeethenc.com/api/v1/hadeeths/search/"
UA = "Dhikra/1.1 (+https://github.com/arcm111/dhikra)"
MIN_SCORE = 0.8
OUT = os.path.join(os.path.dirname(__file__), "hadeethenc_map.json")
CACHE = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "build", "tmp-claude", "hadeethenc-search")
# Words every narration shares: they say nothing about which hadith it is.
COMMON = set(match_key("""رسول الله صلى الله عليه وسلم النبي قال قالت كان كانت عن أن إن في من على إلى ثم إذا
    رضي عنه عنها عنهما عنهم لا ما و أو هو هي""").split())


def search(phrase):
    os.makedirs(CACHE, exist_ok=True)
    path = os.path.join(CACHE, __import__("hashlib").sha1(phrase.encode()).hexdigest()[:16] + ".json")
    cached = load_json(path) if os.path.exists(path) else None
    if cached and cached.get("phrase") == phrase:
        return cached["hits"]
    url = API + "?" + urllib.parse.urlencode({"language": "ar", "phrase": phrase})
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=30) as r:
        data = json.load(r)
    hits = data if isinstance(data, list) else []
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"phrase": phrase, "hits": hits}, f, ensure_ascii=False)
    time.sleep(0.4)
    return hits


def score(title, ours):
    """The share of the candidate's title words (the start of its matn, common words left out)
    found among ours: how surely it is the same hadith."""
    words = [w for w in match_key(title).split() if len(w) > 1 and w not in COMMON]
    if len(words) < 2:
        return 0.0
    have = set(match_key(ours).split())
    return sum(w in have for w in words) / len(words)


evidence = load_json(os.path.join(ASSETS, "evidence.json"))["evidence"]
excerpts = {}
for _, section in sections():
    for step in section["steps"]:
        for _, ev in evidence_items(step):
            if ev["type"] == "hadith" and ev.get("excerpt_ar"):
                excerpts.setdefault(key_of(ev), set()).add(ev["excerpt_ar"])

old = load_json(OUT) if os.path.exists(OUT) else {}
out = {}
for key in sorted(excerpts):
    if key in old and "--refresh" not in sys.argv:
        out[key] = old[key]
        continue
    best = None
    for phrase in sorted(excerpts[key], key=len)[:3]:
        short = " ".join(match_key(phrase).split()[:7])
        try:
            hits = search(short)
        except Exception as e:  # noqa: BLE001
            print(f"{key}: search failed ({e})", file=sys.stderr)
            hits = []
        for h in hits[:10]:
            s = score(h.get("title", ""), evidence[key]["text_ar"])
            if best is None or s > best["score"]:
                best = {"id": h["id"], "title": h.get("title", ""), "score": round(s, 2)}
    out[key] = best if best and best["score"] >= MIN_SCORE else None
    print(f"{key}: {out[key]}")

with open(OUT, "w", encoding="utf-8") as f:
    json.dump(out, f, ensure_ascii=False, indent=1, sort_keys=True)
    f.write("\n")
linked = sum(1 for v in out.values() if v)
print(f"linked {linked} of {len(out)}")
