# Boss enemy system, endless mode (GOG-125)

Every 10th endless wave (10, 20, 30...) is one of the story bosses of
Acts 1 to 3, with the same design and attacks, nerfed so endless can still
be grinded. The Act 4 AI Commander is the final boss, so it stays in story
mode only (GOG-152).

## Which boss

The bosses come from a shuffled deck. Waves 10, 20 and 30 use the AI
Warship, the Tempest Queen and the Ring Dreadnought in a random order, so
any of them can be the first boss. Waves 40 to 60 use a new shuffle, and
so on. A new deck never starts with the boss that just ended the last one,
so no boss comes twice in a row. Every endless run gets a new order.

## Nerf

| Boss | Story | Endless (cycle 1) |
|---|---|---|
| AI Warship | 15 HP, 4 drones, heal every 3 s | 9 HP, 2 drones, heal every 5 s |
| Tempest Queen | 15 HP, shield open 2 s / 1.5 s, no mob limit | 9 HP, shield open 3 s / 2 s, at most 6 mobs |
| Ring Dreadnought | 20 HP, fans of 3 per wing (every 1.2 s in phase 2), burst of 4, 5-pellet shotgun every 4 s | 12 HP, fans of 2 per wing drifting outwards (every 1.6 s), burst of 3, 3-pellet shotgun every 6 s |

The Ring Dreadnought's smallest gap between bullets at the player's row
goes from 42 px to 118 px for fans and from 154 px to 314 px for bursts
(the ship is 26 px wide).

Phase 2 still starts at half health. Each pass through the deck is a
cycle: waves 10-30 are cycle 1, 40-60 cycle 2, and so on. Every cycle after
the first adds 2 HP to each boss, up to its story health.

## Endless only

- HUD (GOG-139): the top-centre indicator shows "WAVE 12" instead of
  "LEVEL 12", and "WAVE 20 · BOSS" on a boss wave
  (`EndlessBosses.hudValue`). The number is green, and red on a boss
  wave.

- No black hole after the AI Warship; the run goes on.
- Free roam: flying into the boss or one of its helpers (drones, mobs)
  costs a life and sends the ship back, like ramming an enemy.
  The boss and helpers are not hurt.
- Daily and weekly challenges and story mode keep the full bosses.

## Code

- `engine/EndlessBosses.java`: the deck, cycles, health per cycle and
  `create(wave, width)`.
- AI Warship, Tempest Queen, Ring Dreadnought: `ENDLESS_*` constants and
  `makeEndless(cycle)`. The AI Commander has no endless settings.
- `screen/GameScreen.java`: spawns the endless boss, skips the black hole
  in endless, and the free roam crash check works on boss waves.
- `engine/EndlessMode.java`: a new run resets the deck.

## Wave banner and boss warning (GOG-138)

- Every wave's start countdown says "Wave 12" instead of "Level 12",
  then 3-2-1-GO as before.
- On a boss wave the first 2 s of the countdown are the story boss
  warning panel with the boss's name (e.g. RING DREADNOUGHT, from
  `EndlessBosses.bossName`), its alarm and a short screen shake; then
  3-2-1-GO and the boss flies in.

## Testing

Compile `src` and `tests/EndlessBossesTest.java` into an isolated build
directory and run `EndlessBossesTest` with that directory and `res` on the
classpath. For manual testing, start endless at a boss wave with
`-Dgame.mode=endless -Dgame.startLevel=10`. Add
`-Dendless.boss=RING_DREADNOUGHT` (or `AI_WARSHIP`, `TEMPEST_QUEEN`) to
always get that boss.
