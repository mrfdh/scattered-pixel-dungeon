# Dropped or retargeted mod changes

One bullet per item: what, why.

## T1.1 (build identity, SPD-classes)

- Mod Java 8 compat (`appJavaCompatibility = 1_8`, `compileOptions targetCompatibility = 1.8`): kept upstream's Java 11 / SDK 37 settings.
- Mod `jitpack.io` repository and the `UCE-Handler` crash dependency: not needed, upstream has its own crash handling.
- Mod release `minifyEnabled false` / `shrinkResources false`: upstream's R8 settings kept.
- Mod `debugImplementation githubUpdates` comment in `desktop/build.gradle`: not ported (D10, no Shattered feeds anywhere).
- Mod app identity (`ua.dreamfools.toocruelpixeldungeon(.dev)`, "DEV Too Cruel Pixel Dungeon"): replaced by D3 identity.
- `AndroidGame` crash-handler changes in the mod: target class is gone (now `AndroidLauncher`); not ported.
- `PathFinder.find` unused `olds` variable: dead code in the mod, skipped.
- Mod's whole-file reformatting of `ColorMath` (4-space indent): only the added `multiply` was ported.
- `Pair.equals/hashCode`: the mod copied `UnorderedPair`'s unordered equality into `Pair` (wrong for an ordered pair, NPE on null members); replaced with ordered `Objects.equals`/`Objects.hash`.
- `BiFunction.andThen`: mod returned `java.util.function.BiFunction`; now returns the mod's own `BiFunction`.
- `ListUtils.containsAll/containsAny(Iterable, Iterable)`: mod called `toList(content)` instead of `toList(collection)`; fixed.
- `Random.Boolean()`: implemented as `Int(2) == 0` (v4's generator stack has no `peek()`/`nextBoolean`).
- `Bundle.from(Reader/JsonValue)`: v4 `Bundle` is org.json based, so only `Bundle.from(String)` was added (used by `GameSettings.getBundlable`).
- Android monochrome (themed) launcher icon and `src/debug` icons: left as upstream's; the mod has no equivalents. iOS icons not ported (mod's set only differs by art; low priority).

## T1.2 (challenge core)

- `Challenges.fromLegacy`, `enableFromLegacyTier`, `fromString` (per-id tier digits) and the `HELL_CHALS` / int-bitmask read paths in `Dungeon.loadGame`, `Dungeon.preview` and `Rankings.loadGameData` (D4): not ported. `Modifiers` is now stored as the base-36 BigInteger string (bit N = challenge id N) under new bundle keys; the mod stored a 0/1 string per id.
- Settings key: the mod re-used `challenges` (int, then Bundlable); now a fresh `modifiers` key in `SPDSettings` (`KEY_MODIFIERS`), so a stale int `challenges` value is never read as a Bundlable.
- `Dungeon.init` in the mod randomised the challenges when none were selected (`challengesInform`, `modifiers.randomize(seed)`) and reset `dynastyId` in the settings: dropped here, belongs to the dynasty UI (T2.5).
- `Modifiers.getDynasty()` and `Rankings.Dynasty` (plus the dynasty score multiplier in `Rankings.submit`): left to T2.5. `dynastyId` is still persisted.
- `Modifiers.select(int, int)` (random-challenge predicate that returned a `WndChallenges.ChallengePredicate`): needs the new window, T1.3.
- `Challenges.icon()` / `icon(Modifiers)`: need `icons_TCPD.png`, T1.3.
- `Challenges.ascendingChance`, `maxAscension` (Ascension buff): T4.2 (D7). `Challenges.checkExterminators` (Extermination/Revealing buffs): T3.E.
- `CHAMPION_ENEMIES`/`ELITE_CHAMPIONS` `description()` overrides that append the champion deck description: T2.2. The upstream description of CHAMPION_ENEMIES is used.
- `SharedPain` killer: `Challenges.distributeDamage` uses the `SHARED_PAIN` enum constant as the damage source (the enum is a `Hero.Doom`, `onDeath` = `Dungeon.fail(Challenges.class)` + the shared pain message); T3.C swaps in `killers/SharedPain`. `challenges.ondeath` / `challenges.rankings_desc` carry the strings of `utils.killers.sharedpain.*` until then.
- `Difficulty`: the `Badges.Badge` link of each difficulty (CHAMPION_1..7) is removed, v4.0.3 only has CHAMPION_1..3 with a different meaning; T4.1.
- The mod's own strings for the nine upstream challenges (`on_diet`, `faith_armor`, `pharmacophobia`, `barren_land`, `forbidden_runes`, and the changed texts of `swarm_intelligence`, `darkness`, `champion_enemies`, `stronger_bosses`) are not ported; the enum uses upstream's keys (`no_food`, `no_armor`, `no_healing`, `no_herbalism`, `no_scrolls`, ...) so translations keep working (D6, D9).
- Bug fixes while porting: `Deck.Filler.defaultWeight` validated the field instead of the argument; the mod's `ChallengesData` used the same bundle key for the "normal" and "king" decks (not carried over, T2.2 must use distinct keys).
- `Challenges.requirements` of `CHAMPION_ENEMIES` still contains BIOCHIP (id 90), exactly as in the mod (it makes the champion info visible). In the new UI this would force BIOCHIP when enabling upstream's Hostile champions; to be decided in T1.3 / T3.C.

## T1.3 (challenge selection UI)

- **No tabs in the mod.** The inventory/plan described "5 tier tabs" and WndTabbed multi-row tabs, but the mod's `WndChallenges` has no tabs: it is one scrolling list (enabled first, then by tier, with tier headers, "Locked" groups, and Scroll up/Scroll down jump-to-header buttons plus Clear). That design is ported as is. The mod's `WndTabbed` diff is whitespace plus an `IndexOutOfBounds` rethrow and a `final`, so `WndTabbed` is untouched.
- Not ported because the new UI does not need them (v4's own APIs cover them): `ScrollPane.fixScroll()` (v4's `scrollTo` already clamps), `IconButton.onClick` override (empty), `Window.WindowCloseCallback` (unused), the `WndMessage` scrolling variant (nothing long uses it; long text goes through `WndTitledMessage`, which got an equivalent scroll fallback written against v4's `useHighlighting`/`targetHeight` layout), the `WndGame` "Debug Info" button, `WndRanking` score slot/versions/HEIGHT change (T4.1).
- `Chrome.Type.TOAST_EMPTY`/`OUTLINE*`/`FILL` and the mod's repacked `chrome.png`: `ChallengesBar` is drawn with plain `ColorBlock`s instead (the chrome sheet is T2.5). `HealthBar` was not extended (`color()`, 2-arg `level()`); `ChallengesBar` does not extend it.
- `Icons`: ported only `CHALLENGE_HELL/HELL2/HELL3` (tier 2/3/4 trophies), `DIAMOND_CHECKED`, `RED_CHECKED`, from `icons_TCPD.png`. The mod's replacement of `CHECKED`/`UNCHECKED`/`CLOSE`/`CHALLENGE_ON`/`CHALLENGE_OFF` with sheet copies is dropped (upstream's art is identical or newer; `CHALLENGE_COLOR`/`CHALLENGE_GREY` play the roles of ON/OFF). `Icons.NOTES` and `Icons.GOLDEN_RING` (used by other features) are not ported; their pixels are in `icons_TCPD.png` at (11,12,10x11) and (0,35,18x18) for whoever needs them (T2.3/T2.5).
- `effects/spell_icons.png` (inventory row tagged T1.3, mod repack 427 B -> 15 KB, same 128x16): not ported; nothing in T1.3 uses it, it belongs to whichever task ports the spell/wand icon users.
- Challenge icon mapping: `Challenges.icon()` returns `CHALLENGE_GREY` for none, `CHALLENGE_COLOR` for tier 1 (upstream's own icons stand in for the mod's `CHALLENGE_OFF/ON`), then `CHALLENGE_HELL`, `HELL2`, `HELL3` for tiers 2, 3, 4. Tier 5 modifiers do not change the icon (as in the mod).
- The mod's window wrote `SPDSettings.modifiers` on every close, even in read-only mode (so opening the in-run window overwrote the selection for the next run). Now only editable windows write, and they also save on every toggle. The mod's `HashMap` of boxes was replaced by an array indexed by id.
- `WndChallenges` tier-3 name colour changed from red to a lighter red and tier 4 from black to violet (`TIER_COLORS`): both were unreadable on the red checkbox buttons. `DynastiesScene` (T2.5) only uses `TIER_COLORS[0]`.
- Strings: `windows.wndchallenges.*` ported to English `windows.properties` with two typo fixes ("mush", "disabling"). Not ported (other features): `wnddynasty*`, `wndgame.debug`, `wndranking.score/versions`, `scenes.gamescene.*` additions (challenges_info etc., they belong to the mod's forced-random-challenges flow, dropped with `Dungeon.init`'s randomisation in T1.2), `scenes.dynastiesscene`, `ui.changesbutton`. Non-English locale diffs and the dropped `ca`/`eu`/`fi` files: dropped (D5/D9).
- Challenges are available from the start, as in the mod (the mod removed the `VICTORY || debug` gate on the challenge button and the reset of the stored selection when it was not unlocked). Upstream's `scenes.heroselectscene.challenges_nowin` string is now unused; the custom seed, daily and the randomize window keep upstream's victory gate. HeroSelectScene still clears `Dungeon.modifiers` / the custom seed for a non-victory profile at scene start, but no longer the stored selection.
- Hero select randomizer: upstream randomised among its 9 challenges with a 0-9 slider. Now `Modifiers.randomizeChallenges(n)` picks up to n challenges of tiers 1-4 (each pulling in its requirements, which count towards n, but never exceeding n; tier 5 modifiers are kept); the slider is capped at 12 (`MAX_RANDOM_CHALLENGES`). Not the mod's `Modifiers.randomize(seed)` (difficulty-targeted, used by dynasties/forced-random, still there for T2.5).
- `Modifiers.select(amount, old)` (dynasty "epic" mode predicate) ported, with a bug fix: the mod pushed a seeded generator and never popped it, and iterated `HashSet`s (non-deterministic order for the seed). Lists are used now. The 4-argument `WndChallenges(modifiers, editable, needIncrease, filter)` constructor and `title_more`/`need_more` strings are in place for T2.5 (nothing in T1.3 calls it).
- `CHAMPION_ENEMIES` still requires `BIOCHIP` (mod behaviour kept, decision requested by T1.2): enabling upstream's "Hostile Champions" in the window prompts "enable the required challenges?" and enabling it ticks Biochip. The hero-select randomizer enables Biochip silently with it.
- `StartScene` / `WndGameInProgress` AMNESIA/ANALGESIA hiding ("??" level, hidden stats): left to T3.B; a TODO(tcpd-port T3.B) sits at the level text in `StartScene`. `WndGameInProgress` debug text and `WndRanking` ranks are unchanged.
- The ranking view is a tab (v4 has a challenge tab in `WndRanking`, the mod had a button into the window): the tab now shows the difficulty, bar and all enabled challenges/modifiers (tap for the description) instead of the 9 upstream checkboxes.
- `SPD-classes` `GameSettings.getBundlable`: returns the default for a missing/empty key instead of throwing and reporting a JSON exception (first run reported `JSONException: Missing value` every time the challenge selection was read).
- The score line in the window ("x%.2f score") shows the difficulty value, which is what the mod's score multiplier was. `Rankings` still uses upstream's formula until T4.2 wires `Difficulty` in (D7).

## T2.2 (champions)

- Mod's colliding `actors/buffs/Invulnerability.java` and target-gone `AnkhInvulnerability.java` (PLAN §1a / D5): dropped mod's `Invulnerability` class and superseded it with upstream v4.0.3's `actors/buffs/Invulnerability`, updating `Invulnerability.fx(boolean)` to use keyed `CharSprite.aura(getClass(), ...)` (hero keeps upstream's `0xFFFF00` 5-ray aura; Citadel-buffed mobs get the mod's compact `0xFFF2AA` 0.5x aura without clobbering champion auras).
- Upstream v4.0.3 champion fixes kept over mod's v1.1.2 baseline (D6): `Blazing` does not ignite water or trigger fire when knocked into a pit; `Projecting` keeps upstream's +3 range (distance ≤ 4 passable path) instead of infinite FOV; `AntiMagic` keeps upstream's 50% damage reduction (mod had 25%); `Blessed` keeps upstream's 4x accuracy/evasion (mod had 3x); `Giant` keeps upstream's `passable[ch.pos] = ch == target` fix; `Growing` keeps upstream's `0xFF2222` color and `Math.round(3f*multiplier)` scaling cadence; `ChampionEnemy` keeps `revivePersists = true` and per-type ray counts (`rays` 4/5/6); early out-of-depth standout guards (`Crab <= 3`, `Thief <= 4`, `Guard <= 7`, `Bat <= 9`) kept unless `DUNGEON_OF_CHAMPIONS` is active; passive mobs (e.g. `GnollExile`) stay `PASSIVE` on champion roll.
- `Challenges.CHAMPION_ENEMIES.description()`: upstream's `challenges.champion_enemies_desc` already describes the 6 original champions, so only TCPD's 3 extra regular champions (`Flowing`, `Stone`, `Assassin`) are appended (avoiding duplicating upstream's 6 or overwriting translations per D9). `challenges.elite_champions_desc` count typo corrected ("nine" → "eight") to match `EliteChampionsDeck` (the mod intentionally removed `Summoning` from `EliteChampionsDeck` in commit `49f5dd267` while keeping the class; we mirror that).
- `ChallengesData` bundle keys: fixed mod bug where `KING_DECK_NORMAL`/`KING_DECK_ELITE` reused `CHAMPION_DECK_NORMAL`/`CHAMPION_DECK_ELITE` strings; now uses distinct `"king_deck_normal"` / `"king_deck_elite"` keys with null-safe fallback on restore.
- `Flowing` champion: implemented via `ChampionEnemy.speedFactor()` hooked in `Char.speed()` (10x on water), dropping the mod's `Mob.instantWaterMovement` field and 6 mob-file `movementTime()` sweeps.
- `Stone` champion: fixed mod bug `0.5f - Dungeon.scalingChapter()` (which jumped straight to the 0.1f cap in Prison instead of matching the description's `-50% in sewers, -70% in prison, -90% max`) to `Math.max(0.1f, 0.5f - 0.2f * chapter)`.
- `Sacrificial` champion: prevented recursive self-rolling of `Sacrificial.class` on spawn; fixed `Seeking.act()` to detach once after the FOV loop instead of inside it; wired `EliteChampion.onGuardSummoned()` so `Summoning`'s `timer /= 2` actually runs.
- `CharSprite` keyed auras: implemented with thread-safe `LinkedHashMap<Class<?>, Flare>` and synchronized add/remove queues alongside upstream's `State` queues (instead of `SparseArray` keyed by `Class.hashCode()`), keeping upstream's unkeyed `aura(int, int)`/`clearAura()` intact.
- `ISwarm.split()`: replaced the mod's unsafe `Buff.append(clone, buff.getClass())` loop over all buffs (which breaks v4.0.3 `FlavourBuff`s and tracker buffs without no-arg constructors) with copying `revivePersists` non-champion buffs (preserving upstream `AllyBuff`s cleanly), regular `ChampionEnemy` buffs, and (under `DUNGEON_OF_CHAMPIONS`) one random `EliteChampion` with full `guardiansCooldown`. Poison duration uses upstream's `3` instead of `2`.
- Deferred to parallel/later tasks (marked with `TODO(tcpd-port ...)`): `DamageAmplificationBuff`/`AttackAmplificationBuff` interfaces on `ChampionEnemy` (T2.3/T3.C), `TimescaleBuff` base class for `Timebending.Acceleration`/`Sluggish` (T2.3/T3.C; currently works directly via `Char.spend()`), `Revealing` buff (T2.3/T3.E; currently works via inner `ChampionEnemy.EliteReveal`), `Restoring` forced ascension (T4.2 / D7), `Toxic` melee `Intoxication` proc (T3.B), `ISwarm` `KothBanned` (T3.C) and `BannedAscension` (T4.2), and optional `SummoningTrap.summonMobs` delegation (T3.D; `EliteChampion.summonGuards` works directly now).
- **Spawn rate / elite rule (differs from the mod, same as upstream for plain `CHAMPION_ENEMIES`):** `rollForChampion` keeps upstream's float countdown `Dungeon.mobsToChampion` (starts at 1, decremented per rolled mob, a champion at <= 0, then `+= 8 - min(20, scalingDepth-1)/10`, i.e. 1/8 on floor 1 scaling to 1/6 on floor 21). The mod used a per-mob counter with `% 8` (starting at -1, so its first mob was a champion). With `ELITE_CHAMPIONS` the interval is a flat 5 and a champion is guaranteed whenever none exist among the level's mobs (the mod's `existingChamps == 0` rule); every 3rd champion spawned is elite, tracked by `ChallengesData.championsRolled` (the mod used `counter % 3`). Mobs that cannot be champions do not tick the countdown. The call sites are upstream's (`RegularLevel.createMobs`, `Level.spawnMob`); `Level.rollForChampion(Mob)` now passes the level's mobs (or `RegularLevel`'s in-progress spawn list) so the elite rule can count existing champions. T3.E can adjust the rate by editing only `ChampionEnemy.rollForChampion`.
- **Differences vs upstream v4.0.3 `CHAMPION_ENEMIES`:** upstream's 6 types are unchanged in behaviour; the mod's normal deck adds `Flowing`, `Stone`, `Assassin` (3 more, 9 total, weight 3 each, `Assassin` weight 6 with `DARKNESS`). Titles come from a shuffled `Deck` (each type once per cycle) instead of `Random.Int(6)`. The `Giant`/`Antimagic` etc. numbers are upstream's (see above). The out-of-depth guards (`Crab <= 3`, `Thief <= 4`, `Guard <= 7`, `Bat <= 9`) are kept, and lifted by `DUNGEON_OF_CHAMPIONS`. `challenges.champion_enemies_desc` is upstream's text (still says "six types") followed by a new `challenges.champion_enemies_extra` line and the 3 extra types.
- **Who can be a champion (`ChampionEnemy.canBeChampion`, also enforced in `attachTo` so title-spreading elites respect it):** only `Mob`s with `alignment == ENEMY`. Never: NPCs, allies and summons (Cleric/Duelist allies, mirror/prismatic images, `DirectableAlly`, corrupted/charmed-ally mobs), mimics (all variants), anything with `BOSS`/`MINIBOSS`/`BOSS_MINION`/`OBJECT`/`STATIC` (all bosses and their fists/pylons/spawners, Ghost/Wandmaker quest minibosses `FetidRat`/`GnollTrickster`/`GreatCrab`/`RotHeart`/`RotLasher`, the vault guardians), every mob in a `.quest.` package (Imp's crystal-vault mobs), the Blacksmith mine mobs (`CrystalWisp`, `GnollGuard`, `FungalSpinner`; `MiningLevel`/`VaultLevel` also keep their upstream no-op `rollForChampion`), plus `Statue`/`ArmoredStatue`, `Bee` and `TormentedSpirit`. Regular rotation mobs and their rare alts (`Albino`, `GnollExile` (stays passive), `HermitCrab`, `CausticSlime`, `Bandit`, `SpectralNecromancer`, `ArmoredBrute`, `DM201`, `Senior`, `Acidic`, chaos elemental), `Wraith`, `Piranha`/`PhantomPiranha` (only via elite title spreading) are eligible. The badder-bosses variants are bosses, so never champions.
- `ChampionEnemy.EliteReveal` (stand-in for the mod's `Revealing` buff, T2.3/T3.E) only refreshes vision for mobs already in the live level, because the buff is also attached during level generation and save restore when `Dungeon.level` is still the previous level.
- `ScrollOfDebug` `spawn` accepts champion title names (e.g. `spawn Rat blazing citadel x3`, resolved through `ChampionEnemy.allTitles()`); the mod had no such option. `Cruel_Changes` `SwarmSprite` aura restored through the keyed `CharSprite.aura(Class, ...)`.

## T2.6 (debug tooling)

- **Debug-only gating (`DeviceCompat.isDebug()`):** In the mod, `Challenges.DEBUG` was visible in release builds and `HeroClass.initHero` granted `ScrollOfDebug`/`PotionOfDebug` whenever `DeviceCompat.isDebug() || Challenges.DEBUG.enabled()` (and dumped ad-hoc developer scratch items — 3 Force Cubes, Elastic Shortsword, Scale Armor, Stylus, Stones of Intuition, Psionic Blast, Scroll of Rage — on every debug run even without `DEBUG` enabled). In the port, `Challenges.DEBUG` is hidden in `WndChallenges` and disabled (`Challenges.DEBUG.enabled()` returns false) in non-debug builds, and the starter kit (`ScrollOfDebug`, `PotionOfDebug`, `Amulet`, Mind Vision/Invisibility/Magic Mapping/Healing stacks, 1M gold) is only granted when both `DeviceCompat.isDebug()` and `Challenges.DEBUG.enabled()` are true. The mod's ad-hoc developer scratch items are dropped; testers can spawn any item with `PotionOfDebug` / `ScrollOfDebug`.
- **`PotionOfDebug` deferred mod integrations (TODOs left):**
  - `Currency` items under `GOLD`/`currency` category: skipped until T2.3 ports `Currency`/`PokerToken` (`TODO(tcpd-port T2.3)`).
  - "Better curses" weapon enchant category: skipped until T2.3 ports `items/weapon/curses/challenged/*` (`TODO(tcpd-port T2.3)`). Normal enchants and curses use upstream v4.0.3 arrays, plus armor glyph selection was added.
  - `WndUseItem.layoutButtons` is private in v4.0.3: inlined in `PotionOfDebug.WndBetterOptions` with a `ScrollPane` fallback for large categories (e.g. 17 trinkets) so `WndUseItem` stays untouched.
- **`ScrollOfDebug` retargets & deferred mod integrations:**
  - Replaced internal JDK `sun.net.www.protocol.file.FileURLConnection` with standard `URL.getProtocol()` (`"file"` / `"jar"`) for Java 11+ compatibility, lazy-loaded the class trie, and used `Class.forName(..., false, loader)` to avoid eager `<clinit>` side effects.
  - Fixed v4.0.3 APIs and mod bugs: `mob.pos` field instead of `mob.pos()`, `mob.pos != -1` (mod checked `!= 1`), `Boolean.parseBoolean` (mod used `Boolean.getBoolean`), `windows.WndTextInput` 7-arg constructor, and `Level.set(cell, Terrain.TRAP)` in `SET` (until T3.D trap terrain rework, `TODO(tcpd-port T3.D)`).
  - Added `TELEPORT`, `DEPTH`, `IDENTIFY`, and `HERO` commands on top of the mod's `HELP`/`GIVE`/`SPAWN`/`SET`/`AFFECT`/`SEED`/`INSPECT`.
  - Level-pack `Marker` navigation in `DEPTH`/`DebugTools.changeDepth` deferred to T2.1 (`TODO(tcpd-port T2.1)`); champion title spawning in `SPAWN` was added by T2.2 (`spawn Rat blazing citadel`).
- **`Amulet.AC_DESCEND`:** Retargeted from v1.1.2 `InterlevelScene.Mode.DESCEND` (which NPEs without `curTransition` in v4.0.3) to `DebugTools.descend()` using `InterlevelScene.Mode.RETURN` (debug builds only), and added the missing `items.amulet.ac_descend=DESCEND` English string. The mod's `Amulet` upgradability / `AMULET_LEVEL_15` changes belong to T4.1 and are not touched here.
- **`TriWand` debug actions:** Referenced in the `DEBUG` row of `inventory.md`, but `TriWand` is owned by T2.4; T2.4 can check `Challenges.DEBUG.enabled()` directly.

## T2.4 (wands & wand alchemy)

- **Catalyst retarget (D5):** `CircularTriWand.NormalEffect` used `Dreamfoil.Seed`, which upstream renamed to `Mageroyal.Seed` in v1.3. Retargeted to `Mageroyal.Seed` (`misc.properties` `challenges.moonshine_wands_desc` still mentions Dreamfoil from T1.3; T3.A/T5.1 can update the description text if desired).
- **`Recipe.clearInput()` dropped (replaced by v4.0.3 `Trinket.UpgradeTrinket` pattern):** In the mod, `Augmentation.brew()` and `ClearAugment.brew()` returned the input `TriWand` instance without decrementing its quantity and relied on `Recipe.clearInput()` → `AlchemyScene.clearSlots()`, which risked double-collecting the wand into the backpack. Ported to duplicate the wand, decrement all input quantities to 0 (so v4.0.3's `AlchemyScene.craftItem` clears the slots cleanly), and transfer any quickslot binding.
- **`AlchemyScene` re-integration:** Upstream rewrote `AlchemyScene` (+699 lines: 3 output slots, repeat button, split guide, trinket catalyst, radial menu). Only `populate()` needed `AlchemyPredicate` lookup via `Belongings.getAllFiltered` plus a null/bounds guard; `onClick` visibility and `pos()` diffs were dropped.
- **Alchemy Guide page index shifted 10 → 9:** Upstream removed `"Catalysts"` from `Document.ALCHEMY_GUIDE`, leaving 9 upstream pages (0..8). `Document.ALCHEMY_WANDS` (`"TriWands"`) is now page index 9 (`NUM_BUTTONS = 10` in `WndJournal.AlchemyTab`, giving an even 5+5 layout in portrait; `case 9:` in `QuickRecipe.getRecipes`).
- **T2.3 parallel-task stubs (blobs/buffs):** `DewGas`, `StormGas`, `DeadlyFluidGas`, and `SpikyRoots` are owned by T2.3. To avoid add/add merge conflicts while keeping T2.4 buildable and usable, `CircularTriWand` (`NormalEffect`/`StormEffect`) and `FluidTriWand` (`RootEffect`/`GasEffect`) carry `TODO(tcpd-port T2.3)` hooks with safe temporary fallbacks (`pressCell`, `Roots`, `ToxicGas`) and local damage-range formulas matching `StormGas.min/max` (`0.8f`/`1.1f`) and `DeadlyFluidGas.min/max` (`0.8f`/`1.2f`).
- **T2.6 debug toggles deferred:** `TriWand`'s `AC_TOGGLE_RANDOM`, `AC_TOGGLE_PITY`, `fixedChances`, `noNeutralPity`, and `Challenges.DEBUG` checks in `actions()`/`execute()`/`statsDesc()` are left as a `TODO(tcpd-port T2.6)` in `TriWand.java`.
- **T3.A `MOONSHINE_WANDS` spawning deferred:** `Generator.Category.TRI_WAND` is registered and `BasisWand` is appended to `Generator.Category.WAND` with default weight `0` so upstream wand drops are unaffected; boosting `BasisWand` weight in `Generator` and switching `Wandmaker` to `Category.TRI_WAND` when `Challenges.MOONSHINE_WANDS.enabled()` belongs to T3.A (`TODO(tcpd-port T3.A)` in `Generator.java`).
- **`Blob.cleatAt` dropped:** `ThermalTriWand.FrostEffect` clears `Fire` directly via `Dungeon.level.blobs.get(Fire.class)` instead of adding the typo'd `Blob.cleatAt` helper.
- **`MagicMissile` constants renumbered & speed helper simplified:** Upstream added `MagicMissile.SPECK = 1000`, colliding with the mod's `1000..1002`. `FOLIAGE_SPECIFIC`/`FOLIAGE_SNAKE`/`SMOKE` are now `200..202`, and `boltFromCell` uses upstream's existing `MagicMissile.setSpeed(float)` instead of adding a `curSpeed` field.
- **`ItemSpriteSheet` TCPD offset bug fixed:** Upstream v4.0.3 uses all 32 rows of `items.png` (`DOCUMENTS` on row 32). `ItemSpriteSheet.TCPD` is now `xy(1, 33)` (512) with `>= TCPD` checks and `assignItemRect` storing relative frame indices into `film_TCPD` (fixing the mod's off-by-one/out-of-bounds rect bug in `assignItemRect`).
- **Mod bug fixes while porting:**
  - `TriWand.storeInBundle`/`restoreFromBundle`: now saves and restores `augment` (restoring after `super.restoreFromBundle` so `Item.restoreFromBundle`'s `upgrade(level)` doesn't clear it); the mod lost augments on save/load and clone.
  - `TriWand` recipes (`CraftingRecipe`, `Augmentation`, `ClearAugment`): made order-independent across alchemy slots; `ClearAugment` QuickRecipe predicate now matches both `FIRST` and `SECOND` augments (the mod only matched `FIRST`); `CraftingRecipe.sampleOutput` copies `basis.trueLevel()` directly instead of calling `upgrade(level)` (avoiding RNG and matching v4's `1 + level/6` curse-infusion formula); `TriWand.recipes()` uses `identify(false)` so viewing the guide doesn't pollute `Catalog`/`Statistics`; `QuickRecipe` checks `display().getClass()` for identification and opens `WndInfoItem` on `display()`.
  - `Document.pageAvailable(String)`: fixed the mod's inverted branch (`ALCHEMY_WANDS` returns `Challenges.MOONSHINE_WANDS.enabled()`, all other pages return `true`; the mod returned `false` for `ALCHEMY_WANDS` and gated all vanilla pages behind `MOONSHINE_WANDS`).
  - `ThermalTriWand`: fixed `FireEffect` bonus check (`Frost != null || Chill != null` instead of `== null || == null`), removed duplicate `wandProc` in `FireEffect`, added `insideMap` bounds check for 5x5 AOE, and fixed `BlastWave.blast` radius (`augmented ? 5 : 3` instead of `3 : 5`).
  - `Wand.info()`: guards `bmage_desc` with `canImbueStaff()` so Battlemage inspecting `BasisWand`/`TriWand` doesn't emit a missing-text key.
  - `TriWand.DamageWandEffect.damageRoll`: aligned with v4.0.3 `DamageWand` (`Hero.heroDamageIntRange` + `WandEmpower`). Added missing `.ondeath` keys for `CircularTriWand$LightEffect` and `ThermalTriWand$NormalEffect`, and fixed three English typos (`trough`→`through`, `withing`→`within`).

## T2.5 (meta UI: dynasties, title, changelog, fast animations)

- **Title screen layout (`dashboard.png`, `ui/ChangesButton.java`, `ui/PrefsButton.java`):** dropped the mod's restored classic 4-button dashboard (`dashboard.png`, standalone `ChangesButton`/`PrefsButton`). Kept upstream v4.0.3's 8-button `TitleScene` layout (with `TitleBackground`, insets, fade toggle, Journal, Settings, Changes, About) and replaced the disabled `News` button slot with `Dynasties` (`Icons.CHALLENGE_HELL`), keeping both landscape and portrait layouts symmetric.
- **Title/banner art (`assets/interfaces/banners.png`):** dropped. Upstream v4.0.3 doubled the sheet to 512×256 with landscape/portrait variants, and the mod's sheet carries "Too Cruel" branding; kept upstream's banner for now — **needs new "Scattered Pixel Dungeon" banner art**.
- **Themed UI textures (`boss_hp.png`, `status_pane.png`, `exp_bar.png`, `chrome.png`, `menu_button.png`, `effects/fireball.png`, `ui/Archs.java`):** dropped.
  - `boss_hp.png` changed from 64×32 to 128×64 in v4.0.3; `status_pane.png` changed from 128×64 to 128×128 with `exp_bar.png` merged into it; `effects/fireball.png` was split into `fireball-short.png`/`fireball-tall.png` (D5).
  - `chrome.png` in the mod lacks v4.0.3's `TOAST_TR_HEAVY` (29,9,9×9) and `BLANK` regions; `WndDynastyInfo` uses `Chrome.Type.TOAST_TR` instead of the mod's `OUTLINE_THIN`.
  - `menu_button.png` was updated in v4.0.3 and the mod's red recolor only matched the mod's red `status_pane.png`/`boss_hp.png`.
  - `Archs.java` is unused in v4.0.3 (replaced by `TitleBackground` on all menu scenes, including `DynastiesScene`).
- **`utils/Screenshot.java`:** dropped as dead code (zero callers in `tcpd/master`, per PLAN §1a).
- **No-op / out-of-scope T2.5 rows:** `WelcomeScene.java` (mod diff was an unused `Dungeon` import only), `ExitButton.java` (mechanical `onClick` visibility change not needed), `PixelScene.java` (`InterlevelScene.lastRegion` `Chapter.EMPTY` belongs to T2.1), `v0_7_X_Changes.java` (`BadgeBanner` icon tweak only needed for the mod's modified badge sheet).
- **`Hero.win()` not added to `Hero.java`:** in v4.0.3 `SewerLevel.activateTransition` already calls `Dungeon.win(Amulet.class)` and `Dungeon.deleteGame(...)` before entering `SurfaceScene`, while `AmuletScene` does so on `btnExit`. Both scenes now call `WndDynastyStart.showOrRankings(boolean surface)` instead of duplicating `Dungeon.win()` or modifying `Hero.java`.
- **Dynasty bug fixes while porting:**
  - `WndDynastyStart`: fixed missing `return` when `!cur.win`, preserved existing dynasty name on subsequent wins (mod regenerated `current.name` every run), and added `onBackPressed()` handling so closing the dialog cannot leave `AmuletScene`/`SurfaceScene` stuck.
  - `AmuletScene`: fixed `onBackPressed()` to check `btnStay.isActive()` instead of `btnExit.isActive()` so players locked out of exiting by a surface dynasty can still stay and ascend.
  - `Rankings`: applied dynasty score multiplier before sorting `records` and guarded empty `records` in `Dynasty.length()`, `mostUsedClass()`, and `dynastyComparator` (fixing `lhs.records.get(0).hashCode()` vs `.gameID.hashCode()`).
  - `MarkovNameGen`: used `Locale.ROOT` in `toLowerCase` and skipped empty/invalid entries; fixed typos in `utils.namesgenerator.title_second`.
- **`Cruel_Changes.java` placeholder icons & deleted Rook strings:** upstream v4 changelog tabs (`v4.X`–`v0.5-` + `Pixel_Dungeon_Changes`) remain intact; added `TCPD` tab at index 0 with a Scattered Pixel Dungeon v4.0.3 port entry plus the full credited TCPD mod history. Replaced deleted `Challenges` `rook`/`rook_desc` keys with literal text, and used temporary fallback icons with `TODO(tcpd-port T2.3/T3.B/T4.1)` for mod sprites (the T2.2 keyed swarm aura is restored)/buff icons/badges owned by parallel or later tasks.
- **`ui.changesbutton.*` strings in `ui.properties`:** dropped with the standalone `ui/ChangesButton.java` (v4's `TitleScene.ChangesButton` uses `scenes.titlescene$changesbutton.*`).


## T2.1 (level packs)

- **Design change:** the mod replaced the int `Dungeon.depth` with a `Marker` object everywhere (~250 call sites). The port keeps upstream's int `Dungeon.depth`/`Dungeon.branch` as the vanilla depth of a floor and makes the pack an ordering of vanilla depths (see `levelpacks.md`). This is equivalent for every pack the mod built (each marker's scaling and levelgen depth was its vanilla depth, never repeated). So these mod pieces are not ported: `Marker.id`, `levelPackHash`, `scalingDepth`, `legacyLevelgenMapping`, `Marker.Linear`/`Marker.Custom` split, `Dungeon.depth()`, `scalingFactor()`, `scalingChapter()`, `legacyDepth()`, `LevelPack.curLvl`, `generateNextLevel()`, `seedForMarker()` (upstream `seedForDepth(depth, branch)` stays, so seeds match upstream), `visitedNextLevel()` (upstream `generatedLevels` decides load vs generate), `levelFileName()` (upstream save names per depth+branch stay).
- `Key.depth`, `Notes` records, `Statistics.deepestFloor`, `Dungeon.droppedItems`/`portedItems` as markers: stay ints. Only orderings go through the pack (`Notes.Record.compareTo`, `KeyDisplay`, `deepestFloor` advancing in `Dungeon.newLevel`). `portedItems` no longer exists upstream.
- `Statistics.amuletHighestFloor`: replaced by `amulet_highest` inside the pack bundle (`LevelPack.onLevelEntered` → `onAmuletAscent` hook). Upstream's own `Statistics.highestAscent` (ascension challenge) is untouched and still compares depths numerically.
- `DefaultLevelPack.posNeeded/souNeeded/asNeeded` keep upstream's formulas (per vanilla depth); the mod's FORBIDDEN_RUNES halving in `souNeeded` is not ported, upstream v4 removes every second scroll of upgrade in `Level.create` instead (D6).
- `LevelPack.previousShopFloor()` (scroll of passage): upstream v4 changed the passage target to "first floor of the region above"; kept as `LevelPack.passageDepth()`. `cursedTeleportBack()` → `randomDepthAbove()` (upstream v4 only looks 10 floors up). `randomFloor()` (mod `DistortionTrap`, picks a floor for its mob rotation): upstream's `Random.Int(25)` + `Dungeon.bossLevel(floor)` keeps working on vanilla depths (`bossLevel` now asks the pack), dropped. `nextBossFloor()` (only used by `MagicalPorter`) and `bossNextLevel()` (only used by `AltarRoom`): both targets deleted upstream, dropped. `petalsNeeded()` (`DriedRose`): upstream uses depth ints, nothing to do.
- `InterlevelScene`: the mod's `waitingTime = 0f` on error and extra `reportException` call are debugging tweaks, not ported. The EXTERMINATION check was done by T3.E in `fall()`, where the mod had it. The new-game loading screen still shows the sewers (the pack doesn't exist before `Dungeon.init`); harmless until HEADSTART is wired.
- `ShockBomb` (`Dungeon.scalingFactor()` → `FlashBangBomb`): upstream `FlashBangBomb` uses `Dungeon.scalingDepth()`, nothing to do. `RotGardenRoom`/`WornKey` (`Marker` key depth): keys stay ints, nothing to do. `TerrainFeaturesTilemap` (`chapterId()`): vanilla depth gives the right region, nothing to do.
- `EntranceRoom`/`ExitRoom` `important = true`: belongs to the room-removal challenges in `RegularLevel` (T3.D), not ported here. The mod's "guide page 2 on sewers floor 2" check is left as upstream's `depth == 2`.
- `SewerLevel.activateTransition` (surface exit with/without the amulet) moved to `LevelTransition.leaveToSurface`, called from `Level.activateTransition`, since the first floor of a pack is not always a sewer floor.
- Verification harness (headless, not committed): with the default pack, level generation for 3 seeds over depths 1-26 plus a fall, the mines on 12 and the vault on 17 is identical to the untouched base build, except floors 1-2 of the first game of a fresh profile, which already differ between two runs of the base build.

## T2.3 (mod content and new classes)

- **Yog dropped:** `actors/mobs/Yog.java` is dead code in the mod (no references) and is not ported.
- **Spatial-hash refactor not ported:** mod code uses upstream `pos` and `level.mobs`; the mod's `pos()`/`mobs()` accessors do not exist here.
- **Sprite sheet:** one scheme shared with T2.4. `ItemSpriteSheet.TCPD = WIDTH * 32` (== `xy(1, 33)`); indices >= `TCPD` live in `sprites/items_tcpd.png` through `film_TCPD`, `texture()`, `frame()` and `film()`. T2.3 owns `POKER_TOKEN`, `SCROLL_UNKNOWN`, `EXOTIC_UNKNOWN` (row 2); T2.4 owns the wand sprites (row 4). `items_tcpd.png` was byte-identical on both sides. `MagicMissile` TCPD constants are 200..202.
- **Statue neighbour wake-up not ported:** the mod's `Statue.damage` neighbour loop mixed up index vs. offset and never woke the intended cells. `Statue.wakeup()` is kept (used by `HolderStatue`), and `die()` skips the weapon drop when `NoReward` is attached.
- **Selling in other currencies not ported:** the mod's `WndTradeItem.sell(item, currency)` overloads are dropped; selling stays gold-only. Buying uses `Heap.currency`; stealing is only offered for GOLD and outside a `BlackjackRoom`.
- **`Heap.glowing()` not ported.** `Heap.Type.needUnlock`, `Heap.canUnlock()`, `Heap.get(Predicate)`, `Heap.copyTo(Heap)`, `Heap.paid` and `Heap.currency` are.
- **`MirrorWraith.canAscend`:** kept as a plain (non-`@Override`) method because upstream `Mob` has no such hook; `TODO(tcpd-port T4.2)`.
- **Bestiary:** `HolderMimic`, `HolderStatue` and `MirrorWraith` are converted to `Mimic`, `Statue` and `Wraith` (`classConversions`). `Blackjackkeeper` and the 3 mod traps are deliberately NOT listed, so bestiary completion does not depend on challenges being enabled.
- **`Trapping` curse reimplemented:** the mod depended on its trap-terrain rework. The port uses a local `TrapTrigger extends LevelObject`, a local trap list and `canPlaceTrap`, with v4 `Level.setTrap` + `trap.reveal()`. The trap terrain rework (`levels.traps.trap.name_unknown`/`desc_unknown`) stays with T3.D.
- **Android compatibility:** a stray `javax.swing.text.TabableView` import in the mod's curse code was removed; `SpellSprite.CLOCk` is `CLOCK` here.
- **`Challenges.CURSE_ENCHANT` not wired:** `Weapon.Enchantment.betterCurses` and `randomCurse(Collection)` exist, but `randomCurse`/`Weapon.enchant` do not switch curses yet (T3.A). `Universal.levelBonus()`/`tierBonus()` exist on `Enchantment` (return 0) but are not hooked into `MeleeWeapon` level/tier (T3.A).
- **`BLACKJACK`/`MIMICS` room and heap wiring not done:** `Level.getBlackjackRoom()` returns null (overridden in `RegularLevel` via `room(BlackjackRoom.class)`); adding the room and converting heaps is T3.E.
- **`GameScene.showItem`** is a stub (`TODO(tcpd-port T3.B)`, needs `FadingImage`).
- **Strings:** English only, appended as `# TCPD (T2.3)` blocks. The mod had no strings for several hidden challenge buffs, `DummyItem`, the `Dummy` curse and the three traps; minimal English text was added so no key shows as missing. The mod keyed `SpikyRoots` under `actors.blobs.*` although it is a buff; the keys now live under `actors.buffs.spikyroots.*`.
- **TODO resolution from other tasks:** the T2.4 stubs in `CircularTriWand`/`FluidTriWand` now use the real `DewGas`/`StormGas`/`DeadlyFluidGas`/`SpikyRoots`; `PotionOfDebug` gained the "Better curses" category and per-currency items; `Cruel_Changes` uses `DANCE_FLOOR`, `MirrorWraithSprite` and `BlackjackkeeperSprite`. `MimicSprite.canSkipAnimation` keeps the hiding animation in fast mode.

## T2.X (integration)

Gaps between the parallel Phase 2 branches, closed after the merge.

- **Debug depth navigation (T2.6 x T2.1):** `DebugTools.descend()/changeDepth()` and the `depth` command of `ScrollOfDebug` go through `Dungeon.levelPack`: branch 0 accepts every floor the pack has (`marker(depth) != null`), other branches accept the quest sub-floors the pack defines (`levelClass(depth, branch) != DeadEndLevel`), `+N`/`-N` follow the pack's order (`nextDepth`/`prevDepth`), and `first`/`last` map to `firstDepth()`/`amuletDepth()`. `DebugTools.MIN_DEPTH/MAX_DEPTH` are gone. Packs identify floors by vanilla depth, so there are no `Marker` destinations beyond the depth number.
- **`TriWand` debug toggles (T2.6 x T2.4):** `AC_TOGGLE_RANDOM`/`AC_TOGGLE_PITY`, `fixedChances`, `noNeutralPity` (saved in the bundle) and the extra `statsDesc()` lines are back, gated on `Challenges.DEBUG.enabled()` only. The mod also allowed them with `DeviceCompat.isDebug()` alone; here a debug build without the DEBUG modifier shows nothing. Action names are English-only keys (`items.wands.tcpd.triwand.ac_toggle_*`).
- **Champions (T2.2 x T2.3):**
  - `ChampionEnemy implements DamageAmplificationBuff, AttackAmplificationBuff` (`damageMultiplier` = `damageTakenFactor()`, `damageFactor` = `dmg * meleeDamageFactor()`), as in the mod. `Char` still calls the champion-specific `meleeDamageFactor()`/`damageTakenFactor()` loops, so no generic amplification loop exists yet; **T3.C must replace those two champion loops with the generic ones** (otherwise champions would be counted twice).
  - `ChampionEnemy.EliteReveal` is gone, elite spawns attach T2.3's `Revealing`; `Revealing` got EliteReveal's guard (only refresh vision for mobs of the live level, because the buff is also attached during level generation and restore). `ChampionEnemy.isAlwaysVisible` checks `Revealing`, so T3.E's EXTERMINATION only has to attach the buff.
  - `Timebending.Acceleration`/`Sluggish` extend `TimescaleBuff`. `Char.spend` now multiplies all `TimescaleBuff`s (upstream's `Slow`/`Chill`/`Speed` stay special-cased, they are not `TimescaleBuff`s here). This also makes `Godspeed`, `InsomniaSlowdown` and the Timebending curse's `BentTime` take effect.
  - `Restoring` prolongs `Ascension.ForcedAscension` on mobs in view (and is immune to it), `Toxic` adds `Intoxication` on hit, `ISwarm.split()` gives clones `KothBanned` (under KING_OF_A_HILL) and `Ascension.BannedAscension`. The Ascension buffs have no consumer until T4.2 (`Challenges.ascendingChance`, `Mob.canAscend`), the Intoxication effect is T3.B's.
- **Generic `Buff` hooks (T2.2 x T2.3):** `Char.die`, `Char.isInvulnerable` and `Char.properties` now call `Buff.onDeathProc`/`isInvulnerable`/`modifyProperties` on every buff instead of only on `ChampionEnemy` (the mod's behaviour). Without any such buff the result is the same as upstream.
- **`CharSprite` (T2.2 x T2.3):** reviewed. Auras are queued (applied in `update()` like the other states), emitters/custom visuals are immediate. No caller reads an aura back, so queued is fine for all of them (`Ascension`, `Invulnerability`, `ChampionEnemy`, `Cruel_Changes`); an `aura()` then `clearAura()` in the same frame cancels, `clearAura()` then `aura()` replaces. Custom visuals now also follow the sprite alpha (the mod did).
- Checked, nothing to do: no duplicate keys inside or across the base `.properties` files, no duplicate classes or `Assets` constants, no bundle key collisions in `Dungeon` (`level_pack`, `bj_tokens`), `Level` (`levelObjects`) and `ChallengesData`. Phase 3 markers that stay: `Challenges` (T3.C `SharedPain`, T3.E `checkExterminators`, T4.2 `ascendingChance`), `InterlevelScene` (T3.E), `Generator` (T3.A), `GameScene.showItem` (T3.B), `Cruel_Changes` buff icons (T3.B), `MirrorWraith.canAscend` (T4.2), `Rankings` (T4.2), `ScrollOfDebug` `Terrain.TRAP` (T3.D), `ChampionEnemy` summoning delegation (T3.D).
- Hotspot audit (`git diff -w 914113bb6 HEAD` of Hero, Mob, Char, Level, RegularLevel, GameScene, Dungeon, Item, Weapon): only hook-sized changes with no effect on a vanilla run. The largest is `Weapon` (+126 lines: enchantment activate/deactivate, `Universal` delegation in `hasEnchant`/`getEnchant`, `betterCurses`, target helpers), all behind enchantment checks that are false for vanilla enchantments. `Item` is untouched.

## T3.A (items and equipment)

- **Upstream 9 kept at v4.0.3 behaviour (D6):** `ON_DIET`, `FAITH_ARMOR`, `PHARMACOPHOBIA`, and `BARREN_LAND` keep upstream v4.0.3 logic (already mapped in T1.2). Dropped TCPD commit `9897b502` (which removed the `else` branches in `PotionOfHealing`, `ElixirOfAquaticRejuvenation`, and `PotionOfShielding` so they both poisoned and healed/shielded under `PHARMACOPHOBIA`), as well as TCPD's v1.1.2 `Blandfruit`/`SeedToPotion` and `GardenRoom` diffs. Upstream-new food (`SupplyRation`, `PhantomMeat`, `Berry`, `MeatPie`) already inherits `ON_DIET` via `Food.satisfy()`.
- **Target-gone T3.A files (D5):**
  - `items/bombs/Flashbang.java` (replaced by `SmokeBomb.java`) and `items/spells/FeatherFall.java` (replaced by `ElixirOfFeatherFall.java`): mod diffs were spatial-hash `pos()` only — dropped.
  - `items/potions/AlchemicalCatalyst.java` (replaced by `UnstableBrew.java`): `PHARMACOPHOBIA` guard already uses `Challenges.PHARMACOPHOBIA.enabled()` in `UnstableBrew` — dropped.
  - `levels/rooms/special/VaultRoom.java` (retargeted to `CrystalVaultRoom.java`): upstream `CrystalVaultRoom` already uses `Challenges.isItemBlocked()` and `Generator.random(cat)` (which curses under `CURSED`), so no edits were needed.
- **Unused / developer / mechanical diffs dropped from T3.A files:**
  - `Potion.AC_DRINK_HALF` / `AC_DRINK_ALL` (unreachable actions never added in `actions()`), `ReclaimTrap.setStoredTrap()` (only referenced by commented-out debug code in `HeroClass`), `ScrollOfMagicMapping` debug heap reveal, `KindOfWeapon.lvlToNextTier()` (unused), `Item.TIME_TO_PICK_UP` public visibility / `Item.use()` / `Item.clone()` (upstream v4 provides `duplicate()`), `ScrollOfUpgrade` redundant `ScrollOfRemoveCurse.uncurse()` call, and all spatial-hash (`pos()`/`mobs()`) and level-pack (`Marker`/`scalingFactor()`) sweeps.
- **Bug fixes & v4.0.3 adaptations while porting:**
  - **`CryptRoom.prize()`:** TCPD accidentally changed `prize.cursed = prize.cursedKnown = true` to `Challenges.CURSED.enabled()`, making crypt armor uncursed when `CURSED` was disabled. Kept upstream's always-cursed crypt armor (and `Armor.inscribe()` already enforces a curse glyph under `CURSE_ENCHANT`).
  - **`RETIERED` tier cap & transmutation:** Enforced `if (t < 5) bonus++;` in `Weapon.tierBonus()` to match the challenge description ("no higher than tier 5"), and fixed `ScrollOfTransmutation.changeWeapon()` to roll across all 5 tiers (`Random.Int(Generator.wepTiers.length)` instead of TCPD's `Random.Int(4)`).
  - **`ScrollOfEnchantment` under `CURSE_ENCHANT`:** Fixed armor curse glyph slot #2 to exclude `glyphs[0]` (preventing duplicate choices), and allowed enchanting/curse-infusing +3 items under `LIMITED_UPGRADES` (excluding `Dart` and `Artifact`).
  - **`RingOfForce.buffedLvl()`:** Null-guarded `Dungeon.hero` (mod assumed non-null during inspect/tooltip paths).
  - **`SpiritBow.enchant()`:** Deactivates any previously held enchantment before replacing it (mod forgot to deactivate old `BuffEnchantment` on re-enchant). Also hid `SpiritBow.info()`'s STR comparison text under `ANALGESIA`.
  - **`THOUGHTLESS` adapted to v4.0.3 defer-detach:** Upstream v4.0.3 defers detaching known `InventoryScroll` / `ScrollOfEnchantment` / `InventoryStone` until selection/confirmation. Ported `THOUGHTLESS` autouse and cancel-confirm flows directly onto v4.0.3's semantics (including stack-merge lookup on pickup, `WndUpgrade` `force=true`, `StoneOfAugmentation` re-opening the selector on back, and `StoneOfIntuition` dropping/consuming on cancel).
  - **`FAMINE` via `Generator`:** Hooked `Generator.random(Category.FOOD)` / `randomUsingDefaults(Category.FOOD)` to return `SmallRation` under `FAMINE`, covering `Level.create`, `Feeling.LARGE`, `MiningLevel`, `VaultLevel`, `StorageRoom`, `MagicalFireRoom`, and `PitRoom` without adding a hook to `Level.java`.
  - **`MOONSHINE_WANDS` description:** Updated `challenges.moonshine_wands_desc` in `misc.properties` (`Dreamfoil` → `Mageroyal`, `fond` → `found`).
- **Upstream-new item coverage (noted for Phase 5 deep audit):**
  - Covered naturally by T3.A: `Trinket` (`CURSED` in `Trinket.random()`, `ScrollOfRemoveCurse.uncursable()`, `CURSE_MAGNET` drop/throw ban), `EbonyMimic`/`TormentedSpirit`/`SentryRoom`/`VaultLevel` (`CURSED`), Duelist/Cleric weapons (`Cudgel`, `Katana`, `Rapier`, `Sickle`, `WarScythe`, `ThrowingSpike`, `Pickaxe`) under `RETIERED`/`UNTIERED`, `StoneOfDetectMagic` under `THOUGHTLESS` (inherits `InventoryStone`), and upstream-new foods under `ON_DIET`/`FAMINE`.
  - Noted for Phase 5 audit: `TrinketCatalyst` / `WndTrinket` trinket choices are generated via `Generator.random(TRINKET)` (so `CURSED` applies, though trinket curse effects themselves are vanilla-none — only `CURSE_MAGNET` drop/throw lock applies); Cleric's `HolyTome` is an `Artifact` with `unique = true` and unaffected by `CURSED` on start (matching `CloakOfShadows`/`SpiritBow` starter gear); `StoneOfEnchantment` under `CURSE_ENCHANT` calls `Weapon.enchant()`/`Armor.inscribe()` so it already forces curses.
- **Non-T3.A challenge hooks in `items/**` left for owning tasks:** `INTOXICATION` (`Potion`, `PotionOfDragonsBreath` → T3.B), `AMNESIA` (`ScrollOfMagicMapping`, `StoneOfClairvoyance`, `WandOfPrismaticLight` → T3.B), `TOUCH_THE_GRASS` (`WandOfRegrowth`, `CursedWand.forestFire` → T3.B), `INSOMNIA` (`ScrollOfLullaby` → T3.C), `LINEAR` (`EtherealChains`, `ScrollOfTeleportation` → T3.D), `BLACKJACK` (`EnergyCrystal`, `Gold`, `Heap`, `Alchemize`, `WndBag`, `WndTradeItem` → T3.E), `CHAOS_WIZARD`/`THUNDERSTRUCK` (`Item`, `Wand`, `PotionOfShielding` → T3.F), and `Amulet` upgradability (`Amulet` → T4.1).

## T3.B (hero, status and UI)

### Changed against the mod

- **SCORCHED_EARTH kit:** upstream deleted `PotionOfAquaBlast`; the kit gives 2 `AquaBrew` (D5), string updated to match.
- **BLOODBAG:** immunity and resistance are checked against the real damage source, hits for 0 damage do not bleed, and a hero immune to `Bleeding` takes the damage directly.
- **PLAGUE:** intoxication is based on HP actually lost (the mod's value also counted damage absorbed by shields).
- **SLIDING:** the slide stops before pits. The distance-scaled sprite tween is not ported.
- **MARATHON / ON_A_BEAT:** the countdown lives in `ui/TurnTimer` (driven by `StatusPane`) instead of `GameScene`.
- **AMNESIA:** `Amnesia.forgetUnseen()` clears `level.visited` outside the field of view (adjacent cells are kept) and redraws the whole fog, instead of the mod's `needUpdateFog`/`FogOfWar` change. The mod's version also aliased `visited` to `heroFOV`.
- **ANALGESIA:** `ItemSlot` shows strength requirements in the neutral warning colour.

### Not ported

- `GameScene`: the mod's random "pyrojoke" music (upstream v4 picks music per level class).
- `pos()`/`mobs()`/`Marker`/visibility-only hunks: `Talent`, the armor abilities, `CellSelector`, `DangerIndicator`, `LootIndicator`, `QuickSlotButton`, `WndChooseAbility`, `WndChooseSubclass`, `WndHeroInfo`.
- `DeathMarkTracker`/`EndureTracker` as `Damage`/`AttackAmplificationBuff`: a refactor only. Upstream `Char` still handles both; if T3.C switches to the generic loops it must convert them or keep the special cases.
- `WndInfoCell`: belongs to the trap terrain rework (T3.D).
- `HeroClass`: every class (Duelist and Cleric included) is unlocked from the start, as in the mod (user decision 2026-12-12). Upstream rules kept unused as `upstreamUnlocked()`.
- `Hero.die`: the mod's removal of `Bones.leave()` (T3.E/T4.1).
- `BuffIndicator`: constants and art were already added by T2.3.

### Hand-offs

- **T3.C (`Mob`):** `Legion.consumeDeath()` on kills under MANIFESTING_MYRIADS; `MirrorWraith.spawnAt(pos, overkill)` for MIRROR_OF_RAGE / SPIRITUAL_CONNECTION.
- **T3.E:** the EXTERMINATION lock in `TcpdHero.transitionSealed`; `Dungeon.depth == 1` checks behave differently under HEADSTART / WARM_WELCOME.

### Gaps for Phase 5

- ~~CHAOS_WIZARD removes the melee weapon, so Duelist loses weapon abilities and Cleric keeps the tome.~~ Decided 2026-12-12: keep as is (the Duelist loses weapon abilities, the Champion subclass and the weapon talents; Monk, armor abilities and two cursed wands remain; same precedent as the Mage's Battlemage).
- NO_PERKS also locks the Cleric's talent spells.
- INTOXICATION: `PotionOfMastery` and `PotionOfDivineInspiration` override `drink()` and do not intoxicate (the mod's hooks do not reach them either).
- AMNESIA / ANALGESIA do not hide anything in upstream-new UI (e.g. `InventoryPane` item details).
- LEGION waves can start on quest branches; the level seal does not stop teleport items such as the scroll of passage (as in the mod).
- WARM_WELCOME / HEADSTART level order is compile-checked only, not play-tested.

## T3.C (mobs and AI)

- **`STRONGER_BOSSES` (D6):** TCPD made zero gameplay changes to Badder Bosses beyond converting upstream v1.1.2's `Dungeon.isChallenged(Challenges.STRONGER_BOSSES)` checks to `.enabled()` (already in v4.0.3 from T1.2). Kept upstream v4.0.3's reworked bosses intact (`Goo`, `Tengu`, `DM300`, `DwarfKing`, `YogDzewa`, `YogFist`, `CavesBossLevel`, `PrisonBossLevel`) and re-applied only the mod's non-conflicting additions: `DwarfKing` phase-2 softlock guard (summons a subject if `Summoning` is absent and no subjects remain), `Tengu`/`Pylon` `challengeBuff` allow-list in `add(Buff)`, and `PrisonBossLevel.FadingTraps.setFadeDelay(float)`.
- **Skipped T3.C inventory files (78 of 113):**
  - **62 pure mechanical refactor files** (`pos()`/`mobs()` spatial hash not ported per T2.7, `Marker`/`scalingFactor()` kept as int depth per T2.1, `rooted > 0` kept as `boolean`, `LimitedDrops.getCount()`, `movementTime()` dropped in T2.2): 17 buffs (`Burning`, `Combo`, `Corrosion`, `Dread`, `FireImbue`, `Foresight`, `Frost`, `HoldFast`, `Ooze`, `Paralysis`, `PinCushion`, `Poison`, `Preparation`, `PrismaticGuard`, `RevealedArea`, `Shadows`, `ToxicImbue`), 20 mobs (`Bee`, `Brute`, `DM100`, `DM200`, `Eye`, `Golem`, `Guard`, `Piranha`, `Rat`, `RipperDemon`, `RotLasher`, `Scorpio`, `Shaman`, `Skeleton`, `Slime`, `Spinner`, `Succubus`, `Thief`, `Warlock`, `Wraith`), 4 NPCs (`DirectableAlly`, `ImpShopkeeper`, `MirrorImage`, `PrismaticImage`), 20 sprites (`BlacksmithSprite`, `DM100Sprite`, `DM200Sprite`, `DM201Sprite`, `DM300Sprite`, `ElementalSprite`, `EyeSprite`, `FistSprite`, `GnollTricksterSprite`, `GolemSprite`, `GooSprite`, `PiranhaSprite`, `PylonSprite`, `RipperSprite`, `ScorpioSprite`, `ShamanSprite`, `SkeletonSprite`, `UndeadSprite`, `WardSprite`, `WarlockSprite`), and `BossHealthBar`.
  - **5 boss / boss-level files** with only upstream `STRONGER_BOSSES` (D6) + mechanical refactors (`Goo`, `DM300`, `YogDzewa`, `YogFist`, `CavesBossLevel`). Note: `YogDzewa.Larva` no longer needs `Property.SUMMONED` because v4.0.3 gives all Yog minions `Property.BOSS_MINION` (which `Mob.canAscend()` excludes).
  - **3 already-ported files:** `MagicalSleep` (T2.3), `Swarm` (T2.2), `MissileSprite` (T2.5).
  - **8 dropped files/changes:** `Chill`/`Slow`/`Speed` (kept upstream non-stacking special-case in `Char.spend()` per T2.X, not `TimescaleBuff`), `GhoulSprite`/`HeroSprite`/`TenguSprite` (unused 3-arg `move(from, to, moveIntervalMultiplier)` overload had zero callers in `tcpd/master`), `HealthBar` (unused `color()` / public color constants; `ChallengesBar` does not extend `HealthBar` per T1.3), and `WndImp` (target-gone, renamed `WndImpOld` in v4.0.3; only had mechanical refactors).
- **Other dropped mod changes in edited files:**
  - `Char.rooted` kept as `boolean` (not `int`) to stay compatible with upstream and parallel branches; `Roots.detach()` guards `target.buff(SpikyRoots.class) == null` symmetrically with `SpikyRoots.detach()`.
  - `Char.fastGetCharsInFov()` / `Char.fastGetMobsInFov()` dropped (depended on T2.7 spatial hash and had a coordinate bug `y - viewDistance * w`); `MobChallengeHooks` iterates `Dungeon.level.mobs`.
  - `Char.Property.INVULNERABLE` (zero callers in `tcpd/master`) and `Char.Property.ALWAYS_VISIBLE` (already handled by `ChampionEnemy.isAlwaysVisible`) dropped.
  - `Char.clearPath()`, `CharSprite.move(int, int, float)` / `getMoveInterval()`, and `Statue.damage` buggy neighbour-wake loop (`i + pos()`) dropped.
  - `CavesBossLevel` / `PrisonBossLevel` `Terrain.TECHNICAL` trap-rework hunks deferred to T3.D; `Ascension` formatting in `Mob.name()`/`description()`/`die()` deferred to T4.2.
- **Upstream v4.0.3 balance preserved & parallel-agent safety:**
  - `Doom` keeps upstream's `1.67f` (+67% damage taken, matching its description; mod used `2f`).
  - `Vulnerable` applies `1.33f` only to physical attacks (`source instanceof Char`, or `null` for `BIOCHIP` display) post-armor inside `DamageAmplificationBuff`, preserving upstream's physical-only semantics and avoiding inflating DOT bar previews in `Char.incomingDOT()`.
  - `Char.attack()` / `Char.damage()` guard `Endure.EndureTracker`, `ScrollOfChallenge.ChallengeArena`, and `DeathMark.DeathMarkTracker` with `!(x instanceof AttackAmplificationBuff / DamageAmplificationBuff)` so T3.A / T3.B can adopt the interfaces without double-counting.
  - Added `challengeBuff` allow-list to v4.0.3-new blocking-`add(Buff)` mobs (`CrystalSpire`, `GnollGeomancer`, `VaultMirror`, `VaultTokenDoor`) so `AGNOSIA` does not render them invisible.
  - `KING_OF_A_HILL` infighting & `TUMBLER` exclude `BOSS`, `OBJECT`, `STATIC`, `NPC`, and (for KOTH) non-champion-eligible mobs (`ChampionEnemy.canBeChampion`), preventing quest/vault/boss softlocks.
- **Mod bug fixes while porting:**
  - `killers.SharedPain` strings keyed under `killers.sharedpain.*` in `misc.properties` (mod mistakenly put them under `utils.killers.sharedpain.*`, which `Messages.get(this, ...)` could not resolve).
  - `Fury` / `Weakness` return unrounded `float`s (`dmg * 1.5f` / `dmg * 0.67f`) instead of casting to `(int)` (which truncated `AttackAmplificationBuff.damageFormula`'s `m1 = 1f` to `1` and `0`).
  - `InsomniaSlowdown.speedFactor()` returns `1f` and `Mob.speed()` doubles speed only when `InsomniaSlowdown` is absent (fixes the mod bug where a `0.5f` `TimescaleBuff` also halved enemy attack speed in combat).
  - `CharSprite.hidden` is set in `link(Char)` instead of the field initializer (fixes unlinked `CRAB_RAVE` / `WndInfoMob` / `AttackIndicator` / `Bestiary` sprites turning invisible), and `auras`/`customVisuals` use `visualAlpha = hidden ? (invisible == null ? 1f : invisibilityAlpha()) : am` so `Agnosia` disguises remain visible while the underlying sprite has `alpha(0)`.
  - `Agnosia` initializes a non-zero rainbow `color` eagerly, persists it in bundles, and unconditionally hides its custom visual on `fx(false)` (fixing pitch-black UI icons before `fx(true)` and leaked disguises when invisible mobs die).
  - `MobChallengeHooks.buildInfo` overrides subclass `description()` under `AGNOSIA` (preventing `Statue`/`Goo`/`MirrorWraith` info leaks) and wraps `BIOCHIP`'s 1000-roll average in `Random.pushGenerator()`/`popGenerator()` so inspecting mobs does not advance gameplay RNG.
  - `Challenges.distributeDamage` guards `amount <= 0`, dead/`OBJECT` mobs, and empty post-filter target sets (preventing divide-by-zero); `Mob.destroy()` null-checks `Dungeon.hero.buff(Legion.class)` under `MANIFESTING_MYRIADS`; `ScrollOfLullaby` calls `identify()` and `readAnimation()` when blocked by `INSOMNIA` instead of consuming 0 turns.
  - `Statue.die()` / `ArmoredStatue.die()` check `NoReward` & `CorruptingTracker` before `super.die()` and drop equipment only `if (!isAlive())` afterwards, preventing duplicate weapon/armor drops on `TUMBLER`.

## T3.D (level generation, traps and painters)

### Trap terrain rework: replaced by overlay traps

The mod removes `Terrain.TRAP`/`SECRET_TRAP`/`INACTIVE_TRAP` so that traps can sit on any tile. v4.0.3 reads those terrains in far more places (vault and mine quests, both reworked boss fights, tile sheets, journal, pathing), so the port **keeps them**. A trap on an ordinary floor tile behaves as upstream. A trap on any other tile is an *overlay trap* (`Trap.overlay`, rules in `levels/traps/TrapTerrain`): the terrain is left alone and the trap supplies its own avoid/secret flags.

- Not needed as a result: the `Terrain` constants (`TECHNICAL`, `TECHNICAL_2`, `NO_PAINT`), the hunks that used them (`CavesBossLevel`, `PrisonBossLevel`, `BlacksmithRoom`, `BurnedRoom`, `TrapsRoom`, `SecretHoardRoom`, `SecretSummoningRoom`), `DungeonTileSheet`, and `WndInfoCell` (hand-off from T3.B/T3.C).
- Only visible traps are drawn over other tiles; a hidden overlay trap looks like the tile under it.

### Changed against the mod

- **LINEAR:** a new `builders/SpiralBuilder` replaces the mod's rewrite of `LineBuilder`, which upstream also uses for the last shop floor. `LastShopLevel.setRevolutions(0)` is therefore not ported.
- **Size and room challenges** only apply on branch 0 (`TcpdLevelGen.applies()`); the mine and vault floors keep upstream layouts.
- **Very large levels:** levels are capped at 16383 cells (the renderer uses 16-bit quad indices); oversize or unbuildable layouts drop standard rooms and retry. Room painting failures are retried up to 20 times. The amulet floor is capped at 1023 rows (mod: 4096).
- **`RitualSiteRoom`** stays 10x10 (it has a fixed-size internal array, which hung generation). `CellBlockRoom`/`StatuesRoom` use at most 3 rows and columns when room size is scaled.
- **CHAOTIC_CONSTRUCTION / DUPLICATOR:** `GnollRockfallTrap` and vault floor traps are exempt (scripted encounters). Duplicated traps are placed visible and active.
- **Extra room mobs** (piranhas, statues) beyond the vanilla count carry `NoReward`.
- **`DistortionTrap`:** scaled mob count is limited to free adjacent cells; the mod's multi-turn spawner is not ported.
- **First-floor checks** (secret rooms, mimics, hidden door chance, sewer trap list) use `Dungeon.isFirstLevel()`. The tutorial hidden doors keep upstream's `depth == 1/2` (the mod commented the floor 2 one out).

### Not ported

- The debug `FlockTrap` override, the `GatewayTrap` `Terrain.PIT` handling, `TrapTrigger` (T2.3's `Trapping` has its own), and the refactor of the dart, grim and guardian traps onto `TargetingTrap`/`MobSummonTrap`.
- `ShopRoom`'s `MerchantsBeacon` (deleted upstream). `StoneOfDisarming` (deleted upstream, D5). `MassGraveRoom` retarget: mechanical only.
- `LastShopLevel` / boss level removal of `Bones` drops: bones belong to T4.1.
- `pos()`/`mobs()`/`Marker`/`scalingFactor()` hunks in `features/**`, `painters/**`, rooms and boss levels.
- `ChampionEnemy` summoning through `SummoningTrap.summonMobs` (optional; works directly).

### Hand-offs

- **Integration:** `RegularLevel.randomDropCell` conflicts with T3.E; both sides are the same condition in a different order.
- **T3.F:** `RegularLevel` (GRINDING special room count), `TcpdLevelGen.addExtraSupplies` (GRINDING) and `RegularPainter` (SLIDING water) already hold the generation side. `SECOND_TRY` is not touched.

### Gaps for Phase 5

- Compile and headless generation only: trap triggering, overlay trap drawing, Dance Floor, Countdown and LINEAR teleport limits are not play-tested.
- Custom tilemaps in enlarged rooms and the lengthened amulet floor are not checked visually.
- Upstream-new special and quest rooms were not audited for scaled loot or enemies.

## T3.E (population and spawning)

- **Where it lives:** `levels/LevelPopulation` (initial placement, BLACKJACK/MIMICS heaps), `actors/mobs/MobSpawner` (respawn, rotations), `actors/mobs/MobResurrection` (REBIRTH).
- **Deliberate differences from the mod:**
  - Mob counts are `ceil(n * nMobsMultiplier)`. The mod did `n * ceil(multiplier)`, which turned x1.5 into x2.
  - Without `REPOPULATION` the respawner keeps upstream's behaviour; the mod's per-tick `waitTime` loop is used only under `REPOPULATION`.
  - Crowded floors (more than 16x mobs) keep upstream's no-spawn area around the entrance unless `EXHIBITIONISM`.
  - `Level.randomRespawnCell`: the mod's `allowStacking` hunk (`STACKING` let mobs respawn onto occupied cells) and its Mind Vision allowance are dropped.
  - `REBIRTH` never resurrects allies (corrupted enemies still can), NPCs or Mirror Wraiths.
  - `EXTERMINATION` marks only the enemies of the initial population, mobs turned ally don't count, and no "level cleared" banner is shown when the last mob releases a stack.
  - `BLACKJACK` leaves `unique` items where they are and only applies to the main branch.
- **Retargeted to upstream-new content (D5):** `GnollExile` and `HermitCrab` lose their bonus drops under `MUTAGEN`/`EVOLUTION` like the other rare variants. The rare chance still includes the Rat Skull.
- **Hooks in files owned by others:**
  - `Challenges.checkExterminators`; `TcpdHero.transitionSealed` and `InterlevelScene.fall()` (EXTERMINATION); `GameScene.levelCleared()` (new).
  - `RegularLevel.initRooms` (BLACKJACK room), `randomDropCell` (items may share a cell with a mob above 16x mobs), `fallCell` (corridors are used if every room is full).
  - `MobSummonTrap.summonMob` now rolls for a champion, as the mod's `createMob` did (`STACKING_CHAMPIONS`).
  - `HolderMimic.spawnAt` also checks `level.findMob`, because actors aren't initialized during level generation.
  - `Legion.waveSize` uses `Dungeon.isFirstLevel()`; `Gold` and `EnergyCrystal` now extend `CurrencyItem`.

### Not ported

- `GameScene`: the mod placed dropped items with `fallCell` above 16x mobs. Upstream's `randomRespawnCell` falls back to the entrance, which is safe.
- `Alchemize`: no change needed, selling stays gold-only.

### Hand-offs

- **T3.D:** mob counts in `PoolRoom`, `StatueRoom`, `AquariumRoom`, `DistortionTrap` and `SummoningTrap` should use `Challenges.nMobsMultiplier()` (they're T3.D files in inventory (b)). `RegularLevel.createItems` (mimics) and `Level.create` (feelings) still test `Dungeon.depth > 1` for "not the first floor"; use `!Dungeon.isFirstLevel()`.
- **T3.F:** `SECOND_TRY` / `THUNDERSTRUCK` were part of the mod's `Level.postCreate()`; the matching spot is after `createItems()` in `Level.create`. `LevelPopulation.afterItems` skips boss and branch floors.
- **T4.2:** don't add a second resurrection hook. `MobResurrection` already holds the mod's `ascendingChance` / `maxAscension` (including `ASCENSION`'s 6 levels and `ForcedAscension`). Still yours: `ASCENSION` verification, the `ascended%d` name/description formatting and the "immortality" message.

### Gaps for Phase 5

- Quest branch floors built on `RegularLevel` also get `EXTERMINATION` marks and stacked mobs.
- `INFINITY_MOBS` with `ELITE_CHAMPIONS` counts existing champions once per spawned mob, so level generation is quadratic in mob count.
- Respawn, resurrection, stack splitting and the BLACKJACK/MIMICS play flow are not play-tested.

## T4.1 (badges, upgradable Amulet, rankings and bones)

- **Non-colliding difficulty badges (`Badges.java`, `utils/Difficulty.java`, `badges.png`, `misc.properties`):**
  - Kept upstream v4.0.3's `CHAMPION_1..3` (1/3/6 challenges, frames `111`/`126`/`127`) intact alongside its strings and tier chain.
  - Added `DIFFICULTY_1..7` (mapped to `Difficulty.HARD_2`..`LUNATIC_8`) and `AMULET_LEVEL_15` as `BadgeType.LOCAL` badges so they appear in both the global `BadgesGrid` and per-run `WndRanking.BadgesTab`.
  - `badges.png`: kept all upstream v4.0.3 badge art untouched and merged TCPD's 5 custom badge sprites (mod slots `115`–`119`: `DIFFICULTY_4..7` and `AMULET_LEVEL_15`) into upstream's empty row-14 slots `115`–`119`. `DIFFICULTY_1..3` reuse upstream's `CHAMPION_1..3` crown frames (`111`, `126`, `127`), which are the same 3 crowns TCPD used for its `CHAMPION_1..3`. `locked_badge.png` was untouched by the mod and stays upstream's.
  - `Badges.validateChampion(Modifiers)` validates both upstream `CHAMPION_1..3` (guarded by `Difficulty.calculateDifficulty(modifiers) > 0` so negative-difficulty cheese/debug runs don't cheese upstream champion badges) and TCPD's `DIFFICULTY_1..7` (using `unlock(badge)` for lower tiers so seeded runs respect v4.0.3's custom-seed rule).
  - `AMULET_LEVEL_15` sits at the top of `tierBadgeReplacements` after `ITEM_LEVEL_5` (`level() >= 15`) and has `{VICTORY, AMULET_LEVEL_15}` in `prerequisiteBadges` so it stays hidden before winning / hitting +15.
  - Resolved the `TODO(tcpd-port T4.1)` placeholders in `utils/Difficulty.java` and `ui/changelist/Cruel_Changes.java`.
- **Dropped `Badges.java` mod diffs:**
  - Commenting out `validateMageUnlock()` / `validateRogueUnlock()` / `validateHuntressUnlock()`: dropped (v4.0.3 still calls them and shows the unlock badges in `BadgesGrid`, even though all classes are unlocked by default per T3.B).
  - `validateBossSlain()` switching on `Dungeon.depth().chapter()`: unnecessary because T2.1 keeps `Dungeon.depth` as the vanilla depth (5/10/15/20), so upstream's switch already works with level packs.
- **Upgradable `Amulet`:**
  - Kept v4.0.3's ascent (`AscensionChallenge` action clearing, `desc_ascent`) and T2.6's debug `AC_DESCEND` action/defaultAction; dropped the mod's non-debug `defaultAction = AC_END` (upstream omits it so tapping the Amulet opens item info rather than immediately ending the run).
  - Set `levelKnown = true`, `isUpgradable()` (`difficulty >= HARD_2 && !isCheesed()`), `buffedLvl()`, and `upgrade()` calling `Badges.validateItemLevelAquired(this)`.
- **Rankings (`Rankings.java`, `RankingsScene.java`, `WndRanking.java`):**
  - `Rankings.Record` now stores `Modifiers` directly (bundled under `MODIFIERS`, no `fromLegacy` path per D4) in addition to `gameData`, and `scoreComparator` uses `Integer.compare` to avoid overflow and properly order negative-score runs (matching the intent of mod commits `a069753f9`/`a30f7576c`). `calculateScore()` was left untouched for T4.2.
  - Dropped the mod's `Dungeon.versions` list and `WndRanking` `"Game Versions"` button (v4.0.3 already records `Record.version` and `Record.date` and displays both at the top of `StatsTab`) and `String rec.depth` (depths stay `int` per T2.1).
  - `RankingsScene.Record` displays the challenge chalice icon (`Challenges.icon(mods)`) and numeric difficulty on challenged runs (using the empty slot on wins and shifting left of stairs on losses). `WndRanking.ChallengesTab` now wraps the difficulty line with `difficulty_mod` on cheesed runs, centers multi-line text, and scrolls long joke difficulty names (e.g. `ISEKAI_14`); `StatsTab` falls back to showing numeric difficulty when `gameData` fails to load.
- **Bones (`Bones.java` and `Hero.die` decision):**
  - Confirmed the mod's `Bones.java` diff is a full comment-out introduced in commit `eefd62310` ("Reworked level system") solely because `Marker` replaced `int depth`; prior to `eefd62310`, TCPD kept `Bones` active and only added `|| Dungeon.modifiers.isCheesed()` in `Bones.leave()`.
  - **Decision:** Keep upstream v4.0.3's Hero's Remains (`Bones.java`) active and keep `Bones.leave()` in `Hero.die` (`Hero.java` untouched) so v4.0.3's remains mechanic and `BOSS_SLAIN_REMAINS` / `HAPPY_END_REMAINS` badges work, and restore TCPD's pre-`eefd62310` anti-cheese guard in `Bones.leave()` and `Bones.get()` (`Dungeon.modifiers.isCheesed()` skips leaving or consuming remains, preventing item smuggling or `bones.dat` clobbering from debug/cheesed runs).

## T4.2 (Ascension decision D7 & score integration)

- **D7 (`Ascension` buff kept unrenamed):** Upstream uses `actors/buffs/AscensionChallenge` (amulet ascent) and `actors/hero/abilities/cleric/AscendedForm`; there is no class-name collision with TCPD's `actors/buffs/Ascension`, so the mod buff keeps its name (with Javadoc clarifying the distinction) and both systems coexist.
- **Score multiplier formula (`Difficulty.scoreMultiplier`):** In TCPD, `Rankings.score()` multiplied directly by `Difficulty.calculateDifficulty(modifiers)` (which returns `0.0` with no challenges and negative values when tier-5 negative modifiers outweigh positive challenges — TCPD masked `0.0` only because `Dungeon.init()` forced random challenges, which T1.2 dropped). Here `Difficulty.calculateDifficulty(modifiers)` stays unchanged for difficulty tiers (`Difficulty.align`), `ChallengesBar`, `Modifiers.randomize`, `Dynasty.maxDifficulty`, and Epic Dynasty `needIncrease` checks, while `Difficulty.scoreMultiplier(Modifiers)` computes `max(0.1f, 1f + difficulty)` rounded to 2 decimal places (`1.00x` for vanilla 0-challenge runs, linear `1 + difficulty` for positive difficulty, smoothly reduced below `1x` for net-negative difficulty and clamped at `MIN_SCORE_MULTIPLIER = 0.1f` so score is never zero or negative). `Rankings.calculateScore()`, `WndChallenges`, and `WndRanking.ChallengesTab` all use `Difficulty.scoreMultiplier()`, and `WndScoreBreakdown` displays the Challenge Multiplier whenever `Statistics.chalMultiplier != 1f` (showing both bonus and reduced multipliers while staying hidden on vanilla runs).
- **Mod bug fixes & v4.0.3 adaptations while porting:**
  - `MobChallengeHooks.tryAscend` checks `maxAscension(mob) <= 0` and `currentLevel >= maxAsc` before calling `mob.canAscend()` or attaching `Ascension` — fixing the mod bug where every dying mob (even in vanilla runs) got a `level = 0` `Ascension` buff with a red aura, and avoiding unnecessary RNG consumption in `Ghoul.canAscend()`.
  - `Ascension.modifyProperties` uses v4.0.3's `Char.Property.BLOB_IMMUNE` at level 4+ (matching the mod and covering mod blobs without allocating `new BlobImmunity()` on every `immunities()` call), and clamps level-6 barrier shield to `Math.max(1, target.HT / 32)`.
  - `MobChallengeHooks.tryAscend` uses `PixelScene.shake(...)`, null-guards `mob.sprite`/`Dungeon.level`, applies `ForcedAscension` immediately on reaching level 5 (matching the level-5 description even before `Ascension.act()` ticks), and `canAscend` excludes Duelist's `Feint.AfterImage`.
  - `MobChallengeHooks.formatName` / `buildInfo` clamp `Ascension.level` to `1..6` and apply `ascendedN_desc` in `buildInfo` so subclass `description()` overrides and `AGNOSIA` both display ascension info without duplicating it.
  - `Challenges.ascendingChance` uses `Dungeon.scalingDepth()`, null-guards `Dungeon.hero`, and guards `35 - o - _m <= 0` against divide-by-zero; trailing comma typo in `actors.mobs.mob.ascended3_desc` fixed to a period.
- **Hand-off to T3.E:** Both `ASCENSION` (max 6) and `REBIRTH` (max 1) resurrection triggers are now wired in `Challenges.maxAscension`/`ascendingChance` and `MobChallengeHooks.onBeforeMobDie` → `tryAscend` (and `ChampionEnemy.Restoring` forced ascension also works). T3.E only needs `RESURRECTION` (`Level.respawnCooldown()`) and can tick `REBIRTH` without adding duplicate resurrection hooks in `Mob.java`.

## Wave B integration (T3.D + T3.E + T4.1 + T4.2 merge)

- **Resurrection implemented twice:** T3.E (`MobResurrection.tryResurrect`, called from `Mob.die`) and T4.2 (`MobChallengeHooks.tryAscend`, called from `onBeforeMobDie`) both ported REBIRTH/ASCENSION, so a dying mob would roll twice. Kept T3.E's entry point (it also excludes NPCs, Mirror Wraiths and allies). Removed `tryAscend`. `MobResurrection.maxLevel/chance` now delegate to T4.2's `Challenges.maxAscension/ascendingChance`, which add the zero-denominator and null-hero guards. Also carried over T4.2's fixes: no level-0 `Ascension` buff on corpses that stay dead, `ForcedAscension` at level 5, and the "immortality" log at level 6.
- `RegularLevel.fallCell`: T3.D and T3.E each added a full-floor fallback. Kept T3.D's (one pass over the mobs instead of `findMob` per cell).
- `WndRanking` difficulty line: T4.1's layout with T4.2's `Difficulty.scoreMultiplier`.
- Still open (→ T3.F): HORDE does not scale `PoolRoom`, `StatueRoom` and `AquariumRoom` mob counts; T3.E's suggestion to replace `depth > 1` checks in `createItems`/`Level.create` with `!Dungeon.isFirstLevel()`; T3.D noted the mod's removal of bones on the last shop and boss levels was not ported.

## T3.F (leftover challenge sweep)

- **`Bones` removal on `LastShopLevel` and boss levels dropped:** inspecting `tcpd/master` history shows all `Bones.get()` calls in `LastShopLevel`, `SewerBossLevel`, `PrisonBossLevel`, `CavesBossLevel`, `CityBossLevel`, and `HallsBossLevel` were commented out in commit `eefd62310` ("Reworked level system") alongside `Bones.java` and `Hero.die()` purely because `Marker` replaced `int depth`, not as an intentional gameplay exclusion. Since T4.1 kept upstream v4.0.3's Hero's Remains active (with the `Dungeon.modifiers.isCheesed()` anti-cheese guard), boss and last-shop remains are kept as upstream's.
- **`HORDE` scaling in `PoolRoom`, `StatueRoom`, `AquariumRoom` already present:** verified that T3.D (`d0e06cf04`) already wired `TcpdLevelGen.roomMobs()` (which uses `Challenges.nMobsMultiplier()`) and `TcpdLevelGen.addRoomMobs()` (with `NoReward` caps) into all three rooms, matching `SummoningTrap` and `DistortionTrap`. The Wave B integration note came from T3.E's earlier parallel hand-off.
- **`CHAOS_WIZARD` on upstream-new heroes (decided 2026-12-12: keep as is, same as the mod's Mage losing Battlemage):** implemented the mod's default behaviour uniformly for all 6 heroes without inventing extra mechanics:
  - **Duelist:** starting `Rapier` (`hero.belongings.weapon`) is removed and replaced with a random identified cursed wand, and the starting `ThrowingSpike`s (`MissileWeapon` → `KindOfWeapon`) are converted into a second random identified cursed wand on `Item.collect()`; both stale quickslots are cleared. Because all weapons (`KindOfWeapon`) are blocked/converted, Duelist cannot use weapon abilities at all under `CHAOS_WIZARD`.
  - **Cleric:** starting `Cudgel` (`hero.belongings.weapon`) is removed and replaced with a random identified cursed wand, while the `HolyTome` (`Artifact`, not a `KindOfWeapon`) is kept and remains in quickslot 0 (parallel to Rogue keeping `CloakOfShadows` and Warrior keeping `BrokenSeal`).
- **v4.0.3 adaptations & mod bug fixes:**
  - **`Ballistica` / `PreciseBallistica` (`ARCHERY_SCHOOL`, `SNIPER_TRAINING`):** fixed the mod's double `build()` invocation when `Ballistica` delegated to `PreciseBallistica`; preserved v4.0.3's `Actor.findChar(cell) == null` guard so characters inside walls remain hittable; added map-bounds/adjacency guards in `calc()` and `SNIPER_TRAINING`'s 4-neighbour loop; handled `from == to`; restored `dist` alongside `oldPath` when the `err` sweep misses.
  - **`CHAOS_WIZARD`:** added `ScrollOfRemoveCurse.uncursable()` / `uncurse()` wand guards plus `Wand.Charger.act()` / `zapper` / `random()` checks so wands cannot be uncursed even at full charges or via `WellOfHealth` / `ScrollOfUpgrade`; `Wand.Charger.recharge()` adds `partialCharge += 1f` so `updateQuickslot()` runs cleanly; `MagesStaff.onDetach()` is called when removing the starting staff; `initHuntress()` skips `CURSE_ENCHANT` bow activation when the bow was converted; `collectChaosWizardReplacement()` drops the replacement wand at `hero.pos` if the backpack and holster are both full.
  - **`THUNDERSTRUCK`:** `PotionOfShielding` grants v4.0.3 `Invulnerability` (3f, replacing `AnkhInvulnerability`, D5) inside the non-`PHARMACOPHOBIA` branch (D6); `LevelPopulation.applyThunderstruck()` runs on all floors including bosses/branches and updates both `Terrain.SECRET_TRAP` → `Terrain.TRAP` and T3.D overlay traps (`TrapTerrain.refresh(level, trap)`).
  - **`SECOND_TRY`:** `LevelPopulation.applySecondTry()` also unlocks v4.0.3 `Terrain.CRYSTAL_DOOR` → `Terrain.DOOR`, unlocks surviving `LOCKED_CHEST`/`CRYSTAL_CHEST` heaps (such as `TrinketCatalyst` or unique items) to `CHEST` after keys are stripped, preserves `DARKNESS` torches (which v4.0.3 drops in `RegularLevel.createItems()` rather than `addItemToSpawn`), and drains wells by converting `Terrain.WELL` → `EMPTY_WELL` and removing `WellWater` from `level.blobs` instead of calling `Blob.fullyClear()` (which NPEs when `Dungeon.level == null` on floor 1).
  - **`GRINDING` / `GRINDING_2` / `SLIDING`:** verified `GRINDING` was already complete across `Challenges.nLootMultiplier()`, `RegularLevel.initRooms()`, and `TcpdLevelGen.addExtraSupplies()`; `GRINDING_2` remains a `@Deprecated` no-op disabled in `WndChallenges` and skipped by `Modifiers`; added an adjacency guard in `TcpdHero.slide()` to prevent horizontal row-wrap on unwalled edges.
  - **First-floor checks:** updated `Level.create()` (feelings), `SewerLevel.playLevelMusic()` (finale music), and `AscensionChallenge.saySwitch()` ("almost" message) to use `Dungeon.isFirstLevel()`. `RegularLevel.createItems()` mimic checks were already updated by T3.D.

## T5.2a: quest branches (the mod has none)

- **LEGION seal:** never blocks a `BRANCH_ENTRANCE` / `BRANCH_EXIT` transition. The mod sealed every transition, but it had no quest floors. `TcpdHero.transitionSealed()` is only asked from `Hero.actTransition()`, before `Level.activateTransition()`, so a blocked transition never runs the quest side effects (vault entry, `Blacksmith.Quest.start()` / `complete()`).
- **LEGION waves:** none in the Imp's vault (`VaultLevel`); the wave timers are frozen there. The blacksmith mine keeps them.
- **Vault `Hero.live()`:** the vault goes through `TcpdHero.vaultLive()`, which keeps `Legion`, `GrowingRage` and `Arrowhead`. Debuffs (including `Intoxication` and `Bleeding`) are still cleared, as upstream intends for the vault.
- **Ankh revival:** unchanged from the mod (unblessed revival resets `Legion`, `GrowingRage` and `ARROWHEAD` stacks), except that `THUNDERSTRUCK` stacks now survive it. In the mod, revival removed them for the rest of the run, which switched the challenge off.
- **COUNTDOWN:** paused on quest branches; the time left is the same when the hero comes back, and no damage is taken there even if it had run out. Entering a branch grants no extra time. `ON_A_BEAT`'s per-turn timer applies there as on any floor.

## T5.2d (challenges vs the Cleric)

The mod never saw the Cleric, so these are new rules, not ports.

### Choices made
- **`LIMITED_UPGRADES`:** the Holy Tome stops at +3 (6 charges). Recall Inscription never costs more than 6 (user decision 2). Trinity's mind and spirit forms emulate items at +3 at most.
- **`LOBOTOMY`:** Recall Inscription costs a flat 3 for a scroll and 4 for an exotic scroll, so the cost does not reveal which scroll was read. This makes transmutation, metamorphosis and enchantment cheaper to recall.
- **`LINEAR`:** Flash needs a visited cell, the same rule as Ethereal Chains.
- **`CHAOS_WIZARD`:** Trinity's mind form wands are cursed and fire curse effects. Thrown weapons, darts and the Ring of Force are not offered.
- **`SCORCHED_EARTH` / `TOUCH_THE_GRASS`:** Brimstone granted by body form ends the form and explodes the worn armor, like inscribed Brimstone.

### Skipped
- **Body form under `CURSE_ENCHANT` (part of T5.1a F-07):** no bypass exists. Every enchant and inscribe call forces a curse, so only curses can be discovered and offered. The stronger weapon curses stay out of body form's list: unarmed attacks proc the effect on a throwaway weapon, and some of them (e.g. `Reborn`, `Universal`, `Legendary`) assume a real equipped weapon.

## T5.2b (small crash guards)

- **CHAOS_WIZARD and the blacksmith `Pickaxe`:** the pickaxe is exempt from the weapon block (mining only needs it in the backpack), but it cannot be equipped or used for its weapon ability under CHAOS_WIZARD, and Scroll of Transmutation refuses it (every other weapon is blocked, so `changeWeapon()` would loop).
- **`ElementalStrike` with a mod challenged curse:** uses the generic unenchanted cone and a "cursed" description; no per-curse effects were invented.

## T5.2c (CURSE_ENCHANT weapon curses vs upstream-new attack paths)

- **`Possessed` vs manual weapon abilities & `Smite` (a-F22, Option A):** kept `Possessed.proc()` zeroing manual Duelist weapon abilities and Paladin `Smite` and imposing the 5-turn weapon `Delay`, matching original `tcpd/master` intent (where manual Gladiator `Combo` and `SpiritBow` shots were also zeroed and delayed). Updated `Possessed.heroAct()` to also wake targets and trigger autonomous attacks for Champion's `secondWep` (sharing `Delay`/`Ready` so instant weapon swapping cannot bypass the 5-turn ban) and guarded `getPossessed()` for Cleric `BodyForm`.
- **`BetterWayward` vs Sniper's damage-augmented `sniperSpecial` (a-F04):** preserved `tcpd/master` behaviour where `SpiritBow.SpiritArrow` with `sniperSpecial && augment == DAMAGE` keeps its guaranteed hit, while restoring `Hero.attackSkill() == 0` for all other `BetterWayward` attacks (fixing upstream v3.2's `Math.max(1, ...)` clamp, Duelist weapon abilities, `Flail` spin, `Crossbow` charged shot and darts, Cleric `Smite`, `ElementalStrike`, `BrawlersStance`, Empowered `Flurry`, and `BodyForm`).

## T5.2f (challenges vs upstream-new mobs and bosses, AGNOSIA bestiary)

### Choices made
- **`ROOM_LOCK` on quest floors:** no new arena while a boss is the one engaging, or while a boss health bar is up (Crystal Spire, Gnoll Geomancer, vault Elemental). This also covers the sappers and guardians of those fights. A seal placed just before still runs out after its 5 turns.
- **`SHARED_PAIN`:** phantom piranhas take their share without halving it or teleporting. Feint's after image takes no share.
- **`MIRROR_OF_RAGE`:** cleansing a tormented spirit spawns no Mirror Wraith.
- **`AGNOSIA` bestiary (user decision 3):** nothing in the regional, boss, universal, rare or quest tabs is recorded, plus Bees. Allies, other NPCs, traps and plants are recorded as usual. This includes the magic sentry and vault hazards.
- **`AGNOSIA` bestiary titles:** entries from earlier runs show their real name, matching their real sprite and description (one-line hook in `WndJournal`).
- **`AGNOSIA` gnoll exile:** its two sighting messages are not logged.

### Left as is
- **`TUMBLER` vs `GnollSapper` (T5.1b F-15):** false positive. `GnollSapper.die()` calls `losePartner()` after `super.die()` returns, so a tumbled sapper stops shielding its partner.
- **`TUMBLER` on the vault floor (T5.1b F-15):** false positive. Random teleports only pick standard rooms other than the entrance, never the final room or the inner token area.
- **`SHARED_PAIN` vs `GnollExile` (T5.1b F-23):** false positive. The exile is not `NEUTRAL`, and shared damage only aggroes it if the hero is already in its view, like any other damage.
- **`BIOCHIP` vs hidden mimics (T5.1b F-30):** inspecting one still shows its stats, as with mimics in the mod.

## T5.2h (hero kits, talents, NO_PERKS, potions)

The mod never saw these talents, abilities or exotic items, so these are new rules, not ports.

- **`NO_PERKS`:** Potion of Divine Inspiration and Scroll of Metamorphosis stay in loot. Using one identifies it, shows a message, takes no turn and keeps the item (user decision 4). Trinity is not offered, neither in the list nor by the random choice, because its three forms only come from talents. Level-ups no longer announce a talent point. The Cleric's talent spells stay locked (T3.B).
- **`THOUGHTLESS`:** Scroll of Metamorphosis is used on pickup and cannot be backed out of without the warning, like Transmutation (a-F25). Only the English challenge description lists it.
- **`INTOXICATION`:** Potions of Mastery and Divine Inspiration intoxicate at exotic strength when used. Cancelling an unidentified Potion of Mastery wastes it without intoxicating, the same as Dragon's Breath.
- **`CURSED` / `CURSE_ENCHANT`:** the armor and gloves from `UNENCUMBERED_SPIRIT` +3 are cursed like found gear. The starting weapon, armor and Spirit Bow are now curse enchanted once, not twice (`Challenges.applyCurseEnchantStart` is the only place).
- **`CHAOS_WIZARD`:** the Duelist no longer keeps the weapon charger of the removed Rapier.
- **`UNTIERED`:** `TWIN_UPGRADES` and `UNENCUMBERED_SPIRIT` use `strTier()` (the original tier, as the STR requirement does). Before, `TWIN_UPGRADES` did nothing at +1 and +2, and `UNENCUMBERED_SPIRIT` gave its full bonus for any weapon. `TWIN_UPGRADES` still copies the other weapon's whole level, including its tier bonus.
- **`MIRROR_OF_RAGE`:** a Mirror Wraith gives the Monk half energy, like a wraith.
- **`ANALGESIA`:** numbers from the hero's strength or level show as `??` for Flurry, Dragon Kick, Smite and the Ring of Force (`messages/HiddenStats`). The Monk energy cap and weapon charge cap still grow with level and are still shown.

## T5.2i (trinkets, HEADSTART, MUTAGEN/EVOLUTION, traps)

- **`MUTAGEN` / `EVOLUTION` vs `ArmoredStatue` and `CrystalMimic` (b-F20, skipped):** both variants already existed in v1.1.2 (1/10 base chance, half `RatSkull` effectiveness), and `tcpd/master` intentionally did not hook `Statue.random()` or `VaultRoom` (`CrystalVaultRoom`). Forcing `CrystalMimic` at 100% under `EVOLUTION` would let the player claim both crystal vault prizes on every room (a loot buff rather than a challenge), and forcing `ArmoredStatue` would guarantee bonus enchanted armor in every `StatueRoom`. Kept upstream's behaviour for both.
- **`MUTAGEN` / `EVOLUTION` vs `PhantomPiranha` and `TormentedSpirit` (b-F20, wired without drop suppression):** both are upstream-new rare variants (`Piranha.random()` at `1/50`, `Wraith.spawnAt()` at `1/100`) and now use `MobSpawner.rareAltChance(...)` (`1/4` and `1/8` under `MUTAGEN` × `RatSkull`, `100%` under `EVOLUTION`). Their bonus drops (`PhantomMeat` and `TormentedSpirit.cleanse()`) are left unsuppressed: `Piranha` does not respawn, `CorpseDust`/`SpectralNecromancer`/`DriedRose`/`SpiritForm`/corruption pass explicit wraith classes (so `TormentedSpirit` only rolls on finite tomb/remains heaps and `DistortionTrap`), and cleansing consumes a `ScrollOfRemoveCurse` per spirit.
- **`HEADSTART` early drops and `LaboratoryRoom` (b-F12):** delegated `Dungeon.intStoneNeeded()`, `trinketCataNeeded()`, and `labRoomNeeded()` to `LevelPack` (matching `posNeeded`/`souNeeded`/`asNeeded`). Early drops now trigger on floors 1–3 of the pack's starting chapter (Prison floors 6–8 under `HEADSTART`, including combined with `WARM_WELCOME`), and `labRoomNeeded()` subtracts skipped chapters from the expected lab count so Prison gets 1 lab instead of carrying over Sewers' skipped lab. No change needed in `StoneOfIntuition.java`.
- **`REPEATER` vs `GnollRockfallTrap` (b-F22):** in addition to exempting `scripted` traps in `Trap.trigger()`, `GnollRockfallTrap` explicitly sets `disarmedByActivation = true` because `Trap` initializes `disarmedByActivation = !Challenges.REPEATER.enabled()`.
- **`INDIFFERENT_DESIGN` vs decorative vents (b-F29):** exempted `VaultLevel.VaultFlameTrap` and `ToxicGasRoom.ToxicVent` specifically via `Trap.isDecorative()` rather than `!active && !canBeHidden`, so real `canBeHidden = false` traps (`WornDartTrap`, `PoisonDartTrap`, `RockfallTrap`, `DisintegrationTrap`, `GrimTrap`) stay disguised after being disarmed.

## T5.2g (journal, UI and info leaks)

- **`LOBOTOMY` × `StoneOfIntuition` (c-F8, option a):** potions and scrolls (including exotics) are not selectable under `LOBOTOMY`; rings remain selectable.
- **`LOBOTOMY` × custom notes and `Catalog` (c-F2, c-F3):** centralized `Catalog.isLobotomyHidden(Class<?>)` covers regular/exotic `Potion`s, regular/exotic `Scroll`s, and `Plant.Seed`s, while excluding `Brew` and `Elixir` (which are always known and never disguised by `LOBOTOMY`). Both `Catalog.countUses()` and `Catalog.setSeen()` return early under `LOBOTOMY` (the latter also prevents first-time seed pickups from leaking into `Catalog.SEEDS`).
- **`MOONSHINE_WANDS` × `Catalog.WANDS` and Cleric `Trinity.MindForm` (c-F6, a-F27):** excluded `BasisWand` from `Catalog.WANDS` so 100% Researcher badge completion never requires enabling `MOONSHINE_WANDS`. `TriWand` subclasses stay excluded from both `Catalog.WANDS` and `Trinity.MindForm` as well (consistent with T5.2d keeping challenged curses out of `BodyForm`, avoiding per-instance balance/augment state and `FluidTriWand`'s regrowth-style charge-limit mismatch, while all 13 vanilla wands remain discoverable under `MOONSHINE_WANDS`).
- **`LINEAR` × `StoneOfBlink` & `WarpBeacon`:** `StoneOfBlink` could previously land on unvisited cells (e.g. down dark corridors or across large rooms) and `WarpBeacon` with `REMOTE_BEACON` could place a beacon on mapped-but-unvisited cells; both now require `Dungeon.level.visited[cell]` under `LINEAR`, matching `EtherealChains` and Cleric `Flash`.
- **Left as is (by prior decision):** c-F13 (`ActionIndicator` buff numbers under `ANALGESIA`) and c-F15 (journal landmarks under `AGNOSIA`).

## T5.2e (quest/vault loot vs item-blocking challenges & vault mob-spawning exemption)

- **Vault exemption from mob-spawning challenges (user decision 1, b-F16):** `VaultLevel` already overrides `createMobs()` (empty), `createMob()` (own rotation, no `INVASION`), `addRespawner()` (`null`, no `REPOPULATION`/`FRACTAL_HIVE`/`STACKING_SPAWN`/`RESURRECTION`/`EXHIBITIONISM`), and `rollForChampion()` (no-op), and T5.2a exempted `VaultLevel` from `LEGION`. Added `VaultLevel.mobLimit() -> 0`, exempted `VaultLevel` in `MobResurrection.maxLevel()` (stopping `REBIRTH`/`ASCENSION` resurrections in the vault), and added `VaultLevel` guards in `LevelPopulation.markExterminators()` and `TcpdLevelGen.roomMobs()`. `MiningLevel` keeps all mob-spawning challenges, and `MiningLevel.respawnCooldown()` now honours `RESURRECTION` (returning `1`).
- **`CURSED` / `CURSE_MAGNET` inside Imp's Vault (b-F17, Option A):** temporary vault equipment (`VaultLevel.createEquipment()`) is no longer cursed by `CURSED` so players can progress from T0 to T3 gear without Scrolls of Remove Curse (which the vault lacks and `THOUGHTLESS` would auto-use) or filling the bagless backpack under `CURSE_MAGNET`. `CURSE_ENCHANT` glyphs/enchants and `CHAOS_WIZARD` cursed wands still apply inside the vault. Final vault pedestal rewards (`Imp.Quest.rewardOptions`) remain cursed, and any `EquipableItem` or `Wand` carried out of the vault via `EscapeCrystal.leaveVault()` is cursed on exit under `CURSED` (consumables are left uncursed).
- **Blocked items under `CHAOS_WIZARD`, `CURSE_ENCHANT`, `FAMINE`, and `MOONSHINE_WANDS` (b-F18, b-F19):**
  - `VaultLevel`: skips the floor `Dart` and replaces the 3 weapon slots per tier with an extra stronger wand (`+0` at T0, `tier+1` at T1–T3) under `CHAOS_WIZARD`; uses `Category.TRI_WAND` under `MOONSHINE_WANDS` (with a retry cap on `generatedClasses` so the 3 TriWand classes never infinite-loop across 4 tiers); preserves cursed wands under `CHAOS_WIZARD` even without `CURSED`.
  - `Imp.Quest`: rerolls blocked artifacts (`HornOfPlenty` under `FAMINE`) and rings (`RingOfForce` under `CURSE_ENCHANT`/`CHAOS_WIZARD`), uses `Category.TRI_WAND` under `MOONSHINE_WANDS`, replaces the 2 final pedestal weapons with 2 wands under `CHAOS_WIZARD`, and preserves cursed wands under `CHAOS_WIZARD`.
  - `VaultMirror`: grants a `+3` cursed combat wand (`TRI_WAND` under `MOONSHINE_WANDS`, otherwise non-utility `WAND`) for Mage, Huntress, and Duelist under `CHAOS_WIZARD` instead of a weapon that would convert to a `+0` wand on pickup; Warrior's `BrokenSeal` gets `Armor.Glyph.randomCurse()` under `CURSE_ENCHANT` (b-F08).
  - `CrystalChoiceRoom`, `BlacksmithRoom`, `SentryRoom`: reroll blocked chest/pedestal items; under `CHAOS_WIZARD`, `BlacksmithRoom` and `SentryRoom` fall back to `Armor`.
- **`SacrificeRoom` under `CURSED` (b-F21):** instead of making the `+1` upgrade unconditional (100%), preserved vanilla's `Random.Float() >= 0.3f * ParchmentScrap.curseChanceMultiplier()` uncursed-roll chance inside a pushed generator when `CURSED` pre-cursed the weapon, restoring vanilla odds without altering levelgen RNG. (`CryptRoom` was left untouched as out of scope and already seen by the mod.)
- **`SECOND_TRY` × `SacrificeRoom` (b-F09):** `LevelPopulation.applySecondTry()` removes `SacrificialFire` blobs alongside `WellWater` (`EbonyMimic` part of b-F09 is out of scope).

## T6.2 (headless generation test)

- **`SLIDING` froze level generation (fixed):** `RegularPainter.setWater()` multiplied the water fill by 1.5, so a water-feeling floor (fill 0.85–0.90) asked `Patch.generate` for over 100% water and it looped forever. The boosted fill is now capped at 0.9 (the highest vanilla value); normal floors still get 0.30 → 0.45.
- **Test harness notes:** `Game.instance` is a bare `ShatteredPixelDungeon` allocated without its constructor (no scene), so code that checks `ShatteredPixelDungeon.scene()` during generation (e.g. `HolderMimic.spawnAt` under `MIMICS`) works. The connectivity check treats doors, secret cells, barricades and cells with traps as walkable: visible traps (vanilla trap terrain and TCPD overlay traps on grass/water) are deliberately not in `level.passable`. Boss floors are skipped (their exits open during the fight). Not covered: mobs, items and actors are not simulated, so challenges acting at run time (on level switch, per turn) still need T6.1.

## Post-T6.2 player report (GRINDING with level size modifiers)

- **`GRINDING` + `BIG_LEVELS`/`BIGGER_LEVELS`/`HUGE_LEVELS` froze or crashed floor 2 (fixed):** the three size modifiers give 12× rooms, and `GRINDING` multiplies special rooms and loot by the same 12. Huge floors often fail to build, so `RegularLevel.build()` shrinks standard rooms down to 4, but the ~36 special rooms stayed and could never all be branched off, so generation looped forever. When a shrunk floor did build, 12× loot ran out of free cells and `randomDropCell()` returned -1 (`ArrayIndexOutOfBoundsException` in `createItems`). Now both the extra special rooms and the extra loot scale with the share of planned standard rooms a floor kept, and the item loop skips an item when no cell is free. Unshrunk floors generate as before. `LevelGenTest` has this set as the `grindHuge` configuration.

## Trap Damage setting: None covers lingering effects (2.1.0-port.3)

- **`None` now stops all trap damage to the hero**, not only direct hits. Fire, toxic and corrosive gas, electricity, poison, bleeding, ooze, knockback into walls, pitfall landings and cursed wand trap effects are included. `Normal` and `Reduced` are unchanged (`Reduced` still only halves direct hits).
- **How:** `Trap.activateAsTrap()` marks everything a trap causes (`TrapDamage.runAsAftermath`). Blobs remember per cell whether a trap filled them (`Blob.trapMade`, saved), so gas or fire from potions and mobs on the same floor still hurts; where they mix, the larger share decides. Damaging debuffs from traps aren't applied to the hero at all, so burning from a trap doesn't burn scrolls either.
- **Also counted as traps:** toxic gas room vents, vault flame vents, Tengu's dart traps and traps released with Reclaim Trap. Items that only borrow a trap's effect (cursed wands, Aqua Brew) are not.
- **Unchanged:** paralysis, cripple, blindness, chill and other harmless debuffs, summoned mobs, and all damage to mobs.
- **Old saves:** gas and fire already on a floor before updating isn't marked, so it still hurts.
