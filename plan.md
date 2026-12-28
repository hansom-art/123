# 计划文档（Plan）—— 建档审核与 A/B/C 认定

> RePPIT 五步之第 3 步。把 `proposal.md` 拆成可执行任务，定义验收标准。
> 2026-12-07 · 单人开发

---

## 一、里程碑

| # | 里程碑 | 产出 | 状态 |
| --- | --- | --- | --- |
| M1 | 数据层 | `project_type`、`final_level`、`poverty_cert` 可用 | 已完成 |
| M2 | 后端审核链路 | 0→2、2→4/5、5→0，A/B/C 校验 | 已完成 |
| M3 | 前端审核 | 建档通过弹窗 A/B/C、批量禁用 | 已完成 |
| M4 | 公示与认定 | 5 个工作日、3→4 写认定 | 已完成 |
| M5 | 测试与文档 | 用例、测试报告、RePPIT 四件 | 进行中 |

## 二、任务分解

### M1 数据层

- [x] T1 `project` 增加 `project_type`（0 奖学金 / 1 建档），迁移原 `need_review`。
- [x] T2 `application` 增加 `final_level`（1=A / 2=B / 3=C），删除 `review_score`。
- [x] T3 删除 `user.is_panel`、`user.is_leader`、`review` 表；状态 1 迁到 2。
- [x] T4 `poverty_cert(student_id, academic_year)` 唯一，保存最终等级与来源申请。
- [x] T5 真实库执行迁移；`init.sql` 同步 DDL 与种子。

### M2 后端

- [x] T6 `ApplicationService.startReview`：0→2，仅辅导员本系。
- [x] T7 `ApplicationService.approve`：2→4；建档必须 `finalLevel` 1/2/3；奖学金占本系名额。
- [x] T8 `ApplicationService.reject`：2→5，意见必填，释放 `active_flag`。
- [x] T9 `ApplicationService.batchReview`：仅奖学金；建档逐条失败并回传明细。
- [x] T10 `PovertyService.certify`：公示结束按 `final_level` upsert 认定；旧数据回退诉求等级。
- [x] T11 `NoticeService`：5 个工作日、自动结束、建档项目写认定。
- [x] T12 权限：学生本人、辅导员本系、管理员全院；跨系 403。

### M3 前端

- [x] T13 `ApplicationView` 建档表单：理由、诉求等级、1–3 个材料。
- [x] T14 `ApplicationAdminView`：通过弹窗 A/B/C；批量审核禁用建档；详情展示等级。
- [x] T15 `PublicityView` / `NoticeAdminView`：认定等级列；学号 `******2102`。
- [x] T16 材料下载保留扩展名与 MIME，修复 docx 存成 txt。

### M4 公示与认定

- [x] T17 公示开始：4→3，项目内批量；公示期锁定。
- [x] T18 公示结束：3→4；写 `poverty_cert`；申诉待处理则跳过。
- [x] T19 申诉改判：3→5，回退名额（建档不占名额，仅状态回退）。
- [x] T20 操作日志：开始审核、通过、驳回、公示、认定。

### M5 测试与文档

- [x] T21 `init.sql` 在临时库全量重建，种子 65 账号 / 31 申请。
- [x] T22 临时库端到端：0→2、A/B/C 校验、2→4、批量失败、公示写认定。
- [x] T23 回归：删除评议、组织架构删除、材料下载。
- [ ] T24 测试报告 v2 归档。
- [ ] T25 RePPIT 四件与可行性 v2 交叉核对。

## 三、验收标准（AC）

| 编号 | 验收项 | 通过条件 |
| --- | --- | --- |
| AC-01 | 建档提交 | 缺材料/诉求等级无法提交 |
| AC-02 | 开始审核 | 0→2；非本系 403 |
| AC-03 | 通过 | 未选 A/B/C → 400；通过后 status=4、final_level 正确 |
| AC-04 | 不占名额 | 建档通过后 quota.used_num 不变 |
| AC-05 | 驳回 | 意见必填；2→5；学生修改回 0 |
| AC-06 | 批量审核 | 建档逐条失败，返回明细 |
| AC-07 | 公示 | 5 个工作日；3 锁定；结束 3→4 |
| AC-08 | 认定 | 公示结束写 `poverty_cert`，等级= final_level |
| AC-09 | 励志资格 | 无 status=4 认定不能提交励志申请 |
| AC-10 | 日志 | 审核、公示、认定均有记录 |

## 四、风险与对策

| 风险 | 对策 |
| --- | --- |
| 老师漏选 A/B/C | 前端必填 + 后端 400 双校验 |
| 公示前提前认定 | `certify` 只在 3→4 调用；公示中查询返回 null |
| 批量给同一等级 | 建档不进入批量通过；逐条失败 |
| 旧数据无 final_level | 认定回退 `difficulty_level` |
| 材料路径伪造 | 下载鉴权 + 扩展名白名单 + 落盘名不含原文件名 |
| 文档再次漂移 | 需求基线 v2.4 + 审计脚本 |

## 五、排期（实际）

| 日期 | 内容 |
| --- | --- |
| 2026-11-23/25 | 建档方案、材料、认定、励志资格 |
| 2026-12-02 | 删除评议，改老师录入 A/B/C |
| 2026-12-07 | 组织架构删除、可行性 v2、RePPIT/测试收尾 |

CR-2026-002 机器规则预审已单独实施，见 `docs/测试报告-v2.md` 第 4.5 节；本计划聚焦建档链路。
