# Sculk Pact 幽匿契约 — v0.1.0-beta.1 Release Notes

> 📌 **Bilingual / 双语版**：English first (below `## English`), 中文在后 (at `## 中文` 部分)。

---

## English

**Sculk Pact — v0.1.0-beta.1 (Beta / Test Build)**  
A vibration-currency economy mod for Minecraft: spend the world's quietest activity, fear the loudest.

> ⚠️ **This is a TEST BUILD**: Core gameplay (summon, vibration weighting, trade settlement, alert penalty tiers, save/reload) has **NOT** been end-to-end verified on a real client yet. Ships with only 1 item and 1 entity — **do not run on production worlds**.

### Requirements
- Minecraft **1.21.1**
- Java **21**
- Fabric Loader **≥ 0.19.5**
- Fabric API **0.116.19+1.21.1** (hard dependency)

### What's New
- **Dual-meter system**: Echo (vibration currency) + Alert (loudness tracker) driven by a Mixin hook on `ServerLevel.gameEvent()` — no override of vanilla sculk sensor behavior
- **Echo Trader entity**: Stationary, persistent, dual meters stored in server-side NBT
- **Data-driven trade table + Shift-Right-click GUI**: Server-authoritative settlement — no items produced if Echo is insufficient
- **3-tier alert penalties**: Sculk Shriek → Darkness/Slowness/Sonic Boom → Warden summon (near trader). All tiers + Warden can be toggled individually / globally in config
- Commands: `/sculkpact summon [player]`, `/sculkpact reload`
- 10 localizations: `en_us` + `zh_cn` (human-written, complete); 8 others machine-translated (unreviewed)

### Bug Fixes (from smoke test)
- Item missing from Creative inventory ("air mod") → added to **Tools & Utilities** tab + search
- Item model missing `"parent": "item/generated"` → fixed (icon renders properly now)
- Mod had no icon → added 128×128 PNG (`assets/sculkpact/icon.png`)

### Known Issues
- Core gameplay (summon, vibration weighting, trade deduct/reject, alert decay/tiers, save/reload, concurrent consumption, MSPT) **NOT end-to-end verified on a real client**
- Only 1 item (`Echo Fragment`) + 1 entity (programmatic placeholder model)
- No worldgen — place traders via command only
- Non-fatal startup warning: `No data fixer registered for sculkpact:echo_trader` (no public Fabric API hook to register a data fixer for custom entities)

### How to Use
1. Drop `sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` into Fabric `mods/` folder, launch
2. Run `/sculkpact summon` to spawn an Echo Trader at your position
3. Walk, mine, or make vibrations near the trader → accumulate Echo. **Shift + Right-click** to open trade GUI and spend Echo for items

### Legal Notice
Part of this mod was **AI-assisted and human-reviewed, modified, and tested**.

### License
MIT

---

## 中文

**幽匿契约 — v0.1.0-beta.1（Beta 测试版）**  
以幽匿振动为货币的「以声易物」经济模组：越安静越富有，声量过界召唤监守者。

> ⚠️ **这是测试版**：核心玩法（召唤交易者、振动折算、交易兑换、警觉惩罚、存档重进）尚**未在真机端到端验证**，内容仅含 1 件物品与 1 个实体 —— **请勿用于正式存档**。

### 环境要求
- Minecraft **1.21.1**
- Java **21**
- Fabric Loader **≥ 0.19.5**
- Fabric API **0.116.19+1.21.1**（硬依赖）

### 新增
- **回声值 / 警觉值双计量系统**：通过 Mixin 附加监听 `ServerLevel.gameEvent()` 的振动事件，不覆盖原版幽匿感测体逻辑
- **回响交易者实体**：静立、不寻路、不追击、持久化存储，双计量存于服务端 NBT
- **数据驱动兑换表 + 潜行右键交易 GUI**：服务端权威结算，回声值不足**不产生任何物品**
- **警觉值三档惩罚**：幽匿尖啸 → 黑暗·缓慢·音爆 → 在交易者附近召唤监守者，三档与监守者均可逐档/整体关闭
- 命令：`/sculkpact summon [玩家]`、`/sculkpact reload`
- 10 种语言：`en_us` + `zh_cn`（人工编写，完整）；其余 8 种为机翻（未审校）

### 修复（冒烟测试中发现并修复的问题）
- 物品未进入创造模式标签页（「空气模组」）→ 已加入「工具与实用」标签页并进入搜索
- 物品模型缺少 `"parent": "item/generated"` 导致图标不渲染 → 已补
- 模组缺少图标 → 已添加 128×128 PNG（`assets/sculkpact/icon.png`）

### 已知问题
- 核心玩法（召唤、振动折算、兑换扣值/拒绝、警觉衰减/分档、存档重进、并发不重复消费、MSPT）**尚未真机端到端验证**
- 仅 1 件物品（回响碎片）+ 1 个实体（程序化占位模型）
- 未做世界生成 —— 仅命令放置
- 启动非致命告警：`No data fixer registered for sculkpact:echo_trader`（Fabric API 无公开登记自定义实体数据修复器的钩子）

### 使用
1. 将 `sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` 放入 Fabric 的 `mods/` 目录，启动游戏
2. 执行 `/sculkpact summon` 在你脚下生成回响交易者
3. 在交易者附近走动、挖掘、产生振动 → 累积回声值，**潜行 + 右键**打开交易界面，用回声值兑换物品

### 合规声明
本模组部分内容由 **AI 辅助生成，已由人工审核、修改和测试**。

### 许可证
MIT
