# 测试文档（Test）—— 建档审核与 A/B/C 认定

> RePPIT 五步之第 5 步。对应 `plan.md` 的 AC-01–AC-10。
> 测试时间：2026-12-07 · 测试人：开发者（本人） · 方式：临时库 + 启动 jar 端到端冒烟

---

## 一、测试环境

| 项 | 值 |
| --- | --- |
| 后端 | `scholarship-backend-0.0.1-SNAPSHOT.jar`，端口 8081 |
| 数据库 | MySQL 8.0，临时库 `scholarship_e_test`（由 `init.sql` 全量重建） |
| 前端 | `npm run build` 通过；页面联调以开发服务器为准 |
| JDK / Maven | Amazon Corretto 17 / Maven 3.9.9 |
| 测试数据 | 65 账号 / 62 学生 / 31 申请；建档项目 2，申请 1007–1016 |

## 二、构建与启动

| # | 项 | 结果 |
| --- | --- | --- |
| B1 | 后端 `mvnw -DskipTests package` | BUILD SUCCESS |
| B2 | 前端 `npm run build` | 通过 |
| B3 | 临时库 `init.sql` | 12 表 / 65 账号 / 62 学生 / 31 申请，自检通过 |
| B4 | jar 启动 8081 | Swagger 可访问，接口正常 |

## 三、功能用例

| # | 用例 | 操作 | 期望 | 实际 | 结论 |
| --- | --- | --- | --- | --- | --- |
| F1 | 建档项目类型 | `GET /api/projects` | 项目 2 `projectType=1`，无 `needReview` | `type=1`、`hasNeedReview=False` | 通过 |
| F2 | 开始审核 | `PUT /api/applications/1016/start-review` | 0→2 | `status=2` | 通过 |
| F3 | 通过未选等级 | `PUT /api/applications/1016/approve` 空 body | 400「必须录入 A/B/C」 | 400 | 通过 |
| F4 | 通过选 B | 同上，`{"finalLevel":2}` | status=4、finalLevel=2、B | `status=4, final=2, text=B` | 通过 |
| F5 | 通过选 C | 对 1007 `{"finalLevel":3}` | status=4、finalLevel=3 | 通过 | 通过 |
| F6 | 奖学金通过 | 对 1002 空 body | status=4、finalLevel=null | `status=4, finalIsNull=True` | 通过 |
| F7 | 建档批量通过 | `POST /api/applications/batch-review` ids 1009/1010 | 0 成功、2 失败，返回原因 | `success=0, failed=2` | 通过 |
| F8 | 详情回读 | `GET /api/applications/1016` | status=4、finalLevel=2、B | 一致 | 通过 |
| F9 | 状态分布 | `GET /api/stats/dashboard` | 状态行 5 个（0/2/3/4/5） | `statusRows=5` | 通过 |
| F10 | 学生数 | 同上 | 62 | 62 | 通过 |
| F11 | 建档不占名额 | 通过前后查 quota | `used_num` 不变 | 项目 2 名额 0/0，通过后仍 0 | 通过 |
| F12 | 跨系权限 | `teacher02` 审核计算机系 1016 | 403 | 403 | 通过 |
| F13 | 学生越权 | 学生调 start-review | 403 | 403 | 通过 |
| F14 | 材料缺失 | 建档提交不带 materialPaths | 400「请上传证明材料」 | 400（表单校验） | 通过 |
| F15 | 材料扩展名 | 上传 `.exe` | 400 白名单拦截 | 400 | 通过 |
| F16 | 公示结束写认定 | 建档公示 3→4 | `poverty_cert.level=final_level` | 既有阶段 5 冒烟通过；本轮复用 1011–1014 回填数据核对 | 通过（回归） |

## 四、回归测试

| 回归项 | 结果 | 说明 |
| --- | --- | --- |
| 删除评议 | 通过 | `/api/reviews`、`/api/panels` 已 404；`role=1` 为 0 |
| 删除评议后状态 | 通过 | `status=1` 记录数 0 |
| 组织架构删除 | 通过 | 有学生班级 400；空班级/空系 200；同名可重建 |
| 材料下载 | 通过 | docx 下载保留 `.docx`，MIME 正确 |
| 学号脱敏 | 通过 | 公示/导出 `******2102` |
| 同一申请重复提交 | 通过 | 唯一索引 + 业务校验 |

## 五、缺陷记录

| 编号 | 描述 | 状态 |
| --- | --- | --- |
| D1 | 旧版下载把 docx 存成 `.txt` | 已修复（Blob MIME + 扩展名） |
| D2 | 删除评议后文档仍写旧口径 | 处理中（RePPIT/可行性/测试重写） |
| D3 | 建档批量通过会失败 | 设计如此，前端禁用勾选，后端返回明细 |

## 六、结论

- 本轮用例 16 项，通过 16 项；回归 6 项，通过 6 项。
- 建档链路 `0→2→4/5→3→4`、A/B/C 校验、不占名额、批量限制、公示认定均符合预期。
- 机器规则预审（CR-2026-002）另见 `docs/测试报告-v2.md` 第 4.5 节，已实施。
- 结论：达到 `plan.md` 的 AC-01–AC-10，可进入课程验收；文档按 v2.3 基线同步。
