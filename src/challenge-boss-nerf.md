# Challenge boss nerf (GOG-47)

The daily and weekly challenges throw story bosses at players who may not
have reached them in story mode, so the bosses are weaker there.

## Which bosses

Only the Act 1-3 bosses: the AI Warship, the Tempest Queen and the Ring
Dreadnought. The Act 4 AI Commander is the final boss and stays in story
mode. Act 4 levels can still be wave stages.

The boss is a surprise: the Challenge menu shows "??? boss", and every
attempt picks the boss again at random
(`DailyChallenge.withRandomBosses`). The daily's boss is one of the three;
the weekly's two bosses are always two different ones. A boss stage is
played as its boss's story level, so the background and music match the
boss. The log says which bosses an attempt got.

## Nerf

Active while a daily or weekly challenge runs (`DailyChallenge.isRunning()`).
All numbers are in `entity/BossNerf.java`; each boss reads them in its
constructor.

| What | Change |
|---|---|
| Health | x 0.5, rounded up; phase 2 at half of that |
| Time between attacks | x 2 (half as many shots) |
| Bullet speed | x 0.75, rounded |

| Boss | Health | Attacks | Bullet speed |
|---|---|---|---|
| AI Warship | 15 -> 8 | aimed shots 1.2 s -> 2.4 s; 2 healing drones instead of 4 | 5 -> 4 |
| Tempest Queen | 15 -> 8 | shots 1 s / 0.5 s -> 2 s / 1 s, mob shots 1.5-2.5 s -> 3-5 s; shield up 4 s -> 2 s, down 2 s / 1.5 s -> 4 s / 3 s | 5 -> 4 |
| Ring Dreadnought | 20 -> 10 | fans 2 s / 1.2 s -> 4 s / 2.4 s, burst 3 s -> 6 s, swoop 4 s -> 8 s | fans 4 -> 3, burst 3 -> 2, shotgun 5 -> 4 |

The Tempest Queen's gas shield is up (she can't be hurt) half as long and
down (she can be hit) twice as long, so the fight is shorter. Not changed:
the AI Warship's drones still heal every 3 s. Story mode and endless
(GOG-125) are unchanged. Shard Space has its own boss, which doesn't read the nerf.

## Also in challenges

- The weekly no longer gives a life back before the first boss; that was
  only there until the bosses were nerfed.
- No black hole after the AI Warship; the run goes on.

## Testing

Run `tests/BossNerfTest`: with `DailyChallenge.setRunning(true)` each boss
has the nerfed numbers, with `false` the story ones. `DailyChallengeTest`
and `WeeklyChallengeTest` check that no challenge has an Act 4 boss. In
game: Play -> Challenge -> Daily or Weekly.
