---
description: 编写或修改前端 Vue/JS 时加载：路由守卫、API 封装、表单/表格、下载、角色可见性
globs: ["frontend/src/**/*.vue", "frontend/src/**/*.js", "frontend/src/**/*.css"]
alwaysApply: false
---

# 前端规则

- Vue 3 `<script setup>`；请求统一走 `src/api/`，页面不直接写 axios。
- `request.js` 已拆包：成功返回 `Result.data`，失败抛 `Error(msg)`；页面只提示 `e.message`。
- 路由 `meta.roles` 与 `LayoutView` 菜单必须一致；角色只有 0/2/3；`/review`、`/panels` 已删除。
- 学生 0 / 辅导员 2 / 管理员 3；不要恢复 role=1 或评议菜单。
- 表单先 `validate()`；提交 loading；失败保留输入。
- 列表有 loading、空状态、分页；筛选变化重置 `page=1`。
- 建档通过必须弹窗选 A/B/C；奖学金通过不弹；批量审核只允许勾选奖学金。
- 机器预审：奖学金显示标签，建档显示 `—`；详情可重跑，建档显示不适用。
- 名额页：按系手填，显示“已分配/总名额”，合计不等时禁用保存；不要恢复试算。
- 下载用 `utils/file.js` 的 `materialBlob` / `materialDownloadName`；Blob 必须带 MIME 和扩展名。
- 公示/导出文案：姓名全显、学号 `******2102`；角色/状态文案不要出现“评议”。
- 不新增 UI 框架/TypeScript；构建用 `npm run build`。
