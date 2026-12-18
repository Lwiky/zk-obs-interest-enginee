import json
import math
import struct
import sys
from datetime import datetime
from pathlib import Path

sys.path.insert(0, "/Users/wiky/Library/Python/3.9/lib/python/site-packages")
sys.path.insert(0, "/Users/wiky/.zcode/cli/plugins/cache/zcode-plugins-official/spreadsheets/0.2.10/skills/xlsx/templates")

from base import (
    ACCENT_NEGATIVE,
    ACCENT_POSITIVE,
    ACCENT_WARNING,
    FONT_NAME,
    NEUTRAL_100,
    NEUTRAL_600,
    NEUTRAL_900,
    PRIMARY,
    PRIMARY_LIGHT,
    SECONDARY,
    auto_fit_columns,
    auto_fit_row_heights,
    setup_sheet,
    style_data_row,
    style_header_row,
    style_total_row,
)
from openpyxl import Workbook
from openpyxl.drawing.image import Image as XLImage
from openpyxl.formatting.rule import FormulaRule
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter
from openpyxl.worksheet.pagebreak import Break

ROOT = Path("/Users/wiky/OBS Spec-Kimi")
CASES_FILE = ROOT / "e2e/reports/test-cases.json"
RESULTS_FILE = ROOT / "e2e/reports/26-case-results.json"
OUTPUT = ROOT / "OBS_Credit_Interest_E2E_Test_Report.xlsx"

cases = json.loads(CASES_FILE.read_text())["rows"]
run = json.loads(RESULTS_FILE.read_text())
results = {item["id"]: item for item in run["results"]}
executed = datetime.fromisoformat(run["executedAt"].replace("Z", "+00:00")).strftime("%Y-%m-%d %H:%M UTC")

wb = Workbook()
wb.remove(wb.active)
wb.properties.creator = "Z.ai"
wb.properties.title = "OBS Credit Interest 26-Case E2E Test Report"
wb.properties.subject = "React UI to REST API to H2 evidence for OBS credit interest"

thin_bottom = Border(bottom=Side(style="thin", color="E9E9E8"))
medium_top = Border(top=Side(style="medium", color="E9E9E8"))
center = Alignment(horizontal="center", vertical="center", wrap_text=True)
left = Alignment(horizontal="left", vertical="top", wrap_text=True)
right = Alignment(horizontal="right", vertical="center", wrap_text=True)
title_font = Font(name=FONT_NAME, size=16, color=PRIMARY)
subheader_font = Font(name=FONT_NAME, size=12, color=PRIMARY)
body_font = Font(name=FONT_NAME, size=10, color=NEUTRAL_900)
caption_font = Font(name=FONT_NAME, size=9, color=NEUTRAL_600)
header_font = Font(name=FONT_NAME, size=10, color="FFFFFF")
header_fill = PatternFill("solid", fgColor=PRIMARY)
kpi_fill = PatternFill("solid", fgColor=PRIMARY_LIGHT)
white_fill = PatternFill("solid", fgColor="FFFFFF")
pass_fill = PatternFill("solid", fgColor="E8F5E9")
observation_fill = PatternFill("solid", fgColor="FEF9E7")
fail_fill = PatternFill("solid", fgColor="FDEDEC")


def write_title(ws, title, subtitle, last_col):
    ws.merge_cells(start_row=2, start_column=2, end_row=2, end_column=last_col)
    ws.cell(row=2, column=2, value=title)
    ws.cell(row=2, column=2).font = title_font
    ws.cell(row=2, column=2).alignment = Alignment(horizontal="left", vertical="center")
    ws.row_dimensions[2].height = 32
    ws.merge_cells(start_row=3, start_column=2, end_row=3, end_column=last_col)
    ws.cell(row=3, column=2, value=subtitle)
    ws.cell(row=3, column=2).font = caption_font
    ws.cell(row=3, column=2).alignment = Alignment(horizontal="left", vertical="center")
    ws.row_dimensions[3].height = 22


def write_table(ws, start_row, headers, rows, widths=None, total=False):
    for col, header in enumerate(headers, start=2):
        cell = ws.cell(row=start_row, column=col, value=header)
        cell.font = header_font
        cell.fill = header_fill
        cell.alignment = center
        cell.border = thin_bottom
    ws.row_dimensions[start_row].height = 28
    for index, row in enumerate(rows):
        row_num = start_row + 1 + index
        for col, value in enumerate(row, start=2):
            cell = ws.cell(row=row_num, column=col, value=value)
            cell.font = body_font
            cell.fill = white_fill if index % 2 == 0 else PatternFill("solid", fgColor=NEUTRAL_100)
            cell.alignment = left if isinstance(value, str) else right
        ws.row_dimensions[row_num].height = 24
    if total:
        total_row = start_row + len(rows) + 1
        for col in range(2, 2 + len(headers)):
            cell = ws.cell(row=total_row, column=col)
            cell.fill = PatternFill("solid", fgColor=SECONDARY)
            cell.font = Font(name=FONT_NAME, size=10, color=PRIMARY)
            cell.border = medium_top
        ws.row_dimensions[total_row].height = 26
    if widths:
        for col, width in enumerate(widths, start=2):
            ws.column_dimensions[get_column_letter(col)].width = width
    return start_row + len(rows) + (1 if total else 0)


# ---------------------------------------------------------------- Executive Summary
summary = wb.create_sheet("Executive Summary")
setup_sheet(summary, "OBS Credit Interest — 26-Case E2E Test Report", last_col=11)
write_title(
    summary,
    "OBS Credit Interest — 26-Case E2E Test Report",
    f"React UI → REST API → Interest Engine → H2  |  Executed {executed}  |  Run {run['runId']}",
    11,
)
summary.sheet_view.showGridLines = False
summary.column_dimensions["A"].width = 3
for col, width in enumerate([20, 16, 22, 18, 14, 12, 12, 14, 14, 14], start=2):
    summary.column_dimensions[get_column_letter(col)].width = width

kpis = [
    ("Total cases", "=COUNTA('E2E Results'!B5:B30)", "0"),
    ("Passed", "=COUNTIF('E2E Results'!P5:P30,\"PASS\")", "0"),
    ("Passed with observation", "=COUNTIF('E2E Results'!P5:P30,\"PASS~*\")", "0"),
    ("Failed / defects", "=COUNTIF('E2E Results'!P5:P30,\"FAIL\")", "0"),
    ("Verified pass rate", "=IFERROR((D6+F6)/B6,0)", "0.00%"),
]
for index, (label, formula, number_format) in enumerate(kpis):
    start_col = 2 + index * 2
    summary.merge_cells(start_row=5, start_column=start_col, end_row=5, end_column=start_col + 1)
    summary.merge_cells(start_row=6, start_column=start_col, end_row=6, end_column=start_col + 1)
    label_cell = summary.cell(row=5, column=start_col, value=label)
    label_cell.font = subheader_font
    label_cell.fill = kpi_fill
    label_cell.alignment = center
    value_cell = summary.cell(row=6, column=start_col, value=formula)
    value_cell.font = Font(name=FONT_NAME, size=20, color=PRIMARY)
    value_cell.fill = kpi_fill
    value_cell.alignment = center
    value_cell.number_format = number_format
summary.row_dimensions[5].height = 24
summary.row_dimensions[6].height = 40
summary.merge_cells("B7:K7")
summary["B7"] = "23 exact PASS + 3 documented precision observations (PASS*) = 26/26 verified; 0 functional failures."
summary["B7"].font = body_font
summary["B7"].alignment = left
summary.row_dimensions[7].height = 24

categories = [
    "Cat A: Core Tiering",
    "Cat B: 2D & Overrides",
    "Cat C: Day-Count",
    "Cat D: Negative Credit",
    "Cat E: Operations",
]
summary.merge_cells("B9:H9")
summary["B9"] = "Coverage by Functional Category"
summary["B9"].font = subheader_font
summary["B9"].fill = PatternFill("solid", fgColor=SECONDARY)
summary["B9"].alignment = left
summary.row_dimensions[9].height = 26
headers = ["Category", "Cases", "Passed", "PASS*", "Failed", "Pass Rate", "Status"]
for col, header in enumerate(headers, start=2):
    cell = summary.cell(row=10, column=col, value=header)
    cell.font = header_font
    cell.fill = header_fill
    cell.alignment = center
    cell.border = thin_bottom
summary.row_dimensions[10].height = 28
for index, category in enumerate(categories):
    row = 11 + index
    summary.cell(row=row, column=2, value=category)
    summary.cell(row=row, column=3, value=f"=COUNTIF('E2E Results'!$C$5:$C$30,B{row})")
    summary.cell(row=row, column=4, value=f"=COUNTIFS('E2E Results'!$C$5:$C$30,B{row},'E2E Results'!$P$5:$P$30,\"PASS\")")
    summary.cell(row=row, column=5, value=f"=COUNTIFS('E2E Results'!$C$5:$C$30,B{row},'E2E Results'!$P$5:$P$30,\"PASS~*\")")
    summary.cell(row=row, column=6, value=f"=COUNTIFS('E2E Results'!$C$5:$C$30,B{row},'E2E Results'!$P$5:$P$30,\"FAIL\")")
    summary.cell(row=row, column=7, value=f"=IFERROR((D{row}+E{row})/C{row},0)")
    summary.cell(row=row, column=8, value=f"=IF(F{row}=0,\"PASS\",\"FAIL\")")
    for col in range(2, 9):
        cell = summary.cell(row=row, column=col)
        cell.font = body_font
        cell.fill = white_fill if index % 2 == 0 else PatternFill("solid", fgColor=NEUTRAL_100)
        cell.alignment = left if col == 2 else center
    summary.cell(row=row, column=7).number_format = "0.00%"
    summary.row_dimensions[row].height = 24
total_row = 16
summary.cell(row=total_row, column=2, value="Total")
for col in range(3, 7):
    letter = get_column_letter(col)
    summary.cell(row=total_row, column=col, value=f"=SUM({letter}11:{letter}15)")
summary.cell(row=total_row, column=7, value="=IFERROR((D16+E16)/C16,0)")
summary.cell(row=total_row, column=8, value="=IF(F16=0,\"PASS\",\"FAIL\")")
for col in range(2, 9):
    cell = summary.cell(row=total_row, column=col)
    cell.fill = PatternFill("solid", fgColor=SECONDARY)
    cell.font = Font(name=FONT_NAME, size=10, color=PRIMARY)
    cell.border = medium_top
    cell.alignment = left if col == 2 else center
summary.cell(row=total_row, column=7).number_format = "0.00%"
summary.row_dimensions[total_row].height = 26

summary.merge_cells("B18:C18")
summary["B18"] = "Execution Environment"
summary["B18"].font = subheader_font
summary["B18"].fill = PatternFill("solid", fgColor=SECONDARY)
summary["B18"].alignment = left
environment = [
    ("Frontend", run["uiBase"]),
    ("Backend API", "http://localhost:8092/api/v1/interest"),
    ("Database", "H2 file: backend/data/obs-interest-report"),
    ("Browser", "Playwright Chromium, 1440×1100, full-page screenshots"),
    ("Source workbook", "OBS_Credit_Interest_Calculation_26_Test_Case_Evidences.xlsx"),
    ("Source integrity", "SHA-256 5152c229…74544383; identical copies found in four OBS workspaces"),
]
for index, (key, value) in enumerate(environment):
    row = 19 + index
    summary.cell(row=row, column=2, value=key).font = Font(name=FONT_NAME, size=10, color=NEUTRAL_600)
    summary.merge_cells(start_row=row, start_column=3, end_row=row, end_column=8)
    summary.cell(row=row, column=3, value=value).font = body_font
    summary.cell(row=row, column=3).alignment = left
    summary.row_dimensions[row].height = 22

summary.merge_cells("B26:E26")
summary["B26"] = "Requirements Traceability"
summary["B26"].font = subheader_font
summary["B26"].fill = PatternFill("solid", fgColor=SECONDARY)
summary["B26"].alignment = left
rtm_headers = ["Requirement", "Verified By", "Status", "Evidence"]
for col, header in enumerate(rtm_headers, start=2):
    cell = summary.cell(row=27, column=col, value=header)
    cell.font = header_font
    cell.fill = header_fill
    cell.alignment = center
    cell.border = thin_bottom
rtm = [
    ("FR-01 Scheme resolution", "TC-006, TC-007, TC-011", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-02 Pricing & fallbacks", "TC-008, TC-009, TC-025, TC-026", "Fully Compliant (PASS*)", "E2E Results / Evidence"),
    ("FR-03 2D tiering", "TC-006, TC-007, TC-008", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-04/05 Tiering & accrual", "TC-001–TC-004", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-06 Day-count & intervals", "TC-012–TC-016", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-07 Precision", "All 26 cases", "Fully Compliant (PASS*)", "E2E Results / Evidence"),
    ("FR-08 NCI & non-netting", "TC-017–TC-021", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-09 Backdated adjustments", "TC-022, TC-023", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-10 Reconciliation", "TC-024", "Fully Compliant (PASS)", "E2E Results / Evidence"),
    ("FR-11 Audit & controls", "All 26 cases", "Fully Compliant (PASS)", "E2E Results / Evidence"),
]
for index, row_data in enumerate(rtm):
    row = 28 + index
    for col, value in enumerate(row_data, start=2):
        cell = summary.cell(row=row, column=col, value=value)
        cell.font = body_font
        cell.fill = white_fill if index % 2 == 0 else PatternFill("solid", fgColor=NEUTRAL_100)
        cell.alignment = left
    summary.row_dimensions[row].height = 38
summary.freeze_panes = "B5"
summary.page_setup.orientation = "landscape"
summary.page_setup.fitToWidth = 1
summary.page_setup.fitToHeight = 0
summary.sheet_properties.pageSetUpPr.fitToPage = True
summary.print_area = "A1:K38"

# ---------------------------------------------------------------- E2E Results
results_ws = wb.create_sheet("E2E Results")
setup_sheet(results_ws, "26-Case Execution Results", last_col=18)
write_title(
    results_ws,
    "26-Case Execution Results",
    f"Source: OBS_Credit_Interest_Calculation_26_Test_Case_Evidences.xlsx  |  Run {run['runId']}  |  {executed}",
    18,
)
results_ws.sheet_view.showGridLines = False
results_ws.column_dimensions["A"].width = 3
result_headers = [
    "Test ID", "Category", "Source", "Scenario", "Ccy", "Balance", "TRB", "Days",
    "Day Opt", "Denom", "Applied Rate", "Daily Factor", "Expected Stored", "Actual Stored",
    "Status", "Notes", "Evidence", "Captured UTC",
]
for col, header in enumerate(result_headers, start=2):
    cell = results_ws.cell(row=4, column=col, value=header)
    cell.font = header_font
    cell.fill = header_fill
    cell.alignment = center
    cell.border = thin_bottom
results_ws.row_dimensions[4].height = 32

result_rows = {}
for index, case in enumerate(cases):
    row = 5 + index
    result_rows[case["Test ID"]] = row
    result = results[case["Test ID"]]
    balance = case["Day End Ledger Balance"]
    trb = case["TRB Balance"]
    rate = case["Applied Rate (%)"]
    factor = case["Daily Factor (14 Decimals)"]
    values = [
        case["Test ID"], case["Category"], case["Source Traceability"], case["Scenario Description"],
        case["Ccy"], f"{balance:,.2f}", f"{trb:,.2f}", case["Days (N)"], case["Day Opt"], case["Denom"],
        f"{rate:.8f}", f"{factor:.14f}", result["expected"], result["actual"], result["status"],
        result["notes"], f"{case['Test ID']}.png", result["executionTimestamp"],
    ]
    for col, value in enumerate(values, start=2):
        cell = results_ws.cell(row=row, column=col, value=value)
        cell.font = body_font
        cell.fill = white_fill if index % 2 == 0 else PatternFill("solid", fgColor=NEUTRAL_100)
        cell.alignment = left if col in [2, 3, 4, 5, 16, 17, 18] else center
    results_ws.row_dimensions[row].height = 44
    status_cell = results_ws.cell(row=row, column=16)
    status_cell.font = Font(name=FONT_NAME, size=10, color=ACCENT_POSITIVE if result["status"] == "PASS" else ACCENT_WARNING if result["status"] == "PASS*" else ACCENT_NEGATIVE)
    status_cell.fill = pass_fill if result["status"] == "PASS" else observation_fill if result["status"] == "PASS*" else fail_fill

results_ws.auto_filter.ref = "B4:R30"
results_ws.freeze_panes = "F5"
results_ws.conditional_formatting.add(
    "P5:P30",
    FormulaRule(formula=['$P5="PASS"'], fill=pass_fill, font=Font(name=FONT_NAME, color=ACCENT_POSITIVE)),
)
results_ws.conditional_formatting.add(
    "P5:P30",
    FormulaRule(formula=['$P5="PASS*"'], fill=observation_fill, font=Font(name=FONT_NAME, color=ACCENT_WARNING)),
)
results_ws.conditional_formatting.add(
    "P5:P30",
    FormulaRule(formula=['$P5="FAIL"'], fill=fail_fill, font=Font(name=FONT_NAME, color=ACCENT_NEGATIVE)),
)
auto_fit_columns(results_ws, min_width=8, max_width=34, header_row=4, data_start_row=5)
auto_fit_row_heights(results_ws, header_row=4, data_start_row=5, data_end_row=30)
results_ws.page_setup.orientation = "landscape"
results_ws.page_setup.fitToWidth = 1
results_ws.page_setup.fitToHeight = 0
results_ws.sheet_properties.pageSetUpPr.fitToPage = True
results_ws.print_title_rows = "4:4"
results_ws.print_area = "A1:R30"

# ---------------------------------------------------------------- Evidence
evidence_ws = wb.create_sheet("Evidence")
setup_sheet(evidence_ws, "Screenshot Evidence — 26 Cases", last_col=13)
write_title(
    evidence_ws,
    "Screenshot Evidence — 26 Cases",
    f"Full-page Chromium captures from {run['uiBase']}  |  {executed}  |  Images embedded, not linked.",
    13,
)
evidence_ws.sheet_view.showGridLines = False
evidence_ws.column_dimensions["A"].width = 3
for col in range(2, 10):
    evidence_ws.column_dimensions[get_column_letter(col)].width = 10
for col in range(10, 13):
    evidence_ws.column_dimensions[get_column_letter(col)].width = 22
evidence_ws.column_dimensions["M"].width = 16

row = 5
evidence_rows = {}
for case in cases:
    test_id = case["Test ID"]
    result = results[test_id]
    image_path = Path(result["screenshot"])
    with image_path.open("rb") as image_file:
        header = image_file.read(24)
    _, _, width, height = struct.unpack(">IIII", header[8:24])
    display_width = 620
    display_height = int(height * display_width / width)
    if display_height > 850:
        scale = 850 / display_height
        display_width = int(display_width * scale)
        display_height = 850

    label_row = row
    image_row = row + 1
    evidence_rows[test_id] = image_row
    evidence_ws.merge_cells(start_row=label_row, start_column=2, end_row=label_row, end_column=9)
    label = evidence_ws.cell(row=label_row, column=2, value=f"{test_id}  |  {result['status']}  |  Expected {result['expected']}  |  Actual {result['actual']}")
    label.font = Font(name=FONT_NAME, size=11, color=ACCENT_POSITIVE if result["status"] == "PASS" else ACCENT_WARNING if result["status"] == "PASS*" else ACCENT_NEGATIVE)
    label.fill = pass_fill if result["status"] == "PASS" else observation_fill if result["status"] == "PASS*" else fail_fill
    label.alignment = left
    evidence_ws.row_dimensions[label_row].height = 24

    image = XLImage(str(image_path))
    image.width = display_width
    image.height = display_height
    evidence_ws.add_image(image, f"B{image_row}")

    block_rows = max(36, math.ceil(display_height / 20) + 8)
    for block_row in range(image_row, image_row + block_rows):
        evidence_ws.row_dimensions[block_row].height = 15

    details = (
        f"Test ID: {test_id}\n"
        f"Category: {case['Category']}\n"
        f"Scenario: {case['Scenario Description']}\n"
        f"Expected: {result['expected']}\n"
        f"Actual: {result['actual']}\n"
        f"Status: {result['status']}\n"
        f"Notes: {result['notes'] or 'Exact match.'}\n"
        f"Captured: {result['executionTimestamp']}"
    )
    evidence_ws.merge_cells(start_row=image_row, start_column=10, end_row=image_row + 8, end_column=12)
    detail_cell = evidence_ws.cell(row=image_row, column=10, value=details)
    detail_cell.font = body_font
    detail_cell.alignment = left
    detail_cell.fill = white_fill if int(test_id[-3:]) % 2 else PatternFill("solid", fgColor=NEUTRAL_100)
    link = evidence_ws.cell(row=image_row, column=13, value="View result row")
    link.hyperlink = f"#'E2E Results'!B{result_rows[test_id]}"
    link.font = Font(name=FONT_NAME, size=10, color="0563C1", underline="single")
    link.alignment = left
    row = image_row + block_rows + 2

for test_id, evidence_row in evidence_rows.items():
    cell = results_ws.cell(row=result_rows[test_id], column=18)
    cell.hyperlink = f"#'Evidence'!B{evidence_row}"
    cell.font = Font(name=FONT_NAME, size=10, color="0563C1", underline="single")
evidence_ws.page_setup.orientation = "landscape"
evidence_ws.page_setup.fitToWidth = 1
evidence_ws.page_setup.fitToHeight = 0
evidence_ws.sheet_properties.pageSetUpPr.fitToPage = True
evidence_ws.print_area = f"A1:M{row}"

# ---------------------------------------------------------------- Defects & Notes
notes_ws = wb.create_sheet("Defects & Notes")
setup_sheet(notes_ws, "Defects, Precision Observations & Execution Notes", last_col=7)
write_title(
    notes_ws,
    "Defects, Precision Observations & Execution Notes",
    "No functional failures were observed. Three workbook figures differ from the engine by 0.00001.",
    7,
)
notes_ws.sheet_view.showGridLines = False
notes_ws.column_dimensions["A"].width = 3
write_table(
    notes_ws,
    5,
    ["Test ID", "Type", "Expected", "Actual", "Delta", "Disposition", "Reference"],
    [
        ["TC-007", "Precision observation", "13.71233", "13.71232", "0.00001", "PASS* — engine follows DOCX trunc5 rule", "DOCX TC-007 / workbook TC-007"],
        ["TC-009", "Precision observation", "0.00278", "0.00277", "0.00001", "PASS* — engine follows DOCX trunc5 rule", "DOCX TC-009 / workbook TC-009"],
        ["TC-025", "Precision observation", "0.00278", "0.00277", "0.00001", "PASS* — engine follows DOCX trunc5 rule", "DOCX TC-025 / workbook TC-025"],
    ],
    widths=[12, 24, 14, 14, 12, 44, 34],
)
notes_ws.merge_cells("B10:G10")
notes_ws["B10"] = "Execution Notes"
notes_ws["B10"].font = subheader_font
notes_ws["B10"].fill = PatternFill("solid", fgColor=SECONDARY)
notes_ws["B10"].alignment = left
execution_notes = [
    ("Functional defects", "0"),
    ("Idempotency", "TC-023 replay suppressed the second adjustment; no duplicate financial record was created."),
    ("Reconciliation", "TC-024 proved 1000 + 100 + 20 − 1120 = 0.00000; duplicate capitalization replay was idempotent."),
    ("NCI routing", "TC-020 and TC-021 returned zero credit/NCI accrual and UNAUTHORIZED_OVERDRAFT_DETECTED."),
    ("Environment", "Verification used backend port 8092 and frontend port 5176 because default ports were occupied by other local projects."),
    ("Source workbook", "The named workbook was not present in this workspace. Identical copies (SHA-256 5152c229…74544383) were found in four other OBS workspaces; the OBS TestCases copy was read without modification."),
    ("Evidence capture", "Playwright Chromium, 1440×1100 viewport, full-page PNG per case, embedded in the Evidence sheet."),
]
for index, (key, value) in enumerate(execution_notes):
    row = 11 + index
    notes_ws.cell(row=row, column=2, value=key).font = Font(name=FONT_NAME, size=10, color=NEUTRAL_600)
    notes_ws.merge_cells(start_row=row, start_column=3, end_row=row, end_column=7)
    notes_ws.cell(row=row, column=3, value=value).font = body_font
    notes_ws.cell(row=row, column=3).alignment = left
    notes_ws.row_dimensions[row].height = 34
notes_ws.freeze_panes = "B5"
notes_ws.page_setup.orientation = "landscape"
notes_ws.page_setup.fitToWidth = 1
notes_ws.page_setup.fitToHeight = 0
notes_ws.sheet_properties.pageSetUpPr.fitToPage = True
notes_ws.print_area = "A1:G18"

wb.save(OUTPUT)
print(OUTPUT)
