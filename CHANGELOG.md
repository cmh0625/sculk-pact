# 更新日志

本文件遵循 [语义化版本（SemVer）](https://semver.org/lang/zh-CN/)：`MAJOR.MINOR.PATCH[-预发布][+构建元数据]`。

## [0.1.0-beta.1] - 首个测试版

> ⚠️ **Beta**：核心玩法尚未真机端到端验证，内容仅含 1 件物品与 1 个实体，请勿用于正式存档。

### 修复
- 物品 `sculkpact:echo_fragment` 未进创造模式标签页（显示为「空气模组」）→ 加入「工具与实用」标签页并进入搜索。
- 物品模型缺少 `"parent": "item/generated"` 导致图标不渲染 → 已补上。
- 模组缺少 `fabric.mod.json` 的 `icon` 字段 → 已添加 128×128 图标。

### 新增
- **核心机制**：以 `GameEvent` 振动为唯一货币的「以声易物」系统。
  - `GameEvent` 附加监听（Mixin 注入 `ServerLevel.gameEvent`，不取消、不覆盖原版幽匿感测体行为）。
  - 交易者 **回声值（Echo）** 只增不减、**警觉值（Alert）** 随时间衰减，双计量服务端权威，持久化于实体 NBT。
  - 单 tick 回声增益上限 `maxGainPerTick`、同类型事件叠加上限 `sameTypeStacking` 钳制。
- **回响交易者（`sculkpact:echo_trader`）**：静立不寻路、不追击、不自然消失；首版仅命令放置。
- **数据驱动兑换表**：`data/sculkpact/trades/*.json`，支持数据包追加/同名覆盖、解锁条件；
  默认表含回声碎片与原版紫水晶碎片/回响碎片等条目。
- **交易 GUI**：潜行 + 右键打开 `sculkpact:echo_trade` 界面，客户端发请求、服务端权威结算；
  回声值不足拒绝且**不产生物品**；`tryConsumeEcho` 串行扣减防并发重复消费。
- **警觉分档惩罚**：低档幽匿尖啸、中档黑暗/缓慢/音爆、高档召唤监守者；三档与总开关可配，
  滞回判定避免阈值抖动。
- **配置**：`config/sculkpact.json`，首次运行生成默认文件，字段缺失回退默认，解析失败不影响启动。
- **命令**：`/sculkpact summon [玩家]`、`/sculkpact reload`。
- **模型与渲染**：回响交易者简洁自定义模型、回声粒子，自绘贴图（不使用原版资源）。
- **多语言**：`en_us`（完整，回退）、`zh_cn`（完整）随首版提供。
- **元数据**：`fabric.mod.json`、Mixin 配置、`LICENSE`（MIT）。

### 已知限制 / 后续版本
- 首版不做世界生成（仅命令放置），`resonance_token`、`resonance_altar`、
  `sculk_tempered_ingot` 等可选内容留待后续 MINOR 版本。
- 未做真机多人联机验证，兼容性以实测为准。
- 内部包名顶层域名为 `dev.sculkpact`（原占位 `cmh` 已替换为最终域名，发布前无需再改）。

### 合规
- 部分内容由 AI 辅助生成，已由人工审核、修改和测试；README 与模组简介已披露。
