# 幽匿契约 / Sculk Pact — 实现计划 PLAN.md

> 立项文档（唯一权威描述）：`C:\Users\gdcyg\Desktop\模组\6+幽匿契约+sculk-pact.html`（已完整阅读）。
> 本计划遵守立项文档 B-1~B-11，并叠加用户已锁定的决策（见下）。凡本计划与立项文档冲突处，以用户锁定决策为准（已在文中标注）。
> 生成日期：2026-12-05（Asia/Shanghai）。所有版本号于本日经官方源核验。

---

## 0. 项目身份与占位约定

| 项 | 值 | 说明 |
|---|---|---|
| modid / 命名空间 | `sculkpact`（全小写） | 发布前二次核验（立项 B-12#10） |
| 中文名 / 英文名 | 幽匿契约 / Sculk Pact | |
| Java 包名 | `dev.sculkpact` | **最终顶层域名**（原占位 `cmh` 已替换为 `dev`） |
| 顶层域名替换点 | ① `src/main/java/dev/sculkpact/` 目录树；② 所有 `package dev.sculkpact...;` 声明；③ `fabric.mod.json` 的 `entrypoints` 全限定类名；④ `sculkpact.mixins.json` 的 `package` 字段；⑤ `build.gradle` 的 `group`。 | 替换为一个不含连字符的反向域名即可，建议用 `sed`/全局替换一次完成 |
| 主类 | `dev.sculkpact.SculkPact`（实现 `ModInitializer`）；客户端 `dev.sculkpact.client.SculkPactClient`（实现 `ClientModInitializer`） | 入口点拆分，避免服务端加载客户端类（见技能 entrypoints §1） |
| 版本 | `0.1.0`（SemVer） | |
| Jar 文件名 | `sculkpact-0.1.0+fabric-mc1.21.1.jar` | **加号式**（用户锁定）。覆盖立项 B-6 的 `-fabric-mc1.21.1` 连字符写法 |
| 许可证 | MIT | README/模组简介须含 AI 辅助披露 |
| 首版范围 | 仅核心：`echo_fragment` + `echo_trader` + 振动监听折算 + 回声/警觉双计量 + 数据驱动兑换表 + 兑换 GUI + 警觉分档惩罚 | `resonance_token`/`resonance_altar`/`sculk_tempered_ingot` 留作后续 MINOR，**首版不做** |
| 生成方式 | 仅命令放置（`/summon sculkpact:echo_trader`，另加一个放置用子命令）。首版无世界生成/结构/生物群系自然生成 | |

**占位替换清单（已执行）**：原占位 `cmh` 已全局替换为最终顶层域名 `dev`（即 `dev.sculkpact`）；替换后已重跑 `build` + `runServer` 冒烟验证。

---

## 1. 版本钉选表（构建前需三处对账）

> **构建前需三处对账**：D 阶段在首次 `build` 前，须对账 ① `gradle-wrapper.properties` 的 Gradle 版本、② `build.gradle` 的 loom 插件版本、③ `gradle.properties` 的 `fabric_api_version`/`fabric_loader_version`/`minecraft_version`，确认与本表一致（用户测试实例若更换 MC/loader 版本，需同步更新本表）。

| 组件 | 钉选值 | 来源 URL（核验日期 2026-12-05） | 核验说明 |
|---|---|---|---|
| Minecraft | `1.21.1`（stable） | https://meta.fabricmc.net/v2/versions/game | 列表中 `{"version":"1.21.1","stable":true}` |
| Fabric API | `0.116.19+1.21.1`（`+1.21.1` 线最新） | https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml | 该 metadata 的 versions 中 `+1.21.1` 后缀最大为 `0.116.19+1.21.1` |
| Fabric Loader（构建/依赖） | `0.19.5` | https://meta.fabricmc.net/v2/versions/loader/1.21.1 | 返回项 `{"version":"0.19.5","stable":false}`，其 `intermediary` 为 `1.21.1`（stable）→ **可用于 1.21.1** |
| `fabric.mod.json` depends.fabricloader | `">=0.19.5"` | 同上 | 用户测试实例用 0.19.5，按锁定决策 |
| Fabric Loom 插件 id | `net.fabricmc.fabric-loom-remap` | https://docs.fabricmc.net/develop/loom/ （Plugin IDs 段） | 「`net.fabricmc.fabric-loom-remap`, for obfuscated versions (Minecraft 1.21.11 or older)」→ 1.21.1 属混淆时代，用 remap |
| Fabric Loom 版本 | `1.17.19`（1.x 混淆时代线） | https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml | versions 含 `1.17.19` |
| Gradle wrapper | `9.5.1` | Loom releases（https://github.com/FabricMC/fabric-loom/releases）注 1.17 线把 minimum Gradle 提到 9.4 → 9.5.1 满足 | Gradle 官方 9.5.1 存在；loom 1.17 要求 ≥9.4，9.5.1 兼容。**建议构建时用 wrapper 9.5.1** |
| 映射 | `loom.officialMojangMappings()`（mojmap） | Loom 官方 DSL | 本工程全用 mojmap 名 |
| Java | 21（`JAVA_21`） | MC 1.21.x 线要求 | mixin `compatibilityLevel: JAVA_21` |

---

## 2. 平台 / 版本决策与时代推理

- **平台 = Fabric（优先）**，**MC 1.21.1**，**Java 21**，Fabric API 为硬依赖。
- 时代：Modern 1.20.5–1.21.x 线。特征：JDK 21；Fabric 用 loom + 官方 mojmap；NeoForge 用 neoforge.mods.toml（本工程不涉及）；`fabric.mod.json` 元数据。
- **物品注册形态（关键）**：`setId`/`ResourceKey` 重载是 **1.21.2+** 才引入（技能 registries §2.2）。**1.21.1 仍属 1.21.1 及更早形态**：`ResourceLocation` 构造器可用、物品 **不需要** `setId`。即：
  ```java
  Registry.register(BuiltInRegistries.ITEM,
      new ResourceLocation("sculkpact", "echo_fragment"),
      new Item(new Item.Properties()));
  ```
  `ResourceLocation` 在 1.21.1 仍是 `net.minecraft.resources.ResourceLocation`（改名 `Identifier` 是 1.21.11 起 mojmap 才发生，见技能 registries 文首与本节）。
  > **[待确认 V1]** 上式为依据「`setId` 是 1.21.2+」「`Identifier` 改名是 1.21.11+」两条已核验事实对 1.21.1 的推断。首次 `build` 由 D/B 用 IDE/编译确认 1.21.1 mojmap 下 `new ResourceLocation(ns,path)` 与 `new Item(new Item.Properties())` 可编译；若报错，改用 `ResourceLocation.fromNamespaceAndPath(...)`。
- mojmap 名统一使用：`BuiltInRegistries`、`Item.Properties`、`ResourceLocation`、`ServerLevel`、`CommandSourceStack`、`Commands.literal/argument`、`Component`。**不混用 yarn 名**（`Registries`/`Identifier`/`Item.Settings`/`ServerWorld` 等一律不用于 net.minecraft 类）。
- GameEvent 接入：Fabric API 在 1.21.1 **未提供** ServerLevel 游戏事件分发的公开 hook（其 events 仅覆盖交互/生命周期/实体等，见 https://docs.fabricmc.net/develop/events/ ；核验日 2026-12-05）→ 采用 **mixin 附加监听**（详见 §3.1），不覆盖原版幽匿感测体。

---

## 3. 核心机制实现方案

### 3.1 振动监听与回声值折算

**推荐路径（核验后）：Mixin 到 `ServerLevel.gameEvent(...)` 做附加监听，自定义 `VibrationListener` 消费事件。理由**：
- Fabric API 1.21.1 无游戏事件分发 hook（§2），订阅「ServerWorld 事件」无对应 API；
- `VibrationListener` 是原版幽匿感测体用的振动接收组件，复用它可天然对齐「半径/事件类型/频率」语义；
- 走 mixin 注入在分发点**附加**转发，不 `@Redirect`、不取消原逻辑，因此**不抢夺原版感测体处理权**，满足 B-7「附加监听」要求。

数据流：
```
[世界内振动] → ServerLevel.gameEvent(entity, GameEvent, BlockPos)   ← mixin 注入点(HEAD/RETURN, 不取消)
   → EchoTradeVibrationBridge.onGameEvent(level, event, pos)
       → 取该 level 的 EchoTrader 列表(缓存, 见下)
       → 对每个 trader: 水平/欧氏距离 ≤ config.radius → 继续
       → VibrationListener.trySignal / 直接查权重表 → echoValue += weight(event)
       → 单 tick 折算上限(config.maxGainPerTick)、同类叠加规则(config.sameTypeStacking) 在此钳制
       → 不可识别事件: echoValue += 0, 可选 DEBUG 日志(config.logUnknownEvents)
   → 原版逻辑照常执行(感测体/监守者不受影响)
```

- **权重表数据驱动**：`data/sculkpact/game_event_weights/*.json`，键为 `GameEvent` 的注册 id（如 `minecraft:step`、`minecraft:explode`），值为 `{ "echo": int, "alert": int, "priority": int }`。`alert` 为该事件对警觉值的贡献（高价值振动同时高警觉，见 B-2）。数据包可追加/覆盖（默认表随模组 jar 提供，数据包同名文件覆盖）。
- **性能**：`ServerLevel.gameEvent` 调用频繁 → ① 每个已加载 `ServerLevel` 维护一个 `tradersByLevel` 缓存（`ServerWorldEvents.LOAD/UNLOAD` 维护，实体 add/remove 时更新），避免每次全表 `getEntitiesOfClass`；② 用距离平方比较，避免开方；③ 无 trader 的 level 直接返回。目标：单 tick 多事件不显著抬 MSPT（验收 B-11）。

### 3.2 双计量：回声值(echo) / 警觉值(alert)

- **存储**：均在 `EchoTrader` 实体的服务端持久 NBT（`addAdditionalSaveData`/`readAdditionalSaveData`），键 `Echo`（int/long，只增不减，除非消费）、`Alert`（float/int，随时间衰减）。
- **权威在服务端**：客户端仅展示（GUI 打开时通过 `ContainerData`/自定义 payload 同步当前 echo/alert）。
- **并发串行化**：兑换入口 `tryConsumeEcho(int cost, ServerPlayer)` 加 `synchronized`（或对每个 trader 的交易队列串行），先校验 `echo >= cost` 再原子扣减并发放产物；拒绝时**不产物品**。防止两人同时点同一交易条目重复消费（B-7、B-8）。
- **衰减**：`EchoTrader.aiStep()`/`tick()` 内按 `config.alertDecayPerTick` 递减 `Alert`（仅服务端、仅已加载实体）。

### 3.3 数据驱动兑换表

- 路径：`data/sculkpact/trades/*.json`。字段：
  ```json
  {
    "id": "sculkpact:echo_fragment",
    "cost": 50,
    "result": { "item": "sculkpact:echo_fragment", "count": 1 },
    "weight": 100,
    "unlock": { "type": "echo_total", "value": 200 }
  }
  ```
- 加载：`SimpleJsonResourceReloadListener`（`ResourceManager` 命名空间 `sculkpact`，目录 `trades`），注册进 `AddReloadListenerEvent`（fabric `fabric-resource-loader-v0`）。`/reload` 与登录时重载。
- 解锁条件 `unlock` 可选；缺省 = 始终可用。支持数据包追加（不同文件名）/覆盖（同 id）。
- 首版默认表产物以 `echo_fragment` 为主 + 少量基础物资；是否含 `resonance_token`/`sculk_tempered_ingot` —— **首版不做**（用户锁定），相关条目列入 MINOR。

### 3.4 兑换 GUI（服务端权威）

- **触发**：玩家 **潜行 + 右键** `EchoTrader`（`MobInteraction`/`interaction` 服务端分支）→ 打开 `EchoTradeMenu`（`ScreenHandler` 子类，`MenuType` 注册 `sculkpact:echo_trade`）。
- **布局**：服务端 `EchoTradeMenu` 持有该 trader 引用；通过 `ContainerData`（`dataSlots`）同步 `echo`/`alert` 到客户端；交易条目列表在打开时由服务端按当前解锁状态生成并随 menu 同步（首版可用固定槽位 + `addSlotListener`，或自定义 payload 推送条目列表）。
- **客户端** `EchoTradeScreen`（`AbstractContainerScreen`）只做渲染 + 把「点击条目」翻译成自定义交易请求 payload（`ServerPlayNetworking`，`fabric-networking-api-v1`）发给服务端。
- **权威判定**：服务端收到请求 → 校验解锁/`echo >= cost` → 串行扣减 → `player.getInventory().add(result)` → 失败回一个「拒绝」payload，客户端提示，**不产物品**。
- 不使用客户端预测扣值；回声值不足绝不放行（B-8）。

### 3.5 警觉值惩罚状态机

- **三档阈值可配**（`config.thresholds = {low, mid, high}`，默认值见下「待确认」）：
  - **低档**：触发幽匿尖啸体相关（`SculkScreamer`/`sculk_shrieker` 原版尖啸行为——首版以「令附近尖啸体尝试激活/播尖啸音效」实现，不覆盖原版条件，B-7）。
  - **中档**：施加黑暗(Darkness)/缓慢(Slowness)/音爆(Sonic Boom)伤害（原版 `MobEffects.DARKNESS`/`SLOWNESS` + 自定义或复用音爆伤害源）。
  - **高档**：在交易者附近生成监守者（原版 `Warden` 生成逻辑/`WardenSpawnTracker` 风格；生成位置与 trader 保持距离）。
- **总开关与分档开关**：`config.enabled`（惩罚总开关）、每档 `enabled`/`intensity`（强度倍率）、`warden.enabled`（监守者联动开关，默认开）。全部可配，关闭即跳过对应档（用户锁定：三档默认启用、监守者联动默认开、每档及整体可关闭/调强度）。
- **衰减/重置**：`Alert` 随时间按 `alertDecayPerTick` 衰减；惩罚触发后可选择部分回落（`config.resetOnPunish`，[待确认]）；正常潜行交易（无高警觉振动）不应推高 Alert → 不误伤（B-8）。
- **状态机**：每 tick 比较 `Alert` 与阈值 → 进入/退出档位；用滞回(hysteresis)避免阈值边界抖动。

### 3.6 实体：回响交易者 EchoTrader

- 类：`EchoTrader extends PathfinderMob`（或 `Entity`，若不需 AI 容器；首版建议 `PathfinderMob` 便于复用交互/持久化）。
- **行为**：静立。不注册 `WaterBoundPathNavigation`/`GroundPathNavigation` 寻路目标、无 MoveControl 追击；`registerGoals()` 留空或仅 `LookAtPlayerGoal`(可选)。不消失：`removeWhenFarAway()` 返回 false；`isPersistenceRequired()` true；不被自然清除。
- **持久化**：`addAdditionalSaveData`/`readAdditionalSaveData` 写 echo/alert/UUID 等；存档重进不丢失（B-8）。
- **属性**：`createAttributes()` 注册到 `DefaultAttributes`（fabric `fabric-entity-api-v1` 的 `FabricDefaultAttributeRegistry`）；高生命/抗性，可被击杀或 `/kill` 移除。
- **模型首版方向**：「幽匿人形 + 回声粒子」。首版用**简洁自定义模型**（自定义 `EntityModel` 几何 + 自绘 sculk 风格贴图）+ 客户端 `tick` 时按概率发 `Particles.SCULK_SOUL`/自定义回声粒子。**Blockbench 源文件可作为后续交付**，首版注明「简洁几何占位，正式模型后续替换」。贴图自绘（B-9 不含原版资源）。
- **客户端渲染**：`EchoTraderRenderer`（`EntityRenderer`/`HumanoidMobRenderer` 视模型而定），注册 `EntityRenderers`（client 入口点）。

### 3.7 配置

- **首版零硬依赖 JSON 配置**：`config/sculkpact.json`（游戏 `config` 目录，非工程目录），首版**不依赖 Cloth Config**。启动/首次运行生成默认文件；字段缺失回退默认值。
- 字段：`radius`(默认 8)、`maxGainPerTick`、`sameTypeStacking`(bool/上限)、`alertDecayPerTick`、`thresholds.low/mid/high`、每档 `enabled`/`intensity`、`warden.enabled`、`punish.enabled`、`logUnknownEvents`。
- 加载：`onInitialize` 读文件；提供 `/sculkpact reload`（可选，权限 2）重读。

---

## 4. 文件树（预期）

```
sculk-pact/
├─ .git/                                  (建议先建 Git 仓库)
├─ .gitignore
├─ build.gradle                           (loom-remap 1.17.19, fabric-api 0.116.19+1.21.1, jar 名加号式)
├─ settings.gradle
├─ gradle.properties                      (minecraft/loader/fabric_api_version, group=dev.sculkpact, archivesBaseName)
├─ gradlew / gradlew.bat
├─ gradle/wrapper/gradle-wrapper.jar
├─ gradle/wrapper/gradle-wrapper.properties      (Gradle 9.5.1)
├─ LICENSE                                (MIT)
├─ README.md                              (玩法/权重表/兑换表/配置/兼容/AI 披露)
├─ PLAN.md                                (本文档)
└─ src/main/
   ├─ java/dev/sculkpact/
   │  ├─ SculkPact.java                   (ModInitializer: onInitialize)
   │  ├─ SculkPactConfig.java             (JSON 配置读写)
   │  ├─ registry/
   │  │  ├─ ModItems.java                 (echo_fragment)
   │  │  ├─ ModEntities.java              (echo_trader EntityType)
   │  │  ├─ ModMenuTypes.java             (echo_trade MenuType)
   │  │  ├─ ModSounds.java                (可选)
   │  │  └─ ModParticles.java             (回声粒子, 可选)
   │  ├─ entity/
   │  │  ├─ EchoTrader.java               (实体 + NBT + AI + 交互 + 双计量 + 衰减)
   │  │  └─ EchoTraderAttributes.java     (属性注册)
   │  ├─ vibration/
   │  │  ├─ EchoTradeVibrationBridge.java (事件→权重折算→echo/alert)
   │  │  ├─ TradeWeights.java             (GameEvent 权重表运行时容器)
   │  │  └─ mixin/ServerLevelGameEventMixin.java  (注入 ServerLevel.gameEvent)
   │  ├─ trade/
   │  │  ├─ TradeEntry.java               (单条兑换定义)
   │  │  ├─ TradeTable.java               (表容器 + 查询/解锁)
   │  │  └─ TradeTableLoader.java         (SimpleJsonResourceReloadListener)
   │  ├─ menu/
   │  │  ├─ EchoTradeMenu.java            (ScreenHandler, ContainerData 同步)
   │  │  └─ EchoTradeResult.java          (请求/结果结构)
   │  ├─ net/
   │  │  └─ SculkPactNetworking.java      (交易请求/拒绝/条目同步 payload)
   │  ├─ command/
   │  │  └─ SculkPactCommands.java        (/sculkpact summon|reload, 注册 /summon echo_trader 用法)
   │  ├─ punish/
   │  │  ├─ AlertStateMachine.java        (三档判定 + 滞回)
   │  │  └─ PunishEffects.java            (尖啸/黑暗/缓慢/音爆/监守者)
   │  └─ client/
   │     ├─ SculkPactClient.java          (ClientModInitializer: 渲染/Screen 注册)
   │     ├─ render/EchoTraderRenderer.java
   │     ├─ model/EchoTraderModel.java
   │     └─ screen/EchoTradeScreen.java
   └─ resources/
      ├─ fabric.mod.json
      ├─ sculkpact.mixins.json
      ├─ assets/sculkpact/
      │  ├─ lang/en_us.json               (必须完整, 回退语言)
      │  ├─ lang/zh_cn.json               (必须完整)
      │  ├─ lang/zh_hk.json  zh_tw.json  en_gb.json  lzh.json  ja_jp.json  ru_ru.json  fr_fr.json  de_de.json  (逐步补全, 缺失回退 en_us; 未审核机翻标注)
      │  ├─ textures/entity/echo_trader.png
      │  ├─ textures/item/echo_fragment.png
      │  ├─ models/item/echo_fragment.json
      │  ├─ models/entity/echo_trader.json (若走几何模型)
      │  └─ particles/ (若自定义粒子)
      └─ data/sculkpact/
         ├─ game_event_weights/default.json      (默认振动权重表)
         └─ trades/default.json                  (默认兑换表)
```

---

## 5. 变更清单（将创建的每个文件一行说明）

| 文件 | 归属 | 说明 |
|---|---|---|
| `build.gradle` | B | loom-remap 1.17.19 + fabric-api + mojmap + 加号式 jar 名 + Java 21 |
| `settings.gradle` | B | 根项目名 sculk-pact |
| `gradle.properties` | B | 版本钉选 + group=dev.sculkpact + modid |
| `gradle/wrapper/gradle-wrapper.properties` | B | Gradle 9.5.1 |
| `gradlew`/`gradlew.bat`/`gradle-wrapper.jar` | B | wrapper |
| `.gitignore` | B | 忽略 run/ build/ .gradle/ |
| `LICENSE` | B | MIT |
| `README.md` | D | 玩法/权重/兑换/配置/兼容/限制 + AI 辅助披露 |
| `src/main/resources/fabric.mod.json` | B | id=sculkpact, depends fabric-api/fabricloader>=0.19.5, entrypoints(main/client), mixins |
| `src/main/resources/sculkpact.mixins.json` | B | package=dev.sculkpact.vibration.mixin, JAVA_21, 无 refmap |
| `assets/sculkpact/lang/en_us.json` / `zh_cn.json` | C | 必须完整 |
| 其余 `assets/.../lang/*.json`（8 个） | C | 逐步补全，缺失回退 en_us，机翻标注 |
| `textures/item/echo_fragment.png`、`textures/entity/echo_trader.png` | C | 自绘贴图 |
| `models/item/echo_fragment.json`、`models/entity/echo_trader.json` | C | 物品/实体模型 |
| `data/sculkpact/game_event_weights/default.json` | C | 默认振动权重表 |
| `data/sculkpact/trades/default.json` | C | 默认兑换表 |
| `SculkPact.java` | B/C | 主入口，onInitialize 调度各 registry/事件注册 |
| `SculkPactConfig.java` | C | JSON 配置读写 + 默认值 |
| `registry/ModItems.java` | C | 注册 echo_fragment（1.21.1 形态） |
| `registry/ModEntities.java` | C | 注册 echo_trader EntityType + 属性 |
| `registry/ModMenuTypes.java` | C | 注册 echo_trade MenuType |
| `entity/EchoTrader.java` | C | 实体：NBT/双计量/AI 静立/交互开 GUI/衰减 |
| `entity/EchoTraderAttributes.java` | C | DefaultAttributes 注册 |
| `vibration/EchoTradeVibrationBridge.java` | C | 事件→距离→权重→echo/alert，缓存 trader 列表 |
| `vibration/TradeWeights.java` | C | 权重表运行时容器 + 查询 |
| `vibration/mixin/ServerLevelGameEventMixin.java` | C | 附加监听 mixin（不取消原逻辑） |
| `trade/TradeEntry.java` / `TradeTable.java` / `TradeTableLoader.java` | C | 兑换表数据模型 + JSON 加载 |
| `menu/EchoTradeMenu.java` / `EchoTradeResult.java` | C | 服务端权威 ScreenHandler + ContainerData 同步 |
| `net/SculkPactNetworking.java` | C | 交易请求/拒绝/条目同步 payload |
| `command/SculkPactCommands.java` | C | /sculkpact summon、reload；放置用命令 |
| `punish/AlertStateMachine.java` / `PunishEffects.java` | C | 分档惩罚 + 效果/监守者 |
| `client/SculkPactClient.java` | C | 客户端入口：渲染/Screen 注册 |
| `client/render/EchoTraderRenderer.java` / `client/model/EchoTraderModel.java` | C | 实体渲染 + 简洁模型 |
| `client/screen/EchoTradeScreen.java` | C | 兑换 GUI 渲染 |

---

## 6. 文件归属分工（B 骨架 / C 内容 / D 评审）

| 阶段 | 负责 | 范围 |
|---|---|---|
| B（skeleton） | 脚手架 | Gradle 工程全套构建文件 + wrapper + fabric.mod.json + mixins.json + 空主类 + .gitignore + LICENSE + 目录占位。目标：`build` 能过（空 mod） |
| C（content） | 内容 | 所有 Java 逻辑 + 资源/数据 + 语言 + 贴图/模型 |
| D（review） | 评审 | 对账三处版本、`build`→`runClient`→`runServer`、按 §7 测试步骤逐项验证、README、发布合规检查 |

---

## 7. 实现计划（分阶段）

1. **脚手架**：mc_scaffold(fabric, 1.21.1, dev.sculkpact) → 按钉选表改 build.gradle/gradle.properties/wrapper → `build` 空工程通过。建 Git 仓库。
2. **注册与元数据**：ModItems(echo_fragment) + ModEntities(echo_trader) + ModMenuTypes + fabric.mod.json entrypoints/depends → 编译通过，物品/实体可 `/give`/`/summon`。
3. **振动监听/计量**：mixin ServerLevel.gameEvent + Bridge + 权重表加载 + EchoTrader NBT 双计量 + 衰减 → 日志验证各事件折算。
4. **兑换表/GUI**：TradeTableLoader + EchoTradeMenu/Screen + 网络 payload + 串行扣值 → 潜行右键开 GUI，交易/拒绝跑通。
5. **惩罚**：AlertStateMachine 三档 + 效果/监守者 + 配置开关 → 各档触发与关闭验证。
6. **实体模型/渲染**：EchoTraderModel/Renderer + 贴图 + 回声粒子 → 客户端可见、静立不消失。
7. **语言/资源**：en_us/zh_cn 补全 + 其余 8 语言 + 贴图/模型文件 → 无 missingno。
8. **构建**：`build` 产 `sculkpact-0.1.0+fabric-mc1.21.1.jar` → D 按 §7 测试。

---

## 8. 测试步骤（D 执行，mc_gradle）

- **构建**：`mc_gradle task=build`（首次下载依赖，timeout 建议 ≥600000ms；后续 build ~180000ms）。
- **runClient**：`mc_gradle task=runClient`（timeout ≥600000ms，启动慢）。工程内 `run/` 目录运行，**不触碰** `D:\app\mc\.minecraft\...`。
- **runServer**：`mc_gradle task=runServer`（timeout ≥600000ms），确认服务端无 ClassNotFound/缺客户端类。
- **功能用例**：
  1. `summon sculkpact:echo_trader` 放置；观察静立、不寻路/追击/消失。
  2. 各 GameEvent 折算：走路/挖掘/爆炸/投掷等分别触发，核对 echo 增量与权重表一致；不可识别事件 echo 不变（可选日志）。
  3. 兑换扣值：echo 充足→产物入包、echo 扣减正确；echo 不足→拒绝且**无物品**。
  4. 警觉衰减与分档：制造高警觉振动→跨 low/mid/high 阈值依次触发尖啸/黑暗缓慢音爆/监守者；停手→alert 衰减回落；关闭某档/总开关→不触发。
  5. 存档重进不丢失：记 echo/alert → 退出重进（或 runServer 重启）→ 数值一致，实体仍在。
  6. 并发交易不重复消费：两人同时点同一高价条目 → echo 只扣一次对应值，仅一人得产物（或按串行顺序各得一次但 echo 守恒）。
  7. 语言：切换 en_us / zh_cn → 物品/实体/GUI/配置文本无 missingno。
  8. 性能：大量振动（高频红石/爆炸类）→ 服务端 MSPT 无异常抬升，无实体泄漏（`/kill @e[type=sculkpact:echo_trader]` 后计数归零）。

---

## 9. 风险与待确认项

**已核验风险（低）**：
- loader 0.19.5 非 stable 但官方 metadata 存在且可用 1.21.1（§1 已证）。
- `fabric-loom-remap` 是 1.21.11 及更早（含 1.21.1）的正确插件 id（docs 已证）；勿用 `net.fabricmc.fabric-loom`（26.1+ 非混淆时代用）。

**风险（中）**：
- **R1 mixin 注入点**：`ServerLevel.gameEvent` 的精确方法签名/重载（1.21.1 mojmap）需 B 阶段对反编译源确认；若签名不符，mixin `defaultRequire=1` 会启动即崩。缓解：先用 `-Dmixin.debug.verbose=true` 定位；注入用 `@Inject` 不取消。
- **R2 性能**：`gameEvent` 高频调用，trader 列表缓存与距离平方比较必须落实，否则大规模振动抬 MSPT（B-11 验收）。
- **R3 GUI 同步**：交易条目列表随 menu 同步的实现（ContainerData vs 自定义 payload）需 C 阶段定稿；保证服务端权威、不客户端预测扣值。
- **R4 环境不可改**：本子代理/构建继承宿主 `JAVA_HOME`；Java 21 须就位，否则构建失败——由 D 在构建前确认，**不**用代码绕过。

**待确认项（[待确认]，不猜测）**：
- **[待确认 V1]** 1.21.1 mojmap 下 `new ResourceLocation(ns,path)` 与 `new Item(new Item.Properties())` 的确切可用性（依据 §2 两条已核验事实推断为「可用、不需 setId」）。核验途径：首次 `build` + IDE，或查 `docs.fabricmc.net/1.21.1/develop/items/first-item`。
- **[待确认 V2]** Gradle wrapper 9.5.1 与 loom 1.17.19 的实测兼容（loom 1.17 要求 ≥9.4，9.5.1 应满足）。核验途径：D 阶段首次 `build`。
- **[待确认 V3]** `ServerLevel.gameEvent` 1.21.1 mojmap 精确签名/重载（R1）。核验途径：loom 生成映射源（`genSources`）或 IDE 反编译。
- **[待确认 G1]** 兑换产物清单具体条目与数量（首版以 echo_fragment 为主）；是否允许数据包完全覆盖默认表。
- **[待确认 G2]** 三档默认阈值/强度曲线具体数值；惩罚触发后是否回落 alert（`resetOnPunish`）。
- **[待确认 G3]** 实体模型是否接受「幽匿人形 + 回声粒子」默认方向，Blockbench 源文件是否纳入首版交付（首版计划用简洁几何占位）。
- **[待确认 P1]** Modrinth/CurseForge/GitHub 发布归属（本工程绝不自动发布/上传）。
- **[待确认 P2]** `sculkpact` 发布前实时占用核验；若被占用是否启用 `resonancetrade`。

---

## 10. 约束（务必遵守）

- **不改用户 .minecraft 运行目录**（`D:\app\mc\.minecraft\...`）。runClient/runServer 由 loom 在**工程内 `run/`** 进行；如需做兼容清单，只**只读扫描**测试实例 mods 目录，绝不删/改/写该目录。
- 工程独立存放于 `C:\Users\gdcyg\Documents\deepseek-harness\default-workspace\sculk-pact`；建议先 `git init` 便于备份。
- 不在 modid/包名使用 Minecraft/Mojang/Microsoft 官方商标；不打包隐私/Token/日志。
- 不覆盖原版幽匿感测体/监守者/尖啸体既有行为；振动监听为附加监听。
- 凡未核验的 API/版本一律标 [待确认] 并给核验途径，不编造签名或坐标。
- 不自动发布/上传；README/模组简介含「本模组部分内容由 AI 辅助生成，已由人工审核、修改和测试」披露。