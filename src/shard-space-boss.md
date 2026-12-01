# Shard Space boss, the Shard Guardian (GOG-107)

One crystal ship ends every Shard Space run (`engine.ShardSpaceBosses`
returns her for every mode). She is tinted with the mode's rarity colour
and gets stronger with the rarity. 80 x 48 px on screen. Every tunable
number is a constant at the top of `entity/ShardSpaceBoss.java`.

## Tiers

| Mode | HP | Volley | Extra | Unique attack |
| --- | --- | --- | --- | --- |
| Common | 12 | 1 slow aimed bullet | | Shard Rain |
| Rare | 16 | 2-bullet spread | | Ricochet Shard |
| Epic | 20 | 3-bullet spread | moves faster | Prism Clones |
| Legendary | 25 | 3-bullet spread + aimed shot | phase 2 at half HP | Crystal Cage |
| Mythic | 30 | 5-bullet spread + aimed shot | phase 2, 2 drones | Shatter Warp |

After the level's start countdown, "WARNING: SHARD GUARDIAN" and the tier
show for 2 s; she is hidden and can't be hit. Then she drifts left and
right and fires volleys. Her unique attack comes 2.5 s after she appears,
then 6.5 s after each one ends (each tier has only its own).

- **Shard Rain:** 5 glints flash along the top for 0.6 s, then a crystal
  drops straight down from each.
- **Ricochet Shard:** a big crystal zig-zags down, bouncing off the side
  walls. One hit at most.
- **Prism Clones (6 s):** she splits into 3 copies that slide 120 px apart.
  The 2 decoys fire too and shatter in one hit; only the real one takes
  damage. Her core glints every second. Decoys left at the end vanish.
- **Crystal Cage:** crystal walls slide in from both sides (1 s), leave a
  100 px gap in the middle for 3 s, then shatter. One hit at most.
- **Shatter Warp:** a dotted path and her new spot show for 0.6 s, then
  she bursts into a stream of 12 shards that swoops down to the player's
  row and up to the new spot, where she reforms. She can't be hit while
  shattered. One hit at most.

**Phase 2** (Legendary, Mythic; half HP): she flashes, volleys and her
unique attack come 30% more often. Mythic calls 2 shard drones (2 hits
each) that hover beside her and fire straight down every 1.8 s.

Points: 100 per hit (+50 per tier), destroying her +1000 x (tier + 1).
Her drones die with her (no points). Bullets fly through the gaps in her
art. Pause and item freeze stop her clock.

## Testing

`tests/ShardSpaceBossTest.java` checks the tier table, every unique attack,
phase 2, drones, pause and freeze, the pixel hitbox, drawing, and that
GameScreen uses her on the Shard Space boss stage (story levels keep their
bosses). Higher modes open only after 5 clears of the one before, so test
with a fresh profile, or start the boss stage from code with
`ShardSpace.setActiveMode(mode)` and a `GameScreen` at level act x 10.
