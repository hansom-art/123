# AGENTS.md — 项目总规约

> 本文件是根目录代理规约，适用于整个 `project-1`。
> 优先级：用户当前指令 > 本文件 > 子目录 `AGENTS.md` > `CODEBUDDY.md` > `README.md` > 历史文档。
> 子模块规约：`backend/AGENTS.md`、`frontend/AGENTS.md`、`docs/AGENTS.md`。进入对应目录前先读该目录规约。

---

## 一、项目是什么

**奖助学金评审流程管理系统**，软件工程课程设计，单人开发，Web 端，前后端分离。

核心流程：

```
学生提交申请/材料 → 辅导员审核（建档项目录入 A/B/C）→ 院系公示 → 学生提异议 → 管理员处理 → 结束公示/写认定
```

系统定位是“流程系统”，不是学生档案系统，也不是评奖评优系统。只做与评审流程直接相关的能力。

## 二、当前基线（2026-12-28）

| 项 | 值 |
| --- | --- |
| 角色 | 0 学生 / 2 辅导员 / 3 院系管理员；`role=1` 已删除 |
| 申请状态 | 5 个：0 已提交、2 待审核、3 公示中、4 已通过、5 已驳回 |
| 合法跃迁 | 6 条：0→2、2→4、2→5、5→0、4→3、3→4；异议改判补 3→5 |
| 数据表 | 14 张（含 `notification`、`project_option`，无 `review`） |
| 接口 | 61 个 |
| 页面 | 15 个 |
| 账号 / 学生 | 65 / 62 |
| 流程类型 | `project.project_type`：0 奖学金评审 / 1 建档认定（界面展示为「流程类型」） |
| 建档认定 | 老师审核时录入 `application.final_level`（1=A / 2=B / 3=C） |
| 名额 | 管理员按系**手工填写**，合计必须等于项目总名额 |
| 机器预审 | 奖学金提交时自动执行，结果仅提示，不阻断人工审核 |
| 需求基线 | `docs/需求规格说明书-v2.docx` v2.15（CR-001 至 CR-016） |

## 三、绝对不要做的事

1. **不要恢复评议小组、评议打分、去极值、状态 1、`review` 表、`role=1`**；这是已批准的需求删除。
2. **不要重跑 `backend/src/main/resources/db/init.sql` 覆盖真实库**；真实库已有手工验收数据。
3. **不要直接改 `.docx`**；先改 `.md`，再生成 docx。
4. **不要在未更新需求基线前实现新功能**；新功能先写变更单，再改需求规格，再改代码。
5. **不要引入新技术栈**：不引入 Redis、MQ、Docker、微服务、工作流引擎、AI/OCR 服务。
6. **不要把业务规则只写在前端**；状态、权限、名额、认定、脱敏必须后端兜底。
7. **不要删除 `.codebuddy`**；skills/rules 是课程交付物。
8. **不要提交真实密钥、JWT 私钥、数据库密码、真实上传材料**；数据库密码/JWT 只通过环境变量注入，`uploads/` 不入仓，演示密码 `123456` 只用于种子数据。
9. **不要伪造测试结果或扫描结果**；未实现的写成“待实施”。
10. **不要大范围重写无关模块**；一次只做用户要求的一个模块。

## 四、目录与职责

```
project-1/
├── backend/                 Spring Boot 3.2.5 + MyBatis-Plus + MySQL 8
│   └── src/main/java/com/example/scholarship/
│       ├── controller/      只做参数接收与 Result 包装
│       ├── service/         业务接口
│       ├── service/impl/    业务实现、事务、权限、状态机
│       ├── mapper/          MyBatis-Plus BaseMapper
│       ├── entity/          14 张表实体
│       ├── dto/             请求/响应模型
│       ├── common/          Result / BizException / Roles / UserContext / Dicts / MaskUtil
│       ├── config/          CORS / MyBatis-Plus / OpenAPI
│       └── interceptor/     JWT 拦截器
├── frontend/                Vue 3 + Vite 5 + Element Plus + Pinia
│   └── src/
│       ├── api/             按模块封装的请求
│       ├── views/           15 个页面（含布局页）
│       ├── router/          路由与角色守卫
│       ├── store/           登录用户状态
│       └── utils/           字典、脱敏、文件下载
├── docs/                    课程交付物与模板
├── .codebuddy/skills/       自编 skill（se-course-maintainer）
├── AGENTS.md                本文件
├── CODEBUDDY.md             历史决策与下一步摘要
├── HANDOFF.md               会话交接
└── README.md                运行/验收手册
```

## 五、启动、构建、验证

### 启动

```powershell
cd backend
.\mvnw.cmd spring-boot:run

cd ..\frontend
npm run dev
```

- 后端 8080，前端 5173，无 Vite proxy，跨域由后端 CORS 放行。
- 数据库 `scholarship`，MySQL 8，utf8mb4。

### 构建

```powershell
cd backend
.\mvnw.cmd -q -DskipTests package

cd ..\frontend
npm run build
```

### 文档审计

```powershell
python .codebuddy/skills/se-course-maintainer/scripts/audit.py
```

当前必须输出：61 接口 / 14 表 / 15 页面 / 65 账号 / 62 学生 / 31 种子申请，当前章节数字差异 0 条。

### 临时库验证

1. 复制 `init.sql`，把库名替换为 `scholarship_*_test`；
2. 用 `mysql -e "source ..."` 导入；
3. 启动 jar 到 8081；
4. 跑断言脚本；
5. 删除临时库与脚本。

**绝不碰真实库 `scholarship`。**

## 六、修改流程（必须遵守）

1. **读规约**：根 `AGENTS.md` + 目标模块 `AGENTS.md` + `HANDOFF.md` 顶部。
2. **确认现状**：涉及文档/接口数字时先跑 `audit.py`；涉及代码时先读目标 Service/Controller。
3. **需求变更**：新增/删除/修改需求，先写 `docs/需求变更说明-CR-2026-001-016.md` 的下一条 CR。
4. **需求规格**：同步 `docs/需求规格说明书-v2.md`，再生成 docx。
5. **设计/计划**：同步 `plan.md` / `research.md` / `proposal.md` / `test.md`（如涉及）。
6. **代码**：后端先改 Service，再改 Controller；前端先改 API，再改页面。
7. **测试**：至少跑构建 + 关键接口冒烟；有测试代码时跑 `mvnw test`。
8. **文档收尾**：更新 `README.md`、`HANDOFF.md`、`CODEBUDDY.md`、`docs/项目全景图.md/.svg`。
9. **审计**：重新跑 `audit.py`，当前章节数字归零。
10. **交接**：更新 `HANDOFF.md` 顶部；清理临时文件/临时库。

用户说“先审计/先给清单”时，必须停在报告，确认后才改文件。

## 七、代码与接口硬约束

- 统一返回 `Result`；业务异常用 `BizException`，由全局异常处理器转换。
- 分页只允许 `GET /api/applications`、`GET /api/logs`、`GET /api/users`（CR-2026-005 批准），`size ≤ 100`。
- 权限必须在 Service 层用 `Roles.check` / 本人/本系校验，前端隐藏按钮不算。
- 辅导员只能看**本系**；学生只能看**本人**；管理员看全院但不能审核。
- 关键写操作必须 `@Transactional`；名额、审核、异议、批量审核必须可回滚。
- 状态机 5 状态、6 条跃迁；非法跃迁返回 400，不靠前端。
- 名额手工下达：合计必须等于 `project.total_quota`；低于 `used_num` 拒绝。
- 建档通过必须录 A/B/C；奖学金通过不录等级。
- 机器预审仅提示，不阻断；不要把它写成“自动通过/自动驳回”。
- 公示/导出：姓名全显，学号 `******2102`；不返回理由、诉求等级、材料路径、联系方式。
- 文件上传：pdf/doc/docx/jpg/jpeg/png，≤10MB；下载需鉴权。

## 八、文档硬约束

- 需求规格、可行性、RePPIT、测试报告是课程交付物，必须与代码一致。
- 当前口径：3 角色、5 状态、14 表、61 接口、15 页面、65 账号/62 学生。
- 历史段落可保留旧词/旧数字，但必须标注“历史/已删除”，不能出现在当前章节。
- 旧 docx 保留为历史，不覆盖；新版本用 `-v2` 或版本号命名。
- `README` 只做运行/验收手册，不替代需求规格。
- 生成 docx：先改 `.md`，再运行 `md2docx.py`；生成后抽查段落/表格数。

## 九、模块规约索引

| 目录 | 规约 | 关键内容 |
| --- | --- | --- |
| `backend/` | `backend/AGENTS.md` | 分层、事务、权限、状态机、名额、机器预审 |
| `frontend/` | `frontend/AGENTS.md` | Vue 结构、路由守卫、API 封装、表单/表格、下载 |
| `docs/` | `docs/AGENTS.md` | 交付物基线、md→docx、审计、变更记录 |

## 十、当前未完成项

- 代码测试：没有 `backend/src/test`，前端没有测试文件；这是评分最大缺口。
- `review/` 工程评审规范：已创建（`review/README.md` + 6 份清单 + 模板 + 基线自评记录）。
- `.codebuddy/rules/`：已创建（项目/后端/前端/文档/评审 5 份规则）。
- `security/` 安全扫描报告：已创建（SAST/SCA/密钥/提示词注入四项 + 原始结果）。
- 测试代码与覆盖率报告：已创建（27 个测试类 / 225 个用例，JaCoCo 指令覆盖率 71.3%，达到 50% 线；分支 55.5%）。
- 答辩 PPT / 演示脚本：未创建。

后续补这些内容时，遵守本文件与对应模块规约，不要改动业务基线。
