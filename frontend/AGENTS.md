# frontend/AGENTS.md — 前端模块规约

> 本文件只适用于 `frontend/`。进入前端目录先读本文件，再读根目录 `AGENTS.md`。
> 冲突时：根目录 `AGENTS.md` > 本文件 > `README` / `CODEBUDDY` 历史段落。

---

## 一、技术栈与目录

- Vue 3（`<script setup>`）+ Vite 5 + Element Plus + Axios + Vue Router 4 + Pinia。
- 不使用 TypeScript、Nuxt、SSR、Tailwind；不新增 UI 框架。
- 目录：

```
src/api/      按模块封装请求；页面不直接写 axios
src/views/    12 个页面 + LayoutView
src/router/   路由、meta.roles、登录守卫
src/store/    登录用户与角色
src/utils/    dict.js（文案/枚举）、file.js（下载名/MIME）
src/components/ 通用组件（如有）
```

## 二、请求约定

- `api/request.js` 已统一：
  - `baseURL=http://localhost:8080`，不走 Vite proxy；
  - 自动加 `Authorization: Bearer <token>`；
  - 成功直接返回 `Result.data`；
  - `code !== 0` 抛 `Error(msg)`；
  - 401 清 token 并跳 `/login`；
  - `responseType: 'blob'` 时保留完整 response。
- 页面只用 `try/catch` 捕获 `e.message`，用 `ElMessage.error(e.message)` 提示。
- 分页接口统一传 `page`、`size`；`size` 不超过 100。
- 下载接口用 `responseType: 'blob'`；文件名从 `materialPaths[index]` 取扩展名，Blob 必须带正确 MIME（见 `utils/file.js`）。

## 三、路由与角色

`router/index.js` 是唯一路由入口：

- `meta.roles` 控制可访问角色；守卫从 `localStorage.userInfo` 读取 `role`。
- 当前角色：0 学生、2 辅导员、3 管理员；**没有 role=1**。
- `/applications` 仅 0；`/application-query` 2/3；`/projects`、`/quotas`、`/notices`、`/org`、`/logs` 仅 3；`/stats` 2/3。
- `/review`、`/panels` 已删除；不要恢复。
- 未登录访问受保护页 → `/login`；角色不符 → `/home`。
- 侧边菜单在 `LayoutView.vue`，必须与路由 `meta.roles` 一致；不要只改菜单不改守卫。

## 四、登录与用户状态

- `store/user.js` 保存 token、userInfo；登录后立即拉 `/api/auth/me`，确保角色/班级/系完整。
- `userInfo` 至少包含：`id`、`username`、`realName`、`role`、`className`、`departmentId`。
- 旧 token 不含新声明时，提示重新登录；不要在前端伪造角色。

## 五、页面模式

### 列表页

- `el-table` + `v-loading` + `empty-text`。
- 筛选条件变化时重置 `page=1` 再查询。
- 分页用 `el-pagination`，`total` 来自后端。
- 操作按钮按角色显示；后端仍会校验，前端隐藏不是权限。

### 表单页

- `el-form` + `rules`；提交前 `validate()`。
- 必填、长度、时间范围前端先校验；后端 `@Valid` 是最终兜底。
- 忙碌状态用 `loading`，防止重复提交。
- 失败保留用户输入，不要清空表单。

### 审核页（`ApplicationAdminView`）

- 建档通过必须弹窗选择 A/B/C；奖学金通过不弹等级。
- 批量审核只允许勾选奖学金；建档行禁用勾选。
- 机器预审列：奖学金显示状态标签；建档显示 `—`。
- 详情显示机器预审原因；辅导员可「重新预审」；建档项目显示「不适用（建档）」。

### 名额页（`QuotaView`）

- 列出全部系，每系一个「本次下达名额」输入框。
- 实时显示「已分配 X / 总名额 Y」；**合计不等于总名额时保存按钮禁用**。
- 已用名额大于输入值时红色提示；保存仍由后端兜底。
- 不再有「先试算 / 计算并下达」；保存即落库。
- 现有名额预填，不要求管理员重新算。

### 文件下载

- 使用 `materialBlob(data, path)` 和 `materialDownloadName(base, path, index)`。
- 不要用 `new Blob([data])` 不带 MIME；否则 docx 可能被浏览器存成 `.txt`。
- 下载失败时后端返回 JSON，但前端按 Blob 接收，`request.js` 已解析提示。

## 六、文案与脱敏

- 角色文案：学生 / 辅导员 / 院系管理员；不要出现「评议小组」。
- 状态文案：0 已提交、2 待审核、3 公示中、4 已通过、5 已驳回；没有「评议中」。
- 公示与导出展示：姓名全显，学号 `******2102`。
- 认定等级文案：A / B / C；未认定显示 `—`。
- 机器预审：未预审 / 通过 / 预警 / 不通过。

## 七、样式与交互

- 沿用 Element Plus 默认风格与现有 `.page-card`、`.toolbar`、`.section-title`、`.muted`、`.danger` 类。
- 不引入新的 CSS 框架；scoped style。
- 关键操作二次确认（删除、审核、公示、异议处理）。
- 空状态、加载中、错误提示必须存在。
- 页面在 1366×768 下可用；不要求移动端。

## 八、构建与验证

```powershell
npm run dev
npm run build
```

- 开发端口 5173；后端 8080。
- 改路由/菜单后，用三个角色分别登录检查可见性。
- 改审核/名额/机器预审后，至少手动点一遍主流程。
- 构建失败先修 import/模板语法，不要用 `// @ts-ignore`（项目无 TS）。

## 九、常见坑

- 只改菜单不改 `router` 守卫 → 仍可手动输入 URL 进入。
- 把 `role=1` 或 `/review` 写回菜单 → 与需求基线冲突。
- 名额页恢复「试算」→ CR-2026-004 已删除。
- 建档通过不弹 A/B/C → 后端 400，前端必须拦截。
- 机器预审对建档也显示标签 → 应显示 `—` / 不适用。
- 下载不带扩展名/MIME → docx 变 txt。
- 在页面里写业务规则（名额合计、状态跃迁）→ 后端才是唯一事实源。
