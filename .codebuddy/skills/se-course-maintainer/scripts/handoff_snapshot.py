#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成会话收尾快照（只读）。

用法：
    python handoff_snapshot.py [--root <项目根>] [--output <文件>]
"""
import argparse
import socket
from datetime import datetime
from pathlib import Path


def find_root(start: Path) -> Path:
    for parent in [start] + list(start.parents):
        if (parent / "backend" / "src" / "main" / "java").exists():
            return parent
    raise SystemExit("找不到项目根目录")


def port_open(port: int) -> bool:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.settimeout(0.3)
        return s.connect_ex(("127.0.0.1", port)) == 0


def main():
    try:
        import sys
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=None)
    parser.add_argument("--output", default=None)
    args = parser.parse_args()
    root = Path(args.root).resolve() if args.root else find_root(Path(__file__).resolve())

    handoff = root / "HANDOFF.md"
    baseline = ""
    if handoff.exists():
        for line in handoff.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith("**当前基线"):
                baseline = line
                break

    tmp_files = sorted([p.name for p in root.glob("tmp-*")])
    docs = sorted((root / "docs").glob("*")) if (root / "docs").exists() else []
    views = sorted((root / "frontend" / "src" / "views").glob("*.vue"))

    lines = [
        "# 会话收尾快照",
        "",
        f"- 生成时间：{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}",
        f"- 项目根：`{root}`",
        "",
        "## 当前基线",
        "",
        baseline or "未找到 HANDOFF 基线行",
        "",
        "## 运行状态",
        "",
        f"- 8080 后端：{'运行中' if port_open(8080) else '未运行'}",
        f"- 8081 临时验证端口：{'占用' if port_open(8081) else '空闲'}",
        "",
        "## 工作区检查",
        "",
        f"- 临时文件（tmp-*）：{('、'.join(tmp_files)) if tmp_files else '无'}",
        f"- 前端页面数：{len(views)}",
        f"- docs 文件数：{len(docs)}",
        "",
        "## 最近修改的文档",
        "",
        "| 文件 | 修改时间 | 大小 |",
        "| --- | --- | --- |",
    ]
    for p in sorted(docs, key=lambda x: x.stat().st_mtime, reverse=True)[:10]:
        if p.is_file():
            lines.append(
                f"| {p.name} | {datetime.fromtimestamp(p.stat().st_mtime).strftime('%Y-%m-%d %H:%M')} "
                f"| {p.stat().st_size} |"
            )
    lines += [
        "",
        "## 收尾检查清单",
        "",
        "1. 是否已更新 HANDOFF.md 顶部基线、下一步、启动命令。",
        "2. 是否已更新 CODEBUDDY.md 的进度、决策、限制。",
        "3. 是否已清理 tmp-*、临时库、临时脚本。",
        "4. 是否已确认 8080 是否需要保持运行。",
        "5. 是否已说明下次第一件事（默认：可行性研究报告 v2）。",
    ]
    text = "\n".join(lines)
    if args.output:
        Path(args.output).write_text(text, encoding="utf-8")
    print(text)


if __name__ == "__main__":
    main()
