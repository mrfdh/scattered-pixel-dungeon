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
- **`Cruel_Changes.java` placeholder icons & deleted Rook strings:** upstream v4 changelog tabs (`v4.X`–`v0.5-` + `Pixel_Dungeon_Changes`) remain intact; added `TCPD` tab at index 0 with a Scattered Pixel Dungeon v4.0.3 port entry plus the full credited TCPD mod history. Replaced deleted `Challenges` `rook`/`rook_desc` keys with literal text, and used temporary fallback icons with `TODO(tcpd-port T2.2/T2.3/T3.B/T4.1)` for mod sprites/buff icons/badges owned by parallel or later tasks.
- **`ui.changesbutton.*` strings in `ui.properties`:** dropped with the standalone `ui/ChangesButton.java` (v4's `TitleScene.ChangesButton` uses `scenes.titlescene$changesbutton.*`).

