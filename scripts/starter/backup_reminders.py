#!/usr/bin/env python3
"""Writes the reminders of the debug app on the phone into quran-reminders.json.

For now the debug app lets the app's own reminders be edited (and deleted, and new ones added): the
reminders the phone shows are to become the app's default ones. Before each install of a new debug
build, the phone's store is copied off the phone and given to this script, which writes the Quran
reminders of the program it follows to
quran-reminders.json, one per line as it is written by hand: those already there keep their place,
new ones come after them. build_starter.py then builds the
default store's reminders from it.

Only Quran passages are kept (the reminders are ayat only). Nothing is written when the phone has
no Quran reminders at all (a store read wrongly would otherwise empty the defaults).

Usage: python3 -I scripts/starter/backup_reminders.py <programs.json copied from the phone>
"""
import json
import re
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parent / "quran-reminders.json"
REF = re.compile(r"^(\d+):(\d+)(?:@(\d+))?(?:-(\d+)(?:@(\d+))?)?$")


def order(entry: dict) -> tuple:
    """The app's order of the reminders: surah, first ayah, first word."""
    match = REF.match(entry["quran"])
    if not match:
        sys.exit(f"bad Quran reference on the phone: {entry['quran']} ({entry.get('id')})")
    sura, first, word = match.group(1), match.group(2), match.group(3) or "1"
    return int(sura), int(first), int(word)


def main() -> None:
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    store = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    programs = store.get("programs", [])
    followed = next((p for p in programs if p.get("id") == store.get("active")), programs[0] if programs else {})
    library = followed.get("library") or store.get("library", [])
    reminders = sorted(
        (e for e in library if e.get("reminder") and e.get("type") == "quran" and e.get("quran")),
        key=order,
    )
    if not reminders:
        sys.exit("no Quran reminders in the phone's store: quran-reminders.json kept as it is")
    phone = {e["quran"]: e.get("title", "") for e in reminders}
    old = json.loads(OUT.read_text(encoding="utf-8"))
    # The file's own order kept for the reminders still there (their titles as the phone has them);
    # the phone's new ones after them, in the app's order.
    kept = [{"quran": r["quran"], "title": phone[r["quran"]]} for r in old if r["quran"] in phone]
    known = {r["quran"] for r in old}
    new = kept + [{"quran": e["quran"], "title": e.get("title", "")} for e in reminders if e["quran"] not in known]
    if new == old:
        print(f"reminders unchanged ({len(new)})")
        return
    before = {(r["quran"], r["title"]) for r in old}
    after = {(r["quran"], r["title"]) for r in new}
    lines = ",\n".join("  " + json.dumps(r, ensure_ascii=False) for r in new)
    OUT.write_text("[\n" + lines + "\n]\n", encoding="utf-8")
    print(f"reminders: {len(old)} -> {len(new)}; added {len(after - before)}, removed {len(before - after)}")
    for quran, title in sorted(after - before):
        print(f"  + {quran} {title}")
    for quran, title in sorted(before - after):
        print(f"  - {quran} {title}")


if __name__ == "__main__":
    main()
