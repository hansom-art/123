# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| 2.3.x | ✅ |
| < 2.3 | ❌ |

## Reporting a Vulnerability

**请不要在公开 Issue 中披露安全问题。**

请优先使用 GitHub 仓库的 **Security → Advisories → Report a vulnerability** 私下报告，并附上：

- 影响版本/接口/页面；
- 复现步骤；
- 影响范围（越权、数据泄露、拒绝服务等）；
- 建议修复方式（如有）。

维护者会在确认后尽快回复，并在修复发布后再公开细节。

## 安全基线

- 数据库密码、JWT 密钥只通过环境变量注入；
- `.env`、`uploads/`、真实材料不入仓；
- 密码 BCrypt 存储；接口在 Service 层做角色 + 数据归属校验；
- 文件上传白名单 + 大小限制 + 鉴权下载；
- 公示/导出脱敏：姓名全显、学号 `******2102`；
- 生产部署必须使用 HTTPS、真实 CORS 域名、随机 JWT 密钥；
- 依赖漏洞用 `npm audit` / OWASP Dependency-Check 定期检查。

## 已知风险（课程演示版）

- 导入学生默认密码为 `123456`，真实部署应首次登录强制改密；
- 前端使用 localStorage 保存 JWT，生产建议改为 HttpOnly Cookie + 短期 token；
- 本地磁盘存储材料，生产建议 S3/MinIO + 病毒扫描；
- 开发依赖（Vite/esbuild 等）存在 dev-only 公告，生产构建不包含 dev server。

## 安全扫描

见 `security/安全扫描报告.md`（SAST、SCA、密钥扫描、提示词注入）。
