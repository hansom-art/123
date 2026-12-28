# Roadmap

> 当前版本：**v2.17 / 课程 Demo**。功能、文档、测试已闭环；下面是“开源发布 → 真实试点 → 生产化”的路线。

## 当前状态（2026-12-28）

- 3 角色 / 5 状态 / 14 表 / 61 接口 / 15 页面 / 65 账号（62 学生）
- 核心链路：申请 → 辅导员审核（建档录 A/B/C）→ 公示 → 申诉（本系辅导员处理）→ 导出；管理员可转班/停用/删除无历史学生；站内消息提醒关键事件
- 测试：27 个测试类 / 229 用例；指令覆盖率 71.5%，分支 55.6%
- 文档：需求规格 v2.17、变更说明 CR-001-018、可行性 v2.6、测试报告 v2.11、RePPIT 四件
- 安全：SAST/SCA/密钥/提示词注入报告；DB/JWT 已环境变量化
- Git：本地 `main` 已初始化，远程待配置

## P0：GitHub 发布（1 天内）

- [ ] 设置 Git 用户身份，`git commit --amend --reset-author --no-edit`
- [ ] 创建空仓库 `scholarship-review-system`（不要勾 README/license）
- [ ] `git remote add origin ...` + `git push -u origin main`
- [ ] 确认 CI 通过：后端 test/package、前端 build、audit、安全扫描
- [ ] 加仓库 Description / Topics / Release v2.17-demo
- [ ] README 截图/GIF、架构图、Demo 账号说明
- **验收**：陌生人 clone 后按 README 能启动；CI 绿。

## P1：可部署版本（1–2 周）

- [ ] `Dockerfile`（后端多阶段）+ `docker-compose`（MySQL + 后端 + 前端）
- [ ] Flyway/Liquibase 迁移；schema 与 demo seed 分离
- [ ] `.env.example` 与 compose 环境变量打通
- [ ] 健康检查（Actuator `/actuator/health`）
- [ ] 结构化日志 + 请求 trace id
- [ ] 备份/恢复脚本与一次恢复演练
- [ ] 前端 `VITE_API_BASE_URL` 生产配置；CORS 域名配置
- **验收**：`docker compose up` 可启动；重启不丢数据；备份可恢复。

## P2：真实试点 P0（2–4 周）

- [x] 修改密码、首次登录强制改密（CR-2026-006）
- [ ] 忘记密码 / 找回密码流程
- [x] 学生账号生命周期：转班、停用/启用、无历史删除、名单导入、管理员解锁（CR-2026-005/015）
- [ ] 教师账号创建/停用（当前辅导员账号仍手工维护）
- [x] 登录失败锁定、IP+账号双维度限流（CR-2026-014/015）
- [ ] JWT 短期令牌 + 刷新令牌
- [x] 站内通知：审核结果、公示开始/结束、申诉处理，事务提交后发送与分页（CR-2026-010/015）
- [ ] 通知外部渠道：邮件 / 企业微信
- [ ] 文件存储 S3/MinIO + 病毒扫描 + 容量限制
- [ ] 隐私与数据保留策略；操作日志审计
- [ ] HTTPS、Swagger 生产关闭、真实 CORS 域名
- **验收**：小范围真实用户试用 1 个评审周期；无 P0 安全问题。

## P3：工程质量与推广（持续）

- [x] 分支覆盖率 ≥50%（当前 55.5%）；Controller 切片/并发/边界测试已完成
- [x] 名额并发、批量审核独立事务等关键路径单测（CR-2026-015 前已补）
- [ ] 真实库集成测试 / 完整 E2E；前端 Vitest/Playwright
- [ ] 性能压测：导出、ZIP 打包、批量审核
- [ ] OWASP Dependency-Check / CodeQL / Dependabot
- [ ] 多学院/租户、角色层级、教师带班关系
- [ ] 名额调剂、评审委员会、回避/复核、报表
- [ ] 移动端/小程序/微信入口（可选；目前为响应式 Web，可用 `start-dev.ps1 -Lan` 做手机真机调试）
- **验收**：可支撑多学院试点；有监控、告警、回滚预案。

## 不计划做

- 恢复评议小组/打分/去极值/状态 1
- AI 自动打分、OCR 识别、外部大模型接入
- 微服务、Redis、MQ、工作流引擎（当前规模不需要）

## 下一步（下次会话第一件事）

1. 配置 Git 身份并推送 GitHub；
2. 补 Docker Compose + Flyway；
3. 或按答辩需要先做 PPT/演示脚本。
