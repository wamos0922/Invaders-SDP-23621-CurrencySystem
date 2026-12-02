# Static analysis report (GOG-68)

**Owner:** Akif (tester and main PR reviewer) · **Date:** 2 Dec 2026 · **Status:** fixes and results ready to merge

## 1. What we ran

| | |
|---|---|
| Tool | SpotBugs 4.8.6 (text UI), default effort, report level `-low` |
| Analysed | all `src/` Java files (178 files), compiled with `javac -g` on Java 21. `tests/` and `res/` are not analysed. |
| Before | commit `31ddc029ac711118fef8bd96f09f93873186d0d0` (`main` on 2 Dec 2026; later `main` commits up to `0ef14c8` have identical `src/`). The IntelliJ metrics were run on the author's local `main`; confirm its hash with `git log -1` and write it here: `0ef14c8`. |
| After | the same commit plus the changes in this PR |
| Raw results | [`spotbugs-before-2026-12-02.xml`](static-analysis/spotbugs-before-2026-12-02.xml) and [`spotbugs-after-2026-12-02.xml`](static-analysis/spotbugs-after-2026-12-02.xml) |

Command (identical for before and after):

```
javac -g -d classes @srcs.txt
spotbugs -textui -effort:default -low -xml:withMessages -output <before|after>.xml classes
```

An earlier teammate draft of this baseline (commit `764e47b`, 242 findings) was re-run and matched exactly. It was not used as the "before" because `main` had moved on by 13 commits.

## 2. Result

| | Before | After | Change |
|---|---|---|---|
| **Total findings** | **248** | **233** | **-15** |
| High priority | 25 | 20 | -5 |
| Medium priority | 97 | 87 | -10 |
| Low priority | 126 | 126 | +0 |

| Category | Before | After | Change |
|---|---|---|---|
| STYLE | 85 | 84 | -1 |
| BAD_PRACTICE | 41 | 40 | -1 |
| MALICIOUS_CODE | 40 | 40 | +0 |
| I18N | 37 | 36 | -1 |
| MT_CORRECTNESS | 20 | 13 | -7 |
| PERFORMANCE | 13 | 13 | +0 |
| CORRECTNESS | 12 | 7 | -5 |

No new findings appeared. The 15 findings that went away come from the 10 small edits below (the 5 singleton getters account for 10 of them, because SpotBugs flags each getter twice).

## 3. Triage: what we decided for each top finding

"Triage" means sorting findings into **Fix**, **Document** (real, but we choose not to change it now, with a reason) and **Ignore** (false alarm).

### Fixed (small, low risk, allowed after the 4 Dec feature freeze because they are bug fixes)

| Finding | Where | What we changed | Why |
|---|---|---|---|
| `SING_SINGLETON_GETTER_NOT_SYNCHRONIZED` (5), plus the same 5 getters flagged again as `LI_LAZY_INIT_STATIC` | `CurrencyManager`, `DiamondManager`, `PurchaseManager`, `StaminaManager`, `SoundManager` `getInstance()` | added `synchronized` | Two threads could each create their own manager, so the coin or diamond balance could split in two. `clearProfileCache()` in four of these classes was already `synchronized`, so this makes them consistent. |
| `LI_LAZY_INIT_UPDATE_STATIC` (2 high) | `Core.getAchievementManager()`, `LevelRewards.claimedLevels()` | added `synchronized` | Same idea: a lazily created shared object was not protected. |
| `DM_DEFAULT_ENCODING` | `FileManager` line 227 | `InputStreamReader(..., StandardCharsets.UTF_8)` | The default scores file was read with whatever charset the computer uses. |
| `FE_FLOATING_POINT_EQUALITY` | `Ship` line 410 | `Math.abs(a - b) > 1e-9` instead of `!=` | Comparing decimals with `!=` can report a change that is only rounding noise. |
| `DE_MIGHT_IGNORE` | `StorySaveManager.list()` | the exception is now logged as a warning | The menu still skips a broken save and never crashes, but it now leaves a trace. |

### Ignored (false alarm): `DMI_RANDOM_USED_ONLY_ONCE` (9 high)

`MeteorSpawner`, `Meteor`, `Starfield`, `StoryBackgroundEffects`, `WarpIn` (3), `SuperweaponInterference` (2).

SpotBugs thinks a `Random` is created and used only once. In these files the `Random` is created once and then used many times in a loop, or it is a fixed seed on purpose (`new Random(seed)`), so the animation looks the same on every frame. Replacing these with a shared `Random` would change the visuals. We left them as they are.

### Documented (real, not changed before 8 Dec)

| Finding | Where | Reason |
|---|---|---|
| `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD` (11 high) | `DrawManager` | It comes from the static-state design of a shared file. Fixing it means a redesign, which is too big and risky after the feature freeze. Listed as future work. |
| `DM_CONVERT_CASE` (36), `URF_UNREAD_PUBLIC_OR_PROTECTED_FIELD` (19), `MS_EXPOSE_REP` (17), `CT_CONSTRUCTOR_THROW` (14) | various | Low-impact style or design notes for a game with one local player. Not worth the risk of touching many files this late. |

## 4. Did we break anything?

The repository tests were run exactly like the CI `tests` job (same exclusions): **75 passed, 0 failed, 3 skipped, both before and after the changes**. The 3 skipped are `EffectIntegrationTest`, `TwoHitEnemyTest` and `test.StoryTest` (see `docs/PROCESS.md`, section 11). The code was not play-tested by hand in this run, so the reviewer should still start the game once.

## 5. IntelliJ metrics (MetricsReloaded), before the fixes

Run on 2 Dec 2026 (14:02-14:06 KST) with the IntelliJ **Analyze > Calculate Metrics** tool, scope `src/`, three profiles. Raw exports: [`intellij-metrics/`](static-analysis/intellij-metrics/). The metrics describe the size and shape of the code. They are a map of where to look, not a bug list, and the small SpotBugs fixes in section 3 do not change them.

**Size of the project (Lines of code profile)**

| | |
|---|---|
| Java lines (`L(J)`) | 46,418 |
| Lines counted in `src/` in total | 47,754 (the other 1,336 are Markdown doc files that live in `src/`) |
| Classes / interfaces | 282 / 11 |
| Methods with a complexity value | 2,667 |
| Lines in the 5 biggest classes | 9,261 of 44,728 class lines (**20.7%**) |

| Biggest classes | Lines (LOC) |
|---|---|
| `screen.GameScreen` | 2,864 |
| `engine.DrawManager` | 2,345 |
| `entity.AICommander` | 1,769 |
| `entity.ShardSpaceBoss` | 1,194 |
| `screen.ShipSelectScreen` and `engine.Core` | 1,089 each |

**Complexity of methods (Complexity profile).** `v(G)` is cyclomatic complexity, the number of different paths through a method. A common guideline is 10 or less. The project average is **3.27**, which is healthy. The problem is a small tail of very complex methods.

| Methods with v(G) above | 10 | 15 | 20 | 30 |
|---|---|---|---|---|
| Count (of 2,667) | 142 | 58 | 26 | 11 |

| Most complex methods | v(G) |
|---|---|
| `engine.Core.main` | 89 |
| `screen.GameScreen.draw` | 85 |
| `screen.GameScreen.update` | 80 |
| `screen.GameScreen.manageCollisions` | 52 |
| `screen.GameScreen.updateSuperweapon` | 39 |
| `engine.WarpIn.drawWarp` | 38 |

**Class level (Chidamber-Kemerer profile).** `WMC` is the total complexity of a class. `CBO` is how many other classes it depends on.

| Class | WMC | CBO |
|---|---|---|
| `screen.GameScreen` | 475 | 107 |
| `entity.SuperweaponFight` | 391 | 26 |
| `entity.AICommander` | 305 | 18 |
| `screen.ShipSelectScreen` | 242 | 26 |
| `engine.DrawManager` | 238 | 87 |
| `engine.Core` | 138 | 101 |

**What we conclude**

- The code is mostly simple. The risk is concentrated in a few shared classes: `GameScreen`, `DrawManager` and `Core` have both very high complexity and very high CBO (they touch 87 to 107 other classes), and they are the files `CONTRIBUTING.md` already marks as needing extra care.
- We do **not** refactor them before the 8 Dec presentation (feature freeze 4 Dec). They are documented as future work: split `GameScreen.update`/`draw` and `Core.main` into smaller methods.
- Reviewers should read changes to these files more carefully. A method with v(G) of 85 would need about 85 test cases to cover every path, so for `GameScreen` the weekly playtest is a better check than a unit test.
- The currency classes are small and simple (`CurrencyManager` WMC 13, `DiamondManager` 27, `StaminaManager` 38), so they are cheap to unit test. `PurchaseManager` (WMC 126) is the largest of them and is the best next candidate for a dedicated test.

Screenshots (add before merging):

- [ ] `docs/process/images/intellij-metrics-loc-2026-12-02.png`
- [ ] `docs/process/images/intellij-metrics-complexity-2026-12-02.png`
- [ ] `docs/process/images/intellij-metrics-ck-2026-12-02.png`

## 6. Limits of this analysis

- Analysed with Java 21, while CI uses Java 17. This should not change which bugs SpotBugs finds, but it is a difference.
- SpotBugs only reads compiled code and does not run the game. A clean report does not mean the code has no bugs.
- SpotBugs gives the bug counts in sections 2 and 3. The IntelliJ metrics in section 5 describe size and complexity and were measured before the fixes only.
