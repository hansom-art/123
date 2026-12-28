---
description: 修改 README、需求规格、可行性、RePPIT、测试报告、HANDOFF 或生成 docx 时加载
globs: ["docs/**/*.md", "README.md", "HANDOFF.md", "CODEBUDDY.md", "research.md", "proposal.md", "plan.md", "test.md"]
alwaysApply: false
---

# 文档规则

- 当前基线：需求规格 v2.16、3 角色、5 状态、14 表、61 接口、15 页面、65 账号 / 62 学生。
- 当前章节必须与基线一致；历史段落保留旧数字时必须标注“历史/已删除”。
- 先改 `.md`，再生成 `.docx`；不要直接编辑 docx。
- 需求变更先写 CR，再改需求规格，再改代码；未实现写“已批准，待实施”，不写“已完成”。
- 修改后运行 `audit.py`，当前章节数字差异必须为 0。
- README 只做运行/验收手册；需求规格/可行性/RePPIT/测试报告是课程交付物。
- 不伪造测试结果、扫描结果、完成状态。
- 生成 docx 后抽查文件大小、段落数、表格数；旧 docx 保留。
- 文档中不写真实姓名、手机号、密码、JWT、数据库密码。
