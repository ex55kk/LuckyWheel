<h1 align="center"><img src="docs/header.svg" alt="LuckyWheel · 幸运大转盘" width="100%"></h1>

**[下载插件](https://raw.githubusercontent.com/ex55kk/LuckyWheel/main/dist/LuckyWheel-1.0.0.jar)**　·　[指令与权限](COMMANDS.md)　·　[奖池示例](COMMANDS.md#可直接尝试的加权奖池)　·　[配置](CONFIGURATION.md)　·　[版本实测](TEST_REPORT.md)

**今晚谁先上台？** 找面空墙挂个转盘，让观众上来右键。在线玩家的名字绕着指针转，默认 8 秒后停下，中奖名字同时出现在聊天栏和屏幕中央。

不想抽人也行。把名字换成「钻石 ×64」和「再来一次」，权重设成 1 和 3，钻石就占四分之一圈。转盘停在哪一格，大家都看得见。

## 把第一个转盘挂上墙

1. 准备 [Paper](https://papermc.io/downloads/paper)。1.21.11 用 JDK 21 或 25，26.1 系列及以后用 JDK 25。[实测版本和 SHA-256](TEST_REPORT.md) 单独列出。
2. 停服，把 `LuckyWheel-1.0.0.jar` 放进 `plugins/`，只保留一份。开服后在控制台输入 `lw version` 检查版本，首次运行会生成 `plugins/LuckyWheel/`。
3. 用 OP 账号站到墙前。给盘面留出 **8 格直径**，上下再给标题和提示留点空位。输入下面这条命令。

```text
/lw create lottery wall 128px
```

**现在右键墙面，点的位置就是圆心。** 放偏了可以用 `/lw move lottery` 重选。站到盘面正面，靠近后再右键一次就开转。想换成柔和的配色、把动画延长到 10 秒，再输入下面两条命令。

```text
/lw theme lottery pastel
/lw duration lottery 10
```

默认等概率抽取全服在线账号，普通玩家也能转。管理员可用 `/lw spin lottery` 开转，用 `/lw history lottery` 查结果。默认只公布名字，发物品需要另配 [奖励指令](COMMANDS.md#奖励变量)。

## 选哪种奖池

| 想抽什么 | 模式 | 规则 |
| --- | --- | --- |
| 现场抽一位玩家 | `online` | 每个符合筛选条件的在线账号一份 |
| 从节目单里选下一首 | `custom` | 每条自定义内容一份 |
| 玩家名单里加一个「全员合唱」 | `mixed` | 在线账号和自定义项放在一起，逐项等概率 |
| 奖品有常见和稀有之分 | `weighted` | 只用自定义项目，按权重划分扇区 |

> [!TIP]
> 要提前揭晓，用 `/lw stop lottery`，本轮照常结算。要作废，用 `/lw cancelspin lottery`，本轮不发奖。

## 常见操作

下面以名为 `demo` 的转盘为例。操作刚才挂上墙的转盘时，把 `demo` 换成 `lottery`。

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

无需安装其他插件、客户端模组或资源包。客户端沿用原版字体，客户端已有的字体包可能改变几何尺寸。服务端目标是常规 Paper 的主线程调度模型，不宣称支持 Folia 或其他核心。

<details>
<summary><strong>自己编译 · Maven Wrapper</strong></summary>

源码为标准 Maven 项目。Windows 下安装 [JDK 21 或 25](https://adoptium.net/temurin/releases/)，推荐设置 `JAVA_HOME` 为 JDK 目录。Git 仅用于管理源码，Maven Wrapper 会下载并校验 Maven 3.9.11，首次构建需要访问 Maven Central 和 PaperMC 仓库。

在项目根目录任选一条命令。

```powershell
.\build.bat
.\build.ps1
.\mvnw.cmd clean verify
```

已有 Maven 也可运行 `mvn clean verify`。Linux 和 macOS 可运行 `sh mvnw clean verify`。成功后安装包位于 `dist/LuckyWheel-1.0.0.jar`。构建以 Paper API 1.21.11 为 provided 依赖，字节码采用 Java 21，无服务端或 API 重打包。

</details>

## 维护索引

- [指令与权限](COMMANDS.md) 包含 76 种指令用法、18 个权限节点及完整加权奖池示例。
- [配置与性能](CONFIGURATION.md) 说明配色、动画、文件格式、历史、交互和资源上限。
- [测试报告](TEST_REPORT.md) 区分纯 Java、实际 Paper、协议客户端以及仍需人工确认的视觉项目。
- [变更记录](CHANGELOG.md) 与 [许可证](LICENSE)。

### 源码入口

代码入口为 `com.luckywheel.LuckyWheelPlugin`。WheelManager 维护运行状态，Lottery、SpinGate 与 WheelAnimation 负责抽样、互斥和时间轴，Geometry、Frame、WheelTransformation 与 HitGrid 负责几何，WheelRenderer 与 EntityPool 管理实体，WheelListener 处理放置、点击和生命周期。Storage、HistoryManager、RewardManager 与 BroadcastManager 分别负责配置、记录、奖励和播报。
