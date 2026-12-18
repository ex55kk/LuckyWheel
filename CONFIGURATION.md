# 转盘配置、概率与性能

[← LuckyWheel](README.md)　/　[指令表](COMMANDS.md)　/　[导入奖池](#文件交换)　/　[性能](#实体与性能)

| 遇到的问题 | 从哪里查 |
| --- | --- |
| 改了配置，老转盘没变 | [新建时复制的默认值](#新建时复制的默认值) · [单盘字段](#单盘字段与编辑) |
| 有人能抽，却没出现在名单上 | [单盘字段与编辑](#单盘字段与编辑) 里的 `spinPermission` 和 `filter.permission` 分别控制这两件事 |
| 想核对中奖概率和发奖状态 | [动画和抽样](#动画和抽样) · [通知与历史](#通知与历史) |
| 远处看不见转盘 | [全局参数](#全局参数) · [实体与性能](#实体与性能) |

## 修改配置

所有文件均在 `plugins/LuckyWheel/`。首次启动后先备份，再用 UTF-8 编辑。全服参数在 `config.yml`，现有转盘的具体配置在 `wheels.yml`。

> [!CAUTION]
> 在线编辑文件后直接执行 `/lw reload`，期间不要用其他编辑指令或 `/lw save` 覆盖文件。重载会取消进行中的轮次，建议空闲时操作。

| 路径 | 用途 |
| --- | --- |
| config.yml | 全局参数与新建转盘默认值 |
| wheels.yml | format 为 1，wheels 为转盘列表。指令变更在生效前写入 |
| lang/zh_CN.yml、lang/en_US.yml | 消息和通知模板 |
| import/、export/ | 管理员交换自定义条目的 YAML |
| backups/ | 保存有变化的转盘文件前保留最近 10 份旧内容 |
| history/lw-转盘ID/ | 每轮独立的 UUID.json，按 ID 查询，保留转盘 UUID |

写入时先在同一目录创建临时文件，写完刷盘后执行原子替换。文件系统不支持原子移动时使用同目录替换。配置解析失败会保留原文件，重载失败可继续使用先前成功加载的配置。遇到损坏，停服备份后将有效备份复制为 `wheels.yml` 再启动。世界以 UUID 定位，复制世界导致 UUID 变化时应核对世界并重新放置。

## 全局参数

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| language | zh_CN | 可改 en_US |
| placement-preview | true | 仅放置者看到轮廓粒子，每 6 tick 更新 |
| interaction-reach | 4.5 | 1 至 6 格，同时受玩家实体交互距离属性限制 |
| history-days | 90 | 0 永久保存，最多 36500 天，启用时和运行约一天后清理过期记录 |
| render.quality | AUTO | LOW、MEDIUM、HIGH、ULTRA、AUTO |
| render.per-wheel | 360 | 64 至 3000，包含交互箱和背板 |
| render.total | 3600 | 全服上限，至少等于单盘上限，最大 100000 |
| render.spawn-per-tick | 36 | 所有转盘合计每 tick 创建 1 至 256 个实体 |
| render.distance | 64 | 4 至 512 格，从玩家到盘面最近点计算。仍受服务端跟踪范围和客户端可视距离约束 |
| render.label-limit | 16 | 2 至 64 个码点，长名称截断显示，原始记录保留 |
| online.debounce | 10 | 上下线防抖，1 至 200 tick |

## 新建时复制的默认值

| config.yml | wheels.yml | 行为 |
| --- | --- | --- |
| online.include-op | filter.includeOp | 包含 OP，默认 true |
| online.include-starter | filter.includeStarter | 包含发起者，默认 true。排除发起者时开转瞬间重新计算 |
| online.include-spectator | filter.includeSpectator | 包含旁观者，默认 true |
| online.exclude | excluded | 用账号名或 UUID 排除，默认空列表 |
| online.display-name | filter.displayName | 使用去格式化显示名，默认 false。身份始终绑定 UUID |
| online.world-only | filter.worldOnly | 限当前世界，默认 false |
| online.radius | filter.radius | 0 不限，正数为所在世界内三维球形半径 |
| online.permission | filter.permission | 参与名单需要的权限，空串不限 |
| online.offline | filter.offline | keep 保留本轮资格，cancel 在抽中已离线玩家时取消本轮，不重抽 |
| appearance.heading、hint | heading、hint | 标题、底部右键提示，默认启用 |
| appearance.glow | glow | 高亮时请求实体发光，客户端对文字显示实体的描边支持有限 |
| appearance.firework | announce.firework | 使用烟花粒子替代庆祝光点，不生成爆炸实体 |
| animation.acceleration、deceleration | motion.acceleration、deceleration | 加速 1.2 秒、减速 3.5 秒 |
| animation.interval | motion.interval | 每 2 tick 更新一组关键帧，范围 1 至 20，速度较高时自动缩短 |
| animation.highlight-ticks | motion.highlightTicks | 60 tick，范围 0 至 12000，0 关闭持续高亮 |

已有转盘可用 `/lw filter lottery spectator false`、`/lw timing lottery 1.2 3.5 2 60` 等命令调整。标题、提示与发光也可直接编辑对应转盘字段。

## 单盘字段与编辑

- `id` 使用 1 至 40 个 ASCII 字母、数字、下划线或短横线，统一小写，nearest 为保留字。uuid、creator、created、worldName、worldId 由插件生成。
- `x y z` 为盘面中心。yaw 0 向南，90 向西。pitch 正值向下，-90 为平放朝上。roll 沿局部法向旋转。pointerAngle 从局部上方向顺时针计。朝向在放置后固定。
- `diameter` 保存方块数，输入指令时无单位按像素计，最小 1px。depth 是相对直径的背板厚度，默认 0.025。设置厚度时使用绝对长度，之后随直径缩放。borderWidth 为半径比例，textSize、pointerSize 为倍数。
- `spinPermission` 控制使用资格，filter.permission 控制入选资格。hidden 禁用新抽奖。cooldown 默认在完成后开始计 3 秒，受旁路权限控制。
- `mode` 可为 online、custom、mixed、weighted。前三种按每个条目等概率，mixed 合并在线账号与自定义项目。weighted 只使用自定义项目，按正权重分配角度。在线身份使用账号 UUID，自定义项目即使同名也分别抽样。
- `entries` 记录 id、name、weight、color、textColor、rewards。onlineRewards 对应 `@online`，通过奖励指令管理。单个模板列表最多 32 条。现场昵称、自定义文字不会插进控制台命令。
- `theme` 支持 rainbow、pastel、neon、classic、gold、ocean、sunset、cyberpunk、monochrome、christmas、random。默认 rainbow。随机种子保存在 seed 中。palette 自定义循环配色优先于主题，项目单色优先于通用色。设置统一 sector 或 text 会清除对应项目单色。颜色支持 `#FF0000`、red、gold、aqua 等。YAML 中以井号开头的值要加引号。
- `colors` 支持 sector、text、pointer、border、hub、separator、highlight。没有指定文字颜色时，按相对亮度选择浅色或深色。RGB 值写入 TextDisplay 背景和文字。背板是黑色混凝土，受原版材质限制。

## 动画和抽样

开转时就定下了本轮名单和结果。比如一个 [1 比 3 的加权奖池](COMMANDS.md#可直接尝试的加权奖池)，两项分别占 90° 和 270°。调慢动画只会让大家多等几秒，概率依旧是 25% 和 75%。

`motion` 默认 8 秒、4 至 7 个整圈加最终定位角、转速上限 2 圈每秒，direction 为 random，animation 为 smooth，sound 和 particle 默认开启。可用 `/lw direction` 选择 clockwise 或 counterclockwise，缓动可选 smooth、linear、cubic、sine。

加速与减速时间和超过时长时会同比缩短。可用整圈数取决于速度和时间。近似可用转数为 `速度 × (总时长 − (加速时间 + 减速时间) / 2)`，需要容纳最少圈数加一圈定位余量。配置冲突会拒绝修改。时长按服务器 tick 推进，低 TPS 会延长实际等待时间。

通过 SecureRandom 在同一角度分区采样。权重先除以最大权重再补偿累加，避免求和溢出。每个扇区使用左闭右开边界，最终停止点随机落在中奖扇区宽度的 28% 至 72% 之间。开始时固定参与者、权重、颜色、奖励与指针。停转时复算中奖项，有实体时再读取服务器端指针及中奖条带的四元数校验。校验异常会取消且不发奖。

## 通知与历史

`announce` 中 broadcast 和 title 默认 true，actionbar、bossbar、firework 默认 false。range 默认 all，也可选 world、nearby、starter、winner。radius 默认 48 格。winner 只匹配真实玩家。声音与粒子按世界位置播放，聊天及屏幕通知遵循 range。

语言模板可用 `{winner}`、`{wheel_id}`、`{wheel_name}`、`{starter}`、`{probability}`、`{entries}`、`{duration}`、`{world}`、`{time}`。概率值本身不带百分号，时间使用服务端时区。支持传统 `&6&l`、`&#29B6F6`、`<gradient:#F49B62:#AF79FF>幸运揭晓</gradient>`。奖励模板使用独立变量规则，见 [指令说明](COMMANDS.md)。

已完成抽奖标为 completed。cancelled、cancelled-offline、cancelled-error、removed、reload、shutdown 均不参与中奖统计。pending 表示仍在运行，异常关机后也可能留下未完成的记录。每条历史保留本轮候选快照、角度、概率、耗时、状态与奖励分发结果。取消记录中的预选项不算中奖。历史异步顺序写入，正常关服等待写入完成，突然断电可能丢失最后一次尚未落盘的状态，重启不会重放。统计按保留期内同一转盘 ID 下的账号 UUID 或自定义项目 ID 汇总，重用 ID 时应先归档历史。

## 文件交换

**导入会替换整个自定义列表，请先导出备份。**

将下例保存为 `plugins/LuckyWheel/import/prizes.yml`，再执行 `/lw entry import gifts prizes.yml`。只允许单个文件名，使用 1 至 64 位英文字母、数字、下划线或短横线及可选 .yml 扩展名。不允许路径、符号链接或导入奖励。

```yaml
format: 1
entries:
  - id: diamond
    name: '钻石 ×64'
    weight: 1
    color: '#48CCFA'
    textColor: '#101320'
  - id: again
    name: '再来一次'
    weight: 3
```

## 实体与性能

盘面由共享圆心的有限条带组成。条带沿半径略微抬升，邻条在扇区边界相交，深度决定可见部分。边框和轴心由较少的重叠几何合成。指针、轴心、外框固定，条带、文字和分隔线共同旋转。文字在停止时调整可读方向。

空闲盘面没有动画帧更新。共享主线程调度器对活动轮次执行动画，客户端在关键帧之间插值。每秒复查附近玩家及丢失实体，每 5 秒复查在线筛选。没有观众时释放实体，逻辑抽奖仍可完成。实体设为非持久化，使用插件标识、转盘 UUID、组件类型、版本与编号识别遗留物。加载区块时检查归属，卸载时释放引用，玩家靠近后按每 tick 限额补齐。

交互箱按局部网格投影到世界轴。超大转盘仅在靠近玩家的局部单元建箱，每盘最多 100 个交互箱。右键后还会检查手、距离、遮挡和视线与圆盘交点。多个边界在同一 tick 被跨过时合并机械音。在线人数过多时减少装饰或抽样显示标签，保留全部逻辑条目。几何预算不足或扇区小于 0.001° 时拒绝抽奖。建议先在低峰用 `/lw debug` 检查实体数，再逐步调整预算。
