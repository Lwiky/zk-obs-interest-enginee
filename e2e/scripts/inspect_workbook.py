import json
import sys
sys.path.insert(0, "/Users/wiky/Library/Python/3.9/lib/python/site-packages")
from openpyxl import load_workbook

path = sys.argv[1]
wb = load_workbook(path, read_only=False, data_only=False)
summary = {
    "sheets": wb.sheetnames,
    "properties": {"creator": wb.properties.creator, "title": wb.properties.title},
    "details": {},
}
for ws in wb.worksheets:
    rows = []
    max_row = min(ws.max_row, 80)
    max_col = min(ws.max_column, 12)
    for row in ws.iter_rows(min_row=1, max_row=max_row, max_col=max_col):
        values = [cell.value for cell in row]
        if any(value is not None for value in values):
            rows.append({"row": row[0].row, "values": values})
    summary["details"][ws.title] = {
        "max_row": ws.max_row,
        "max_column": ws.max_column,
        "images": len(getattr(ws, "_images", [])),
        "merged_ranges": [str(r) for r in ws.merged_cells.ranges],
        "rows": rows,
    }
print(json.dumps(summary, ensure_ascii=False, indent=2, default=str))
