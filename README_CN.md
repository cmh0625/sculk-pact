# 幽匿契约 / Sculk Pact

[English](README.md)

> **本模组部分内容由 AI 辅助生成，已由人工审核、修改和测试。**

> ⚠️ **当前版本 `0.1.0-beta.1`（测试版 / Beta）**：核心玩法（召唤交易者、振动折算、
> 交易兑换、警觉惩罚、存档重进）尚**未在真机端到端验证**，内容仅含 1 件物品与 1 个实体。
> 仅供尝鲜与反馈，**请勿用于正式存档**。

一个面向 **Minecraft 1.21.1** 的 **Fabric** 模组，围绕「幽匿感测」的振动事件构建一套
**以声易物** 的冒险/经济机制：

- **振动即货币**：以 `GameEvent` 振动为唯一货币，把世界里的活动折算成交易者的 **回声值（Echo）**。
- **越安静越富有**：回声值只增不减，越安静地交易，收益越稳；声量越重，**警觉值（Alert）** 涨得越快。
- **以声易物**：潜行 + 右键 **回响交易者**，在数据驱动的兑换表里用回声值兑换物品。
- **声量过界触发惩罚**：警觉值跨过三档阈值，触发幽匿尖啸、黑暗/缓慢/音爆，直至在交易者附近召唤 **监守者**。

## 需求环境

| 项 | 值 |
|---|---|
| Minecraft | **1.21.1** |
| Java | **21** |
| 加载器 | **Fabric Loader ≥ 0.19.5** |
| 依赖 | **Fabric API `0.116.19+1.21.1`**（硬依赖） |
| 构建 | fabric-loom `1.17.19`，Gradle 9.5.1，官方 Mojang 映射（mojmap） |

## 构建

```sh
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

首次构建会下载 Gradle、JDK 21 工具链与全部依赖，耗时较长（数分钟）。

产物：`build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar`
（`-sources` 为源码包，部署用主 jar）。

## 安装

把 `build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` 放进 Fabric 服务端或客户端的
`mods/` 目录，重启即可。

## 玩法

1. **放置回响交易者**（首版仅命令放置，不做世界生成）：
   ```
   /sculkpact summon [玩家]
   ```
   在目标玩家位置生成一只 **回响交易者**。它静立不寻路、不追击、不自然消失，
   回声值与警觉值持久保存于服务端 NBT。

   > **回响碎片**（`sculkpact:echo_fragment`）位于创造模式 **「工具与实用」** 标签页
   >（同时进入搜索标签），管理员/测试可直接取用；生存模式通过交易者兑换获得。
2. **累积回声值**：在交易者监听半径内发生振动事件（行走、挖掘、爆炸、放置/破坏方块、
   投掷、落水等），会按权重表折算为回声值；不可识别的事件不增加回声值。
3. **兑换物品**：**潜行 + 右键** 交易者打开交易界面，用回声值兑换数据驱动表里的物品。
   回声值不足时请求被拒绝，**不产生任何物品**。
4. **保持安静**：警觉值会随时间衰减；高警觉振动会推高警觉值，跨过阈值触发分档惩罚。
   在 `config/sculkpact.json` 中可关闭各档或整体关闭。

## 命令

| 命令 | 权限 | 说明 |
|---|---|---|
| `/sculkpact summon [玩家]` | 2 | 在目标玩家位置生成回响交易者（默认当前玩家） |
| `/sculkpact reload` | 2 | 重载配置与数据驱动表（权重表 / 兑换表） |

## 配置

首次运行在游戏 `config/` 目录生成 `sculkpact.json`，字段缺失一律回退默认值，解析失败
整份回退默认且不影响启动。默认值：

```json
{
  "radius": 8,
  "maxGainPerTick": 20,
  "sameTypeStacking": 4,
  "alertDecayPerTick": 0.02,
  "logUnknownEvents": false,
  "punish": {
    "enabled": true,
    "resetOnPunish": false,
    "sonicBoomDamage": 6.0,
    "shriekRadius": 8,
    "wardenDistance": 4,
    "darknessDuration": 100,
    "slownessDuration": 100,
    "slownessAmplifier": 1,
    "thresholds": { "low": 30, "mid": 60, "high": 100 },
    "tiers": {
      "low":  { "enabled": true, "intensity": 1.0 },
      "mid":  { "enabled": true, "intensity": 1.0 },
      "high": { "enabled": true, "intensity": 1.0 }
    },
    "warden": { "enabled": true }
  }
}
```

- `sameTypeStacking` 同时接受布尔（`true` 等同 `1`、`false` 等同 `0`=不限）与整数。
- 三档惩罚与监守者联动**默认启用**，可在配置中逐档关闭、调强度或整体关闭。

## 数据驱动

权重表与兑换表随 jar 提供，数据包可**追加**（不同文件名）或**覆盖**（同 id）。

**振动权重表** `data/sculkpact/game_event_weights/default.json`：

```json
{
  "minecraft:step": { "echo": 1, "alert": 1 }
}
```

键为 `GameEvent` 的注册 id，值含 `echo`（回声值贡献）、`alert`（警觉值贡献）。

**兑换表** `data/sculkpact/trades/default.json`（顶层数组，也接受 `{"trades": [...]}` 或单条对象）：

```json
[
  {
    "id": "sculkpact:echo_fragment_starter",
    "cost": 20,
    "result": { "item": "sculkpact:echo_fragment", "count": 1 },
    "weight": 100,
    "unlock": { "type": "echo_total", "value": 0 }
  }
]
```

`result.item` 为物品注册 id，`cost` 为消耗回声值，`unlock`（可选）为解锁条件
（`echo_total` 累计回声值达到 `value` 才解锁），缺省始终可用。`id` 相同则后者覆盖前者。

## 多语言

提供 `en_us`（完整，回退语言）、`zh_cn`（完整）。另含 `zh_hk` / `zh_tw` / `en_gb` /
`lzh` / `ja_jp` / `ru_ru` / `fr_fr` / `de_de`；缺失键一律回退 `en_us`。

> **标注**：`en_us` 与 `zh_cn` 为人工编写并完整；`zh_hk`、`zh_tw`、`en_gb`、`lzh`、
> `ja_jp`、`ru_ru`、`fr_fr`、`de_de` 为**未经母语者审核的机器翻译**，发布前需复核。

## 验证状态

构建与双端启动冒烟均通过（验证环境：Fabric Loader 0.19.5 / MC 1.21.1 / 本机 JDK 21）：

| 项 | 结果 |
|---|---|
| `gradlew build` | ✅ 通过，产物 `build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` |
| jar 静态检查 | ✅ `fabric.mod.json` 版本展开为 `0.1.0`、entrypoints/depends/mixins 正确；10 种语言、数据文件齐全；无隐私/Token/日志 |
| `runServer` 冒烟 | ✅ 启动到 `Done (24.3s)!`；`sculkpact 0.1.0` 加载、配置/MenuType/网络/重载监听注册、`TradeWeights 44 条`、`TradeTable 5 条`；无客户端类 ClassNotFound |
| `runClient` 冒烟 | ✅ 客户端入口初始化、渲染注册、资源/贴图加载正常，无崩溃 |
| Mixin | ✅ `ServerLevelGameEventMixin` 重映射成功，运行时无 `defaultRequire` 失败 |

**玩法功能端到端验证状态**（需真人进游戏）：`/summon` 生成与静立、振动折算、兑换扣值/拒绝、
警觉衰减与分档、存档重进、并发不重复消费、MSPT —— **均未做真机功能验证**。
中英文键静态完整、代码引用齐全，实际渲染无 missingno 未在真机确认。

> 未做真机多人联机验证。兼容性以实测为准，**不承诺全兼容**。

### 已知问题

- **`No data fixer registered for sculkpact:echo_trader`**：1.21.1 对未登记实体数据修复器的自定义实体的
  **非致命启动告警**，不影响当前版本的存档读写（`Echo`/`Alert` 经实体 NBT 正常持久化）；Fabric API 未提供
  公开登记钩子，故首版保留该告警。
- 内部包名顶层域名为 `dev.sculkpact`（原占位 `cmh` 已替换为最终域名，发布前无需再改）。
- 首版不做世界生成（仅命令放置），`resonance_token` / `resonance_altar` / `sculk_tempered_ingot` 留待后续 MINOR。

## 许可

[MIT](LICENSE)。本模组部分内容由 AI 辅助生成，已由人工审核、修改和测试。
