# LuckyWheel 指令与权限

[← LuckyWheel](README.md)　/　[配置说明](CONFIGURATION.md)　/　[加权奖池](#可直接尝试的加权奖池)　/　[奖励变量](#奖励变量)

想少打几次转盘名，可以先执行 `/lw select nearest`。选中最近的转盘后，用 `/lw info @` 查看信息，再用 `/lw theme @ pastel` 换色。控制台请写实际 ID。

| 用途 | 跳到对应命令 |
| --- | --- |
| 建盘 | [放置与管理](#放置与管理) · [尺寸与姿态](#尺寸与姿态) · [颜色](#颜色) |
| 开奖 | [参与项目与筛选](#参与项目与筛选) · [动画](#动画) · [抽奖控制](#抽奖控制) |
| 结算 | [播报](#播报) · [奖励与附加权限](#奖励与附加权限) · [历史与维护](#维护历史与帮助) |
| 授权 | [18 个权限节点](#权限节点) · [奖励变量](#奖励变量) |

主指令 `/luckywheel`，别名 `/lw`、`/wheel`。游戏内用 `/lw help [页码]` 查看有权限使用的指令，用 Tab 补全选项。尖括号表示必填，方括号表示可选，输入时去掉括号。

## 权限节点

| 节点 | 默认授予 | 用途 |
| --- | --- | --- |
| `luckywheel.use` | 所有玩家 | 使用、帮助与列表 |
| `luckywheel.spin` | 所有玩家 | 右键或命令抽奖 |
| `luckywheel.admin` | OP | 全部权限、保存和设置附加权限 |
| `luckywheel.create` | OP | 创建、复制 |
| `luckywheel.remove` | OP | 删除 |
| `luckywheel.edit` | OP | 管理及控制轮次 |
| `luckywheel.move` | OP | 位置与朝向 |
| `luckywheel.size` | OP | 尺寸和指针 |
| `luckywheel.color` | OP | 主题及配色 |
| `luckywheel.entry` | OP | 参与项、筛选与权重 |
| `luckywheel.animation` | OP | 动画设置 |
| `luckywheel.broadcast` | OP | 结果公告 |
| `luckywheel.reward` | OP | 管理控制台与玩家奖励指令，仅授予可信管理员 |
| `luckywheel.reload` | OP | 重载 |
| `luckywheel.history` | OP | 历史与统计 |
| `luckywheel.debug` | OP | 诊断与修复 |
| `luckywheel.cleanup` | OP | 清理遗留实体 |
| `luckywheel.bypass.cooldown` | OP | 忽略冷却，不绕过旋转锁 |

`luckywheel.admin` 包含其余全部节点。普通抽奖必须同时有 `use` 和 `spin`。设置转盘专用权限后，还需具备该节点。使用 `/lw permission lottery -` 清除附加权限。只给负责内容的人员授予 `entry`，避免将 `admin`、`reward` 授予不受信任的账号。

## 76 种指令用法

下表权限均省略 `luckywheel.`。带奖励的项目被删除、修改名称或权重、覆盖导入、整盘清空或克隆时，会额外校验奖励权限。

### 放置与管理

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw create <ID> [auto\|floor\|wall\|ceiling\|floating] [128px]` | 创建后右键方块放置，默认 128px | `create` |
| `/lw cancel` | 退出放置 | `use` |
| `/lw remove <ID>` | 取消轮次，移除转盘与全部实体，保留历史 | `remove` |
| `/lw list` | 列出转盘 | `use` |
| `/lw info <ID>` | 查看配置与参与人数，奖励指令单独查看 | `edit` |
| `/lw rename <ID> <名称>` | 修改顶部名称 | `edit` |
| `/lw move <ID>` | 重新选择放置位置 | `move` |
| `/lw tp <ID>` | 寻找附近安全落脚点 | `move` |
| `/lw clone <ID> <新ID>` | 复制并开始放置。复制带奖励配置还需要 reward | `create` |
| `/lw select <ID或nearest>` | 选择后可以用 @ 替代 ID | `edit` |
| `/lw hide <ID>` | 隐藏，暂停新抽奖 | `edit` |
| `/lw show <ID>` | 显示 | `edit` |

### 尺寸与姿态

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw size <ID> <尺寸>` | 直径，默认像素，支持 px 和 b | `size` |
| `/lw thickness <ID> <尺寸>` | 实体背板厚度，0 关闭，最大直径的 50% | `size` |
| `/lw position <ID> <X> <Y> <Z>` | 世界坐标 | `move` |
| `/lw offset <ID> <X> <Y> <Z>` | 世界坐标增量 | `move` |
| `/lw rotate <ID> <Yaw> <Pitch> <Roll>` | 绝对角度，单位度 | `move` |
| `/lw facing <ID> <方向>` | north south east west up down | `move` |
| `/lw placement <ID> <模式>` | 改变朝向及下次移动模式 | `move` |
| `/lw pointerangle <ID> <度数>` | 从正上方顺时针计 | `size` |
| `/lw textsize <ID> <倍数>` | 0.05 至 6 | `size` |
| `/lw pointersize <ID> <倍数>` | 0.1 至 3 | `size` |
| `/lw borderwidth <ID> <比例>` | 半径的 0.003 至 0.22 | `size` |

### 参与项目与筛选

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw mode <ID> <模式>` | online custom mixed weighted | `entry` |
| `/lw entry add <ID> [--id=项目ID] <名称>` | 添加，省略 ID 时自动生成 | `entry` |
| `/lw entry remove <ID> <项目ID>` | 删除项目 | `entry` |
| `/lw entry edit <ID> <项目ID> <新名称>` | 修改名称，允许同名 | `entry` |
| `/lw entry clear <ID>` | 清空自定义项目 | `entry` |
| `/lw entry list <ID> [页码]` | 审计项目 ID、名称、权重及颜色 | `entry` |
| `/lw entry weight <ID> <项目ID> <权重>` | 有限正数，weighted 模式生效 | `entry` |
| `/lw entry color <ID> <项目ID> <颜色>` | 项目背景 | `entry` |
| `/lw entry textcolor <ID> <项目ID> <颜色>` | 项目文字 | `entry` |
| `/lw entry import <ID> <文件名>` | 用 import 中的 YAML 替换项目，拒绝内含奖励的文件 | `entry` |
| `/lw entry export <ID> <文件名>` | 写入 export 目录，不导出奖励 | `entry` |
| `/lw exclude add <ID> <玩家>` | 排除账号名或 UUID | `entry` |
| `/lw exclude remove <ID> <玩家>` | 撤销排除 | `entry` |
| `/lw exclude list <ID>` | 查看排除名单 | `entry` |
| `/lw filter <ID> <字段> <值>` | op starter spectator display world radius permission offline，权限用 - 清空 | `entry` |

### 颜色

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw theme <ID> <主题>` | 使用预设，重置盘面统一色与调色板 | `color` |
| `/lw palette <ID> <颜色1> [颜色2 ...]` | 指定循环配色 | `color` |
| `/lw color <ID> <组件> <颜色>` | sector text pointer border hub separator highlight | `color` |
| `/lw randomcolor <ID>` | 重新生成随机配色 | `color` |

### 动画

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw duration <ID> <秒>` | 1 至 600 | `animation` |
| `/lw speed <ID> <圈每秒>` | 转速上限 0.01 至 8 | `animation` |
| `/lw rounds <ID> <最少> <最多>` | 1 至 2000 圈，须符合时长与速度上限 | `animation` |
| `/lw direction <ID> <方向>` | clockwise counterclockwise random | `animation` |
| `/lw animation <ID> <类型>` | smooth linear cubic sine 均为速度缓动 | `animation` |
| `/lw timing <ID> <加速秒> <减速秒> <更新tick> <高亮tick>` | 加减速总长超出时按比例缩短 | `animation` |
| `/lw sound <ID> <true或false>` | 本地音效 | `animation` |
| `/lw particle <ID> <true或false>` | 庆祝粒子 | `animation` |
| `/lw cooldown <ID> <秒>` | 结束后 0 至 86400 秒 | `animation` |

### 抽奖控制

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw spin <ID>` | 开始抽奖，另需 use 及转盘附加权限 | `spin` |
| `/lw stop <ID>` | 平滑提前停止，保留结果 | `edit` |
| `/lw cancelspin <ID>` | 取消本轮，不派奖 | `edit` |
| `/lw reset <ID>` | 空闲归零 | `edit` |
| `/lw refresh <ID>` | 重算并刷新空闲转盘 | `edit` |

### 播报

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw broadcast <ID> <true或false>` | 聊天公告 | `broadcast` |
| `/lw title <ID> <true或false>` | 标题公告 | `broadcast` |
| `/lw actionbar <ID> <true或false>` | 快捷栏公告 | `broadcast` |
| `/lw bossbar <ID> <true或false>` | Boss 血条公告 | `broadcast` |
| `/lw firework <ID> <true或false>` | 无伤害烟花粒子 | `broadcast` |
| `/lw range <ID> <范围>` | all world nearby starter winner | `broadcast` |
| `/lw radius <ID> <格数>` | nearby 范围 | `broadcast` |

### 奖励与附加权限

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw reward add <ID> <项目ID> [console或player] <指令>` | 仅信任的奖励管理员，推荐使用双引号 | `reward` |
| `/lw reward list <ID> <项目ID>` | 查看奖励 | `reward` |
| `/lw reward clear <ID> <项目ID>` | 清空奖励 | `reward` |
| `/lw permission <ID> <节点或->` | 设置附加抽奖权限，- 清除 | `admin` |

### 维护、历史与帮助

| 指令 | 用法 | 权限 |
| --- | --- | --- |
| `/lw reload` | 验证配置后重载，取消在途抽奖 | `reload` |
| `/lw save` | 手动保存 | `admin` |
| `/lw history <ID> [页码]` | 最新记录优先，删除后仍可查 | `history` |
| `/lw stats <ID> [页码]` | 保留期内完成总数、每个账号或项目中奖次数 | `history` |
| `/lw debug <ID>` | 查看实体计数、状态、角度和预算 | `debug` |
| `/lw repair <ID>` | 修复空闲转盘 | `debug` |
| `/lw cleanup` | 清理本插件的孤立实体 | `cleanup` |
| `/lw version` | 插件、Paper API 及 Java 版本 | `use` |
| `/lw help [页码]` | 按当前权限列出可用指令 | `use` |

## 可直接尝试的加权奖池

> [!WARNING]
> 抽中钻石时，示例会真的发放 64 颗钻石。请在测试服用玩家账号运行，或跳过 `reward add` 那一行。

```text
/lw create gifts wall 128px
```

右键墙面完成放置后执行下面的命令。

```text
/lw mode gifts weighted
/lw entry add gifts --id=diamond 钻石 ×64
/lw entry add gifts --id=again 再来一次
/lw entry weight gifts again 3
/lw entry color gifts diamond #37D5FA
/lw reward add gifts diamond console "give {starter} minecraft:diamond 64"
/lw entry list gifts
/lw spin gifts
```

| 奖项 | 权重 | 角度 | 概率 | 抽中后 |
| --- | ---: | ---: | ---: | --- |
| 钻石 ×64 | 1 | 90° | 25% | 由控制台向在线发起人发放物品 |
| 再来一次 | 3 | 270° | 75% | 只显示文字，不自动重抽 |

项目 ID 与显示名分开，同名条目独立参与。英文单词可直接作为自动 ID，中文等名称则分配 `e1` 等 ID。添加后以指令返回值为准。

## 奖励变量

- `{winner}` 只能解析为本轮选中的真实在线账号。在线奖池示例为 `/lw reward add lottery @online console "give {winner} minecraft:diamond 1"`。
- `{starter}` 为在线发起者。控制台发起时没有对应玩家。抽到自定义奖品后给发起人发奖，请使用这个变量。
- `{target}` 在在线玩家条目中为中奖账号，在自定义条目中为发起人。`player` 模式以此人当前权限执行，不提权。
- `@online` 是全体在线条目的共用奖励槽，可用于 `reward add/list/clear`。它不参与自定义条目的 ID 分配。
- 只有奖励管理员可输入模板。模板仅支持上述三个变量，不接受控制字符以及其他花括号表达式。缺少有效在线目标会跳过依赖该目标的命令并记入历史。控制台无目标变量命令不依赖玩家。
- `dispatched` 表示服务端接受了指令分发。具体指令是否给予物品仍由对应命令实现决定，插件不重放历史奖励。
