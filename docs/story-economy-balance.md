# Story economy balance (GOG-99)

## Goal

Story Mode prioritizes the narrative and progression; Endless Mode remains the
main repeatable diamond-farming mode. The old base reward equaled the level
number, which was excessive for a 40-level campaign.

## Base clear rewards (diamonds)

| Act | Rewards in level order | Act total | Cumulative |
| --- | --- | ---: | ---: |
| I (1-10) | 1, 1, 1, 1, 1, 1, 2, 2, 2, 4 | 16 | 16 |
| II (11-20) | 1, 1, 2, 2, 2, 2, 2, 2, 3, 5 | 22 | 38 |
| III (21-30) | 2, 2, 2, 2, 2, 3, 3, 3, 3, 6 | 28 | 66 |
| IV (31-40) | 2, 2, 3, 3, 3, 3, 3, 4, 4, 8 | 35 | 101 |

Base clear income: 101 diamonds instead of 820. With the existing one-time
Level 40 bonus (50 coins and 3 diamonds), a first full Story clear pays 104
guaranteed diamonds instead of 823 on the GOG-100 baseline, before optional
meteor rewards.

## Boss first-clear coin rewards

| Level | Bonus coins | Bonus diamonds |
| --- | ---: | ---: |
| 10 | 20 | 0 |
| 20 | 30 | 0 |
| 30 | 40 | 0 |
| 40 | 50 | 3 |

Total first-clear bonus coins: 140 (90 more than the GOG-100 baseline).
Normal coin drops are additional. No separate bonuses for levels 5, 15, 25
or 35. Boss bonuses use the existing per-profile ledger and are included
in the GOG-100 completion screen. Already claimed rewards are not paid
again or topped up retroactively. This helps players afford coin-only ships
without increasing the 104 guaranteed diamond total or changing Endless.

## Shop comparison

At normal prices, a basic skin costs 15 diamonds, Magnet Core and Time Crystal
cost 25 each, Cargo Pod costs 30 and Life Capsule costs 40. A stamina refill
costs 1 diamond. With no spending or meteor drops, a Story player can buy a
basic skin by level 10, and has 38 diamonds after level 20. All four gameplay
upgrades cost 120 diamonds together; a full Story clear alone does not cover
that price. Endless still gives the wave number in diamonds, so clearing waves
1-10 gives 55 before meteor rewards. Night Market discounts remain unchanged.

## Scope and verification

- Adjust the base Story diamond reward and chapter boss first-clear coins.
- Keep coin drops, meteor rewards, shop prices, first-clear ending bonus,
  stamina, achievements, and checkpoint/banking logic unchanged.
- Keep non-Story rewards and replay settlement behavior unchanged.
- Do not recalculate old balances, inventories, or saved pending rewards.
- `StoryLevelRewardsTest` verifies all 40 values, cumulative totals, invalid
  Story levels and the unchanged non-Story reward rule. Existing
  `LevelRewardsTest` covers all four first-clear bonuses, persisted claims and repeat-claim prevention.
- Manual acceptance: clear normal and boss levels; compare the results screen
  and wallet, resume a checkpoint, verify a replay doesn't bank diamonds,
  and finish an Endless run to confirm its existing payout. Verify Level 40
  pays the final bonus once after the ending. Balance targets are analytical;
  real playtesting is required to assess farming rates and difficulty.
