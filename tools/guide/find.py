"""Finds hadiths by their words: python3 -I tools/guide/find.py <collection|all> "phrase" ["phrase"...]
Every phrase must occur (after match_key). Prints the dataset number, sunnah.com reference, grade and
the text around the first phrase."""
import sys
sys.path.insert(0, __import__("os").path.dirname(__file__))
from common import COLLECTIONS, albani, load, match_key, sunnah_ref

which = list(COLLECTIONS) if sys.argv[1] == "all" else sys.argv[1].split(",")
phrases = [match_key(p) for p in sys.argv[2:]]
for col in which:
    hits = 0
    for e in load(col):
        key = match_key(e["text"])
        if all(p in key for p in phrases):
            hits += 1
            if hits > 8:
                continue
            i = key.index(phrases[0])
            print(f"{sunnah_ref(col, e)}  id={e['hadithnumber']}  albani={albani(e)}  len={len(key)}")
            print("   …" + key[max(0, i - 120):i + 220] + "…")
    if hits:
        print(f"== {col}: {hits} match(es)\n")
