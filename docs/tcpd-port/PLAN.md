# Port Too Cruel Pixel Dungeon onto Shattered Pixel Dungeon v4.0.3

Status: in progress. Written 2026-12-11. Phase 0 done 2026-12-12 (see `inventory.md`, the work-tracking source of truth; it supersedes `challenge-inventory.md`). Phase 1 (T1.1–T1.3) and Phase 2 (T2.1–T2.6, plus integration sweep T2.X) done 2026-12-12. T2.7 (spatial hash) profiled 2026-12-12: full `pos()` refactor **not ported** for now (see §1a). Phase 3 Wave A (T3.A–T3.C), Wave B (T3.D, T3.E) and Phase 4 (T4.1, T4.2) merged 2026-12-12 (compile-checked only; see `dropped.md` "Wave B integration" for leftovers). T3.F sweep merged 2026-12-12: all 104 challenges ticked (compile-checked only, not play-tested). CHAOS_WIZARD on Duelist/Cleric decided 2026-12-12: keep as is (`dropped.md` T3.F). Phase 5 done 2026-12-13: T5.1 audit (`audit/T5.1-summary.md`, user decisions recorded there) and fix tasks T5.2a–T5.2i merged (compile-checked only, not play-tested; see `dropped.md` T5.2x sections). Phase 6 started 2026-12-13: T6.1 paused after config 1 (DEBUG only) and A (upstream 9) passed; B–F and the rest are open, see `qa/T6.1-smoke.md`. T6.2 done 2026-12-13: headless generation test (`core/src/test/.../LevelGenTest.java`, `./gradlew :core:test`, about 95 s) passes on 11364 floors; it found and fixed one freeze (SLIDING on water-feeling floors, see `dropped.md` T6.2). Next: resume T6.1 (user supervises the game window).

## 1. Facts this plan is built on

| | Base game (this repo) | Mod (`../TooCruelPixelDungeon`) |
|---|---|---|
| Version | SPD **v4.0.3** (`0fbf411d7`, branch `master`) | TCPD **1.1.0-dev4** (`c29bd78bc`, "Dev 4", 2022-03-22) |
| Upstream base | – | merge-base with SPD = tag **`v1.1.2`** (`5d1a2dce6`, Jan 2022) |
| Toolchain | Gradle 9.9.1, AGP 9.3.3, Java 11 target, compileSdk/targetSdk 37, minSdk 21, libGDX 1.14.2 | Gradle 7.3.3, AGP 7.0.4, Java 8, SDK 31, libGDX 1.10.0 |
| Package | `com.shatteredpixel.shatteredpixeldungeon` | `ua.dreamfools.toocruelpixeldungeon(.dev)` |

**Size of the two sides:**
- **Mod delta** (`v1.1.2..tcpd/master`): 295 non-merge commits, 784 files, +29.9k / −8.0k lines. Java alone is 646 files, +27.7k / −7.3k. 126 files were added and 654 modified.
- **Upstream delta** (`v1.1.2..v4.0.3`): 4,048 commits, 1,826 files, +194k / −53k lines. This covers new heroes (Duelist, Cleric), branches and level transitions, quests, trinkets, the score system, the Bestiary journal, and more.

**Core of the mod.** `Challenges.java` stops being an int bitmask of 9 flags. It becomes an **enum of ~101 challenges/modifiers**, each with an id, a tier, a difficulty and requirements. A new `Modifiers.java` holds the enabled set as a `boolean[]` and serialises it as a base-36 BigInteger string. Related pieces:
- `utils/Difficulty`, `ChallengesData` and `Deck`.
- New UI: `WndChallenges` (rewritten), `ui/ChallengesBar`, `WndTabbed` changes, and `icons_TCPD.png`.
- "Dynasties", which are shareable challenge sets: `DynastiesScene`, `WndDynastyInfo` and `WndDynastyStart`.
- **Level packs** (`levels/levelpacks/*`: `LevelPack`, `DefaultLevelPack`, `LinearLevelPack`, `Marker`, `Chapter`). These replace the depth navigation in `Dungeon`.

**Mod-owned additions** (low conflict, since they are new files):
- 29 buffs (`actors/buffs`).
- 19 weapon curses (`items/weapon/curses/challenged`).
- Blobs: DanceFloor, DeadlyFluidGas, Desert, DewGas, StormGas.
- Mobs: HolderMimic, HolderStatue, MirrorWraith, Yog, and the Blackjackkeeper NPC.
- `BlackjackRoom`, `PokerToken`, `Currency`.
- Tri-wands (`items/wands/tcpd`) and wand alchemy.
- 3 traps.
- Debug items (`debug/PotionOfDebug`, `ScrollOfDebug`).
- Functional utilities in `SPD-classes/.../utils/function`, `ListUtils`, `Pair` and similar.
- Assets: `items_tcpd.png`, `icons_TCPD.png`, `dashboard.png`, `dance_floor.png`, `blackjackkeeper.png`, `pyrojoke.ogg`.

**Conflict hotspots.** These are files both sides changed heavily. Columns are lines changed by the mod / by upstream since v1.1.2:

| File | Mod | Upstream |
|---|---|---|
| `Hero.java` | 1318 | 1239 |
| `Level.java` | 1004 | 714 |
| `Badges.java` | 755 | 997 |
| `Dungeon.java` | 634 | 580 |
| `Mob.java` | 506 | 1019 |
| `RegularLevel.java` | 395 | 571 |
| `SPDSettings.java` | 598 | 333 |
| `Char.java` | 309 | 755 |
| `GameScene.java` | 283 | 1224 |
| `StatusPane.java` | 292 | 538 |
| `InterlevelScene.java` | 114 | 620 |
| `AlchemyScene.java` | 134 | 699 |
| `MissileWeapon.java` | 119 | 692 |
| `Generator.java` | 200 | 441 |
| `Rankings.java` | 277 | 344 |

**Mod-touched files that upstream deleted or moved.** Every one of these needs a decision (see D5):
- **Moved:**
  - `Bestiary` → `actors/mobs/MobSpawner` (the new `journal/Bestiary` is an unrelated class).
  - `SkeletonKey` → `items/artifacts/SkeletonKey`. This is a different item.
  - `MassGraveRoom`, `RotGardenRoom`, `BlacksmithRoom` → `rooms/quest/`.
  - `VaultRoom` → `rooms/quest/vault/`.
  - `EntranceRoom` → `rooms/standard/entrance/`.
  - `ExitRoom` → `rooms/standard/exit/`.
  - `WndStartGame` → `scenes/HeroSelectScene`.
  - `AndroidGame` → `AndroidLauncher`.
- **Deleted:** `WaterOfTransmutation`, `AnkhInvulnerability`, `Flashbang`, `ShockBomb`, `AlchemicalCatalyst`, `FeatherFall`, `MagicalPorter`, `StoneOfDisarming`, `AltarRoom`, `WndImp`. Upstream also dropped the `ca`/`eu`/`fi` translations.
- **Name collision:** the mod adds `actors/buffs/Invulnerability.java`, which upstream now also has.
- **Concept collision:** the mod has an `ASCENSION` challenge and an `Ascension` buff. Upstream has the amulet-ascent `AscensionChallenge` and a score system that weighs challenges.
- **Upstream already has** "Badder Bosses" (`STRONGER_BOSSES`). The mod maps it to id 56 and edits the boss files.

Upstream has **137 call sites** of the int-bitmask challenge API (`Dungeon.isChallenged(Challenges.X)`, `Dungeon.challenges`, `Challenges.activeChallenges()`). All of them, including the ones in v1.2–v4 content the mod never saw, must move to the enum API.

## 1a. Corrections from the T0.2 inventory (2026-12-12)
- The enum has **104** entries (ids 0–103, dense), not ~101. The 9 extra are tier-5 modifiers: ARCHERY_SCHOOL, SNIPER_TRAINING, CHAOS_WIZARD, GRINDING, GRINDING_2 (deprecated), SLIDING, SECOND_TRY, THUNDERSTRUCK → **T3.F**; DEBUG → **T2.6**.
- Hotspot line counts in section 1 are inflated by tab→space reformatting. Use `git diff -w` (e.g. `Hero.java` is 362 lines, not 1318).
- **Spatial-hash refactor** (new task **T2.7**, before Wave B): the mod replaced `Char.pos` with `pos()`/`pos(int)` and `Level.mobs` with `mobs()`/`addMob()`/`removeMob()` to keep O(1) position maps (`Actor.charsPositioned`, `Level.mobsPositioned`) for INFINITY_MOBS/HORDE/HUGE_LEVELS. ~100+ modified files contain only this. Port it only if profiling shows it is needed; otherwise drop it and keep upstream's fields.
  - **Profiling result (2026-12-12, branch `tcpd/T2.7-profile`, probe `debug/ProfileProbe` + JFR, not merged).** Depth 1 (36×38, 276 passable cells) filled to the cap of ~196 wandering mobs. Actor-thread CPU was 0.14 ms/turn at 8 mobs, 2.1 ms at 100 and 5.6 ms at ~196 (scaling ~n^1.45). Wall time was ~90 ms/turn, set by sprite animation and rendering on the main thread, not by game logic.
  - Actor-thread hotspots at ~196 mobs: `Actor.chars()` copying the whole char set into a new `HashSet` (25%, called from `Mob.chooseEnemy` and `Dungeon.findPassable`), `Actor.findChar` linear scans (~18%, part of it the probe's own spawning), pathfinding (~17%). The mod's `charsPositioned` map only fixes `findChar`; it does not touch the `chars()` copies.
  - Decision: keep upstream's `pos` field and `Level.mobs`. If Wave B (HUGE_LEVELS, HORDE ×3, STACKING, FRACTAL_HIVE) makes 1000+ mobs reachable, re-run the probe there first. The cheap fixes are then in `Actor`/`Dungeon` only: iterate `chars` without copying in the hot callers, and possibly a position index rebuilt in `Actor`. Projected from the measured scaling, 1000 mobs would be ~60–80 ms/turn of actor CPU before such fixes.
  - **Second run (2026-12-12, after Wave B, branch `tcpd/T2.7-profile2`).** Depth 1 with HUGE_LEVELS (BIG/BIGGER/HUGE), HORDE, STACKING, REPOPULATION+FRACTAL_HIVE (nMobsMult 36): 98×85 level, 2025 passable cells. Natural population stayed at 45–59 mob actors over ~450 turns (STACKING packs mobs into one actor), 0.7–0.9 ms/turn of actor CPU. Topped up: ~500 mobs 47 ms/turn, ~1000 199 ms/turn, ~1850 572 ms/turn (quadratic). Only INFINITY_MOBS on enlarged levels reaches that range; the mod warns that it lags.
  - Actor-thread profile at ~1850 mobs: `Actor.chars()` HashSet copies 29% (~3600 copies/turn, from `Mob.chooseEnemy` and `Dungeon.findPassable`), pathfinding (`PathFinder.find` + distance maps) ~32%, `Actor.findChar` 7% (largely the probe's own spawning). The mod's `charsPositioned` would only address the 7%.
  - **Recommended future change (not done, T2.7-lite):** in `Actor`, keep a cached `Char[]` snapshot of `chars`, rebuilt only on add/remove, and use it in `Mob.chooseEnemy` and `Dungeon.findPassable` instead of `Actor.chars()`. About 3 files, roughly −30% actor CPU at high mob counts. Re-measure with the same probe (top-up stages 500/1000/2000) after the change. Pathfinding remains the main cost after that; same as in the mod.
- D5 retarget fixes: `items/keys/SkeletonKey` → `items/keys/WornKey`; `rooms/special/VaultRoom` → `rooms/special/CrystalVaultRoom`; `Flashbang` → `SmokeBomb`; `ShockBomb` → `FlashBangBomb`; `FeatherFall` → `ElixirOfFeatherFall`; `WndImp` → `WndImpOld`; `AnkhInvulnerability` → upstream `actors/buffs/Invulnerability` (supersede the mod's `Invulnerability`). Assets: `effects/fireball.png` → `fireball-short/tall.png`; `interfaces/exp_bar.png` → merged into `status_pane.png`.
- Drop as dead code: `actors/mobs/Yog`, `utils/Screenshot`, the mod's `Bones` changes (fully commented out). `AboutScene` was untouched by the mod. Android `UCEHandler` crash mailer: dropped (D10).
- Mod features missing from the plan: **Fast Animations** setting (T2.5), **upgradable Amulet** + `AMULET_LEVEL_15` badge (T4.1), **trap terrain rework** (`Terrain.TRAP/SECRET_TRAP/INACTIVE_TRAP` removed so traps sit on any tile; T3.D).
- `CHAMPION_ENEMIES` requires `BIOCHIP` (a non-cheese info modifier that shows mob stats). Kept as in the mod.
- Mod strings: each feature task ports its own English keys (D9). Non-English locale diffs are dropped.

## 2. Strategy: forward-port, not merge

Merging 4k upstream commits into the mod would produce hundreds of conflicts in a single serial step that cannot be split up. Instead, **replay the mod's features onto v4.0.3, one subsystem at a time**, using the mod's diff as the spec. This approach:
- splits into independent tasks for subagents,
- keeps the build green after every task,
- treats upstream's restructured code as the source of truth.

How to see both sides from one repo:
```sh
git remote add tcpd ../TooCruelPixelDungeon && git fetch tcpd
git diff v1.1.2 tcpd/master -- <path>      # what the mod changed in a file
git diff v1.1.2 v4.0.3      -- <path>      # what upstream changed in the same file
git show tcpd/master:<path>                # mod's full version of a file
git log v1.1.2..tcpd/master --no-merges -- <path>   # mod commits for a file (intent / messages)
```

**Hook rule, to keep parallel work mergeable.** In hotspot files (`Hero`, `Mob`, `Char`, `Level`, `RegularLevel`, `GameScene`, `Dungeon`, `Item`, `Weapon`), add only **minimal one-line hooks** that call into mod-owned code. Examples: `Challenges.X.enabled()`, a static helper on `Challenges`/`Difficulty`, or a TCPD buff. Put the logic in new or mod-owned files. Never re-paste the mod's whole version of an upstream file.

## 3. Decisions (defaults chosen; override before execution)

| # | Decision | Default |
|---|---|---|
| D1 | Which mod revision to port | `tcpd/master` HEAD (1.1.0-dev4: nature wands, tri-wands, wand alchemy). Stable `v1.0.4` is older and predates the SPD 1.1.x merges. |
| D2 | Where the work lives | This repo, branch `tcpd/port-v4` off `v4.0.3`. Feature branches are `tcpd/<task-id>`, merged back by the integrator. |
| D3 | App identity | Name "Scattered Pixel Dungeon", package `io.mrfdh.scatteredpixeldungeon`. Debug builds get upstream's `.indev` suffix, so a debug build installs side by side with real SPD. The version name is something like `2.0.0-port.N`. |
| D4 | Old TCPD save/settings compatibility | **Dropped.** Delete the `fromLegacy` paths, start a fresh save version, and don't try to load v1.1.2-era bundles. |
| D5 | Mod tweaks to content upstream removed | Re-target the tweak to the replacement content where an obvious one exists (`MobSpawner`, moved rooms, `HeroSelectScene`). Otherwise **drop it and log it** in `docs/tcpd-port/dropped.md`. Do **not** resurrect deleted upstream items. |
| D6 | Overlap with upstream's own challenges | Keep upstream's 9 as entries of the mod enum, with upstream behaviour. The mod's tweaks to them (e.g. its boss edits for STRONGER_BOSSES) are re-applied only if they don't fight upstream's reworked bosses. |
| D7 | Mod `ASCENSION` vs upstream ascent | Keep both. Rename the mod's buff if it collides (`TcpdAscension`). Upstream's score multiplier uses the mod's `Difficulty` instead of the raw challenge count. |
| D8 | New upstream content (Duelist, Cleric, trinkets, new quests/mobs) | Must respect challenges: NO_PERKS, HEADSTART/WARM_WELCOME kits, ANALGESIA, CURSED and so on (Phase 5). |
| D9 | Translations | Port English strings only. Other locales fall back to English. Mod strings go in mod-specific `.properties` keys and never overwrite upstream translations. |
| D10 | Update/news services | Release builds use `debugUpdates`/`debugNews`, or simply don't point at Shattered's feeds. |

## 4. Phases and tasks

Each task lists: **owner files** (exclusive while it runs), **depends on**, and **done when**. ∥ means the tasks can run in parallel.

### Phase 0 — Setup and inventory (serial, 1 agent)
**T0.1 Setup**
1. Create branch `tcpd/port-v4` from `v4.0.3`, then add and fetch the `tcpd` remote.
2. Verify `./gradlew :desktop:compileJava` passes on the untouched base.
3. Commit this `docs/tcpd-port/` folder.

**T0.2 Inventory.** Produce `docs/tcpd-port/inventory.md` with:
- (a) Every one of the ~101 enum entries: id, tier, requirements, and the hunks or files implementing it. The preliminary list is in `challenge-inventory.md`, which the regex left incomplete, so also check indirect use through helper methods such as `_nMobsMult` and `isItemBlocked`.
- (b) Every mod-modified upstream file, tagged `hook-only` / `rework` / `target-gone` (with its D5 resolution), and assigned to exactly one Phase 3 task.
- (c) Mod changes that aren't challenges: UI, dynasties, badges, rankings, settings, changelog, and the debug items.

Read-only. It also marks which mod commits are pure upstream merges, so those are ignored.

### Phase 1 — Foundation (serial, 1 agent; everything else depends on it)
**T1.1 Build identity and engine utils.**
- Apply D3 to `build.gradle`, `android/build.gradle` and `desktop/build.gradle`. Port the launcher icons and the window title.
- Port `SPD-classes` additions: `utils/function/*`, `ListUtils`, `Misc`, `Pair`, `UnorderedPair`, `AlphaManipulable`.
  - Upstream may already provide these, or `java.util.function` may now be usable. minSdk is 21, so check whether AGP desugaring covers it; prefer upstream or JDK equivalents when they work.

**T1.2 Challenge core.**
- Port these to v4.0.3 APIs: the `Challenges` enum (all entries, behaviour hooks as no-op stubs where they touch code ported later), `Modifiers`, `utils/Difficulty`, `ChallengesData`, `Deck`.
- Replace `Dungeon.challenges` with `Dungeon.modifiers` and the bundle key.
- Update `GamesInProgress`, `SPDSettings` (persisting modifiers) and `Rankings` (modifiers string, upstream score uses `Difficulty`).
- Convert **all 137 upstream call sites** to the enum API.
- **Done when:** the game builds and runs, a run starts with upstream's 9 challenges working as before, and save/load round-trips the modifiers.

**T1.3 Challenge selection UI.**
- Port `WndChallenges` (tiers, requirements, descriptions, difficulty), `ChallengesBar`, `WndTabbed` changes, `Icons` with `icons_TCPD.png`, and the in-game challenge indicator.
- Wire them into `HeroSelectScene`, which replaces `WndStartGame`.
- Port the English strings.
- **Done when:** every challenge can be toggled and shown, requirement locking works, and the indicator works in game.

### Phase 2 — Shared mod systems (∥ after Phase 1)
- **T2.1 Level packs × upstream branches/transitions (highest risk).**
  - **Owner files:** `Dungeon` (level navigation parts), `InterlevelScene`, `levels/levelpacks/*`, `LevelTransition` usage, and `Level` entrance/exit code.
  - Re-implement `LevelPack`/`DefaultLevelPack`/`LinearLevelPack`/`Marker`/`Chapter` on top of upstream's `Dungeon.depth`/`branch` and `LevelTransition` model. Don't revert upstream's model.
  - Upstream's quest branches (blacksmith mines, v2.2+) and the ascent must keep working.
  - **Done when:** a normal descent from 1 to 26, the ascent, the blacksmith mine branch and pit falls all work with packs on. The pack-dependent challenges (FORBIDDEN_RUNES, COUNTDOWN, LINEAR, WARM_WELCOME, HEADSTART) have their hook points available.
- **T2.2 Champions.**
  - **Owner files:** `ChampionEnemy` (the mod rewrote it at 1357 lines; upstream changed only 106), `ISwarm`.
  - Covers champion decks, elite champions, and DUNGEON_OF_CHAMPIONS.
  - Must handle new upstream mob types: bosses, quest mobs, and the Cleric/Duelist interactions.
- **T2.3 Mod content and new classes.**
  - **Blobs:** `LevelObject`, `levelobjects/DelayedMobSpawn`, and all the new blobs and effects.
  - **Mobs and NPC:** HolderMimic, HolderStatue, MirrorWraith, Yog, Blackjackkeeper and its sprite, `BlackjackRoom`, `PokerToken`, `CurrencyItem`, `Currency`.
  - **Traps:** the 3 new traps.
  - **Items:** `DummyItem`, `AlchemyPredicate`, and the 19 challenged weapon curses.
  - **Assets:** the sprite sheets (`items_tcpd.png`, sprite index constants).
  - Register everything in `Generator`, `ItemSpriteSheet` and the Bestiary journal (`journal/Bestiary`) where needed. Don't wire in the challenges themselves yet.
- **T2.4 Wands.**
  - Covers tri-wands (`items/wands/tcpd/*`), wand alchemy recipes and the nature-wand modifier.
  - **Owner files:** `AlchemyScene` and the `Recipe` registration, both of which upstream rewrote.
- **T2.5 Meta UI.**
  - Dynasties: `DynastiesScene`, `WndDynasty*`, `NamesGenerator`, `MarkovNameGen`.
  - Title scene buttons (`ChangesButton`, `PrefsButton`), the TCPD changelog (`Cruel_Changes`), `utils/Screenshot` and the About credits.
  - **Owner files:** `TitleScene`, `ChangesScene`.
- **T2.6 Debug tooling.** Port `PotionOfDebug`/`ScrollOfDebug` (debug builds only). Testers need these early, so this can start right after T1.2.

### Phase 3 — Challenge behaviour (∥ in two waves)
Each task implements the listed challenges by porting their hunks as hooks. Within a wave, ownership of the hotspot files is disjoint. Uncheck each challenge in `inventory.md` once it works.

**Wave A** (after Phase 1 plus T2.3/T2.6):
- **T3.A Items and equipment.**
  - **Owner files:** `items/**` except wands/tcpd, plus `Generator`.
  - **Challenges:** ON_DIET, FAMINE, FAITH_ARMOR, PHARMACOPHOBIA, BARREN_LAND, CURSED, CURSE_MAGNET, CURSE_ENCHANT, RETIERED, UNTIERED, LIMITED_UPGRADES, LOBOTOMY, THOUGHTLESS, ANALGESIA (item-side), MOONSHINE_WANDS.
- **T3.B Hero, status and UI.**
  - **Owner files:** `Hero`, `HeroClass`, `Talent`, `StatusPane`, `Toolbar`, `WndHero`, `BuffIndicator`.
  - **Challenges:** BLOODBAG, BARRIER_BREAKER, PLAGUE, INTOXICATION, BLINDNESS, DARKNESS (hero-side), LEGION, SCORCHED_EARTH, TOUCH_THE_GRASS, RACING_THE_DEATH, NO_PERKS, AMNESIA, MARATHON, ON_A_BEAT, SPIRITUAL_CONNECTION, ANALGESIA (UI-side), WARM_WELCOME, HEADSTART.
- **T3.C Mobs and AI.**
  - **Owner files:** `Mob`, `Char`, boss classes, `CharSprite`, `WndInfoMob`, `AttackIndicator`.
  - **Challenges:** SWARM_INTELLIGENCE, INSOMNIA, MIRROR_OF_RAGE, TUMBLER, REVENGE, REVENGE_FURY, ARROWHEAD, ROOM_LOCK, SAVING_GRACE, KING_OF_A_HILL, HAIL_TO_THE_KING, HEART_OF_HIVE, SHARED_PAIN (`killers/SharedPain`), MANIFESTING_MYRIADS, AGNOSIA, CRAB_RAVE, BIOCHIP, ECTOPLASM, STRONGER_BOSSES (subject to D6).

**Wave B** (after Wave A merges and T2.1/T2.2):
- **T3.D Level generation, traps and painters.**
  - **Owner files:** `RegularLevel`, `RegularPainter`, builders, `Trap` and its subclasses, rooms, and the per-region `*Level`.
  - **Challenges:** SMALL_LEVELS, BIG/BIGGER/HUGE_LEVELS, BIG/BIGGER_ROOMS, LINEAR, EXTREME_CAUTION, EXTREME_DANGER, INDIFFERENT_DESIGN, CHAOTIC_CONSTRUCTION, REPEATER, DUPLICATOR, CONCEALMENT, TRAP_TESTING_FACILITY, DESERT, EXHIBITIONISM, DANCE_FLOOR, HUMPPA, THE_LAST_WALTZ, COUNTDOWN.
- **T3.E Population and spawning.**
  - **Owner files:** `Level` (spawning/respawn parts), `MobSpawner`, `Shopkeeper`, `Bones`.
  - **Challenges:** HORDE, STACKING, STACKING_SPAWN, STACKING_CHAMPIONS, REPOPULATION, FRACTAL_HIVE, RESURRECTION, REBIRTH, INVASION, MUTAGEN, EVOLUTION, EXTERMINATION, INFINITY_MOBS, MIMICS, MIMICS_2, MIMICS_GRIND, BLACKJACK, GRINDING_3, CHAMPION_ENEMIES/ELITE_CHAMPIONS spawn rates.
  - `Level` is shared with T3.D, so T3.E rebases onto T3.D, or the integrator merges the two in sequence.

Any challenges left over in `inventory.md` after both waves go to a sweep task, **T3.F**.
- **T3.F scope (after Wave B, 2026-12-12):** the 8 tier-5 modifiers ARCHERY_SCHOOL, SNIPER_TRAINING, CHAOS_WIZARD, GRINDING, GRINDING_2 (deprecated), SLIDING, THUNDERSTRUCK, SECOND_TRY; HORDE scaling in `PoolRoom`, `StatueRoom`, `AquariumRoom`; `depth > 1` first-floor checks in `Level.create`/`createItems` → `!Dungeon.isFirstLevel()`; the mod's removal of bones on the last shop and boss levels; CHAOS_WIZARD on Duelist (weapon abilities) and Cleric (tome): kept as is (user decision 2026-12-12, see `dropped.md` T3.F).

### Phase 4 — Meta systems (∥ with Wave B)
- **T4.1** Badges: the mod's 755-line change against upstream's 997, re-based onto upstream's badge set. Also Rankings display and `WndRanking` showing modifiers, and Bones.
- **T4.2** The Ascension decision (D7) and score integration.

### Phase 5 — Upstream-new content compatibility (after Phase 3)
- **T5.1** Audit every challenge against content added after v1.1.2:
  - Duelist and Cleric, with their subclasses, armor abilities and talents.
  - Weapon abilities.
  - Trinkets and the trinket catalyst.
  - The blacksmith, imp and ghost quest reworks.
  - New mobs and the bosses' badder variants.
  - Journal/Bestiary entries for mod mobs.
  - New level feelings.

  Output: a list of gaps, then fix them in small follow-up tasks.
- **Done 2026-12-13:** audit in `audit/T5.1a.md`, `T5.1b.md`, `T5.1c.md`, merged plan in `audit/T5.1-summary.md`. Fixes T5.2a–T5.2i merged in two waves. Known leftovers: Feint after-image and Regrowth lotus reject the AGNOSIA disguise (allies, harmless); Trinity's emulated items are not cursed under CURSED; Monk energy and weapon charge caps still reveal hero level under ANALGESIA.

### Phase 6 — QA and release (serial)
- **T6.1 Smoke matrix.** Run the desktop debug build and play scripted checks with the debug items, in four configurations:
  1. no challenges,
  2. upstream 9 only,
  3. each tier at max,
  4. random dynasties.

  Check save/load mid-run, ascent, and each region boss.
- **T6.2 (optional) Headless generation test.** Add a `core` JUnit test using `gdx-backend-headless`. For each challenge × 3 seeds, generate depths 1–26 and assert there's no exception and every level is connected. This catches most crashes from level-gen challenges cheaply. Asset-dependent code (Messages, textures) may need stubbing; time-box it to half a day.
  - **Done 2026-12-13.** Configurations: none, each challenge alone (plus requirements), upstream 9, T6.1 tier sets B–F, 3 random dynasties; 3 seeds each; main path plus quest sub-floors. Checks: no exception, no hang (60 s guard), level save/load round trip, exit reachable from entrance on non-boss floors. Options in the class comment (`-Dlevelgen.only/seeds/ids/seed/hero/branches/dump`).
- **T6.3** Android build on Waydroid: install, start a run, save/resume, rotate, and background/foreground.
- **T6.4** Update the changelog and README build notes. Write `dropped.md` up to date.

## 5. Rules every subagent follows
1. Work on your own feature branch or worktree, based on the current `tcpd/port-v4`. Touch only your **owner files** plus new files. If you need a change in a file you don't own, add a minimal hook and note it in your report, or stop and report.
2. Port **intent, not text**. Read the mod hunk (`git diff v1.1.2 tcpd/master -- f`) and the mod commit messages, then write the change against v4.0.3's current code. Use upstream code style: tabs, the GPL header on new files, and `Messages.get` keys.
3. The build must stay green: `./gradlew :core:compileJava :desktop:compileJava` before every commit. Run `./gradlew desktop:debug` for a smoke test where behaviour changed.
4. Use small commits, prefixed with `[tcpd-port T<id>]`. Don't push. Don't touch `master`.
5. Record every dropped or retargeted mod change in `docs/tcpd-port/dropped.md`, and every newly working challenge in `inventory.md`.
6. Report at the end:
   - files touched outside ownership,
   - challenges done or partial,
   - anything left as a stub,
   - commands run and their result.

**Integrator (main session).** It sequences the phases, merges feature branches into `tcpd/port-v4` in the order above, resolves hook-level conflicts, and re-runs the build after each merge.

## 6. Agent count and order (rough)
```
T0 (1) → T1.1→T1.2→T1.3 (1, serial) → T2.1 ∥ T2.2 ∥ T2.3 ∥ T2.4 ∥ T2.5 ∥ T2.6 (≤6)
       → Wave A: T3.A ∥ T3.B ∥ T3.C (3)  → Wave B: T3.D ∥ T3.E ∥ T4.1 ∥ T4.2 (4)
       → T3.F, T5.1 (+ fix-ups) → T6.x
```
The critical path is T1.2 (the enum conversion) and T2.1 (level packs). Give those to the strongest model and the highest effort. The rest are mostly mechanical.
