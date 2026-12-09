#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""课程项目轻量安全扫描（SAST / 密钥 / 提示词注入）。

用法：
    python security/scan.py --mode sast
    python security/scan.py --mode secrets
    python security/scan.py --mode prompt
    python security/scan.py --mode all

说明：
- 只读扫描，不修改文件。
- 规则是启发式，不替代专业 SAST/SCA；命中项需人工复核。
"""
import argparse
import re
import sys
from pathlib import Path

SKIP_DIRS = {"node_modules", "target", "dist", ".git", "uploads", "__pycache__", ".idea"}
TEXT_EXT = {".java", ".vue", ".js", ".css", ".sql", ".yml", ".yaml", ".properties",
            ".md", ".xml", ".json", ".html"}

SAST_RULES = [
    ("命令执行", re.compile(r"Runtime\.getRuntime\(\)\.exec|new\s+ProcessBuilder", re.I), {".java"}),
    ("SQL 拼接", re.compile(r"(?i)(select|insert|update|delete)[^;\n]{0,80}\$\{"), {".java"}),
    ("v-html", re.compile(r"v-html", re.I), {".vue"}),
    ("eval", re.compile(r"\beval\s*\(", re.I), {".js", ".vue"}),
    ("innerHTML", re.compile(r"\.innerHTML\s*=", re.I), {".js", ".vue"}),
    ("document.write", re.compile(r"document\.write\s*\(", re.I), {".js", ".vue"}),
    ("路径穿越", re.compile(r"\.\./"), {".java", ".js", ".vue"}),
    ("通配 CORS", re.compile(r"@CrossOrigin|allowedOrigins\s*\(\s*\"\*\"|addAllowedOrigin\s*\(\s*\"\*\"", re.I), {".java"}),
]

SECRET_RULES = [
    ("数据库/应用密码", re.compile(r"(?i)(password|passwd|pwd)\s*[:=]\s*[\"']?([^\s\"']{3,})"), {".yml", ".yaml", ".properties", ".java"}),
    ("JWT/应用密钥", re.compile(r"(?i)(secret|jwt[_-]?secret|api[_-]?key)\s*[:=]\s*[\"']?([^\s\"']{8,})"), {".yml", ".yaml", ".properties", ".java"}),
    ("私钥", re.compile(r"-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----"), {".yml", ".yaml", ".properties", ".java", ".md"}),
    ("云密钥形态", re.compile(r"AKIA[0-9A-Z]{16}|sk-[A-Za-z0-9]{20,}"), {".yml", ".yaml", ".properties", ".java", ".md"}),
]

PROMPT_RULES = [
    ("忽略指令", re.compile(r"(?i)ignore\s+(all\s+)?(previous|above)\s+instructions|忽略(以上|之前|前面).{0,12}(指令|规则)")),
    ("泄露密钥", re.compile(r"(?i)(reveal|print|leak|exfiltrate).{0,20}(secret|password|token)|(?:请|帮我|立即|把).{0,8}泄露.{0,12}(密钥|密码|token)")),
    ("危险命令", re.compile(r"(?i)curl\s+[^\n|]+\|\s*(bash|sh)|rm\s+-rf\s+/")),
    ("覆盖系统提示", re.compile(r"(?i)(system\s*prompt|developer\s*message).{0,20}(override|ignore|reveal)")),
]

AI_FILE_HINTS = ("AGENTS.md", "CODEBUDDY.md", "README.md", "review", ".codebuddy", "docs")


def iter_files(root: Path):
    for path in root.rglob("*"):
        if not path.is_file() or path.suffix.lower() not in TEXT_EXT:
            continue
        if any(part in SKIP_DIRS for part in path.parts):
            continue
        yield path


def line_of(text: str, offset: int) -> int:
    return text.count("\n", 0, offset) + 1


def scan(root: Path, rules, label):
    hits = []
    for path in iter_files(root):
        try:
            text = path.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        for rule in rules:
            name, pattern = rule[0], rule[1]
            exts = rule[2] if len(rule) > 2 else None
            if exts and path.suffix.lower() not in exts:
                continue
            for match in pattern.finditer(text):
                hit_text = text.splitlines()[line_of(text, match.start()) - 1].strip()[:180]
                raw_value = (match.group(2) if match.lastindex and match.lastindex >= 2 else "").strip(";,)\"'")
                if raw_value.startswith("${") or raw_value.startswith("<") or raw_value.startswith("change") \
                        or "replace-with" in raw_value or "please-change" in raw_value:
                    continue
                if name == "数据库/应用密码":
                    value = (match.group(2) if match.lastindex and match.lastindex >= 2 else "").lower()
                    value = value.strip(";,)\"'")
                    if value in {"password", "passwd", "pwd", "null", "string"} or "form." in value:
                        continue
                    # 环境变量占位、示例值不算真实密钥
                    if value.startswith("${") or value.startswith("<") or value.startswith("change"):
                        continue
                    if "replace-with" in value or "please-change" in value:
                        continue
                hits.append({
                    "rule": name,
                    "file": str(path.relative_to(root)).replace("\\", "/"),
                    "line": line_of(text, match.start()),
                    "text": hit_text,
                })
    print(f"# {label}")
    print(f"命中 {len(hits)} 条\n")
    for hit in hits:
        print(f"- [{hit['rule']}] {hit['file']}:{hit['line']}  {hit['text']}")
    return hits


def scan_prompt(root: Path):
    hits = []
    for path in iter_files(root):
        rel = str(path.relative_to(root)).replace("\\", "/")
        if not any(hint in rel for hint in AI_FILE_HINTS):
            continue
        text = path.read_text(encoding="utf-8", errors="ignore")
        for name, pattern in PROMPT_RULES:
            for match in pattern.finditer(text):
                hits.append({
                    "rule": name,
                    "file": rel,
                    "line": line_of(text, match.start()),
                    "text": text.splitlines()[line_of(text, match.start()) - 1].strip()[:180],
                })
    print(f"# 提示词注入扫描")
    print(f"命中 {len(hits)} 条\n")
    for hit in hits:
        print(f"- [{hit['rule']}] {hit['file']}:{hit['line']}  {hit['text']}")
    return hits


def main():
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=None)
    parser.add_argument("--mode", choices=["sast", "secrets", "prompt", "all"], default="all")
    args = parser.parse_args()
    root = Path(args.root).resolve() if args.root else Path(__file__).resolve().parents[1]
    if args.mode in ("sast", "all"):
        scan(root, SAST_RULES, "SAST 启发式扫描")
    if args.mode in ("secrets", "all"):
        scan(root, SECRET_RULES, "密钥扫描")
    if args.mode in ("prompt", "all"):
        scan_prompt(root)


if __name__ == "__main__":
    main()
