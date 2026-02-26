# 奶奶助手 - 语音打电话 / 接听 / 微信

面向长辈的安卓语音助手：通过**语音**打电话、接听来电、打开微信并发起微信语音通话。

## 功能

| 功能 | 说明 |
|------|------|
| **语音拨号** | 说「打电话给张三」或「打给李四」，从通讯录查找并拨打 |
| **来电接听** | 有电话来时弹出大界面，可**说「接听」**或点绿色按钮接听 |
| **打开微信** | 说「打开微信」直接打开微信 |
| **微信语音** | 说「给张三打微信」会打开微信；若开启无障碍服务，可辅助在微信里找联系人（需在微信内手动点一次语音通话） |

## 打包 APK（不必须用 Android Studio）

### 没有 Android Studio？用 GitHub 自动打包（推荐）

1. 在 [GitHub](https://github.com) 注册/登录，新建一个仓库（例如 `voice-assist`）。
2. 把本地的 `love` 项目整个文件夹推送到该仓库（用 Git 或网页上传）。
3. 打开仓库页面 → 顶部 **Actions** → 左侧选择 **Build APK** → 点 **Run workflow** 运行一次。
4. 跑完后在同一页的这次运行里点进去，在 **Artifacts** 里下载 **app-debug-apk.zip**，解压得到 `app-debug.apk`，拷到奶奶的安卓手机安装即可。

之后每次推代码到 `main`/`master` 分支也会自动打一版，APK 都在对应那次运行的 Artifacts 里下载。**全程不需要在你电脑上装 Android Studio 或 Android SDK。**

---

### 本机用命令行打包（需已生成 gradlew）

在项目根目录下打开终端，执行：

- **Windows**：`.\gradlew.bat assembleDebug`
- **Mac / Linux**：`./gradlew assembleDebug`

APK 位置：`app/build/outputs/apk/debug/app-debug.apk`。

若还没有 `gradlew`，需先用 Android Studio 打开项目一次生成，或从别的电脑拷一份带 gradlew 的项目过来。

### 用 Android Studio 打包

打开项目 → 菜单 **Build → Build Bundle(s) / APK(s) → Build APK(s)**，APK 路径同上。

## 使用步骤

1. **安装**  
   将上面生成的 APK 拷贝到奶奶的安卓手机并安装；或用数据线连接电脑，在 Android Studio 里点 Run 直接安装。

2. **授权**  
   首次使用按提示授予：
   - 麦克风（录音）
   - 通讯录
   - 电话（拨号、接听、读取状态）

3. **接听电话**  
   来电时会出现全屏界面，显示号码，说「**接听**」或点绿色「接听」按钮即可。

4. **拨打电话**  
   打开应用 → 点击大蓝色「按住说话」→ 说出「打电话给 XXX」或「打给 XXX」。

5. **微信**  
   - 说「打开微信」即可打开微信。  
   - 说「给 XXX 打微信」会先打开微信，若在**设置 → 无障碍**里为「奶奶助手」开启了无障碍权限，应用会尝试在微信界面中辅助查找该联系人（微信版本更新可能导致需手动点一下联系人或「语音通话」）。

## 技术说明

- **语音识别**：系统自带 `SpeechRecognizer`（中文）。
- **拨号 / 接听**：系统电话 API + Android 8.0+ 的 `TelecomManager.answerRingingCall()`。
- **微信**：无公开接口直接发起通话，只能打开微信；通过可选的无障碍服务在微信界面中辅助点击，效果依赖微信界面结构，可能随版本变化。

## 环境

- Android Studio 或兼容的 IDE
- 最低 Android 7.0（API 24），建议 Android 8.0+（接听更稳定）
- 已安装微信（包名 `com.tencent.mm`）时才能使用「打开微信」和「给 XXX 打微信」

## 项目结构（简要）

```
app/src/main/
├── java/.../voiceassist/
│   ├── MainActivity.kt           # 主界面、语音入口
│   ├── VoiceHelper.kt            # 语音识别 + TTS
│   ├── PhoneHelper.kt            # 拨号、接听
│   ├── WeChatHelper.kt           # 打开微信
│   ├── WeChatAccessibilityService.kt  # 微信无障碍辅助（可选）
│   ├── IncomingCallActivity.kt   # 来电全屏接听界面
│   ├── IncomingCallReceiver.kt   # 监听来电
│   └── VoiceCommandParser.kt     # 解析「打电话给」「打开微信」等
├── res/
└── AndroidManifest.xml
```

祝奶奶使用顺利。如有问题可先检查权限和系统「默认电话应用」或「无障碍」设置。
