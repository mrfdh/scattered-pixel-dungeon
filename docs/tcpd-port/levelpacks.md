# Level packs on top of upstream depth/branch (T2.1 design note)

Written 2026-12-12 for task T2.1.

## What the mod did

TCPD replaced the integer `Dungeon.depth` with a `Marker` object owned by a `LevelPack`
(`Dungeon.levelPack.curLvl`). A marker carried an id (position in the pack), a display name,
a `Chapter` (region), the progression inside the chapter, a scaling depth, a "legacy levelgen
mapping" depth, and boss/shop flags. Navigation (`nextLevel`, `prevLevel`, `curPitFallTarget`,
`visitedNextLevel`, `previousShopFloor`, `cursedTeleportBack`, ...) went through the pack.
About 250 call sites were rewritten to `Dungeon.depth()`, `Dungeon.scalingFactor()`,
`Dungeon.scalingChapter()` or `Dungeon.legacyDepth()`.

Only one pack ever existed, `DefaultLevelPack` (a `LinearLevelPack`), built by
`LinearLevelPackBuilder`:

- vanilla: sewers 1-5, prison 6-10, caves 11-15, city 16-20, halls 21-25, amulet 26;
- `WARM_WELCOME`: every boss floor is moved 4 places up, so each chapter starts with its boss
  (5,1,2,3,4,10,6,7,8,9,...);
- `HEADSTART`: the sewers are removed (the run starts on floor 6);
- `AMNESIA`: every display name is `??`.

In every marker the mod ever built, scaling depth == legacy levelgen depth == the vanilla depth
of that floor, and no vanilla depth appears twice in a pack.

## What upstream did since

v2.2+ keeps `Dungeon.depth` as an int and adds `Dungeon.branch` (0 = main path, 1 = quest
sub-floors: the blacksmith's `MiningLevel` on 11-14, the imp's `VaultLevel` on 16-19).
`LevelTransition` objects stored in each level carry `destDepth`/`destBranch`/`destType`; the
two-arg-plus-type constructor fills in "depth-1"/"depth+1"/surface for regular stairs.
`Dungeon.generatedLevels` (depth + 1000*branch) decides between generating and loading, save
files are `depth<d>[-<branch>].dat`, `Dungeon.scalingDepth()` is the scaling hook (26 during the
ascension challenge). About 290 sites read `Dungeon.depth`.

## Design: the pack orders vanilla depths, `Dungeon.depth` stays the vanilla depth

Because every mod marker's scaling/levelgen depth was the vanilla depth and unique in its pack,
the marker is fully identified by that int. So:

- **`Dungeon.depth` keeps upstream's meaning**: the vanilla depth of the floor (region, scaling,
  quests, boss checks, save file names, seeds, keys, notes, rankings all stay correct untouched).
  `Dungeon.branch` is untouched.
- **A `LevelPack` is an ordering of vanilla depths** on branch 0 plus per-floor data:
  - `Marker` = one floor: `depth`, `Chapter`, `chapterProgression`, `boss`, `shop`,
    `displayName`, optional `customLevel`. Bundlable.
  - `Chapter` enum maps a chapter to its regular/boss/branch level classes
    (`SEWERS..HALLS`, `LAST` for the amulet floor, `EMPTY` for dead ends).
  - `LevelPack` (abstract) is the API the game calls; `LinearLevelPack` stores an ordered
    `List<Marker>`; `LinearLevelPackBuilder` builds one (chapters, amulet level, `shift`,
    `filter`, naming); `DefaultLevelPack` is the vanilla layout.
- **Navigation goes through the pack only where upstream did `depth±1` or compared depths**:
  - `LevelTransition(level, cell, type)`: `REGULAR_EXIT` -> `pack.nextDepth(depth)`,
    `REGULAR_ENTRANCE` -> `pack.prevDepth(depth)`; on branch 0 an entrance of the pack's first
    floor becomes `SURFACE`, and a `SURFACE` entrance on a floor that has a previous floor becomes
    `REGULAR_ENTRANCE`. So every level class gets correct stairs without being edited.
  - `Dungeon.newLevel()`: level class from `pack.levelClass(depth, branch)` (reproduces
    upstream's switch exactly for the default pack, branch 1 included); `deepestFloor` advances by
    pack order (`pack.isDeeper`), not by `>`.
  - `Dungeon.init()`: `depth = pack.firstDepth()`.
  - Falls (`InterlevelScene.fall`, `Dungeon.dropToChasm`, pit rooms, `PitfallTrap`):
    `pack.pitFallTarget(depth)` / `pack.pitFallAllowed(depth)`.
  - `Dungeon.bossLevel(int)` / `shopOnLevel()`: the marker's flags.
  - Return-type teleports (`ScrollOfPassage`, `Fadeleaf`, cursed wand inter-floor teleport):
    `pack.passageDepth`, `pack.prevOrFirstDepth`, `pack.depthsBefore`.
- `Statistics.deepestFloor` stays an int: the vanilla depth of the deepest floor in pack order.
  For the default pack that is upstream's value. Rankings/score keep using it as a number.
- The pack is saved in the game bundle (`level_pack`), so a run keeps its layout even if the pack
  definition or the challenges change. A save without one gets a fresh `DefaultLevelPack`.
- `Dungeon.levelPack` is created in `Dungeon.init()` via `LevelPack.forRun()`.

With the default pack all of this is an identity: same level classes, same transitions, same
seeds (`seedForDepth` untouched), same save files. Upstream's quest branches, ascent, pit falls
and save naming work unchanged; non-default packs only change order, names and flags.

## Hook points for Phase 3 (no behaviour in T2.1)

| Challenge | Hook | Owner |
|---|---|---|
| `WARM_WELCOME`, `HEADSTART` | `DefaultLevelPack.customize(LinearLevelPackBuilder)`: call `builder.shift(Marker::boss, -4)` / `builder.filter(m -> m.chapter() != Chapter.SEWERS)`. Start depth follows automatically (`pack.firstDepth()`). Starting kits stay in `HeroClass`. | T3.B |
| `AMNESIA` / display depth | `LevelPack.displayName(depth, branch)` and `Dungeon.displayDepth()`; UI sites (`StatusPane`, `WndJournal`, `GameScene` descend message, `StartScene`) still print `Dungeon.depth` | T3.B |
| `COUNTDOWN` | `LevelPack.onNewDeepestFloor(int depth)` (first arrival on a deeper floor), `LevelPack.onAmuletAscent(int depth)` (first arrival on a higher floor while carrying the amulet) | T3.D |
| `FORBIDDEN_RUNES` | `LevelPack.souNeeded()` (also `posNeeded()`, `asNeeded()`); upstream's v4 behaviour (every 2nd SoU removed in `Level.create`) is kept (D6) | T2.1 (done, upstream behaviour) |
| `LINEAR` | nothing pack-side: the mod's LINEAR is a builder/painter challenge (`LineBuilder`, `RegularLevel`), not a pack. A linear *pack* is `LinearLevelPack`, which every pack is. | T3.D |
| `EXTERMINATION` | `InterlevelScene.descend()`, marked `TODO(tcpd-port T3.E)` | T3.E |
| first-floor checks | `Dungeon.isFirstLevel()`; upstream sites that still test `Dungeon.depth == 1` (respawn cooldown in `Level`, `RegularLevel` mob counts, `SewerLevel` music/water, `RegularPainter` intro, `SecretRoom`, `AscensionChallenge`) only differ under HEADSTART/WARM_WELCOME | T3.B/T3.D/T3.E |
| journals | `LevelPack.depthsUpTo(int deepest)` for `WndJournal`/`CustomNoteButton` loops that count down from `deepestFloor` | T3.B |
| any pack | `LevelPack.forRun()` picks the pack class for a new run | — |

## Not ported

- `Marker.id`/`levelPackHash`/`legacyLevelgenMapping`/`scalingDepth`: all equal to the vanilla
  depth in practice, so the int is the key. `Dungeon.scalingFactor()`/`scalingChapter()`/
  `legacyDepth()` are not needed: upstream's `Dungeon.depth` / `Dungeon.scalingDepth()` are used.
- `Key.depth`, `Notes` records, `droppedItems`, `Statistics.deepestFloor` as markers: they stay
  ints (unique per pack). Only ordering compares (`Notes` sort, `KeyDisplay`) go through the pack.
- `MagicalPorter`, `AltarRoom`: deleted upstream. Legacy-save converters (`fromLegacy`,
  `getOrLoadFromDepth`): D4.
