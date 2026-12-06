# 交接文档

**每次在临时环境开工，先读这一页，再读 [PRD.md](PRD.md)。收工前更新「当前状态」和「下一步」。**

- 最后更新：2026-12-06
- 当前版本：v0.6（原型 v6：多任务 + 按任务独立统计 + 上限 5 个 + 奶油/黑灰双主题；原生代码仍是单任务骨架，未编译验证）
- 权威位置：代码 → 本仓库；需求 → 资料库（链接见 PRD.md）

## 当前状态

| 模块 | 状态 | 说明 |
| --- | --- | --- |
| 工程骨架 | 完成 | Gradle 8.9 / AGP 8.7.3 / Kotlin 2.0.21 / compileSdk 35 |
| 领域规则 | 完成 | `isRemindDay`、`kindOf`、`streak`、`okCount`，纯函数、无 Android 依赖（除 SettingsStore） |
| 通知链路 | 完成（未验证） | 排程 / 双按钮 / 直接落库 / 失败兜底 / 开机重排 |
| 数据层 | 完成 | JSON 原子写 + SharedPreferences |
| 日历界面 | 完成（未验证） | 月视图、四色状态、点日改状态 |
| 设置界面 | 完成（未验证） | 开关组、生效规则文案、节假日缺数据提示 |
| 原型 | 完成 | `prototype/index.html`：任务列表 / 统计 / 任务详情三级，奶油浅色 + 黑灰深色（`?theme=dark`） |
| 统计页 | 仅原型 | 口径已定：**只给 OK/PASS/未打卡 三个次数，不做完成率、不做热力图** |
| CI | 已配置但未推入 | `.github/workflows/build.yml` 因 token 缺 `Workflows` 权限被排除在提交外 |
| 首次编译 | **待执行** | 第一次 CI 结果决定后续修哪里 |

## 下一步（按顺序）

1. 原型定稿（统计页层级、新建任务流程）→ 需求文档 v1.2，同步 README / `docs/PRD.md`
2. 按 v1.2 改原生代码：任务列表页、统计页、详情页；`Record` 主键改 `(taskId, date)`，`Task` 增加 `createdAt`
3. 换一个带 `Workflows: Read and write` 的 token，把 CI 推上去，看首次构建结果
4. 出 APK 后装真机，验证 PRD 验收标准第 1–4 条：准点、按钮、颜色、留空
5. 补应用图标（自适应图标，前景用 `ic_notification` 的勾）+ 首次引导页
6. 补 `RulesTest`：重点测「连续 3 天 OK 中间夹一个法定假日」
7. 填入当年 + 次年节假日表（`assets/holidays.json`）

## 每次开工的三步

```bash
# 1. 拿代码（公开仓库，无需凭证）
git clone https://github.com/Adonhb/onetap.git

# 2. 读交接
cat docs/HANDOFF.md

# 3. 验证当前分支状态
git log --oneline -5
```

收工前必做：更新本文件的「当前状态」与「下一步」，然后提交。**不留只有对话里才存在的进度。**

## 硬约束（改之前先想清楚）

1. **不声明 `INTERNET` 权限**。加了它，离线承诺就变成口头承诺。
2. **留空就是留空**。不要为了好看把未响应自动补成 OK 或 PASS。
3. **一天只发一次通知**。不做二次提醒（D6 已决策），别因为「感觉用户会忘」就加回来。
4. **日历与通知必须共用 `Rules.isRemindDay()`**。两处各写一套判断，迟早出现「日历显示灰色但通知发了」。
5. **节假日表宁可为空，不可编造**。日期错了比没有更糟。

## 已知坑

- `Reminders.scheduleNext()` 在 `Application.onCreate` 和 `MainActivity.onCreate` 都会调：重复调用是安全的（内部先 cancel），但不要忘了改时间后也要调，否则新时间不生效。
- `ActionReceiver` 里的 `goAsync()` 必须 `finish()`，否则系统会杀进程并报广播超时。
- `CheckInStore` 的 `persist()` 在删除旧文件后 `renameTo`：某些文件系统上 `renameTo` 覆盖会失败，所以先 delete 再 rename。
- 本机没有 JDK 时不要试图 `./gradlew`，直接推 GitHub 让 CI 编译。
