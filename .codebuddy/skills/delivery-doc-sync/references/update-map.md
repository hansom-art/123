# 交付文档更新映射

## 一、数字口径来源（禁止凭记忆）

| 指标 | 唯一来源 | 获取方式 |
| --- | --- | --- |
| 接口数 | `backend/src/main/java/**/controller/*.java` 的 `@(Get/Post/Put/Delete/Patch)Mapping` | `audit.py` 输出 |
| Controller 数 | 同目录文件数 | `audit.py` |
| 表数 | `backend/src/main/resources/db/init.sql` 的 `CREATE TABLE` | `audit.py` |
| 页面数 | `frontend/src/views/*.vue` | `audit.py` |
| 账号 / 学生 / 种子申请 | `init.sql` 种子；若保留测试数据，改为真实库 `SELECT COUNT(*)` | `audit.py` 或只读 SQL |
| 测试类 / 用例 | `backend/target/surefire-reports/*.txt` 的 `Tests run` | `Select-String` 或 `py` 统计 |
| 覆盖率 | `backend/target/site/jacoco/jacoco.csv` | 汇总 `INSTRUCTION_*` / `BRANCH_*` |
| 文档版本 | 各 md 头部 `**文档版本：**` | `doc_inventory.py` |

真实库只读查询示例（不要用 `init.sql` 推算真实库）：

```powershell
$env:MYSQL_PWD='<本地密码>'
& 'E:\SQL\MySQL\MySQL Server 8.0\bin\mysql.exe' -uroot -N -e "SELECT COUNT(*) FROM scholarship.user;"
```

## 二、固定更新顺序

| # | 文件 | 必改点 |
| --- | --- | --- |
| 1 | `docs/需求规格说明书-v2.md` | 文档头版本/日期/对应基线；1.x 现状数字；3.x 模块与规则；4.2 接口拆分与分页口径；5.x 数据字典；7 验收标准；8.1 追踪矩阵；8.2 版本历史新增一行 |
| 2 | `docs/需求变更说明-CR-2026-001-009.md` | 变更总表新增行；新 CR 的“原因/规则/影响/验收”；审批记录；基线冻结处版本号 |
| 3 | `docs/可行性研究报告-v2.md` | 版本/日期/基线；1.1 重写原因；1.2 当前基线表；风险表基线引用；结论段 |
| 4 | `research.md` / `proposal.md` / `plan.md` / `test.md` | 需求来源版本；接口/表定义；任务与 AC；用例数与结论；历史段落保留 |
| 5 | `docs/测试报告-v2.md` | 版本/日期/基线；测试范围按 Controller 模块拆（合计=接口总数）；新增 CR 回归小节；覆盖率表；缺陷状态；结论 |
| 6 | `docs/测试覆盖率报告.md` | 测试类表（含新增测试类）；用例总数；指令/分支数字；未覆盖项；结论 |
| 7 | `README.md` | 现状段；阶段表；接口清单与分页口径；自测清单；已知限制；文档产物版本 |
| 8 | `HANDOFF.md` | 顶部基线；当前成果；文档版本；Controller 明细；测试数字；下一步 |
| 9 | `CODEBUDDY.md` | 当前进度；阶段清单；已定决策；已知限制；硬约束（分页处数） |
| 10 | `docs/AGENTS.md` | 文档基线表；统一口径；待补交付物 |
| 11 | `docs/项目全景图.md` + `.svg` | 接口数、模块表、页面数、算法/规则、阶段进度；SVG 用字符串替换 |
| 12 | `AGENTS.md`（根）、`backend/AGENTS.md`、`frontend/AGENTS.md` | 基线表；接口数；分页约束；测试覆盖率 |
| 13 | `ROADMAP.md`、`CHANGELOG.md`、`CONTRIBUTING.md` | 当前版本号、Release 号、覆盖率门槛、变更条目 |
| 14 | `security/安全扫描报告.md`、`review/*` 的当前基线声明 | 接口数与版本；`review/records/*` 是历史记录，不改 |
| 15 | `.codebuddy/skills/se-course-maintainer/*` | `audit.py` 的 `BASELINE`；`SKILL.md`/`references` 的基线与交付物标签 |

## 三、历史段落边界（不要改）

- `docs/会话记录-完整版.md`、`docs/会话记录-摘要版.md`、`docs/阶段5-建档改造方案.md`
- `review/records/2026-12-07-baseline-review.md`
- `CHANGELOG.md` 已发布版本条目、`docs/需求规格说明书-v2.md` 版本历史旧行
- `output/brief-compose/*.html`（旧版静态稿，除非用户明确要求重排）

历史段落可以保留“评议/状态 1/review 表/旧数字”，但必须能从句子里看出是历史（“已删除/当时/阶段 N”）。

## 四、常见漏改（本项目实测）

1. 只改 README 与需求规格，漏 `docs/项目全景图.svg`、`security/安全扫描报告.md`、`review/*`、技能自身基线。
2. “分页两处”变三处时，漏改 `AGENTS.md`、`backend/AGENTS.md`、`review/engineering-standards.md`、`review/checklists/database.md`。
3. 测试数字三件套：测试类数、用例数、覆盖率（指令/分支）要一起改。
4. 文档头版本改了，正文“当前基线”仍写旧版本。
5. md 改了但 docx 没重新生成（`doc_inventory.py` 会报 STALE）。
6. `audit.py` 的 `BASELINE` 与交付物标签（如“变更说明 CR-001-004”）忘记同步。
7. `docs/项目全景图.svg` 不能用 `replace_in_file` 稳定替换，用 `py` 读写字符串。
8. 本机 `python` 是 WindowsApps 空壳，必须用 `py`。

## 五、docx 生成与抽查

```powershell
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/需求规格说明书-v2.md" "docs/需求规格说明书-v2.docx"
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/需求变更说明-CR-2026-001-009.md" "docs/需求变更说明-CR-2026-001-009.docx"
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/可行性研究报告-v2.md" "docs/可行性研究报告-v2.docx"
py .codebuddy/skills/se-course-maintainer/scripts/md2docx.py "docs/测试报告-v2.md" "docs/测试报告-v2.docx"
```

抽查（版本头、表格数、关键章节）：

```powershell
py -c "import zipfile,re; d=zipfile.ZipFile('docs/需求规格说明书-v2.docx').read('word/document.xml').decode('utf-8'); print('v2.4' in d, len(re.findall(r'<w:tbl>', d)))"
```

## 六、真实库与测试数据

收尾前必须确认交付以哪个库状态为准：

- **清理测试数据**：保持文档里的 65 账号 / 62 学生；测试账号与新建系/班删掉或注明。
- **保留测试数据**：按真实库重算账号/学生/申请，并同步所有当前章节数字；`init.sql` 与真实库会不一致，需在 HANDOFF 说明。

不允许文档写 65/62、实库却是 86/89。
