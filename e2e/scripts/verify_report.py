import json
import sys
sys.path.insert(0, "/Users/wiky/Library/Python/3.9/lib/python/site-packages")
from openpyxl import load_workbook

path = sys.argv[1]
wb = load_workbook(path, data_only=True)
summary = wb["Executive Summary"]
results = wb["E2E Results"]
evidence = wb["Evidence"]
statuses = [results.cell(row=r, column=16).value for r in range(5, 31)]
report = {
    "kpis": {
        "total": summary["B6"].value,
        "passed": summary["D6"].value,
        "passed_with_observation": summary["F6"].value,
        "failed": summary["H6"].value,
        "pass_rate": summary["J6"].value,
    },
    "categories": [
        {
            "category": summary.cell(row=r, column=2).value,
            "cases": summary.cell(row=r, column=3).value,
            "passed": summary.cell(row=r, column=4).value,
            "pass_star": summary.cell(row=r, column=5).value,
            "failed": summary.cell(row=r, column=6).value,
            "pass_rate": summary.cell(row=r, column=7).value,
            "status": summary.cell(row=r, column=8).value,
        }
        for r in range(11, 17)
    ],
    "status_counts": {status: statuses.count(status) for status in set(statuses)},
    "evidence_images": len(evidence._images),
    "evidence_rows": evidence.max_row,
    "result_rows": results.max_row,
}
print(json.dumps(report, indent=2, default=str))
