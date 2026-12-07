"""Look up a dock tab in a uiautomator dump by its text or content description.
  ci-tap.py ui.xml LABEL             -> prints "x y" (its centre) or exits 1 if not found
  ci-tap.py ui.xml LABEL --selected  -> exits 0 if that tab is selected, 1 otherwise"""
import re
import sys

path, label = sys.argv[1], sys.argv[2]
xml = open(path, encoding="utf-8").read()
for n in re.findall(r"<node ([^>]*?)/?>", xml):
    a = dict(re.findall(r'([\w-]+)="([^"]*)"', n))
    if label in (a.get("text"), a.get("content-desc")):
        if "--selected" in sys.argv:
            if a.get("selected") == "true":
                sys.exit(0)
            continue
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", a["bounds"]))
        print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
        sys.exit(0)
sys.exit(1)
