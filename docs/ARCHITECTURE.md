# 架构与取舍

记录「为什么这么做」，避免以后有人（包括未来的我）推翻时不知道代价。

## 一、为什么是纯 Kotlin + Compose，而不是 Flutter

需求只有 Android、只有一个界面、核心能力全在系统层（通知 action、精确闹钟、开机广播）。

- Flutter 要多一层插件通道：通知按钮点击 → 插件 → Dart → 平台 → 写库，链路长，调试成本高。
- 纯 Kotlin 的 action 按钮直接是 `BroadcastReceiver`，点击到落库中间没有任何桥接。
- 包体差距明显：4–6MB vs 15MB。对一个「一天只开一次」的工具，体积就是安装意愿。

放弃的是未来上 iOS 的便利。如果那天真的来了，UI 逻辑（日历网格、连续天数）是纯函数，重写成本可控。

## 二、为什么存储用 JSON 文件而不是 Room

一年最多 365 行、四个字段、零查询需求（只有「按日期取一条」和「按月份统计条数」，都是内存里遍历 Map）。

- Room 要引 KSP、要写 DAO、要处理迁移；JSON 一次 `writeText` 就够。
- 关键收益：**一份文件就是完整备份**。产品承诺「数据只在本机」，那么导出必须可信——直接把 `filesDir/checkins.json` 交给系统分享面板，用户拿到的是可读原文。
- 写盘用「临时文件 + 重命名」，避免写到一半掉电留下半截 JSON。
- 何时该换：出现多习惯、按标签筛选、跨年大数据量统计时。届时 JSON → Room 的迁移脚本很短。

## 三、闹钟：一次只排一个

`AlarmManager` 批量排未来 N 天是常见的错：系统清理、时区变更、用户改规则，任一件都会让排程失准且难修。

做法：每次触发后立刻排下一次。

```
ReminderReceiver.onReceive → 发通知 → scheduleNext()
BootReceiver.onReceive    → scheduleNext()
改时间 / 改规则           → scheduleNext()（内部先 cancel）
```

`scheduleNext()` 从今天开始向后找第一个「提醒日 + 时间点在未来」，最多找 400 天，找不到就放弃（不超过一年的空转）。

精确闹钟权限被拒时降级为 `setAndAllowWhileIdle`，可能延迟数分钟——这是 Android 的既定行为，不假装能做到。

## 四、通知按钮的落库路径

```
用户点 OK
  → ActionReceiver.onReceive（无 UI 启动）
  → goAsync() + 后台线程
  → CheckInStore.set(date, OK, source=1)   // 同步写 JSON
  → 成功：取消通知
  → 失败：发「打卡未保存」通知
  → pendingResult.finish()
```

`goAsync()` 必须配 `finish()`，否则系统会判定广播超时。落库失败绝不能静默——用户以为点成功了、日历却空着，这比报错更糟。

## 五、节假日表为什么是空的

`assets/holidays.json` 目前 `days: []`。

不是遗漏，是**拒绝编造**。中国法定节假日与调休安排每年由国务院办公厅发布，日期不是能靠推理得出的东西。填入错误的日期比没有数据更危险：用户会以为元旦那天不该提醒，或者调休那天被跳过。

空表的降级行为已实现并有测试口径（PRD E10）：`HolidayTable[date] == null` 时只看星期。设置页会显示「节假日数据待补充」。

填充方式见 `holidays.json` 里的 `_schema` 字段。填充后需要重新构建 —— 这是纯离线的代价，也是它的优点。

## 六、没有 INTERNET 权限

Manifest 里没有 `android.permission.INTERNET`。

这不是「暂不联网」，是结构性保证：没有权限，任何第三方 SDK、任何手滑的代码都发不出请求。README 里可以写「离线」，但权限表是能验证的事实。

代价：节假日表只能随版本更新（已接受，见 PRD D8）。

## 七、有意留下的欠账

| 欠账 | 影响 | 什么时候补 |
| --- | --- | --- |
| 应用图标缺失 | 系统显示默认图标 | 首次真机验证前 |
| 首次引导页未做 | 首启直接进日历，用默认习惯名 | V1 收尾 |
| 导出 CSV 未实现 | 只能手动取 json | 与引导页一起 |
| 无单元测试 | 规则正确性靠人工验证 | 加 `RulesTest`，优先覆盖跨节假日 streak |

清单同步在 [HANDOFF.md](HANDOFF.md)。
