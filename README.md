# 奖助学金评审流程管理系统

软件工程课程设计 · 单人开发。核心是**带公示与申诉环节的评审流程**，不是信息管理系统。

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen)
![Vue](https://img.shields.io/badge/Vue-3-42b883)
![License](https://img.shields.io/badge/License-MIT-yellow)
![Status](https://img.shields.io/badge/status-course%20demo-blue)

> **项目状态：课程 Demo / 可演示，非生产就绪。** 真实上线前需补身份、数据迁移、通知、备份与监控；见 [Open Source](#open-source) 与 `SECURITY.md`。
>
> **验收状态（2026-12-29）：用户已完成验收。** GitHub 发布按用户决定暂缓，答辩 PPT 不做；答辩演示脚本已完成（`docs/答辩演示脚本.docx`）。

- 后端：Spring Boot 3.2.5 + MyBatis-Plus 3.5.5 + MySQL 8 + JJWT 0.12.6 + BCrypt
- 前端：Vue 3 + Vite 5 + Element Plus（按需引入）+ Axios + Vue Router 4 + Pinia
- 导出：EasyExcel 3.3.4（仅在导出接口使用）
- 后端端口 **8080**，前端端口 **5173**，跨域由后端 `CorsFilter` 放开（**不配前端代理**）

---

## 一、当前进度

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| 阶段 1 | 可运行骨架 + JWT 登录 + `/me` + 前端登录/首页 | 已完成，实测通过 |
| 阶段 2 | 4 角色用户体系、项目 / 名额 / 申请 / 节假日四表、11 个业务接口、5 个页面 | **已交付，已验收** |
| 阶段 3 | 评议打分 + 辅导员审核：打分/改分、0→1、去极值均值、1→2；审核 2→4（占名额）/ 2→5（意见必填，可重提） | **已交付，已验收** |
| 阶段 4 | 公示 4→3（按项目 `publicity_days` 默认 5 个工作日、姓名全显 + 学号 `******2102`、3→4）、申诉（维持 / 改判 3→5）、Excel 导出、`operation_log` 留痕 | **已完成，已验收** |
| 阶段 5 | 建档改造：评议只服务建档、组长由辅导员任命、奖学金 0→2 直接审核、建档材料上传、认定结果回填等级 | **已完成，已验收**（5-A + 5-B，接口 32 个 / 10 张表） |
| 阶段 6 | 流程闭环：公示到期自动结束、辅导员批量审核、名额试算、项目复制 | **已完成，已验收**（接口 35 个） |
| 阶段 7 | 组织架构：系 → 班 两层；辅导员管全系、管理员管全院；名额改为**按系**下达与占用 | **已完成，已验收**（45 接口 / 12 表 / 12 页面） |
| 阶段 8 | 项目级申请表单配置：内置 5 字段 + 管理员自定义字段，建档不再要求绩点排名 | **已完成，已验收**（45 接口 / 12 表） |
| 套餐 B | 统计看板（按系/按班）、操作日志查询页、Swagger、演示数据扩容 | **已完成，已验收**（43 接口 / 13 表 / 14 页面 / 65 账号） |
| 用户导入 | 管理员从 Excel 批量导学生（账号=学号，密码 123456；已存在跳过，逐行部分成功） | **已完成，已验收** |
| 删除评议 | 删除评议小组与打分模块；建档改为老师审核并录入 A/B/C；`project.need_review` → `project_type` | **已完成，已验收**（39 接口 / 12 表 / 12 页面 / 62 学生） |
| 学生管理 | 管理员在组织架构页分页查学生、转班、停用/启用、删除无历史数据学生 | **已完成，已验收**（45 接口 / 12 表 / 12 页面） |
| 账号密码 | 本人改密、首次登录强制改密、管理员/辅导员重置密码、按班批量重置、按班批量停用/启用、学生账号独立页、看板学生数排除停用 | **已完成，已验收**（49 接口 / 12 表 / 13 页面） |
| 站内消息 | CR-2026-010：notification 表 + 6 类事件通知 + 顶栏铃铛 + 消息中心页 | **已完成，已验收**（当时 53 接口 / 13 表 / 14 页面） |
| 导出与打印 | CR-2026-011：按筛选导出、公示名单导出、审批表打印页、材料 ZIP 打包 | **已完成，已验收**（57 接口 / 13 表 / 15 页面） |
| 表单配置增强 | CR-2026-012：表单字段支持 text/textarea/number/date/select、options_json、上移/下移排序、extra_json 后端校验 | **已完成，已验收**（57 接口 / 13 表 / 15 页面） |
| 流程参数化 | CR-2026-013：项目可配公示天数（1–15，默认 5）与是否需要公示（0/1）；不公示项目审核通过直接生效 | **已完成，已验收**（当时 55 接口 / 13 表 / 15 页面） |
| 登录保护 | CR-2026-014：连续 5 次失败锁定 15 分钟；失败 3 次后启用图形验证码；成功/重置/改密清零解锁 | **已完成，已验收**（57 接口 / 13 表 / 15 页面） |
| 测试与 CI | 25 个测试类 / 211 用例；5 个 Controller 切片、并发与边界测试；CI 增加指令覆盖率 ≥50% 门禁 | **已完成**（57 接口 / 13 表 / 15 页面） |
| 可访问性与暗色主题 | 浅色/暗色/跟随系统三态切换并持久化；首屏无闪白；键盘焦点环、对比度与图标按钮语义标签 | **已完成**（57 接口 / 13 表 / 15 页面） |
| 安全与体验修复 | CR-2026-015：验证码 path 图形化 + IP/账号双维度限流 + 管理员解锁；通知 afterCommit 批量写入与分页；表格/统计/打印/文案修复；审计门禁修复 | **已完成，已验收**（57 接口 / 13 表 / 15 页面） |
| 项目选项与金额档位 | CR-2026-016：项目类别/金额档位（名称+金额，支持分档）改为管理员可维护下拉选项，项目弹窗内增删改；「项目类型」改名「流程类型」 | **已完成，已验收**（61 接口 / 14 表 / 15 页面） |
| 铃铛与申诉权限 | CR-2026-018：顶栏铃铛读取分页 `records` 显示最近 8 条；申诉改由本系辅导员查询/处理（跨系 403、管理员与学生 403），新申诉仅通知本系辅导员；`/notices` 按角色分屏 | **已完成，已验收**（61 接口 / 14 表 / 15 页面） |

> **需求基线：** `docs/需求规格说明书-v2.docx`（v2.17，含账号密码/批量操作/站内消息/导出打印/表单配置/流程参数/登录保护/安全加固/项目选项与金额档位/对外术语「异议」更名「申诉」/顶栏铃铛修复与申诉本系辅导员处理）；变更过程见 `docs/需求变更说明-CR-2026-001-018.docx`；可行性报告 v2.6 见 `docs/可行性研究报告-v2.docx`。课程交付物以此为准，README 只作运行与验收手册。
>
> 本 README 已同步到当前现状：**阶段 1–8 + 套餐 B + 学生名单导入 + 删除评议模块 + 组织架构删除 + 机器预审 + 名额手工下达 + 学生管理 + 账号密码管理 + 批量操作 + 站内消息 + 导出与打印 + 安全加固与体验修复 + 项目选项与金额档位 + 顶栏铃铛修复与申诉本系辅导员处理，共 61 个接口 / 14 张表 / 15 个页面 / 65 个账号（62 学生）**。
> 2026-12-02 删除评议（用户决策）：删除 `review` 表、评议小组/打分/完成评议 7 个接口、2 个页面、`role=1`、`is_panel/is_leader`、`application.review_score`；状态 1「评议中」取消；新增 `project.project_type`（0 奖学金 / 1 建档）与 `application.final_level`（老师录入 A/B/C）；建档流程改为 `0→2→4/5→3→4`，公示结束按 `final_level` 写认定。
> 2026-12-07 组织架构删除：新增 `DELETE /api/org/classes/{id}`（班内 0 学生）与 `DELETE /api/org/departments/{id}`（系下 0 班级 / 0 名额 / 0 辅导员），物理删除并释放唯一键；接口 39 → 41。
> 2026-12-07 机器预审（CR-2026-002）：奖学金提交时自动跑规则预审，结果仅提示；新增 `POST /api/applications/{id}/auto-review`；`application` 加 3 字段；接口 41 → 42。
> 2026-12-07 名额手工下达（CR-2026-004）：删除系统按人数分配与试算接口；管理员按系直接填名额，各系合计必须等于项目总名额；接口 42 → 41。
> 2026-12-14 学生管理（CR-2026-005）：`GET /api/users` 分页、`PUT /api/users/{id}/class` 转班、`PUT /api/users/{id}/status` 停用/启用、`DELETE /api/users/{id}` 仅无历史数据可删；`user.status` 0 正常 / 1 停用，停用后登录与旧 token 均 403；接口 41 → 45，表数不变。
> 2026-12-16 账号密码管理（CR-2026-006/007/008）：新增 `PUT /api/auth/password` 本人改密、首次登录强制改密（`user.must_change_password`）、管理员/辅导员重置密码 `PUT /api/users/{id}/password`、按班批量重置 `POST /api/users/password/reset-batch`、按班批量停用/启用 `POST /api/users/status/batch`；`user.pwd_version` 令旧 token 立即失效；新增 `/students` 学生账号页；接口 45 → 49，页面 12 → 13，表仍 12 张。
> 2026-12-21 看板口径（CR-2026-009）：看板「学生数」只统计 `role=0` 且 `status != 1` 的正常学生，停用后的历史申请、已通过数、状态分布、名额与认定仍按原口径计入；接口/页面/表数不变。
> 2026-12-21 站内消息（CR-2026-010）：新增 `notification` 表与 4 个消息接口（列表/未读数/单条已读/全部已读），6 类业务事件自动通知，顶栏铃铛 + `/notifications` 消息中心；接口 49 → 53，表 12 → 13，页面 13 → 14。
> 2026-12-21 导出与打印（CR-2026-011）：申请导出支持 `status`/`className` 筛选并带日期文件名；新增公示名单导出 `GET /api/notices/{id}/export`、材料 ZIP `GET /api/applications/{id}/materials/zip`、审批表打印页 `/print/application/:id`；接口 53 → 55，页面 14 → 15，表数不变。
> 2026-12-21 表单配置增强（CR-2026-012）：`project_field` 新增 `options_json`；自定义字段类型 text/textarea/number/date/select，下拉选项 1–20 项校验，字段上移/下移排序；提交/修改申请时后端校验 extra_json 的必填、数字、日期、选项与长度；接口/页面/表数不变。
> 2026-12-21 流程参数化（CR-2026-013）：`project` 新增 `publicity_days`（1–15，默认 5）与 `need_publicity`（0/1，默认 1）；发起公示按项目公示天数计算结束日期；`need_publicity=0` 时审核通过直接生效、不能发起公示，建档项目通过即写认定结果；接口/页面/表数不变。
> 2026-12-21 登录保护（CR-2026-014）：`user` 新增 `failed_attempts` 与 `locked_until`；连续 5 次密码错误锁定 15 分钟，失败 3 次后登录需图形验证码 `GET /api/auth/captcha`；成功登录/重置密码/改密清零并解锁；接口 55 → 56，页面 15、表 13 不变。
> 2026-12-21 测试与 CI 加固：新增 5 个 Controller `@WebMvcTest` 切片测试、JWT 拦截边界、名额并发/批量审核/公示结尾边界测试；共 25 个测试类 / 211 用例，指令覆盖率 70.6%、分支 54.8%；CI 增加指令覆盖率 ≥ 50% 门禁（分支仅报告）。
> 2026-12-21 前端可访问性与暗色主题：设计 token 支持 `html.dark` 暗色主题（浅色/深色/跟随系统三态，存 localStorage `theme`，首屏内联脚本避免闪白）；全局 `:focus-visible` 焦点环、提示文字对比度 ≥4.5:1、图标按钮补齐 `aria-label`；不引入新依赖、不改后端。
> 2026-12-23 安全加固与体验修复（CR-2026-015）：验证码字符改为点阵 SVG path（无明文 text）；登录限流 IP ≤12/分钟、账号 ≤4/分钟、验证码 IP ≤20/分钟，超限 429；新增管理员解锁接口 `PUT /api/users/{id}/unlock`（接口 56→57，用户 9→10）；通知改为事务提交后批量写入并支持分页（分页接口 3→4）；修复申请表格/我的申请详情/统计留白/打印标题/文案；手机调试改为 `start-dev.ps1 -Lan` 显式进程内开关；audit.py 基线修正且 `--strict` 对任何不一致退出 1。
> 2026-12-28 项目选项与金额档位（CR-2026-016）：新增 `project_option` 表（1 项目类别 / 2 金额档位「名称 + 金额」）与 4 个管理员接口 `GET/POST /api/project-options`、`PUT/DELETE /api/project-options/{id}`；`project` 新增 `amount_label` 保存所选档位名称快照；ProjectView 类别与金额改为下拉、弹窗内可增删改选项、「项目类型」改名「流程类型」；接口 57→61、控制器 13→14、表 13→14；测试 27 类 / 225 用例，覆盖率 71.3% / 55.5%。
> 2026-12-28 对外术语更名（CR-2026-017）：将界面、通知、操作日志与文档中的「异议」统一改称「申诉」（公示公告/公示管理/首页/消息中心/组织架构提示、后端校验与通知、操作日志动作、全部交付文档）；业务规则不变——仅学生本人可对本人公示中的申请提交申诉；内部表 `objection`、接口 `/api/objections`、类名与通知类型编码不变；接口 61 / 控制器 14 / 表 14 / 页面 15 / 账号 65 / 学生 62 / 申请 31 及测试 27 类 / 225 用例均不变。
> 2026-12-28 顶栏铃铛与申诉权限（CR-2026-018）：`LayoutView.vue` 的 `loadRecent()` 改为读取 `GET /api/notifications?page=1&size=8` 返回分页对象的 `records`（修复铃铛弹层显示「暂无消息」）；申诉查询/处理改由学生所在系辅导员（role=2）负责，`GET /api/objections` 仅返回本系、处理跨系 403，管理员与学生 403；学生提交申诉仅通知本系未停用辅导员；`/notices` 对辅导员开放且仅显示申诉处理，管理员仅显示公示批次；接口 61 / 控制器 14 / 表 14 / 页面 15 / 账号 65 / 学生 62 / 申请 31 不变；测试 27 类 / 229 用例，覆盖率 71.5% / 55.6%。
> 2026-11-23 追加：① 补 `PUT /api/applications/{id}/review-done`（单份完成评议 1→2）；② 测试账号统一为**学号登录**、班级名统一为 `计算机24-x`。
> 2026-11-25 阶段 5-A：`user.is_leader`、`project.need_review`、`project.require_poverty` 三列；新增「评议小组」接口与页面、辅导员「开始审核」0→2、完成评议限组长。
> 2026-11-25 阶段 5-B：第 10 张表 `poverty_cert`（认定结果）；建档复用 `application`（建档项目 `need_review=1`）；材料上传 `POST /api/files` 与鉴权下载；励志奖学金提交时校验「建档通过」并自动回填等级；建档审核不占名额，公示结束写认定结果。
> 2026-11-25 阶段 6（套餐 A）：公示到期**自动结束**（每天 01:00 定时 + 查询时惰性补偿，有待处理申诉的批次跳过）；辅导员**批量审核**（逐条独立事务、允许部分成功、回传失败明细）；**名额试算**（同一套 R3 算法，不落库）；**项目复制**（沿用配置与各班人数名额，已用清零，新项目未开始）。接口 32 → 35。
> 2026-11-25 阶段 7（组织架构 + 名额按系）：新增 `department` / `class_info` 两张表与「组织架构」页；**辅导员权限从本班上移到本系**（申请/审核/评议小组/名额查询），评议小组仍按班、组长班内唯一；`quota` 改为「项目 + 系」，R3 分母改手填**系人数**，名额只到系、系内分班线下决定；新增 `teacher02`（软件系）验证跨系 403。接口 35 → 41，表 10 → 12，页面 11 → 12。
> 2026-11-25 阶段 8（项目级申请表单）：新增 `project_field`（第 13 张表），每个项目自己决定学生要填什么（理由/绩点/排名/困难等级/材料 + 管理员自定义字段）；**建档项目默认只要求理由、诉求等级、证明材料**，不再要求绩点和排名；自定义字段值存 `application.extra_json`；项目详情返回 `fields`，学生端据此渲染表单。
> 2026-11-30 套餐 B：① 统计看板 `GET /api/stats/dashboard`（管理员全院 / 辅导员本系，按系与按班、名额使用率、认定 A/B/C 分布）；② 操作日志查询 `GET /api/logs`（仅管理员，动作/对象/操作人/日期筛选 + 标准分页）；③ Swagger `springdoc 2.5.0`，地址 `/swagger-ui/index.html`，支持 Bearer 鉴权调试；④ `init.sql` 演示数据扩容到 **65 账号 / 4 项目 / 31 条申请 / 37 条评议 / 6 个公示批次 / 42 条日志**。接口 41 → 43，页面 12 → 14。
> 2026-11-30 评议定位（用户决策）：**线下评议为主，系统只录入结果**；评议只对建档项目生效，奖学金走辅导员 `0→2` 直审；「评议小组」页面仅辅导员可见（管理员菜单入口移除，只读接口保留）。
> 2026-11-30 单账号评议：评议成员不再单独建 `role=1` 账号，改为**学生账号 + `user.is_panel=1`**；辅导员从本班学生中勾选成员/组长；成员可正常申请，但**不能评议本人申请**，组长不能完成本人申请的评议（批次会跳过）。接口 45 → 46。

---

## 二、环境版本

| 项目 | 版本 | 说明 |
| --- | --- | --- |
| JDK | **17**（开发验证：Amazon Corretto 17.0.14） | Spring Boot 3.x 最低要求 17 |
| Maven | 3.9+ | 项目自带 `mvnw`，无需全局安装；已装 Maven 也可直接用 `mvn` |
| Node.js | **18+**（开发验证：22.22.2） | Vite 5 要求 18+ |
| npm | 9+（开发验证：10.9.7） | `frontend/node_modules` 已安装 |
| MySQL | **8.x**（开发验证：8.0.25） | 字符集 utf8mb4 |

---

## 三、目录结构

```
.
├── README.md
├── CODEBUDDY.md                              # 插件自动加载的项目约定
├── HANDOFF.md                                # 交接总览（环境、冒烟结果、待决事项）
├── research.md / proposal.md / plan.md / test.md   # RePPIT 四文档（建档审核 + A/B/C）
├── backend/                                  # Spring Boot 后端（包名 com.example.scholarship）
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd / .mvn/                # Maven Wrapper（免装 Maven）
│   └── src/main/
│       ├── java/com/example/scholarship/
│       │   ├── ScholarshipApplication.java    # 启动类（@MapperScan）
│       │   ├── common/
│       │   │   ├── Result.java                # 统一返回体 {code,msg,data}
│       │   │   ├── PageResult.java            # 分页返回体
│       │   │   ├── BizException.java          # 业务异常（带 code）
│       │   │   ├── Roles.java                 # 角色常量 + 权限校验
│       │   │   ├── Dicts.java                 # 枚举中文文案（statusText）
│       │   │   ├── UserContext.java           # ThreadLocal 当前用户
│       │   │   └── GlobalExceptionHandler.java# 全局异常处理
│       │   ├── config/
│       │   │   ├── CorsConfig.java            # CorsFilter 显式允许 5173
│       │   │   ├── WebMvcConfig.java          # 注册 JWT 拦截器
│       │   │   ├── MybatisPlusConfig.java     # 分页插件
│       │   │   ├── OpenApiConfig.java         # Swagger 信息 + Bearer 鉴权方案
│       │   │   └── PasswordConfig.java        # BCryptPasswordEncoder Bean
│       │   ├── interceptor/JwtInterceptor.java# Bearer token 校验
│       │   ├── util/JwtUtil.java              # JWT 生成 / 解析（HS256）
│       │   ├── entity/                        # 14 张表实体（含 Department / ClassInfo / ProjectOption / ProjectField / PovertyCert / Notification）
│       │   ├── mapper/                        # 14 个 BaseMapper
│       │   ├── dto/                           # 入参与出参（共 45 个，含导出 Excel 行模型、StatsVO / OperationLogVO / StudentImportRow / ImportResultVO / NotificationVO / NoticeExportRow / CaptchaVO）
│       │   ├── service/                       # 17 个 Service：Auth / Project / Quota / Application / Notice / Objection / Export / OperationLog / File / Org / Poverty / ProjectField / Stats / User / Notification / Captcha / LoginRateLimit
│       │   │   └── impl/                      # 17 个实现类
│       │   ├── util/                          # JwtUtil / MaskUtil（学号 `******2102`）/ WorkdayUtil（5 工作日）
│       │   ├── scheduler/NoticeScheduler.java # 公示到期自动结束（每天 01:00）
│       │   └── controller/                    # 14 个 Controller，共 61 个接口
│       └── resources/
│           ├── application.yml                # 端口、数据源、JWT、日志、springdoc
│           ├── db/init.sql                    # 建库 + 14 张表 + 65 个账号（62 学生）+ 演示数据
│           └── db/migration/                  # 增量 SQL（CR-2026-010-notification.sql）
├── frontend/                                  # Vue 3 前端
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js                         # 5173；AutoImport + 按需引入；故意不配 proxy
│   └── src/
│       ├── main.js / App.vue / styles/index.css
│       ├── api/                               # request / auth / project / quota / application / notice / objection / org / poverty / file / stats / log / user / notification
│       ├── router/index.js                    # 路由 + 登录守卫 + 角色拦截
│       ├── store/user.js                      # Pinia：token / realName / role
│       ├── utils/dict.js                      # 下拉选项、标签颜色、日志对象类型
│       └── views/
│           ├── LoginView.vue                  # /login
│           ├── LayoutView.vue                 # 壳层：侧边菜单 + 顶栏（铃铛/头像下拉）
│           ├── HomeView.vue                   # /home
│           ├── ProjectView.vue                # /projects（管理员）
│           ├── QuotaView.vue                  # /quotas（管理员）
│           ├── ApplicationView.vue            # /applications（学生）
│           ├── ApplicationAdminView.vue       # /application-query（辅导员 / 管理员）
│           ├── NoticeAdminView.vue            # /notices（管理员：公示批次；辅导员：本系申诉处理）
│           ├── PublicityView.vue              # /publicity（全体：公示公告，学生提申诉）
│           ├── OrgView.vue                    # /org（管理员：系与班级 + 学生管理）
│           ├── StudentAccountView.vue         # /students（辅导员 / 管理员：学生账号、重置密码、批量操作）
│           ├── StatsView.vue                  # /stats（辅导员 / 管理员：统计看板）
│           ├── NotificationView.vue           # /notifications（全部角色：消息中心）
│           ├── PrintApplicationView.vue       # /print/application/:id（辅导员/管理员：审批表打印）
│           └── LogView.vue                    # /logs（管理员：操作日志查询）
├── review/                                    # 工程评审规范：总则 + 模块清单 + 模板 + 记录
├── docs/                                      # 可行性研究报告.docx、需求规格说明书.docx、会话记录
└── output/brief-compose/                      # 两份文档的 HTML 版
```

---

## 四、快速启动

### 0. 一键启动（推荐）

```powershell
cd C:\Users\ASUS-pc\WorkBuddy\project-1
.\scripts\start-dev.ps1
```

如果提示“禁止运行脚本”，用：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-dev.ps1
```

会打开两个 PowerShell 窗口：

- 后端：首次提示输入 MySQL 密码，自动生成并保存固定的 `JWT_SECRET` 到 `backend/.env.local`，之后不再重复输入；
- 前端：首次自动复制 `.env.example` → `.env.development`，缺少 `node_modules` 时自动 `npm install`。

手动启动见下面 1–3 节。

### 1. 初始化数据库

确认 MySQL 8 已启动。数据库密码不再写进 `application.yml`，先按 `backend/.env.example` 准备环境变量：

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="<你的数据库密码>"
```

然后执行 init.sql（PowerShell 不支持 `<` 重定向，必须用 `source`）：

```powershell
# 在项目根目录执行
& 'E:\SQL\MySQL\MySQL Server 8.0\bin\mysql.exe' -u $env:DB_USERNAME -p$env:DB_PASSWORD `
  --default-character-set=utf8mb4 `
  -e "source C:/Users/ASUS-pc/WorkBuddy/project-1/backend/src/main/resources/db/init.sql"
```

脚本会 **DROP 重建** 全部 **14 张表**，然后插入 **65 个账号**（11 个测试 + 44 个真实名单 + 10 个演示学生，全部为 **62 个学生**）、2 个系和 4 个班、**11 条项目选项（5 类别 + 6 金额档位）**、**4 个演示项目**（励志奖学金 / 建档 / 国家奖学金 / 国家助学金，含金额档位与表单配置）、**8 条名额 / 31 条申请 / 6 个公示批次 / 2 条申诉 / 41 条操作日志 / 10 条认定**、7 条节假日，末尾 `SELECT` 自检。

> 看到自检输出 `user_rows 65` 才算执行完整。如果只有建表、数据全空（表现为登录一律「用户名或密码错误」），说明脚本中途停了，直接重跑上面这条命令即可。

> 第 12 节是**套餐 B 演示数据**，整段可删；重跑 init.sql 会清空手工验收数据（`UPLOAD_DIR` 下的文件保留但数据库引用丢失）。

### 2. 后端（8080）

`application.yml` 已改为环境变量注入，**没有默认密码/默认 JWT 密钥**。启动前至少设置：

```powershell
$env:DB_PASSWORD="<你的数据库密码>"
$env:JWT_SECRET="<至少32字节的随机字符串>"
# 可选：$env:CORS_ALLOWED_ORIGINS="http://localhost:5173"
```

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

看到 `Started ScholarshipApplication in x.x seconds` 即成功。也可打包运行：

```powershell
cd backend
.\mvnw.cmd -DskipTests package
java -jar target/scholarship-backend-0.0.1-SNAPSHOT.jar
```

> 生成随机 JWT 密钥可用：`[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))`。  
> 完整变量见 `backend/.env.example`；前端 API 地址见 `frontend/.env.example`。

**Swagger（套餐 B）**：后端启动后直接访问 <http://localhost:8080/swagger-ui/index.html>，JSON 文档在 `/v3/api-docs`。文档页不需要登录；调业务接口时先 `POST /api/auth/login` 拿 token，再点右上角 **Authorize** 粘贴（只填 token，不要带 `Bearer ` 前缀，页面会自动加）。

### 3. 前端（5173）

```powershell
cd frontend
Copy-Item .env.example .env.development
npm install
npm run dev
```

浏览器打开 <http://localhost:5173> → 自动跳 `/login` → 登录后进入 `/home`，左侧菜单按角色显示。

**手机真机调试（同一 Wi-Fi，显式开启）**：默认只监听 localhost；需要手机访问时运行 `.\scripts\start-dev.ps1 -Lan`，启动脚本只在本次进程内开启 Vite 局域网监听并把当前局域网来源临时加入 CORS（不写入 `.env.local`）。手机浏览器访问 `http://<电脑局域网IP>:5173`，前端在非 localhost 访问时会自动把默认的 `localhost:8080` 切换为当前主机 IP 的 `8080`。若手机打不开，请确认 Windows 防火墙允许专用网络访问 5173/8080 端口，且手机与电脑在同一局域网。

> API 地址由 `VITE_API_BASE_URL` 控制（默认 `http://localhost:8080`）。`vite.config.js` 没有配置 proxy，跨域由后端 `CorsFilter` 处理；生产部署时把 `VITE_API_BASE_URL` 和 `CORS_ALLOWED_ORIGINS` 改成同一域名。

### 4. 在 VSCode 里跑

打开**项目根目录**（不要只打开 `backend`），开两个终端，分别执行 `cd backend && mvn spring-boot:run` 与 `cd frontend && npm run dev`。

> 前提：JDK 17、Node、MySQL 就绪。新加的 PATH 需要重启 VSCode 才能生效；重启前可用 `.\mvnw.cmd spring-boot:run` 顶替。

---

## 五、测试账号

密码均为 `123456`，`init.sql` 中存 BCrypt 密文，后端用 `BCryptPasswordEncoder.matches` 校验，**无明文入库**。

| 账号 | 姓名 | role | 角色 | 学号 | 班级 |
| --- | --- | --- | --- | --- | --- |
| `2224012101` | 李小明 | 0 | 学生 | 2224012101 | 计算机24-3 |
| `2224012102` | 王小雨 | 0 | 学生 | 2224012102 | 计算机24-3 |
| `2224022101` | 赵小刚 | 0 | 学生 | 2224022101 | 计算机24-2 |
| `2224012103` | 陈组长 | 0 | 学生 | 2224012103 | 计算机24-3 |
| `2224012104` | 刘评议 | 0 | 学生 | 2224012104 | 计算机24-3 |
| `2224012105` | 张评议 | 0 | 学生 | 2224012105 | 计算机24-3 |
| `2224012106` | 杨评议 | 0 | 学生 | 2224012106 | 计算机24-3 |
| `2224012107` | 黄评议 | 0 | 学生 | 2224012107 | 计算机24-3 |
| `teacher01` | 张老师 | 2 | 辅导员（计算机系） | — | 计算机24-1 / 24-2 / 24-3 |
| `teacher02` | 李老师 | 2 | 辅导员（软件系） | — | 软件24-1 |
| `admin01` | 刘管理员 | 3 | 院系管理员 | — | — |

> 学生 **账号 = 学号**（10 位），与真实名单同一口径；辅导员与管理员没有学号，仍用 `teacher01` / `teacher02` / `admin01` 登录。原 5 个评议账号现为普通学生账号（评议模块已删除）。
>
> **辅导员绑定「系」，不绑班**：`teacher01` = 计算机系（能看/审 24-1、24-2、24-3），`teacher02` = 软件系（用于验证跨系 403）。学生不存系，系由所在班级通过 `class_info` 反查。
>
> 另按真实名单导入 **44 名学生**（班级 `计算机24-3`，账号=学号，密码 `123456`）。加上测试学生李小明、王小雨和 5 名兼职评议成员，该班共 **51 名学生**，5 名评议成员与辅导员张老师同系。
>
> **套餐 B 追加 10 个演示学生账号**（密码 `123456`，账号=学号）：`2224022102`–`2224022107`（计算机24-2，陈嘉豪 / 林晓雨 / 周俊 / 吴倩 / 郑浩 / 孙悦）、`2224032101`–`2224032104`（软件24-1，周子涵 / 许文博 / 何静 / 罗天宇）。全校学生 **62 人**（24-3 51 + 24-2 7 + 软件24-1 4），原 5 个评议账号现为普通学生。
>
> `2224022101`（赵小刚）放在 `计算机24-2`：与主演示班同系，用于验证「同系跨班可审」；跨系隔离用 `teacher02`（软件系）验证。
>
> 角色枚举为 **0 学生 / 2 辅导员 / 3 院系管理员**（`role=1` 已随评议模块删除）。贫困等级 `1=A / 2=B / 3=C / 0=未认定`，公示/导出按最终认定等级 A→B→C，未认定最后。

---

## 六、数据库设计（14 张表）

所有表均含 `created_at`（默认当前时间）与 `deleted`（0 未删除 / 1 已删除，MyBatis-Plus 逻辑删除）。

### 6.0 组织架构（阶段 7）、申请表单配置（阶段 8）与站内消息

| 表 | 字段 | 说明 |
| --- | --- | --- |
| `notification` | user_id / type / title / content / biz_type / biz_id / read_flag(0未读 1已读) | 站内消息（CR-2026-010）；每条只属于一个用户，只能操作本人数据 |
| `project_field` | project_id / field_code / field_label / field_type / **options_json**(select 选项 JSON) / **mode**(0隐藏 1选填 2必填) / builtin / sort_no | 每个项目自己的申请表单；内置 `reason/gpa/rank/difficulty/material`，自定义字段 code 为 `c_` 前缀，类型支持 text/textarea/number/date/select |

| 表 | 字段 | 说明 |
| --- | --- | --- |
| `project_field` | project_id / field_code / field_label / field_type / **options_json**(select 选项 JSON) / **mode**(0隐藏 1选填 2必填) / builtin / sort_no | 每个项目自己的申请表单；内置 `reason/gpa/rank/difficulty/material`，自定义字段 code 为 `c_` 前缀，类型支持 text/textarea/number/date/select |

> 建档项目强制：诉求等级、证明材料必填；要求已建档的项目（励志奖学金）困难等级由系统带出，不允许配置为学生填写。
> 自定义字段值存在 `application.extra_json`（JSON），不单独建值表；需要按自定义字段检索时再拆表。

### 6.0.1 `department` / `class_info`（阶段 7）

| 表 | 字段 | 说明 |
| --- | --- | --- |
| `department` | id / name（唯一） | 系，管理员维护 |
| `class_info` | id / class_name（唯一）/ department_id | 班级挂系；学生的系由 `user.class_name` → `class_info` 反查 |

> 专业不建表：只体现在班级名（如 `计算机24-3`）。系的增改只允许管理员，读取放开给登录用户（下拉框用）。

### 6.1 `user` 用户表

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT UNSIGNED AI | 主键 |
| username | VARCHAR(50) UNIQUE | 登录账号 |
| password | VARCHAR(100) | BCrypt 密文（60 位） |
| real_name | VARCHAR(50) | 真实姓名 |
| role | TINYINT | 0 学生 / 2 辅导员 / 3 管理员 |
| student_no | VARCHAR(20) | 学号（管理员为空） |
| class_name | VARCHAR(50) | 班级（学生填；辅导员为空） |
| department_id | BIGINT | 所属系：辅导员必填（权限范围）；管理员为空；学生不填 |
| phone | VARCHAR(20) | 手机号 |


### 6.2 `project` 评审项目

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id / name / category | — | 主键、项目名称、项目类别（保存所选类别快照） |
| amount | DECIMAL(10,2) | 金额（元/人，保存所选档位金额） |
| amount_label | VARCHAR(50) | 金额档位名称快照（如 国家助学金二等）；NULL 表示未分档（CR-2026-016） |
| total_quota | INT | 全院总名额 |
| apply_start / apply_end | DATETIME | 申请起止（新建校验 start < end） |
| status | TINYINT | 0 未开始 / 1 申请中 / 2 评议中 / 3 公示中 / 4 已结束 |
| project_type | TINYINT | 0 = 奖学金项目；1 = 建档项目（老师审核并录入 A/B/C） |
| require_poverty | TINYINT | 1 = 要求已通过建档（国家励志奖学金）；与 project_type=1 互斥 |

### 6.2.1 `project_option` 项目选项（CR-2026-016 新增）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| option_type | TINYINT | 1 项目类别 / 2 金额档位 |
| label | VARCHAR(50) | 类别名称 / 档位名称（同类型未删除选项内唯一） |
| amount | DECIMAL(10,2) | 金额档位对应金额（元/人）；项目类别为空 |
| sort_no | INT | 排序号，新增为同类型最大值 + 10 |
| deleted | TINYINT | 逻辑删除 0/1；删除/修改选项不影响已有项目快照 |

> 演示种子 11 条：5 个项目类别（国家奖学金、国家励志奖学金、国家助学金、校级奖学金、家庭经济困难认定）+ 6 个金额档位（8000 / 5000 / 4500 / 3300 / 2500 / 0）。

### 6.3 `quota` 系名额（阶段 7 起按系）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| project_id + department_id | — | **组合唯一** `uk_project_department` |
| student_count | INT | 历史字段：旧版 R3 的系人数；手工下达后不再参与计算 |
| quota_num | INT | 管理员**手工填写**的下达名额 |
| used_num | INT | 已用名额；审核通过 +1、申诉改判 -1 |

> 名额只到系。系内怎么分到班由系里线下决定，系统不参与；审核通过占学生所在系的名额。

### 6.4 `application` 申请表

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| project_id / student_id | BIGINT | 项目与学生 |
| reason | VARCHAR(500) | 申请理由（是否必填由 `project_field` 决定） |
| extra_json | TEXT | 自定义字段值 JSON，如 `{"c_family_size":"5"}` |
| gpa / rank_no | DECIMAL(4,2) / INT | 绩点（0–5）、班级排名 |
| difficulty_level | TINYINT | 0 未认定 / 1 A / 2 B / 3 C |
| material_path | VARCHAR(255) | 材料相对路径，多个用逗号分隔（字段 material 未隐藏时才有值） |
| final_level | TINYINT | 老师录入的最终认定等级：1=A / 2=B / 3=C（仅建档项目） |
| auto_review_status | TINYINT | 机器预审：0 未审 / 1 通过 / 2 预警 / 3 不通过（仅奖学金） |
| auto_review_reason | VARCHAR(500) | 机器预审原因，分号分隔 |
| auto_reviewed_at | DATETIME | 机器预审时间 |
| status | TINYINT | 0 已提交 / 2 待审核 / 3 公示中 / 4 已通过 / 5 已驳回 |
| reject_reason | VARCHAR(500) | 辅导员驳回意见（仅状态 5 有值，重新提交后清空） |
| active_flag | TINYINT | 唯一性辅助列：有效=1，驳回/撤回=NULL |

**`active_flag` 设计要点**：唯一索引 `uk_stu_project_active (student_id, project_id, active_flag)`。MySQL 允许多个 NULL，因此「驳回或撤回后可重新提交」与「有效申请唯一」能同时满足，并发下也有数据库兜底。

### 6.5 `holiday` 节假日

`holiday_date`（唯一）+ `name`。阶段 2 只建表并写入 7 条种子数据，供阶段 4 公示「按项目 `publicity_days`（默认 5 个工作日）」算法读取。

### 6.6 `review` 评议打分（阶段 3 新增）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| application_id / reviewer_id | BIGINT | 申请与打分人，**组合唯一** `uk_app_reviewer`：一人一条有效分，重复提交即改分 |
| score | DECIMAL(5,2) | 分数（0–100） |

### 6.7 `notice` 公示批次（阶段 4 新增）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| project_id | BIGINT | 评审项目（一个项目同时只允许一个进行中的批次） |
| start_date / end_date | DATE | 公示起止；**end_date 由工作日算法按 project.publicity_days 生成（默认 5，跳过周末与 holiday）** |
| status | TINYINT | 0 公示中 / 1 已结束 |

`application.notice_id` 记录所属批次：发起公示时 4→3 写入，申诉改判保留，学生重新提交时清空。

### 6.8 `objection` 申诉（阶段 4 新增）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| application_id / student_id | BIGINT | 申请与提出人（只能是本人） |
| content | VARCHAR(500) | 申诉内容 |
| status | TINYINT | 0 待处理 / 1 维持原判 / 2 改判 |
| handle_opinion / handled_at | VARCHAR(500) / DATETIME | 处理意见与时间 |

### 6.9 `operation_log` 操作日志（阶段 4 新增，只增不改）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| operator_id / operator_name | BIGINT / VARCHAR(50) | 操作人 id 与姓名快照 |
| action | VARCHAR(50) | 动作，如 提交申请 / 审核通过 / 申诉改判 |
| target_type / target_id | VARCHAR(20) / BIGINT | APPLICATION / NOTICE / OBJECTION 及其 id |
| before_status / after_status | TINYINT | 变更前后状态（新建前为 NULL，撤回后为 NULL） |
| opinion | VARCHAR(500) | 意见或说明（驳回意见、认定等级、公示期等） |

日志与业务**同一事务**写入，业务回滚则日志不落库；不提供修改/删除接口，也没有查询接口，排查用 SQL。

### 6.10 `poverty_cert` 困难认定结果（阶段 5 新增，第 10 张表）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| student_id + academic_year | — | **组合唯一** `uk_student_year`；学年如 `2025-2026`，9 月及以后算新学年 |
| level | TINYINT | 认定等级：1 A / 2 B / 3 C（建档申请通过后写入） |
| source_application_id | BIGINT | 来源建档申请 id（建档复用 `application`，项目 `project_type=1`） |
| certified_at | DATETIME | 认定时间 = 公示结束时间 |

**建档不新建申请表**：建档就是一个 `project`（`project_type=1`），申请照样进 `application`，审核、公示、申诉、留痕全部复用；`poverty_cert` 只存最终认定结果。老师审核通过（2→4）时录入 `final_level`，不占名额；公示结束（3→4）才写认定结果。

材料：`application.material_path` 存逗号分隔的相对路径，物理文件在 `UPLOAD_DIR`（默认 `uploads/`，**不在 static 下，只能走鉴权下载**）。

---

## 七、角色与页面

| 路由 | 页面 | 可访问角色 | 功能 |
| --- | --- | --- | --- |
| `/login` | `LoginView` | 公开 | 登录，成功后按角色进首页 |
| `/home` | `HomeView` | 全部 | 欢迎信息、角色与班级提示、功能快捷入口（退出在顶栏） |
| `/projects` | `ProjectView` | 3 管理员 | 项目列表、新建、编辑、开始申请（0→1）、结束申请（1→4）；项目类别/金额档位下拉（名称+金额，支持分档）与弹窗内选项管理；「流程类型」区分奖学金评审/建档认定 |
| `/quotas` | `QuotaView` | 3 管理员 | 按系手工填写名额（合计必须等于总名额）→ 保存；查看已下达结果 |
| `/applications` | `ApplicationView` | 0 学生（含评议成员） | 我的申请、提交、修改（含驳回后重提）、撤回 |
| `/application-query` | `ApplicationAdminView` | 2 / 3 | 分页查询、筛选、详情；辅导员可「开始审核 / 通过 / 驳回」（建档通过必须选 A/B/C）；管理员可「导出 Excel」 |
| `/notices` | `NoticeAdminView` | 2 辅导员 / 3 管理员 | 管理员：发起公示、查看明细（姓名 + 学号 `******2102`）、结束公示、导出公示名单；辅导员：仅本系申诉处理（维持原判 / 改判，跨系 403） |
| `/publicity` | `PublicityView` | 全部 | 公示公告（姓名全显、学号 `******2102`）；学生对本人公示中的申请提申诉 |

| `/org` | `OrgView` | 3 | 组织架构：系/班增改删；学生名单导入；学生转班/停用/无历史删除 |
| `/students` | `StudentAccountView` | 2 / 3 | 学生账号：正常/已停用页签、关键词与班级筛选、单个/按班重置密码、管理员按班批量停用/启用与单个启用 |
| `/notifications` | `NotificationView` | 全部 | 消息中心：全部/未读筛选、分页、单条标已读、全部标为已读；从顶栏铃铛「查看全部」进入 |
| `/print/application/:id` | `PrintApplicationView` | 2 / 3 | 申请审批表打印页：A4 版式，加载后自动 `window.print()`，提供返回按钮；打印时隐藏操作区 |
| `/stats` | `StatsView` | 2 / 3 | 统计看板：项目切换、名额使用率、按系/按班、认定 A/B/C 分布（套餐 B） |
| `/logs` | `LogView` | 3 | 操作日志查询：动作/对象/操作人/日期筛选 + 分页（套餐 B） |

侧边菜单按 `role` 动态显示；路由 `meta.roles` 与后端 Service 层权限校验**双重把关**，前端隐藏按钮不算权限控制。

---

## 八、接口清单（61 个）

除 `POST /api/auth/login` 与 `GET /api/auth/captcha` 外，其余接口均需请求头 `Authorization: Bearer <token>`。首次登录或密码被重置后 `mustChangePassword=true`，仅放行 `/api/auth/me` 与 `/api/auth/password`。连续密码错误 5 次锁定 15 分钟；失败达到 3 次后下一次登录必须携带图形验证码（`captchaId`、`captchaCode`）。

统一返回体（成功 `code = 0`；失败时 `code` 与 HTTP 状态码一致）：

```json
{ "code": 0, "msg": "ok", "data": {} }
```

### 8.1 认证（4）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 token / realName / role / mustChangePassword；连续 5 次失败锁定 15 分钟；失败达到 3 次后需携带 `captchaId` + `captchaCode` |
| GET | `/api/auth/captcha` | 获取登录图形验证码（公开）：返回 `captchaId` 与 `image`（base64 SVG data URL）；4 位、5 分钟有效、一次性使用 |
| GET | `/api/auth/me` | 当前用户（含学号、班级、系、mustChangePassword） |
| PUT | `/api/auth/password` | 本人改密：`{oldPassword, newPassword}`；6–20 位、含字母和数字、不等同账号学号；改密清 `must_change_password` 并递增 `pwd_version` |

```json
// POST /api/auth/login 请求体
{ "username": "2224012101", "password": "123456" }

// 成功响应
{ "code": 0, "msg": "ok",
  "data": { "token": "eyJhbGciOiJIUzI1NiJ9...", "realName": "李小明", "role": 0 } }
```

失败：`400` `用户名或密码错误`（用户不存在与密码错误同一提示）；token 缺失/非法/过期：`401` `未登录，请先登录`。

### 8.2 项目（4）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/projects?category=&status=` | 登录用户 | 项目列表，倒序；出参含 `statusText`、`applyOpen` |
| POST | `/api/projects` | 3 管理员 | 新建，状态固定为 0 未开始 |
| PUT | `/api/projects/{id}` | 3 管理员 | 状态 0 可改全部字段并设为 0/1；状态 1 字段冻结，只能设 4 结束 |
| POST | `/api/projects/{id}/copy` | 3 管理员 | 复制项目：沿用类别/金额档位/金额/名额/流程开关与各班人数名额，已用清零，新项目状态 0；只需传新名称与申请起止 |

### 8.2.1 项目选项（4，CR-2026-016 新增）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/project-options?optionType=1\|2` | 3 管理员 | 选项列表，按 `sort_no`、`id` 升序；`optionType` 省略查全部，非法值 400 |
| POST | `/api/project-options` | 3 管理员 | 新增选项：`{optionType, label, amount?}`；类型 1/2；金额档位必须填 ≥0 金额，类别忽略 amount；同类型重名 400 |
| PUT | `/api/project-options/{id}` | 3 管理员 | 修改选项：`{label, amount?}`；类型沿用原值；重名/缺金额/不存在 400 |
| DELETE | `/api/project-options/{id}` | 3 管理员 | 删除选项（逻辑删除）；不存在 400；不影响已有项目的类别与档位快照 |

```json
// 新建 / 修改请求体
{
  "name": "2026 年国家励志奖学金",
  "category": "国家励志奖学金",
  "amount": 5000.00,
  "totalQuota": 5,
  "applyStart": "2026-09-01 00:00:00",
  "applyEnd": "2027-06-30 23:59:59",
  "status": 1
}
```

`applyStart` 必须早于 `applyEnd`，否则 `400` `申请开始时间必须早于截止时间`。

**申请表单配置**：项目出参带 `fields: [{code,label,type,mode,builtin,sortNo}]`；新建/修改项目时传 `fields`，`mode` 0 隐藏 / 1 选填 / 2 必填。内置 5 个 code，自定义字段不传 `code`，由服务端生成 `c_` 前缀。

### 8.3 名额（2）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/quotas/batch` | 3 管理员 | 按系手工下达 / 覆盖；各系合计必须等于项目总名额 |
| GET | `/api/quotas?projectId=` | 2 / 3 | 管理员看全部；辅导员**强制只返回本系** |

```json
// POST /api/quotas/batch 请求体
{
  "projectId": 1,
  "items": [
    { "departmentId": 1, "quotaNum": 3 },
    { "departmentId": 2, "quotaNum": 2 }
  ]
}
// 项目总名额必须为 5；已用名额大于新名额时拒绝下调。
```

### 8.4 申请（13）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/applications` | 0 学生 | 提交，落状态 0 |
| PUT | `/api/applications/{id}` | 0 学生本人 | 修改（仅状态 0 或 5；5 修改后回到 0） |
| PUT | `/api/applications/{id}/withdraw` | 0 学生本人 | 撤回（仅状态 0），逻辑删除并释放唯一性 |
| GET | `/api/applications/mine?projectId=` | 0 学生 | 我的申请 |
| GET | `/api/applications?projectId=&status=&className=&page=1&size=10` | 2 / 3 | 分页接口（三处之一，另两处是 `/api/logs`、`/api/users`）；辅导员强制本系 |
| GET | `/api/applications/{id}` | 本人 / 本班（1）/ 本系（2）/ 3 | 申请详情（出参含 `materialPaths`） |
| GET | `/api/applications/{id}/materials/{index}` | 同详情权限 | 下载第 index 个证明材料（0 起）；只按库里的路径取文件，附件名「姓名_学号后4位_序号」 |
| GET | `/api/applications/{id}/materials/zip` | 同详情权限 | 流式打包全部材料 ZIP，条目「姓名_脱敏学号_序号.扩展名」，无材料 400 |
| PUT | `/api/applications/{id}/start-review` | 2 辅导员（本系） | **开始审核 0→2** |
| POST | `/api/applications/{id}/auto-review` | 2 辅导员（本系） | 重跑机器预审（仅奖学金）；写 `auto_review_*`，结果仅提示 |
| PUT | `/api/applications/{id}/approve` | 2 辅导员（本系） | 审核通过 2→4；建档项目必须带 `{"finalLevel":1|2|3}`，奖学金项目忽略；奖学金事务内校验并占用学生所在**系**的名额（R4） |
| PUT | `/api/applications/{id}/reject` | 2 辅导员（本系） | 驳回 2→5，意见必填，释放同项目唯一性 |
| POST | `/api/applications/batch-review` | 2 辅导员（本系） | 批量审核：`{ids, action: approve/reject, reason}`；**逐条独立事务**，返回 `{successCount, failed:[{id,reason}]}`；批量驳回必须填意见 |

```json
// 学生提交
{
  "projectId": 1,
  "reason": "学习成绩优秀，家庭经济困难……",
  "gpa": 3.85,
  "rankNo": 2,
  "difficultyLevel": 2
}

// 分页响应
{ "code": 0, "msg": "ok",
  "data": { "total": 12, "page": 1, "size": 10, "records": [ { "id": 1, "realName": "李小明", "status": 0, "statusText": "已提交" } ] } }
```

`page` 默认 1，`size` 默认 10、上限 100。出参中 `statusText` / `difficultyText` 由后端统一给出，前端不重复维护字典。

**表单提交**：`POST/PUT /api/applications` 支持 `extraFields: {"c_xxx":"值"}`；后端按项目 `fields` 校验（隐藏字段一律置空、必填缺失 400、未知字段 400）；申请详情返回 `formValues: [{code,label,value}]` 供页面展示。

### 8.5 公示（4）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/notices` | 3 管理员 | 生成公示批次：项目内全部 `4 已通过` → `3 公示中`；`startDate` 可空默认今天，`endDate` 按项目 `publicity_days` 自动计算（默认 5 个工作日）；`need_publicity=0` 的项目拒绝 |
| GET | `/api/notices?projectId=` | 登录用户 | 公示列表与明细（**姓名全显、学号 `******2102`**；学生条目带 `mine` 标记） |
| PUT | `/api/notices/{id}/close` | 3 管理员 | 结束公示：`3 → 4`；存在待处理申诉时 400 |
| GET | `/api/notices/{id}/export` | 3 管理员 | 导出公示名单 Excel：项目名、公示期、姓名、脱敏学号、班级、认定等级、申请状态；文件名「项目名-公示名单-yyyyMMdd.xlsx」 |

**自动结束**：`end_date` 早于今天的批次会被自动结束（`@Scheduled` 每天 01:00 + 查询公示列表时惰性补偿，两次都幂等）。存在待处理申诉的批次**跳过**，留人工处理；自动结束同样写 `operation_log`（动作「自动结束公示」，无登录上下文时操作人记为 `system`），建档项目照常写认定结果。

```json
// POST /api/notices
{ "projectId": 1, "startDate": "2026-11-20" }
// 响应（周五发起 → 下周五结束）
{ "code": 0, "data": { "id": 1, "startDate": "2026-11-20", "endDate": "2026-11-27",
  "status": 0, "statusText": "公示中", "total": 2,
  "items": [ { "applicationId": 2, "realName": "王小雨", "studentNo": "0102",
               "finalLevel": 1, "finalLevelText": "A", "status": 3, "mine": false } ] } }
```

### 8.7 申诉（3）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/objections` | 0 学生（本人） | 提交申诉：仅公示期内、申请状态 3、同一申请只能有一条待处理 |
| GET | `/api/objections?status=` | 2 辅导员（本系） | 查询本系学生的申诉（可按 status 过滤，`created_at` 倒序）；管理员/学生调用 403 |
| PUT | `/api/objections/{id}/handle` | 2 辅导员（本系） | 处理本系学生的申诉：`result=1` 维持原判；`result=2` 改判（`3→5` 驳回、回退 1 个名额、意见写入 `reject_reason`）；跨系 403「只能处理本系学生的申诉」，管理员/学生 403 |

### 8.8 导出（1）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/applications/export?projectId=&status=&className=` | 3 管理员 | 按项目 + 可选状态/班级筛选导出 Excel（筛选口径与申请分页一致，不传状态导出该项目全部状态），按 R8 排名；**姓名全显、学号 `******2102`**；文件名「项目名-申请导出-yyyyMMdd.xlsx」；不新增敏感列 |

- 技术：EasyExcel 3.3.4（`com.alibaba:easyexcel`），流式写出，不占用文件
- 列：排名、姓名、学号、班级、评审项目、认定等级、状态；无数据时只输出表头
- 前端：`申请查询` 页选择项目并按当前筛选条件点「导出当前筛选」，以 Blob 下载；详情弹窗可「打印申请」

### 8.9 建档认定（1，阶段 5-B 新增）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/poverty/mine` | 0 学生 | 本人最近一条认定结果；未认定返回 `data: null` |

```json
{ "id": 2, "studentId": 1, "realName": "李小明", "studentNo": "2224012101",
  "className": "计算机24-3", "academicYear": "2025-2026",
  "level": 1, "levelText": "A", "certifiedAt": "2026-11-25 10:53:39" }
```

### 8.11 材料上传（1，阶段 5-B 新增）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/files` | 0 学生 | multipart 字段 `file`；白名单 pdf/doc/docx/jpg/jpeg/png，≤10MB；校验 Content-Type 与文件头魔数（不接受 octet-stream）；返回相对路径 |

### 8.12 组织架构（8，阶段 7 新增 / CR-2026-003 加删除）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/org/departments` | 登录用户 | 系列表（含班级数、canDelete、deleteBlockReason） |
| POST | `/api/org/departments` | 3 管理员 | 新增系，名称唯一 |
| PUT | `/api/org/departments/{id}` | 3 管理员 | 系改名 |
| DELETE | `/api/org/departments/{id}` | 3 管理员 | 删除空系：无班级 / 无名额 / 无辅导员；物理删除 |
| GET | `/api/org/classes?departmentId=` | 登录用户 | 班级列表（可按系过滤，含学生数） |
| POST | `/api/org/classes` | 3 管理员 | 新增班级（名称唯一 + 必须挂已存在的系） |
| PUT | `/api/org/classes/{id}` | 3 管理员 | 修改班级名称 / 归属系 |
| DELETE | `/api/org/classes/{id}` | 3 管理员 | 删除空班级：班内无学生；物理删除，可重建同名班级 |

```json
// 建档提交时带上（1-3 个）
{ "projectId": 2, "reason": "...", "gpa": 3.8, "rankNo": 2,
  "difficultyLevel": 1, "materialPaths": ["202611/1_1764xxxx_abcd.pdf"] }
```

规则：建档项目强制 1-3 个材料；奖学金项目按 `project_field.material` 配置（0 隐藏 / 1 选填 / 2 必填，默认 0）。存储目录 `backend/uploads/{yyyyMM}/`，落盘名不含原始文件名。

### 8.13 统计看板（1，套餐 B 新增）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/stats/dashboard?projectId=` | 2 辅导员（本系）/ 3 管理员（全院） | 汇总卡片 + 按系 + 按班 + 申请状态分布 |

口径（答辩需说明）：

- `projectId` 为空 = 跨项目汇总；辅导员只能看本系，学生调用返回 `403`。
- 「实际学生数」按 `user` 表实时统计；「下达时填写人数」来自 `quota.student_count`，两者分列，避免把 R3 分母当成真实人数。
- 使用率 = `used_num / quota_num`；名额为 0 时返回 `null`，前端显示 `—`。
- 认定分布取**最新学年**的 `poverty_cert`，与「认定取最近一条」的现有口径一致。
- 未在 `class_info` 登记的班级不计入按系/按班统计。

```json
// GET /api/stats/dashboard?projectId=4 返回 data 摘要
{
  "projectId": 4, "projectName": "2026 年国家助学金", "projectStatusText": "申请中",
  "summary": { "applicationTotal": 9, "approvedTotal": 0, "publicizingTotal": 4,
               "quotaTotal": 8, "quotaUsed": 4, "usageRate": 50, "studentTotal": 57 },
  "departments": [{ "departmentName": "计算机系", "studentCount": 53,
                    "declaredStudentCount": 53, "quotaNum": 7, "usedNum": 3,
                    "usageRate": 43, "applicationCount": 8, "approvedCount": 0 }],
  "classes": [{ "className": "计算机24-3", "studentCount": 51,
                "applicationCount": 5, "certA": 3, "certB": 3, "certC": 1 }],
  "statusCounts": [{ "status": 0, "statusText": "已提交", "count": 1 }]
}
```

### 8.14 操作日志（1，套餐 B 新增）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/logs` | 3 管理员 | 分页查询，`created_at` 倒序 |

参数：`page` / `size`（size 上限 100）、`action`（模糊）、`targetType`（精确：APPLICATION / NOTICE / OBJECTION / USER / DEPARTMENT / CLASS）、`operator`（操作人姓名模糊）、`targetId`、`startDate` / `endDate`（`yyyy-MM-dd`，含端点）。状态列由后端按 `targetType` 翻译成中文（`beforeStatusText` / `afterStatusText`），非状态类动作返回 `null`。

> 分页口径：全项目共四处：`GET /api/applications`、`GET /api/logs`、`GET /api/users`（`size ≤ 100`）与 `GET /api/notifications`（`size ≤ 50`，CR-2026-015 经用户批准），其余列表接口均为全量返回。

### 8.15 用户（10，含学生管理、重置密码、批量操作与解锁）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/users/import-template` | 3 管理员 | 下载学生名单模板（xlsx，只有表头） |
| POST | `/api/users/import` | 3 管理员 | 上传 Excel 导入学生（`multipart/form-data`，字段名 `file`） |
| GET | `/api/users` | 2 辅导员（本系学生）/ 3 管理员 | 账号分页：`keyword`（账号/姓名/学号模糊）、`className`、`status`、`role`（管理员可查 role=0/2）、`page`、`size`（≤100）；辅导员传 `role=2` 或跨系 403 |
| PUT | `/api/users/{id}/class` | 3 管理员 | 转班：`{"className":"计算机24-2"}`；目标班必须存在；只改 `user.class_name` |
| PUT | `/api/users/{id}/status` | 3 管理员 | 停用/启用：`{"status":1}`（0 正常 / 1 停用） |
| DELETE | `/api/users/{id}` | 3 管理员 | 删除无历史数据的学生；有申请/申诉/认定 → 400 建议停用 |
| PUT | `/api/users/{id}/password` | 2 辅导员（本系学生）/ 3 管理员 | 重置密码：`newPassword` 留空重置为 `123456`；重置后强制改密且旧 token 失效；管理员账号不可重置 |
| PUT | `/api/users/{id}/unlock` | 3 管理员 | 解锁被登录失败锁定的账号：清零 `failed_attempts`、清空 `locked_until`，写「解锁账号」日志（CR-2026-015） |
| POST | `/api/users/password/reset-batch` | 2 辅导员（本系班）/ 3 管理员 | 按班批量重置：`{"className":"计算机24-3"}`；返回重置人数；写「批量重置密码」日志 |
| POST | `/api/users/status/batch` | 3 管理员 | 按班批量停用/启用：`{"className":"计算机24-3","status":1}`；写「批量停用学生」/「批量启用学生」日志 |

规则：

- **只导学生**：账号 = 学号，密码统一 `123456`（BCrypt 入库），角色 0；
- 模板列：`学号` / `姓名` / `班级` / `手机号`（选填）；班级必须已在「组织架构」登记；
- 按 `username` 判重，已存在的账号**跳过、不覆盖**；同一个 Excel 内学号重复记为失败；
- 逐行独立事务，允许部分成功；单次 ≤500 行、文件 ≤2MB，只接受 `.xlsx` / `.xls`；
- 每个成功导入的账号写一条 `operation_log`（动作「导入学生」）；
- 学生管理只针对 `role=0`：返回 `UserVO`（id / username / realName / studentNo / className / status / statusText / failedAttempts / lockedUntil / locked / createdAt），不返回密码；管理员可在学生账号页对锁定账号点击「解锁」；
- 转班**不迁移历史**申请与认定；目标班与当前班相同时直接返回成功；
- 停用后登录与旧 token 都返回 403，启用后恢复；删除为物理删除，有历史数据返回 400；
- 4 类写操作分别写日志：学生转班 / 停用学生 / 启用学生 / 删除学生。

```json
// GET /api/users?page=1&size=10 返回 data 示例
{
  "total": 62, "page": 1, "size": 10,
  "records": [{ "id": 4, "username": "2224012103", "realName": "陈明",
                "studentNo": "2224012103", "className": "计算机24-1",
                "status": 0, "statusText": "正常", "createdAt": "2026-11-24T10:00:00" }]
}
```

```json
// POST /api/users/import 返回 data 示例
{
  "total": 4, "successCount": 1, "skippedCount": 1, "failedCount": 2,
  "skipped": [{ "rowNum": 3, "studentNo": "2224012101", "realName": "李小明",
                "reason": "账号已存在，已跳过" }],
  "failed": [{ "rowNum": 4, "studentNo": "2224999902", "realName": "测试导入乙",
               "reason": "班级「不存在班级」未在组织架构登记" }]
}
```

> 行号按 Excel 实际行号返回（表头是第 1 行）。学生列表在「组织架构」页下方「学生管理」区块（CR-2026-005），也可在班级行看学生数或用新账号登录验证。

### 8.16 站内消息（4，CR-2026-010 新增）

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/notifications?onlyUnread=0\|1&page=1&size=10` | 登录用户（仅本人） | 本人通知分页（`size ≤ 50`，返回 `PageResult`）；`onlyUnread=1` 只返回未读 |
| GET | `/api/notifications/unread-count` | 登录用户（仅本人） | 本人未读数，返回 `{"count": n}` |
| PUT | `/api/notifications/{id}/read` | 登录用户（仅本人） | 标记单条已读；他人通知 403，不存在 400 |
| PUT | `/api/notifications/read-all` | 登录用户（仅本人） | 全部标为已读，返回 `{"updated": n}` |

事件触发（业务事务内注册 afterCommit，提交后以独立事务批量写入；外层回滚不发送，发送失败只记录日志，不影响主业务事务）：
- 提交申请 → 通知学生所在系辅导员（role=2、department_id 匹配、未停用）；
- 审核通过/驳回（含批量审核每条成功项）→ 通知申请学生，驳回含项目名与原因；
- 发起公示 → 通知进入公示的学生；结束公示（手动/定时/惰性补偿）→ 通知相关学生；
- 提交申诉 → 通知学生所在系全部未停用辅导员（role=2；管理员不再收到，CR-2026-018）；申诉处理完成 → 通知提出申诉的学生。
- 消息列表 `GET /api/notifications` 按 `page/size` 分页（默认 1/10，上限 50）；单条/全部已读与分页一致。

### curl 示例

```bash
# 登录取 token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"2224012101\",\"password\":\"123456\"}"

# 带 token 查当前用户
curl http://localhost:8080/api/auth/me -H "Authorization: Bearer <token>"

# 学生查我的申请
curl "http://localhost:8080/api/applications/mine" -H "Authorization: Bearer <token>"

# 辅导员开始审核（0→2）
curl -X PUT http://localhost:8080/api/applications/1/start-review -H "Authorization: Bearer <teacher-token>"
```

Windows PowerShell 可用 `curl.exe`，引号转义写法同上（外层单引号、内部 `\"`）。

---

## 九、业务规则（答辩用）

### 9.1 状态机（Service 层校验，前端禁用按钮不算）

项目：

| 当前 | 可改到 | 说明 |
| --- | --- | --- |
| 0 未开始 | 0 / 1 | 可改字段；1 = 开始申请 |
| 1 申请中 | 1 / 4 | 字段冻结；4 = 结束申请 |
| 2 审核中 / 3 公示中 / 4 已结束 | 不可改 | 由流程自动推进 |

申请（6 条跃迁）：`0 → 2` 辅导员「开始审核」；`2 → 4` 通过（奖学金占名额，建档录入 `final_level`）；`2 → 5` 驳回（意见必填）；`5 → 0` 学生修改重提；`0 → 撤回`（逻辑删除）；`4 → 3` 管理员发起公示；`3 → 4` 结束公示；申诉改判 `3 → 5`（回退名额）。`1 评议中` 已随评议模块删除。

两条链路：

| 链路 | 路径 | 名额 / 认定 |
| --- | --- | --- |
| 建档（`project_type=1`） | `0 → 2`（老师开始审核）`→ 4/5`（通过必须录入 A/B/C）`→ 3`（公示）`→ 4`（结束，按 `final_level` 写认定） | **不占名额** |
| 奖学金（`project_type=0`） | `0`（可撤回）`→ 2`（开始审核）`→ 4/5 → 3 → 4` | 通过时占本系名额（R4） |

励志奖学金（`require_poverty=1`）提交时校验「存在 `status=4` 的建档认定」，并把认定等级写入 `difficulty_level`，学生不能自填。

### 9.2 权限矩阵

| 操作 | 0 学生 | 2 辅导员 | 3 管理员 |
| --- | --- | --- | --- |
| 登录 / `/me` / 项目列表 | ✔ | ✔ | ✔ |
| 新建 / 修改项目 | ✘ | ✘ | ✔ |
| 下达名额 | ✘ | ✘ | ✔ |
| 查询名额 | ✘ | ✔ 本系 | ✔ 全部 |
| 提交 / 修改 / 撤回申请 | ✔ 本人 | ✘ | ✘ |
| 我的申请 | ✔ | ✘ | ✘ |
| 申请分页查询 | ✘ | ✔ 本系 | ✔ 全部 |
| 申请详情 | ✔ 本人 | ✔ 本系 | ✔ 全部 |
| 开始审核 / 通过 / 驳回 / 批量审核 | ✘ | ✔ 本系 | ✘ |
| 组织架构维护 | ✘ | ✘ | ✔ |
| 发起 / 结束公示 | ✘ | ✘ | ✔ |
| 查看公示（姓名 + 学号 `******2102`） | ✔ | ✔ | ✔ |
| 提交申诉 | ✔ 本人公示中 | ✘ | ✘ |
| 查询 / 处理申诉 | ✘ | ✔ 本系 | ✘ |

越权统一返回 `403` + `无权执行该操作`；辅导员**忽略前端传入的 className**，强制按本系过滤。

### 9.3 R1 同项目不重复申请

先按 `student_id + project_id + status != 5` 查重，再由唯一索引 `uk_stu_project_active` 兜底（`DuplicateKeyException` 转成业务提示）。撤回时先把 `active_flag` 置 NULL 再逻辑删除，因此可重新提交。

### 9.4 R2 申请期校验

提交与修改都要求：项目状态 = 1 申请中，且当前时间落在 `apply_start ~ apply_end` 之间。状态 0 提示「尚未开始」，≥2 提示状态名，≥4 提示「已结束」，时间不符给出具体时间点。

### 9.5 名额手工下达（CR-2026-004）

1. 管理员按系统列出的系，直接填写每个系的名额，系统不再按人数计算；
2. **各系名额合计必须等于项目总名额**，少填/多填都 400；
3. 名额可以为 0；已用名额大于新名额时拒绝下调；
4. 覆盖式写入：同系已存在则更新，不存在则新增；
5. 旧 `quota.student_count` 仅保留历史值，不再参与计算。

### 9.6 建档认定等级录入

> 适用范围：仅建档项目（`project_type=1`）；奖学金项目不录入认定等级。

1. 只有状态 **2 待审核**的建档申请可以通过，且必须传 `finalLevel`（1=A / 2=B / 3=C），否则 400；
2. 通过时把 `finalLevel` 写入 `application.final_level`，同时 `2→4`；
3. 公示结束（`3→4`）时 `poverty_cert.level = application.final_level`，学生诉求等级 `difficulty_level` 只作展示，不再作为认定依据；
4. 批量审核不支持建档项目（无法逐份录入等级），前端会禁用勾选，后端逐条返回失败原因；
5. 旧数据没有 `final_level` 时，认定回退使用 `difficulty_level`，保证兼容。

### 9.6.1 机器规则预审（CR-2026-002）

> 仅奖学金项目；结果仅提示，不新增状态、不阻断人工审核。

1. 学生提交奖学金申请时自动执行；辅导员可在详情里「重新预审」。
2. 规则：表单必填、材料数量/扩展名、励志资格、同项目重复、按系名额。
3. 结果：`0 未审 / 1 通过 / 2 预警 / 3 不通过`；原因写 `auto_review_reason`。
4. 预警/不通过都不影响辅导员通过或驳回；前端只展示。
5. 建档项目不做机器预审，`auto_review_status=0`。

### 9.7 审核与名额上限（R4 / R6）

1. 只有状态 **2 待审核**的申请可以审核：通过 `2→4`，驳回 `2→5`；其余状态一律 400。
2. 通过时在**同一事务**内对学生所在**系**的 `quota` 行做条件更新：`used_num < quota_num` 才执行 `used_num = used_num + 1`；影响行数为 0 即「名额已用完」，整笔回滚。建档项目不占名额，也不校验 quota。
3. 未下达名额、名额为 0 时不允许通过。
4. 驳回必须填写意见（空或全空格 → 400），意见写入 `application.reject_reason`，同时 `active_flag` 置 NULL 释放「同项目唯一」限制。
5. 学生 `5→0` 重提时清空 `reject_reason` 与旧 `final_level`，需在申请期内重新审核。

### 9.8 公示期与申诉

1. 项目级批次：同一项目同时只允许一个进行中的公示；发起时项目内全部 `4` 批量转 `3`。
2. 结束日期 = 开始日**次日**起累计项目 `publicity_days`（默认 5）个工作日，跳过周六、周日与 `holiday` 表；含当天；`need_publicity=0` 时审核通过直接生效、不能发起公示。
3. 明细按 R8 排序（最终认定等级 A→B→C，未认定最后 → 学号升序），**姓名全显、学号 `******2102`**，不返回理由、诉求等级、材料路径与联系方式。
4. 申诉：本人申请、状态 `3`、公示期内、同一申请仅一条待处理；有未处理申诉时不能结束公示；仅学生所在系辅导员可查看与处理（跨系 403，管理员不处理）。
5. 处理（本系辅导员）：维持原判（申请不变）/ 改判（`3→5` 驳回、`reject_reason` 写处理意见、`used_num` 条件 `-1`，学生可修改重提）；提交申诉只通知本系未停用辅导员。
6. 导出：仅管理员，导出公示中 + 已通过，按 R8 排名，姓名全显、学号 `******2102`，不导出理由、诉求等级、材料路径、联系方式。

### 9.9 操作日志（R9）

1. 只增不改：`operation_log` 无更新、删除入口；所有写入跟业务同事务。
2. 埋点覆盖全部状态变更：提交申请、撤回、重新提交（5→0）、开始审核（0→2）、审核通过（2→4，建档附 A/B/C）、审核驳回（2→5）、发起公示（4→3 与批次创建）、结束公示（3→4 与批次关闭）、提交申诉、处理申诉（维持/改判）、申诉改判（3→5）。
3. 每条记录包含：操作人、动作、对象类型与 id、变更前后状态、意见/说明、时间。
4. 查询示例：`SELECT * FROM operation_log WHERE target_type='APPLICATION' AND target_id=1 ORDER BY id;`

### 9.10 其他

- 项目状态由管理员手动推进（不做定时任务）。
- 所有列表接口中只有 `GET /api/applications` 分页，其余返回 `List`。
- 密码错误与用户不存在返回同一提示，避免账号探测。

---

## 十、自测清单（可照点）

> 2026-12-02 起评议模块已删除：下面所有涉及「评议打分 / 评议小组 / 组长 / 完成评议」的步骤均为历史记录，不再适用；建档流程请按「阶段 5」第 4 步，由老师审核时录入 A/B/C。

### 阶段 1（登录链路）

1. `2224012101 / 123456` 登录 → 返回 `code:0`、`realName`、`role:0`，前端进 `/home` 显示「欢迎，李小明」。
2. 密码输错 → `400` `用户名或密码错误`。
3. 清空 `localStorage` 的 token 后访问 `/home` → 被守卫打回 `/login`。
4. 未带 token 请求 `/api/auth/me` → `401`，且响应带 `Access-Control-Allow-Origin: http://localhost:5173`。

### 阶段 2（业务流程）

1. `admin01` → `评审项目`：新建项目（状态「未开始」）→ 点「开始申请」→ 状态变「申请中」，学生端可选到该项目。
2. `admin01` → `名额下达`：项目总名额 3，计算机系填 2、软件系填 1 → 保存成功；合计不是 3 时保存失败。
3. `2224012101` → `我的申请`：提交申请成功；**再次提交同一项目** → 提示「你已提交过该项目的申请，请勿重复提交」。
4. `2224012101` 撤回刚提交的申请 → 列表清空 → 重新提交成功（唯一索引被释放）。
5. `2224012101` 修改申请的理由/绩点/排名/贫困等级 → 刷新后字段全部更新。
6. `teacher01` → `申请查询`：能看计算机系 24-1/24-2/24-3 的申请，看不到软件系；即使手工改 URL 传别的 `className`，结果仍限定在本系。
7. `2224012103` / `2224012101` 调 `GET /api/applications`、`GET /api/quotas` → `403` `无权执行该操作`。
8. 把项目申请截止时间改成过去 → 学生提交/修改 → `400` 提示「申请已截止，截止时间：…」。
9. `admin01` 把项目「结束申请」→ 学生再提交 → 提示「项目已结束」。

### 阶段 3（评议打分 + 辅导员审核，接口级证据见 `test.md` 与本轮冒烟）

1. `2224012103`（陈组长）登录 → 左侧出现「评议打分」菜单；其他角色登录无此菜单，直接访问 `/review` 被路由守卫拦回首页。
2. 选择项目 → 表格列出**本班**申请；对一份申请输入分数提交 → 成功；刷新后本班该项目「已提交」的申请全部变「评议中」。
3. 对同一份申请再次提交不同分数 → 展开行明细仍只有一条（改分），自己那行高亮「（我）」。
4. 不足 3 人点「完成评议」→ 提示「少于 3 人，不能完成评议」。
5. 凑齐 5 人打分后点「完成评议」→ 提示「评议完成，X 份申请已进入待审核」；评议分列显示均分（≥5 人去一个最高一个最低），「申请查询」页状态变「待审核」。
6. 用 `2224012103` 给计算机24-2 的申请打分（改 URL 参数）→ 403「只能评议本班学生的申请」。
7. `teacher01` 打开「申请查询」→ 状态「待审核」的行出现「通过 / 驳回」；其他角色看不到这两个按钮。
8. 点「通过」→ 状态变「已通过」；`admin01` 到「名额下达」查同班，已用名额 +1。
9. 把某系名额用完后继续通过 → 提示「本系名额已用完（名额 N），不能通过」。
10. 点「驳回」不填意见 → 提示「驳回必须填写意见」；填写后驳回，学生「我的申请」出现红色驳回原因。
11. 学生修改被驳回的申请重新提交 → 状态回「已提交」，驳回原因与旧评议分清空，可重新评议。
12. 接口级（单份完成评议）：`PUT /api/applications/{id}/review-done` —— 评议小组本班可调，该校验 ≥3 条打分后 1→2；重复调用提示「当前状态为『待审核』，不能完成评议」；学生/辅导员调用 403。

### 阶段 4（公示 + 申诉）

1. `admin01` → 「公示管理」发起公示 → 结束日期按项目 `publicity_days` 自动计算（默认 5 个工作日；周五发起应为下周五）。
2. 「公示公告」页显示完整姓名与学号 `******2102`；不含申请理由、贫困等级与联系方式。
3. 学生在本人的公示条目上看到「提申诉」，提交后本系辅导员（如 `teacher01`）收到「新的申诉待处理」并在 `/notices`「申诉处理」出现待处理记录（管理员不处理申诉）；重复提交被拦；点顶栏铃铛弹层应直接显示最近消息。
4. 有未处理申诉时点「结束公示」→ 提示「存在 N 条待处理申诉，不能结束公示」。
5. 处理选「改判」→ 申请变「已驳回」、名额已用 -1、学生「我的申请」显示处理意见；选「维持原判」→ 申请仍在公示中。
6. 结束公示后申请变「已通过」，学生再提申诉被拒。
7. `admin01` 在「申请查询」选中项目点「导出 Excel」→ 下载 xlsx；打开确认表头为「排名/姓名/学号/班级/评审项目/认定等级/状态」，姓名为完整姓名、学号 `******2102`。
8. 用 SQL 查 `SELECT * FROM operation_log ORDER BY id`：能看到提交、撤回、开始评议、完成评议、审核、公示、申诉等记录，含操作人与前后状态；故意失败的操作（如重复审核）不产生日志。

### 阶段 5-A（组长任命 + 开始审核，2026-11-25）

1. `teacher01` → 左侧新增「评议小组」→ 本班 5 人，陈组长标记「组长」，其余为成员。
2. 点「任命为组长」选刘评议 → 陈组长变成员、刘评议变组长；再任命回陈组长（同班唯一已生效）。
3. `2224012104`（刘评议，非组长）登录 → 「评议打分」页「完成评议」按钮禁用，悬停提示「只有评议小组组长可以提交评议结果」。
4. `admin01` 新建项目时把「评审流程」选成**辅导员审核**（奖学金）→ 学生提交 → `teacher01` 在「申请查询」看到「开始审核」→ 点击后状态变「待审核」→ 再通过并占用名额。
5. 新建项目选**班级评议**（建档）→ `teacher01` 对该项目申请调「开始审核」→ 400「该项目走班级评议」；评议小组打分正常。

### 阶段 5-B（建档闭环 + 材料 + 资格校验，2026-11-25）

1. `2224012101` → 「我的申请」：顶部提示「尚未通过家庭经济困难认定」；选「2025-2026 学年家庭经济困难认定」→ 诉求等级必选 A/B/C、必须上传材料 → 提交成功。
2. 上传 `.exe` 或超过 10MB → `400`「只支持 pdf / doc / docx / jpg / jpeg / png 格式」或「单个文件不能超过 10MB」。
3. 该学生去申请「2026 年国家励志奖学金」→ `400`「尚未通过家庭经济困难认定（建档），不能申请该项目」。
4. `teacher01` 在「申请查询」点「开始审核」→「通过」，弹窗选择认定等级 A/B/C（**不占名额**）→ `admin01` 发起并结束公示。
5. 回到「我的申请」→ 顶部变「当前认定：A（2025-2026 学年）」；再申励志奖学金 → 成功，贫困等级自动带出 A 且只读。
6. 材料下载：本人在「我的申请」点「材料1」能下载；换成 `2224012102` 打开同一申请 → 无权（403）。

### 阶段 8（申请表单配置，2026-11-25）

1. `admin01` → 新建项目 → 「申请表单」里把「绩点」「班级排名」设为**隐藏**，给「申请理由」设必填，再加一个自定义字段「家庭人口数（数字）」→ 保存。
2. 学生打开该项目 → 表单里没有绩点/排名，出现「家庭人口数」；不填理由 → 前端拦住，直接调接口 → `400` 请填写申请理由。
3. 建档项目：学生只填理由、诉求等级、材料即可提交（**不需要绩点/排名**）；提交后在详情里能看到「家庭人口数」。
4. 励志奖学金：困难等级由建档结果自动带出，表单里没有该输入项；材料按项目字段配置（默认隐藏，管理员可改为选填/必填）。
5. 自定义数字字段填 `abc` → `400`「家庭人口数」必须是数字；传未配置的字段 code → `400` 存在未定义的字段。

### 阶段 7（组织架构 + 名额按系，2026-11-25）

1. `admin01` → 左侧新增「组织架构」→ 看到 2 个系、4 个班；新增一个系 → 再新增一个班挂到该系。
2. 辅导员账号不能再建系（调接口 → 403 无权执行该操作）。
3. `teacher01`（计算机系）→「评议小组」→ 能看到本系所有班的成员，班级下拉只列本系的班；`teacher02`（软件系）任命计算机系的组长 → 403。
4. `admin01` →「名额下达」：总名额 5，计算机系填 3、软件系填 2 → 保存成功；填 4/1 时提示合计必须等于 5。
5. `teacher01` 查名额只看到计算机系的一行；`teacher02` 只看到软件系。
6. 计算机系学生提交申请 → `teacher02` 点「开始审核」→ 403「只能审核本系学生的申请」；`teacher01` 审核通过后，计算机系 `used_num` +1。

### 阶段 6（流程闭环，2026-11-25）

1. `admin01` → 「评审项目」任选一行点「复制」→ 改新名称与申请期 → 新项目状态「未开始」，类别/金额/名额/流程开关与各班人数、名额已沿用，已用名额为 0。
2. `admin01` → 「名额下达」按系填写名额 → 合计正确后点「保存名额」才落库；新名额低于已用名额时保存失败。
3. `teacher01` → 「申请查询」勾选多条「待审核」→ 「批量通过」→ 提示成功条数；勾选一条已通过的再批量驳回 → 弹窗列出失败原因（逐条事务，成功的不回滚）。
4. 批量驳回空意见 → 前端拦住；直接调接口 → `400` 批量驳回必须填写意见。
5. 发起一个开始日期在项目公示天数前（默认 5 个工作日，如 `2026-11-02`）的公示 → 打开「公示公告」→ 该批次自动变「已结束」，申请从「公示中」变「已通过」；SQL 查 `operation_log` 能看到「自动结束公示」。

### 套餐 B（统计看板 + 日志 + Swagger + 演示数据，2026-11-30）

1. 重跑 `init.sql` → `admin01` 登录 → 「统计看板」默认选中「2026 年国家助学金」：申请 9 / 待处理 5（已提交 1 + 待审核 4）/ 已通过 0 / 名额使用 4/8（50%）；按系 2 行（计算机系 58 人、软件系 4 人）；按班 4 行；`计算机24-3` 认定 A3 / B3 / C1。
2. 项目下拉切「全部项目」→ 申请 31、名额 15、已用 7；切「2026 年国家励志奖学金」→ 申请 6、名额 5、已用 2、公示中 1。
3. `teacher01` 看板只有计算机系一行（58 人、该项目 8 条申请）；`teacher02` 只有软件系（4 人、1 条、使用率 100%）；学生 `2224012102` 或 `2224012103` 直接访问 `/stats` → 403。
4. `admin01` → 「操作日志」共 41 条：对象类型选「公示批次」→ 6 条；操作人填「张老师」→ 13 条（填「刘管理员」→ 10 条）；日期 `2026-11-26`–`2026-11-27` → 4 条；翻页/每页条数正常；`teacher01` 调 `/api/logs` → 403。
5. Swagger：浏览器直接打开 <http://localhost:8080/swagger-ui/index.html>（无需登录）→ Authorize 填 `admin01` 的 token → 调 `/api/stats/dashboard` 返回 `code: 0`；`/v3/api-docs` 能看到 `/api/stats/dashboard` 与 `/api/logs`。
6. 回归既有链路：`2224012102`「我的申请」3 条（励志 / 国家奖学金 / 国家助学金各 1）；`admin01` 申请查询共 31 条；导出 Excel 与公示公告页不受影响。

### 学生名单导入（2026-11-30）

1. `admin01` →「组织架构」→「导入学生名单」→「下载模板」→ 打开确认表头为 `学号 / 姓名 / 班级 / 手机号`。
2. 填 3 行：一个新学号（班级写 `计算机24-3`）、一个已存在的学号（如 `2224012101`）、一个未登记班级 →「开始导入」→ 结果应为 总数 3 / 成功 1 / 跳过 1 / 失败 1，失败原因写明「班级未在组织架构登记」。
3. 用新学号 + `123456` 登录 → 角色「学生」；「组织架构」里该班学生数 +1；「操作日志」新增一条「导入学生」。
4. 同一个文件再导一次 → 新学号那行变成「跳过（账号已存在）」；上传 `.txt` 或超过 2MB 的 Excel → 前端/后端均提示格式或大小错误。

### 学生管理（2026-12-14，CR-2026-005）

1. `admin01` →「组织架构」→ 下方「学生管理」：默认列出 62 名学生，可按关键词/班级/状态筛选，分页正常。
2. 选一名学生点「转班」→ 选 `计算机24-2` → 保存成功；列表班级更新，该生历史申请与认定记录不变。
3. 转班时手工把班级改成不存在的名称 → `400`「目标班级不存在，请先在组织架构登记」；`teacher01` 调 `GET /api/users` → `403`。
4. 点「停用」→ 学生状态变「停用」；用该账号登录或被停用前的 token 调接口 → `403`；点「启用」后恢复登录。
5. 删除有申请记录的学生 → `400`「该学生已有申请/申诉/认定记录，不能删除；请改为“停用”」；删除无历史数据的学生 → 成功，列表 total 减 1；`operation_log` 出现「学生转班 / 停用学生 / 启用学生 / 删除学生」。

### 单账号评议（2026-11-30）

1. `teacher01` →「评议小组」：班级选 `计算机24-3`，应看到 **51 个学生**，其中 5 个标「成员/组长」；选一个未加入的学生点「加入小组」→ 变成员，再点「移出」→ 恢复未加入。
2. `2224012103 / 123456` 登录：角色标签显示「学生 · 评议小组」，左侧同时有「我的申请」「评议打分」「申请查询」。
3. 该账号申请「2026 年国家奖学金」成功；进「评议打分」看本人那一行，显示「本人申请，不可自评」；直接调 `POST /api/reviews` 打本人申请 → `400`。
4. 组长「完成评议」：对本人申请单份 `review-done` → `400`；按班批量完成会跳过本人那一份，其余正常进入「待审核」。
5. 普通学生 `2224012102` 直接调 `GET /api/applications?projectId=2` → `403`；访问 `/review` 会被路由拦回首页。

> 阶段 2 已用真实 MySQL 8.0.25 + 启动 jar 跑过 20 项冒烟；阶段 3 评议打分 16 项（`test.md`）、辅导员审核 14 项；阶段 4 公示与申诉 18 项（工作日、脱敏、改判回退等）全部通过。后端 `BUILD SUCCESS`、前端 `npm run build` 通过、启动日志 0 WARN/0 ERROR。2026-11-23 追加冒烟：单份 `review-done` 11 项（含 5 人去极值 80.00、重复调用、跨班 403、<3 条拦截）+ 学号登录 + 名额 46/1 人分配，全部通过，明细见 `HANDOFF.md` 第六节。2026-11-30 套餐 B 在临时库 `scholarship_b_test` 上跑通 35 项接口断言（看板数字、辅导员裁剪、403、日志筛选与分页、Swagger 路径、既有申请分页），`init.sql` 自检输出 65 账号 / 31 申请 / 37 评议 / 42 日志 / 10 认定。验收仍以你本人操作为准。

---

## 十一、已知限制与下一步

**刻意没做**：注册、找回密码、验证码、统计报表导出、Redis、Docker、Spring Security 完整框架。套餐 B 只做**只读看板**（不落统计表、不做图表库、不做钻取/导出）。

**各模块状态**：

| 项 | 现状 | 下一步 |
| --- | --- | --- |
| 评议模块 | **已删除（2026-12-02 用户决策）** | 删除 `review` 表、7 个接口、2 个页面、`role=1`、`is_panel/is_leader`、`review_score`；状态 1 取消；答辩算法从 4 个减为 3 个 |
| 自评拦截 | **已实现** | 成员不能评议本人申请；组长不能单份完成本人申请，批量完成跳过本人那一份 |
| 辅导员审核（2→4 / 2→5） | **已完成** | 通过占名额、驳回意见必填、重提清空旧分，均已实测 |
| `quota.used_num` | **已启用** | 审核通过时事务内条件更新 +1，超限拒绝 |
| 公示 4→3 / 结束 3→4 | **已完成** | 项目级批次、按项目 `publicity_days`（默认 5，跳过周末与 holiday）、姓名全显 + 学号 `******2102` |
| 申诉（维持 / 改判） | **已完成** | 公示期内本人提交；本系辅导员查询/处理（跨系 403，管理员不处理）；改判 3→5 并回退名额 |
| 导出 Excel | **已完成** | 管理员、公示中 + 已通过、R8 排名、姓名全显 + 学号 `******2102`；无数据只输出表头 |
| 公示姓名口径 | 姓名全显 | 2026-11-23 用户决策，与需求文档 R9（姓名 `李**`）不同，答辩需说明；学号脱敏为 `******2102` |
| 测试账号 | **已统一**（2026-11-23 / 阶段 7 / 套餐 B 调整） | 共 65 个（62 学生 + 2 辅导员 + 1 管理员）：学生账号 = 学号；`teacher01`（计算机系）/ `teacher02`（软件系）/ `admin01` 用账号名 |
| 公示到期自动结束 | **已完成（阶段 6）** | 每天 01:00 定时 + 查询时惰性补偿；有待处理申诉的批次跳过 |
| 批量审核 | **已完成（阶段 6）** | 逐条独立事务、部分成功、失败明细回传；一次最多 100 条 |
| 名额手工下达 / 项目复制 | **已完成（CR-2026-004）** | 各系手填，合计必须等于总名额；复制沿用配置与各系名额，已用清零 |
| `operation_log` | **已完成** | 9 类状态变更埋点，16 条日志实测含操作人、前后状态与意见；只增不改 |
| 阶段 5 | **已完成，已验收** | 建档复用 `application` + `poverty_cert` 存结果；组长任命、`0→2` 开始审核、材料上传/下载、励志奖学金资格校验全部落地，接口 32 / 表 10 |
| 材料存储 | 本地 `UPLOAD_DIR`（默认 `uploads/`） | 目录不进 static、不入仓；仓库内真实材料已移到私有目录；上传不提交会留孤儿文件，不做清理 |
| 建档认定时点 | 公示结束才生效 | 审核通过（2→4）不写认定结果，避免「公示被推翻但资格已发」 |
| 阶段 7 组织架构 | **已完成，已验收** | 系/班两表 + 组织架构页；辅导员按本系授权；名额按系下达与占用，系内分班由线下决定 |
| 阶段 8 申请表单 | **已完成，已验收** | `project_field`；内置 5 字段 + 自定义字段；建档不要求绩点排名；自定义值存 `extra_json` |
| 套餐 B 统计看板 | **已完成，已验收** | `GET /api/stats/dashboard`；管理员全院 / 辅导员本系；按系（名额/已用/使用率）、按班（申请/通过/认定 A/B/C）、6 状态分布；只读不落库 |
| 套餐 B 操作日志页 | **已完成，已验收** | `GET /api/logs` 仅管理员；动作/对象类型/操作人/对象 id/日期筛选；标准分页（size ≤ 100） |
| 套餐 B Swagger | **已完成** | springdoc 2.5.0；`/swagger-ui/index.html`、`/v3/api-docs`；Bearer 调试；文档页不鉴权，仅本地演示 |
| 套餐 B 演示数据 | **已完成** | `init.sql` 第 12 节：65 账号 / 4 项目 / 8 条名额 / 31 申请 / 37 评议 / 6 公示 / 2 申诉 / 42 日志 / 10 认定；重跑会清空手工数据 |
| 学生名单导入 | **已完成，已验收** | `POST /api/users/import`：账号=学号、密码 123456、只导学生；已存在跳过；逐行事务、部分成功；≤500 行/2MB |
| 组织架构删除 | **已完成，已验收** | 空班级 / 空系才可删；物理删除，释放唯一键；有学生/班级/名额/辅导员时 400；接口 39 → 41 |
| 机器规则预审 | **已完成，已验收** | 奖学金提交自动预审 + 手动重跑；结果仅提示；3 字段；接口 41 → 42 |
| 名额手工下达 | **已完成，已验收** | 删除系统计算与试算；按系手填，合计必须等于总名额；接口 42 → 41 |
| 学生管理 | **已完成，已验收** | 组织架构页内嵌：学生分页（关键词/班级/状态）、转班（只改 class_name）、停用/启用（停用后 403）、仅无历史数据可删除；接口 41 → 45 |
| 代码测试 | **已完成（指令覆盖率 71.5%）** | JUnit 5 + Mockito + JaCoCo；27 个测试类 / 229 用例；分支 55.6%，报告见 `docs/测试覆盖率报告.md` |
| 用户改密 | 不做 | 学生列表已在组织架构页（CR-2026-005），但没有改密/重置入口；账号密码固定 123456，答辩需说明 |
| 统计口径限制 | 按已登记班级 | 未在 `class_info` 登记的班级不计入；认定分布取最新学年；看板不提供导出与下钻 |
| 自定义字段检索 | 不支持 | 值存 JSON，只能展示不能按自定义字段筛选/统计；需要时拆值表 |
| 系/班维护边界 | 仅空的可删 | 班内 0 学生、系下 0 班级/0 名额/0 辅导员才可物理删除；改名不联动 `user.class_name` |

**命名与结构现状**：业务异常已统一为 `BizException`，Service 已拆成 `接口 + impl`，与 `AGENTS.md` 一致。

---

## 十二、文档产物

| 文件 | 说明 |
| --- | --- |
| `docs/可行性研究报告-v2.docx` | v2.6，9 章 9 表 |
| `docs/需求规格说明书-v2.docx` | v2.17，当前需求基线 |
| `docs/需求变更说明-CR-2026-001-018.docx` | v1.14，CR-001 至 CR-018 |
| `docs/测试报告-v2.docx` | v2.11，含 229 个单元测试与覆盖率 |
| `docs/答辩演示脚本.docx` | v1.0，答辩演示脚本（10 分钟演示流程、分步点击路径、问答口径、故障预案、5 分钟压缩版、演示数据速查） |
| `research.md` / `proposal.md` / `plan.md` / `test.md` | RePPIT 四文档：建档审核 + A/B/C + 公示认定 |
| `docs/项目全景图.svg` / `docs/项目全景图.md` | 一页式项目全景：角色、流程、数据表、接口、算法、进度 |
| `docs/会话记录-完整版.md` / `摘要版.md` | 开发过程记录（历史，保留过程） |
| `HANDOFF.md` | 交接总览：环境实况、启动方式、冒烟结果、待决事项 |
| `CODEBUDDY.md` | 项目约定与进度指针 |

## Open Source

- **License**：[MIT](LICENSE)
- **Contributing**：[CONTRIBUTING.md](CONTRIBUTING.md)
- **Security**：[SECURITY.md](SECURITY.md)
- **Code of Conduct**：[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)
- **Changelog**：[CHANGELOG.md](CHANGELOG.md)
- **Roadmap**：[ROADMAP.md](ROADMAP.md)
- **CI**：`.github/workflows/ci.yml`（后端测试、前端构建、文档审计、安全扫描）
- **配置**：`backend/.env.example`、`frontend/.env.example`；数据库密码/JWT 不写入仓库
- **状态**：课程 Demo；真实上线前需补 SSO、改密/重置、Flyway、通知、备份与监控

> 仓库中不包含真实学生材料、数据库密码、JWT 密钥；`uploads/` 已在 `.gitignore` 中。
