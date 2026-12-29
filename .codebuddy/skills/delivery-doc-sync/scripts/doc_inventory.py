#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""交付文档收尾清单（只读，不改任何文件）。

用法：
    py doc_inventory.py [--root <项目根>] [--json] [--strict]

检查：
    1. md 与 docx/svg 是否成对、docx 是否比 md 旧（STALE）；
    2. 每份文档头的版本号与日期；
    3. 交付物是否齐全；
    4. 根目录是否残留 tmp-* 临时文件。

退出码：默认 0；--strict 时存在 STALE/MISSING 退出 1。
"""
import argparse
import json
import re
import sys
from datetime import datetime
from pathlib import Path

# (md, 目标文件, 名称, 目标类型)
PAIRS = [
    ("docs/需求规格说明书-v2.md", "docs/需求规格说明书-v2.docx", "需求规格", "docx"),
    ("docs/需求变更说明-CR-2026-001-018.md", "docs/需求变更说明-CR-2026-001-018.docx", "变更说明", "docx"),
    ("docs/可行性研究报告-v2.md", "docs/可行性研究报告-v2.docx", "可行性报告", "docx"),
    ("docs/测试报告-v2.md", "docs/测试报告-v2.docx", "测试报告", "docx"),
    ("docs/项目全景图.md", "docs/项目全景图.svg", "项目全景图", "svg"),
    ("docs/答辩演示脚本.md", "docs/答辩演示脚本.docx", "演示脚本", "docx"),
]

REQUIRED = [
    ("docs/需求规格说明书-v2.docx", "需求规格 docx"),
    ("docs/需求变更说明-CR-2026-001-018.docx", "变更说明 docx"),
    ("docs/可行性研究报告-v2.docx", "可行性 docx"),
    ("docs/测试报告-v2.docx", "测试报告 docx"),
    ("docs/答辩演示脚本.docx", "演示脚本 docx"),
    ("docs/测试覆盖率报告.md", "覆盖率报告"),
    ("docs/项目全景图.svg", "项目全景图 svg"),
    ("research.md", "RePPIT Research"),
    ("proposal.md", "RePPIT Proposal"),
    ("plan.md", "RePPIT Plan"),
    ("test.md", "RePPIT Test"),
]

ROOT_DOCS = [
    "AGENTS.md", "CODEBUDDY.md", "HANDOFF.md", "README.md",
    "ROADMAP.md", "CHANGELOG.md", "CONTRIBUTING.md",
    "research.md", "proposal.md", "plan.md", "test.md",
]

VERSION_RE = re.compile(r"文档版本[：:]\s*\**\s*(v\d+(?:\.\d+)*)", re.I)
DATE_RE = re.compile(r"(?:编制日期|测试日期|最近更新)\s*[：:]\s*\**\s*(\d{4}-\d{2}-\d{2})")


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


def fmt_mtime(path: Path) -> str:
    if not path.exists():
        return "—"
    return datetime.fromtimestamp(path.stat().st_mtime).strftime("%Y-%m-%d %H:%M")


def inspect_pair(root: Path, md_rel: str, target_rel: str, label: str, target_type: str):
    md = root / md_rel
    target = root / target_rel
    row = {
        "label": label,
        "md": md_rel,
        "target": target_rel,
        "targetType": target_type,
        "mdExists": md.exists(),
        "targetExists": target.exists(),
        "version": "—",
        "docDate": "—",
        "mdMtime": fmt_mtime(md),
        "targetMtime": fmt_mtime(target),
        "status": "OK",
    }
    if md.exists():
        text = read_text(md)
        m = VERSION_RE.search(text)
        if m:
            row["version"] = m.group(1)
        d = DATE_RE.search(text)
        if d:
            row["docDate"] = d.group(1)
    if not md.exists():
        row["status"] = "MD_MISSING"
    elif not target.exists():
        row["status"] = "MISSING"
    else:
        # 2 秒容差，避免文件系统时间粒度造成误报
        if target.stat().st_mtime + 2 < md.stat().st_mtime:
            row["status"] = "STALE"
    return row


def inspect_required(root: Path):
    rows = []
    for rel, label in REQUIRED:
        p = root / rel
        rows.append({"path": rel, "label": label, "exists": p.exists(), "mtime": fmt_mtime(p)})
    return rows


def inspect_root_docs(root: Path):
    rows = []
    for name in ROOT_DOCS:
        p = root / name
        if p.exists():
            rows.append({"path": name, "mtime": fmt_mtime(p)})
    return rows


def inspect_temp(root: Path):
    found = []
    for pattern in ("tmp-*", "*.tmp"):
        for p in root.glob(pattern):
            if p.is_file():
                found.append(str(p.relative_to(root)).replace("\\", "/"))
    skill_tmp = root / ".codebuddy"
    if skill_tmp.exists():
        for p in skill_tmp.glob("tmp-*"):
            if p.is_file():
                found.append(str(p.relative_to(root)).replace("\\", "/"))
    return sorted(set(found))


def build_report(root: Path, pairs, required, root_docs, temps):
    lines = ["# 交付文档收尾清单", "", f"- 生成时间：{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}",
             f"- 项目根：`{root}`", "", "## 一、md 与 docx / svg 配对", "",
             "| 文档 | 版本 | 文档头日期 | md 修改 | 目标文件修改 | 状态 |",
             "| --- | --- | --- | --- | --- | --- |"]
    for row in pairs:
        lines.append(
            f"| {row['label']} | {row['version']} | {row['docDate']} | {row['mdMtime']} | "
            f"{row['targetMtime']} | {row['status']} |"
        )

    bad = [r for r in pairs if r["status"] != "OK"]
    lines += ["", "## 二、需要先处理", ""]
    if not bad:
        lines.append("md 与目标文件配对正常，没有过期或缺失。")
    else:
        for row in bad:
            if row["status"] == "STALE":
                lines.append(f"- `{row['label']}`：md 比 {row['targetType']} 新，需要重新生成/同步。")
            elif row["status"] == "MISSING":
                lines.append(f"- `{row['label']}`：缺少 `{row['target']}`。")
            else:
                lines.append(f"- `{row['label']}`：缺少源文件 `{row['md']}`。")

    lines += ["", "## 三、交付物清单", "", "| 文件 | 说明 | 存在 | 最后修改 |", "| --- | --- | --- | --- |"]
    for row in required:
        lines.append(f"| {row['path']} | {row['label']} | {'是' if row['exists'] else '否'} | {row['mtime']} |")

    missing = [r for r in required if not r["exists"]]
    lines += ["", "缺失：" + ("无" if not missing else "、".join(r["path"] for r in missing))]

    lines += ["", "## 四、根目录文档修改时间", "", "| 文件 | 最后修改 |", "| --- | --- |"]
    for row in root_docs:
        lines.append(f"| {row['path']} | {row['mtime']} |")

    lines += ["", "## 五、临时文件", ""]
    lines.append("未发现 tmp-* 临时文件。" if not temps else "\n".join(f"- `{p}`" for p in temps))

    lines += ["", "## 六、下一步", ""]
    if bad:
        lines.append("1. 先按 `references/update-map.md` 改 md，再运行 md2docx；")
        lines.append("2. 重新运行本脚本，直到全部 OK；")
        lines.append("3. 再运行 `audit.py --strict` 确认数字差异为 0。")
    else:
        lines.append("1. 运行 `audit.py --strict` 确认当前章节数字差异为 0；")
        lines.append("2. 抽查 docx 版本头与关键表格；")
        lines.append("3. 输出交付报告，等待用户确认后再提交。")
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
    pairs = [inspect_pair(root, *p) for p in PAIRS]
    required = inspect_required(root)
    root_docs = inspect_root_docs(root)
    temps = inspect_temp(root)
    report = build_report(root, pairs, required, root_docs, temps)

    if args.output:
        Path(args.output).write_text(report, encoding="utf-8")
    if args.json:
        print(json.dumps({
            "root": str(root),
            "pairs": pairs,
            "required": required,
            "rootDocs": root_docs,
            "tempFiles": temps,
        }, ensure_ascii=False, indent=2))
    else:
        print(report)

    failed = any(p["status"] != "OK" for p in pairs) or any(not r["exists"] for r in required)
    if args.strict and failed:
        sys.exit(1)


if __name__ == "__main__":
    main()
