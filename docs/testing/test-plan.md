\# Test Plan



Written before the playthrough, for the 8 Dec evaluation. Results are recorded in \[test-report.md](test-report.md).



\## 1. What is tested



| Feature area | Owner | Unit tests (`tests/`) | Playthrough |

|---|---|---|---|

| Enemies (Act 2-4, two-hit, AI commander/warship) | <<name>> | Act2/3/4EnemyTest, TwoHitEnemyTest, AICommanderTest, AIWarshipTest | Yes |

| Bosses (mid, final, Ring Dreadnought, Tempest Queen, nerfs) | <<name>> | FinalBossAttackTest, RingDreadnoughtTest, TempestQueenTest, BossNerfTest | Yes, see \[boss-testing.md](../boss-testing.md) |

| Endless mode | <<name>> | Endless\*Test (waves, bosses, enemies, achievements, run summary) | Yes |

| Shard Space | <<name>> | ShardSpace\*Test, ShardWalletTest, ShardConverterTest | Yes |

| Skill tree | <<name>> | Skill\*Test | Yes |

| Story mode | <<name>> | Story\*Test | Yes, see \[tutorial-testing.md](../tutorial-testing.md) |

| Superweapon | <<name>> | Superweapon\*Test | Yes |

| Challenges and rewards | <<name>> | Daily/Weekly/ChallengeRewards/LevelRewards tests | Yes, see \[progression-testing.md](../progression-testing.md) |

| Items, loadout, profile | <<name>> | ItemLoadoutTest, ProfileIsolationTest, EffectIntegrationTest | Yes |



Tests in the subfolders `tests/endless`, `tests/engine`, `tests/item` and `tests/screen` belong to the matching feature area.



\## 2. How it is tested



1\. \*\*Unit tests\*\*: JUnit tests in `tests/`, run automatically by GitHub Actions (`.github/workflows/ci.yml`) on every PR. Command run by CI: `<<command from ci.yml>>`.

2\. \*\*PR reviews\*\*: every PR needs at least one approving review from a teammate before merging to `main`. Review links are collected in the test report.

3\. \*\*Static analysis (GOG-68)\*\*: SpotBugs is run before and after fixes. The most serious findings are fixed, and the summary goes in the test report.

4\. \*\*Playthrough\*\*: the team plays the game built from a pinned `main` commit (`<<commit>>`) and checks every feature area above. Each bug found becomes a Jira subtask (GOG-\*).



\## 3. What counts as a pass



| Check | Pass |

|---|---|

| Unit tests | All non-skipped tests pass in CI on `main`. Every skipped test has a written reason. |

| PR reviews | Every merged PR has at least one approval. |

| Static analysis | No high-priority SpotBugs findings left unfixed. Before/after results are kept in the repo. |

| Playthrough | Each feature area works as intended, with no crash and no open blocker bug. |

| Bugs | Every bug is fixed, or closed as "won't fix" with a reason. |

