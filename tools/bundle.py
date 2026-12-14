"""Builds the app pages from web/index.html + content/content.json + update/version.json.

Writes:
  app/src/main/assets/app.html    the app inside the APK (works offline)
  app/src/main/assets/index.html  a tiny loader: runs a newer downloaded app part if there is one
  update/app.html                 what installed apps download as an over-the-air update

Run it before every commit that changes web/, content/ or update/version.json:
  python3 tools/bundle.py
"""
import json, pathlib
root = pathlib.Path(__file__).resolve().parent.parent
data = json.loads((root / "content/content.json").read_text(encoding="utf-8"))
ver = json.loads((root / "update/version.json").read_text(encoding="utf-8"))
page = (root / "web/index.html").read_text(encoding="utf-8")
for mark in ("/*CONTENT*/null/*END*/", "/*APPV*/0"):
    assert mark in page, f"{mark} missing from web/index.html"
blob = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
app = page.replace("/*CONTENT*/null/*END*/", blob).replace("/*APPV*/0", str(int(ver["v"])))

loader = f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><style>html,body{{background:#1b2a2a;margin:0}}</style></head>
<body><script>
// Boot loader: run the newest downloaded version if there is one, otherwise the built-in app.
var BUILT_IN={int(ver["v"])};
try{{var v=+localStorage.getItem('darsi.appV')||0,h=localStorage.getItem('darsi.appHtml');
 if(h&&v>BUILT_IN&&h.indexOf('APP_VERSION='+v+';')>0){{document.open();document.write(h);document.close();}}else{{location.replace('app.html');}}
}}catch(e){{location.replace('app.html');}}
</script></body></html>
"""
assets = root / "app/src/main/assets"
assets.mkdir(parents=True, exist_ok=True)
(assets / "app.html").write_text(app, encoding="utf-8")
(assets / "index.html").write_text(loader, encoding="utf-8")
(root / "update/app.html").write_text(app, encoding="utf-8")
print(f"app version {ver['v']}, apk {ver.get('apk')}, {sum(len(c['questions']) for c in data['courses'])} questions")
