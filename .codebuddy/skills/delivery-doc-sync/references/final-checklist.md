# 收尾验收清单

## 一、门禁（必须全过）

- [ ] `py .codebuddy/skills/se-course-maintainer/scripts/audit.py --strict` 退出码 0
- [ ] `py .codebuddy/skills/delivery-doc-sync/scripts/doc_inventory.py --strict` 无 STALE / MISSING
- [ ] 四份 docx 都存在，且修改时间晚于对应 md
- [ ] `docs/项目全景图.svg` 与 `.md` 的数字一致
- [ ] 文档头版本/日期/对应基线互相一致（需求规格、变更说明、可行性、测试报告）
- [ ] 没有把“已批准未实施/未验收”写成“已完成”
- [ ] 未改业务代码、未重跑 `init.sql`、未动真实库
- [ ] 根目录没有 `tmp-*` 残留
- [ ] 未自动 commit

## 二、内容抽查

- [ ] 需求规格 4.2 的模块接口数合计 = 接口总数
- [ ] 需求规格 7 验收标准覆盖本轮新增功能
- [ ] 需求规格 8.1 追踪矩阵有新增 FR → Controller/Service → AC
- [ ] 变更说明总表包含本轮 CR，且有影响与验收
- [ ] 可行性 1.2 当前基线与需求规格一致
- [ ] 测试报告范围表合计 = 接口总数，且包含新增 CR 回归
- [ ] 测试报告与覆盖率报告的用例数、指令/分支覆盖率一致
- [ ] README 阶段表、接口清单、自测清单均已更新
- [ ] HANDOFF 顶部基线与文档版本已更新
- [ ] CODEBUDDY 的阶段清单与硬约束（分页/限制）已更新
- [ ] `docs/AGENTS.md` 基线表与统一口径已更新
- [ ] `audit.py` 的 `BASELINE` 与新基线一致

## 三、交付报告模板

```markdown
## 一、本轮改动
| 文件 | 改了什么 | 验证方式 |
| --- | --- | --- |
| ... | ... | ... |

## 二、验证结果
- audit --strict：退出码 0，当前章节差异 0 条
- doc_inventory --strict：无 STALE / MISSING
- docx 抽查：版本头 / 表格数 / 关键章节
- 构建：是否需要（纯文档改动可省略，改过代码才跑）

## 三、未做
- 未提交 Git
- 未做页面点击验收
- 未清理测试数据 / 临时库

## 四、需要你确认
- 交付基线（65/62 还是实库重算）
- 是否保留测试账号与新建系/班
```

## 四、收尾后可选动作

1. 用户确认后提交：`git add` 只加文档与对应 md/docx，不加 `uploads/`、`.env`、`target/`、`node_modules/`。
2. 需要发布时再更新 `CHANGELOG.md` 版本号与 `ROADMAP.md` 的 Release 条目。
3. 答辩前另做一次页面点击验收，不在本技能范围内。
