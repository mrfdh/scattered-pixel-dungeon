# AGENTS.md

How to work on this repo and pick the project up again later.

## What this is

**Scattered Pixel Dungeon**: a port of the *Too Cruel Pixel Dungeon* mod (TCPD 1.1.0-dev4, ~100 challenges and modifiers) onto **Shattered Pixel Dungeon v4.0.3**. Package `io.mrfdh.scatteredpixeldungeon`; debug builds get the `.indev` suffix and install beside release builds.

- `master`: untouched upstream SPD v4.0.3.
- `tcpd/port-v4`: the port. All work happens here.
- `../TooCruelPixelDungeon`: the original mod, the reference for intended behaviour (also reachable as the `tcpd` remote: `git show tcpd/master:<path>`).

## Where things stand

Read `docs/tcpd-port/PLAN.md` (status line at the top, then §4 phases) before starting anything. Phases 0–5 are done; Phase 6 (QA) is in progress. T6.1, the manual smoke test, is paused; resume from `docs/tcpd-port/qa/T6.1-smoke.md`.

## Directory

| Path | What |
|---|---|
| `core/` | All game code and assets (shared by every platform). Almost every change goes here. |
| `core/src/test/` | JUnit tests, run headless (no window). |
| `SPD-classes/` | Engine layer (`com.watabou.*`: rendering, input, `Bundle` saves, `Random`, `GameSettings`). |
| `desktop/`, `android/`, `ios/` | Platform launchers and packaging only. |
| `services/` | Update/news services (upstream feeds are disabled). |
| `docs/tcpd-port/` | Port documentation, see below. |
| `build.gradle` | App version (`appVersionName`, `appVersionCode`) and SDK levels. |

## Core files

Under `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/`:

- `Challenges.java`: enum of every challenge and modifier (id, tier, difficulty, requirements) plus the static multipliers (`nRoomsMult`, `nLootMultiplier`, `nMobsMultiplier`, ...). Start here for anything challenge related.
- `Modifiers.java`: the enabled set for a run (`boolean[]`, saved as a base-36 string).
- `Dungeon.java`: run state, level creation (`newLevel`), save/load.
- `levels/RegularLevel.java`, `levels/Level.java`: level generation (build, paint, mobs, items). `levels/TcpdLevelGen.java` holds the size/room-count challenge helpers.
- `levels/levelpacks/`: floor order and chapters (replaces upstream's depth math).
- `actors/hero/Hero.java`, `actors/hero/TcpdHero.java`: hero; mod logic lives in `TcpdHero`.
- `actors/mobs/MobChallengeHooks.java`: mob-side challenge hooks.
- `windows/WndChallenges.java`, `ui/ChallengesBar.java`: challenge selection UI.
- `debug/`: Potion/Scroll of Debug (only with the DEBUG challenge, debug builds).
- Strings: `core/src/main/assets/messages/*/*.properties` (English only; other locales fall back).

## docs/tcpd-port/

- `PLAN.md`: plan, decisions (D1–D10), conventions, task status.
- `inventory.md`: per-challenge tracking; the source of truth for what is ported.
- `dropped.md`: everything dropped, changed or fixed differently from TCPD, by task. Record new fixes here.
- `audit/`: Phase 5 audit and user decisions. `qa/`: smoke test doc and GUI helper scripts (`xdotool` based).

## Build, run, test

```sh
./gradlew :core:compileJava :desktop:compileJava   # must pass before every commit
./gradlew desktop:debug                            # run the game on desktop
./gradlew :core:test                               # all tests, ~2 min
./gradlew :core:test --tests '*LevelGenTest*' -Dlevelgen.ids=81,13,37,38 -Dlevelgen.seeds=20
./gradlew android:assembleDebug                    # or assembleRelease
```

`LevelGenTest` generates every floor for many challenge sets and seeds and fails on crashes, hangs, broken saves or an unreachable exit. Its options are in the file header (`levelgen.only`, `.ids`, `.seed`, `.hero`, `.seeds`, `.hangSeconds`, `.dump`). Reproduce generation bug reports with it first: it is much faster than playing.

Release signing reads `keystore.properties` at the repo root or `SPD_KEYSTORE_*` env vars (see `android/build.gradle`). Never commit the keystore or that file.

CI: `.github/workflows/android.yml` builds the debug and release APKs (all four ABIs in one APK) on pushes to `tcpd/port-v4`; the signing secrets it reads are listed at the top of that file. `release.yml` runs the same build when a version tag is pushed and publishes a GitHub Release. The tag must be `v` + `appVersionName`, e.g. `v2.1.0-port.3`.

## Conventions

- Mark mod changes in upstream files with a `//Mod:` comment. In hotspot files (`Hero`, `Mob`, `Char`, `Level`, `RegularLevel`, `GameScene`, `Dungeon`, `Item`, `Weapon`) add only short hooks and put the logic in mod-owned files.
- Commit messages start with `[tcpd-port]` (or `[tcpd-port T<task>]`). Commit locally; the user pushes.
- Bump `appVersionName` (and `appVersionCode`, needed for Android upgrades) for player-facing releases.
- GUI automation (xdotool, screenshots) only while the user watches; say what you will do first.
- Never `pkill -f`/`pgrep -f` a pattern that also appears in your own command line: it matches and kills the calling shell.
