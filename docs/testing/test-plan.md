# Test Plan

Written before the playthrough, for the 8 Dec evaluation. Results are recorded in [test-report.md](test-report.md).

## 1. What is tested

| Feature area | Owner | Unit tests (`tests/`) | Playthrough |
|---|---|---|---|
| Enemies (Act 2-4, two-hit, AI commander/warship) | <<name>> | Act2/3/4EnemyTest, TwoHitEnemyTest, AICommanderTest, AIWarshipTest | Yes |
| Bosses (mid, final, Ring Dreadnought, Tempest Queen, nerfs) | <<name>> | FinalBossAttackTest, RingDreadnoughtTest, TempestQueenTest, BossNerfTest | Yes, see [boss-testing.md](../boss-testing.md) |
| Endless mode | <<name>> | Endless\*Test (waves, bosses, enemies, achievements, run summary) | Yes |
| Shard Space | <<name>> | ShardSpace\*Test, ShardWalletTest, ShardConverterTest | Yes |
| Skill tree | <<name>> | Skill\*Test | Yes |
| Story mode | <<name>> | Story\*Test | Yes, see [tutorial-testing.md](../tutorial-testing.md) |
| Superweapon | <<name>> | Superweapon\*Test | Yes |
| Challenges and rewards | <<name>> | Daily/Weekly/ChallengeRewards/LevelRewards tests | Yes, see [progression-testing.md](../progression-testing.md) |
| Items, loadout, profile | <<name>> | ItemLoadoutTest, ProfileIsolationTest, EffectIntegrationTest | Yes |
| Economy and currency (coins, night market, save file, difficulty) | <<name>> | New JUnit tests, see section 3 | Yes |

Tests in the subfolders `tests/endless`, `tests/engine`, `tests/item` and `tests/screen` belong to the matching feature area.

## 2. How it is tested

1. **Unit tests**: two kinds live in `tests/` and both run in GitHub Actions (`.github/workflows/ci.yml`) on every PR.
   - *Existing tests*: plain Java programs with their own `main()` and `check()` helper. CI compiles them with `javac -cp bin -d bin-tests $(find tests -name '*.java')` and runs each one with `java -cp bin-tests:bin:res <ClassName>`.
   - *JUnit tests* (JUnit 5, library added to the project): used for game logic that has no test yet, see section 3. CI runs them in a separate step, and plain-Java tests skip JUnit files.
2. **PR reviews**: every PR needs at least one approving review from a teammate before merging to `main`. Review links are collected in the test report.
3. **Static analysis (GOG-68)**: SpotBugs is run before and after fixes. The most serious findings are fixed, and the summary goes in the test report.
4. **Playthrough**: the team plays the game built from a pinned `main` commit (`<<commit>>`) and checks every feature area above. Each bug found becomes a Jira subtask (GOG-\*).

## 3. JUnit tests for code that has no test yet

The `tests/` folder does not cover every file in `src/`. Out of 182 classes in `src/`, about 60 are not mentioned by any test. We do **not** try to cover all of them. A class gets a JUnit test only if it passes both checks:

- It has **real game logic** (numbers, rules, saving/loading, random drops) that can break without a visible sign.
- It can run **without opening a window or playing sound**, so it works on the CI machine.

### Classes that get a JUnit test

| Class | What is checked | Needs setUp / tearDown? |
|---|---|---|
| `EconomyConfig` | Default coin drop chance (10%), night market discount (30%) and listing count (3) when no config file exists. A bad value in `economy.properties` falls back to the default. | Yes. It is a singleton and reads a file path from a system property, so each test must start clean. |
| `NightMarket` | Discount is applied correctly, the number of listings matches the config. | Yes. It has static state. |
| `SaveFile` | Save then load gives the same data. A missing or broken file does not crash. | Yes. It uses a temp file that must be deleted. |
| `StoryDifficulty` | `rebalance(level, settings)` returns the expected settings for each act. | No. It is a pure function. |
| `CoinPool`, `Coin` | Coins are reused from the pool, values are correct. | Setup only, to make a fresh pool. |
| `ItemInventory`, `ItemDropSystem` | Items are added and removed correctly, drops respect their rules. | Setup only. Add a test only if the class turns out to contain logic. |
| `MeteorSpawner` | Spawn counts and timing follow the difficulty. | Yes. It has static state. |

The list may shrink if a class turns out to be pure drawing code. Any change is noted in the test report.

### Classes that do NOT get a unit test

These are drawing, sound or menu code. A unit test would only check that nothing crashes, and the playthrough already covers them:

- Screens and panels: `*Screen`, `StoryPanel`, `StoryMenuPanel`, `ProfileMenuPanel`, `NameEntryPanel`
- Visual effects: `GhostTrail`, `GlitchEffect`, `DamageDimEffect`, `ScreenShake`, `Starfield`, `WarpIn`, `BulletTrail`, `Particle`, `PointsEffect`
- Sound: `JavaSoundBackend`, `SilentBackend`, `MenuSounds`, `PlayerSounds`, `ItemSounds`
- Story art and text: `StoryPortraits`, `StoryFont`, `StoryEmotions`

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
| JUnit tests | Every class in the section 3 table has a JUnit test that passes, or a written reason why it was left out. Tests leave no files behind and do not touch the real save. |
| PR reviews | Every merged PR has at least one approval. |
| Static analysis | No high-priority SpotBugs findings left unfixed. Before/after results are kept in the repo. |
| Playthrough | Each feature area works as intended, with no crash and no open blocker bug. |
| Bugs | Every bug is fixed, or closed as "won't fix" with a reason. |
