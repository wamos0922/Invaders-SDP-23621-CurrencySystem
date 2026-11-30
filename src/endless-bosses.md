# Boss enemy system, endless mode (GOG-125)

Every 10th endless wave (10, 20, 30...) is one of the four story bosses,
with the same design and attacks, nerfed so endless can still be grinded.

## Which boss

The bosses come from a shuffled deck. Waves 10, 20, 30 and 40 use all four
in a random order, so the Act 4 AI Commander can be the first boss. Waves
50 to 80 use a new shuffle, and so on. A new deck never starts with the
boss that just ended the last one, so no boss comes twice in a row. Every
endless run gets a new order.

## Nerf

| Boss | Story | Endless (cycle 1) |
|---|---|---|
| AI Warship | 15 HP, 4 drones, heal every 3 s | 9 HP, 2 drones, heal every 5 s |
| Tempest Queen | 15 HP, shield open 2 s / 1.5 s, no mob limit | 9 HP, shield open 3 s / 2 s, at most 6 mobs |
| Ring Dreadnought | 20 HP, fans of 3 per wing (every 1.2 s in phase 2), burst of 4, 5-pellet shotgun every 4 s | 12 HP, fans of 2 per wing drifting outwards (every 1.6 s), burst of 3, 3-pellet shotgun every 6 s |
| AI Commander | 30 HP, turret volleys of 3 at speed 4, eye streams of 4 at speed 6, barrage gaps 15, 10, 5, then 3 s | 18 HP, turret volleys of 2 at speed 3 every 1.8 s (story 1.1 s), eye streams of 2 at speed 4, barrage every 15 s that can be dodged, easier shockwave (see below) |

The Ring Dreadnought's smallest gap between bullets at the player's row
goes from 42 px to 118 px for fans and from 154 px to 314 px for bursts
(the ship is 26 px wide).

The AI Commander's missile barrage can't be dodged in story. In endless
it can: only 4 of the 6 fighters fire, 1 missile each (4 instead of 12),
they fall in 2.4 s instead of 0.8 s, and only a ship under a landing
missile is hit. The lanes between landing spots are 114 px wide (the ship
is 26 px). A fighter shot down before launch fires no missile, opening a
wider gap.

Its phase 1 halo shockwave is easier too: the gap is 112 px instead of
56 px, the halo glows 0.9 s instead of 0.6 s before it drops, and it falls
in 2.4 s instead of 1.4 s. The phase 2 shard shockwave is unchanged.

Phase 2 still starts at half health. Each pass through the deck is a
cycle: waves 10-40 are cycle 1, 50-80 cycle 2, and so on. Every cycle after
the first adds 2 HP to each boss, up to its story health.

## Endless only

- No black hole after the AI Warship; the run goes on.
- Free roam: flying into the boss or one of its helpers (drones, mobs,
  escorts) costs a life and sends the ship back, like ramming an enemy.
  The boss and helpers are not hurt.
- Daily and weekly challenges and story mode keep the full bosses.

## Code

- `engine/EndlessBosses.java`: the deck, cycles, health per cycle and
  `create(wave, width)`.
- Each boss: `ENDLESS_*` constants and `makeEndless(cycle)`.
- `screen/GameScreen.java`: spawns the endless boss, skips the black hole
  in endless, and the free roam crash check works on boss waves.
- `engine/EndlessMode.java`: a new run resets the deck.

## Testing

Compile `src` and `tests/EndlessBossesTest.java` into an isolated build
directory and run `EndlessBossesTest` with that directory and `res` on the
classpath. For manual testing, start endless at a boss wave with
`-Dgame.mode=endless -Dgame.startLevel=10`. Add `-Dendless.boss=AI_COMMANDER`
(or `AI_WARSHIP`, `TEMPEST_QUEEN`, `RING_DREADNOUGHT`) to always get that
boss, and `-Dcommander.phase2=true` to start the AI Commander in phase 2.
