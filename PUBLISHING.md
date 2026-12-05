# 发布手册 Publishing Guide — 幽匿契约 / Sculk Pact

> 面向首次发布的逐步操作说明。**发布需人工确认，本工程不会自动上传。**
> 当前版本：**`0.1.0-beta.1`（Beta / 测试版）**

---

## 0. 待上传文件

| 用途 | 文件 |
|---|---|
| 上传到三大平台 | `build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` |
| 仅 GitHub 源码 | 本仓库源码（非 jar） |

- 环境：Minecraft **1.21.1** / Java **21** / Fabric Loader **≥0.19.5** / Fabric API **0.116.19+1.21.1**
- 许可证：**MIT**
- 发布渠道：**Beta（测试版）** —— 三处都要选 Beta，不要选 Release/Stable。

---

## 1. GitHub（仓库已建：github.com/cmh0625/sculk-pact）

本机**没有安装 git，也没有 GitHub Desktop**，二选一：

### 方式 A：GitHub Desktop（推荐新手，纯图形界面）

1. 下载安装：https://desktop.github.com/
2. 打开 GitHub Desktop → 登录你的 GitHub 账号（`cmh0625`）。
3. 菜单 **File → Add local repository…** → 选择工程目录
   `C:\Users\gdcyg\Documents\deepseek-harness\default-workspace\sculk-pact`
   若提示「不是 git 仓库」，点 **create a repository** → 确认。
4. 左下角填提交说明（如 `beta.1: 首个测试版`）→ 点 **Commit to main**。
5. 顶部 **Publish repository** → 取消勾选 "Keep this code private" → **Publish**。
6. 打开 https://github.com/cmh0625/sculk-pact 刷新，确认代码已上传。

> `.gitignore` 已排除 `.gradle/`、`build/`、`run/`，不会把构建缓存传上去。

### 方式 B：Git for Windows（命令行）

1. 安装：https://git-scm.com/download/win （全部默认下一步即可）。
2. 打开 **Git Bash**，执行：

```bash
cd "/c/Users/gdcyg/Documents/deepseek-harness/default-workspace/sculk-pact"
git init
git add .
git commit -m "beta.1: 首个测试版"
git branch -M main
git remote add origin https://github.com/cmh0625/sculk-pact.git
git push -u origin main
```

3. 首次 push 会弹出浏览器登录 GitHub，授权即可。

### 创建 Release（可选，但推荐）

1. 仓库页 → 右侧 **Releases → Create a new release**。
2. **Choose a tag** 输入 `v0.1.0-beta.1` → **Create new tag**。
3. 标题：`v0.1.0-beta.1`
4. 描述：复制下方「§4 文案」中的「更新日志」。
5. **Attach binaries** 上传 `sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar`。
6. **勾选 "Set as a pre-release"**（重要）。
7. **Publish release**。

---

## 2. CurseForge

1. 登录 https://www.curseforge.com/ （用 GitHub 或邮箱注册）。
2. 右上头像 → **Author Dashboard** → **Create Project**（或直接访问
   https://authors.curseforge.com/ ）。
3. 选择 **Minecraft** → **Mods**。
4. 填写项目信息（见 §3 元数据）。
5. 进入项目 → **Files → Upload File**：
   - 上传 `sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar`
   - **Release Type 选 Beta**
   - Game Version 选 **1.21.1**，Mod Loader 选 **Fabric**
6. 在 Description 里粘贴「§4 完整描述」，并**保留 AI 披露**。
7. 提交审核。

> CurseForge 有审核流程，通常几小时到 1 天。Beta 文件会打上 Beta 标签。

---

## 3. Modrinth

1. 登录 https://modrinth.com/ 。
2. 右上头像 → **Dashboard** → **Create a project**
   （或 https://modrinth.com/dashboard/projects ）。
3. 填项目信息（见下方元数据），上传 128×128 图标（可用 `assets/sculkpact/icon.png`）。
4. 进入项目 → **Versions → Create version**：
   - Version number：`0.1.0-beta.1`
   - **Version type 选 Beta**
   - 上传 `sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar`
   - 支持的 Minecraft 版本：**1.21.1**
   - Loader：**Fabric**
5. 填 Changelog（见 §4「更新日志」）→ 提交。

> Modrinth 无人工审核，提交后立即上线。

---

## 4. 可直接复制的文案

### 4.1 项目名称
```
Sculk Pact（幽匿契约）
```

### 4.2 一句话简介（Summary / 短描述）
```
以幽匿振动为货币的「以声易物」经济：越安静越富有，声量过界召唤监守者。
```

英文：
```
A vibration-driven "trade by sound" economy: the quieter you are, the richer you get — cross the line and the Warden arrives.
```

### 4.3 完整描述（Description / Body）

```markdown
# 幽匿契约 / Sculk Pact

> **本模组部分内容由 AI 辅助生成，已由人工审核、修改和测试。**

> ⚠️ **当前为 `0.1.0-beta.1` 测试版**：核心玩法尚未真机端到端验证，内容仅含 1 件物品与
> 1 个实体，请勿用于正式存档。

围绕「幽匿感测」的振动事件构建的 **以声易物** 冒险/经济模组（Fabric 1.21.1）：

- **振动即货币**：以 `GameEvent` 振动为唯一货币，把世界里的活动折算成交易者的 **回声值（Echo）**。
- **越安静越富有**：回声值只增不减；声量越重，**警觉值（Alert）** 涨得越快。
- **以声易物**：潜行 + 右键 **回响交易者**，在数据驱动的兑换表里用回声值兑换物品。
- **声量过界触发惩罚**：警觉值跨过三档阈值，触发幽匿尖啸、黑暗/缓慢/音爆，直至召唤 **监守者**。

## 需求
- Minecraft **1.21.1**
- Java **21**
- **Fabric Loader ≥ 0.19.5**
- **Fabric API 0.116.19+1.21.1**

## 命令
- `/sculkpact summon [玩家]` — 生成回响交易者（权限 2）
- `/sculkpact reload` — 重载配置与数据表（权限 2）

## 配置
首次运行生成 `config/sculkpact.json`（半径、单 tick 上限、警觉衰减、三档阈值与开关等）。

## 已知限制（Beta）
- 核心玩法（召唤/折算/兑换/惩罚/存档重进/并发/性能）**尚未真机端到端验证**。
- 仅 1 件物品（回响碎片）+ 1 个实体；实体为程序化占位模型。
- 未做世界生成，仅命令放置。
- 启动时有一条非致命告警 `No data fixer registered for sculkpact:echo_trader`。

## 许可证
MIT
```

### 4.4 更新日志（Changelog — 0.1.0-beta.1）

```markdown
## 0.1.0-beta.1 — 首个测试版

### 新增
- 以 `GameEvent` 振动为货币的回声/警觉双计量系统（Mixin 附加监听，不覆盖原版幽匿感测体）。
- 回响交易者实体（静立、持久化、双计量 NBT）。
- 数据驱动兑换表与潜行+右键交易 GUI（服务端权威结算）。
- 警觉值三档惩罚（尖啸 / 黑暗·缓慢·音爆 / 监守者），可配置开关。
- `/sculkpact summon`、`/sculkpact reload` 命令。
- 10 种语言（en_us、zh_cn 完整；其余机翻待审）。

### 修复
- 物品未进创造模式标签页（显示为空气模组）→ 已加入「工具与实用」并进入搜索。
- 物品模型缺 `"parent": "item/generated"` 导致图标不渲染 → 已补。
- 模组缺图标 → 已添加 128×128 图标。

### 已知问题
- 核心玩法未真机端到端验证；仅 1 件物品；实体模型为占位；无世界生成。
```

### 4.5 分类 / 标签建议

| 平台 | 字段 | 建议值 |
|---|---|---|
| CurseForge | Category | Adventure、Economy、Mobs |
| CurseForge | Game Version | 1.21.1 |
| Modrinth | Categories | adventure、economy、mobs |
| Modrinth | Environment | Client and server（required） |
| Modrinth | License | MIT |

---

## 5. 发布前检查清单

- [ ] 三处 `version` 一致：`gradle.properties` 的 `mod_version`、`fabric.mod.json`（构建时展开）、jar 文件名
- [ ] 上传的是 `sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar`（不是 `-sources.jar`）
- [ ] 三方**发布渠道都选 Beta**，不是 Release
- [ ] 描述里保留「本模组部分内容由 AI 辅助生成，已由人工审核、修改和测试」
- [ ] 许可证 MIT 与仓库 `LICENSE` 一致
- [ ] 未打包隐私/Token/日志/用户数据（`.gitignore` 已排除构建缓存）
- [ ] jar 中不含你的测试存档（`run/` 已被 `.gitignore` 排除，不会进 git）

---

## 6. 版本号规则（后续）

SemVer 预发布：`0.1.0-beta.N`

| 场景 | 版本 |
|---|---|
| 修 bug / 小改 | `0.1.0-beta.2`、`0.1.0-beta.3` …… |
| 加少量内容 | `0.2.0-beta.1` |
| 真机验证通过、正式发布 | `0.2.0`（去掉预发布） |

改版本只需改 `gradle.properties` 的 `mod_version`，然后 `gradlew build`。
