# SystemHelper 检测助手（Android）

这是一个独立的 Android 自查工具，不是原始 `com.mobiletools.systemhelper` 应用，也不会修改或替换它。

## 第一版功能

- 检查目标包名 `com.mobiletools.systemhelper` 是否可见 / 已安装
- 显示版本名称、版本代码、启用状态
- 显示 APK 安装路径、安装来源及系统应用标记
- 读取 APK 签名证书 SHA-256，并与研究仓库记录的证书指纹比对
- 在本机生成文本检测报告，并通过 Android 分享面板导出

## 隐私与权限

- 不申请网络权限，不上传设备信息
- 仅通过 Android PackageManager 查询一个明确指定的包名
- 不读取目标应用私有目录、聊天内容或个人文件
- 不执行禁用、清除、卸载、拦截或其他设备变更操作

Android 11 及以上使用 Manifest 中的 `<queries>` 精确声明目标包可见性。普通应用无法仅凭自身权限读取系统级 Alarm / Job 队列或其他应用的完整运行状态，因此这些能力不作虚假承诺。

## 云端构建

GitHub Actions 会在 `feature/android-detector` 分支收到相关提交时自动构建，也可以在 Actions 页面手动运行 **Build Android APK**。

构建完成后打开对应 workflow run，在 **Artifacts** 下载 `SystemHelper-Detector-debug`，解压后安装其中的 APK。Debug APK 仅用于测试；正式发布前应配置自己的 release 签名密钥。

## 构建参数

- Kotlin
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- JDK 17
- compileSdk 35 / minSdk 26 / targetSdk 35
