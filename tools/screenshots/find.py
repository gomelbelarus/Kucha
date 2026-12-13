import sys, re, xml.etree.ElementTree as ET
path, attr, value = sys.argv[1:4]
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(0)
best = None
for n in root.iter('node'):
    v = n.get(attr) or ''
    if v == value or (best is None and value in v):
        b = re.findall(r'\d+', n.get('bounds', ''))
        if len(b) == 4:
            x1, y1, x2, y2 = map(int, b)
            cand = ((x1 + x2) // 2, (y1 + y2) // 2)
            if v == value:
                best = cand; break
            best = cand
if best: print(best[0], best[1])
