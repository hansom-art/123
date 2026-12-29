#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""课程交付物一致性审计（只读，不改任何文件）。

用法：
    python audit.py [--root <项目根>] [--json] [--strict]

输出：
    实际接口/表/页面/账号/学生数；文档中的数字声明；过时词；交付物清单。
默认只报告，退出码 0；--strict 在基线不符、当前章节数字不一致或缺失交付物时退出 1。
"""
import argparse
import json
import re
import sys
from datetime import datetime
from pathlib import Path

BASELINE = {
    "interfaces": 61,
    "controllers": 14,
    "tables": 14,
    "pages": 15,
    "accounts": 65,
    "students": 62,
    "applications": 31,
}

STALE_TERMS = [
    "评议",
    "need_review",
    "review_score",
    "is_panel",
    "is_leader",
    "4 个角色",
    "6 个状态",
    "8 条",
    "只能增改不能删除",
    "班级评议",
]

NUM_PATTERNS = {
    "interfaces": re.compile(r"(?<![\d.])(\d+)\s*(?:个)?接口"),
    "tables": re.compile(r"(?<![\d.])(\d+)\s*张(?:数据)?表"),
    "pages": re.compile(r"(?<![\d.])(\d+)\s*个页面"),
    "accounts": re.compile(r"(?<![\d.])(\d+)\s*个账号"),
    "students": re.compile(r"(?<![\d.])(\d+)\s*(?:名)?学生"),
}

HISTORICAL_FILES = {
    "research.md",
    "proposal.md",
    "plan.md",
    "test.md",
    "docs/阶段5-建档改造方案.md",
    "docs/会话记录-完整版.md",
    "docs/会话记录-摘要版.md",
    "output/brief-compose/需求规格说明书.html",
    "output/brief-compose/可行性研究报告.html",
}


def find_root(start: Path) -> Path:
    for parent in [start] + list(start.parents):
        if (parent / "backend" / "src" / "main" / "java").exists():
            return parent
    raise SystemExit("找不到项目根目录（缺少 backend/src/main/java）")


def read_text(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        return path.read_text(encoding="utf-8", errors="replace")


def count_endpoints(root: Path):
    files = sorted((root / "backend" / "src" / "main" / "java").rglob("controller/*.java"))
    per = []
    total = 0
    pattern = re.compile(r"@(?:Get|Post|Put|Delete|Patch)Mapping\b")
    for f in files:
        count = len(pattern.findall(read_text(f)))
        per.append((f.stem, count))
        total += count
    return total, per


def sql_blocks(sql: str, table: str):
    return re.findall(
        r"INSERT\s+INTO\s+`?" + re.escape(table) + r"`?.*?;",
        sql,
        re.S | re.I,
    )


def parse_seed(sql: str):
    rows = []
    for block in sql_blocks(sql, "user"):
        rows.extend(re.findall(
            r"(?:VALUES\s*)?\(\s*'([^']+)'\s*,\s*'[^']*'\s*,\s*'([^']*)'\s*,\s*(\d)",
            block,
            re.I,
        ))
    applications = sum(
        len(re.findall(r"\(\s*\d+\s*,", block))
        for block in sql_blocks(sql, "application")
    )
    projects = sum(
        len(re.findall(r"\(\s*\d+\s*,", block))
        for block in sql_blocks(sql, "project")
    )
    return {
        "accounts": len(rows),
        "students": sum(1 for _, _, role in rows if role == "0"),
        "applications": applications,
        "projects": projects,
    }


def parse_tables(sql: str):
    return re.findall(r"CREATE\s+TABLE\s+`?([A-Za-z0-9_]+)`?", sql, re.I)


def parse_routes(root: Path):
    route_file = root / "frontend" / "src" / "router" / "index.js"
    if not route_file.exists():
        return []
    return re.findall(r"path:\s*['\"]([^'\"]+)", read_text(route_file))


def doc_files(root: Path):
    files = []
    for name in ["README.md", "HANDOFF.md", "CODEBUDDY.md", "research.md",
                 "proposal.md", "plan.md", "test.md"]:
        p = root / name
        if p.exists():
            files.append(p)
    docs = root / "docs"
    if docs.exists():
        files.extend(sorted(docs.glob("*.md")))
    compose = root / "output" / "brief-compose"
    if compose.exists():
        files.extend(sorted(compose.glob("*.html")))
    return files


def relative(root: Path, path: Path) -> str:
    try:
        return str(path.relative_to(root)).replace("\\", "/")
    except ValueError:
        return str(path)


def scan_docs(root: Path, actual):
    claims = []
    stale = []
    for path in doc_files(root):
        text = read_text(path)
        rel = relative(root, path)
        file_historical = rel in HISTORICAL_FILES
        for lineno, line in enumerate(text.splitlines(), 1):
            if line.lstrip().startswith("#"):
                continue
            if any(marker in line for marker in ["增加", "计划", "预计", "待实施", "目标"]):
                continue
            for metric, pattern in NUM_PATTERNS.items():
                if metric == "students" and not any(
                        marker in line for marker in ["全校", "个账号", "学生总数", "总学生"]):
                    continue
                for match in pattern.finditer(line):
                    value = int(match.group(1))
                    expected = actual.get(metric)
                    if expected is None:
                        continue
                    historical = file_historical or any(marker in line for marker in
                                     ["阶段 ", "阶段", "→", "历史", "已删除", "当时",
                                      "2026-10", "2026-11", "套餐 B", "5-A", "5-B", "已完成",
                                      "下线", "接口定义", "重建库", "张表齐全", "已交付文件",
                                      "四算法", "proposal", "plan.md", "test.md",
                                      "v2.0", "v1.", "删除", "旧"])
                    claims.append({
                        "file": rel,
                        "line": lineno,
                        "metric": metric,
                        "claim": value,
                        "actual": expected,
                        "ok": value == expected,
                        "historical": historical,
                        "text": line.strip()[:160],
                    })
            for term in STALE_TERMS:
                if term in line:
                    stale.append({
                        "file": relative(root, path),
                        "line": lineno,
                        "term": term,
                        "text": line.strip()[:160],
                    })
    return claims, stale


def deliverable_status(root: Path):
    required = [
        ("docs/需求规格说明书-v2.docx", "需求规格 v2"),
        ("docs/需求变更说明-CR-2026-001-018.docx", "变更说明 CR-001-018"),
        ("docs/可行性研究报告-v2.docx", "可行性研究报告 v2"),
        ("docs/测试报告-v2.md", "测试报告 v2"),
        ("docs/答辩演示脚本.docx", "演示脚本 v1.0"),
        ("research.md", "RePPIT Research"),
        ("proposal.md", "RePPIT Proposal"),
        ("plan.md", "RePPIT Plan"),
        ("test.md", "RePPIT Test"),
    ]
    rows = []
    for rel, label in required:
        p = root / rel
        rows.append({
            "path": rel,
            "label": label,
            "exists": p.exists(),
            "mtime": datetime.fromtimestamp(p.stat().st_mtime).strftime("%Y-%m-%d")
            if p.exists() else "—",
        })
    return rows


def build_report(root: Path, actual, controllers, tables, seed, claims, stale, deliverables):
    lines = []
    lines.append("# 课程交付物一致性审计")
    lines.append("")
    lines.append(f"- 生成时间：{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
    lines.append(f"- 项目根：`{root}`")
    lines.append("")
    lines.append("## 一、实际基线 vs 文档基线")
    lines.append("")
    lines.append("| 指标 | 实际 | 文档基线 | 结果 |")
    lines.append("| --- | --- | --- | --- |")
    for key in ["interfaces", "controllers", "tables", "pages", "accounts", "students", "applications"]:
        value = actual.get(key, "—")
        expected = BASELINE.get(key, "—")
        mark = "OK" if value == expected else "MISMATCH"
        lines.append(f"| {key} | {value} | {expected} | {mark} |")
    lines.append("")
    lines.append("Controller 明细：" + "、".join(f"{name}({count})" for name, count in controllers))
    lines.append("")
    lines.append("表：" + "、".join(tables))
    lines.append("")
    lines.append("## 二、文档中的数字声明")
    lines.append("")
    bad = [c for c in claims if not c["ok"] and not c["historical"]]
    if bad:
        lines.append("| 文件 | 行 | 声明 | 实际 | 文本 |")
        lines.append("| --- | --- | --- | --- | --- |")
        for c in bad[:80]:
            lines.append(f"| {c['file']} | {c['line']} | {c['claim']} | {c['actual']} | {c['text']} |")
        if len(bad) > 80:
            lines.append(f"| ... | ... | 还有 {len(bad) - 80} 条 | | |")
    else:
        lines.append("未发现数字不一致。")
    lines.append("")
    historical_bad = [c for c in claims if not c["ok"] and c["historical"]]
    lines.append(f"共扫描到 {len(claims)} 条数字声明，其中当前章节 {len(bad)} 条与基线不一致；"
                 f"历史记录中另有 {len(historical_bad)} 条旧数字（不作为失败）。")
    lines.append("")
    lines.append("## 三、过时词命中")
    lines.append("")
    if stale:
        by_file = {}
        for item in stale:
            by_file.setdefault(item["file"], []).append(item)
        lines.append("| 文件 | 命中次数 | 示例 |")
        lines.append("| --- | --- | --- |")
        for file, items in sorted(by_file.items(), key=lambda kv: -len(kv[1])):
            sample = items[0]["text"].replace("|", "\\|")
            lines.append(f"| {file} | {len(items)} | {sample} |")
        lines.append("")
        lines.append("> 历史记录里的旧词不一定都要删；但当前章节、需求规格、可行性报告和 RePPIT 正文必须与 v2.6 基线一致。")
    else:
        lines.append("未命中过时词。")
    lines.append("")
    lines.append("## 四、交付物状态")
    lines.append("")
    lines.append("| 文件 | 说明 | 存在 | 最后修改 |")
    lines.append("| --- | --- | --- | --- |")
    for row in deliverables:
        lines.append(f"| {row['path']} | {row['label']} | {'是' if row['exists'] else '否'} | {row['mtime']} |")
    lines.append("")
    lines.append("## 五、建议动作（需用户确认后才执行）")
    lines.append("")
    actions = []
    if bad:
        actions.append("先修当前文档中的数字声明，再改正文；不要只改 README。")
    missing = [d["label"] for d in deliverables if not d["exists"]]
    if missing:
        actions.append("补齐缺失交付物：" + "、".join(missing) + "。")
    actions.append("按顺序更新：需求规格 v2.17 → 可行性报告 v2.6 → RePPIT 四件 → 测试计划/用例/报告。")
    actions.append("每次改完重新跑 audit.py，确认数字归零后再生成 docx。")
    for idx, action in enumerate(actions, 1):
        lines.append(f"{idx}. {action}")
    return "\n".join(lines)


def main():
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=None)
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--strict", action="store_true")
    parser.add_argument("--output", default=None)
    args = parser.parse_args()

    root = Path(args.root).resolve() if args.root else find_root(Path(__file__).resolve())
    init_path = root / "backend" / "src" / "main" / "resources" / "db" / "init.sql"
    if not init_path.exists():
        raise SystemExit(f"找不到 init.sql：{init_path}")
    sql = read_text(init_path)

    endpoints, controllers = count_endpoints(root)
    tables = parse_tables(sql)
    seed = parse_seed(sql)
    routes = parse_routes(root)
    views = list((root / "frontend" / "src" / "views").glob("*.vue"))
    actual = {
        "interfaces": endpoints,
        "controllers": len(controllers),
        "tables": len(tables),
        "pages": len(views),
        "routes": len(routes),
        "accounts": seed["accounts"],
        "students": seed["students"],
        "applications": seed["applications"],
        "projects": seed["projects"],
    }
    claims, stale = scan_docs(root, actual)
    deliverables = deliverable_status(root)
    report = build_report(root, actual, controllers, tables, seed, claims, stale, deliverables)

    if args.output:
        Path(args.output).write_text(report, encoding="utf-8")
    if args.json:
        print(json.dumps({
            "actual": actual,
            "baseline": BASELINE,
            "controllers": controllers,
            "tables": tables,
            "claims": claims,
            "stale": stale,
            "deliverables": deliverables,
        }, ensure_ascii=False, indent=2))
    else:
        print(report)

    bad = [c for c in claims if not c["ok"] and not c["historical"]]
    baseline_bad = [key for key, expected in BASELINE.items()
                    if actual.get(key, "—") != expected]
    missing_deliverables = [d["label"] for d in deliverables if not d["exists"]]
    if args.strict and (bad or baseline_bad or missing_deliverables):
        sys.exit(1)


if __name__ == "__main__":
    main()
