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
  - Level-pack `Marker` navigation in `DEPTH`/`DebugTools.changeDepth` deferred to T2.1 (`TODO(tcpd-port T2.1)`); champion title spawning in `SPAWN` deferred to T2.2 (`TODO(tcpd-port T2.2)`).
- **`Amulet.AC_DESCEND`:** Retargeted from v1.1.2 `InterlevelScene.Mode.DESCEND` (which NPEs without `curTransition` in v4.0.3) to `DebugTools.descend()` using `InterlevelScene.Mode.RETURN` (debug builds only), and added the missing `items.amulet.ac_descend=DESCEND` English string. The mod's `Amulet` upgradability / `AMULET_LEVEL_15` changes belong to T4.1 and are not touched here.
- **`TriWand` debug actions:** Referenced in the `DEBUG` row of `inventory.md`, but `TriWand` is owned by T2.4; T2.4 can check `Challenges.DEBUG.enabled()` directly.
