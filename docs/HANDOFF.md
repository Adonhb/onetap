# 交接文档

**每次在临时环境开工，先读这一页，再读 [PRD.md](PRD.md)。收工前更新「当前状态」和「下一步」。**

- 最后更新：2026-12-06
- 当前版本：v0.8（多任务结构 + 统计页已编译通过；APK 已发 Release，可免登录直下）
- 权威位置：代码 → 本仓库；需求 → 资料库（链接见 PRD.md）
- **下载地址（给用户/真机）**：<https://github.com/Adonhb/onetap/releases/download/v0.1.0-debug/onetap-debug.apk>

## 下次上机先看这 6 条

1. 先读本页，再看 [ENVIRONMENT.md](ENVIRONMENT.md)；与环境相关的坑别重新踩一遍。
2. **别装 JDK / Gradle / Android SDK**。本地编不了，唯一出包路径是 push → CI。
3. 推代码用 `git`（凭证在开发机的 Windows 凭证管理器里，`clone` + `push` 直接过）。GitHub 连接器是只读的，别在它身上耗时间。
4. **给用户的包必须挂 Release**，不要只给 Actions artifact 链接——artifact 要登录 GitHub 才能下，用户会说「找不到包」。
5. 会话不留存：想清楚的事必须落到 git 或资料库，只存在对话里等于没做。
6. 现役 PAT 曾在聊天里明文出现，记得轮换（fine-grained，仅 onetap，Contents + Workflows R/W）。

## 当前状态

| 模块 | 状态 | 说明 |
| --- | --- | --- |
| 工程骨架 | 完成 | Gradle 8.9 / AGP 8.7.3 / Kotlin 2.0.21 / compileSdk 35，已加 `compose.foundation` |
| 数据层 | 完成 | `Task` 带自己的时间与三开关；`TaskStore` 单 JSON 原子写 + 5 个上限；`SettingsStore` 只留跨任务项 |
| 领域规则 | 完成 | 全部按任务：`isRemindDay(task,date)`、`kindOf`、`streak`、`longestOk`、`stat`、`monthCount` |
| 通知链路 | 完成（未验证） | 每任务一条通知 + 一个闹钟；ID 由 taskId 派生；双按钮只写自己；超窗口有提示 |
| 界面 | 完成（未验证） | 任务列表 / 任务详情（月历 + 五项图例）/ 独立统计页 / 全局设置 / 新建与任务设置弹层 |
| 双主题 | 完成 | 奶油 `#FBF6EC` 与中性黑灰 `#0E0E10`，两套独立 token |
| 原型 | 完成 | `prototype/index.html` v6，与原生结构一致 |
| CI | 已恢复 | `.github/workflows/build.yml` 随带 `Workflows` 权限的 token 推入 |
| 首次编译 | **通过** | Actions run `47638447718`（2026-12-06）；唯一编译错误是 `BigNumber` 的 `weight` 不在 `RowScope` 内，已修 |
| 发布 APK | **完成** | run `47638894719`（commit `1e57095`）的 artifact 取出来，作为 Release `v0.1.0-debug` 的资产发布（9.2 MB）。**用户曾说「apk 没找到」——根因是 Actions Artifacts 必须登录才能下载，Release 资产不用**，以后发版优先走 Release |
| 真机验证 | **进行中** | 用户已用手机下载安装（2026-12-06 22:29），结果待回填 |

## 下一步（按顺序）

1. 装上 Release 里的 APK 验真机：PRD 验收标准前 4 条 + 第 16–19 条（多任务隔离、同时刻多通知、上限、统计自洽）。验完把结论回填上表「真机验证」行
2. 补应用图标（自适应图标，前景用 `ic_notification` 的勾）+ 首次引导页
3. 补 `RulesTest`：连续 3 天 OK 中间夹一个法定假日；统计恒等式 `ok+pass+blank==days`
4. 填入当年 + 次年节假日表（`assets/holidays.json`）
5. 后续发版不要再只留 Actions artifact：直接建 Release 挂资产（见上「发布 APK」行），用户才拿得到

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

- `Reminders.scheduleAll()` 在 `Application.onCreate` 和 `MainActivity.onCreate` 都会调：重复调用安全（内部先 cancel），但改任务时间后必须对该任务调 `scheduleTask`，否则新时间不生效。
- `ActionReceiver` 里的 `goAsync()` 必须 `finish()`，否则系统会杀进程并报广播超时。
- `TaskStore.persist()` 在删除旧文件后 `renameTo`：某些文件系统上 `renameTo` 覆盖会失败，所以先 delete 再 rename；失败时内存会回滚，别把回滚删掉。
- 通知 ID 与 PendingIntent 的 requestCode 都从 taskId 派生（`"n:$id"` / `"alarm:$id"` / `"ok:$id"`）。用固定常量会让第二个任务覆盖第一个——这是最容易踩的坑。
- `EXTRA_OPEN_TASK` 依赖 `MainActivity` 的 `launchMode="singleTop"`，改 Manifest 时别去掉。
- 本机没有 JDK 时不要试图 `./gradlew`，直接推 GitHub 让 CI 编译。
