# PROMPT.md — Plan: Touhou Little Maid, fresh Fabric rewrite

## Goal

Build a fresh Minecraft **Fabric** version of the Touhou Little Maid Forge mod (reference code lives in
`reference/`). The rewrite must be **functional like the working reference mod**, kept **lightweight where
applicable**, and developed with **agent tooling/skills**. Language policy: **English only** (see AGENTS.md).

Scope guardrails: no auth, no database, no payments. We build no backend and no accounts; all state lives in
world saves. Online features are outbound HTTP calls to third-party APIs that the user configures themselves.

## Locked decisions

| Decision | Choice |
|---|---|
| Target | Minecraft **1.20.1**, Fabric Loader + Fabric Loom, **Java 17** |
| Mod ID | **`touhou_little_maid`** — assets/lang/recipe paths port verbatim; replacement mod, not side-by-side |
| Namespace | `com.github.tartaricacid.touhoulittlemaid` (kept for asset/key parity) |
| First milestone | **Core maid loop**: spawn → tame → follow → 2 tasks (farm + combat) → inventory GUI → small content slice |
| Bedrock/GeckoLib models | **Deferred** to a later phase (~214 reference files: `geckolib3/` + `molang/`) |
| Compat policy | **Essentials only**: Mod Menu + Cloth Config + one recipe viewer (EMI/REI). All compat hooks verified non-load-bearing (guarded `isLoaded()` with fallbacks) |
| Online AI layer | **In scope, phased**: LLM chat, TTS, STT, agent tools, model-pack downloader — opt-in, default-off, user-supplied API keys |
| Brief location | `docs/PROJECT_BRIEF.md` (editable, committed) |
| Reference handling | `reference/` is read-only reference material (AGENTS.md policy) |

## Investigation findings (grounded in `reference/`)

- Scale: **1,488 Java files, 33 mixins**. Largest packages: `client/` (294), `entity/` (187), `geckolib3/`
  (178), `compat/` (152), `ai/` (141), `api/` (85), `network/` (58).
- **Online API calls exist** (confirmed):
  - `ai/service/llm` — OpenAI-compatible LLM chat clients
  - `ai/service/tts` — SiliconFlow, MiniMax, FishAudio, GptSovits, Player2 (`java.net.http`)
  - `ai/service/stt/tencent` — signed Tencent STT requests
  - `ai/agent/` — in-game agent framework (tools/skills/contexts), incl. `QueryMinecraftWikiTool` (online fetch)
  - `client/download/` — model-pack index at `https://tlmdl.cfpa.team/` (+ `http://tlm.cfpa.team:29434/` backup)
- **Compat is not load-bearing**: every core→compat import is guarded (`ModList.isLoaded(...)`,
  `CuriosCompat.isLoadedOrEnable()` with GUI fallbacks). The bauble system has its own core `item/bauble`
  package; Curios is additive. Crucial systems are the mod's own: `api/` extension surface, task/AI system,
  bauble/backpack core, network sync, model pipeline.
- License: code **MIT**, assets **CC BY-NC-SA 4.0** — keep attribution and share-alike when reusing assets.

## Tech stack

- Gradle wrapper at repo root + Fabric Loom; Fabric Loader + Fabric API; Java 17
- **No CI** — GitHub is for commit history and diagnostics only; validation runs locally (`./gradlew build` + run
  checklists). The old workflow stays inert inside `reference/.github/`
- Config: Mod Menu + Cloth Config (mirrors the reference's guarded config screen)
- Networking: Fabric Networking payload API — the reference's 58-file `network/` is rewritten, not ported
- Entity data: vanilla `DataTracker` + NBT (replaces Forge capabilities; lighter)
- Datagen: Fabric datagen for models/loot/recipes/tags/lang
- Testing: Fabric GameTest + `runClient`/`runServer` checklists; JUnit for pure logic
- Later phases: GeckoLib (bedrock models), `java.net.http` clients for the AI services

## Package layout (fresh, at repo root)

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

## Components (MVP)

1. **Scaffold** — Loom project, entrypoints, run configs, root `.gitignore`
2. **Maid entity** — spawn (egg + smart slab), taming/favorability, follow + teleport, health/damage
3. **Renderer** — simple humanoid model + reference textures, basic animations (no GeckoLib yet)
4. **Task system** — two goal trees ported from reference `ai/`: **farming** and **combat**
5. **Inventory GUI** — maid menu with minimal side tabs; item pickup
6. **Content slice** — smart slab, spawn egg, a few blocks/items/recipes through datagen

## Routes (in-game screens)

| Route | Phase | Notes |
|---|---|---|
| Maid inventory screen (main + side tabs) | 3 | core GUI |
| Mod config screen (Mod Menu → Cloth Config) | 5 | essentials tier |
| Backpack screens | post-MVP | bauble/backpack core is load-bearing — port carefully |
| AI chat screen + voice controls | 6 | online layer |
| Model pack browser (download manager UI) | 7 | replaces `client/download/` |
| Advanced GUI polish | 8+ | deferred |

## Data model

- **Registries**: `EntityType` (Maid), Items, Blocks, MenuTypes, Sounds
- **Entity state (DataTracker)**: owner UUID, favorability, current task, inventory contents, back-slot item
- **Persistence**: entity NBT only — no database
- **Packets**: open GUI, set task, taming sync, AI settings sync, pack download requests
- **Datagen outputs**: recipes, loot tables, tags, advancements, block/item models, lang files
- **Config**: global (Cloth Config) + per-maid AI settings; API keys stay in local config, never committed

## Build phases

Each phase ends with `./gradlew build` → run checklist → record verified facts in AGENTS.md/brief.

- **Phase 0 — Clarification & brief**: grill-me interview → verify answers against `reference/` → write
  editable `docs/PROJECT_BRIEF.md` (mod summary, core features, tech stack, screens/routes, data model,
  build phases, final copyable prompt)
- **Phase 1 — Toolchain**: Loom scaffold, entrypoint, `runClient` green, root `.gitignore`, GeckoLib dependency
  de-risk check (version pin, embed-vs-dependency, render one bedrock model)
- **Phase 2 — Entity core**: MaidEntity, spawn/tame/follow, renderer + textures
- **Phase 3 — Tasks + GUI**: farm & combat goals, inventory menu/screen, network payloads
- **Phase 4 — Content slice**: items/blocks/recipes/lang via datagen; GameTests
- **Phase 5 — Essentials compat**: Mod Menu, Cloth Config, EMI/REI recipe display
- **Phase 6 — Online AI layer**: port `ai/service` (LLM, TTS, STT) + `ai/agent` (tools/skills/wiki) —
  opt-in, default-off, privacy notes in config UI
- **Phase 7 — Model packs**: downloader + browser UI (tlmdl.cfpa.team index protocol)
- **Phase 8 — Bedrock/GeckoLib pipeline**: signature model format + Molang subset
- **Phase 9 — Extended compat & polish**: opt-in compat modules, backpacks/baubles, performance pass

### Risks

- Networking/capabilities are Forge-specific: rewrite against Fabric APIs, do not blind-port.
- Tencent STT request signing is fiddly; isolate behind a interface for testability.
- GeckoLib version pinning for 1.20.1-Fabric needs verification before Phase 8.
- Asset license (CC BY-NC-SA) requires attribution + share-alike on reused assets.

## Agent tooling workflow

- **Phase 0** uses the installed **`grill-me`** skill for the clarification interview; **`find-skills`** is
  available if a documentation/brief skill is needed.
- Every brief claim is **verified against `reference/`** before it is written (AGENTS.md: grounded claims only).
- The brief's **final copyable prompt** section is a self-contained kickoff prompt: paste into a fresh session
  to start implementation without re-interviewing.
- After Phase 1, AGENTS.md gains the verified root Gradle command baseline.

## Git management & verification policy

- **Commit and push every change.** Work in small, complete increments: implement → verify → commit → push.
  A commit must represent a working state, never a knowingly broken one.
- **Meaningful commit messages** describing what changed and why. The history is the audit trail and the
  rollback mechanism — keep it readable.
- **Rollback safety**: never rewrite or force-push pushed history. Fix forward with `git revert` when needed.
  If a phase fails validation, revert to the last green commit and re-approach with a smaller step.
- **Verify pushes, don't assume them.** After pushing, confirm the remote actually updated (`git status`
  against `origin`, or `git log origin/<branch>` after fetch). Report the observed result, not the expected one.
- **Tests are mandatory.** No change is done because it "looks right": run `./gradlew build` plus the
  phase-appropriate checks (targeted tests, GameTests, `runClient`/`runServer` checklist) and record the real
  output. Unverified commands must be labeled as unverified.
- **No imaginary things.** Every claim in commits, AGENTS.md, docs, and the brief must be grounded in files
  that exist or command output that was actually observed. If it wasn't run, don't say it passed.
- **Reasonable, logical, practical**: prefer small targeted changes over speculative restructures. Optimize for
  maintainability — clear package boundaries, documented decisions, no dead code, no premature abstraction,
  no invented tooling.

## Out of scope (for now)

- Auth, databases, payments, hosted services
- Side-by-side install with the original Forge mod (same mod ID)
- Full compat matrix, board games/gacha/minigames, legacy pack migration — re-evaluated after Phase 9
