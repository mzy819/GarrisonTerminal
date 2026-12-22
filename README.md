# 卫戍终端 0.2.0 录屏适配测试版

1. 安装新版。进入干员选择，仅勾选标有「可识别」的目标。数量填写本次还需要购买的张数。已有一张灰喉时，再买两张就填 2。程序不读取场上已有数量。
2. 抓牌方案 → 编辑规则。原默认保留 10 点，首次试用建议改为 0，刷新上限设为 1。余额不够买目标时会暂停。
3. 在控制台点自动抓牌，按提示开启无障碍服务「卫戍终端 · 商店控制」，返回后再次打开自动模式。它会检查前台包名，在游戏内截屏并模拟点击。画面在本机内存处理。默认演示只计时。
4. 开启悬浮面板并授权。将面板移到左上角，进入游戏横屏商店再点开始。暂停保留本次进度，停止清零。面板关闭也会停止。
5. 点卡后识别同格确认购买，再点第二次。三合一由游戏处理，识别三张零费奖励后优先选未完成的目标，同优先级按添加顺序。未命中时请手选奖励，回到普通商店再点继续。手选不计入自动购买数。

自动模式仅适配 Android 11+、20∶9 全屏、录屏所示三个干员位、普通卡 2 费和刷新 1 费。适配资金 0–5，不支持更高余额或不同商店布局。仅允许 com.hypergryph.arknights 和 com.hypergryph.arknights.bilibili。奖励按零费三选一界面判断，未直接读取调度等阶。未识别卡会阻止自动刷新。出现无法确认的交易时请停止并核对剩余目标。

可识别名单为灰喉、地灵、慕斯、幽灵鲨、杰克、夏栎、深靛、承曦格雷伊、锡人、哈洛德。其他名字可保存配置。模板来自提供的两段录屏，已用同源抽帧验证。未在手机实测，仍可能误识别或误点。


Shop.java 识别画面，Buyer.java 判断购买与刷新，TapService.java 负责无障碍截屏和点击。Replay.java 需要本地原始录屏抽帧，未附入源码包。

## 构建

方法一：Android Studio 打开本目录，安装 Android SDK 35，使用 JDK 17 及 Gradle 8.9 同步后构建。AGP 版本固定为 8.7.3。工程未附带 Gradle wrapper；Android Studio 可配置本机 Gradle。

方法二：使用 Python 3、JDK 17+、Android SDK Platform 35 与 Build Tools 35.0.0，无需下载 Gradle 依赖：

```powershell
python build_apk.py --java-home "D:\tools\jdk17" --android-jar "D:\Android\Sdk\platforms\android-35\android.jar" --build-tools "D:\Android\Sdk\build-tools\35.0.0" --output "D:\build\GarrisonTerminal.apk" --keystore "D:\private-build\development.jks"
```

脚本生成开发签名 APK，并运行官方 apksigner 校验。密钥是本地开发用途；不要把签名密钥提交到源码仓库。后续更新必须使用同一密钥签名。源码包不包含本次构建密钥。

## 验证

```powershell
node tests/model.test.cjs
javac -encoding UTF-8 -d .test-classes app/src/main/java/cn/garrison/terminal/Session.java tests/SessionTest.java
java -cp .test-classes SessionTest
```

如需重跑浏览器交互验证，在工程目录安装 Playwright 后运行 `node tests/ui.test.cjs`；测试使用 Playwright 自带 Chromium，截图保存到 `.test-artifacts/`。首次需执行 `npx playwright install chromium`。

