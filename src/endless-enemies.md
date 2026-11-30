# Standard enemy system, endless mode (GOG-124)

Every row of an endless wave is a random story enemy, from any act. Even
wave 1 can mix enemies from Earth, Jupiter, Saturn and deep space.

## How a wave is picked

1. The wave size, speed and shooting still come from `EndlessMode`
   (wave 1 is 5 x 3, growing to 7 x 5).
2. Each row picks a tier, then a random enemy from that tier. No enemy
   appears in two rows of the same wave.

| Tier | Enemies |
|---|---|
| Easy (no ability) | Overseer, Hunter Jet, Warden Bot, Crawler, Sentry Drone, Storm King, Cloud Ray, Ring Commander, Moonlet Pod, Star Eater, Nebula Wraith |
| Medium | Jelly, Beetle, Hex Sentinel, Orbit Fighter, Mite |
| Hard | Polar, Halo Lancer, Comet, Stinger |

| Wave | Easy | Medium | Hard |
|---|---|---|---|
| 1-3 | 100% | - | - |
| 4-9 | 75%, going down | 25%, +2.5% a wave | - |
| 10-19 | 45%, going down | 40% | 15%, +2.5% a wave |
| 20+ | 20% | 40% | 40% |

Repair Drone (AI Warship helper) and the Mite row filler are never
picked. A Mite row still gets its Star Eater filler between Mites.

## Code

- `engine/EndlessEnemies.java`: the tiers, the odds and `rowsFor`.
- `engine/EndlessMode.java`: `getSettings` sets the row types.
- `entity/EnemyType.java`: the 5 Act 1 enemies as types (Overseer to
  Sentry Drone), same sprites, colours and points as story Act 1. Story
  Act 1 is unchanged; it still picks these sprites by row.

## Testing

Compile `src` and `tests/EndlessEnemiesTest.java` into an isolated build
directory and run `EndlessEnemiesTest` with that directory and `res` on
the classpath. For manual testing start with `-Dgame.mode=endless`, or
choose Endless game on the title screen.
