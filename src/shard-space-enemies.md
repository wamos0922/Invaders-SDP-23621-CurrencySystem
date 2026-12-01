# Shard Space small enemies (GOG-108)

Every wave of a Shard Space run uses crystal enemies
(`engine.ShardSpaceEnemies`). A wave keeps its story level's size, speed,
fire rate and tactics; only the enemies change. They are tinted with the
mode's rarity colour, like the Shard Guardian.

| Enemy | Rows | Points | Ability |
| --- | --- | --- | --- |
| Shardling | front half | 10 | none |
| Prism | top half (top row below Epic) | 20 | none |
| Geode | top row, Epic and up | 30 | splits into 2 Shardlets when it dies |
| Shardlet | where a Geode was | 10 | none, 16 x 12 px |

Each tier above Common adds 2 two-hit enemies (yellow until hit) on top of
the wave's own, keeping at least one ordinary enemy. Shardlets take over as
their column's shooter, and the wave ends only once they are gone too.

Sprites are in `res/graphics` (Shard Space section) and `DrawManager`.
Story and endless waves never use these enemies.
`tests/ShardSpaceEnemiesTest.java` checks all of this.
