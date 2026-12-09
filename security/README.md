# security/ — 安全扫描

本目录保存课程项目的安全扫描脚本、原始结果与报告。

| 文件 | 说明 |
| --- | --- |
| `安全扫描报告.md` | 主报告：SAST / SCA / 密钥 / 提示词注入四项 |
| `scan.py` | 轻量只读扫描器（SAST、密钥、提示词注入） |
| `raw-sast.txt` | SAST 原始输出 |
| `raw-secrets.txt` | 密钥扫描原始输出 |
| `raw-prompt.txt` | 提示词注入原始输出 |
| `raw-npm-audit.json` | 前端全部依赖 `npm audit` 原始 JSON |
| `raw-npm-audit-prod.json` | 前端生产依赖 `npm audit --omit=dev` 原始 JSON |
| `raw-mvn-dependency-tree.txt` | 后端 Maven 依赖树 |

## 复现

```powershell
python security/scan.py --mode all
cd frontend
npm audit --json
npm audit --omit=dev --json
cd ..\backend
.\mvnw.cmd -q dependency:tree -DoutputFile=..\security\raw-mvn-dependency-tree.txt
```

## 说明

- `scan.py` 是启发式扫描，不替代 Semgrep/SpotBugs/OWASP Dependency-Check。
- 扫描结果需人工复核；误报在报告中标注。
- 不把真实密钥写入报告；发现项只给位置与脱敏描述。
