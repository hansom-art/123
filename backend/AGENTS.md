# backend/AGENTS.md — 后端模块规约

> 本文件只适用于 `backend/`。进入后端目录先读本文件，再读根目录 `AGENTS.md`。
> 冲突时：根目录 `AGENTS.md` > 本文件 > `README` / `CODEBUDDY` 历史段落。

---

## 一、技术栈与目录

- Spring Boot 3.2.5、JDK 17、MyBatis-Plus 3.5.5、MySQL 8、JJWT 0.12.6、BCrypt、EasyExcel 3.3.4、springdoc 2.5.0。
- 包根：`com.example.scholarship`。
- 分层：

```
controller/   参数接收、@Valid、Result 包装；不写业务分支
service/      接口；方法级业务语义
service/impl/ 业务实现、事务、权限、状态机、跨表校验
mapper/       BaseMapper；复杂 SQL 才写注解/XML
entity/       12 张表实体；@TableField 对应下划线列
dto/          请求/响应；VO 负责脱敏与文案
common/       Result / BizException / Roles / UserContext / Dicts / MaskUtil
config/       CORS / MyBatis-Plus / OpenAPI
interceptor/  JWT 拦截器
```

- 不用 Lombok；构造器注入；4 空格缩进；注释用中文。

## 二、接口与返回

1. 统一前缀 `/api/`，统一返回 `Result<T>`；成功 `code=0`。
2. 业务错误抛 `BizException`，由 `GlobalExceptionHandler` 转 400/401/403；不要在每个 Controller 里 try-catch。
3. 分页只允许 `GET /api/applications`、`GET /api/logs`、`GET /api/users`（CR-2026-005）；`size` 上限 100。
4. Controller 只做：
   - `@Valid @RequestBody` 参数校验；
   - `Roles.check` 或 Service 内权限；
   - 调 Service；
   - `Result.success(...)`。
5. 当前接口数 **41**，按 Controller：

```
Auth 2 / Project 4 / Quota 2 / Application 13 / Notice 3 / Objection 3 /
Poverty 1 / File 1 / Org 8 / Stats 1 / OperationLog 1 / User 2
```

## 三、角色与权限

| 角色 | role | 规则 |
| --- | --- | --- |
| 学生 | 0 | 只能看/改本人申请；本人公示中可提申诉 |
| 辅导员 | 2 | 只能看/审**本系**；不能管理组织架构 |
| 管理员 | 3 | 全院数据、项目/名额/公示/申诉/导出/日志/导入；**不能审核通过/驳回** |

- 权限校验在 Service 层；前端隐藏按钮不算。
- 辅导员本系：`user.department_id` + `class_info.department_id`。
- 学生本人：`application.student_id == UserContext.getUserId()`。
- 管理员审核接口必须 403。
- `role=1` 已删除；不要再写 `Roles.PANEL` 分支。

## 四、状态机（硬约束）

5 个状态：

```
0 已提交 / 2 待审核 / 3 公示中 / 4 已通过 / 5 已驳回
```

6 条合法跃迁：

```
0→2  start-review
2→4  approve
2→5  reject
5→0  学生修改重提
4→3  notice start
3→4  notice close
```

申诉改判补充 `3→5`。

- 所有跃迁在 Service 校验；非法跃迁 400。
- 状态 1「评议中」已删除；不要恢复。
- `application.active_flag`：有效申请为 1，驳回/撤回置 NULL，配合唯一索引。
- 重复提交：`(student_id, project_id, active_flag)` 唯一。

## 五、名额（CR-2026-004）

- `project.project_type`：0 奖学金 / 1 建档。
- 名额按 `quota(project_id, department_id)` 存。
- **管理员手工填写各系名额**，系统不按人数计算。
- `POST /api/quotas/batch` 请求：

```json
{
  "projectId": 1,
  "items": [
    { "departmentId": 1, "quotaNum": 3 },
    { "departmentId": 2, "quotaNum": 2 }
  ]
}
```

- 校验：合计必须等于 `project.total_quota`；`quotaNum >= 0`；不得低于 `used_num`；项目状态 `<2`。
- 已删除 `POST /api/quotas/preview`；不要恢复。
- 辅导员 `GET /api/quotas` 只返回本系。
- `quota.student_count` 仅保留历史值，不再参与计算。

## 六、建档与认定

- 建档项目：`project.project_type=1`，复用 `application`，不占名额。
- 老师通过建档申请时**必须**传 `finalLevel`（1/2/3），写到 `application.final_level`。
- 公示结束（3→4）时 `poverty_cert.level = final_level`；旧数据无 `final_level` 时回退 `difficulty_level`。
- 建档批量审核不支持（无法逐份录等级）；后端逐条返回失败原因。
- 励志奖学金 `require_poverty=1`：提交时必须已有 `status=4` 的建档认定。

## 七、机器预审（CR-2026-002）

- `AutoReviewService` 在奖学金提交/修改时执行；辅导员可重跑。
- 规则：表单必填、材料数量/扩展名、励志资格、同项目重复、按系名额。
- 结果：`auto_review_status` 0 未审 / 1 通过 / 2 预警 / 3 不通过；原因写 `auto_review_reason`。
- **仅提示，不阻断人工审核**；不要自动改状态。
- 建档项目不预审，状态保持 0。
- 重跑接口：`POST /api/applications/{id}/auto-review`，仅辅导员本系；建档 400。
- 写「机器预审」操作日志。

## 八、材料与文件

- 白名单：pdf / doc / docx / jpg / jpeg / png；≤10MB。
- 建档强制 1-3 个；奖学金按 `project_field.material` 的 mode。
- 落盘目录 `backend/uploads/{yyyyMM}/`；数据库只存相对路径。
- 下载需登录 + 本人/本系/管理员校验；文件名脱敏。
- 不要信任原始文件名；不要拼接用户路径。

## 九、数据表（12）

`user`、`department`、`class_info`、`project`、`project_field`、`quota`、`application`、`holiday`、`notice`、`objection`、`operation_log`、`poverty_cert`。

- 表均含 `created_at`；逻辑删除 `deleted(0/1)`。
- 组织架构删除是**物理删除**，仅空班级/空系；班级 0 学生、系 0 班级/0 名额/0 辅导员。
- 不要新增表；要加表/列先写 CR + 迁移 SQL + init.sql。

## 十、构建与验证

```powershell
.\mvnw.cmd -q -DskipTests package
# 有测试代码后
.\mvnw.cmd test
```

- 启动：先设置 `DB_PASSWORD`、`JWT_SECRET`（见 `backend/.env.example`），再 `.\mvnw.cmd spring-boot:run`（8080）。
- 不要把数据库密码/JWT 写回 `application.yml`；CORS 用 `CORS_ALLOWED_ORIGINS`。
- 临时库验证：复制 `init.sql` 改库名为 `scholarship_*_test`，jar 跑 8081，验证后 DROP。
- 不要用 `init.sql` 覆盖真实 `scholarship`。
- 改完接口后同步 `README` / `HANDOFF` / `docs/项目全景图` / OpenAPI 描述。

## 十一、常见坑

- 恢复 `review` / `role=1` / 状态 1：已删除，禁止。
- 奖学金材料：不是硬编码禁止，按 `project_field.material` 配置。
- 名额：不是按人数算，合计必须等于总名额。
- 建档通过没传 `finalLevel`：必须 400。
- 公示/导出：姓名全显，学号 `******2102`；不要返回材料路径。
- 批量审核：仅奖学金；建档逐条失败是设计。
- 文件下载：Blob MIME + 扩展名要正确。
- 修改 `init.sql` 后必须用临时库验证，不要直接跑真实库。
