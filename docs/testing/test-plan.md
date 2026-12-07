# Test Plan

Written before the playthrough, for the 8 Dec evaluation. Results are recorded in [test-report.md](test-report.md) (GOG-154).

*Updated 7 Dec 2026: filled in the owners and the tested commit, and replaced the "no JUnit test yet" notes with the real status. The criteria in section 4 were not changed.*

## 1. What is tested

| Feature area | Owner | Unit tests (`tests/`) | Playthrough |
|---|---|---|---|
| Enemies (Act 2-4, two-hit, AI commander/warship) | Asyrafuddin, Nik Ammar | Act2/3/4EnemyTest, TwoHitEnemyTest (skipped in CI), AICommanderTest, AIWarshipTest | Yes |
| Bosses (mid, final, Ring Dreadnought, Tempest Queen, nerfs) | Asyrafuddin, Nik Ammar | FinalBossAttackTest, RingDreadnoughtTest, TempestQueenTest, BossNerfTest | Yes, see [boss-testing.md](../boss-testing.md) |
| Endless mode | Zarith Imran, Asyrafuddin | Endless\*Test (waves, bosses, enemies, achievements, run summary), EndlessHighScoreRegressionTest (JUnit) | Yes |
| Shard Space | Ikhwan | ShardSpace\*Test, ShardWalletTest, ShardConverterTest, ShardSpaceClearRegressionTest (JUnit) | Yes |
| Skill tree | Ikhwan | Skill\*Test, SkillTreeUnlockRegressionTest (JUnit) | Yes |
| Story mode | Muizzuddin, Wafi | Story\*Test, StoryReplay/StoryReplayResults/StorySfx regression tests (JUnit) | Yes, see [tutorial-testing.md](../tutorial-testing.md) |
| Superweapon | Muizzuddin | Superweapon\*Test, four Superweapon regression tests (JUnit) | Yes |
| Challenges and rewards | Zarith Imran, Ikhwan | Daily/Weekly/ChallengeRewards/LevelRewards tests, five reward and challenge regression tests (JUnit) | Yes, see [progression-testing.md](../progression-testing.md) |
| Items, loadout, profile | Muizzuddin | ItemLoadoutTest, ProfileIsolationTest, EffectIntegrationTest (skipped in CI), Item and Restart regression tests, ProfileDeletionRegressionTest (JUnit) | Yes |
| Economy and currency (coins, night market, save file, difficulty) | Wafi, Asyrafuddin, Aqil, Ikhwan | StaminaManagerTest, plus six JUnit regression tests for the shop, wallet and diamond saves (Shop\*, Unbanked, MeteorDiamondHud, MagnetCurrency) | Yes |
| Game flow and menus (pause, restart, game over, menus) | Muizzuddin, Wafi | Menu\*Test, PlayScreenTest, HighScoreBoardTest, plus four JUnit regression tests (GameOver, QuitToMenu, VictoryRestart, GameScreenListener) | Yes |

Tests in the subfolders `tests/endless`, `tests/engine`, `tests/entity`, `tests/item`, `tests/screen`, `tests/skilltree` and `tests/story` belong to the matching feature area. The full list by area is in the test report, section 3.3.

## 2. How it is tested

1. **Unit tests**: two kinds live in `tests/` and both run in GitHub Actions (`.github/workflows/ci.yml`) on every PR.
   - *Existing tests*: plain Java programs with their own `main()` and `check()` helper. CI compiles them with `javac -cp "bin:lib/*" -d bin-tests $(find tests -name '*.java')` and runs each one with `java -cp bin-tests:bin:res <ClassName>`.
   - *JUnit tests* (JUnit 5, library added to the project in `lib/`): used only for bugs and their fixes, see section 3. CI runs them in a separate step, and plain-Java tests skip JUnit files.
2. **PR reviews**: every PR needs at least one approving review from a teammate before merging to `main`. Review links are collected in the test report.
3. **Static analysis (GOG-68)**: SpotBugs is run before and after fixes, and once more on the final code. The most serious findings are fixed, and the summary goes in the test report.
4. **Playthrough**: the team plays the game built from a pinned `main` commit (`545e58f`) and checks every feature area above. Each bug found becomes a Jira subtask (GOG-\*).

## 3. JUnit tests for bug fixes

JUnit tests are written only for bugs and their fixes. We do not add them for features that are already merged and passing their tests.

- JUnit was set up on 4 Dec 2026 (commit `3cc6a06`). There are now 29 JUnit test classes (222 tests), one or two per bug, all named `...RegressionTest` except `SuperweaponProjectileAppearanceTest`. The list is in the test report, section 3.5.
- Drawing, sound and menu bugs that need a window or audio are checked in the playthrough instead.

### Rules for setUp and tearDown

Every JUnit test must start from a known state, so one test can never change the result of another.

| Annotation | Use it when | What goes in it |
|---|---|---|
| `@BeforeEach` | Several tests use the same object, or the class has static or singleton state | Create a fresh object. Reset static state. Create a temp folder for any file the test writes. |
| `@AfterEach` | The test left something behind | Delete temp files. Clear any system property the test set (for example `invaders.economy`). Reset static state. |
| Neither | The test only calls a pure function | Nothing. Do not add them just to fill the template. |

Tests must never read or write the player's real save, only temp files. This is the same rule the existing `ShardWalletTest` follows.

Every JUnit test follows the same three steps: **arrange** (set up the input), **act** (call the method), **assert** (check the result with `assertEquals`, `assertTrue` or `assertThrows`).

## 4. What counts as a pass

| Check | Pass |
|---|---|
| Unit tests | All non-skipped tests pass in CI on `main`, both plain-Java and JUnit. Every skipped test has a written reason. |
| JUnit tests | Every JUnit test added for a bug fix passes. Tests leave no files behind and do not touch the real save. |
| PR reviews | Every merged PR has at least one approval. |
| Static analysis | No high-priority SpotBugs findings left unfixed. Before/after results are kept in the repo. |
| Playthrough | Each feature area works as intended, with no crash and no open blocker bug. |
| Bugs | Every bug is fixed, or closed as "won't fix" with a reason. |
