#!/usr/bin/env python3
"""Deterministic static asset/font byte budget gate for Cairn (CAIRN-MMR-002 Lane 7 static half).

Enforces raw uncompressed asset ceilings so oversized fonts/images never slip into the APK silently.
Current verified baseline (2026-12-28):
  - res/font/            : 5,249,940 B (ceiling: 6,000,000 B)
  - res/drawable-nodpi/  : 3,738,597 B (ceiling: 4,200,000 B)
  - assets/sample_plugins/:   21,970 B (ceiling:   100,000 B)
"""

from __future__ import annotations

import argparse
import json
import sys
import tempfile
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]

DEFAULT_BUDGETS = [
    ("res_font", "native/app/src/main/res/font", 6_000_000),
    ("res_drawable_nodpi", "native/app/src/main/res/drawable-nodpi", 4_200_000),
    ("assets_sample_plugins", "native/app/src/main/assets/sample_plugins", 100_000),
]


def dir_size_bytes(path: Path) -> tuple[int, int]:
    if not path.is_dir():
        return 0, 0
    files = [p for p in path.rglob("*") if p.is_file()]
    return len(files), sum(p.stat().st_size for p in files)


def check_budgets(root: Path, budgets: list[tuple[str, str, int]]) -> tuple[dict, list[str]]:
    results = {}
    errors = []
    for name, rel, ceiling in budgets:
        count, total = dir_size_bytes(root / rel)
        results[name] = {
            "path": rel,
            "file_count": count,
            "total_bytes": total,
            "ceiling_bytes": ceiling,
            "headroom_bytes": ceiling - total,
            "ok": total <= ceiling,
        }
        if total > ceiling:
            errors.append(f"{name} ({rel}): {total} B exceeds ceiling {ceiling} B")
    return results, errors


def run_self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        d = root / "fonts"
        d.mkdir()
        (d / "a.ttf").write_bytes(b"x" * 100)
        _, ok_errs = check_budgets(root, [("fonts", "fonts", 100)])
        assert not ok_errs, f"Expected pass, got {ok_errs}"
        _, fail_errs = check_budgets(root, [("fonts", "fonts", 99)])
        assert len(fail_errs) == 1, f"Expected 1 error, got {fail_errs}"
    print("[self-test] PASS: check_asset_budget.py (within-ceiling & over-ceiling checks passed)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check Cairn static asset byte budgets.")
    parser.add_argument("--self-test", action="store_true", help="Run built-in unit self-test")
    args = parser.parse_args(argv)
    if args.self_test:
        return run_self_test()

    results, errors = check_budgets(REPO_ROOT, DEFAULT_BUDGETS)
    print(json.dumps({"budgets": results, "errors": errors}, indent=2))
    if errors:
        for e in errors:
            print(f"ERROR: {e}", file=sys.stderr)
        return 1
    print("OK: All static asset byte budgets within configured ceilings.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
