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
