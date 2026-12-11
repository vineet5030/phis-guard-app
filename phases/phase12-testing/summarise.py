"""Turn results.csv (same columns as results_template.csv) into the phase 12 results table (markdown)."""
import csv
import sys
from collections import defaultdict

path = sys.argv[1] if len(sys.argv) > 1 else "results_template.csv"
rows = list(csv.DictReader(open(path, encoding="utf-8")))
by_phone = defaultdict(list)
for r in rows:
    by_phone[r["phone"]].append(r)
print("| Phone | Android | Rounds | Checks | Correct | Avg decision (ms) | Worst (ms) | Battery used (%) | Service deaths | Crashes |")
print("|---|---|---|---|---|---|---|---|---|---|")
for phone, rs in by_phone.items():
    ms = [float(r["decision_ms"]) for r in rs if r["decision_ms"]]
    batt = [int(r["battery_pct"]) for r in rs if r["battery_pct"]]
    print(f"| {phone} | {rs[0]['android']} | {len({r['round'] for r in rs})} | {len(rs)} | "
          f"{sum(r['correct'] == 'yes' for r in rs)} | {sum(ms) / max(1, len(ms)):.2f} | {max(ms or [0]):.2f} | "
          f"{(max(batt) - min(batt)) if batt else 0} | {sum(r['service_ok'] == 'no' for r in rs)} | {sum(r['crash'] == 'yes' for r in rs)} |")
bad = [r for r in rows if r["correct"] != "yes"]
print(f"\nMissed or wrong decisions: {len(bad)}")
for r in bad:
    print(f"- {r['time']} {r['phone']} scenario {r['scenario']}: expected {r['expected']}, got {r['actual']} {r['notes']}")
