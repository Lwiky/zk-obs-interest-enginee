import json
import sys
sys.path.insert(0, "/Users/wiky/Library/Python/3.9/lib/python/site-packages")
from openpyxl import load_workbook

path = sys.argv[1]
wb = load_workbook(path, read_only=False, data_only=False)
ws = wb["Test Evidences (26 TCs)"]
headers = [ws.cell(row=4, column=c).value for c in range(1, 19)]
rows = []
for r in range(5, 31):
    rows.append({headers[c - 1] or f"Column {c}": ws.cell(row=r, column=c).value for c in range(1, 19)})
print(json.dumps({"headers": headers, "rows": rows}, ensure_ascii=False, indent=2, default=str))
