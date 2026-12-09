# Contributing

感谢关注本项目。这是一个课程项目，也欢迎把它当作一个真实的 Spring Boot + Vue 全栈示例来改进。

## 开发环境

- JDK 17
- Maven 3.9+（项目自带 `mvnw`）
- Node.js 20+ / npm
- MySQL 8.0
- Python 3.10+（仅用于 `audit.py` / `md2docx.py`，可选）

## 本地启动

### 0. 一键启动（推荐）

```powershell
.\scripts\start-dev.ps1
```

首次会提示 MySQL 密码，并自动生成固定 `JWT_SECRET` 保存到 `backend/.env.local`（已 gitignore）。

### 1. 数据库

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="<你的数据库密码>"
& 'C:\path\to\mysql.exe' -u $env:DB_USERNAME -p$env:DB_PASSWORD `
  -e "source C:/path/to/backend/src/main/resources/db/init.sql"
```

### 2. 后端

```powershell
$env:DB_PASSWORD="<你的数据库密码>"
$env:JWT_SECRET="<至少32字节随机字符串>"
cd backend
.\mvnw.cmd spring-boot:run
```

### 3. 前端

```powershell
cd frontend
Copy-Item .env.example .env.development
npm install
npm run dev
```

## 提交前检查

```powershell
# 后端测试 + 覆盖率
cd backend
.\mvnw.cmd test

# 前端构建
cd ..\frontend
npm run build

# 文档一致性
cd ..
python .codebuddy/skills/se-course-maintainer/scripts/audit.py --strict

# 安全扫描（SAST / 密钥 / 提示词）
python security/scan.py --mode all
```

要求：

- 后端测试通过，覆盖率不低于当前基线（指令 51.3%）；
- 前端构建通过；
- `audit.py` 当前章节数字差异为 0；
- 不提交 `uploads/`、`.env`、真实材料、数据库密码、JWT 密钥；
- 涉及接口/表/页面/账号数字的改动，同步 README、需求规格、HANDOFF。

## 分支与提交

- 分支：`feat/<topic>`、`fix/<topic>`、`docs/<topic>`。
- 提交信息建议使用 Conventional Commits：
  - `feat: add manual quota allocation`
  - `fix: correct material download extension`
  - `docs: update requirement baseline`
  - `test: cover auto review`
- 一个 PR 只做一件事；不要混入无关格式化。
- PR 描述写清：改了什么、为什么、影响范围、验证命令、未完成项。

## 代码规约

- 先读根目录 `AGENTS.md` 与目标模块 `AGENTS.md`；
- 后端分层、权限、状态机、事务、名额规则见 `backend/AGENTS.md`；
- 前端路由、API、表单、下载见 `frontend/AGENTS.md`；
- 评审清单见 `review/README.md`；
- 不恢复已删除的评议模块、`role=1`、状态 1；
- 不重跑 `init.sql` 覆盖真实库。

## 安全

- 发现安全问题不要开公开 Issue，按 `SECURITY.md` 私下报告；
- 新增依赖前检查许可证与已知漏洞；
- 不把真实学生姓名、学号、手机号、申请材料写进仓库。

## License

提交即表示同意以 [MIT License](LICENSE) 授权。
