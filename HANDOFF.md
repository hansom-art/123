# 交接说明（HANDOFF）

> 给 VSCode + CodeBuddy 续接本项目用。  
> 最近更新：**2026-12-29**（用户验收通过；CR-2026-018 顶栏铃铛修复与申诉改由本系辅导员处理；答辩演示脚本已完成；GitHub 发布暂缓、PPT 不做）

## 一、当前进度一句话

**当前基线（2026-12-29）：课程 Demo 功能闭环，用户已验收通过；61 个接口 / 14 张表 / 15 个页面 / 65 个账号（62 学生）；需求规格 v2.17；本地 `main` 已提交（最新见 `git log -1`），远程仓库按用户决定暂缓。**

## 二、当前成果

### 功能

- 3 角色：0 学生 / 2 辅导员 / 3 管理员；`role=1`、评议小组、评议打分已删除。
- 5 状态：0 已提交 / 2 待审核 / 3 公示中 / 4 已通过 / 5 已驳回；6 条跃迁。
- 申请、材料上传/鉴权下载、辅导员审核、建档 A/B/C、公示/申诉、导出、统计看板、操作日志、学生名单导入。
- 名额按系**手工下达**，各系合计必须等于项目总名额；无试算。
- 奖学金机器规则预审（CR-2026-002），仅提示、不阻断；建档不预审。
- 申诉处理（CR-2026-018）：仅学生所在系辅导员可查询/处理本系申诉（跨系 403），管理员与学生 403；新申诉仅通知本系未停用辅导员；`/notices` 对辅导员开放且仅见申诉处理；顶栏铃铛读取分页 `records` 显示最近 8 条。
- 组织架构支持删除空班级/空系（CR-2026-003）。
- 学生管理（CR-2026-005）：管理员在 `/org` 页分页查学生、转班（只改 `user.class_name`，不迁移历史）、停用/启用（停用后登录与旧 token 均 403）、仅无 application/objection/poverty_cert 记录可删除，有历史返回 400 建议停用。

### 文档

- 需求规格 v2.17：`docs/需求规格说明书-v2.docx`
- 变更说明 CR-2026-001-018：`docs/需求变更说明-CR-2026-001-018.docx`
- 可行性报告 v2.6：`docs/可行性研究报告-v2.docx`
- 测试报告 v2.11：`docs/测试报告-v2.md/.docx`
- 答辩演示脚本 v1.0：`docs/答辩演示脚本.docx`（10 分钟演示流程、分步点击路径、问答口径、故障预案、5 分钟压缩版、演示数据速查）
- RePPIT 四件：`research.md` / `proposal.md` / `plan.md` / `test.md`
- 技能实验：`docs/实验-使用与创建技能skill.docx`（含 2 张操作截图）
- 开源：`LICENSE`、`CONTRIBUTING.md`、`SECURITY.md`、`CODE_OF_CONDUCT.md`、`CHANGELOG.md`、`ROADMAP.md`、`.github/`

### 测试

- 27 个测试类 / 229 个用例，全部通过。
- JaCoCo：指令覆盖率 **71.5%**，分支 **55.6%**。
- 报告：`docs/测试覆盖率报告.md`；HTML 在 `backend/target/site/jacoco/`（构建产物，不入仓）。

### 安全与配置

- `security/安全扫描报告.md`：SAST / SCA / 密钥 / 提示词注入。
- DB 密码、JWT 密钥、CORS、前端 API 已环境变量化；`.env.local` 已 gitignore。
- 真实上传材料已移到仓库外私有目录；`uploads/` 不入仓。
- 剩余风险：导入学生默认密码 `123456`；前端 dev 依赖 5 条公告；生产需 Vite 升级评估。

### Git / 开源

- 本机已安装 Git 2.56.1。
- 本地 `main` 已初始化，含初始开源基线、启动脚本、文档提交；工作区干净。
- **远程仓库尚未配置**；提交作者目前是占位身份 `Scholarship Review System <noreply@localhost>`，推送前需改。
- `.gitignore` 为 UTF-8，已忽略 `uploads/`、`.env`、`target/`、`node_modules/`、`dist/` 等。

### 当前机器状态

- 8080 后端：**未运行**；8081 临时验证端口：空闲。
- MySQL 真实库 `scholarship` 保留：14 表 + 种子数据（65 账号 / 62 学生 / 31 申请 / 8 名额）与用户手工验收数据；不要重跑 `init.sql` 覆盖。
- 前端 `dist` 可构建；没有未提交文件。

## 三、下次直接按这个顺序

1. **GitHub 发布（暂缓）**：用户决定不发布；如后续需要：设置 Git 身份 → 创建空仓库 → `git remote add origin` → `git push -u origin main` → 确认 CI。
2. **答辩演示**：按 `docs/答辩演示脚本.docx` 演练（10 分钟版 / 5 分钟压缩版 + 问答口径 + 故障预案）；PPT 按用户决定不做。
3. **可选生产化**（非课程交付）：Docker Compose + Flyway + 健康检查 + 备份恢复；真实试点 P0（找回密码、SSO、通知、S3/MinIO、HTTPS、监控）。
4. 课程交付已完成：代码、测试、文档、验收与演示脚本收尾；无需继续开发。

详见 `ROADMAP.md`。

## 四、启动方式

```powershell
cd C:\Users\ASUS-pc\WorkBuddy\project-1
.\scripts\start-dev.ps1
```

- 首次会提示 MySQL 密码，并生成固定的 `JWT_SECRET` 保存到 `backend/.env.local`；
- 之后一键启动，不再重复输入；
- 脚本被策略拦截时：`powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-dev.ps1`。

完整手动命令见 `README.md` 第四节。

## 五、当前不要做

- 不要恢复评议小组、打分、状态 1、`review` 表、`role=1`；
- 不要重跑 `init.sql` 覆盖真实库；
- 不要提交 `.env`、`uploads/`、真实材料、数据库密码、JWT 密钥；
- 不要把课程 Demo 说成“生产可用”；
- 不要直接改 `.docx`，先改 `.md` 再生成。

---

## 历史记录（2026-11 至 2026-12，部分口径已过时）

> 以下保留开发过程，便于追溯；当前事实以本页顶部、`AGENTS.md`、需求规格 v2.17 为准。  
> 其中“评议小组 / 试算 / 按班名额 / 6 状态”等旧口径已被 CR-2026-001/004 覆盖，不要照做。

**阶段 1 已完成；阶段 2 已交付、待用户验收；阶段 3 评议打分最小闭环已交付、待用户验收（2026-11-18）。** 阶段 2 内容：`user` 表补字段并改正 4 角色枚举（6 个测试账号）、新增 `project` / `quota` / `application` / `holiday` 四张表、11 个接口（项目 3 + 名额 2 + 申请 6）、前端 5 个页面（布局 / 项目 / 名额 / 我的申请 / 申请查询）。后端编译通过，并用真实 MySQL 8.0.25 + 启动后的 jar 跑过 20 项冒烟（见第六节）。

**阶段 3 已全部完成（评议打分 + 辅导员审核）**：

- 评议：第 6 张表 `review`、3 个接口（`POST /api/reviews` 打分/改分、`GET /api/reviews` 明细、`POST /api/reviews/finish` 完成评议）；`0→1` 定为「首次打分批量推进本班该项目」；≥5 去一个最高一个最低、3–4 直接均值、<3 拦截，写 `review_score` 并批量 1→2；补 `panel02`–`panel05`（共 10 个账号）。RePPIT 四文档在根目录，真实库冒烟 16 项全绿（`test.md`）。
- 审核（2026-11-18 追加）：`application` 加 `reject_reason` 列；`PUT /api/applications/{id}/approve`（2→4，事务内条件更新 `used_num` 占用本班名额）、`PUT /api/applications/{id}/reject`（2→5，意见必填、`active_flag` 置 NULL）；学生重提（5→0）清空驳回意见与旧评议分。前端：「申请查询」加通过/驳回操作与驳回弹窗，学生「我的申请」显示驳回原因。审核冒烟 14 项全绿（见第六节）。

**阶段 4 已完成（公示 + 申诉 + 导出 + 操作日志，2026-11-18 / 11-23）**：新增 `notice` / `objection` / `operation_log` 三张表、`application.notice_id`；6 个公示申诉接口 + 1 个导出接口；5 个工作日算法（跳过周末与 holiday）+ 公示展示（姓名全显、学号 `******2102`）；前端「公示管理」「公示公告」两页与「申请查询」导出按钮。规则：项目级批次、发起时全部 4→3、结束 3→4；申诉仅公示期内本人可提、每申请一条待处理、有待处理不能结束公示；改判 3→5 并回退名额。导出用 EasyExcel 3.3.4，仅管理员，导出公示中 + 已通过，按 R8 排名，不含理由/贫困等级/材料/联系方式。操作日志覆盖 9 类状态变更，与业务同事务、只增不改，无查询接口。冒烟 18 + 6 + 日志 16 条全绿（见第六节）。

**2026-11-23 数据与口径**：导入真实名单 44 人（班级 `计算机24-3`，账号=学号）；贫困等级改为 `1=A / 2=B / 3=C / 0=未认定`，排名未认定最后；公示/导出姓名全显、学号 `******2102`；测试账号学号统一为 10 位数字。

**2026-11-23 追加完善（待验收）**：① 补 `PUT /api/applications/{id}/review-done` 单份完成评议接口，接口总数 **25 → 26**，与 `需求规格说明书` 接口表对齐（批量 `POST /api/reviews/finish` 保留，两者共用同一段去极值逻辑）；② 测试账号改为 **学号登录**、班级名统一为 `计算机24-x`（主演示班 `计算机24-3`，跨班验证班 `计算机24-2`），`init.sql` 与全部文档同步。

**阶段 5 已完成（2026-11-25，待验收）**：

- **5-A**：`user.is_leader`、`project.need_review`、`project.require_poverty` 三列；新增评议小组 2 接口 + 「评议小组」页面（辅导员任命本班组长，同班唯一）；「完成评议」收紧为**仅组长**（`POST /api/reviews/finish` 与 `PUT /api/applications/{id}/review-done` 都校验，前端按钮同步禁用）；新增 `PUT /api/applications/{id}/review-start`（辅导员「开始审核」0→2，仅 `need_review=0` 的奖学金项目）；评议接口反向前置：`need_review=0` 的项目禁止打分。
- **5-B（用户选 A 方案）**：建档**复用 `application`**，不新建申请流程；第 10 张表 `poverty_cert` 只存认定结果（学生 + 学年唯一）；建档项目审核通过**不占名额**，公示结束（3→4）才写认定；材料 `POST /api/files` 上传（白名单 + 10MB）、`GET /api/applications/{id}/materials/{index}` 鉴权下载（含本人/本班/管理员校验、防路径穿越）；励志奖学金提交时校验「建档通过」并把认定等级回填 `difficulty_level`；建档申请必须带 1–3 个材料、必须选诉求等级。
- 接口 26 → **32**，表 9 → **10**，页面 10 → **11**（`/panels`）。

**阶段 6 已完成（2026-11-25，待验收，套餐 A：流程闭环）**：① 公示到期**自动结束**（`@Scheduled` 每天 01:00 + 查询公示时惰性补偿；有待处理申诉的批次跳过，写「自动结束公示」日志，建档项目照常写认定结果）；② **批量审核** `POST /api/applications/batch-review`（逐条独立事务、允许部分成功、回传失败明细，一次最多 100 条）；③ **名额试算** `POST /api/quotas/preview`（同一套 R3 算法，不落库）；④ **项目复制** `POST /api/projects/{id}/copy`（沿用类别/金额/名额/流程开关与各班人数名额，已用清零，新项目状态 0）。接口 32 → **35**。

**阶段 7 已完成（2026-11-25，待验收，组织架构 + 名额按系）**：① 新增 `department`（系）与 `class_info`（班挂系），`user.department_id` 给辅导员绑系；② 辅导员权限从「本班」上移为**本系**（申请分页/详情/审核/驳回/批量审核/评议小组管理/名额查询），评议小组仍按班、组长班内唯一；③ `quota` 改 `(project_id, department_id)`，R3 分母改为**手填的系人数**，名额只到系、系内分班线下决定；④ 新增「组织架构」页与 6 个接口（系/班增改）；⑤ 新增 `teacher02`（软件系）用于跨系 403。表 10 → **12**，接口 35 → **41**，页面 11 → **12**，账号 54 → **55**。

**阶段 8 已完成（2026-11-25，待验收，项目级申请表单）**：新增 `project_field`（第 13 张表）配置每个项目要学生填什么（内置 reason/gpa/rank/difficulty/material + 自定义 `c_` 字段，mode 0隐藏/1选填/2必填）；建档项目强制诉求等级与材料必填、**不再要求绩点和排名**；励志奖学金的困难等级由建档结果带出（不出现输入项）；自定义字段值存 `application.extra_json`；项目新建/修改/复制都带配置，详情返回 `formValues`。接口不变（仍是 41），表 12 → **13**。

**套餐 B 已完成（2026-11-30，待验收）**：① `GET /api/stats/dashboard?projectId=` 统计看板（管理员全院 / 辅导员本系；summary + 按系 + 按班 + 6 状态分布；内存聚合、不新增 SQL、不落统计表）；② `GET /api/logs` 操作日志查询（仅管理员；动作/对象类型/操作人/对象 id/日期区间 + 标准分页，size ≤ 100）；③ springdoc 2.5.0，`/swagger-ui/index.html` + `/v3/api-docs`，Bearer 调试，文档页不鉴权；④ `init.sql` 第 12 节演示数据：**65 账号 / 4 项目 / 8 条名额 / 31 申请 / 37 评议 / 6 公示 / 2 申诉 / 42 日志 / 10 认定**。接口 41 → **43**，页面 12 → **14**，账号 55 → **65**。分页约束经用户批准扩为 `GET /api/applications` 与 `GET /api/logs` 两处。

**学生名单导入已完成（2026-11-30，待验收）**：`GET /api/users/import-template` 下载模板（学号/姓名/班级/手机号）、`POST /api/users/import` 上传 Excel；只导学生（账号=学号，密码统一 123456，角色 0）；班级必须已在组织架构登记；按 username 判重，已存在跳过不覆盖；逐行独立事务、允许部分成功；≤500 行 / ≤2MB / 仅 xlsx·xls；每个成功账号写一条「导入学生」日志。入口在「组织架构」页。接口 43 → **45**，表与页面数不变。

**评议定位已调整（2026-11-30，用户决策，只改文案与菜单）**：评议以**线下会议为主，系统只录入结果**；评议仍只对建档项目（`need_review=1`），奖学金项目 `need_review=0` 由辅导员 `0→2` 直审；「评议小组」页面改为仅辅导员可见（`/panels` roles `[2]`），管理员只读接口保留；`ProjectView` 的流程选项改为「班级评议（线下会议后录入）」，`ReviewView` / `PanelView` 提示同步。**未动表、接口与去极值算法**。

**需求基线 v2.17（2026-12-28）**：`docs/需求规格说明书-v2.docx`（3 角色 / 5 状态 / 14 表 / 61 接口 / 15 页面）与 `docs/需求变更说明-CR-2026-001-018.docx`。CR-2026-002 至 CR-2026-018 均已实施（机器预审、组织架构删除、名额手工下达、学生管理、账号密码管理、批量重置、批量停用、看板学生数口径、站内消息、导出与打印增强、表单配置增强、流程参数化、登录失败锁定与验证码、登录限流与解锁、项目选项与金额档位、对外术语「异议」更名「申诉」、顶栏铃铛修复与申诉本系辅导员处理）；RePPIT 四件、可行性 v2.6、测试报告 v2.11 已完成。

**学生管理（CR-2026-005，2026-12-14，待验收）**：`GET /api/users` 学生分页（关键词/班级/状态）、`PUT /api/users/{id}/class` 转班、`PUT /api/users/{id}/status` 停用/启用、`DELETE /api/users/{id}` 无历史删除；全部仅管理员，Service 层校验；写「学生转班 / 停用学生 / 启用学生 / 删除学生」日志；接口 41 → 45，表数不变。前端入口在 `/org` 页「学生管理」区块。临时库 `scholarship_i_test` + 8081 端到端验证通过，验证后已 DROP。

**删除评议模块（2026-12-02，用户决策，待验收）**：删除 `review` 表（13→12 表）、评议/评议小组/完成评议 7 个接口（46→39）、2 个页面（14→12）、`role=1`、`user.is_panel/is_leader`、`application.review_score`；状态 1「评议中」取消（8→6 条跃迁）；`project.need_review` 改为 `project_type`（0 奖学金 / 1 建档）；新增 `application.final_level`，建档通过时老师必须录入 A/B/C，公示结束按 `final_level` 写认定。真实库已执行迁移：`review` 已 DROP，存量状态 1 → 2，1013/1014 等已通过建档回填 final_level。

**单账号评议（历史，2026-11-30 已随模块删除）**：`user` 加 `is_panel` 列，评议成员不再建 `role=1` 账号，改为**学生账号 + `is_panel=1`**；`is_leader` 须同时 `is_panel=1`。5 个原评议账号迁为 `role=0 + is_panel=1`（陈组长保留 `is_leader=1`），学生数 57 → **62**。JWT 增加 `panel` 声明；`GET /api/panels` 改为返回本系学生 + 标志，新增 `PUT /api/panels/{userId}/member?joined=`（加入/移出），任命组长隐含加入。评议成员可正常申请；`submit` 拦截自评，`finishOne` 拦截本人申请，批量完成跳过本人那一份。接口 45 → **46**。

---

## 二、在 VSCode CodeBuddy 里怎么续接

1. VSCode 打开这个目录：`<project-root>`
2. 根目录的 `CODEBUDDY.md` 会被插件自动加载（项目约定 + 当前进度指针）。
3. 新对话第一句建议直接说：

   > 读 CODEBUDDY.md、HANDOFF.md 和 README.md，阶段 1–8 + 套餐 B 已全部完成，我们做验收：先按 README 第十节清单逐条走，再决定要不要补文档/答辩材料。
  >
  > 如果要继续加功能：先看 `README.md` 第十一节「下一步」，按优先级提，我会先列文件清单和影响面。

4. 让新会话先跑一次「现状体检」（可选，30 秒）：

  ```powershell
  cd backend; mvn -q -DskipTests compile
  cd ..\frontend; npm run build
  ```

  两条都通过说明基线没问题；`8080` 只保留一个后端进程（IDE 里的 `spring-boot:run` 与手起 jar 会抢端口）。

5. 需要翻历史细节（某次为什么这么改、某条命令输出了什么）时，`@docs/会话记录-完整版.md` 再问。

---

## 三、环境实况（本机已验证）

| 项 | 实际值 | 备注 |
|---|---|---|
| JDK | Amazon Corretto **17.0.14** | `java -version` 可用 |
| Maven | **3.9.9 已装本机** | `<MAVEN_HOME>`，`MAVEN_HOME` 与用户 PATH 已配好；项目另带 `mvnw` 作免安装备选 |
| Node / npm | **v22.22.2 / 10.9.7** | `frontend/node_modules` 已装好 |
| MySQL | **8.0.25**，路径 `E:\SQL\MySQL\MySQL Server 8.0` | 未加进 PATH，需用全路径调用 |
| 数据库账号 | 本机 `root` + 本地密码 | 密码由 `DB_PASSWORD` 环境变量注入，不写进 `application.yml` |
| 已建库 | `scholarship`（utf8mb4_general_ci） | **14 张表** + **65 个账号（62 学生）** + 2 个系 / 4 个班 + **4 个项目** + **11 条项目选项** + 演示数据（`init.sql` 为文档计数基线；真实库另有验收期新增的手工项目与账号数据，以库内为准） |

> 启动前设置 `$env:DB_PASSWORD`、`$env:JWT_SECRET`；变量清单见 `backend/.env.example`。
>
> Maven 的 `MAVEN_HOME` / PATH 写在**用户级**环境变量（HKCU Environment），不影响系统。已开着的 VSCode 要重启才会读到新 PATH；重启前用 `.\mvnw.cmd spring-boot:run` 也能跑。

---

## 四、启动方式

```bash
# 建库（本机已执行过，重跑会 DROP 重建全部 12 张表）
"E:\SQL\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p123456 < backend/src/main/resources/db/init.sql

# 后端 8080（本机已装 Maven 3.9.9；换机器可用 mvnw）
cd backend && mvn spring-boot:run

# 前端 5173（node_modules 已就绪）
cd frontend && npm run dev
```

测试账号（密码均 `123456`，共 **11 个**，学生**账号=学号**）：学生 `2224012101` 李小明 / `2224012102` 王小雨 / `2224012103` 陈组长（计算机24-3）、`2224022101` 赵小刚（计算机24-2，同系跨班）；`2224012104`–`2224012107` 也是普通学生（原评议账号）；辅导员 `teacher01` 张老师（**计算机系**）、`teacher02` 李老师（**软件系**）；管理员 `admin01` 刘管理员。辅导员与管理员没有学号，仍用账号名登录。

另按真实名单导入 **44 名学生**（班级 `计算机24-3`）：账号 = 学号（如 `2224012001`），密码 `123456`，角色 0；已写入 `init.sql`，重建库即生效。加上测试学生与 5 个原评议账号，`计算机24-3` 共 **51 名学生**（`user` 表合计 65 条）。

> PowerShell 里 `<` 重定向不可用，建库改用（在项目根目录执行）：
> `& "E:\SQL\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p123456 --default-character-set=utf8mb4 -e "source backend/src/main/resources/db/init.sql"`

---

## 五、已交付文件（后端源文件 + 前端 15 个页面 + 3 份 docx + RePPIT 四文档 + 交接文档）

**后端** `backend/`，包名 `com.example.scholarship`

| 文件 | 作用 |
|---|---|
| `ScholarshipApplication.java` | 启动类 |
| `common/Result.java` | 统一返回体 `{code,msg,data}`，`code=0` 成功 |
| `common/BizException.java` | 业务异常，带 code + msg（原 `BusinessException` 已改名） |
| `common/GlobalExceptionHandler.java` | 全局异常：业务异常 / 参数校验 / JSON 解析失败 / 405 / 404 / 兜底 500 |
| `common/UserContext.java` | ThreadLocal 存当前登录用户，`afterCompletion` 清理 |
| `common/Roles.java` / `Dicts.java` / `PageResult.java` | 角色常量与 403/401 校验 / 枚举中文文案 / 分页返回体（阶段 2） |
| `config/CorsConfig.java` | **CorsFilter 显式允许 5173**（不依赖前端代理） |
| `config/WebMvcConfig.java` | 注册 `JwtInterceptor`，只放行 `POST /api/auth/login` |
| `config/PasswordConfig.java` | `BCryptPasswordEncoder` Bean |
| `config/MybatisPlusConfig.java` | 分页插件（阶段 2） |
| `util/JwtUtil.java` | jjwt 0.12.6，HS256，subject=用户 id，claims 带 username/realName/role |
| `interceptor/JwtInterceptor.java` | 解析 Bearer token → 校验 → 写入 UserContext；失败返回 401 JSON |
| `entity/`（12 个） | User / Project / ProjectField / Quota / Application / Holiday / Notice / Objection / OperationLog / PovertyCert / Department / ClassInfo |
| `mapper/`（12 个） | 各表 `BaseMapper`，含 `ProjectFieldMapper`（配置按整体覆盖、物理删除旧行） |
| `dto/`（45 个） | Login x2、CaptchaVO、UserInfo、Project x3、ProjectField x2、Quota x2、Application x5（含 ApproveRequest）、Notice x3、Objection x3、ApplicationExportRow、NoticeExportRow、NotificationVO、PovertyCertVO、DepartmentVO / ClassVO / OrgSaveRequest、BatchReview x2、FormValueVO、StatsVO / OperationLogVO、StudentImportRow / ImportResultVO |
| `service/` + `service/impl/`（14 组） | Auth / Project / ProjectField / Quota / Application / Notice / Objection / Export / OperationLog / Poverty / File / Org / Stats / User，全部「接口 + impl」分层 |
| `util/` | JwtUtil / MaskUtil（学号 `******2102`）/ WorkdayUtil（5 个工作日）/ **AcademicYearUtil（学年换算）** |
| `controller/`（14 个，共 61 接口） | Auth(4) / Project(4) / **ProjectOption(4，CR-2026-016)** / Quota(2，手工下达) / Application(14，加机器预审与材料 ZIP) / Notice(4，加公示名单导出) / Objection(3) / Poverty(1) / File(1) / Org(8) / Stats(1) / OperationLog(1) / User(10，导入 + 学生管理 + 密码/批量 + 解锁) / Notification(4，站内消息) |
| `scheduler/NoticeScheduler.java` | 公示到期自动结束，`@Scheduled(cron = "0 0 1 * * ?")`；启动类加了 `@EnableScheduling` |
| `pom.xml` | `com.alibaba:easyexcel:3.3.4`（导出）+ **`org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0`（套餐 B Swagger）** |
| `resources/db/init.sql` | 建库 + **14 张表** + **65 个账号（62 学生）** + 2 个系 / 4 个班 + **11 条项目选项** + **4 个演示项目（含 amount_label）** + 演示数据（8 名额 / 31 申请 / 6 公示 / 2 申诉 / 41 日志 / 10 认定），可整段执行；`db/migration/` 放增量 SQL（CR-2026-010/012/013/014/016） |
| `resources/application.yml` | 端口 8080、数据源、JWT、multipart 10MB、`app.upload-dir: uploads`、**springdoc 路径** |
| `config/OpenApiConfig.java` | Swagger 文档信息 + Bearer JWT 鉴权方案（套餐 B） |
| `util/AcademicYearUtil.java` | 学年换算（9 月及以后算新学年），认定结果按学年唯一 |
| `mvnw` / `mvnw.cmd` / `.mvn/wrapper/maven-wrapper.properties` | Maven Wrapper（only-script 类型），免装 Maven |

**前端** `frontend/`（Vue 3 + Vite 5 + Element Plus 按需引入）

| 文件 | 作用 |
|---|---|
| `vite.config.js` | 端口 5173；AutoImport + Components 按需引入；**故意不配 proxy** |
| `src/main.js` | 挂载 Pinia / Router / 全局样式 |
| `src/api/request.js` | axios 封装：请求头自动带 token、`code!=0` 抛错、**401 清 token 并 `location.replace('/login')`** |
| `src/api/auth.js` | `login()`、`getMe()` |
| `src/api/project.js` / `quota.js` / `application.js` | 项目 / 名额 / 申请 API 封装 |
| `src/api/stats.js` / `log.js` | 统计看板 / 操作日志查询 API（套餐 B） |
| `src/api/user.js` | 学生名单模板下载 / Excel 导入 / 学生分页 / 转班 / 停用启用 / 删除 API |
| `src/api/panel.js` | 评议成员列表 / 加入移出 / 任命组长（2026-11-30 改为学生账号） |
| `src/router/index.js` | 11 个路由（含登录）；登录守卫 + `meta.roles` 角色拦截 |
| `src/store/user.js` | Pinia 存 token / realName / role / className |
| `src/utils/dict.js` | 下拉选项、标签颜色、日志对象类型（状态文案以后端 statusText 为准） |
| `src/views/LoginView.vue` | 用户名 + 密码 + 登录按钮 |
| `src/views/HomeView.vue` | 「欢迎，{realName}」+ 角色提示 + 功能快捷入口 |
| `src/views/LayoutView.vue` | 侧边菜单布局，按角色显示（阶段 2） |
| `src/views/ProjectView.vue` / `QuotaView.vue` | 管理员：项目维护 / 名额下达（阶段 2） |
| `src/views/ApplicationView.vue` / `ApplicationAdminView.vue` | 学生我的申请（含驳回原因）/ 管理端申请查询（含辅导员通过·驳回） |
| `src/views/NoticeAdminView.vue` / `PublicityView.vue` | 公示管理（发起/结束/申诉处理）/ 公示公告（脱敏、学生提申诉）（阶段 4 新增） |
| `src/api/file.js` / `poverty.js` | 材料上传/下载、认定结果查询 API（阶段 5-B 新增） |
| `src/views/OrgView.vue` + `src/api/org.js` | 组织架构页（系/班增改删 + 学生名单导入 + 学生管理区块）与 API |
| `src/views/StatsView.vue` / `LogView.vue` | 统计看板（项目切换、名额使用率、按系/按班、认定分布）/ 操作日志查询（套餐 B 新增） |
| `src/api/notice.js` / `objection.js` | 公示与申诉 API 封装（阶段 4 新增） |
| `src/styles/index.css`、`App.vue`、`index.html`、`package.json` | 基础壳 |

**文档** `docs/`

- `可行性研究报告.docx`（9 章 7 表，约 3300 字）
- `需求规格说明书.docx`（9 章 12 表，约 3800 字）

**RePPIT 四文档**（根目录，评议打分功能的课程作业产物，**勿删**）

| 文件 | 内容 |
|---|---|
| `research.md` | 调研：规则解读、歧义点结论、候选方案对比 |
| `proposal.md` | 方案：review 表 DDL、3 接口定义、去极值算法、权限矩阵、事务设计 |
| `plan.md` | 计划：4 里程碑、17 项任务、12 条验收标准 |
| `test.md` | 测试：真实 MySQL 冒烟 16 项用例全绿（F1–F7 / P1–P8 / E1–E5） |

另有一页式全景图（答辩/汇报可投屏）：`docs/项目全景图.svg` + `docs/项目全景图.md`（角色、流程、状态机、14 表、61 接口、3 个答辩算法/规则、进度）。

**交接文件**（为 VSCode CodeBuddy 续接而新增）

| 文件 | 作用 |
|---|---|
| `CODEBUDDY.md` | 插件自动加载的项目约定 + 进度指针（精简，勿写长） |
| `HANDOFF.md` | 本文件，交接总览 |
| `docs/会话记录-摘要版.md` | 仅用户指令 + 助手回复，约 2.2 万字，可直接粘进对话框 |
| `docs/会话记录-完整版.md` | 含每次工具调用与输出片段，约 13 万字，按需 `@` 引用 |
| `.workbuddy/tools/export_session_md.py` | 导出脚本，随时可重新生成上面两份记录 |

---

## 六、实测结果（阶段 1 验收依据）

| 场景 | 实际响应 |
|---|---|
| `POST /api/auth/login` stu01/123456 | `200` `{"code":0,"msg":"ok","data":{"token":"eyJ…","realName":"李小明","role":0}}` |
| `GET /api/auth/me` 带 Bearer | `200` `{"code":0,"data":{"id":1,"username":"stu01","realName":"李小明","role":0}}` |
| `GET /api/auth/me` 不带 token | `401` `{"code":401,"msg":"未登录，请先登录"}` |
| 密码错误 | `400` `{"code":400,"msg":"用户名或密码错误"}` |
| 用户名/密码为空 | `400`（校验消息） |
| teacher01 登录 | `role:1`、`realName:"张老师"` |
| CORS 预检（Origin 5173） | `Access-Control-Allow-Origin: http://localhost:5173`；401 响应同样带 CORS 头 |
| 后端启动日志 | 0 条 WARN / 0 条 ERROR，无堆栈 |
| `npm run build` | 通过；`LoginView` 产物只含用到的 Element Plus 组件与样式，未全量引入 |

### 阶段 2 冒烟（2026-11-18，真实启动 jar + MySQL 8.0.25）

| 场景 | 实际响应 |
|---|---|
| 管理员建项目 / 改状态 0→1 | `200`，返回 `applyOpen:true` |
| 名额下达：总名额 3，班级人数 30/20/10 | `2 / 1 / 0`，**0 名额班级照常返回**（R3 正确） |
| 学生重复提交同一项目 | `400` `你已提交过该项目的申请，请勿重复提交`（R1） |
| 学生撤回 → 我的申请为空 → 重新提交 | 撤回后 `[]`，重提成功（唯一索引释放） |
| 修改申请（原因/绩点/排名/贫困等级） | `200`，字段全部更新 |
| 辅导员查列表（故意传 `className=计科2202`） | 仍只返回本班（计科2201）数据，参数被强制覆盖 |
| 学生调 `GET /api/applications`、`GET /api/quotas` | `403` `无权执行该操作` |
| 学生调 `POST /api/projects` | `403` |
| 申请开始时间晚于截止时间 | `400` `申请开始时间必须早于截止时间` |
| 辅导员调 `/api/applications/mine` | `403` |
| 后端编译 / 打包 | `BUILD SUCCESS`，46 个源文件；`npm run build` 通过 |

### 阶段 3 评议打分冒烟（2026-11-18，真实 jar + MySQL 8.0.25）

完整用例与原始响应见根目录 `test.md`。关键结论：

| 场景 | 实际结果 |
|---|---|
| 首次打分批量推进 0→1 | a1 被打分后，同班未打分的 a2 也变「评议中」；外班 a3 不受影响 |
| 改分唯一 | 同一人重复提交返回同一 id，分数更新、明细仍一条 |
| 4 人直接均值 {70,80,90,100} | `review_score = 85.00`，status=2 |
| 5 人去极值 {60,80,85,90,100} | 去 60/100 → `85.00`，status=2 |
| 重复极值 {60,60,80,100,100} | 各去一个实例 → `80.00` |
| <3 人完成评议 | `400` 申请 #1（李小明）仅 1 条打分，少于 3 人 |
| 完成后幂等 / 完成后再打分 | 均 `400` |
| 学生/辅导员/管理员打分、跨班打分 | 均 `403` |
| 构建 | 后端 `BUILD SUCCESS`（54 源文件）、前端 `npm run build` 通过、启动日志 0 WARN/0 ERROR |

### 阶段 3 审核冒烟（2026-11-18，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 通过 a1（2→4） | `200`，`status:4`、`statusText:已通过`、`reviewScore:80.00` |
| 名额占用 | 计科2201 `usedNum` 0 → 1 → 2（第二份通过后） |
| 驳回（2→5，填意见） | `200`，`status:5`，`rejectReason` 落库，学生 `/mine` 可见 |
| 驳回不填 / 全空格 | `400` 驳回必须填写意见 |
| 学生重提（5→0） | `status:0`，`rejectReason:null`、`reviewScore:null`，可重新评议 |
| 重提后再评议 + 通过 | 3 条分 {86,90,95} → `90.33`，`status:4`，`usedNum` 2/3 |
| 重复通过 / 对已通过驳回 | 均 `400`（只有待审核可以审核/驳回） |
| 跨班审核（计科2201 辅导员审 2202） | `403` 只能审核本班学生的申请 |
| 学生 / 管理员 / 评议小组调用审核 | 均 `403` |
| 未下达名额时通过 | `400` 本班该项目尚未下达名额，不能通过 |
| 名额用满后再通过 | `400` 本班名额已用完（名额 1），不能通过 |
| 名额条件更新 | `usedNum` 最终 1/1，未超发 |

### 阶段 4 公示与申诉冒烟（2026-11-18，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 周五发起公示（2026-11-20） | `endDate:2026-11-27`（5 个工作日，跳周末） |
| 节假日验证（2026-09-30 周三） | `endDate:2026-10-08`（跳过 10-01 国庆与周末） |
| 发起后申请状态 | 项目内 2 份 `4→3`，`noticeId` 写入，`total:2` |
| 公示展示 | 姓名 `王小雨`/`李小明`，学号 `0102`/`0101`；无理由、贫困等级、材料、联系方式 |
| R8 排序 | 评议分 90.00 在前、80.00 在后 |
| 学生视角 | 条目带 `mine`，本人为 true；教师视角 mine 全 false |
| 重复发起 / 学生发起 | `400` 已有进行中公示 / `403` 无权 |
| 公示前提申诉 | `400` 公示尚未开始 |
| 非本人 / 重复待处理申诉 | `403` 只能对本人 / `400` 已有待处理 |
| 有待处理申诉结束公示 | `400` 存在 1 条待处理申诉，不能结束公示 |
| 改判 | 申诉 `status:2`；申请 `status:5`、`rejectReason` 写入；`usedNum` 2→1 |
| 维持原判 | 申诉 `status:1`，申请仍在公示中 |
| 结束公示 | `3→4`，返回 `updated` 条数；结束后再提申诉被拒 |
| 无已通过申请发起公示 | `400` 该项目没有已通过的申请 |
| 权限 | 学生查申诉 `403`、辅导员处理申诉 `403` |
| 构建 | 后端 `BUILD SUCCESS`（80 源文件）、前端 `npm run build` 通过、日志 0 WARN/0 ERROR |

### 阶段 4 导出冒烟（2026-11-23，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 管理员导出项目 1 | `200`，`Content-Type` 为 xlsx，3805 字节；表头「排名/姓名/学号/班级/评审项目/评议分/状态」 |
| 姓名 / 学号校验 | 单元格为 `王小雨`、`0102`、`计科2201`、`90.0`；无申请理由、无贫困等级 |
| 导出项目 2 | `200`，`李小明` / `0101` / `2026 年校级助学金` |
| 空项目导出 | `200`，只输出表头（3676 字节） |
| 辅导员 / 学生导出 | 均 `403` 无权执行该操作 |
| 缺少 projectId | `400` 缺少参数：projectId（已补 `MissingServletRequestParameterException` 处理） |
| 构建 | 后端 `BUILD SUCCESS`（80 源文件）、前端 `npm run build` 通过、日志 0 WARN/0 ERROR |

### 阶段 4 操作日志冒烟（2026-11-23，真实 jar + MySQL 8.0.25）

全链路跑完后查询 `operation_log`，共 16 条，节选：

| id | 操作人 | 动作 | 对象 | 前→后 | 意见 |
|---|---|---|---|---|---|
| 1 | 李小明 | 提交申请 | APPLICATION #1 | NULL→0 | — |
| 3 | 王小雨 | 撤回申请 | APPLICATION #2 | 0→NULL | — |
| 5 | 陈组长 | 开始评议 | APPLICATION #1 | 0→1 | 评议小组首次打分触发 |
| 7 | 陈组长 | 完成评议 | APPLICATION #1 | 1→2 | 评议分 80.00 |
| 9 | 张老师 | 审核通过 | APPLICATION #1 | 2→4 | — |
| 10 | 张老师 | 审核驳回 | APPLICATION #3 | 2→5 | 材料不足，请补充 |
| 11 | 刘管理员 | 发起公示 | NOTICE #1 | NULL→0 | 公示期 2026-11-23 至 2026-11-30 |
| 12 | 刘管理员 | 发起公示 | APPLICATION #1 | 4→3 | 批次 #1 |
| 13 | 李小明 | 提交申诉 | OBJECTION #1 | NULL→0 | 对结果有申诉，申请复核 |
| 14 | 刘管理员 | 处理申诉-改判 | OBJECTION #1 | 0→2 | 复核后改判，取消资格 |
| 15 | 刘管理员 | 申诉改判 | APPLICATION #1 | 3→5 | 复核后改判，取消资格 |
| 16 | 刘管理员 | 结束公示 | NOTICE #1 | 0→1 | — |

| 校验点 | 结果 |
|---|---|
| 失败操作不落日志 | 重复审核 / 空意见驳回均失败，日志条数保持 16 |
| 同事务性 | 业务校验失败时无日志写入 |
| 表结构 | 9 张表齐全，`operation_log` 只增不改 |
| 构建 | 后端 `BUILD SUCCESS`（80 源文件）、启动 0 WARN/0 ERROR |

### 名单与贫困等级冒烟（2026-11-23，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 账号总数 | 54（10 测试 + 44 真实名单），其中 `计算机24-3` 44 人 |
| 真实学生登录 | `2224012001 / 123456` → 张敏睿，role 0，班级 计算机24-3 |
| 测试账号学号 | `stu01` → `2224012101`、`panel01` → `2224012103`、`stu03` → `2224022101`；旧 `S` 开头记录 0 条 |
| 等级映射 | `difficultyLevel=1` → `A`；`0` → `未认定` |
| 排序 | 两人同为 90.00 分时，A 的王小雨排在未认定的李小明之前 |
| 导出 | 顺序同上；姓名全显、学号 `0102`/`0101` |
| 构建 | 后端 `BUILD SUCCESS`（80 源文件）、前端 `npm run build` 通过、0 WARN/0 ERROR |

> 2026-11-23 追加调整：学生与评议小组**登录名直接改为学号**（原 `stu01` = 现 `2224012101`，原 `panel01` = 现 `2224012103`），班级名统一为 `计算机24-3` / `计算机24-2`；上表为调整前用旧登录名跑出的记录，流程结论不变。`计算机24-3` 现有 46 名 role=0 学生（2 测试 + 44 名单），`user` 表仍 54 条。

### 单份完成评议 + 学号登录冒烟（2026-11-23，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 重建库 | 9 张表 + 54 个账号；`计算机24-3` 有 46 名 role=0 学生（2 测试 + 44 名单），`计算机24-2` 1 名 |
| 学号登录 | `2224012101` 李小明、`2224012103` 陈组长、`teacher01`、`admin01` 均登录成功；旧登录名 `stu01` → `400` |
| 名额下达（总 5，班级人数 46 / 1） | `计算机24-3` → 5，`计算机24-2` → 0（0 名额班级照常返回） |
| 状态 0 调 `review-done` | `400` 该申请尚未开始评议（还没有任何打分），不能完成评议 |
| 5 人打分 60/70/80/90/100 | 首次打分批量 0→1（同班 a2 同步变 1）；`PUT /api/applications/1/review-done` → `200`、`status:2`、`reviewScore:80.00`（去 60 与 100，70/80/90 均值） |
| 重复 `review-done` | `400` 申请当前状态为「待审核」，不能完成评议 |
| 学生 / 辅导员调 `review-done` | 均 `403` 无权执行该操作 |
| 跨班调（计算机24-2 的申请） | `403` 只能评议本班学生的申请 |
| 不足 3 条打分 | `400` 申请 #2（王小雨）仅 0 条打分，少于 3 人，不能完成评议 |
| `operation_log` | 共 6 条：提交申请 ×3、开始评议 ×2（a1/a2）、完成评议 ×1（评议分 80.00）；失败调用不落日志 |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过、启动日志 0 WARN/0 ERROR |

### 阶段 5-A 冒烟（2026-11-25，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| `/me` 组长标记 | 陈组长 `isLeader:1`、刘评议 `isLeader:0` |
| 评议小组名单 | 5 人，组长仅陈组长 |
| 辅导员任命刘评议 | `200`；改选后组长只剩刘评议（自动撤销原组长） |
| 学生调任命 | `403` 无权执行该操作 |
| 建档项目 + 要求建档（互斥） | `400` 建档项目不应要求「已建档」，请把两个开关设为互斥 |
| 奖学金提交后状态 | `0` 已提交（可撤回） |
| 奖学金项目打分 | `400` 该项目不走班级评议，请由辅导员开始审核 |
| 开始审核 `0→2` | `200` → 待审核；重复调用 `400`；通过后 `4`（占本班名额） |
| 建档项目调开始审核 | `400` 该项目走班级评议，不能由辅导员直接开始审核 |
| 非组长完成评议 | `403` 只有评议小组组长可以提交评议结果 |
| 非组长打分 | `200`（成员可打分，只是不能提交结论） |
| 组长完成评议 | `400` 申请 #2（李小明）仅 1 条打分，少于 3 人（已通过组长校验） |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过、启动日志 0 WARN/0 ERROR |

### 阶段 5-B 冒烟（2026-11-25，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 学生上传 pdf | `200`，返回 `202611/1_..._.pdf` |
| 上传 `.exe` | `400` 只支持 pdf / doc / docx / jpg / jpeg / png 格式 |
| 建档申请不带材料 | `400` 建档申请必须上传证明材料（1-3 个） |
| 建档申请带材料 + 诉求 A | `200`，`status:0`、`difficultyText:A` |
| 未认定申励志奖学金 | `400` 尚未通过家庭经济困难认定（建档），不能申请该项目 |
| 已认定学生给励志项目传材料 | `400` 该项目不需要上传材料 |
| 建档走评议 | 3 人打分 → 组长完成评议 `1→2` |
| 建档审核通过 | `200` `2→4`，**不校验名额**（建档项目无 quota 行也不报错） |
| 发起 + 结束公示 | `200`；公示中查认定 `data:null`，结束后 `level:1`、`academicYear:2025-2026` |
| 认定后申励志 | `200`，`difficultyLevel:1` 自动回填（学生未传等级） |
| 材料下载 | 本人 `200`（45 字节，附件名 `李小明_2101_1.pdf`）、同班同学 `403`、评议小组 `200`、管理员 `200` |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

### 阶段 6（套餐 A）冒烟（2026-11-25，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 批量通过 3 条（含跨班 1 条） | `success=2`，失败明细 `[{id:5, reason:只能审核本班学生的申请}]` |
| 批量驳回空意见 | `400` 批量驳回必须填写意见 |
| 对已通过的再批量驳回 | `success=0`，失败原因「申请当前状态为『已通过』，只有『待审核』可以驳回」 |
| 名额试算（46 人 / 20 人，总 5） | `计算机24-3 → 4（已用 2）`、`计算机24-2 → 1`；库内名额条数仍为 1（未落库） |
| 项目复制 | 新项目 `status=0`、类别/总名额沿用；名额复制为 `计算机24-3 quota=5 used=0` |
| 复制时时间倒置 | `400` 申请开始时间必须早于截止时间 |
| 发起过期公示（start 2026-11-02） | 结束日期 `2026-11-09`；查询公示触发自动结束，批次 `status:1 已结束`，申请 `3→4` |
| `operation_log` | 3 条「自动结束公示」：NOTICE #2 0→1、APPLICATION #3/#4 3→4 |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

### 阶段 7（组织架构 + 名额按系）冒烟（2026-11-25，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| `/me` 辅导员 | teacher01 `departmentId=1 计算机系`、class 为空；teacher02 `departmentId=2 软件系` |
| 组织架构 | 2 系 4 班；班级学生数 24-3 为 46、24-2 为 1、24-1 与 软件24-1 为 0 |
| 管理员新增系/班 | `200`；重复系名 `400`「系「机械系」已存在」；辅导员建系 `403` |
| 辅导员查别系评议组 | `403` 只能查看本系的评议小组 |
| 跨系任命组长 | teacher02 任命计算机系成员 → `403` 只能任命本系班级的评议小组成员 |
| 按系下达名额（46 / 20，总 5） | 计算机系 `4`、软件系 `1` |
| 辅导员查名额 | teacher01 只看到计算机系；teacher02 只看到软件系 |
| 跨系审核 | teacher02 对计算机系学生「开始审核」→ `403` 只能审核本系学生的申请 |
| 审核通过 | teacher01 `2→4`，计算机系 `used=1`，软件系仍 0 |
| 三系试算（46/20/10，总 5） | 计算机系 `4`、软件系 `1`、机械系 `0`（0 名额照常列出） |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

### 阶段 8（申请表单配置）冒烟（2026-11-25，真实 jar + MySQL 8.0.25）

| 场景 | 实际结果 |
|---|---|
| 建档项目字段 | `reason/2`、`difficulty/2`、`material/2`、`gpa/0`、`rank/0`，加自定义「家庭人口数/1」 |
| 缺理由 | `400` 请填写申请理由（DTO 的固定 @NotBlank 已移除，改由配置校验） |
| 缺诉求等级 / 缺材料 | `400` 建档申请必须选择诉求等级 / 请上传证明材料（1-3 个） |
| 未知自定义字段 / 非数字 | `400` 存在未定义的字段 / 「家庭人口数」必须是数字 |
| 建档提交（不填绩点排名） | `200`，`gpa=null`、`rankNo=null`、等级 A |
| 详情 `formValues` | 申请理由、诉求等级、家庭人口数 3 项 |
| 励志项目传材料 | `400` 该项目不需要上传材料 |
| 励志提交 | `200`，等级由建档结果自动带出 A（学生未填） |
| 新建项目（含自定义字段） | `200`，返回 `c_xxxx` 自定义 code，mode=2 |
| 复制项目 | `200`，字段配置与 code 一并复制 |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

### 套餐 B 冒烟（2026-11-30，临时库 `scholarship_b_test` + 启动 jar 8081）

为避免清空当前验收库，把 `init.sql` 的库名替换后导入临时库再启动，**未动本机 `scholarship` 库**。共 35 项断言全部通过：

| 场景 | 实际结果 |
|---|---|
| `init.sql` 执行 | 成功；自检 65 账号 / 57 学生 / 4 项目 / 31 申请 / 37 评议 / 6 公示 / 2 申诉 / 42 日志 / 10 认定 / 7 节假日 |
| `/v3/api-docs` 未登录 | `200`，含 `/api/stats/dashboard` 与 `/api/logs`；springdoc 初始化 0.8s |
| 全部项目看板 | 申请 31、名额 15、已用 7、2 个系、4 个班、6 行状态 |
| `projectId=4` 看板 | 申请 9、名额 4/8（50%）；计算机系 53 人（下达填写 53）、8 条申请；软件系 4 人、1 条、100% |
| 按班认定 | `计算机24-3` 46 人、5 条申请、A3 / B3 / C1 |
| 辅导员裁剪 | teacher01 只 1 个系（计算机）；teacher02 只软件系（4 人、1 条） |
| 越权 | 学生 / 评议小组访问 `/api/stats/dashboard` → 403；teacher01 访问 `/api/logs` → 403 |
| 日志查询 | 总数 42；NOTICE 6；操作人「陈组长」6；`2026-11-26`~`11-27` 4；`targetType=NOTICE` 状态文案为中文 |
| 既有接口回归 | `GET /api/applications?page=1&size=5` → 31 条、首屏 5 条 |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

> 演示数据日期固定在 2026-11 下旬：`2026-12-03` 之后公示批次会被 `NoticeScheduler` 自动结束，看板「公示中」会归零；需要复位就重跑 `init.sql`。

### 学生名单导入冒烟（2026-11-30，临时库 `scholarship_c_test` + 启动 jar 8081）

| 场景 | 实际结果 |
|---|---|
| 模板下载 | `200`，xlsx 3.6KB，文件头 `PK`；表头 学号/姓名/班级/手机号 |
| 空模板导入 | `400`「Excel 里没有可导入的数据」 |
| 4 行混合文件 | total 4 / success 1 / skipped 1（`2224012101` 已存在）/ failed 2（班级未登记、文件内学号重复） |
| 新账号登录 | `2224999901 / 123456` → `code 0`、`role 0` |
| 辅导员导入 | `403` 无权执行该操作 |
| 库内核对 | `user` 66 行；新账号 `role=0`、`class_name=计算机24-3`；「导入学生」日志 1 条 |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

### 单账号评议冒烟（2026-11-30，临时库 `scholarship_d_test` + 启动 jar 8081）

| 场景 | 实际结果 |
|---|---|
| `init.sql` 自检 | 65 账号 / **62 学生** / **5 评议成员** / 4 项目 |
| `2224012103` `/me` | `role=0`、`isPanel=1`、`isLeader=1`、班级 `计算机24-3` |
| 评议成员查本班申请 | `GET /api/applications?projectId=2` → 200，10 条 |
| 辅导员名单 | `GET /api/panels?className=计算机24-3` → 51 行，5 个 `isPanel=1` |
| 加入 / 移出 | `PUT /api/panels/{id}/member?joined=true` → `isPanel=1`；`false` → 0/0 |
| 成员申请 | 该账号提交国家奖学金 → 申请 1032，状态 0 |
| 自评拦截 | 对 1032 打分 → `400`；单份完成 1032 → `400` |
| 评他人 | 对 1007 打分 → 200，分数 88.00 |
| 批量完成 | 项目 2 → 完成 2 份，状态 1→2 |
| 普通学生 | `GET /api/applications?projectId=2` / `GET /api/panels` → 403 |
| 管理员只读 | `GET /api/panels` → 200，62 行 |
| 统计 | `studentTotal=62`，`计算机24-3` 学生数 51 |
| 构建 | 后端 `BUILD SUCCESS`、前端 `npm run build` 通过 |

---

## 七、阶段 1/2 的 5 处冲突（已全部定稿，保留作决策记录）

阶段 1 的代码是按你当时的即时指令写的，与 `PROJECT_BRIEF.md` / `AGENTS.md` 有实质差异。**涉及表结构和枚举，不能我自己拍。**

| # | 冲突点 | 现有代码 | BRIEF / AGENTS 要求 | 建议 |
|---|---|---|---|---|
| 1 | `role` 枚举 | 0 学生、1 辅导员；`teacher01` 的 role=1 | **0 学生 / 1 班级评议小组 / 2 辅导员 / 3 院系管理员** | 阶段 2 前必须改：`teacher01` → role=2，再补 `panel01`(1)、`admin01`(3) |
| 2 | `user` 表字段 | 仅 id、username、password、real_name、role | 还需 `student_no`、`class_name`、`phone`，并按 §4 补 `created_at`、`deleted` | 阶段 2 前补，且 `init.sql` 一并改 |
| 3 | 测试数据条数 | 3 条 | §9 阶段 1 写「3 条」，§10 却列了 6 个账号，原文自相矛盾 | 阶段 1 保持 3 条不动，阶段 2 再补到 6 个 |
| 4 | 命名与分层 | `BusinessException`；`service` 直连 `mapper` | AGENTS §4 指定 `BizException`；分层要 `service` + `service.impl` | 阶段 2 动代码时顺手改，避免阶段 3 返工 |
| 5 | Element Plus 版本 | `^2.7.6` | AGENTS §5 写 **2.5** | 若指 2.5.x 需改 `~2.5.x`；若只是写大版本，保持现状即可 |

另两点顺带说明，不用现在决定：

- `easyexcel 3.3.4` 属阶段 4 导出时才引入，现在装会白占依赖。
- 根目录 `README.md` 已同步到当前现状（12 张表、65 个账号 / 62 学生、45 个接口、12 个页面、阶段 1–8 + 套餐 B + 名单导入 + 删除评议 + 组织架构删除 + 机器预审 + 名额手工下达 + 学生管理自测清单），暂作启动/验收手册保留；若 AGENTS 严格限定产物范围需删除，说一声即可。

**2026-11-18 已定（阶段 2 实施依据）**：#1 已按 BRIEF 改成 0/1/2/3，并补 `panel01`(1)、`admin01`(3)、`stu03`(0)；#2 已补 `student_no`、`class_name`、`phone`、`created_at`、`deleted`；#3 已补到 6 个账号；#4 已改名 `BizException`，service 全部拆成 `接口 + impl`；#5 Element Plus 版本暂不动（不影响阶段 2）。

阶段 2 额外两项决策：`application.active_flag` 作为 R1 的唯一索引兜底列（有效=1，驳回/撤回=NULL）；只有 `GET /api/applications` 做分页，其余列表接口不分页。

---

## 八、文档里 3 处「明细优先」口径

`PROJECT_BRIEF.md` 自身有内部不一致，两份 docx 里我选了明细、没选概述：

1. **接口数量**：BRIEF 写「共 21 个」，逐条数明细是 **25 个** → 文档写 25；2026-11-23 补 `review-done` 后为 **26 个**（明细 2+3+2+7+3+3+3+3+1）。
2. **表数量**：§4 写「8 张表」，阶段 4 又要 `operation_log`，实际 **9 张** → 文档按 9 张写并标所属阶段。
3. **测试数据**：阶段 1「3 条」vs §10「6 个账号」→ 表 10 按 6 个列，阶段 1 验收仍按 3 条。

---

## 九、下一步（阶段 4：公示与申诉）

当前待做清单（前两条已完成，保留作决策记录）：

- **~~`0 → 1` 跃迁没有接口~~（已解决，2026-11-18）**：采用方案 A「首次打分批量推进」，实现在 `ReviewServiceImpl.submit` 的同一事务内，只影响本班该项目。
- **~~`review_score` 字段为空~~（已解决，2026-11-18）**：`POST /api/reviews/finish` 按去极值规则写入（4 人 85.00 / 5 人 85.00 / 重复极值 80.00 三分支实测通过）。
- **~~辅导员审核 / 名额占用~~（已完成，2026-11-18）**：`2→4` 通过（条件更新占名额）、`2→5` 驳回（意见必填、释放唯一性），详见第六节。
- **~~公示与申诉~~（已完成，2026-11-18）**：项目级批次 `4→3`、5 个工作日（读 `holiday`）、脱敏、结束 `3→4`、申诉维持/改判（`3→5` 回退名额），详见第六节。
- **~~导出 Excel~~（已完成，2026-11-23）**：`GET /api/applications/export`，EasyExcel 3.3.4，仅管理员，导出公示中 + 已通过并脱敏；缺参已统一 400。
- **~~operation_log~~（已完成，2026-11-23）**：第 9 张表，9 类状态变更埋点，与业务同事务、只增不改；16 条日志实测通过。
- **~~单份 review-done 接口~~（已完成，2026-11-23）**：`PUT /api/applications/{id}/review-done`，评议小组本班调用，要求申请为「评议中(1)」且 ≥3 条打分，写 `review_score` 后 1→2，与批量 `POST /api/reviews/finish` 共用 `finishSingle`。
- **套餐 B 已完成（2026-11-30，待验收）**：统计看板、操作日志查询页、Swagger、演示数据扩容全部落地；35 项接口断言在临时库跑通。下一步是验收与答辩材料。
- **阶段 5 口径已定、未开工（2026-11-23）**：评议**只在贫困建档**生效，奖助学金链路改为「名额 + 排名 + 辅导员审核 + 公示 + 申诉」；评议小组组长由辅导员任命，完成评议仅组长可点；建档申请必须上传材料（Word / PDF / 图片）；建档认定等级拟作为奖学金申请的唯一困难等级来源。4 个口径已全部拍定（资格=建档通过(4)、建档按学年、奖学金落 0 且辅导员「开始审核」0→2、材料本地鉴权下载）。完整口径与影响面见 `docs/阶段5-建档改造方案.md`。
- **阶段 5 已完成（2026-11-25，待验收）**：5-A 组长/0→2；5-B 建档复用 `application` + `poverty_cert` 存结果、材料上传下载、励志资格校验。接口 32 / 表 10 / 页面 11。冒烟见第六节。
- **阶段 6 已完成（2026-11-25，待验收，套餐 A）**：公示到期自动结束（定时 + 惰性补偿）、批量审核（逐条事务 + 部分成功）、名额试算（不落库）、项目复制（含名额）。接口 **35**，冒烟见第六节。
- **阶段 7 已完成（2026-11-25，待验收）**：`department` / `class_info` 两表 + 组织架构页；辅导员权限上移为**本系**；名额改按系（R3 分母 = 手填系人数）；新增 `teacher02` 用于跨系隔离。表 12 / 接口 41 / 页面 12 / 账号 55。冒烟见第六节。
- **阶段 8 已完成（2026-11-25，待验收）**：`project_field` 项目级申请表单（内置 5 字段 + 自定义 `c_` 字段），建档不再要求绩点/排名，自定义值存 `application.extra_json`。表 13 / 接口 41 / 页面 12。
- **套餐 B 已完成（2026-11-30，待验收）**：统计看板（按系/班）、操作日志查询页、Swagger、演示数据扩容。接口 41 → 43，页面 12 → 14，账号 55 → 65。
- **后续可选（不在当前范围）**：材料在线预览、认定按学年匹配奖学金项目、系内名额二次分配（当前按用户决策不做）、自定义字段检索（当前 JSON 只展示）、看板图表库/日志导出。
- **数据口径（2026-11-23）**：44 名真实学生（计算机24-3，账号=学号/密码 123456）；贫困等级 1=A、2=B、3=C、0=未认定，A 最高、未认定排最后。测试账号学生/评议小组账号=学号（`2224012101`、`2224012102`、`2224022101`、`2224012103`–`2107`），`teacher01`/`admin01` 无学号仍用账号名；班级统一 `计算机24-3`（主演示班）/ `计算机24-2`（跨班验证）。
- **与文档的偏差（答辩需说明）**：公示与导出**姓名全显、学号 `******2102`**（2026-11-23 用户决策），需求文档 R9 原文为姓名 `李**`。原因：只留姓氏无法核对名单，公示失去监督意义。

按 AGENTS 四步走：**复述范围 → 列文件清单 → 确认与已完成部分无冲突 → 输出完整代码**。

---

## 十、仍然有效的硬约束（别忘）

- 一次只做一个阶段，验收由你（用户）完成，我不自行判定通过。
- 端口：后端 **8080**、前端 **5173**；跨域必须后端 `CorsFilter` 放行，不许只靠代理。
- 后端包名 **`com.example.scholarship`**，JDK 17，Maven。
- 技术栈版本锁定：SpringBoot 3.2.5、mybatis-plus-spring-boot3-starter 3.5.5、jjwt 0.12.6、Vite 5、Vue Router 4。
- 已按阶段放行的能力：文件上传（建档材料 + 学生名单 Excel）、分页（`GET /api/applications` 与 `GET /api/logs`）、统计看板（套餐 B，只读）。**仍禁止**：注册、找回密码、验证码、Redis、Docker、Spring Security 完整框架。
- 需求冲突先停下问，不擅自扩大范围。
- 代码输出不省略、不写伪代码；每轮结尾给启动步骤 + 3–5 条可照点的自测清单 + 已知限制。

---

## 十一、如何更新会话记录

会话正文由 WorkBuddy 存在服务端，VSCode CodeBuddy 的历史是另一套，两者不互通——**聊天记录本身搬不过去，能搬的是上下文**。需要重新导出时：

```bash
# 原始日志（会话 id 见文件名）
ls ~/.workbuddy/projects/c-Users-ASUS-pc-WorkBuddy-project-1/*.jsonl   # 目录名随工作区文件夹名变化

# 完整版
python .workbuddy/tools/export_session_md.py <日志.jsonl> docs/会话记录-完整版.md

# 摘要版（只留对话，可整段粘贴）
python .workbuddy/tools/export_session_md.py --brief <日志.jsonl> docs/会话记录-摘要版.md
```

后续阶段建议：每完成一个阶段，在 `HANDOFF.md` 的「当前进度」补一行，并把该阶段的接口/表/算法结论写进对应章节，别让 `CODEBUDDY.md` 越写越长（它每轮都会被加载）。
