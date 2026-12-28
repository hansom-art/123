# 方案文档（Proposal）—— 建档审核与 A/B/C 认定

> RePPIT 五步之第 2 步。基于 `research.md` 的调研结论，给出可落地的设计。
> 2026-12-07

---

## 一、设计目标

学生在线提交建档申请与材料；辅导员在“申请查询”中开始审核，通过时录入 A/B/C；管理员发起公示；公示结束按最终等级写入 `poverty_cert`；学生可查看本人认定结果。全程满足本系权限、状态机、材料鉴权与操作留痕。

## 二、总体流程

```
学生提交建档申请（status=0，project_type=1，1-3 个材料）
      │
      ▼ 辅导员「开始审核」
status=2 待审核
      │
      ├── 通过：必须录入 A/B/C → final_level，status=4
      └── 驳回：意见必填 → status=5；学生修改后 5→0 重提
      │
      ▼ 管理员按项目发起公示
status=4 → 3（公示中，锁定）
      │
      ├── 学生提申诉 → 本系辅导员维持或改判
      └── 公示结束：status=3 → 4，写 poverty_cert
```

## 三、数据设计

### 3.1 不新增表

| 表 | 用途 | 关键字段 |
| --- | --- | --- |
| `project` | 项目 | `project_type=1` 表示建档 |
| `project_field` | 表单配置 | `material` mode 2 必填；`difficulty` mode 2 |
| `application` | 申请主体 | `difficulty_level` 诉求等级、`final_level` 最终等级、`material_path` |
| `poverty_cert` | 认定结果 | `(student_id, academic_year)` 唯一，`level` 1/2/3 |
| `notice` / `objection` | 公示与申诉 | 批次、5 个工作日、改判 |
| `operation_log` | 留痕 | 开始审核、通过、驳回、公示、认定 |

### 3.2 关键字段规则

- `project.project_type`：0 奖学金 / 1 建档；建档项目不得同时 `require_poverty=1`。
- `application.final_level`：仅建档审核通过时写入；奖学金通过时置空。
- `application.material_path`：逗号分隔的相对路径，1–3 个；落盘名不含原始文件名。
- `poverty_cert.level`：取 `final_level`；旧数据为空时回退 `difficulty_level`。

## 四、接口设计

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/applications` | 学生 | 提交建档申请，校验表单与材料 |
| PUT | `/api/applications/{id}` | 学生本人 | 状态 0/5 修改；5 修改后回 0 |
| PUT | `/api/applications/{id}/start-review` | 辅导员本系 | 0→2 |
| PUT | `/api/applications/{id}/approve` | 辅导员本系 | 2→4；建档必须带 `finalLevel` 1/2/3，不占名额 |
| PUT | `/api/applications/{id}/reject` | 辅导员本系 | 2→5，意见必填 |
| POST | `/api/notices` | 管理员 | 按项目把 status=4 批量置 3 |
| PUT | `/api/notices/{id}/close` | 管理员 | 3→4，写 `poverty_cert` |
| GET | `/api/poverty/mine` | 学生 | 本人最近一条认定结果 |

## 五、权限与事务

| 操作 | 权限 | 事务边界 |
| --- | --- | --- |
| 提交/修改 | 学生本人 | 表单校验 + 唯一性 + 插入/更新 |
| 开始审核 | 辅导员本系 | 状态 0→2 + 日志 |
| 通过 | 辅导员本系 | 校验 finalLevel + 2→4 + 日志；建档不碰 quota |
| 驳回 | 辅导员本系 | 2→5 + 释放 active_flag + 日志 |
| 发起公示 | 管理员 | 批量 4→3 + 批次创建 + 日志 |
| 结束公示 | 管理员/定时任务 | 3→4 + `poverty_cert` upsert + 日志 |

权限规则：学生只能看本人；辅导员只能看**本系**；管理员看全院；跨系 403。

## 六、前端设计

| 页面 | 改动 |
| --- | --- |
| `ApplicationView` | 建档表单：理由、诉求等级、材料 1–3 个；材料下载保留扩展名 |
| `ApplicationAdminView` | 建档通过弹窗必须选 A/B/C；批量审核禁用建档勾选；详情展示最终等级 |
| `PublicityView` | 公示明细展示姓名全显、学号 `******2102`、认定等级 |
| `PovertyView`（我的认定） | 展示学年、等级、认定时间 |

## 七、异常与边界

1. 审核通过未传 `finalLevel` → 400「建档项目通过时必须录入认定等级 A/B/C」。
2. 批量审核建档 → 逐条失败，返回失败明细，不允许“批量给同一个等级”。
3. 材料为空/超过 3 个/扩展名不在白名单 → 400。
4. 公示期未结束就查认定 → 返回 null，不提前写 `poverty_cert`。
5. 旧数据 `final_level` 为空 → 认定回退诉求等级，保证兼容。

## 八、验收标准

1. 建档申请必须带 1–3 个材料，缺材料无法提交。
2. 审核通过必须选 A/B/C，未选返回 400；通过后不占名额。
3. 公示结束写认定，等级与 `final_level` 一致；公示中查不到认定。
4. 驳回意见必填；学生修改后回到 0，旧等级清空。
5. 辅导员跨系、学生越权、管理员审核均 403。
6. 批量审核不能通过建档申请。

## 九、与旧方案的区别

| 项 | 旧评议方案 | 当前方案 |
| --- | --- | --- |
| 认定等级来源 | 评议分/诉求等级 | 老师审核录入 A/B/C |
| 状态 | 6 个（含评议中） | 5 个 |
| 表 | 含 `review` | 无 `review` |
| 角色 | 4 个 | 3 个 |
| 批量审核 | 可批量完成评议 | 建档不可批量通过 |
