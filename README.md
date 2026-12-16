# LuckyWheel · 幸运大转盘 1.0.0

LuckyWheel 在 Paper 世界里用原版 TextDisplay、BlockDisplay 和 Interaction 生成实体转盘。玩家在正面靠近盘面，右键开始抽奖。默认从全服在线账号中等概率抽取一人，8 秒后停转，全服看到聊天与 Title 公告。

## 安装

**[下载 LuckyWheel-1.0.0.jar](https://raw.githubusercontent.com/ex55kk/LuckyWheel/main/dist/LuckyWheel-1.0.0.jar)** · [查看 SHA-256 与版本测试结果](TEST_REPORT.md)

1. 准备 [Paper 服务端](https://papermc.io/downloads/paper)。1.21.11 使用 JDK 21 或 25，26.1 系列及之后使用 JDK 25。测试构建号和覆盖范围见 [测试报告](TEST_REPORT.md)。
2. 正常关闭服务器。将 **LuckyWheel-1.0.0.jar** 放进服务端根目录下的 `plugins/`。只放一份该插件。源码压缩包和构建工具不用放入服务器。
3. 启动 Paper。控制台输入 `lw version`，确认返回 LuckyWheel、Paper 版本与 Java 版本。首次运行会生成 `plugins/LuckyWheel/`。
4. 用 OP 账号进入世界，找到一面空旷墙壁。为直径 8 格的盘面预留至少 4 格半径，并给标题、底部提示留出空间。
5. 依次执行下方指令。第一条执行后，先右键墙壁上想作为圆心的方块。放错位置可用 `/lw move lottery` 重新选择。

```text
/lw create lottery wall 128px
/lw theme lottery pastel
/lw duration lottery 10
```

靠近圆心或盘面任意扇区，右键抽奖。默认没有额外奖励。普通玩家自带使用及抽奖权限，管理员可用 `/lw spin lottery` 进行操作。抽奖后输入 `/lw history lottery` 查看记录。

无需安装其他插件、客户端模组或资源包。客户端沿用原版字体，客户端已有的字体包可能改变几何尺寸。服务端目标是常规 Paper 的主线程调度模型，不宣称支持 Folia 或其他核心。

## 常见操作

| 目标 | 操作 |
| --- | --- |
| 自动识别表面 | `/lw create demo auto 64px` 后右键地面、墙或天花板 |
| 旋转盘面所在平面 | `/lw rotate demo 15 -25 10` |
| 修改直径 | `/lw size demo 10b`，其中 1b 等于 16px |
| 自定义名单 | `/lw mode demo custom` 后使用 `/lw entry add demo 谢谢参与` |
| 开启加权模式 | `/lw mode demo weighted`，再用 `/lw entry weight demo e1 3` |
| 提前结束且保留已抽结果 | `/lw stop demo` |
| 撤销本轮且不发奖 | `/lw cancelspin demo` |
| 查看权重、历史与统计 | `/lw entry list demo`、`/lw history demo`、`/lw stats demo` |
| 调整使用范围 | `/lw permission demo myserver.vip` |
| 排查盘面不显示 | 到转盘所在世界附近执行 `/lw debug demo`，检查是否已隐藏、实体预算和区块加载情况，再执行 `/lw repair demo` |
| 卸载 | 停服，备份整个 `plugins/LuckyWheel/`，移除插件 JAR。盘面不修改地图方块 |

## 开发与构建

源码为标准 Maven 项目。Windows 下安装 [JDK 21 或 25](https://adoptium.net/temurin/releases/)，推荐设置 `JAVA_HOME` 为 JDK 目录。Git 仅用于管理源码，Maven Wrapper 会下载并校验 Maven 3.9.11，首次构建需要访问 Maven Central 和 PaperMC 仓库。

在项目根目录任选一条命令。

```powershell
.\build.bat
.\build.ps1
.\mvnw.cmd clean verify
```

已有 Maven 也可运行 `mvn clean verify`。Linux 和 macOS 可运行 `sh mvnw clean verify`。成功后安装包位于 `dist/LuckyWheel-1.0.0.jar`。构建以 Paper API 1.21.11 为 provided 依赖，字节码采用 Java 21，无服务端或 API 重打包。

## 维护索引

- [指令与权限](COMMANDS.md) 包含 76 种指令用法、18 个权限节点及完整加权奖池示例。
- [配置与性能](CONFIGURATION.md) 说明配色、动画、文件格式、历史、交互和资源上限。
- [测试报告](TEST_REPORT.md) 区分纯 Java、实际 Paper、协议客户端以及仍需人工确认的视觉项目。
- [变更记录](CHANGELOG.md) 与 [许可证](LICENSE)。

代码入口为 `com.luckywheel.LuckyWheelPlugin`。WheelManager 维护运行状态，Lottery、SpinGate 与 WheelAnimation 负责抽样、互斥和时间轴，Geometry、Frame、WheelTransformation 与 HitGrid 负责几何，WheelRenderer 与 EntityPool 管理实体，WheelListener 处理放置、点击和生命周期。Storage、HistoryManager、RewardManager 与 BroadcastManager 分别负责配置、记录、奖励和播报。
