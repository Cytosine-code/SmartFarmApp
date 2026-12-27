# SmartFarmApp（智慧农业控制 APP）

《移动应用软件开发技术》大作业设计源码。Java + XML，包名 `com.example.smartfarm`。

## 运行步骤

1. 启动数据服务（工程根目录已带 `db.json`）：

   ```bash
   cd SmartFarmApp
   npx json-server --watch db.json --port 3000
   ```

2. 编译 APK（不需要安装 Android Studio，任选其一）：

   - **GitHub Actions 云端构建（推荐，本机零安装）**：把本目录 push 到 GitHub 仓库，`Actions` 里的 **Build Debug APK** 工作流会自动运行（也可以在 Actions 页面手动点击 *Run workflow*）。构建完成后进入该次运行，在页面底部 **Artifacts** 下载 `SmartFarmApp-debug-apk.zip`，解压即得 `app-debug.apk`。
   - **本机命令行**：安装 JDK 25（工程 `gradle/gradle-daemon-jvm.properties` 要求 toolchain 25）与 Android SDK（platform 37.0、build-tools 36.0.0），然后在工程根目录执行 `gradlew.bat assembleDebug`，APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。
   - 版本：AGP 9.5.0 / Gradle 9.6.0 / JDK 25，compileSdk 37、minSdk 26。

3. 安装并运行（手机或模拟器需 Android 8.0 及以上）：

   - 真机开启 USB 调试后连接电脑，执行 `adb install -r app-debug.apk`；第三方安卓模拟器（MuMu、雷电等）可直接把 APK 拖进模拟器安装。
   - 本工程 `net/RestClient.java` 的 `BASE_URL` 已设为 `http://127.0.0.1:3000`（USB 真机调试用）：手机开启 USB 调试连接电脑后执行 `adb reverse tcp:3000 tcp:3000`，把手机的 `127.0.0.1:3000` 转发到电脑上的 json-server。若使用 Android 官方模拟器，把 `BASE_URL` 改为 `http://10.0.2.2:3000`；若用真机走局域网，改为电脑的局域网 IP（`ipconfig` 查看，json-server 需加 `--host 0.0.0.0`、防火墙放行 3000 端口）。

4. 默认账号：`admin`，密码：`123456`。

## 说明

- 默认使用**模拟网关**（约 2.2 秒一帧，数据经 `$DATA` 帧编码再解析，与真实链路一致）；在「设备」页可切换为**蓝牙网关**（经典蓝牙 SPP，UUID `00001101-0000-1000-8000-00805F9B34FB`，需先与模块配对；Android 12 及以上会申请 `BLUETOOTH_CONNECT / BLUETOOTH_SCAN` 权限，失败自动回退模拟网关）。
- 阈值预警与设备联动规则保存在 `db.json` 的 `rules` 资源中；「灌溉」「光照」页的自动开关与「监测 → 阈值预警规则」页共用同一份规则。
- 预警与联动引擎 `service/AutomationEngine.java`、帧编解码 `gateway/FrameCodec.java` 为纯 Java，不依赖 Android SDK，可单独编译运行测试。
