import collections
import json
import sys
from datetime import datetime, timezone
from pathlib import Path
from string import Template

LOG = Path(sys.argv[1])
OUTPUT = Path(sys.argv[2])
records = [json.loads(line) for line in LOG.read_text().splitlines() if line.strip()]

PLANNING = {
    "turn_72ce7e00-a80b-4bc3-a3d0-bc4541a6feba",
    "turn_eb2e37a3-3046-476f-a280-4698aeea93be",
    "turn_f5fe49b7-ae80-484d-877d-8eee760e34c5",
    "turn_c8cab3b3-4d06-41a7-a88e-addab0a9ff62",
}
BUILD = PLANNING | {
    "turn_9ea2ea3c-d1c3-491c-b10c-f2a60239559f",
    "turn_99b7b8f5-b14c-4f4f-b86d-52fb1b296c63",
    "turn_6dd7bef4-d7dd-4565-bdfc-57d34efb4d6b",
}
STAGE_1 = "turn_9ea2ea3c-d1c3-491c-b10c-f2a60239559f"
STAGE_2 = "turn_99b7b8f5-b14c-4f4f-b86d-52fb1b296c63"
STAGE_3 = "turn_6dd7bef4-d7dd-4565-bdfc-57d34efb4d6b"


def empty():
    return collections.Counter()


def add_usage(counter, record):
    for key, value in record.get("response", {}).get("usage", {}).items():
        counter[key] += value or 0


def subset(turn_ids):
    rows = [r for r in records if r.get("turnId") in turn_ids]
    counter = empty()
    for row in rows:
        add_usage(counter, row)
        counter["durationMs"] += row.get("durationMs", 0) or 0
    counter["calls"] = len(rows)
    return counter


def duration(ms):
    seconds = int(round(ms / 1000))
    minutes, seconds = divmod(seconds, 60)
    hours, minutes = divmod(minutes, 60)
    parts = []
    if hours:
        parts.append(f"{hours}h")
    if minutes or hours:
        parts.append(f"{minutes}m")
    parts.append(f"{seconds}s")
    return " ".join(parts)


def num(value):
    return f"{int(value):,}"


def pct(value, total):
    return f"{(value / total * 100) if total else 0:.1f}%"


total = empty()
models = collections.defaultdict(empty)
tools = {}

for record in records:
    model = record.get("model", {}).get("modelId", "unknown")
    models[model]["calls"] += 1
    models[model]["durationMs"] += record.get("durationMs", 0) or 0
    total["calls"] += 1
    total["durationMs"] += record.get("durationMs", 0) or 0
    add_usage(total, record)
    add_usage(models[model], record)
    for call in record.get("response", {}).get("toolCalls", []):
        tools.setdefault(call.get("id"), (call.get("name", "unknown"), model, record.get("turnId")))
    if record.get("turnId") in PLANNING:
        for message in record.get("request", {}).get("body", {}).get("messages", []):
            if message.get("role") != "assistant":
                continue
            content = message.get("content", [])
            if not isinstance(content, list):
                continue
            for block in content:
                if isinstance(block, dict) and block.get("type") == "tool_use":
                    tools.setdefault(block.get("id"), (block.get("name"), "kimi-k3.1-pro", record.get("turnId")))

tool_counts = collections.Counter(value[0] for value in tools.values())
tool_model_counts = collections.Counter(value[1] for value in tools.values())
build = subset(BUILD)
stage1 = subset({STAGE_1})
stage2 = subset({STAGE_2})
stage3 = subset({STAGE_3})
planning = subset(PLANNING)
build_tools = sum(1 for value in tools.values() if value[2] in BUILD)
other_calls = total["calls"] - build["calls"]
other_tools = len(tools) - build_tools
other_tokens = total["totalTokens"] - build["totalTokens"]
other_duration = total["durationMs"] - build["durationMs"]
kimi_models = {name: values for name, values in models.items() if "kimi" in name.lower()}
other_models = {name: values for name, values in models.items() if "kimi" not in name.lower()}
kimi_tokens = sum(values["totalTokens"] for values in kimi_models.values())
kimi_calls = sum(values["calls"] for values in kimi_models.values())
kimi_tools = sum(count for model, count in tool_model_counts.items() if "kimi" in model.lower())
kimi_duration = sum(values["durationMs"] for values in kimi_models.values())
other_model_tokens = sum(values["totalTokens"] for values in other_models.values())
other_model_calls = sum(values["calls"] for values in other_models.values())
other_model_tools = sum(count for model, count in tool_model_counts.items() if "kimi" not in model.lower())
other_model_duration = sum(values["durationMs"] for values in other_models.values())

purposes = {
    "Write": "Create specifications, source code, SQL, tests, reports, and configuration.",
    "Bash": "Install dependencies, compile, test, run servers, inspect files, and generate reports.",
    "Edit": "Apply targeted fixes to source, tests, and reports.",
    "Read": "Inspect specifications, logs, and project files.",
    "TaskStop": "Stop background commands, servers, and delegated tasks.",
    "SendMessage": "Coordinate and resume delegated agents.",
    "Agent": "Launch exploration and implementation subagents.",
    "TodoWrite": "Maintain implementation plans and progress state.",
    "Skill": "Load DOCX, PPTX, and XLSX processing skills.",
    "mcp__plugin_documents_documents__read_document": "Read the OBS functional specification and test cases.",
    "ReadSession": "Read session metadata for usage reporting.",
    "AskUserQuestion": "Clarify the intended meaning of SDD.",
    "mcp__plugin_documents_documents__open_document": "Open the functional specification.",
    "mcp__plugin_presentations_presentations__open_document": "Open the OBS design presentation.",
    "mcp__plugin_presentations_presentations__read_document": "Read the design and precision contract.",
    "ExitPlanMode": "Submit the implementation plan for approval.",
}
display_tool = {
    "mcp__plugin_documents_documents__read_document": "documents · read_document",
    "mcp__plugin_documents_documents__open_document": "documents · open_document",
    "mcp__plugin_presentations_presentations__open_document": "presentations · open_document",
    "mcp__plugin_presentations_presentations__read_document": "presentations · read_document",
}

categories = collections.Counter()
for name, count in tool_counts.items():
    if name in {"Write", "Edit", "Read"}:
        categories["File & code"] += count
    elif name == "Bash":
        categories["Shell & build"] += count
    elif name == "TaskStop":
        categories["Process control"] += count
    elif name in {"Agent", "SendMessage"}:
        categories["Agents & messaging"] += count
    elif name in {"TodoWrite", "ExitPlanMode", "AskUserQuestion"}:
        categories["Planning & interaction"] += count
    elif name.startswith("mcp__plugin_"):
        categories["Document reading"] += count
    elif name == "Skill":
        categories["Skills"] += count
    else:
        categories["Session inspection & other"] += count

category_rows = "\n".join(
    f'<div class="bar-row"><span class="bar-label">{name}</span>'
    f'<div class="bar-track"><div class="bar-fill" style="width:{count / len(tools) * 100:.1f}%"></div></div>'
    f'<span class="bar-value">{num(count)} · {pct(count, len(tools))}</span></div>'
    for name, count in categories.most_common()
)
tool_rows = "\n".join(
    f'<tr><td>{display_tool.get(name, name)}</td><td class="num">{num(count)}</td>'
    f'<td class="num">{pct(count, len(tools))}</td><td>{purposes.get(name, "Session support activity.")}</td></tr>'
    for name, count in tool_counts.most_common()
)
model_order = sorted(models, key=lambda name: (0 if "kimi" in name.lower() else 1, -models[name]["totalTokens"]))
model_rows = "\n".join(
    f'<tr><td>{name}</td><td class="num">{num(values["calls"])}</td>'
    f'<td class="num">{num(values["inputTokens"]) if values["inputTokens"] else "—"}</td>'
    f'<td class="num">{num(values["outputTokens"]) if values["outputTokens"] else "—"}</td>'
    f'<td class="num">{num(values["totalTokens"]) if values["totalTokens"] else "—"}</td>'
    f'<td class="num">{duration(values["durationMs"])}</td></tr>'
    for name, values in ((name, models[name]) for name in model_order)
)
tool_model_rows = "\n".join(
    f'<tr><td>{name}</td><td class="num">{num(tool_model_counts[name])}</td>'
    f'<td class="num">{pct(tool_model_counts[name], len(tools))}</td></tr>'
    for name in sorted(tool_model_counts, key=lambda n: (-tool_model_counts[n], n))
)


def stage_row(label, values, tool_count, css=""):
    return (
        f'<tr class="{css}"><td>{label}</td><td class="num">{num(values["calls"])}</td>'
        f'<td class="num">{num(tool_count)}</td>'
        f'<td class="num">{num(values["inputTokens"]) if values["inputTokens"] else "—"}</td>'
        f'<td class="num">{num(values["outputTokens"]) if values["outputTokens"] else "—"}</td>'
        f'<td class="num">{num(values["totalTokens"]) if values["totalTokens"] else "—"}</td>'
        f'<td class="num">{duration(values["durationMs"])}</td></tr>'
    )


stage_tools_1 = sum(1 for value in tools.values() if value[2] == STAGE_1)
stage_tools_2 = sum(1 for value in tools.values() if value[2] == STAGE_2)
stage_tools_3 = sum(1 for value in tools.values() if value[2] == STAGE_3)
stage_rows = "\n".join([
    stage_row("Planning & specification discovery", planning, len([1 for v in tools.values() if v[2] in PLANNING])),
    stage_row("Implementation stage 1", stage1, stage_tools_1),
    stage_row("Implementation stage 2", stage2, stage_tools_2),
    stage_row("Final integration & E2E", stage3, stage_tools_3),
    stage_row("Core build subtotal", build, build_tools, "subtotal"),
    stage_row("Other session activity · run app, reports, statistics", {
        "calls": other_calls, "inputTokens": total["inputTokens"] - build["inputTokens"],
        "outputTokens": total["outputTokens"] - build["outputTokens"],
        "totalTokens": other_tokens, "durationMs": other_duration,
    }, other_tools),
    stage_row("Session total · all models", total, len(tools), "total"),
])
starts = [r["startedAt"] for r in records if r.get("startedAt")]
ends = [r["completedAt"] for r in records if r.get("completedAt")]
generated = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
cache_share = pct(total["cacheReadTokens"], total["inputTokens"])

html = Template(r'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>OBS Credit Interest — Session Token & Tooling Report</title>
<style>
:root{--red:#db0011;--ink:#191b1f;--muted:#667085;--line:#e5e7eb;--soft:#f6f7f9;--green:#087443;--green-soft:#ecfdf3;--blue:#175cd3;--blue-soft:#eff8ff;--amber-soft:#fffaeb;--amber:#b54708}
*{box-sizing:border-box}body{margin:0;background:linear-gradient(180deg,#f8f9fb,#eef1f4);color:var(--ink);font-family:Inter,ui-sans-serif,system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif;line-height:1.5}
.shell{width:min(1180px,calc(100% - 32px));margin:0 auto;padding:32px 0 48px}.hero,section{background:#fff;border:1px solid var(--line);border-radius:20px;box-shadow:0 20px 50px rgba(15,23,42,.07)}.hero{padding:clamp(24px,4vw,42px)}section{margin-top:26px;padding:clamp(20px,3vw,30px)}
.brand{display:flex;align-items:center;gap:16px;margin-bottom:20px}.brand-mark{width:58px;height:58px;display:grid;place-items:center;background:var(--red);color:#fff;font-weight:850;letter-spacing:-.04em;box-shadow:0 14px 28px rgba(219,0,17,.2)}
.eyebrow{color:var(--red);font-size:12px;font-weight:800;letter-spacing:.14em;text-transform:uppercase}h1{margin:4px 0 0;font-size:clamp(28px,4vw,42px);line-height:1.08;letter-spacing:-.04em}h2{margin:0;font-size:24px;letter-spacing:-.03em}h3{margin:24px 0 10px;font-size:16px}
.subtitle{max-width:850px;color:var(--muted);font-size:17px;margin:14px 0 0}.badges{display:flex;flex-wrap:wrap;gap:8px;margin-top:18px}.badge{display:inline-flex;padding:6px 10px;border-radius:999px;font-size:12px;font-weight:800}.badge.red{background:#fff1f3;color:var(--red)}.badge.green{background:var(--green-soft);color:var(--green)}.badge.blue{background:var(--blue-soft);color:var(--blue)}
.meta{display:flex;flex-wrap:wrap;gap:10px 24px;margin-top:16px;color:var(--muted);font-size:13px}.meta strong{color:var(--ink)}.print-button{float:right;border:1px solid var(--line);background:#fff;color:var(--ink);border-radius:999px;padding:10px 16px;font:inherit;font-weight:750;cursor:pointer}
.kpi-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin-top:26px}.kpi{background:var(--soft);border:1px solid var(--line);border-radius:16px;padding:20px}.kpi.primary{background:#fff1f3;border-color:#fecdca}.kpi .label{color:var(--muted);font-size:12px;font-weight:800;text-transform:uppercase;letter-spacing:.06em}.kpi .value{display:block;margin-top:8px;font-size:clamp(24px,3vw,34px);font-weight:820;letter-spacing:-.04em}.kpi.primary .value{color:var(--red)}.kpi .note{display:block;color:var(--muted);font-size:12px;margin-top:6px}
.section-intro{color:var(--muted);margin:8px 0 20px}.scope-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px}.scope-card{border:1px solid var(--line);border-radius:16px;padding:20px}.scope-card.build{background:#fff1f3;border-color:#fecdca}.scope-card .label{color:var(--muted);font-size:12px;font-weight:800;text-transform:uppercase}.scope-card .number{display:block;margin-top:6px;font-size:26px;font-weight:820;letter-spacing:-.03em}.scope-card.build .number{color:var(--red)}.scope-card p{margin:8px 0 0;color:var(--muted);font-size:13px}
.token-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px}.token-card{border:1px solid var(--line);border-radius:14px;padding:18px}.token-card .label{color:var(--muted);font-size:12px;font-weight:800;text-transform:uppercase}.token-card .number{display:block;margin-top:6px;font-size:26px;font-weight:820;letter-spacing:-.03em}.token-card.cache{background:var(--blue-soft);border-color:#d1e9ff}.token-card.cache .number{color:var(--blue)}
.bar-row{display:grid;grid-template-columns:210px 1fr 100px;align-items:center;gap:14px;margin:14px 0}.bar-label{font-weight:700}.bar-track{height:14px;background:var(--soft);border-radius:999px;overflow:hidden}.bar-fill{height:100%;border-radius:999px;background:var(--red}.bar-value{text-align:right;font-variant-numeric:tabular-nums;font-weight:750}
.table-wrap{overflow-x:auto;border:1px solid var(--line);border-radius:14px}table{width:100%;border-collapse:collapse;font-size:14px}th{background:var(--ink);color:#fff;text-align:left;padding:12px 14px;font-size:12px;text-transform:uppercase;letter-spacing:.05em;white-space:nowrap}td{padding:12px 14px;border-bottom:1px solid var(--line);vertical-align:top}tr:last-child td{border-bottom:none}tbody tr:nth-child(even){background:#fafbfc}td.num,th.num{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}tr.subtotal td{background:#fff1f3;font-weight:800}tr.total td{background:#eef2f6;font-weight:850}
.note-box{background:var(--amber-soft);border:1px solid #fedf89;color:var(--amber);border-radius:12px;padding:14px 16px;margin-top:18px}.info-box{background:var(--blue-soft);border:1px solid #d1e9ff;color:var(--blue);border-radius:12px;padding:14px 16px;margin-top:18px}ul{margin:10px 0 0;padding-left:20px}li{margin:6px 0}footer{color:var(--muted);font-size:13px;margin-top:26px;text-align:center}
@media(max-width:900px){.kpi-grid,.token-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.scope-grid{grid-template-columns:1fr}.bar-row{grid-template-columns:150px 1fr 85px}}@media(max-width:560px){.kpi-grid,.token-grid{grid-template-columns:1fr}.bar-row{grid-template-columns:1fr;gap:6px}.bar-value{text-align:left}.print-button{float:none;margin-top:12px}}@media print{body{background:#fff}.shell{width:100%;padding:0}.hero,section{box-shadow:none;break-inside:avoid}.print-button{display:none}}
</style></head><body><div class="shell">
<header class="hero"><button class="print-button" type="button" onclick="window.print()">Print / Save PDF</button>
<div class="brand"><div class="brand-mark">HSBC</div><div><div class="eyebrow">Open Banking System · Credit Interest</div><h1>Session Token & Tooling Report</h1></div></div>
<p class="subtitle">Token usage and tool-invocation statistics for the OBS Credit Interest web system work in this session. The report includes Kimi model data and other model data, with separate subtotals.</p>
<div class="badges"><span class="badge red">Current session only</span><span class="badge green">Kimi data included</span><span class="badge blue">All models shown separately</span></div>
<div class="meta"><span><strong>Activity:</strong> $first_start to $last_end</span><span><strong>Snapshot:</strong> $generated</span></div>
<div class="kpi-grid"><div class="kpi primary"><span class="label">Session tokens</span><span class="value">$total_tokens</span><span class="note">All models in this session</span></div>
<div class="kpi"><span class="label">Model calls</span><span class="value">$total_calls</span><span class="note">$kimi_calls Kimi + $other_model_calls other-model calls</span></div>
<div class="kpi"><span class="label">Tool invocations</span><span class="value">$total_tools</span><span class="note">Unique tool-call IDs</span></div>
<div class="kpi"><span class="label">Active model time</span><span class="value">$total_duration</span><span class="note">Cumulative request duration</span></div></div></header>
<section><h2>Scope at a glance</h2><p class="section-intro">Kimi and non-Kimi activity are shown separately. The core build subtotal isolates the credit-interest implementation.</p>
<div class="scope-grid"><div class="scope-card"><span class="label">Kimi models</span><span class="number">$kimi_tokens</span><p>$kimi_calls calls · $kimi_tools tools · $kimi_duration</p></div>
<div class="scope-card"><span class="label">Other models</span><span class="number">$other_model_tokens</span><p>$other_model_calls calls · $other_model_tools tools · $other_model_duration</p></div>
<div class="scope-card build"><span class="label">Core build</span><span class="number">$build_tokens</span><p>$build_calls calls · $build_tools tools · $build_duration</p></div></div>
<div class="info-box"><strong>Scope:</strong> current session only. Kimi data is included alongside GLM-5.4 data; no other sessions or workspaces are aggregated.</div></section>
<section><h2>Token usage · all models</h2><p class="section-intro">Cumulative tokens across model calls in this session. Cache reads are a subset of input tokens.</p>
<div class="token-grid"><div class="token-card"><span class="label">Input tokens</span><span class="number">$input_tokens</span></div><div class="token-card"><span class="label">Output tokens</span><span class="number">$output_tokens</span></div><div class="token-card"><span class="label">Total tokens</span><span class="number">$total_tokens</span></div>
<div class="token-card cache"><span class="label">Cache-read tokens</span><span class="number">$cache_read</span></div><div class="token-card cache"><span class="label">Cache-write tokens</span><span class="number">$cache_write</span></div><div class="token-card"><span class="label">Cache-read share</span><span class="number">$cache_share</span></div></div>
<h3>Usage by model</h3><div class="table-wrap"><table><thead><tr><th>Model</th><th class="num">Calls</th><th class="num">Input</th><th class="num">Output</th><th class="num">Total</th><th class="num">Active time</th></tr></thead><tbody>$model_rows</tbody></table></div>
<div class="note-box">Four kimi-k3.1-pro planning calls contain no token-usage fields. Their processing time is included, but no token usage is inferred.</div></section>
<section><h2>Tooling call statistics · all models</h2><p class="section-intro">$total_tools unique tool invocations in this session.</p>$category_rows
<h3>Tools called</h3><div class="table-wrap"><table><thead><tr><th>Tool</th><th class="num">Calls</th><th class="num">Share</th><th>Purpose in this session</th></tr></thead><tbody>$tool_rows</tbody></table></div>
<h3>Tool calls by model</h3><div class="table-wrap"><table><thead><tr><th>Model</th><th class="num">Tool calls</th><th class="num">Share</th></tr></thead><tbody>$tool_model_rows</tbody></table></div></section>
<section><h2>Session-stage breakdown · all models</h2><p class="section-intro">Core build activity is separated from later run-app, reporting, and statistics work.</p>
<div class="table-wrap"><table><thead><tr><th>Stage</th><th class="num">Model calls</th><th class="num">Tool calls</th><th class="num">Input tokens</th><th class="num">Output tokens</th><th class="num">Total tokens</th><th class="num">Active time</th></tr></thead><tbody>$stage_rows</tbody></table></div></section>
<section><h2>Methodology</h2><ul><li><strong>Session filter:</strong> only the current OBS session’s local model-I/O log is used.</li><li><strong>Model coverage:</strong> all model records in this session are included, including both Kimi models and GLM-5.4.</li><li><strong>Tool attribution:</strong> tool calls are taken from model responses and planning tool-use history, then deduplicated by tool-call ID.</li><li><strong>Tokens:</strong> cumulative across calls, not unique context tokens. Cache reads are a subset of input tokens.</li><li><strong>Timing:</strong> active time sums recorded model-request durations and excludes time between requests.</li><li><strong>Snapshot:</strong> the report is generated from the log at execution time. The final conversational response after report generation is not included.</li></ul></section>
<footer>OBS Credit Interest Web System · Current-session token usage and tooling statistics · Generated $generated</footer>
</div></body></html>''').substitute(
    first_start=min(starts),
    last_end=max(ends),
    generated=generated,
    total_tokens=num(total["totalTokens"]),
    total_calls=num(total["calls"]),
    total_tools=num(len(tools)),
    total_duration=duration(total["durationMs"]),
    kimi_tokens=num(kimi_tokens),
    kimi_calls=num(kimi_calls),
    kimi_tools=num(kimi_tools),
    kimi_duration=duration(kimi_duration),
    other_model_tokens=num(other_model_tokens),
    other_model_calls=num(other_model_calls),
    other_model_tools=num(other_model_tools),
    other_model_duration=duration(other_model_duration),
    build_tokens=num(build["totalTokens"]),
    build_calls=num(build["calls"]),
    build_tools=num(build_tools),
    build_duration=duration(build["durationMs"]),
    input_tokens=num(total["inputTokens"]),
    output_tokens=num(total["outputTokens"]),
    cache_read=num(total["cacheReadTokens"]),
    cache_write=num(total["cacheWriteTokens"]),
    cache_share=cache_share,
    model_rows=model_rows,
    category_rows=category_rows,
    tool_rows=tool_rows,
    tool_model_rows=tool_model_rows,
    stage_rows=stage_rows,
)
OUTPUT.write_text(html)
print(json.dumps({
    "output": str(OUTPUT),
    "records": len(records),
    "tokens": dict(total),
    "models": {name: dict(values) for name, values in models.items()},
    "tools": len(tools),
    "tool_counts": dict(tool_counts.most_common()),
    "tool_model_counts": dict(tool_model_counts),
}, indent=2))
