"""Merges ProfileBench result files into one side-by-side markdown table.

Usage: python3 merge_results.py results/*.tsv > report.md
"""
import sys


def read(path):
    meta, rows = {}, []
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line:
                continue
            parts = line.split("\t")
            if line.startswith("#"):
                meta[parts[0][1:]] = parts[1] if len(parts) > 1 else ""
            elif len(parts) >= 4:
                rows.append(parts + [""] * (5 - len(parts)))
    return meta, rows


def main(paths):
    columns, scenarios, cells, notes = [], [], {}, []
    for path in paths:
        meta, rows = read(path)
        column = f"{meta.get('label', '?')} · JDK {meta.get('java', '?')}"
        columns.append(column)
        expected_runs = meta.get("runs", "")
        for scenario_id, desc, median, runs, warn in rows:
            if scenario_id not in [s for s, _ in scenarios]:
                scenarios.append((scenario_id, desc))
            if warn.startswith("error"):
                cells[(scenario_id, column)] = "error"
                notes.append(f"- {column}, {desc}: {warn}")
            else:
                mark = "†" if warn == "budget" or runs != expected_runs else ""
                cells[(scenario_id, column)] = f"{float(median):,.2f}{mark}"
        if not rows:
            notes.append(f"- {column}: no results (see its log)")

    print("Median ms per operation, including Swing painting it in a real 1200×800 window.\n")
    print("| Scenario | " + " | ".join(columns) + " |")
    print("|---|" + "---:|" * len(columns))
    for scenario_id, desc in scenarios:
        row = [cells.get((scenario_id, c), "–") for c in columns]
        print(f"| {desc} | " + " | ".join(row) + " |")
    print("\n† Fewer runs than requested: the scenario's time budget ran out.")
    if notes:
        print("\nProblems:\n" + "\n".join(notes))


if __name__ == "__main__":
    main(sys.argv[1:])
