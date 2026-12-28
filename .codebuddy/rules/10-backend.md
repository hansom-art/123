---
description: 编写或修改后端 Java、数据库脚本、配置时加载：分层、事务、权限、状态机、名额、机器预审
globs: ["backend/**/*.java", "backend/src/main/resources/**/*.sql", "backend/src/main/resources/**/*.yml"]
alwaysApply: false
---

# 后端规则

- Controller 只做参数接收、`@Valid`、`Roles.check`、`Result` 包装；业务分支放 Service。
- 统一返回 `Result`；业务错误抛 `BizException`，不要每个接口 try-catch。
- 权限在 Service 层校验：学生本人、辅导员本系、管理员全院但不能审核。
- 状态机只允许 0/2/3/4/5；跃迁 0→2、2→4、2→5、5→0、4→3、3→4；申诉补 3→5；非法跃迁 400。
- 审核、名额、申诉、批量审核必须 `@Transactional`；名额占用用条件更新 `used_num < quota_num`。
- 名额手工下达：合计必须等于 `project.total_quota`；不得低于 `used_num`；项目状态 ≥2 拒绝；没有试算接口。
- 建档通过必须传 `finalLevel` 1/2/3；公示结束写 `poverty_cert`；建档不占名额。
- 机器预审仅提示、不阻断；结果 0/1/2/3；建档不预审；不要自动改状态。
- 材料白名单 pdf/doc/docx/jpg/jpeg/png，≤10MB；下载鉴权；文件名脱敏。
- 分页只允许 `GET /api/applications` 与 `GET /api/logs`，`size ≤ 100`。
- 新增表/列先写 CR + 迁移 SQL + `init.sql`，再用临时库验证。
- 改接口后同步 README、HANDOFF、项目全景图与 OpenAPI 描述（接口总数 41）。
