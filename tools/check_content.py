"""Checks content/content.json so a typo can't break the app. Run: python3 tools/check_content.py"""
import json, pathlib, sys
root = pathlib.Path(__file__).resolve().parent.parent

errors = []
try:
    data = json.loads((root / "content/content.json").read_text(encoding="utf-8"))
except Exception as e:
    sys.exit(f"content.json is not valid JSON: {e}")
# course packs in packs/ are checked the same way
packs_dir = root / "packs"
pack_courses = []
if (packs_dir / "index.json").exists():
    index = json.loads((packs_dir / "index.json").read_text(encoding="utf-8"))
    for entry in index.get("packs", []):
        f = packs_dir / entry["file"]
        if not f.exists():
            errors.append(f"packs/index.json lists {entry['file']}, but the file is missing")
            continue
        c = json.loads(f.read_text(encoding="utf-8"))
        if c.get("id") != entry.get("id"):
            errors.append(f"{entry['file']}: id doesn't match packs/index.json")
        if str(c.get("version")) != str(entry.get("version")):
            errors.append(f"{entry['file']}: version doesn't match packs/index.json (apps won't see the update)")
        if len(c.get("questions", [])) != entry.get("questions") or len(c.get("flashcards", [])) != entry.get("cards"):
            errors.append(f"{entry['file']}: question/card counts in packs/index.json are out of date")
        pack_courses.append(c)
# extra pack files (for example a private pack) can be checked too: python3 tools/check_content.py my-pack.json
for extra in sys.argv[1:]:
    pack_courses.append(json.loads(pathlib.Path(extra).read_text(encoding="utf-8")))
for key in ("version", "updated", "daily", "courses"):
    if key not in data:
        errors.append(f"missing top-level key: {key}")
for c in data.get("courses", []) + pack_courses:
    cid = c.get("id", "?")
    topics = c.get("topics", {})
    for n in c.get("map", []):
        if n[0] != "next" and n[0] not in topics:
            errors.append(f"[{cid}] map stop '{n[0]}' has no topic name")
        if n[0] not in c.get("lessons", {}):
            errors.append(f"[{cid}] map stop '{n[0]}' has no lesson")
    for i, q in enumerate(c.get("questions", []), 1):
        where = f"[{cid}] question {i} ({q.get('q', '')[:40]}...)"
        if q.get("topic") not in topics:
            errors.append(f"{where}: unknown topic '{q.get('topic')}'")
        if q.get("level") not in (1, 2, 3, 4):
            errors.append(f"{where}: level must be 1-4")
        opts = q.get("options", [])
        if q.get("accept") is not None:
            if not isinstance(q["accept"], list) or not q["accept"] or not all(isinstance(a, str) and a.strip() for a in q["accept"]):
                errors.append(f"{where}: typed question needs a non-empty 'accept' list of strings")
            continue
        if len(opts) < 2:
            errors.append(f"{where}: needs at least 2 options")
        ans = q.get("answer", [])
        if not ans or any(not isinstance(a, int) or a < 0 or a >= len(opts) for a in ans):
            errors.append(f"{where}: answer must list option numbers starting at 0")
    for j, card in enumerate(c.get("flashcards", []), 1):
        if len(card) != 2:
            errors.append(f"[{cid}] flashcard {j} needs [front, back]")
if errors:
    print("\n".join(errors)); sys.exit(1)
print("content OK:", ", ".join(f"{c['name']} ({len(c['questions'])} questions, {len(c.get('flashcards', []))} cards)" for c in data["courses"] + pack_courses))
