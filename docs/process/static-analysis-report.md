# Static analysis report (GOG-68)

**Owner:** Akif (tester and main PR reviewer) · **First run:** 2 Dec 2026 · **Final run:** 6-7 Dec 2026 on `545e58f` · **Status:** final results ready to merge

## Summary

- **Tools:** SpotBugs 4.8.6 (bugs) and IntelliJ **Analyze > Calculate Metrics** (size and complexity). Both were run twice: once on 2 Dec, before the fixes, and once on 6-7 Dec on the final `main` (`545e58f`).
- **SpotBugs:** 248 findings at the start, 233 after our 10 small fixes, **231 in the final run**. High-priority findings went from 25 to **20**, and **no new high-priority finding appeared** while the code grew by 8.6%. Findings per 1,000 Java lines fell from 5.3 to 4.6.
- **Fixed, ignored, documented:** every top finding was fixed, ignored with a reason (false alarm), or documented as future work (section 3). The 5 new low-priority findings in the final run were triaged the same way (section 3.1).
- **Complexity:** the code is mostly simple (average v(G) 3.30), but a few shared classes are very big and complex, and they got bigger: `GameScreen` 2,864 to 3,257 lines, and methods with v(G) above 30 went from 11 to 14 (section 5).
- **What remains:** the 11 `DrawManager` static-write findings, and splitting `GameScreen`, `Core.main` and `DrawManager`. These are future work, not part of the 8 Dec release.

## 1. What we ran

| | |
|---|---|
| Tool | SpotBugs 4.8.6 (text UI), default effort, report level `-low` |
| Analysed | all `src/` Java files (178 files on 2 Dec, 185 files on 6 Dec), compiled with `javac -g` on Java 21. `tests/` and `res/` are not analysed. |
| Run 1: **Before** | commit `31ddc029ac711118fef8bd96f09f93873186d0d0` (`main` on 2 Dec 2026; later `main` commits up to `0ef14c8` have identical `src/`). |
| Run 2: **After fixes** | the same commit plus the 10 small edits from the first GOG-68 PR (section 3) |
| Run 3: **Final** | commit `545e58f75a181a2633758548db9ae2d40a268585` (`main` on 6 Dec 2026, after PR #147), run on 6 Dec 2026 at 03:50 KST |
| IntelliJ metrics | 2 Dec 2026 (14:02-14:06 KST) on the author's local `main` at `0ef14c8`, and 7 Dec 2026 (00:07-00:11 KST) on the author's local `main` at `545e58f`. Scope `src/`, three profiles. |
| Raw results | SpotBugs: [`spotbugs-before-2026-12-02.xml`](static-analysis/spotbugs-before-2026-12-02.xml), [`spotbugs-after-2026-12-02.xml`](static-analysis/spotbugs-after-2026-12-02.xml), [`spotbugs-final-2026-12-06.xml`](static-analysis/spotbugs-final-2026-12-06.xml). IntelliJ: [`intellij-metrics/`](static-analysis/intellij-metrics/) (`*-before-2026-12-02.csv` and `*-after-2026-12-06.csv`, three profiles each). |

Command (identical for all three SpotBugs runs):

```
javac -g -d classes @srcs.txt
spotbugs -textui -effort:default -low -xml:withMessages -output <before|after|final>.xml classes
```

An earlier teammate draft of the baseline (commit `764e47b`, 242 findings) was re-run and matched exactly. It was not used as the "before" because `main` had moved on by 13 commits.

## 2. SpotBugs result

| | Before (2 Dec) | After fixes (2 Dec) | **Final (6 Dec)** | Net change, before to final |
|---|---|---|---|---|
| **Total findings** | 248 | 233 | **231** | **-17** |
| High priority | 25 | 20 | **20** | -5 |
| Medium priority | 97 | 87 | **82** | -15 |
| Low priority | 126 | 126 | **129** | +3 |
| Java files analysed | 178 | 178 | 185 | +7 |
| Findings per 1,000 Java lines* | 5.3 | 5.0 | **4.6** | -0.7 |

\*Uses the Java line counts from section 5 (46,418 on 2 Dec, 50,390 on 6 Dec). The "after fixes" column reuses the 2 Dec line count, because the 10 edits added only a few lines.

| Category | Before | After fixes | Final | Net change |
|---|---|---|---|---|
| STYLE | 85 | 84 | 79 | -6 |
| BAD_PRACTICE | 41 | 40 | 41 | +0 |
| MALICIOUS_CODE | 40 | 40 | 39 | -1 |
| I18N | 37 | 36 | 36 | -1 |
| MT_CORRECTNESS | 20 | 13 | 13 | -7 |
| PERFORMANCE | 13 | 13 | 14 | +1 |
| CORRECTNESS | 12 | 7 | 9 | -3 |

**Before to after fixes (2 Dec).** No new findings appeared. The 15 findings that went away come from the 10 small edits in section 3 (the 5 singleton getters account for 10 of them, because SpotBugs flags each getter twice).

**After fixes to final (2 Dec to 6 Dec).** The total went from 233 to 231: 7 findings are gone and 5 new ones appeared. The 20 high-priority findings are exactly the two groups we already triaged (11 `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD` and 9 `DMI_RANDOM_USED_ONLY_ONCE`), so **no new high-priority finding was introduced** by the 7 new classes and the other changes merged in this period.

| Gone (7) | Where | Priority |
|---|---|---|
| `DLS_DEAD_LOCAL_STORE` (2), `ICAST_IDIV_CAST_TO_DOUBLE` | `EndlessCardSelectionScreen.drawCarousel` | medium |
| `MS_EXPOSE_REP` | `EndlessCardVisuals.frame` | medium |
| `URF_UNREAD_FIELD` | `Bullet.piercingCard` | medium |
| `REC_CATCH_EXCEPTION` (2) | `StoryPanel` (`loadTypingSound`, `playWrenchDrop`) | low |

These disappeared because the code was changed in that period (for example, the carousel code was reworked, and there is a new `CircularCarouselMath` class). They were not deliberate SpotBugs fixes.

## 3. Triage: what we decided for each top finding

"Triage" means sorting findings into **Fix**, **Document** (real, but we choose not to change it now, with a reason) and **Ignore** (false alarm). This is the triage from the first run, and it still holds for the final run.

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

### 3.1 New findings in the final run (all low priority)

| Finding | Where | Decision | Reason |
|---|---|---|---|
| `UWF_UNWRITTEN_FIELD` (2) | `PurchaseManager.afterPaymentForTests`, `SkillTreeProgress.afterPaymentForTests` | **Ignore** (false alarm) | This is a package-private test hook. The game code only reads it, and only the JUnit regression tests set it (for example `ShopPurchaseCrashRegressionTest`). SpotBugs does not scan `tests/`, so it thinks the field is never written. |
| `SE_BAD_FIELD` | `ProfileMenuPanel.pendingDelete` | **Document** | Swing panels are technically serializable, but the game never serializes them. The same warning already existed for two other fields of this class. |
| `UM_UNNECESSARY_MATH` | `WarpIn.startSuperweaponRecovery` | **Document** | `Math.ceil` is applied to a value built from constants. Harmless, and not worth touching animation code. |
| `UPM_UNCALLED_PRIVATE_METHOD` | `Core.showLevelReward` | **Document** | The private method is never called, so it is dead code. It can be deleted in a later cleanup. |

## 4. Did we break anything?

**First run (2 Dec).** The repository tests were run exactly like the CI `tests` job (same exclusions): **75 passed, 0 failed, 3 skipped, both before and after the 10 edits.**

**Final run (6 Dec, `545e58f`).** The same CI steps were run again on the final `main`: the plain Java tests gave **87 passed, 0 failed, 3 skipped**, and the JUnit tests gave **222 tests, 0 failed, 0 skipped**. The 3 skipped are the same as before: `EffectIntegrationTest`, `TwoHitEnemyTest` and `test.StoryTest` (see `docs/PROCESS.md`, section 11). This local run used Java 21, while CI uses Java 17, so the CI result on the PR is the official one.

The game was also played by hand on `545e58f` (GOG-153), and nothing broke.

## 5. IntelliJ metrics (MetricsReloaded), before and after

Run with the IntelliJ **Analyze > Calculate Metrics** tool, scope `src/`, three profiles, on 2 Dec 2026 (14:02-14:06 KST) and on 7 Dec 2026 (00:07-00:11 KST). Raw exports: [`intellij-metrics/`](static-analysis/intellij-metrics/). The metrics describe the size and shape of the code. They are a map of where to look, not a bug list.

Between the two runs the team merged final feature work and bug fixes (7 new classes, and changes in 55 existing ones). The growth below comes from all of that, not from the SpotBugs fixes, which changed only a few lines.

**Size of the project (Lines of code profile)**

| | 2 Dec | Final (`545e58f`) | Change |
|---|---|---|---|
| Java lines (`L(J)`) | 46,418 | 50,390 | +3,972 (+8.6%) |
| Lines counted in `src/` in total | 47,754 | 51,726 | +3,972 (the 1,336 Markdown doc lines in `src/` did not change) |
| Classes / interfaces | 282 / 11 | 293 / 11 | +11 classes (7 new top-level classes and 4 nested ones) |
| Methods with a complexity value | 2,667 | 2,908 | +241 |
| Lines in the 5 biggest classes | 9,261 of 44,728 class lines (**20.7%**) | 9,966 of 48,648 class lines (**20.5%**) | share unchanged |

| Biggest classes | 2 Dec lines | Final lines | Change |
|---|---|---|---|
| `screen.GameScreen` | 2,864 | 3,257 | +393 |
| `engine.DrawManager` | 2,345 | 2,565 | +220 |
| `entity.AICommander` | 1,769 | 1,769 | +0 |
| `entity.ShardSpaceBoss` | 1,194 | 1,194 | +0 |
| `engine.FileManager` | 745 | 1,181 | +436 |
| `engine.Core` (was tied 5th with `ShipSelectScreen`) | 1,089 | 1,124 | +35 |

`FileManager` is a new entry in the top 5 (it replaces `Core` and `ShipSelectScreen`, which were tied). The classes that grew most are `FileManager` (+436), `GameScreen` (+393), `AchievementManager` (+390), `SkillTreeProgress` (+230) and `DrawManager` (+220). `GameScreen` alone is about 10% of all added class lines. The 7 new classes are small (`EndlessSectors` is the biggest with 208 lines).

**Complexity of methods (Complexity profile).** `v(G)` is cyclomatic complexity, the number of different paths through a method. A common guideline is 10 or less. The average is still healthy. The problem is a small tail of very complex methods, and that tail grew.

| | 2 Dec | Final |
|---|---|---|
| Average v(G) per method | 3.27 | 3.30 |
| Total v(G) of the project | 8,728 | 9,600 |
| Methods with v(G) above 10 | 142 | 155 |
| Methods with v(G) above 15 | 58 | 63 |
| Methods with v(G) above 20 | 26 | 30 |
| Methods with v(G) above 30 | 11 | **14** |

| Most complex methods | 2 Dec v(G) | Final v(G) |
|---|---|---|
| `engine.Core.main` | 89 | 94 |
| `screen.GameScreen.update` | 80 | 87 |
| `screen.GameScreen.draw` | 85 | 85 |
| `screen.GameScreen.manageCollisions` | 52 | 63 |
| `screen.GameScreen.updateSuperweapon` | 39 | 46 |
| `screen.GameScreen.drawSuperweaponScene` | 34 | 42 |
| `screen.GameScreen.finishLevelIfReady` | 32 | 40 |
| `engine.WarpIn.drawWarp` | 38 | 38 |

The 3 methods that crossed v(G) 30 since 2 Dec are `GameScreen.initialize` (28 to 32), `SuperweaponFight.updatePlayerShots` (22 to 31) and `EndlessCardSelectionScreen.update` (26 to 31). Of the 14 methods above 30, 7 are in `GameScreen`.

**Class level (Chidamber-Kemerer profile).** `WMC` is the total complexity of a class. `CBO` is how many other classes it depends on.

| Class | WMC (2 Dec) | WMC (final) | CBO (2 Dec) | CBO (final) |
|---|---|---|---|---|
| `screen.GameScreen` | 475 | 561 | 107 | 123 |
| `entity.SuperweaponFight` | 391 | 409 | 26 | 34 |
| `entity.AICommander` | 305 | 305 | 18 | 18 |
| `screen.ShipSelectScreen` | 242 | 242 | 26 | 26 |
| `engine.DrawManager` | 238 | 265 | 87 | 92 |
| `engine.Core` | 138 | 149 | 101 | 112 |
| `engine.FileManager` | 87 | 146 | 17 | 26 |
| `engine.AchievementManager` | 79 | 142 | 14 | 26 |

The total WMC of the project grew from 7,252 to 7,918 (+9.2%). Classes with WMC above 100 went from 13 to 16: `FileManager`, `AchievementManager` and `ProfileMenuPanel` (68 to 107) crossed the line. Classes with CBO of 50 or more stayed at 4.

**What we conclude**

- The code is still mostly simple (average v(G) 3.30). The risk is concentrated in a few shared classes, and the last week of work made them bigger rather than smaller. `GameScreen`, `DrawManager` and `Core` have both very high complexity and very high CBO (92 to 123 other classes), and they are the files `CONTRIBUTING.md` already marks as needing extra care.
- The SpotBugs result and the metrics tell the same story from two sides: the code grew by 8.6% without any new high-priority bug finding, but the biggest methods got more complex (11 to 14 methods above v(G) 30).
- We do **not** refactor them before the 8 Dec presentation (feature freeze 4 Dec). They are documented as future work: split `GameScreen.update`, `draw` and `manageCollisions`, and `Core.main`, into smaller methods, and split the save and achievement code out of `FileManager` and `AchievementManager`.
- Reviewers should read changes to these files more carefully. A method with v(G) of 94 would need about 94 test cases to cover every path, so for `GameScreen` the weekly playtest is a better check than a unit test.
- The currency classes grew but are still small (`CurrencyManager` WMC 13 to 30, `DiamondManager` 27 to 57, `StaminaManager` 38), so they are cheap to unit test. `PurchaseManager` (WMC 126 to 134) is the largest of them and is the best next candidate for a dedicated test.

## 6. Limits of this analysis

- Analysed with Java 21, while CI uses Java 17. This should not change which bugs SpotBugs finds, but it is a difference.
- SpotBugs only reads compiled code and does not run the game. A clean report does not mean the code has no bugs.
- SpotBugs does not scan `tests/`, so test hooks such as `afterPaymentForTests` look unused to it (section 3.1).
- The "before" and "after fixes" SpotBugs runs use the same code, so they show the effect of the 10 edits only. The "final" run uses newer code, so its difference from "after fixes" is a mix of new code, reworked code and the 7 findings that disappeared. It is not the effect of one change.
- The IntelliJ metrics are two snapshots (2 Dec and 7 Dec). They show how the code grew, but not which pull request caused each change.
- The bug counts are in sections 2 and 3. The size and complexity numbers are in section 5 and were measured with a different tool, so they cannot be added to the bug counts.
