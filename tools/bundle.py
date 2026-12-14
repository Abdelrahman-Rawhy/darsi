"""Puts content/content.json inside web/index.html and writes the page the Android app shows.
Run this before building in Android Studio: python3 tools/bundle.py"""
import json, pathlib
root = pathlib.Path(__file__).resolve().parent.parent
data = json.loads((root / "content/content.json").read_text(encoding="utf-8"))
page = (root / "web/index.html").read_text(encoding="utf-8")
blob = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
assert "/*CONTENT*/null/*END*/" in page
out = page.replace("/*CONTENT*/null/*END*/", blob)
dest = root / "app/src/main/assets/index.html"
dest.parent.mkdir(parents=True, exist_ok=True)
dest.write_text(out, encoding="utf-8")
c = data["courses"]
print(f"bundled {len(c)} course(s), {sum(len(x['questions']) for x in c)} questions -> {dest.relative_to(root)}")
