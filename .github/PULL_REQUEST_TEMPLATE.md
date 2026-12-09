## 改了什么

<!-- 一句话说明；关联 Issue -->

## 为什么

<!-- 背景/问题/需求变更编号 -->

## 影响范围

- [ ] 后端接口
- [ ] 数据库
- [ ] 前端页面
- [ ] 权限
- [ ] 文档
- [ ] 测试

## 验证

```text
后端：.\mvnw.cmd test
前端：npm run build
审计：python .codebuddy/skills/se-course-maintainer/scripts/audit.py --strict
安全：python security/scan.py --mode all
```

## 检查清单

- [ ] 未提交 `.env`、`uploads/`、真实材料、密码/JWT
- [ ] 已更新 AGENTS/README/需求规格（如涉及）
- [ ] 已补测试或说明未覆盖原因
- [ ] 接口/表/页面/账号数字已同步
- [ ] 没有恢复评议模块、`role=1`、状态 1

## 未完成 / 风险

<!-- 如实写；没有就写“无” -->
