"""Look up a dock tab in a uiautomator dump by its text or content description.
  ci-tap.py ui.xml LABEL             -> prints "x y" (its centre) or exits 1 if not found
  ci-tap.py ui.xml LABEL --selected  -> exits 0 if that tab is selected, 1 otherwise
Compose puts the tab's selected state on the tab and the label on a child, so a tab counts as
selected when a selected element contains the label's centre."""
import re
import sys

path, label = sys.argv[1], sys.argv[2]
xml = open(path, encoding="utf-8").read()
nodes = [dict(re.findall(r'([\w-]+)="([^"]*)"', n)) for n in re.findall(r"<node ([^>]*?)/?>", xml)]
box = lambda a: tuple(map(int, re.findall(r"\d+", a.get("bounds", "[0,0][0,0]"))))
for a in nodes:
    if label in (a.get("text"), a.get("content-desc")):
        x1, y1, x2, y2 = box(a)
        cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
        if "--selected" in sys.argv:
            hit = any(
                n.get("selected") == "true" and box(n)[0] <= cx <= box(n)[2] and box(n)[1] <= cy <= box(n)[3]
                for n in nodes
            )
            if hit:
                sys.exit(0)
            continue
        print(f"{cx} {cy}")
        sys.exit(0)
sys.exit(1)
