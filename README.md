# Sculk Pact / 幽匿契约

[中文](README_CN.md)

> **Part of this mod was AI-assisted and human-reviewed, modified, and tested.**

> ⚠️ **Current version `0.1.0-beta.1` (Beta / test build)**: Core gameplay — summon,
> vibration weighting, trade settlement, alert penalty tiers, save/reload — has **NOT** been
> end-to-end verified in a real client yet. This build ships with only 1 item and 1 entity.
> Use for feedback only; **do not run on production worlds**.

A **Fabric** mod for **Minecraft 1.21.1** around sculk sensing vibrations, building a
**sound-for-goods** adventure / economy loop:

- **Vibration is currency**: `GameEvent` vibrations are the sole currency. World activity is weighted
  into each **Echo Trader**'s **Echo** value.
- **The quieter you are, the richer you get**: Echo only goes up. Trade quietly for stable gains;
  loud pushes spike **Alert** fast.
- **Sound-for-goods**: Shift + right-click the **Echo Trader** to spend Echo on a data-driven trade table.
- **Crossing thresholds triggers penalties**: Alert crossing three thresholds spawns sculk shrieks,
  Darkness / Slowness / Sonic Boom, and finally a **Warden** near the trader.

## Requirements

| Item | Value |
|---|---|
| Minecraft | **1.21.1** |
| Java | **21** |
| Loader | **Fabric Loader ≥ 0.19.5** |
| Dependency | **Fabric API `0.116.19+1.21.1`** (hard dependency) |
| Build | fabric-loom `1.17.19`, Gradle 9.5.1, official Mojang mappings (mojmap) |

## Build

```sh
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

First build downloads Gradle, the JDK 21 toolchain, and all dependencies — it takes a few minutes.

Artifact: `build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar`
(use the main jar; `-sources` is the source package).

## Install

Drop `build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` into the Fabric server or client's
`mods/` directory and restart.

## Gameplay

1. **Place an Echo Trader** (first release places via command only, no worldgen yet):
   ```
   /sculkpact summon [player]
   ```
   Spawns an **Echo Trader** at the target player's position. It stands still, never pathfinds or
   chases anything, never despawns; its Echo and Alert persist in server-side NBT.

   > **Echo Fragment** (`sculkpact:echo_fragment`) is in the Creative **Tools & Utilities** tab
   > (also searchable). Admins / testers can grab it directly; Survival players get it from the trader.
2. **Accumulate Echo**: Any vibration event inside the trader's listen radius (walking, mining,
   explosions, placing / breaking blocks, throwing, landing in water, ...) is weighted into Echo.
   Unrecognized events add nothing.
3. **Trade**: **Shift + right-click** the trader to open the GUI and spend Echo on the data-driven
   trade table. If you cannot afford a trade, the request is **rejected — nothing is produced**.
4. **Stay quiet**: Alert decays over time. Loud, high-alert vibrations push it up and across
   penalty thresholds. Tiers can be toggled individually or disabled entirely in
   `config/sculkpact.json`.

## Commands

| Command | Permission | Description |
|---|---|---|
| `/sculkpact summon [player]` | 2 | Spawn an Echo Trader at the target player (default: you) |
| `/sculkpact reload` | 2 | Reload config and data-driven tables (weight table / trade table) |

## Config

On first run the mod generates `config/sculkpact.json`. Missing keys fall back to defaults; a parse
failure reverts the whole file to defaults and startup still succeeds. Defaults:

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

- `sameTypeStacking` accepts both booleans (`true` → `1`, `false` → `0` = unlimited) and integers.
- Three-tier penalties and the Warden trigger are **on by default**. Disable tiers individually,
  tune intensity, or turn the whole system off in config.

## Data-driven

The weight table and trade table ship inside the jar. Datapacks can **append** (different filename)
or **override** (same id).

**Vibration weight table** `data/sculkpact/game_event_weights/default.json`:

```json
{
  "minecraft:step": { "echo": 1, "alert": 1 }
}
```

Keys are the `GameEvent` registry id; values carry `echo` (Echo contribution) and `alert` (Alert contribution).

**Trade table** `data/sculkpact/trades/default.json` (top-level array; also accepts `{"trades": [...]}`
or a single object):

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

`result.item` is the item registry id, `cost` is the Echo cost. `unlock` (optional) gates the
entry — `echo_total` requires total cumulative Echo ≥ `value`. Omit it to make the entry always
available. Duplicate `id`s override earlier ones.

## Localization

Ships `en_us` (complete, fallback), `zh_cn` (complete), plus `zh_hk` / `zh_tw` / `en_gb` / `lzh` /
`ja_jp` / `ru_ru` / `fr_fr` / `de_de`. Missing keys fall back to `en_us`.

> **Note**: `en_us` and `zh_cn` are human-written and complete. `zh_hk`, `zh_tw`, `en_gb`, `lzh`,
> `ja_jp`, `ru_ru`, `fr_fr`, `de_de` are **machine translations unreviewed by native speakers** —
> please review before shipping.

## Verification

Build + dual-end smoke tests pass (environment: Fabric Loader 0.19.5 / MC 1.21.1 / local JDK 21):

| Item | Result |
|---|---|
| `gradlew build` | ✅ passes, artifact `build/libs/sculkpact-0.1.0-beta.1+fabric-mc1.21.1.jar` |
| jar static check | ✅ `fabric.mod.json` version expands to `0.1.0`, entrypoints / depends / mixins correct; 10 languages and data files present; no secrets / tokens / stray logs |
| `runServer` smoke | ✅ boots to `Done (24.3s)!`; `sculkpact 0.1.0` loads, config / MenuType / networking / reload listener registered; `TradeWeights 44 entries`, `TradeTable 5 entries`; no client-class ClassNotFound |
| `runClient` smoke | ✅ client entrypoint initializes, renderers register, resources / textures load clean, no crash |
| Mixin | ✅ `ServerLevelGameEventMixin` remaps cleanly, no `defaultRequire` failure at runtime |

**End-to-end gameplay verification status** (needs a human in-game): `/summon` spawn / idle,
vibration weighting, trade deduct / reject, Alert decay and tiers, save / reload, concurrent
consumption, MSPT — **none verified on a real client**. English and Chinese keys are statically
complete and code references all check out; actual rendering is unconfirmed.

> No multiplayer test yet. Compatibility is measured empirically — **no blanket guarantees**.

### Known issues

- **`No data fixer registered for sculkpact:echo_trader`**: 1.21.1 emits this **non-fatal startup
  warning** for custom entities with no registered data fixer. It does not affect save load in this
  release (`Echo` / `Alert` persist cleanly through entity NBT). Fabric API exposes no public hook
  to register one, so the warning ships as-is in beta.1.
- Top-level package domain is `dev.sculkpact` (the earlier placeholder `cmh` is fully replaced;
  no source change needed before publish).
- First release ships without worldgen (command-placeable only); `resonance_token` /
  `resonance_altar` / `sculk_tempered_ingot` deferred to a later MINOR.

## License

[MIT](LICENSE). Part of this mod was AI-assisted and human-reviewed, modified, and tested.
