---
name: delivery-doc-sync
description: This skill should be used at course-project wrap-up when the delivery documents must be resynced to the actual code and database baseline, for example when the user says "收尾" "统一改交付文档" "验收完了再同步文档" "生成交付 docx" or "把文档数字对齐". It inventories md?docx pairs, fixes documents in a fixed order, regenerates docx, and requires audit.py to reach zero current-section differences before reporting. It does not change business code, touch the real database, or commit.
---

# 交付文档收尾同步

## 适用范围

只服务当前项目（奖助学金评审流程管理系统）的**最终交付收尾**：功能与验收已结束，需要把需求、变更、可行性、RePPIT、测试、README/HANDOFF/全景图统一对齐到实际代码与数据库状态。

- 日常单个 CR 或局部文档维护：用 `se-course-maintainer`，不要用本技能。
- 本技能**只改文档**：不改 Service/Controller/前端，不重跑 `init.sql`，不动真实库，不提交 Git。
- 数字审计与 docx 生成**复用** `../se-course-maintainer/scripts/audit.py` 与 `md2docx.py`，不复制第二套脚本。

## 硬规则

1. **先盘点，后修改**：先运行 `audit.py` 与 `scripts/doc_inventory.py`，只读输出差异；用户确认清单后才编辑文件。
2. **基线只有一个**：交付数字以用户确认的数据库状态为准（保留测试数据 → 按实库重算；清理测试数据 → 保持 65 账号 / 62 学生）。不允许一半按实库、一半按旧基线。
3. 文档顺序固定：需求规格 → 变更说明 → 可行性 → RePPIT → 测试报告/覆盖率 → README/HANDOFF/CODEBUDDY/全景图 → AGENTS/review/security/技能自身基线。
4. 先改 `.md`，再生成 `.docx`；禁止直接编辑 docx。
5. 历史段落保留旧数字与旧词（评议、状态 1、`review` 表等），只改**当前章节**。
6. 没实现/没验收的功能只能写“已批准，待实施”，不能写“已完成”。
7. 运行 Python 用 `py`，不要用 `python`（本机 WindowsApps 的 `python` 是空壳，会静默不执行）。

## 开始前必须问清的 4 件事

1. **交付基线**：测试数据保留还是清理？（决定账号/学生/申请数）
2. **未验收项**：有没有“已实施未验收”或“批准未实施”的条目？分别怎么写状态？
3. **提交范围**：只改文档，还是连代码/脚本一起提交？（默认只改文档，不提交）
4. **截止时间**：是否今天就要 docx？（决定先改哪些）

只问缺的；用户已经说过的不要重复问。

## 工作流

### 第 0 步：冻结

- 确认不再改代码、不再导数据、不再动 `init.sql`；真实库保持当前状态。
- 记下当前 `git status`，区分“本轮文档改动”和“之前代码改动”。

### 第 1 步：采集实际基线

```powershell
py .codebuddy/skills/se-course-maintainer/scripts/audit.py --output .codebuddy/tmp-audit.md
py .codebuddy/skills/delivery-doc-sync/scripts/doc_inventory.py
```

- `audit.py` 给接口/表/页面/账号/学生数与“当前章节数字不一致”清单。
- `doc_inventory.py` 给 md?docx 配对、版本头、docx 是否过期、缺失交付物、临时文件。
- 如涉及真实库手工数据，只读查询确认（`SELECT COUNT(*)`），不要用 `init.sql` 推算。

### 第 2 步：输出待确认清单

压缩成 6–10 行：实际基线 vs 文档基线、要改的文件、要生成的 docx、需要用户拍板的点。等确认。

### 第 3 步：按顺序改 md

逐项对照 `references/update-map.md`：每个文件改哪里、哪些数字从哪里来、哪些段落不能碰。先改“数字与版本头”，再改“正文口径”，最后改“追踪矩阵/验收标准/变更历史”。

### 第 4 步：生成 docx

```powershell
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/需求规格说明书-v2.md" "docs/需求规格说明书-v2.docx"
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/需求变更说明-CR-2026-001-005.md" "docs/需求变更说明-CR-2026-001-005.docx"
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/可行性研究报告-v2.md" "docs/可行性研究报告-v2.docx"
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/测试报告-v2.md" "docs/测试报告-v2.docx"
```

`docs/项目全景图.svg` 不能由脚本生成；手动改文字（replace_in_file 可能不支持 SVG，用 `py` 做字符串替换）。

### 第 5 步：验收

```powershell
py .codebuddy/skills/se-course-maintainer/scripts/audit.py --strict
py .codebuddy/skills/delivery-doc-sync/scripts/doc_inventory.py --strict
```

- `audit.py --strict` 必须退出码 0（当前章节差异 0）。
- `doc_inventory.py --strict` 必须无 STALE / MISSING。
- 抽查 docx：版本头、关键表格数、关键章节（用 `zipfile` 读 `word/document.xml`）。

### 第 6 步：交付报告

按 `references/final-checklist.md` 的模板输出：改了什么、验证结果、遗留项、需用户决定的事项。**不自动 commit**，等用户确认。

## 输出约定

- 报告用表格列“文件 / 改了什么 / 验证方式”，不贴大段 diff。
- 明确写出“未做”：未提交、未点页面、未清理测试数据等。
- 审计未归零时，不写“已完成”。

## 资源

- `scripts/doc_inventory.py`：只读清单脚本；`--json` 供程序使用，`--strict` 用于收尾门禁。
- `references/update-map.md`：逐文档修改点、数字口径来源、历史段落边界、常见漏改。
- `references/final-checklist.md`：收尾验收清单与报告模板。
- 复用：`../se-course-maintainer/scripts/audit.py`、`md2docx.py`、`references/course-baseline.md`。
