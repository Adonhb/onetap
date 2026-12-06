# one-tap

> 一天一次，一下就好。

极简 Android 打卡应用：到点在通知栏弹一条通知，直接点 **OK** 或 **PASS**，不用打开 App。日历上用颜色记录结果——绿色是 OK，红色是 PASS，灰色是没打卡。

**任务最多 5 个**，每个任务有自己的提醒时间与排除规则（周末 / 法定节假日），互不干扰。
**统计按任务独立**，只给次数（OK / PASS / 未打卡），不给完成率，也不做跨任务合计。

**完全离线**：不声明 `INTERNET` 权限，数据只存在本机。

## 下载安装（debug 内测包）

**[⬇ onetap-debug.apk](https://github.com/Adonhb/onetap/releases/download/v0.1.0-debug/onetap-debug.apk)** · 9.2 MB · 无需登录，手机浏览器直接点开下载

装完第一次打开若被拦截，按系统提示允许「安装未知应用」即可。debug 签名，仅供自用，不要上架。
版本页：<https://github.com/Adonhb/onetap/releases>

## 现在是什么状态

- **原型**：v6（多任务 + 独立统计 + 奶油/黑灰双主题），可直接点开 `prototype/index.html`
- **原生代码**：v0.1 已跑通编译（CI run 47638894719），多任务结构按 PRD v1.2 落地，待真机验收

已完成：

- Gradle / AGP / Kotlin 工程骨架，单 module，Compose
- 领域规则：`isRemindDay()`（节假日 + 调休 + 周末）、连续天数计算
- 通知链路：AlarmManager 一次性重排、通知栏 OK / PASS 双按钮、BroadcastReceiver 直接落库、开机重排
- 数据层：JSON 文件（原子写）+ SharedPreferences
- 日历与设置两个界面的 Compose 实现
- 可点击交互原型：`prototype/index.html`
- CI：push 自动产出 debug APK

待补：

- **按 PRD v1.2 改造原生代码**：任务列表页、任务详情（日历）、按任务独立的规则与通知、统计页、5 个上限
- 中国法定节假日 / 调休数据（`app/src/main/assets/holidays.json` 目前为空，规则自动降级为「仅按周末」）
- 应用图标（当前用系统默认图标）
- 首次引导页
- 首次真机验证

## 构建

本机没有 JDK / Android SDK 也能出包——这是本项目的工作方式：

```
git push  →  GitHub Actions  →  Actions 页面下载 one-tap-debug APK  →  装到手机
```

本地构建需要 JDK 17 + Android SDK 35，步骤见 [docs/ENVIRONMENT.md](docs/ENVIRONMENT.md)。

## 目录

```
app/src/main/java/com/adonhb/onetap/
├── data/        SettingsStore（设置）、CheckInStore（记录 JSON）
├── domain/      Rules（提醒日判断、连续天数、区间统计）、HolidayTable（节假日表）
├── notify/      Reminders（调度 + 通知构建）、Receivers（提醒/按钮/开机）
├── ui/          Theme、Root、CalendarScreen、SettingsScreen（+ 待加 TaskList / Stats）
└── MainActivity.kt
```

## 文档

| 文档 | 内容 |
| --- | --- |
| [docs/PRD.md](docs/PRD.md) | 需求摘要 + 决策表，完整 PRD 在资料库 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 技术选型与取舍理由 |
| [docs/HANDOFF.md](docs/HANDOFF.md) | 交接：每次开工先读这个 |
| [docs/ENVIRONMENT.md](docs/ENVIRONMENT.md) | 环境搭建与构建 |

## 设计原则

1. **不打开 App 也能打卡** —— 通知栏按钮直接落库，不启动 UI
2. **记录必须真实** —— 没回应就是留空，不替你记 OK，也不替你记 PASS
3. **不做假装努力的功能** —— 没有社交、排行榜、励志文案、焦虑推送
4. **正反馈要安静** —— 连续天数默认显示，可关掉
5. **完全离线** —— 没有网络权限，就没有上传的可能

## License

[MIT](LICENSE) © 2026 Adonhb
