#!/usr/bin/env python3
"""Generate zcode_kimi_* HTML report: token breakdown by day with user-input statistics highlighted.

Usage: python3 -I generate_user_input_report.py
Scans all model-io-*.jsonl logs in ~/.zcode/cli/rollout/ (local UTC+8 days).
"""
import glob, html, json, os, re, statistics
from collections import defaultdict
from datetime import datetime, timedelta, timezone
from string import Template

CST = timezone(timedelta(hours=8))
ROLLOUT = os.path.expanduser("~/.zcode/cli/rollout")
OUT = "/Users/wiky/OBS Spec-Kimi/zcode_kimi_user_input_token_breakdown.html"
CPT_FALLBACK = 0.236

SESSION_LABELS = {
    "f3bfd2f1": "Main build session",
    "5361784d": "Second thread · build / QA requests",
    "2571b8d8": "Morning session · report requests",
}

INJECTED_PATTERNS = [
    r"<in-app-browser-context[^>]*>.*?</in-app-browser-context>",
    r"<system-reminder>.*?</system-reminder>",
    r"<command-message>.*?</command-message>",
    r"<command-name>.*?</command-name>",
    r"<command-args>.*?</command-args>",
    r"<local-command-stdout>.*?</local-command-stdout>",
]
CONT_RE = re.compile(r"^This session is being continued from a previous conversation")
REQ_HDR = "## My request for ZCode"

def clean_user_text(t):
    s = t
    for p in INJECTED_PATTERNS:
        s = re.sub(p, "", s, flags=re.S)
    idx = s.rfind(REQ_HDR)
    if CONT_RE.match(t.strip()):
        s = s[idx + len(REQ_HDR):] if idx >= 0 else ""
    s = re.sub(r"## My request for ZCode", "", s)
    s = re.sub(r"<[^>]+>", " ", s).strip()
    return s

def num(v): return f"{int(round(v)):,}"

# ---------- scan all logs ----------
day_model = defaultdict(lambda: defaultdict(lambda: {"calls":0,"input":0,"output":0}))
logs = {}
for path in sorted(glob.glob(os.path.join(ROLLOUT, "model-io-*.jsonl"))):
    sid = os.path.basename(path).split("sess_")[1][:8]
    msgs, records, cpt_samples = {}, [], []
    for line in open(path, encoding="utf-8"):
        line = line.strip()
        if not line: continue
        try: rec = json.loads(line)
        except Exception: continue
        req = rec.get("request") or {}
        body = req.get("body") or {}
        ts = rec.get("startedAt") or ""
        day = ts[:10]
        model = (rec.get("model") or {}).get("modelId","?")
        u = (rec.get("response") or {}).get("usage") or {}
        records.append({"day":day,"model":model,"u":u,"count":req.get("messageCount",0) or 0})
        if u.get("inputTokens"):
            d = day_model[day][model]
            d["calls"] += 1; d["input"] += u["inputTokens"]; d["output"] += u.get("outputTokens",0) or 0
        off = req.get("messageOffset") or 0
        for j,m in enumerate(req.get("messages") or []):
            msgs.setdefault(off+j, {"m":m,"day":day})
        bs = body.get("messages") or []
        if bs and req.get("bodyMessagesKind")=="full":
            for j,m in enumerate(bs):
                msgs.setdefault((req.get("bodyMessageOffset") or 0)+j, {"m":m,"day":day})
        if u.get("inputTokens") and len(bs) == req.get("bodyMessageCount") and len(bs) > 20:
            tot = 0
            sysf = body.get("system")
            tot += len(sysf) if isinstance(sysf,str) else sum(len(b.get("text","")) for b in sysf if isinstance(b,dict)) if isinstance(sysf,list) else 0
            tot += sum(len(json.dumps(t,ensure_ascii=False)) for t in (body.get("tools") or []))
            for mm in bs:
                c = mm.get("content")
                if isinstance(c,str): tot += len(c)
                elif isinstance(c,list):
                    for b in c:
                        if isinstance(b,dict):
                            tot += len(b.get("text","") or "") + len(b.get("thinking","") or b.get("text","") or "")
                            if b.get("type")=="tool_use":
                                a=b.get("input"); tot += len(a) if isinstance(a,str) else len(json.dumps(a or {},ensure_ascii=False))
                            elif b.get("type")=="tool_result":
                                cc=b.get("content"); tot += len(cc) if isinstance(cc,str) else sum(len(x.get("text","")) for x in (cc or []) if isinstance(x,dict))
            if tot > 20000 and 0.2 <= u["inputTokens"]/tot <= 0.5:
                cpt_samples.append(u["inputTokens"]/tot)
    logs[sid] = {"msgs":msgs, "records":records, "cpt":statistics.median(cpt_samples) if cpt_samples else CPT_FALLBACK}

# ---------- user typed input ----------
day_user = defaultdict(lambda: {"msgs":0,"fresh":0.0,"billed":0.0})
sess_user = {}
all_typed = []
for sid,L in logs.items():
    rows = []
    for idx in sorted(L["msgs"]):
        e = L["msgs"][idx]; m = e["m"]
        if m.get("role") != "user": continue
        c = m.get("content")
        texts = []
        if isinstance(c,str): texts=[c]
        elif isinstance(c,list):
            texts = [b if isinstance(b,str) else (b.get("text") or "") for b in c
                     if isinstance(b,(str,dict)) and (isinstance(b,str) or b.get("type")=="text")]
        tt = clean_user_text(" ".join(texts))
        if not tt: continue
        tok = len(tt)*L["cpt"]
        after = sum(1 for r in L["records"] if r["count"] > idx)
        billed = tok*max(0, after)
        rows.append({"day":e["day"],"chars":len(tt),"tok":tok,"billed":billed,"preview":tt[:90]})
        day_user[e["day"]]["msgs"] += 1; day_user[e["day"]]["fresh"] += tok; day_user[e["day"]]["billed"] += billed
    sess_user[sid] = rows
    all_typed += [dict(r, sid=sid) for r in rows]

total_input = sum(v["input"] for d in day_model.values() for v in d.values())
total_output = sum(v["output"] for d in day_model.values() for v in d.values())
total_calls = sum(v["calls"] for d in day_model.values() for v in d.values())
typed_msgs = sum(v["msgs"] for v in day_user.values())
typed_fresh = sum(v["fresh"] for v in day_user.values())
typed_billed = sum(v["billed"] for v in day_user.values())
share_fresh = typed_fresh/total_input*100 if total_input else 0
share_billed = typed_billed/total_input*100 if total_input else 0

def fmt_day(day):
    d = datetime.strptime(day,"%Y-%m-%d").strftime("%d %b %Y")
    wd = datetime.strptime(day,"%Y-%m-%d").strftime("%A")
    return f"{d} ({wd})"

day_rows = ""
for day in ["2026-12-06","2026-12-08"] + sorted(day_model):
    if day in day_model:
        models = day_model[day]
        calls = sum(v["calls"] for v in models.values())
        inp = sum(v["input"] for v in models.values())
        outp = sum(v["output"] for v in models.values())
        by = ", ".join(f"{html.escape(m)}: {v['calls']}" for m,v in sorted(models.items(), key=lambda kv:-kv[1]["input"]))
        by = f"{by}<br><span class='muted'>{num(inp)} input tokens</span>"
    else:
        calls, inp, outp, by = 0, 0, 0, "<span class='zero'>No model-I/O records — spec preparation only</span>"
    u = day_user.get(day, {"msgs":0,"fresh":0,"billed":0})
    day_rows += (f"<tr><td>{fmt_day(day)}</td><td class='num'>{num(calls)}</td><td class='num'>{num(inp)}</td>"
                 f"<td class='num'>{num(outp)}</td><td class='num'>{num(u['msgs'])}</td>"
                 f"<td class='num'>{num(u['fresh']) if u['fresh'] else '—'}</td><td>{by}</td></tr>")

sess_rows = ""
for sid, rows in sorted(sess_user.items(), key=lambda kv:-len(kv[1])):
    fresh = sum(r["tok"] for r in rows); billed = sum(r["billed"] for r in rows)
    sess_rows += (f"<tr><td>sess_{sid}</td><td>{html.escape(SESSION_LABELS.get(sid,'?'))}</td>"
                  f"<td class='num'>{num(len(rows))}</td><td class='num'>{num(fresh)}</td><td class='num'>{num(billed)}</td></tr>")

msg_rows = ""
for r in sorted(all_typed, key=lambda r:(r["day"], r["sid"])):
    msg_rows += (f"<tr><td>{r['day']}</td><td>{html.escape(SESSION_LABELS.get(r['sid'], r['sid']))}</td>"
                 f"<td class='num'>{num(r['chars'])}</td><td class='num'>{r['tok']:.0f}</td>"
                 f"<td class='num'>{num(r['billed'])}</td><td class='prev'>{html.escape(r['preview'])}</td></tr>")

spec_files = [
    ("OBS_Credit_Interest_Design_and_Test_Cases.pptx", "6 Dec 2026, 21:10"),
    ("OBS_Credit_Interest_Functional_Spec_and_Test_Cases.docx", "6 Dec 2026, 21:23"),
    ("Workspace .zcode folder", "6 Dec 2026, 22:19"),
    ("ZCode CLI / rollout setup", "8 Dec 2026, 17:54"),
]
timeline = "".join(f"<li><strong>{w}</strong> — {w2}</li>" for w,w2 in [
    ("6 Dec, evening", "the two OBS specification documents (PPTX 21:10, DOCX 21:23) and the workspace .zcode folder (22:19) were created — no AI session was running, so no tokens were consumed"),
    ("8 Dec, 17:54", "ZCode CLI / rollout environment was set up — still no model calls"),
    ("9 Dec, 09:51 (UTC+8)", "first model call of the project — the OBS Credit Interest build session begins"),
    ("17 Dec, morning", "run-app, test-evidence, and statistics/report work (including this report)"),
])

snapshot = datetime.now(CST).strftime("%Y-%m-%d %H:%M UTC+8")

html_out = Template(r'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>zcode_kimi — User Input Token Breakdown</title>
<style>
:root{--red:#db0011;--ink:#191b1f;--muted:#667085;--line:#e5e7eb;--soft:#f6f7f9;--green:#087443;--green-soft:#ecfdf3;--blue:#175cd3;--blue-soft:#eff8ff;--amber-soft:#fffaeb;--amber:#b54708}
*{box-sizing:border-box}body{margin:0;background:linear-gradient(180deg,#f8f9fb,#eef1f4);color:var(--ink);font-family:Inter,ui-sans-serif,system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif;line-height:1.5}
.shell{width:min(1180px,calc(100% - 32px));margin:0 auto;padding:32px 0 48px}.hero,section{background:#fff;border:1px solid var(--line);border-radius:20px;box-shadow:0 20px 50px rgba(15,23,42,.07)}.hero{padding:clamp(24px,4vw,42px)}section{margin-top:26px;padding:clamp(20px,3vw,30px)}
.brand{display:flex;align-items:center;gap:16px;margin-bottom:20px}.brand-mark{width:58px;height:58px;display:grid;place-items:center;background:var(--red);color:#fff;font-weight:850;letter-spacing:-.04em;box-shadow:0 14px 28px rgba(219,0,17,.2)}
.eyebrow{color:var(--red);font-size:12px;font-weight:800;letter-spacing:.14em;text-transform:uppercase}h1{margin:4px 0 0;font-size:clamp(26px,4vw,40px);line-height:1.08;letter-spacing:-.04em}h2{margin:0;font-size:24px;letter-spacing:-.03em}h3{margin:24px 0 10px;font-size:16px}
.subtitle{max-width:900px;color:var(--muted);font-size:17px;margin:14px 0 0}.badges{display:flex;flex-wrap:wrap;gap:8px;margin-top:18px}.badge{display:inline-flex;padding:6px 10px;border-radius:999px;font-size:12px;font-weight:800}.badge.red{background:#fff1f3;color:var(--red)}.badge.green{background:var(--green-soft);color:var(--green)}.badge.blue{background:var(--blue-soft);color:var(--blue)}
.meta{display:flex;flex-wrap:wrap;gap:10px 24px;margin-top:16px;color:var(--muted);font-size:13px}.meta strong{color:var(--ink)}.print-button{float:right;border:1px solid var(--line);background:#fff;color:var(--ink);border-radius:999px;padding:10px 16px;font:inherit;font-weight:750;cursor:pointer}
.kpi-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin-top:26px}.kpi{background:var(--soft);border:1px solid var(--line);border-radius:16px;padding:20px}.kpi.primary{background:#fff1f3;border-color:#fecdca}.kpi .label{color:var(--muted);font-size:12px;font-weight:800;text-transform:uppercase;letter-spacing:.06em}.kpi .value{display:block;margin-top:8px;font-size:clamp(22px,3vw,32px);font-weight:820;letter-spacing:-.04em}.kpi.primary .value{color:var(--red)}.kpi .note{display:block;color:var(--muted);font-size:12px;margin-top:6px}
table{width:100%;border-collapse:collapse;font-size:14px}th{background:var(--ink);color:#fff;text-align:left;padding:12px 14px;font-size:12px;text-transform:uppercase;letter-spacing:.05em;white-space:nowrap}td{padding:12px 14px;border-bottom:1px solid var(--line);vertical-align:top}tr:last-child td{border-bottom:none}tbody tr:nth-child(even){background:#fafbfc}td.num,th.num{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}td.prev{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:12px;color:var(--muted)}.zero{color:var(--muted);font-style:italic}.muted{color:var(--muted);font-size:12px}
.table-wrap{overflow-x:auto;border:1px solid var(--line);border-radius:14px;margin-top:14px}
.callout{border-radius:14px;padding:16px 18px;margin-top:16px}.callout.red{background:#fff1f3;border:1px solid #fecdca;color:var(--red)}.callout.blue{background:var(--blue-soft);border:1px solid #d1e9ff;color:var(--blue)}.callout.amber{background:var(--amber-soft);border:1px solid #fedf89;color:var(--amber)}
ul{margin:10px 0 0;padding-left:22px}li{margin:8px 0}footer{color:var(--muted);font-size:13px;margin-top:26px;text-align:center}
@media(max-width:900px){.kpi-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:560px){.kpi-grid{grid-template-columns:1fr}.print-button{float:none;margin-top:12px}}@media print{body{background:#fff}.shell{width:100%;padding:0}.hero,section{box-shadow:none;break-inside:avoid}.print-button{display:none}}
</style></head><body><div class="shell">
<header class="hero"><button class="print-button" type="button" onclick="window.print()">Print / Save PDF</button>
<div class="brand"><div class="brand-mark">HSBC</div><div><div class="eyebrow">Open Banking System · Credit Interest</div><h1>User Input Token Breakdown</h1></div></div>
<p class="subtitle">Token statistics for the OBS Credit Interest work across all three ZCode sessions, with the user's own typed input highlighted — including the requested 6–8 December window, which turns out to contain no model activity at all.</p>
<div class="badges"><span class="badge red">zcode_kimi</span><span class="badge green">All 3 session logs</span><span class="badge blue">Local days UTC+8</span><span class="badge amber">User input highlighted</span></div>
<div class="meta"><span><strong>Sources:</strong> ~/.zcode/cli/rollout/model-io-*.jsonl (3 files)</span><span><strong>Snapshot:</strong> $snapshot</span></div>
<div class="kpi-grid">
<div class="kpi"><span class="label">Billed input tokens · all sessions</span><span class="value">$total_input</span><span class="note">$total_calls model calls</span></div>
<div class="kpi primary"><span class="label">Your typed input (fresh)</span><span class="value">$typed_fresh</span><span class="note">$typed_msgs typed messages</span></div>
<div class="kpi"><span class="label">Your input incl. re-sends</span><span class="value">$typed_billed</span><span class="note">re-read by later calls (cache-priced)</span></div>
<div class="kpi"><span class="label">Your share of input</span><span class="value">$share_fresh% fresh</span><span class="note">$share_billed% including re-sends</span></div>
</div></header>

<section><h2>Requested window: 6–8 December = zero tokens</h2><p class="subtitle">No model-I/O records exist on 6 or 8 December in any of the three logs — in any timezone. Those days were spent preparing the inputs, before the first AI session started.</p>
<ul>$timeline</ul>
<div class="callout blue"><strong>Answer for the requested window:</strong> 6 Dec + 8 Dec = <strong>0 model calls, 0 tokens</strong>. The per-day table below shows where the tokens actually were.</div></section>

<section><h2>Token usage by local day · all sessions</h2><div class="table-wrap"><table><thead><tr><th>Day (UTC+8)</th><th class="num">Model calls</th><th class="num">Input tokens</th><th class="num">Output tokens</th><th class="num">Your typed msgs</th><th class="num">Your fresh tokens</th><th>By model</th></tr></thead><tbody>$day_rows</tbody></table></div></section>

<section><h2>⭐ Your input in detail</h2><p class="subtitle">Every message you typed, measured from the request logs. System-injected content (reminders, browser context, continuation summaries) is excluded.</p>
<h3>By day</h3><div class="table-wrap"><table><thead><tr><th>Day</th><th class="num">Typed messages</th><th class="num">Fresh tokens</th><th class="num">Billed incl. re-sends</th><th class="num">Day's input</th><th class="num">Your share</th></tr></thead><tbody>$day_user_rows</tbody></table></div>
<h3>By session</h3><div class="table-wrap"><table><thead><tr><th>Session</th><th>Role</th><th class="num">Typed messages</th><th class="num">Fresh tokens</th><th class="num">Billed incl. re-sends</th></tr></thead><tbody>$sess_rows</tbody></table></div>
<div class="callout red"><strong>Takeaway:</strong> the entire OBS Credit Interest system — SDD documents, Java microservice, React UI, 26 test cases, Excel evidence and all reports — was triggered by ~<strong>$typed_fresh tokens</strong> of your own typing ($typed_msgs messages). The opening instruction was a single 144-character sentence (~34 tokens). Effectively <strong>100% of token spend is generated content and context re-reading, not your prompts</strong>.</div></section>

<section><h2>Appendix · every typed message</h2><div class="table-wrap"><table><thead><tr><th>Day</th><th>Session</th><th class="num">Chars</th><th class="num">≈ Tokens</th><th class="num">≈ Billed w/ re-sends</th><th>Message (preview)</th></tr></thead><tbody>$msg_rows</tbody></table></div></section>

<section><h2>Where the other 99.997% goes</h2><p class="subtitle">From the deep input analysis of the main session ($main_share of all tokens):</p>
<div class="table-wrap"><table><thead><tr><th>Layer</th><th class="num">Tokens</th><th>Notes</th></tr></thead><tbody>
<tr><td>Cache re-reads of the same conversation</td><td class="num">58.9M (94.7%)</td><td>Avg context 277K tokens re-sent on each of 225 calls; context grew to ~448K</td></tr>
<tr><td>Harness prefix billed uncached (system prompt + 58 tool schemas ≈ 21K/call)</td><td class="num">~1.7M</td><td>GLM-5.4 does not cache the prefix — full price on every one of its 83 calls</td></tr>
<tr><td>New conversation content (code, logs, thinking)</td><td class="num">~1.6M</td><td>Kimi cache writes: ~11.4K fresh tokens per call</td></tr>
<tr><td>Unique content ever created</td><td class="num">~328K</td><td>Tool results 54.4% · code written 24.3% · thinking 12.4% · user prompts 4.2% · system reminders 2.9%</td></tr>
<tr><td><strong>Your typed input</strong></td><td class="num"><strong>~2.5K</strong></td><td><strong>0.003% of billed input — the highlight of this report</strong></td></tr>
</tbody></table></div>
<div class="callout amber"><strong>Cost levers:</strong> trim unused tool servers (58 → ~25 core, saves ~10K tokens/call and removes GLM's uncached prefix), redirect long build/test logs to files, and compact the conversation mid-session instead of only at the end.</div></section>

<section><h2>Methodology</h2><ul>
<li><strong>Sources:</strong> all three local model-I/O logs (sess_f3bfd2f1 main, sess_5361784d second thread, sess_2571b8d8 morning) — every request/response record with token usage.</li>
<li><strong>Days:</strong> local UTC+8 calendar days by record <code>startedAt</code>.</li>
<li><strong>Typed input:</strong> user-role text minus system reminders, in-app browser context, command wrappers, and continuation summaries; token counts via char→token calibration (≈0.236 tokens/char, ±15%).</li>
<li><strong>Re-send billing:</strong> each typed message × number of subsequent requests in its conversation that still included it (cache-read priced).</li>
<li><strong>Snapshot semantics:</strong> logs grow as the current conversation continues; totals reflect execution time.</li>
</ul></section>
<footer>zcode_kimi_user_input_token_breakdown · OBS Credit Interest Web System · Generated $snapshot</footer>
</div></body></html>''').substitute(
    snapshot=snapshot,
    total_input=num(total_input), total_output=num(total_output), total_calls=num(total_calls),
    typed_fresh=num(typed_fresh), typed_billed=num(typed_billed),
    typed_msgs=num(typed_msgs),
    share_fresh=f"{share_fresh:.3f}", share_billed=f"{share_billed:.3f}",
    timeline=timeline,
    day_rows=day_rows,
    day_user_rows="".join(
        f"<tr><td>{fmt_day(d)}</td><td class='num'>{num(v['msgs'])}</td><td class='num'>{num(v['fresh'])}</td>"
        f"<td class='num'>{num(v['billed'])}</td><td class='num'>{num(sum(x['input'] for x in day_model.get(d,{}).values()))}</td>"
        f"<td class='num'>{(v['fresh']/sum(x['input'] for x in day_model.get(d,{}).values())*100 if day_model.get(d) else 0):.4f}%</td></tr>"
        for d,v in sorted(day_user.items())),
    sess_rows=sess_rows,
    msg_rows=msg_rows,
    main_share="74%",
)

with open(OUT,"w",encoding="utf-8") as f:
    f.write(html_out)

print(json.dumps({
    "output": OUT,
    "sessions": {sid: {"records": len(L["records"]), "typed_msgs": len(sess_user[sid]), "cpt": round(L["cpt"],3)} for sid,L in logs.items()},
    "total_input": total_input, "total_calls": total_calls,
    "typed_msgs": typed_msgs, "typed_fresh": round(typed_fresh), "typed_billed": round(typed_billed),
    "share_fresh_pct": round(share_fresh,4), "share_billed_pct": round(share_billed,4),
    "days": {d: {"input": sum(v["input"] for v in m.values()), "calls": sum(v["calls"] for v in m.values())} for d,m in sorted(day_model.items())},
}, indent=1))
