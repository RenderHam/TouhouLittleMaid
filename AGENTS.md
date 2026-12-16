# AGENTS.md

## Language policy

- Strictly Only English

## Project overview

- This repo will host a fresh Minecraft **Fabric** mod: a ground-up rewrite inspired by the Touhou Little Maid mod.
- The repo root is the new project. It is still bootstrapping: no build system, sources, or verified commands exist at
  the root yet.
- `reference/` contains the original forked Touhou Little Maid mod (Minecraft 1.20.1, Forge, ForgeGradle, Java 17),
  kept as reference material for the rewrite.
- Sections below marked **(reference/)** document that original codebase; they apply only to work inside `reference/`.

## Operating rules

- Work from the repo root.
- Treat `reference/` as read-only reference. Don't refactor, fix, restyle, or "clean up" it unless explicitly asked.
- Treat committed files and the verified Gradle command baseline as source of truth. The root project has no verified
  baseline yet — never claim a root-level command works until it has actually been run.
- Keep changes repo-specific. Don't paste generic Java, Fabric, or Gradle advice.
- Don't invent tooling. The reference build has no dedicated lint or formatter Gradle task; the root project has none at
  all yet.
- Don't treat local ignored files as policy. `reference/src/test` is gitignored.
- Prefer minimal, targeted edits over repo-wide cleanup passes.

## Plan: fresh Fabric mod at the root

- Rebuild the mod for Fabric; `reference/` is the behavioral and architectural reference for the port.
- Scaffold the Fabric project (Gradle + Fabric Loom) at the repo root when bootstrap starts; the Minecraft target and
  Java version get fixed at that point.
- Scaffolding also needs a root `.gitignore` — the old one moved into `reference/` with the rest of the Forge project.
- The root build is scaffolded and verified; canonical root commands are recorded below. The Forge-specific notes
  stay scoped to `reference/`.
- Port behavior, data, and ideas from `reference/`; don't copy Forge-specific boilerplate verbatim.

---

## Canonical commands (root project) — verified 2026-12-13

Run these from the repo root.

- Toolchain: Gradle **9.8.2** wrapper + Fabric Loom **1.19.7** (plugin `net.fabricmc.fabric-loom-remap`),
  official Mojang mappings, compile target **Java 17**. Loom 1.19.7 requires **JDK 25+** for the Gradle JVM:
  on this machine run `export JAVA_HOME=/usr/lib/jvm/java-25-openjdk` before any `./gradlew` command.
- Full build: `./gradlew build` — verified 2026-12-13 (`BUILD SUCCESSFUL in 2m 29s`).
- Checks: `./gradlew check` and `./gradlew test` — verified 2026-12-13 (`BUILD SUCCESSFUL`; no test sources yet).
- Client: `./gradlew runClient` — verified 2026-12-13 (needs a display; reaches the main-menu startup path, both
  entrypoints log, GeckoLib 4.8.6 + Fabric API 0.92.13 load; first run downloads assets).
- **No CI** (PROMPT.md Q10): GitHub is history/diagnostics only; validation is local.
- Not yet executed at root — unverified until run: `runServer` (needs EULA acceptance first), `runData` (needs the
  Phase 4 datagen entrypoint).

### Phase 2 runtime facts (verified 2026-12-14)

- `./gradlew build` green after the entity/renderer/smart-slab implementation; `runClient` boots and enters a world
  with no mod crashes (only vanilla auth/narrator warnings and **missing item-model warnings** — item models are
  P4 datagen, so the granted slab currently renders as a purple cube in-world and a missing icon in the hotbar).
- `/summon touhou_little_maid:maid` works; the maid renders with a coherent UV-correct 64×64 humanoid skin and a
  screenshot was inspected. The same-named reference skins are Bedrock atlases and failed the UV check — MVP now
  uses generated skins (`docs/ASSET_CREDITS.md`); faithful atlases remain P8.
- `/data get entity @e[type=touhou_little_maid:maid,limit=1] MaidFavorability` → `0` (synced NBT present).
- Login grant verified end-to-end: player inventory slot 0 is `touhou_little_maid:smart_slab_init` with
  `InitMaidOwner` UUID — custom criterion + advancement + loot table + owner-locking function all fired.
- Not live-verified (code compiled and present, UI automation was unreliable): cake taming, sit toggle,
  teleport-to-owner, favorability death loss. These need a future automated GameTest (P4).

### Phase 3 runtime facts (verified 2026-12-15)

- `./gradlew build` green after tasks/GUI/payloads; `runClient` world test with **no mod crashes** (same vanilla
  warnings + missing item models as P2, still P4 datagen).
- GUI opens via **owner-only right-click** on the maid (non-owner path not re-tested); cake taming re-verified in
  the same session (`Owner` UUID NBT present, cake consumed).
- Tab switching MAIN → CONFIG → TASK → BACKPACK verified by screenshot; the side-button column sits in the
  220–300 x-gap so it no longer covers the armor/hand slots at x=200–218 (fixed after first review).
- NBT-verified live state after GUI interaction: `MaidTask: "touhou_little_maid:farm"` (task button),
  `MaidPickType: 1` (config button cycle), `MaidAttackList: {"minecraft:witch": "NEUTRAL"}` (AttackListScreen row
  cycle), `MaidInventory: [{Slot:0b, cooked_beef Count:5b}]` (pickup magnet, `MaidPickType=1` range).
- Architecture landed: `MaidTasks` UIDs (`touhou_little_maid:idle/farm/attack`), `MonsterType`
  (NEUTRAL/PLAYER_ALLY/ENEMY), `MaidMenu` 6 tabs over 6 `ExtendedScreenHandlerType`s (`ModMenus`), legacy
  `ServerPlayNetworking` channels in `ModPayloads` (set_task / set_subconfig / set_attack_list / open_tab + attack_list
  S2C — attack list is sent **before** `openGui` so the screen reads fresh data), `MaidScreen` + `AttackListScreen`,
  task/pickup logic in `MaidEntity.aiStep` (works regardless of NoAI).
- Bauble tab renders at favorability 0 with slots hidden (gated) — viewed but not conclusively screenshot-confirmed;
  low priority, re-check with P4 GameTests.
- Not live-verified (compiles, logic reviewed): attack task engaging a mob in live combat, non-owner GUI denial.

---

## Reference notes: original Forge mod

Everything below documents `reference/` only. Its commands run from inside `reference/`, which has its own Gradle
wrapper: `cd reference` first, then run the commands as written.

### Environment and toolchain (reference/)

- Build tool: Gradle wrapper (`reference/gradlew`, `reference/gradlew.bat`).
- Java toolchain: Java 17, set by `java.toolchain.languageVersion = JavaLanguageVersion.of(17)`.
- Test dependency: JUnit 4.13.2.
- Applied Gradle plugins include ForgeGradle, Parchment Librarian, MixinGradle, Java, IDEA, Eclipse, and Shadow.
- Common local run tasks come from the ForgeGradle `minecraft.runs` block.
- `reference/readme.md` describes it as a Minecraft Forge or NeoForge mod inspired by Little Maid Mob and Touhou
  Project.
- Main code lives under `reference/src/main/java` and resources live under `reference/src/main/resources`.
- Generated resources are also loaded from `reference/src/generated/resources`.
- The old CI workflow now sits at `reference/.github/workflows/gradle-publish-1.20.yml`. GitHub only runs workflows from
  `.github/workflows` at the repo root, so it is inert in its new location.

### Canonical commands (reference/)

Run these from inside `reference/`.

#### List tasks

Unix:

```bash
./gradlew tasks --all
```

Windows:

```bash
gradlew.bat tasks --all
```

Use this first if you need to confirm task names; verified output includes `build`, `check`, `test`, `runClient`,
`runClient2`, `runServer`, and `runData`.

#### Full build

Unix:

```bash
./gradlew build
```

Windows:

```bash
gradlew.bat build
```

This matches CI and is the right final local validation when a full build is needed.

#### Build without tests

Unix:

```bash
./gradlew build -x test
```

Windows:

```bash
gradlew.bat build -x test
```

This was verified locally; use it when test sources are irrelevant to the change or unavailable.

#### Run game and data tasks

Unix:

```bash
./gradlew runClient
./gradlew runServer
./gradlew runData
```

Windows:

```bash
gradlew.bat runClient
gradlew.bat runServer
gradlew.bat runData
```

`runClient2` also exists if you need the second client profile from `build.gradle`.

#### Run all checks

```bash
# Unix
./gradlew check
# Windows
gradlew.bat check
```

`check` runs the Gradle verification lifecycle and includes tests.

#### Run all tests

Unix:

```bash
./gradlew test
```

Windows:

```bash
gradlew.bat test
```

#### Run one test class

Unix:

```bash
./gradlew test --tests Test --dry-run
```

Windows:

```bash
gradlew.bat test --tests Test --dry-run
```

This exact form was verified locally, and Gradle docs also support `--tests Test` for real execution.

#### Run one test method

Unix:

```bash
./gradlew test --tests Test.testEncodeDecodeRoundtrip --dry-run
```

Windows:

```bash
gradlew.bat test --tests Test.testEncodeDecodeRoundtrip --dry-run
```

This exact form was verified locally, and Gradle docs also support `--tests ClassName.methodName` syntax.

### Testing caveat (reference/)

- `reference/.gitignore` ignores `src/test`.
- `reference/src/test/java/Test.java` may exist locally, but it is only a local example; treat the verified `--tests Test`
  examples as command-shape guidance, not proof that a committed shared test suite exists.

### Lint and formatting reality (reference/)

- There is no verified `spotlessCheck` task; local verification showed `./gradlew spotlessCheck` fails with task not
  found.
- Don't add Spotless, Checkstyle, PMD, or formatter instructions unless the repo is changed to include them.
- For the reference build, Gradle verification is centered on `test`, `check`, and `build`.

### Java style conventions seen in committed sources (reference/)

Useful as a style baseline when porting code from `reference/`.

- Use 4-space indentation and K&R braces.
- Imports are often grouped with blank lines between logical blocks.
- Wildcard imports also exist, so don't rewrite files just to force explicit imports everywhere.
- Package-level non-null defaults are common where `package-info.java` declares them.
- Nullability annotations are mixed. Both `javax.annotation` and JetBrains annotations appear.
- Explicit `@Nullable` and `@NotNull` are common, but not uniform across every package.
- Utility classes are often `final` with a private constructor, but not always.
- Constant names commonly use `UPPER_SNAKE_CASE`.
- Explicit local types are common. `var` is used selectively when the initializer makes the type obvious.
- Error handling now uses context-rich `LOGGER` exception logging. Keep following that pattern in new or updated code.

### Repo-specific constraints (reference/)

- Keep generated-resource behavior intact. `src/generated/resources` is part of the main resources source set.
- Respect mixin and ForgeGradle setup in `build.gradle`.
- Don't treat uppercase statics as automatically immutable. The style baseline found uppercase non-final fields too.

## Validation checklist

Root project (bootstrap phase):

- Confirm changes match the plan above.
- Don't report root build or test results for commands that haven't been run.
- Once the Fabric scaffold exists and is verified, update this file with its real commands.

Reference project (`reference/`):

- Confirm the change is grounded in committed files or locally verified command evidence.
- Run `./gradlew build` or `gradlew.bat build` when a full validation pass is appropriate.
- Use `./gradlew build -x test` or `gradlew.bat build -x test` only when that lighter check matches the task.
- For test targeting, prefer the verified Gradle forms shown above.
- If you need to inspect available tasks first, run `./gradlew tasks --all` or `gradlew.bat tasks --all`.
- Don't report lint results from nonexistent tasks.
- If you mention tests, note that `src/test` is gitignored and local examples are not committed-policy truth.
