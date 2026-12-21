# review/ — 工程评审规范

> 本目录是**软件工程评审规范**，不是已删除的“班级评议打分”模块。
> 用途：在提交、合并、验收前，用统一清单检查代码、数据库、文档、安全与交付物。
> 优先级：用户指令 > 根 `AGENTS.md` > 本目录规范 > 模块 `AGENTS.md` 中的补充要求。

---

## 一、评审目标

1. 在进入下一阶段前发现问题，而不是答辩时才发现。
2. 让“改了什么、影响什么、怎么验证”可追溯。
3. 把课程评分点（规格、skill、AGENTS、review、rules、安全、测试）固化成可执行清单。

## 二、评审流程

```
作者自检 → 提交评审材料 → 评审人按清单检查 → 记录 findings
→ 作者修复 → 复评 → 通过/有条件通过/不通过 → 更新 HANDOFF
```

### 1. 作者自检

- 先读根 `AGENTS.md` + 目标模块 `AGENTS.md`；
- 涉及文档数字先跑 `audit.py`；
- 涉及代码先跑构建；
- 准备变更说明、影响范围、验证证据。

### 2. 选择清单

按变更类型加载对应清单，不必每次全读：

| 变更类型 | 必读 | 可选 |
| --- | --- | --- |
| 后端接口/业务 | `engineering-standards.md` + `checklists/backend.md` + `checklists/database.md` | `checklists/security.md` |
| 前端页面/交互 | `engineering-standards.md` + `checklists/frontend.md` | `checklists/security.md` |
| 数据库/迁移 | `checklists/database.md` + `engineering-standards.md` | `checklists/backend.md` |
| 课程文档/交付物 | `checklists/documentation.md` | `checklists/release.md` |
| 安全相关 | `checklists/security.md` | `engineering-standards.md` |
| 验收/答辩前 | `checklists/release.md` + `checklists/documentation.md` | 全部 |

### 3. 记录 findings

使用 `templates/review-report.md`。每条 finding 必须有：

- 编号（R-001 起）；
- 严重级别（Blocker / Major / Minor）；
- 位置（文件/接口/页面）；
- 证据（命令输出、代码行、截图/文档段落）；
- 修复建议；
- 状态（Open / Fixed / Re-review / Waived）。

### 4. 结论

| 结论 | 条件 |
| --- | --- |
| 通过 | 无 Blocker，Major 已修复或有明确豁免 |
| 有条件通过 | 无 Blocker，Major 有整改计划与截止时间 |
| 不通过 | 存在 Blocker |

## 三、严重级别

| 级别 | 定义 | 示例 |
| --- | --- | --- |
| Blocker | 阻断验收/答辩，或造成数据/安全风险 | 越权、数据丢失、构建失败、文档与代码严重不一致 |
| Major | 影响主流程或课程评分 | 状态机漏洞、名额合计错误、关键页面不可用 |
| Minor | 不影响主流程，但应修复 | 文案错、空状态缺失、日志不完整 |

## 四、文件索引

| 文件 | 用途 | 何时加载 |
| --- | --- | --- |
| `engineering-standards.md` | 通用工程规范：分层、接口、数据库、安全、测试、文档 | 任何提交 |
| `checklists/backend.md` | 后端评审清单 | 改 Controller/Service/Mapper/权限/状态 |
| `checklists/frontend.md` | 前端评审清单 | 改页面/路由/API/表单/下载 |
| `checklists/database.md` | 数据库与迁移清单 | 改表/列/索引/种子/迁移 |
| `checklists/security.md` | 安全评审清单（SAST/SCA/密钥/提示词注入） | 安全相关、答辩前 |
| `checklists/documentation.md` | 课程文档清单 | 改需求/设计/测试/README |
| `checklists/release.md` | 发布/验收清单 | 每次交付、答辩前 |
| `templates/review-report.md` | 评审记录模板 | 每次评审 |
| `records/2026-12-07-baseline-review.md` | 当前基线自评记录 | 首次评审/交接 |

## 五、评审纪律

1. 评审人不直接改作者代码；只写 finding 与建议，作者确认后修。
2. 不以“能跑”代替“符合需求”；状态、权限、数据一致性必须逐项核对。
3. 不把历史段落当当前事实；当前口径以 `AGENTS.md` + 需求规格 v2.4 为准。
4. 不用截图代替可复现命令；能命令行验证的写命令。
5. 不用“大概/应该”下结论；不能验证的标“未验证”。
6. 每次评审后更新 `HANDOFF.md` 的待办与风险。

## 六、当前项目基线

```
3 角色 / 5 状态 / 6 跃迁 / 12 表 / 45 接口 / 12 页面 / 65 账号 / 62 学生
```

当前评审重点：

- 名额手工下达（合计 = 总名额、不得低于已用）；
- 建档 A/B/C 与公示认定；
- 机器预审仅提示、不阻断；
- 删除评议后的文档一致性；
- 测试代码与安全扫描仍是缺口。
