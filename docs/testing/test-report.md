# Test report (GOG-154)

**Owner:** Akif (tester and main PR reviewer) · **Date:** 7 Dec 2026 · **Tested commit:** `545e58f` (`main` on 6 Dec 2026, after PR #147) · **Plan:** [test-plan.md](test-plan.md) · **Static analysis:** [../process/static-analysis-report.md](../process/static-analysis-report.md)

## Summary: did we meet the pass criteria of the test plan?

| Check (from the plan, section 4) | Result | Status |
|---|---|---|
| Unit tests | 90 plain-Java test classes: 87 passed, 0 failed, 3 skipped (reason in 3.4). 29 JUnit classes: 222 tests passed, 0 failed, 0 skipped. | Met |
| JUnit tests | 29 JUnit classes written for bug fixes. 27 of the 32 bugs have a JUnit test that names them. 21 classes use a temp folder (`@TempDir`) so no test touches the real save. | Met |
| PR reviews | 146 PRs merged in total. Since 1 Dec, 47 of 70 merged PRs have an approving review and 11 had no review at all (section 5). | Partly met |
| Static analysis | SpotBugs total 248 to 233 to 231, high priority 25 to 20. The 20 left are all triaged (9 false alarms, 11 documented), none is new. | Partly met |
| Playthrough | Every area of the GOG-153 checklist was played on `main`. No crash and no "Exception" in the log. | Met |
| Bugs | 32 bugs found: 31 fixed, 1 closed because it was not a bug. | Met |

## 1. How we test

1. **Unit tests** in `tests/`, run by GitHub Actions on every PR (section 3).
2. **PR reviews** by a teammate, never the author (section 5).
3. **Static analysis** with SpotBugs and IntelliJ metrics (section 6).
4. **Playthrough** of the whole game on the latest `main`, and one Jira subtask per bug found (section 4).

## 2. Two kinds of unit tests

We have two kinds of unit tests. Both live in `tests/`, both are compiled and run by CI, and both can fail a PR.

| | Plain-Java tests | JUnit tests |
|---|---|---|
| Since | 17 Oct 2026 (the first test came with PR #27) | 4 Dec 2026 (commit `3cc6a06`, "Set up JUnit and CI") |
| What they are | A normal Java class with its own `main()` and a small `check()` helper. No library needed. | JUnit 5 classes with `@Test` methods. The library is `lib/junit-platform-console-standalone-6.1.3.jar`. |
| Used for | Features: the logic of each feature owner's work | Bugs: one test class per bug fix (`...RegressionTest`) |
| How many | 90 classes | 29 classes, 181 test methods, 222 test runs (parameterized tests run several times) |
| How CI runs them | One JVM per class: `java -cp bin-tests:bin:res <ClassName>`. The test passes when the program exits normally. | One run for all classes: `java -jar lib/junit-platform-console-standalone-6.1.3.jar execute --class-path bin:bin-tests:res --scan-class-path bin-tests --fail-if-no-tests` |
| When a test fails | The job shows `FAIL <ClassName>` and the log of that class | The job shows the failing method, the expected and the actual value |

**Why both.** The plain tests were written during the first weeks, when each feature owner tested their own logic. They still pass, so they were kept as they are. On 4 Dec we added JUnit for the bug-fix period, because the bug fixes need things the plain tests do not give us: a clean state before every test (`@BeforeEach`), automatic clean-up (`@AfterEach`), a temp folder for save files (`@TempDir`), checks of expected errors (`assertThrows`) and a report per test method. The plan's rule is that JUnit is used for bugs and their fixes, and that the old plain tests are not rewritten (test plan, section 3).

### 2.1 How a JUnit regression test is built

Every JUnit test class in `tests/` follows the same pattern:

1. **One bug, one class.** The class comment starts with the bug key and says in plain words what went wrong (for example `GOG-183: when a purchase was paid but the item could not be saved, the shop refunded the price without checking that the refund was saved`).
2. **A known state before each test.** `@BeforeEach` points `game.saveDirectory` to a temp folder, resets the static or singleton state (for example `FileManager.resetInstanceForTests()` and `PurchaseManager.clearProfileCache()`) and writes the starting save files.
3. **Clean-up after each test.** `@AfterEach` sets the system property back, clears the test hooks and resets the singletons, so one test can never change the result of the next. 21 of the 29 classes use `@TempDir`, 21 use `@BeforeEach` and 19 use `@AfterEach`.
4. **Never the real save.** All files are created in the temp folder. No test reads or writes a player's real profile.
5. **Arrange, act, assert.** Set up the input, call the real method, then check the result with `assertEquals`, `assertTrue`, `assertFalse` or `assertThrows`, with a message that explains what should happen.
6. **Real code, no window.** The tests call the real game classes (`PurchaseManager`, `GameScreen`, `StoryPanel` and so on) without opening a window or playing sound. A failing disk is simulated with a test hook or by putting a folder where the game writes a temporary file.
7. **Red then green.** Several classes are written to fail on the old code and pass on the fixed code (for example `SuperweaponSkillRegressionTest`: "run unchanged on RED and GREEN revisions"), so the test proves the bug was real.

### 2.2 Worked example: GOG-183, shop refund lost after a failed save

- **Bug:** a shop purchase was paid, but the item could not be saved. The shop refunded the price without checking that the refund was saved. If the wallet could not be saved either, the refund was lost: after a restart the player had paid and owned nothing.
- **Test:** `tests/engine/ShopRefundRegressionTest.java` (4 tests). `@BeforeEach` writes a starting wallet of 500 coins and 500 diamonds into a temp folder. The test "breaks the disk" right after the payment is saved by creating a folder where the shop save and the wallet save write their temporary files. Then it buys an item, checks that the result is `SAVE_FAILED` and that the item is not owned, repairs the disk, restarts the game and checks that the player still has the original balance.
- **Expected result (what the tests check):** the item is not granted, the refund is recorded as owed (`pending-coin-refunds.properties` for coins) and paid after the restart, and it is paid only once (a second restart does not pay it again). The test passes on `main`, and `@AfterEach` removes the hook and resets the singletons.

## 3. CI results

### 3.1 What CI runs (`.github/workflows/ci.yml`, on every PR and on `main`)

| Job | What it does |
|---|---|
| `build` | Compiles `src/` with `javac -Xlint:all`, and checks that `res/graphics` and `res/scores` exist |
| `smoke` | Starts the game on a virtual screen for 10 seconds. It fails if the log contains "Exception" or the game never reaches the "Starting profile selection screen" or title screen message. |
| `tests` | Compiles the game and `tests/`, runs every plain-Java test (one JVM each, with the skip list in 3.4), then runs all JUnit tests |

### 3.2 Result on `545e58f`

The steps below were run on `545e58f` with the same commands and the same skip list as the CI jobs. The local run used Java 21, and CI uses Java 17, so the CI run on GitHub is the official result: [Actions](https://github.com/haikalfiqri/SpaceInvaderGoG/actions?query=branch%3Amain).

| Check | Result |
|---|---|
| Compile | Passed (22 compiler warnings, no errors) |
| Resource check | Passed |
| Smoke test (10 s) | Passed. The game reached the profile selection screen with no "Exception". |
| Plain-Java tests | **87 passed, 0 failed, 3 skipped** (90 classes) |
| JUnit tests | **222 passed, 0 failed, 0 skipped** (29 classes, about 8 seconds) |

### 3.3 Tests by feature area

| Feature area | Plain-Java classes | JUnit classes | JUnit tests |
|---|---|---|---|
| Enemies | 6 | 0 | 0 |
| Bosses | 11 | 0 | 0 |
| Endless mode | 18 | 1 | 5 |
| Shard Space | 7 | 1 | 5 |
| Skill tree | 6 | 1 | 10 |
| Story mode | 16 | 3 | 19 |
| Superweapon | 5 | 4 | 48 |
| Challenges and rewards | 7 | 5 | 30 |
| Items, loadout, profile | 5 | 4 | 25 |
| Economy and currency (shop, wallet, saves, stamina) | 3 | 6 | 48 |
| Game flow and menus (pause, restart, game over, menus) | 6 | 4 | 32 |
| **Total** | **90** | **29** | **222** |

The plain tests cover the features, and the JUnit tests cover the bugs found after the feature freeze. This is why Economy and currency has few plain tests and many JUnit tests: most of its tests were written to fix save-failure bugs (section 4). Enemies and Bosses have only plain tests because no bug was found there.

### 3.4 Skipped tests (3)

| Test | Why it is skipped |
|---|---|
| `EffectIntegrationTest` | Stale. It reads level settings (`Core.SETTINGS_LEVEL_<n>`) that no longer exist. |
| `TwoHitEnemyTest` | Stale, the same reason. |
| `test.StoryTest` | An interactive playtest that opens the real game and needs a human (F8 to skip levels), so it cannot run unattended. |

CI skips these three on purpose (the list is in `ci.yml`). Fixing the two stale tests is follow-up work.

### 3.5 JUnit regression tests by bug

| Bug | Owner | Test class | Tests |
|---|---|---|---|
| GOG-156 Challenge shows story level numbers instead of wave order | Imran | `ChallengeStageLabelRegressionTest` | 4 |
| GOG-157 Killing a meteor does not stash its diamond | Asyrafuddin | `MeteorDiamondHudRegressionTest` | 4 |
| GOG-158 Endless asks for a 3-letter name at game over | Imran | `EndlessHighScoreRegressionTest` | 5 |
| GOG-161 Story replay progression and completion UI | Muizzuddin | `StoryReplayRegressionTest`, `StoryReplayResultsRegressionTest` | 6 + 3 |
| GOG-167 Item timers expire during pause and cinematics | Muizzuddin | `ItemTimerRegressionTest` | 5 |
| GOG-168 Item inventory carries over between runs | Muizzuddin | `ItemRunIsolationRegressionTest` | 6 |
| GOG-169 Projectile appearance inconsistent in the Superweapon fight | Muizzuddin | `SuperweaponProjectileAppearanceTest` | 6 |
| GOG-170 Magnet, Time Crystal and Warp In in the Superweapon fight | Muizzuddin | `SuperweaponCustomizeRegressionTest` | 20 |
| GOG-171 Quitting during the Superweapon victory loses completion | Muizzuddin | `SuperweaponVictoryRegressionTest` | 7 |
| GOG-172 Skill tree upgrades not applied in the Superweapon fight | Muizzuddin | `SuperweaponSkillRegressionTest` | 15 |
| GOG-174 Restarting during Game Over advances progression | Muizzuddin | `GameOverProgressionRegressionTest` | 6 |
| GOG-175 Story dialogue sounds ignore audio settings | Muizzuddin | `StorySfxRegressionTest` | 10 |
| GOG-176 Shop purchase succeeds without saving the coin deduction | Wafi | `ShopCoinSaveRegressionTest` | 11 |
| GOG-177 Story boss reward claim inconsistent with balances | Wafi | `LevelRewardClaimRegressionTest` | 8 |
| GOG-178 Achievement rewards duplicated or lost after interrupted save | Asyrafuddin | `AchievementRewardSaveRegressionTest` | 7 |
| GOG-179 Unbanked Endless diamonds lost when saving fails | Asyrafuddin | `UnbankedDiamondsRegressionTest` | 9 |
| GOG-180 Challenge reward marked claimed without payment | Imran | `ChallengeRewardClaimRegressionTest` | 5 |
| GOG-181 Shard Space clear counted without the shard reward | Imran | `ShardSpaceClearRegressionTest` | 5 |
| GOG-183 Shop refund after a failed purchase save is lost | Ikhwan | `ShopRefundRegressionTest` | 4 |
| GOG-184 Shop purchase charges without unlocking the item | Aqil | `ShopPurchaseCrashRegressionTest` | 6 |
| GOG-186 Skill tree unlock takes shards without unlocking the node | Nikmar | `SkillTreeUnlockRegressionTest` | 10 |
| GOG-187 Quitting to the menu shows Game Over as well | Wafi | `QuitToMenuRegressionTest` | 6 |
| GOG-188 Restarting a level does not reset temporary inventory | Muizzuddin | `RestartItemRegressionTest` | 8 |
| GOG-189 Challenges inherit wrong item skill bonuses | Wafi | `ChallengeSkillBonusRegressionTest` | 6 |
| GOG-190 Restarting accumulates stale event listeners | Muizzuddin | `GameScreenListenerRegressionTest` | 8 |
| GOG-191 Restarting during victory inflates completion statistics | Muizzuddin | `VictoryRestartRegressionTest` | 12 |
| GOG-193 Magnet Core does not collect coins and diamonds | Muizzuddin | `MagnetCurrencyRegressionTest` | 14 |
| GOG-194 Delete existing player profiles (new feature) | Muizzuddin | `ProfileDeletionRegressionTest` | 6 |
| **Total** | | **29 classes** | **222** |

## 4. Playthrough and bugs (GOG-153)

### 4.1 What was played

GOG-153 is done and every box on its checklist is ticked: profile select, title menu, Play tab, settings and high scores; Story mode (tutorial and levels 1-40, all four bosses, level completion and rewards); Endless mode (waves, endless bosses, card selection, run summary, best wave); daily and weekly challenges and Shard Space; shop, customize, skill tree, items and achievements; stamina; pause/resume and ESC on every screen; and no "Exception" in the log. Details:

- **Story mode (Muizzuddin, 3 Dec):** a full playthrough of all 40 levels, the AI Commander and the Superweapon. No cheats were used (coins and diamonds were raised by hand to test equipment and upgrades). Story mode can be beaten with what is in the game.
- **Endless mode (Akif, 6 Dec, on `545e58f`):** reached wave 11, fought an endless boss, picked cards, checked the run summary and best wave, used pause and ESC. No crash and no wrong behaviour. No "Exception" in the log.
- **Boss and enemy checks (GOG-87)** were merged into GOG-153. The manual checks are written in [boss-testing.md](../boss-testing.md), [progression-testing.md](../progression-testing.md) and [tutorial-testing.md](../tutorial-testing.md).
- **Card system integration (GOG-122, Aqil):** done.

### 4.2 Bugs found

GOG-153 has 32 bug subtasks. **31 are fixed (Done) and 1 is closed.** Each fix PR uses its bug key, and 27 of the 32 have a JUnit test that names the bug (section 3.5).

| Kind of bug | Bugs | Examples |
|---|---|---|
| Money or progress lost when a save fails (shop, rewards, shards, diamonds) | 11 | GOG-176, 177, 178, 179, 180, 181, 182, 183, 184, 185, 186 |
| Restart, quit or game-over flow | 6 | GOG-174, 187, 188, 190, 191, 171 |
| Items, skill tree and Superweapon fight | 7 | GOG-167, 168, 169, 170, 172, 189, 193 |
| Menus, input, labels and audio | 6 | GOG-155, 156, 157, 158, 160, 175 |
| Story replay | 1 | GOG-161 |
| Not a bug | 1 | GOG-173 |

Not covered by a JUnit test that names the ticket (5): GOG-155 (menus ignore the mouse) and GOG-160 (profile creation keyboard input) are input and screen bugs that were checked in the playthrough, which is the plan's rule for bugs that need a window. GOG-173 was closed: the ship hitbox is the same for all five ships (26 x 16 pixels), so there was no bug. GOG-182 and GOG-185 are save-failure bugs in the same area as GOG-179 and GOG-186, but no test class names them.

## 5. PR reviews

Every PR needs one approving review from a teammate before it is merged into `main` (the reviewer order is Akif, Ikhwan, Haikal, and never the author). The reviews are on GitHub and can be checked there:

| | Count | Link |
|---|---|---|
| PRs merged into `main` | 146 | [merged PRs](https://github.com/haikalfiqri/SpaceInvaderGoG/pulls?q=is%3Apr+is%3Amerged) |
| Merged with an approving review | 67 | [approved](https://github.com/haikalfiqri/SpaceInvaderGoG/pulls?q=is%3Apr+is%3Amerged+review%3Aapproved) |
| Merged since 1 Dec | 70 (47 approved) | [since 1 Dec](https://github.com/haikalfiqri/SpaceInvaderGoG/pulls?q=is%3Apr+is%3Amerged+merged%3A%3E%3D2026-12-01) |
| Merged since 1 Dec with no review at all | 11 | [no review](https://github.com/haikalfiqri/SpaceInvaderGoG/pulls?q=is%3Apr+is%3Amerged+merged%3A%3E%3D2026-12-01+review%3Anone) |
| Merged PRs where a reviewer asked for changes | 12 | [changes requested](https://github.com/haikalfiqri/SpaceInvaderGoG/pulls?q=is%3Apr+is%3Amerged+review%3Achanges_requested) |

The plan's pass criterion is an approval on every merged PR. We did not reach it: 23 of the 70 PRs merged since 1 Dec do not show an approving review on GitHub, and 11 of those had no review at all. Of the 76 PRs merged before 1 Dec, 20 show an approval.

## 6. Static analysis summary (GOG-68)

Full report: [static-analysis-report.md](../process/static-analysis-report.md).

| | Before (2 Dec) | After fixes (2 Dec) | Final (`545e58f`) |
|---|---|---|---|
| SpotBugs findings | 248 | 233 | **231** |
| High priority | 25 | 20 | **20** |
| Medium / low | 97 / 126 | 87 / 126 | 82 / 129 |

- 10 small fixes were made (thread-safe singleton getters, UTF-8 reading, a float comparison, a logged exception).
- The 20 high-priority findings that remain are triaged: 9 are false alarms (`Random` used once in animation code) and 11 are documented as future work (`DrawManager` static state).
- No new high-priority finding appeared while the code grew by 8.6% (178 to 185 files).
- IntelliJ metrics: average complexity is 3.30 per method, but the number of methods above 30 grew from 11 to 14, mostly in `GameScreen`.

## 7. Known issues left

1. **Two stale tests and one interactive test are skipped** (`EffectIntegrationTest`, `TwoHitEnemyTest`, `test.StoryTest`, section 3.4). Fixing the two stale tests is follow-up work.
2. **`ItemTimerRegressionTest` fails on a machine that has just started.** When the final tests were run on a freshly started machine (less than a minute after boot), 3 of its 5 tests failed (`effectExpiresInNormalGameplay`, `cinematicPreservesGroundedDrop`, `unavailableShipDuringCombatDoesNotFreezeEffect`). The same tests passed every time afterwards, including 5 full runs of the whole suite. The cause is in the test: its `elapsed(60_000)` helper sets the item clock to `System.nanoTime() - 60 s`, and the game code uses a negative value to mean "no frame yet". When the machine has been running less than 60 seconds, the value becomes negative and no time passes. This is a weakness of the test, not of the game, and it only matters on a machine that was started less than a minute ago. It is listed as follow-up work (set the clock relative to a fixed start value instead).
3. **PR approvals:** 23 PRs merged since 1 Dec have no approving review (section 5).
4. **High-priority SpotBugs findings remain** (20, all triaged, section 6) and the code has very large classes (`GameScreen` 3,257 lines, `DrawManager` 2,565, `Core` 1,124). A restructure is not done before 8 Dec.
5. **Plain-Java tests have no per-test report.** A plain test is only pass or fail by its exit code, so CI cannot count the checks inside a class. They were not rewritten as JUnit because they pass and a rewrite of 90 files just before the evaluation adds risk.
6. **Bugs GOG-182 and GOG-185 are not named by any test.** The related tests (GOG-179, GOG-186) exercise the same save-failure code, but this was not checked one by one.
7. **Green CI does not prove a full playthrough.** The smoke test only starts the game for 10 seconds, and JUnit tests do not open a window, so drawing, sound and menu bugs are only found by playing (GOG-153).
