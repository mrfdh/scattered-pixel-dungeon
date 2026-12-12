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
