# PROJECT_BRIEF.md — Touhou Little Maid, fresh Fabric rewrite

> **Status**: Phases 0–3 complete (2026-12-15). This brief is the editable source of truth for the rewrite. Where it
> differs from `PROMPT.md`, this brief wins (e.g., no CI — §3). Every claim here is grounded in `reference/` files or
> observations verified during the Phase 0 interview. Edit freely; keep claims grounded.

## 1. Mod summary

- A fresh, ground-up **Minecraft Fabric** rewrite of the Touhou Little Maid mod: tamed maid companions with tasks,
  inventories, backpacks, baubles, and (later) an online AI layer.
- `reference/` holds the original mod (Minecraft **1.20.1, Forge**, ~1,488 Java files, 33 mixins) as **read-only
  behavioral reference**. The rewrite is a **replacement** with the same mod ID, not a side-by-side install.
- **Licenses**: code MIT (`reference/LICENSE-MIT`), assets CC BY-NC-SA 4.0 (`reference/LICENSE-CC`). Reused assets
  require attribution + share-alike — ship an attribution/credits file.
- **Scope guardrails**: no auth, no database, no payments, no hosted services. Online features are outbound HTTP to
  third-party APIs the user configures themselves; the AI layer is opt-in and default-off.
- **Language policy**: English only (AGENTS.md).

## 2. Core features (first milestone — "core maid loop")

1. **Spawn** — spawn egg; smart slab in 3 states (`smart_slab_init` / `smart_slab_empty` / `smart_slab_has_maid`):
   INIT right-click places a tamed maid, EMPTY captures your own maid (NBT), HAS_MAID releases it to the owner.
   No recipe (matches reference); `smart_slab_init` is granted on login by the `give_smart_slab_config` advancement
   (flag hardcoded on until Phase 5 config).
2. **Tame** — right-click an untamed maid with the taming item (config `minecraft:cake` default). Plain owner
   right-click (main hand, any item) opens the GUI; **sneak-click toggles sitting** (unless holding `kappa_compass`).
3. **Favorability core** — synced value, 4 levels (0/64/192/384 → level 0–3) scaling health 20/30/40/80 and attack
   2/3/4/6. MVP has **death → decrease only**; all gain triggers are deferred (register §8.1).
4. **Follow** — follow owner + teleport, running as a core behavior regardless of the selected task.
5. **Tasks** — switchable via the paged task-list side buttons on the main screen; `TaskIdle` included:
   - **Farm** (faithful port): walk to a max-age crop → harvest (hoe in hand = break; otherwise collect + replant in
     place) → plant seeds from inventory on existing farmland. **No tilling** (the reference has none).
   - **Combat — melee only**: weapon via `ATTACK_DAMAGE` attribute; target filter never selects players, armor stands,
     or owned tamables. Task config screen includes the **monster attack-list editor**. Ranged variants deferred (§8.2).
6. **Inventory GUI** — main screen: 6 maid slots + 4 armor + 2 hand slots + 36 player slots + pickup toggle.
   Tabs kept per interview: **backpack screens** (empty / small 6 / middle 18 / big 30), **bauble tab** (5×6 grid,
   rows unlocked by favorability level), **config tab** (`pick_type`, `show_backpack`, `show_back_item` only),
   **task tab** (default task config + attack monster-list editor).
7. **Item pickup** — magnet within the `maid_pickup_range` attribute, gated by `PickType` (config-tab button); a full
   inventory leaves the item on the ground.
8. **Content slice** — spawn egg, 3 smart slabs, 3 storage backpacks, 3 baubles (`item_magnet_bauble`,
   `fall_protect_bauble`, `fire_protect_bauble`), **vanilla crafting recipes via datagen**, all 17 lang files
   verbatim, GameTests. **No new blocks** in the MVP (§8.8).

## 3. Tech stack

- **Build**: Gradle **9.8.2** wrapper at repo root + Fabric Loom **1.19.7** (plugin
  `net.fabricmc.fabric-loom-remap`, official Mojmap); Fabric Loader **0.20.1** + Fabric API
  **0.92.13+1.20.1**; Minecraft **1.20.1**; compile target **Java 17** — but Loom 1.19.7 requires
  **JDK 25+** for the Gradle JVM (`export JAVA_HOME=/usr/lib/jvm/java-25-openjdk` on this machine).
  Verified root commands live in AGENTS.md.
- **Mod ID** `touhou_little_maid`; package `com.github.tartaricacid.touhoulittlemaid` (asset/key parity).
- **Networking**: Fabric Networking payload API — the reference's 58-file `network/` is rewritten, not ported.
- **Entity data**: vanilla `DataTracker` + NBT (replaces Forge capabilities; lighter).
- **Datagen**: Fabric datagen for recipes, loot tables, tags, advancements, block/item models. Lang JSONs are
  hand-copied (17 files, verbatim paths), not generated.
- **Config**: Mod Menu + Cloth Config (Phase 5). Per-maid settings sync in-game; API keys stay in local config,
  never committed.
- **Recipe viewer**: EMI (single integration).
- **No CI** — GitHub is for commit history and diagnostics only; validation runs locally (`./gradlew build` + run
  checklists). Supersedes the "New GitHub Actions CI at root" line in `PROMPT.md`.
- **Renderer (MVP)**: new vanilla-`HumanoidModel` renderer with four 64×64 skins named after reference characters
  (`nazrin`, `tewi_inaba`, `kazami_yuka`, `saigyouji_yuyuko`). **P2 correction**: the same-named reference files are
  Bedrock atlases, not humanoid-layout skins — the runtime UV check in-game failed on them, so the MVP ships
  generated UV-correct skins instead (see `docs/ASSET_CREDITS.md`); faithful atlases wait for P8. **GeckoLib stays Phase 8**; the Phase 1 de-risk
  check is **done (2026-12-13)**: `software.bernie.geckolib:geckolib-fabric-1.20.1:4.8.6` (+ `mclib:20`) resolves
  from GeckoLib's official Cloudsmith maven and loads in `runClient` — decision: **upstream dependency, not an
  embed** of the reference's `geckolib3/` + `molang/` (~214 files). Still pending: visual render of one bedrock
  model (needs model assets — P2/P8). Note: GeckoLib 4's API differs from the reference's embedded geckolib3
  packages; Phase 8 adapts.
- **Testing**: Fabric GameTest + `runClient`/`runServer` checklists; JUnit for pure logic.
- **Package layout** (at repo root):

```
src/main/java/com/github/tartaricacid/touhoulittlemaid/
  TouhouLittleMaid.java          entrypoints (main + client)
  registry/                      entities, items, blocks, menus, sounds
  entity/                        MaidEntity + synced data
  ai/task/                       task system — subset of reference ai/ (goals only, not ai/service)
  item/  block/  inventory/      content + maid container menus
  network/                       C2S/S2C payloads
  client/                        renderer, layers, GUI screens, config screen
  datagen/                       providers
  compat/                        empty in MVP; essentials in Phase 5, AI hooks in Phase 6
  ai/service/  ai/agent/         online layer — Phase 6 (faithful port)
  util/
```

## 4. Decisions log (Phase 0 interview, rounds 1–3)

| Q | Decision |
|---|---|
| Q1 | Work directly on branch `1.20` |
| Q2 | Favorability core in MVP; **gain triggers deferred** (death-only decrease) |
| Q3 | Farming = faithful port, **no tilling** |
| Q4 | Combat = **melee only**; ranged deferred |
| Q5 | GUI keeps backpack containers, bauble tab, and task/config top tabs (scope expanded) |
| Q6 | Smart slab full 3-state; **maid-count cap deferred** to Phase 5 |
| Q7 | HumanoidModel renderer + 64×64 reference textures + attribution file |
| Q8 | EMI as the single recipe viewer |
| Q9 | All 17 lang JSONs copied verbatim |
| Q10 | **No GitHub Actions CI** — GitHub = history/diagnostics only |
| Q11 | Datagen for recipes/tags/loot/advancements/models |
| Q12 | GUI opens on plain owner right-click; sneak-click = sit toggle |
| Q13 | Storage backpacks only (empty/small/middle/big); functional 4 deferred |
| Q14 | Bauble grid + 3 simplest baubles (magnet/fall/fire); other 8 deferred |
| Q15 | Config tab = `pick_type`, `show_backpack`, `show_back_item` only |
| Q16 | Task tab = default config **+ attack monster-list editor** |
| Q17 | Task switching via paged side-list buttons; `TaskIdle` included |
| Q18 | **Vanilla recipes now, altar later** (altar + power system = own phase) |
| Q19 | Content slice = items only; **blocks return later, each with its behavior package** |
| Q20 | `give_smart_slab_config` advancement grants `smart_slab_init` on login (flag on until Phase 5) |
| Q21 | GeckoLib stays Phase 8; **dependency de-risk check in Phase 1** |

## 5. Screens & routes

| Route | Phase | Notes |
|---|---|---|
| Maid main inventory screen (slots + task-list side buttons + tab strip) | 3 | core GUI |
| Backpack screens (empty / small / middle / big) | 3 | storage trio only |
| Bauble screen (5×6, favorability-gated rows) | 3 | 3 baubles in MVP |
| Maid config tab (3 buttons) / Task config tab (+ attack list editor) | 3 | |
| Mod config screen (Mod Menu → Cloth Config) | 5 | essentials tier |
| Altar crafting (block interaction, no GUI — see §8.4) | Altar phase | post-P5 |
| AI chat screen + voice controls | 6 | online layer |
| Model pack browser (download manager UI) | 7 | replaces `client/download/` |
| Advanced GUI polish | 8+ | deferred |

## 6. Data model

- **Registries**: `EntityType` (Maid), Items (slabs, backpacks, baubles, egg, taming item is vanilla `cake`),
  MenuTypes, Sounds, RecipeSerializers (vanilla types only in MVP). No blocks in the MVP.
- **Entity state (DataTracker)**: owner UUID, favorability (int), current task (uid string). Per-maid sub-configs and
  the attack list sync via payloads; inventory contents sync through the open menu (container sync).
- **Persistence**: entity NBT only — no database.
- **Payloads (planned)**: open GUI / toggle tab, set task, set per-maid sub-config, set attack list, refresh brain,
  sit toggle — mirroring the reference's `MaidTaskMessage`, `ToggleTabMessage`, `MaidSubConfigMessage`,
  `SetAttackListMessage`, `RefreshMaidBrainMessage`.
- **Datagen outputs**: vanilla recipes (backpacks ×3, baubles ×3), loot tables, tags, advancements (incl.
  `give_smart_slab_config` + its reward loot table granting `smart_slab_init`), item models.
- **Config**: global (Cloth Config, Phase 5) + per-maid AI settings; API keys local, never committed.

## 7. Build phases

Each phase ends with `./gradlew build` → run checklist → record verified facts in AGENTS.md/brief.

- **P0 — Clarification & brief**: grill-me interview → verify against `reference/` → this brief. *(done)*
- **P1 — Toolchain**: *(done 2026-12-13 — `build`, `check`, `test`, `runClient` all verified; baseline recorded in
  AGENTS.md.)* Loom scaffold at repo root, entrypoints, root `.gitignore`, **GeckoLib de-risk**: dependency pin
  confirmed (4.8.6 resolves + loads in-game); visual bedrock-model render deferred to P2/P8. **No CI workflow.**
- **P2 — Entity core**: *(done 2026-12-14 — `build` green; `runClient` world test: summon works, UV-correct
  humanoid skin verified by screenshot, login slab grant verified via NBT; live taming/sit/teleport/death checks
  deferred to P4 GameTests — see AGENTS.md.)* MaidEntity, spawn egg, taming (cake), follow/teleport, sit,
  health/damage, favorability core (levels/stats, death-only), humanoid renderer + textures (runtime UV check),
  smart slab 3-state + login-grant advancement.
- **P3 — Tasks + GUI**: *(done 2026-12-15 — `build` green; `runClient` world test: owner-only GUI opens, tab
  switching + task/pickup/attack-list state verified via NBT; button column layout bug fixed post-review; live
  combat + non-owner denial deferred to P4 GameTests — see AGENTS.md.)* `idle`/`farm`/`melee attack` tasks +
  attack-list editor; full GUI suite (main, backpack, bauble, config, task); network payloads; item pickup.
- **P4 — Content slice**: backpack/bauble/slab items, vanilla recipes via datagen, 17 lang files, GameTests.
- **P5 — Essentials compat**: Mod Menu, Cloth Config (global), EMI; 5 deferred config buttons; maid-count cap;
  smart-slab flag config.
- **P6 — Online AI layer**: port `ai/service` (LLM, TTS, STT) + `ai/agent` (tools/skills/wiki) — opt-in, default-off,
  privacy notes in config UI.
- **P7 — Model packs**: downloader + browser UI (`tlmdl.cfpa.team` index protocol).
- **P8 — Bedrock/GeckoLib pipeline**: signature model format + Molang subset (via upstream dependency if the P1
  check confirms it).
- **P9 — Extended compat & polish**: opt-in compat modules, backpacks/baubles breadth, performance pass.
- **Altar phase (post-P5, scheduling flexible)**: altar multiblock + per-player power + power points + HUD +
  `altar_crafting` recipe type + `EntityFairy` power economy; content-slice recipes migrate from vanilla crafting to
  altar recipes when it lands.

### Risks

- Networking/capabilities are Forge-specific: rewrite against Fabric APIs, do not blind-port (per-player power
  persistence is the concrete future example).
- Tencent STT request signing is fiddly; isolate behind an interface for testability (P6).
- GeckoLib version pinning for 1.20.1-Fabric: verified in P1, before P8 depends on it.
- Asset license (CC BY-NC-SA) requires attribution + share-alike on reused assets.

## 8. Deferred-work register (explicit — do not silently drop)

1. **Favorability gain triggers** (meals, games, bookshelf/computer/keyboard, sleep, etc.) — *owner instruction: don't forget.*
2. **Ranged combat tasks** (bow / crossbow / trident / danmaku) — *owner instruction: follow later.*
3. GitHub Actions CI — **dropped entirely**, not deferred (Q10).
4. **Altar + power system**: multiblock, per-player power capability, power-point entity/drops, HUD, `altar_crafting`
   recipe type, `EntityFairy` (the sole power-point source).
5. 8 remaining core baubles; 4 functional backpacks (crafting table / ender chest / furnace / tank — tank needs a
   fluid API).
6. Config-tab buttons: `show_chat_bubble`, `sound_frequency`, `open_door`, `open_fence_gate`, `active_climbing`.
7. Maid-count cap; smart-slab give flag (both → Phase 5 config).
8. Individual behavior blocks (chair, maid_bed, statue, garage_kit, maid_beacon, model_switcher, picnic_mat, games,
   keyboard, bookshelf, computer, shrine, scarecrow, snack_cabinet) — each added later with its behavior package.
9. Model-pack downloader (P7), GeckoLib pipeline (P8; dependency check in P1), online AI layer (P6), advanced GUI
   polish (P8+).

## 9. Key grounding facts (all paths in `reference/`)

- **Taming**: `entity/passive/EntityMaid.mobInteract` → `tameMaid` (lines 657–713); item from
  `config/subconfig/MaidConfig.MAID_TAMED_ITEM` (default `minecraft:cake`). Owner right-click opens
  `openMaidGui`; sneak = sit via `event/maid/SwitchSittingEvent` (LOWEST, cancel).
- **Favorability**: `entity/favorability/FavorabilityManager` + `Type`; `EntityMaid.DATA_FAVORABILITY` (synched),
  NBT `"MaidFavorability"`; levels 0/64/192/384; effects at `EntityMaid` line 908 (health/attack) — MVP takes
  value/levels/stats only, `Type.DEATH` as the sole trigger.
- **Tasks**: `api/task/IMaidTask` + `entity/task/` (`TaskIdle`, `TaskNormalFarm`, `TaskAttack`);
  `TaskManager` uid map (`touhoulittlemaid:farm`, `touhoulittlemaid:attack`); `EntityMaid.DATA_TASK` (string,
  synched); brain WORK activity in `entity/ai/brain/MaidBrain` (followOwner is CORE, line 99).
- **Farming**: `entity/ai/brain/task/MaidFarmMoveTask` + `MaidFarmPlantTask`; harvest via `CropBlock.isMaxAge`;
  no tilling code exists anywhere in the maid AI.
- **Combat**: `TaskAttack` uses vanilla `StartAttacking` + `MaidMeleeAttack`; `isWeapon` = `ATTACK_DAMAGE`
  attribute; `IAttackTask.canAttack` excludes players/armor stands/owned tamables; monster-list editor =
  `client/gui/entity/maid/task/AttackTaskConfigGui` + `SetAttackListMessage`.
- **Smart slab**: `item/ItemSmartSlab` (`Type.INIT/EMPTY/HAS_MAID`), `init/InitItems` lines 48–50; capture in
  `event/maid/SlabClickEvent` (NBT `saveWithoutId`); no recipe — granted by
  `advancements/give_smart_slab.json` → `loot_tables/give_smart_slab.json` via `GiveSmartSlabConfigTrigger`
  (`config/subconfig/MiscConfig.GIVE_SMART_SLAB`, default true).
- **GUI**: main container `inventory/container/MaidMainContainer` (6 maid slots at 143+18i, 4 armor, 2 hands, 36
  player); backpack containers `inventory/container/backpack/*` (small 6 / middle 18 / big 30); bauble grid 5×6 =
  `BaubleContainer` (30 slots, rows by favorability level); tabs `client/gui/entity/maid/MaidTabs`; task picker =
  paged side list in `AbstractMaidContainerGui` from `TaskManager.getNotHiddenTaskList`; config buttons in
  `client/gui/entity/maid/config/MaidConfigContainerGui` (8 total, 3 ship in MVP).
- **Pickup**: `EntityMaid.pushEntities` (line 715) + attribute `maid_pickup_range` (`init/InitAttribute.java:38`,
  default 0.5); `PickType` (`ONLY_ITEM`/`ONLY_XP`/`ALL`); full inventory leaves the item.
- **Altar (deferred)**: `block/BlockAltar` (324 lines, `EntityBlock`, no GUI — single-slot insert, output spawns as
  entity), `tileentity/TileEntityAltar`, `crafting/AltarRecipe(Serializer)`, `block/multiblock/MultiBlockAltar`
  (4 orientation templates), `capability/PowerCapability` (per-player 0–5), `entity/item/EntityPowerPoint` (326
  lines, `playerTouch` +value/100), HUD `client/event/ShowPowerEvent` (display-only — crafting is server-side);
  only `entity/monster/EntityFairy` implements `IHasPowerPoint` (sole drop source).
- **Assets**: lang `reference/src/main/resources/assets/touhou_little_maid/lang/` (17 JSONs); reference recipes are
  hand-written under `data/touhou_little_maid/recipes/` (+ `recipes/altar/`); maid textures live in the embedded
  `tlm_custom_pack/.../textures/entity/` (233 PNGs, mostly 128×128 bedrock-layout; 64×64 candidates: `nazrin`,
  `tewi_inaba`, `kazami_yuka`, `saigyouji_yuyuko`); no standalone humanoid renderer exists in the reference — the
  MVP renderer is new code; licenses `reference/LICENSE-MIT` + `reference/LICENSE-CC`.

## 10. Final copyable prompt

Paste the block below into a fresh session in this repo to start implementation without re-interviewing.

```markdown
# Kickoff — Touhou Little Maid, fresh Fabric rewrite (implementation session)

Implement the Fabric rewrite planned in this repo. Read AGENTS.md first (binding: English only, `reference/` is
read-only, grounded claims only) and `docs/PROJECT_BRIEF.md` (source of truth: decisions, phases, deferred register).
`reference/` is the original Forge 1.20.1 mod — your behavioral reference (MIT code / CC BY-NC-SA 4.0 assets).

## Git & verification policy
- Commit and push every verified increment with a meaningful message. Never rewrite pushed history; fix forward with
  revert. Verify pushes actually landed (`git status` vs origin).
- Tests are mandatory: `./gradlew build` + the phase's run checklist, recording real output. Unverified commands must
  be labeled unverified. No imaginary things — every claim must point to a file or observed output.
- Each phase ends with: build → run checklist → record verified facts in AGENTS.md/brief.

## Target (locked)
- Minecraft 1.20.1, Fabric Loader + Fabric Loom, Java 17, Gradle wrapper at repo root. Mod ID `touhou_little_maid`,
  package `com.github.tartaricacid.touhoulittlemaid`. Replacement mod, not side-by-side.
- No CI (GitHub = history/diagnostics only). No auth/DB/payments. Online features: outbound HTTP, user-configured,
  opt-in, default-off.
- Compat: Mod Menu + Cloth Config + EMI only. Networking via Fabric payload API (rewrite, don't port the 58-file
  `network/`). Entity state via DataTracker + NBT (no capabilities).

## Start here: Phase 1 — Toolchain
1. Loom scaffold at repo root (entrypoints main + client, run configs), root `.gitignore`, `runClient` green.
2. GeckoLib de-risk check: verify the GeckoLib 1.20.1-Fabric dependency (exact version pin, embed-vs-dependency
   decision) and get one bedrock model rendering. Record the result in the brief.
3. Record the verified root Gradle command baseline in AGENTS.md, then proceed phase by phase through the brief's
   §7 (P2 entity core → P3 tasks+GUI → P4 content slice → P5 essentials → P6 AI → P7 packs → P8 GeckoLib → P9 polish,
   altar phase post-P5).

## MVP decisions (settled — do not re-litigate; see brief §4 for all 21)
- Taming: config item, default `minecraft:cake`. GUI on plain owner right-click; sneak = sit toggle.
- Favorability: value + 4 levels (0/64/192/384) + stat scaling (hp 20/30/40/80, atk 2/3/4/6); death-only decrease.
- Farm: faithful port — harvest max-age crops (hoe = break, else collect + replant), plant seeds; no tilling.
- Combat: melee only, weapon = ATTACK_DAMAGE attribute, never target players/armor stands/owned tamables; include the
  attack monster-list editor.
- GUI keeps backpack screens (empty/small/middle/big), bauble tab (5×6, favorability-gated), config tab
  (pick_type/show_backpack/show_back_item), task tab; task switching via paged side list incl. `TaskIdle`.
- Smart slab: full 3-state; `smart_slab_init` granted on login by `give_smart_slab_config` advancement (flag on
  until P5). No maid-count cap yet.
- Content slice: egg + 3 slabs + 3 backpacks + 3 baubles (magnet/fall/fire), vanilla recipes via datagen, all 17 lang
  files verbatim, GameTests. No new blocks (each block returns later with its behavior package).
- Renderer: new HumanoidModel renderer + 64×64 reference textures (runtime UV check) + attribution file. GeckoLib at
  P8 only (dependency check in P1).

## Deferred (do not build now — brief §8)
Favorability gain triggers; ranged combat; CI (dropped); altar + power system + fairy; 8 baubles + 4 functional
backpacks; 5 config buttons; maid cap + slab flag config (P5); behavior blocks; model packs (P7), GeckoLib (P8),
online AI (P6), GUI polish (P8+).
```
