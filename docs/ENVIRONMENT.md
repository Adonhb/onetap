# 环境与构建

本项目的常态是：**在临时机器上写代码，不在本地编译**。所以构建能力放在 CI。

## 一、临时环境下怎么干（推荐路径）

需要的东西只有 git（或直接改仓库里的文件）。

```bash
git clone https://github.com/Adonhb/one-tap.git
# 改代码
git commit -m "feat: xxx"
git push
```

push 之后：

1. 打开仓库的 **Actions** 标签页
2. 点最新一次 `build` 运行
3. 页面底部 **Artifacts** → 下载 `one-tap-debug`
4. 解压得到 `app-debug.apk`，传到手机安装

首次运行需要 3–6 分钟（要下载 Gradle 与依赖），之后有缓存会快。

## 二、本机有 JDK 时（可选）

要求：

| 项 | 版本 |
| --- | --- |
| JDK | 17（AGP 8.7 要求） |
| Android SDK | Platform 35 + Build-Tools 35 |
| Gradle | 8.9（CI 自动装；本地可直接用系统 gradle） |

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
gradle assembleDebug --no-daemon
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

没有 Gradle wrapper（仓库里没提交 `gradle/wrapper/`），所以本地用系统 `gradle` 或主动 `gradle wrapper` 生成一份——生成后请提交，CI 与本地就统一了。

`local.properties` 不提交，本地需要自己写 `sdk.dir=...`。

## 三、这台机器当前的实际状况（2026-12-06 探测）

| 工具 | 状态 |
| --- | --- |
| git | 2.55.0 ✅ |
| Node | v22.23.4 ✅ |
| Python | 3.13.14 ✅ |
| JDK | ❌ 无 |
| Gradle | ❌ 无 |
| Android SDK | ❌ 无 |
| flutter | ❌ 无 |
| gh CLI | ❌ 无 |
| git 凭证 | ❌ 无（推代码走 GitHub 连接器） |

结论：这台机器只能写代码、跑 HTML 原型，不能出 APK。出包装备换到 CI 或换台机器。

## 四、换机恢复清单

1. `git clone https://github.com/Adonhb/one-tap.git`
2. 读 `docs/HANDOFF.md`（当前做到哪、下一步是什么）
3. 读 `docs/PRD.md`（需求与决策，完整版在资料库）
4. 确认分支：`git log --oneline -5`
5. 直接开工，不需要装 SDK——验证一律推 CI

## 五、原型预览

`prototype/index.html` 是纯静态单文件，双击即可在浏览器打开，无依赖、无构建。

它同时也发布为资料库页面，手机浏览器可直接看。
