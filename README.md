# MoBoxGame-RPGMonster

MoBoxGame 配置化 RPG 怪物插件，适用于 Spigot/Paper 26.3。通过 YAML 定义自定义怪物、技能、掉落与刷怪点，提供 `/rpgmonster` 管理命令、Tab 补全和公开服务 API。

## 功能概览

- `mobs.yml` 与 `mobs/*.yml` 配置怪物属性、装备、掉落、阵营、血条、名牌与技能。
- 内置近战、远程、火焰、闪电、范围伤害、击退、拉拽、冲刺、召唤、治疗、护盾 11 类技能。
- 支持 `spawn`、`timer`、`health-phase`、`hit`、`kill`、`death` 六类触发器。
- 支持 `nearest-player`、`random-player`、`all-players`、`nearest-entity`、`all-entities`、`self` 六类目标选择器。
- 刷怪点支持世界坐标半径、间隔、最大存活数、时间、天气、玩家附近与区块安全判断。
- 怪物生成后带持久标记，支持区块卸载/重新加载、服务器重启恢复和击杀清理。
- 可选接入 `MoBoxGame-Level` 结算击杀积分与掉落积分；未安装时自动降级。
- 配置文件首次启动释放并带中文注释，热重载不会改写未知键与注释。

## 安装

### 运行环境

- 服务端：Spigot 26.3 或兼容 Spigot API 26.3 的 Paper 26.3。
- 构建工具链：JDK 17 或 JDK 21；插件字节码目标为 Java 8。
- 必需前置：`MoBoxGame-Lib-Spigot`。
- 可选前置：`MoBoxGame-Level`。
- 不使用 Redis，不依赖 MySQL。

### 安装步骤

1. 将 `MoBoxGame-Lib-Spigot-*.jar` 放入服务端 `plugins/` 并启动确认启用。
2. 将 `MoBoxGame-RPGMonster.jar` 放入 `plugins/`。
3. 如需要积分结算，再安装并启用 `MoBoxGame-Level`。
4. 启动服务器；插件会在 `plugins/MoBoxGame-RPGMonster/` 释放配置模板。
5. 修改配置后执行 `/rpgmonster reload`，或用 `/rpgmonster status` 查看运行状态。

首次启动生成的文件：

| 文件 | 说明 |
| --- | --- |
| `config.yml` | 全局运行参数与可选积分开关 |
| `messages.yml` | 全部玩家可见消息 |
| `mobs.yml` | 默认怪物示例，可直接修改或新增怪物 |
| `spawners.yml` | 手动维护的刷怪点配置，插件只读不写回 |
| `mobs/` | 可选的额外怪物 YAML 文件目录 |
| `generated-spawners.yml` | 由 `/rpgmonster spawner create` 自动维护的命令刷怪点 |

## 怪物配置

怪物定义可写在 `mobs.yml` 的 `mobs:` 节点下，也可在 `mobs/` 目录创建任意 `.yml` 文件。额外文件既可使用 `mobs:` 节点，也可直接在根节点写怪物 ID。怪物 ID 只能包含小写字母、数字、下划线和短横线，且不能重复。

### 怪物基础字段

```yaml
config-version: 1
mobs:
  example-knight:
    display-name: "&c示例骑士 &7[Lv.{level}]"
    level: 5
    entity-type: ZOMBIE
    max-health: 120.0
    attack-damage: 8.0
    movement-speed: 0.27
    armor: 6.0
    armor-toughness: 2.0
    knockback-resistance: 0.2
    follow-range: 24.0
    faction: undead
    hostile: true
    friendly-fire: false
    persistent: true
    natural-despawn: false
    show-nameplate: true
    show-health-bar: true
    name-permission: ""
    can-pickup-items: false
    clear-vanilla-drops: true
    dropped-experience: 10
    kill-points: 5
```

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `display-name` | `&c{id}` | 名牌文本，支持 `&` 颜色代码 |
| `level` | `1` | 怪物等级，用于 `{level}` 占位符 |
| `entity-type` | 必填 | Bukkit 实体类型，如 `ZOMBIE`、`SKELETON`、`BLAZE` |
| `max-health` | `20.0` | 最大生命值 |
| `attack-damage` | `3.0` | 基础攻击力 |
| `movement-speed` | 保留原版 | 大于 0 时覆盖移动速度 |
| `armor` | `0.0` | 护甲值 |
| `armor-toughness` | `0.0` | 护甲韧性 |
| `knockback-resistance` | `0.0` | 击退抗性，范围 0-1 |
| `follow-range` | `16.0` | 追击与技能默认作用范围 |
| `faction` | `monster` | 阵营；同阵营默认互相保护 |
| `hostile` | `true` | 是否主动追击最近玩家 |
| `friendly-fire` | `false` | 是否允许伤害同阵营自定义怪物 |
| `persistent` | `true` | 是否随区块/服务器重启保存 |
| `natural-despawn` | `false` | 是否允许原版远距离自然消失 |
| `show-nameplate` | `true` | 是否显示名牌 |
| `show-health-bar` | `true` | 是否在名牌中显示百分比/数值血量条 |
| `name-permission` | 空 | 非空时，附近存在拥有该权限的玩家才显示名牌 |
| `can-pickup-items` | `false` | 是否允许拾取物品 |
| `clear-vanilla-drops` | `true` | 是否清空原版掉落并只使用 `drops` |
| `dropped-experience` | `0` | 自定义经验值；清空原版掉落时替换原版经验 |
| `kill-points` | `0` | 玩家击杀时向 Level 结算的额外积分 |

### 名牌占位符

- `{id}`、`{mob}`：怪物 ID。
- `{level}`：怪物等级。
- `{permission:权限节点}`：以怪物附近最近玩家的权限解析为 `已授权` 或 `未授权`。原版实体名牌是共享文本，无法按每个观察者分别显示不同内容。

名牌颜色使用 `&` 代码。血量条格式在 `messages.yml` 的 `display.health-bar` 中配置，默认使用 `{name}`、`{health}`、`{max}` 占位符。

### 装备

`equipment` 支持槽位简写或完整映射：

```yaml
equipment:
  main-hand:
    material: IRON_SWORD
    display-name: "&6腐朽之刃"
    unbreakable: true
    enchantments:
      sharpness: 3
      fire_aspect: 1
  helmet: IRON_HELMET
  chestplate: CHAINMAIL_CHESTPLATE
  leggings: IRON_LEGGINGS
  boots: IRON_BOOTS
  off-hand: SHIELD
```

可用槽位：`main-hand`、`off-hand`、`helmet`、`chestplate`、`leggings`、`boots`。装备不会按原版概率掉落，请使用 `drops` 控制装备掉落。

### 掉落

```yaml
drops:
  - material: DIAMOND
    amount: 1
    max-amount: 2
    chance: 0.35
    level-points: 10
  - material: GOLD_INGOT
    amount: 2
    max-amount: 4
    chance: 0.8
```

`chance` 为 0-1 的概率；`level-points` 只有该掉落实际触发时才计入 Level 积分。玩家击杀积分总量为 `kill-points` 加本次实际触发掉落的 `level-points`。

### 技能配置

技能写在怪物定义的 `abilities` 列表中：

```yaml
abilities:
  - id: heavy-strike
    type: melee
    trigger: hit
    chance: 0.3
    cooldown-seconds: 3.5
    range: 3.5
    target: nearest-player
    params:
      damage: 14.0
      knockback: 0.55
```

通用字段：

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `id` | `ability-N` | 同一怪物内唯一的技能 ID |
| `type` | 必填 | 技能类型 |
| `trigger` | `timer` | 触发类型 |
| `chance` | `1.0` | 触发概率，范围 0-1 |
| `cooldown-seconds` | `0` | 触发成功后的冷却秒数 |
| `range` | 怪物 `follow-range` | 目标选择范围 |
| `target` | `nearest-player` | 目标选择器 |
| `interval-seconds` | `5.0` | 定时触发与外部触发器的检查间隔 |
| `health-percent-min` | `0` | 生命阶段下限百分比（0-100） |
| `health-percent-max` | `100` | 生命阶段上限百分比（0-100） |
| `once` | `health-phase` 为 `true` | 该技能是否只触发一次 |
| `params` | 空 | 技能参数映射 |

### 内置技能类型

| `type` | 说明 | `params` |
| --- | --- | --- |
| `melee` | 近战伤害，可选击退 | `damage`、`knockback` |
| `ranged` | 向目标发射箭矢 | `speed`、`spread`、`damage`、`knockback`（整数） |
| `fire` | 火焰伤害并点燃目标 | `damage`、`fire-ticks` |
| `lightning` | 闪电特效或真实闪电 | `damage`、`effect-only`（默认 `true`） |
| `area-damage` | 对范围内目标造成伤害 | `damage` |
| `knockback` | 将目标向外击退 | `strength`、`vertical` |
| `pull` | 将目标拉向施法者 | `strength`、`vertical` |
| `dash` | 朝目标冲刺，可选撞击伤害 | `strength`、`vertical`、`damage` |
| `summon` | 在周围召唤指定怪物 | `mob`（必填）、`count`（1-16） |
| `heal` | 治疗自身或目标 | `amount` 或 `percent` |
| `shield` | 增加吸收护盾 | `amount` 或 `percent` |

未填写 `damage` 时，多数伤害技能按怪物 `attack-damage` 自动计算。`lightning` 的 `effect-only: false` 会调用真实闪电并可能造成环境伤害，请谨慎配置。

### 触发器

| `trigger` | 说明 |
| --- | --- |
| `spawn` | 生成后立即触发一次 |
| `timer` | 按 `interval-seconds` 周期检查；首次经过一个间隔后触发 |
| `health-phase` | 每随 tick/受击检查，生命百分比位于 `[health-percent-min, health-percent-max]` 时触发 |
| `hit` | 怪物成功攻击到目标时触发 |
| `kill` | 怪物击杀目标时触发 |
| `death` | 怪物死亡时触发 |

`once: true` 的生命阶段技能只会触发一次，适合破盾、治疗、闪电、冲刺等阶段技能。死亡触发的技能可以选择 `target: all-players` 或 `target: self`。

### 目标选择器

| `target` | 说明 |
| --- | --- |
| `nearest-player` | 最近的可见玩家 |
| `random-player` | 范围内随机玩家 |
| `all-players` | 范围内全部玩家 |
| `nearest-entity` | 最近的存活实体 |
| `all-entities` | 范围内全部存活实体 |
| `self` | 怪物自身 |

目标选择会自动排除创造/旁观玩家、阵亡实体、同阵营怪物（除非攻击者 `friendly-fire: true`）、召唤者自身以及同计分板队伍玩家。友军保护同时作用于目标选择与伤害事件。

## 刷怪点配置

在 `spawners.yml` 的 `spawners:` 节点下手动定义刷怪点：

```yaml
config-version: 1
spawners:
  undead-camp:
    mob: corrupt-knight
    world: world
    x: 100.5
    y: 64.0
    z: 100.5
    radius: 8.0
    interval-seconds: 30
    max-alive: 3
    enabled: true
    conditions:
      min-players: 1
      player-radius: 16.0
      time-min: 0
      time-max: 24000
      weather: any
```

| 字段 | 说明 |
| --- | --- |
| `mob` | 怪物 ID，必须已在怪物配置中定义 |
| `world`、`x`、`y`、`z` | 刷怪中心点 |
| `radius` | 随机生成半径（1-256） |
| `interval-seconds` | 两次检查/尝试之间的秒数 |
| `max-alive` | 该刷怪点当前已加载的最大存活数 |
| `enabled` | 是否启用 |
| `conditions.min-players` | 玩家半径内至少需要的可攻击玩家数，`0` 表示不限制 |
| `conditions.player-radius` | 玩家统计半径 |
| `conditions.time-min` / `time-max` | 世界时间范围（0-24000）；允许跨午夜，例如 `13000`-`23000` 或 `23000`-`1000` |
| `conditions.weather` | `any`、`clear`、`rain`、`thunder` |

刷怪点安全检查：

- 统计玩家时忽略创造模式与旁观模式玩家。
- 只在已加载区块内选择随机生成点；不会为刷怪点主动加载区块。
- 达到 `max-alive` 时跳过生成。
- 世界不存在、条件不满足或附近没有已加载区块时只记录调试信息并等待下一个间隔。
- 配置型刷怪点的 `/rpgmonster spawner start/stop/remove` 只修改当前运行状态，不会写回 `spawners.yml`；重启或 reload 后恢复文件配置。
- 命令创建的刷怪点保存在 `generated-spawners.yml`，启停与删除会自动持久化。

## 命令与权限

主命令：`/rpgmonster`，别名 `/rpgm`。

| 命令 | 说明 |
| --- | --- |
| `/rpgmonster help` | 查看命令帮助 |
| `/rpgmonster spawn <怪物ID> [世界 x y z]` | 在当前位置或指定坐标生成怪物；指定坐标时可按需加载区块 |
| `/rpgmonster spawner create <刷怪点ID> <怪物ID>` | 在玩家当前位置创建持久化刷怪点 |
| `/rpgmonster spawner create <刷怪点ID> <怪物ID> <世界> <x> <y> <z> [半径 间隔 最大存活]` | 在指定坐标创建持久化刷怪点；控制台必须使用此形式 |
| `/rpgmonster spawner start <刷怪点ID>` | 启动刷怪点 |
| `/rpgmonster spawner stop <刷怪点ID>` | 停止刷怪点 |
| `/rpgmonster spawner remove <刷怪点ID>` | 移除刷怪点 |
| `/rpgmonster spawner list` | 查看刷怪点状态、来源和存活数量 |
| `/rpgmonster killall [怪物ID]` | 清理全部或指定 ID 的自定义怪物 |
| `/rpgmonster reload` | 热重载配置、消息、怪物、刷怪点与积分开关 |
| `/rpgmonster status` | 查看怪物定义、在线数量、刷怪点与 Level 接入状态 |

权限节点：

| 权限节点 | 默认 | 说明 |
| --- | --- | --- |
| `moboxgame.rpgmonster.admin` | OP | 汇总全部管理权限；拥有后自动允许全部子命令 |
| `moboxgame.rpgmonster.command.help` | 所有人 | 查看帮助 |
| `moboxgame.rpgmonster.spawn` | OP | 生成怪物 |
| `moboxgame.rpgmonster.spawner.create` | OP | 创建刷怪点 |
| `moboxgame.rpgmonster.spawner.start` | OP | 启动刷怪点 |
| `moboxgame.rpgmonster.spawner.stop` | OP | 停止刷怪点 |
| `moboxgame.rpgmonster.spawner.remove` | OP | 移除刷怪点 |
| `moboxgame.rpgmonster.spawner.list` | OP | 查看刷怪点列表 |
| `moboxgame.rpgmonster.killall` | OP | 清理自定义怪物 |
| `moboxgame.rpgmonster.reload` | OP | 热重载配置 |
| `moboxgame.rpgmonster.status` | OP | 查看运行状态 |

## 可选积分接入

`config.yml` 中：

```yaml
integration:
  level:
    enabled: true
```

- 安装并启用 `MoBoxGame-Level` 且注册积分服务后，玩家击杀怪物会异步结算 Level 积分。
- 击杀积分来自怪物 `kill-points` 与实际触发掉落的 `level-points`。
- 积分幂等键为 `rpgmonster-kill:<怪物实例 UUID>`，同一怪物实例不会重复入账。
- 未安装 Level 或服务暂不可用时自动降级，怪物、掉落与命令不受影响；`/rpgmonster status` 会显示接入状态。

## 热重载边界

`/rpgmonster reload` 会重新校验并替换：

- `config.yml`（`server-id` 除外）
- `messages.yml`（包括切换 `messages.file`，目标文件需存在或能被释放）
- `mobs.yml` 与 `mobs/*.yml`
- `spawners.yml` 与 `generated-spawners.yml`
- 怪物/刷怪点检查周期、AI/名牌刷新周期、全局数量上限与 Level 开关

需要重启或明确注意：

- 修改 `server-id` 会被重载拒绝，必须重启服务器。
- 已在世怪物只刷新名牌和后续技能定义，不会重建已生成实体的属性与装备。
- 重载后删除的怪物定义会移除对应的当前在线实例；新增或修改的属性/装备用于新生成怪物。
- 配置型刷怪点的运行期启停/移除状态在重载后恢复为 `spawners.yml` 的内容。
- `mobs.yml`、`spawners.yml`、`messages.yml` 不会由插件写回，手工注释与未知键会保留；`generated-spawners.yml` 由插件维护。

## 兼容性

- 目标服务端：Spigot/Paper 26.3（Spigot API 26.3）。
- 不面向旧版 1.8.8；旧版本缺少当前使用的实体属性、生成事件、`DamageSource` 与注册表 API。
- 源码保持 Java 8 语法风格，构建输出 Java 8 字节码（major 52），使用 JDK 17 或 JDK 21 构建。
- 共享 `MoBoxGame-Lib` 必需；`MoBoxGame-Level` 为可选软依赖。
- 不依赖 Redis、Vault、MythicMobs 或数据库表。

## 常见问题

### 怪物没有生成

先检查 `/rpgmonster status` 是否有对应怪物 ID，再检查控制台配置错误。刷怪点只会在已加载区块中生成；玩家需在该刷怪点 `conditions.player-radius` 内且数量满足 `min-players`。

### 刷怪点没有自动保存启停状态

`spawners.yml` 是手动配置文件，插件不会改写它。若需要命令启停持久化，请通过 `/rpgmonster spawner create` 创建到 `generated-spawners.yml`。

### 名牌或血量条没有显示

检查怪物的 `show-nameplate`、`show-health-bar`，以及 `name-permission` 是否要求额外权限。血量条格式由 `messages.yml` 的 `display.health-bar` 决定。

### 玩家击杀没有获得积分

确认已安装并启用 `MoBoxGame-Level`，`config.yml` 的 `integration.level.enabled` 为 `true`，怪物 `kill-points` 或掉落 `level-points` 大于 0，且 `/rpgmonster status` 显示积分接入已启用。

### 两个同阵营怪物互相打

检查攻击者怪物的 `friendly-fire`。默认 `false` 会阻止同阵营伤害并保护目标选择；需要互伤时显式改为 `true`。

### 重载失败

重载会先完整校验全局配置、消息、所有怪物与刷怪点，任一文件存在非法字段或未知怪物引用都会取消应用并输出控制台错误。修正后再次执行 `/rpgmonster reload`。