# Android 26 键版开发交接（2026-12-13）

本文记录本机这轮开发的可复用步骤与已知限制。产品和完整构建约定以 [Android README](README.md)、[架构说明](../../docs/ARCHITECTURE.md) 和 [贡献指南](../../.github/CONTRIBUTING.md) 为准。不要把设备上的输入内容、个人词库、签名密钥或日志原文提交到仓库。

## 当前状态

- 测试包是 `pinyin` flavor，包名 `app.msime.android.pinyin`；手机已原位安装本地测试版 `0.9.2`（versionCode `9002`），百度输入法仍是系统默认。安装只验证包能被系统接受，首次启用闪退的原因尚未通过设备崩溃栈确认。
- 本轮的 Android UI 改动见 Git 提交 `040d13a`（26 键标点提示）、`34342c2`（预测字母触摸判定）、`7841f77`（候选字与间距）、`34fa148`（最近复制预览）。候选效果和百度的一致性仍需用户实际使用验证。
- 手机上的旧水杉 APK 和本次签名后的 APK 保存在本机备份目录；原百度输入法、其备份和现有水杉应用数据没有删除。备份文件和签名密钥不进 Git。
- 已提交源码推到 [个人 fork 的开发分支](https://github.com/huangjs7/msime/tree/feat/keyboard-ux-adjustments)。GitHub 保存源码；APK、签名密钥、个人备份和可重建的构建缓存不提交。

## 已实现的方向与经验

- 26 键独立版本、百度个性短语导入和本地专业释义分别从 `48f699e`、`80f1f5b` 开始。百度手机词库导出另由 `BaiduMobileDictionaryParser` / `BaiduMobileDictionaryImporter` 处理；解析到的数值字段含义尚不确定，代码没有把它冒充水杉词频。个性短语与手机词库要分别检查，不能由其中一个推断完整个人排序模型。
- 专业英文释义保存在本地，可在候选中查看；候选点击只提交中文。词表编辑在 `candidate/TechnicalGlossaryStore.java` 与 `home/CandidateGlossaryEditor.java`，离线测试使用合成词条。
- 日常输入的响应优先检查主线程上的会话启动和候选重画次数。`15bc366` 减少拼音候选渲染工作，之后又单独调整触摸命中、候选尺寸、光标与快速删除。用户反馈当前响应较快，但没有可复用的量化延时结论。
- 首次启用偶发闪退仍待手机复现和崩溃栈定位。不要把 Java 编译通过或 ADB 安装成功当作运行稳定性证明。

## 代码入口与系统接口

| 工作 | 入口 / Android 接口 |
| --- | --- |
| 输入法生命周期和键盘绘制 | `java/app/msime/android/core/MSIMEInputService.java`，`InputMethodService.onStartInput`、`onStartInputView`、`onFinishInput`；首次弹出的问题先在这里检查。 |
| 26 键触摸与标点 | `core/ImeLetterRows.java`、`keyboard/KeyboardKeyArea.java`；触摸区调整只改变命中判断，不改变按键外观。 |
| 候选与英文释义 | `core/ImeCandidateStrip.java`、`core/ImeCandidates.java`；选择中文候选时通过 `InputConnection.commitText` 上屏，英文仅显示。 |
| 编辑器交互 | `core/InputConnectionGuard.java` 包装 `commitText`、`deleteSurroundingText`、`requestCursorUpdates` 等调用；光标和选区使用 UTF-16 下标，删除表情时留意码点与代码单元。 |
| 复制后快捷粘贴 | `clipboard/RecentClipboardSuggestion.java` 管 30 秒展示状态；服务用 `ClipboardManager.addPrimaryClipChangedListener`、`getPrimaryClipDescription`、`getPrimaryClip` 读取当前剪贴板。其预览不要求持久化剪贴板历史开启；密码框、敏感剪贴板和不做个性化学习的输入框应继续由现有隐私判断过滤。 |
| 输入算法与词库 | `core/NativeClient.java` 经 JNI 调用 `native/`、`crates/host-api` 和 Rust 引擎。宿主负责显示与编辑器交互，排序和拼音组字在共享运行时。百度个性短语和手机词库导入代码在 `java/app/msime/android/dictionary/`；解析器测试在 `tests/dictionary/`。 |

## 本轮遇到的问题

1. Windows 上的 `verifyNativeArtifacts` 明确只支持 macOS/Linux，仓库的正式 `build-apk.sh` 还要求固定 NDK、Rust 目标和词库资源。只改 Java UI 时，本轮核对了 JNI/原生源码未变、已有 `arm64-v8a` 库与旧 APK 打包中间产物一致，才在本地 Gradle 构建中跳过该校验。**改动 JNI、Rust、词库资源或换设备架构时不能复用这条捷径。**
2. Debian 虚拟机根分区曾写满；清理 `/tmp` 中旧的水杉构建目录后约有 2.9 GB 可用，虚拟机仍在运行。宿主存放虚拟机的 E 盘仍只剩约 0.2 GB，挂起和磁盘继续增长的问题没有解决。之后要做完整原生构建，先关闭虚拟机，备份并迁移整台虚拟机到有足够空间的磁盘，再扩容虚拟磁盘和来宾分区；不要在运行或挂起状态移动虚拟机文件，更不能单独删除 VMDK 或运行中的 `.vmem`。按仓库要求，开始新构建前预留至少 50 GB 空间。
3. Gradle 离线构建最初缺几个 Maven JAR；Google Maven 直连下载超时。本轮使用本机临时 Gradle init script 指向可达镜像，补齐依赖后打包成功。镜像只作为下载来源，依赖版本由项目锁定；不要把临时脚本或 Gradle 缓存提交。
4. 本机默认 Android debug 密钥与手机已安装的水杉 `0.9.1` 签名不同。原位安装必须使用**原安装签名**，且 versionCode 高于手机现有版本。本轮从已有构建虚拟机取回原 debug 密钥，校验证书 SHA-256 与手机已安装 APK 一致，再把新包签为 `0.9.2`。密钥仅留在本机用户目录，不能放进仓库。签名不匹配时停止，不能靠卸载来“解决”。
5. 旧 APK 的文件时间早于本轮源码改动，不能直接拿旧包安装。每次安装前核对构建任务实际执行、APK 修改时间、包名、versionCode、签名与 SHA-256。
6. 安装后已执行 Gradle `clean`，并清除本机两份工作树里明确为未跟踪的构建缓存。下次构建需重新生成中间产物，部分 Gradle 依赖可能重新下载；已签名 APK 与匹配手机旧安装的密钥另存，不能指望 `app/build` 目录还在。

## 下次构建与安装

正式构建优先在有足够磁盘空间且依赖齐全的 Linux 环境运行 `MSIME_EDITION=pinyin bash platforms/android/build-apk.sh <已锁定词库目录>`。以下是**仅 Java UI 改动**时本机已经走通的增量路径；先确认原生源码、JNI 接口和词库资源没有变化，并确保旧原生库经过校验。

```powershell
# 在 platforms/android/gradle-app 执行。按本机实际 JDK/SDK 路径调整。
$env:JAVA_HOME = 'D:\Android\jbr'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:GRADLE_USER_HOME = (Resolve-Path '.\work\gradle-home').Path

# 版本号必须高于手机已安装版本。PowerShell 中将 -P 参数整个加引号。
$version = '0.9.3' # 下一次安装时按实际已安装版本调整
.\gradlew.bat -I F:\msime-temp\android-mirror.gradle "-PmsimeVersion=$version" :app:assemblePinyinDebug -x :app:verifyNativeArtifacts
```

本机镜像脚本 `F:\msime-temp\android-mirror.gradle` 仅包含 `maven.aliyun.com/repository/google` 和 `/central` 两个依赖仓库，放在仓库外。若网络恢复，可不用 `-I`；若改用别的仓库，仍要遵守项目依赖版本。生成的 `app/build/outputs/apk/pinyin/debug/app-pinyin-debug.apk` 会由本机默认 debug 密钥签名，**不能直接覆盖本机手机上的旧版本**。本机匹配旧安装的密钥在 `$env:USERPROFILE\.android\msime-vm-debug.keystore`；以后换设备或旧安装来源，必须重新核对证书。

```powershell
# 在仓库根目录执行；先用 adb devices 确认手机显示 device。
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$apk = 'platforms/android/gradle-app/app/build/outputs/apk/pinyin/debug/app-pinyin-debug.apk'
$version = '0.9.3' # 与构建时一致
$signed = "F:\msime-apk-backups\app-pinyin-$version-$(Get-Date -Format yyyyMMdd).apk"
if (Test-Path -LiteralPath $signed) { throw '签名包已存在，先换文件名以保留旧包' }
& "$sdk\build-tools\35.0.0\apksigner.bat" sign --ks "$env:USERPROFILE\.android\msime-vm-debug.keystore" --ks-key-alias androiddebugkey --out $signed $apk
& "$sdk\build-tools\35.0.0\apksigner.bat" verify --verbose --print-certs $signed
& "$sdk\build-tools\35.0.0\aapt.exe" dump badging $signed
& "$sdk\platform-tools\adb.exe" shell settings get secure default_input_method
& "$sdk\platform-tools\adb.exe" install -r $signed
& "$sdk\platform-tools\adb.exe" shell dumpsys package app.msime.android.pinyin
& "$sdk\platform-tools\adb.exe" shell settings get secure default_input_method
```

安装前把手机里现有 APK 用 `adb shell pm path app.msime.android.pinyin` 找到，再 `adb pull` 到仓库外；保留百度输入法与个人数据。`adb install -r` 是原位更新，不能执行 `adb uninstall` 或 `pm clear`。ADB 显示 `unauthorized` 时须在已解锁手机上确认授权；若报无法创建 `.android` 目录，先检查主机用户目录环境变量和权限。需要排查首次启用闪退时，只收集水杉进程相关的 `AndroidRuntime` 崩溃栈，使用合成输入，不采集真实聊天或词库内容。

## 验证边界

本轮 `:app:assemblePinyinDebug` 与签名校验通过，ADB 返回安装成功，系统显示 `0.9.2`，默认输入法仍是百度。尚未在用户打开水杉键盘时验证首次启用稳定性、最近复制预览或候选字号的实际触感；这些需真机复现或用户使用反馈。代码提交前继续运行 `pnpm run verify-notes` 及适用的 Android 快速门禁；Windows 缺原生工具链时要明确记录未运行的部分。
