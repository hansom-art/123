---
name: se-course-maintainer
description: This skill should be used when maintaining this software-engineering course project's code-document baseline, especially when the user asks to audit consistency, update requirement/feasibility/RePPIT/test documents, create a requirement change request, generate docx deliverables, or close a work session with handoff notes. It audits first and waits for explicit user confirmation before editing files.
---

# 软件工程课程项目维护

## 适用范围

只服务本项目根目录（奖助学金评审流程管理系统）。
不用于其他课程、其他仓库或通用文档写作。

> 分工：单个 CR、局部文档维护用本技能；**项目最终收尾、全部交付文档统一对齐**用 `delivery-doc-sync`（它复用本技能的 `audit.py` 与 `md2docx.py`）。

## 核心目的

把“代码改了、文档没跟上”变成一条可重复的维护流程：

1. 先审计实际代码/数据库/文档，输出差异；
2. 用户确认后才改文档；
3. 按“需求规格 → 变更单 → 可行性 → RePPIT → 测试 → 交接”的顺序同步；
4. 用脚本生成 docx，最后再审计一次。

## 硬规则（必须遵守）

1. **先审计，后修改**。用户说“检查/更新课程文档”时，先运行 `audit.py`，只读，不改任何文件。
2. **先报告，后确认**。把审计结果压缩成 5–10 行，明确问“是否按这个清单改”；**用户 confirmation 之前不编辑任何 `.md/.docx`，不生成 docx，不改代码**。
3. 用户说“只报告/先看看”时，停在报告，不自动修。
4. 不恢复评议小组、评议打分、去极值、状态 1、`review` 表、`role=1`。
5. 新功能先更新需求基线/变更单，再实现；不直接改代码。
6. 不重跑 `init.sql` 覆盖真实库；真实库已有手工验收数据。
7. 不直接改 `.docx`；先改 `.md`，再用 `md2docx.py` 生成。
8. 历史段落里的旧数字/旧词可以保留，但当前章节、需求规格、可行性、RePPIT 正文必须与 v2.6 基线一致。

## 工作流决策

| 用户意图 | 进入 |
| --- | --- |
| “检查文档和代码是否一致”“更新课程文档” | 第一步：审计 |
| “加/删/改一个功能”“先出变更单” | 第二步：变更单 |
| “生成/更新 docx”“交付物排版” | 第三步：文档生成 |
| “收尾/更新交接/方便下次开始” | 第四步：会话收尾 |

## 第一步：审计（只读）

在项目根执行：

```powershell
python .codebuddy/skills/se-course-maintainer/scripts/audit.py
```

需要机器可读结果时：

```powershell
python .codebuddy/skills/se-course-maintainer/scripts/audit.py --json --output "$env:TEMP/audit-report.md"
```

脚本会统计：

- Controller 数、接口数、`init.sql` 表数；
- 前端 `.vue` 页面数；
- 种子账号数、学生数、申请数；
- 文档中“接口/表/页面/账号/学生”的数字声明；
- 过时词命中：`评议`、`need_review`、`review_score`、`is_panel`、`is_leader`、`4 个角色`、`6 个状态`、`只能增改不能删除` 等；
- 交付物是否存在：需求规格 v2、变更说明、可行性 v2、测试报告 v2、RePPIT 四件。

输出报告后，给用户一个**待确认清单**，例如：

```text
实际：45 接口 / 12 表 / 12 页面 / 65 账号 / 62 学生。
当前章节不一致：README 顶部、HANDOFF 第 31 行。
缺失：可行性报告 v2、测试报告 v2；RePPIT 四件仍是评议主题。
建议顺序：需求规格 v2.17 → 可行性 v2.6 → RePPIT 四件 → 测试报告。
是否按这个清单改？
```

用户确认前，停在这里。

## 第二步：需求变更单

新功能/删除功能先写变更单，不直接写代码。模板：

```text
assets/templates/需求变更说明-template.md
```

规则：

1. 编号顺延：CR-2026-00X；记录原因、变更内容、影响、数据迁移、风险回退、验收标准、审批。
2. 同步更新 `docs/需求变更说明-CR-2026-001-004.md`（文件名按实际 CR 范围调整）。
3. 需求变更单确认后，先改 `docs/需求规格说明书-v2.md`，再改代码。
4. 变更单里的“实施状态”必须真实：未实现就写“已批准，待实施”。

## 第三步：更新文档并生成 docx

更新顺序固定：

1. `docs/需求规格说明书-v2.md`
2. `docs/需求变更说明-CR-2026-001-004.md`
3. `docs/可行性研究报告-v2.md`（已完成，必要时同步）
4. `research.md` → `proposal.md` → `plan.md` → `test.md`
5. 测试计划/用例/报告
6. `README.md`、`HANDOFF.md`、`CODEBUDDY.md`、`docs/项目全景图.md/.svg`

生成 docx：

```powershell
python .codebuddy/skills/se-course-maintainer/scripts/md2docx.py `
  "docs/需求规格说明书-v2.md" "docs/需求规格说明书-v2.docx"

python .codebuddy/skills/se-course-maintainer/scripts/md2docx.py `
  "docs/需求变更说明-CR-2026-001-004.md" "docs/需求变更说明-CR-2026-001-004.docx"
```

注意：

- 源文件只用 `#/##/###`、普通段落、Markdown 表格、`-` 列表；不要复杂 HTML。
- 生成后抽查文件大小、段落数、表格数；必要时解压 `word/document.xml`。
- 旧版 docx（如 `需求规格说明书.docx`）保留为历史，不覆盖。
- 改完重新跑 `audit.py`，确认当前章节数字 `MISMATCH` 归零。

## 第四步：会话收尾

```powershell
python .codebuddy/skills/se-course-maintainer/scripts/handoff_snapshot.py
```

然后更新：

1. `HANDOFF.md` 顶部：当前基线、本次完成、下次顺序、启动命令、机器状态、禁止事项。
2. `CODEBUDDY.md`：进度、下一步、已知限制、决策。
3. 清理 `tmp-*`、临时库、临时脚本；确认 8080/8081 状态。
4. 最后回复列出：改了哪些文件、哪些未改、验证结果、下次第一件事。

## 资源索引

| 资源 | 用途 |
| --- | --- |
| `scripts/audit.py` | 只读审计：接口/表/页面/账号/学生/文档数字/过时词/交付物 |
| `scripts/handoff_snapshot.py` | 收尾快照：端口、临时文件、基线行、最近文档 |
| `scripts/md2docx.py` | Markdown → DOCX（中文字体、表格） |
| `references/course-baseline.md` | 当前项目事实、决策、限制、启动命令 |
| `references/audit-playbook.md` | 确认门禁、报告解读、更新顺序、常见坑 |
| `assets/templates/需求变更说明-template.md` | CR 模板 |
| `assets/templates/需求规格说明书-outline.md` | 需求规格目录 |
| `assets/templates/测试报告-outline.md` | 测试报告目录 |

## 当前基线速查

| 项 | 值 |
| --- | --- |
| 角色 | 0 学生 / 2 辅导员 / 3 管理员 |
| 状态 | 5 个；6 条跃迁；无状态 1 |
| 表 | 14 张；含 `notification`、`project_option`，无 `review` |
| 接口 | 61 个 |
| 页面 | 15 个 |
| 账号 / 学生 | 65 / 62 |
| 种子申请 | 31 条 |
| 需求基线 | v2.17（CR-001 至 CR-018） |
| 待实现 | 无；AR-07 绩点/排名阈值未实现 |
| 待重写 | 无；RePPIT 四件、可行性 v2、测试报告 v2 已完成 |

## 常见坑

- 只改 README 数字，不改需求规格/可行性/RePPIT → 答辩仍会被指出文档不一致。
- 把历史段落的“评议”全删 → 丢失变更过程；保留并标注“历史/已删除”。
- 直接改 docx → 无法 diff；必须改 md 再生成。
- 把未实现的功能写成“已完成” → 属于虚假交付；实施状态必须与代码一致。
- 跑 `init.sql` 覆盖真实库 → 用户手工验收数据丢失。
- 审计脚本的 `MISMATCH` 只代表文档声明与基线不一致，不代表代码有 bug；先看上下文再改。
