---
description: 本项目总规则，所有对话默认生效：基线、禁改项、构建与文档流程
alwaysApply: true
---

# 项目总规则

- 本项目是“奖助学金评审流程管理系统”，课程设计，Web 端；不要扩展成综合平台。
- 当前基线：3 角色 / 5 状态 / 6 条跃迁 / 12 张表 / 41 接口 / 12 页面 / 65 账号 / 62 学生。
- 角色只有：0 学生、2 辅导员、3 管理员；`role=1` 已删除。
- 状态只有：0 已提交、2 待审核、3 公示中、4 已通过、5 已驳回；状态 1 已删除。
- 禁止恢复评议小组、评议打分、去极值、`review` 表或 `role=1`。
- 禁止重跑 `backend/src/main/resources/db/init.sql` 覆盖真实库 `scholarship`；真实库有手工验收数据。
- 不要直接改 `.docx`；先改 `.md`，再运行 `python .codebuddy/skills/se-course-maintainer/scripts/md2docx.py`。
- 新功能先写需求变更（`docs/需求变更说明-CR-2026-001-004.md` 顺延），再改需求规格，再改代码；不要先写代码。
- 涉及文档数字，先运行 `python .codebuddy/skills/se-course-maintainer/scripts/audit.py`；当前章节差异必须为 0。
- 构建：后端 `.\mvnw.cmd -q -DskipTests package`；前端 `npm run build`。
- 验证用临时库 `scholarship_*_test` + 8081，完成后 DROP；不要污染真实库。
- 不引入 Redis/MQ/Docker/微服务/AI 服务；新增依赖先说明理由。
- 不提交真实密钥、JWT、数据库密码；演示密码 `123456` 仅用于种子数据。
- 不确定时先读根 `AGENTS.md`、目标模块 `AGENTS.md`、`HANDOFF.md` 顶部。
