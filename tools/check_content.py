"""Checks content/content.json so a typo can't break the app. Run: python3 tools/check_content.py"""
import json, pathlib, sys
root = pathlib.Path(__file__).resolve().parent.parent
errors = []
try:
    data = json.loads((root / "content/content.json").read_text(encoding="utf-8"))
except Exception as e:
    sys.exit(f"content.json is not valid JSON: {e}")
for key in ("version", "updated", "daily", "courses"):
    if key not in data:
        errors.append(f"missing top-level key: {key}")
for c in data.get("courses", []):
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
print("content OK:", ", ".join(f"{c['name']} ({len(c['questions'])} questions)" for c in data["courses"]))
