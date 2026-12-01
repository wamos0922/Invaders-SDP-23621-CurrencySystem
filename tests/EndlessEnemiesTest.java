import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import engine.Core;
import engine.EndlessMode;
import engine.GameSettings;
import entity.EnemyShip;
import entity.EnemyShipFormation;
import entity.EnemyType;

/** Standalone checks for the endless random row enemies (GOG-124). */
public final class EndlessEnemiesTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static List<EnemyType> tier(String name) throws Exception {
        Field field = Class.forName("engine.EndlessEnemies")
                .getDeclaredField(name);
        field.setAccessible(true);
        return (List<EnemyType>) field.get(null);
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        List<EnemyType> easy = tier("EASY");
        List<EnemyType> medium = tier("MEDIUM");
        List<EnemyType> hard = tier("HARD");

        tiersHoldEveryStoryEnemyOnce(easy, medium, hard);
        wavesUnlockHarderTiers(easy, medium, hard);
        rowsNeverRepeatInAWave();
        settingsCarryOneTypePerRow();
        formationsBuildWithEveryEnemy();
        System.out.println("PASS: " + checks + " checks");
    }

    /** Every story enemy is in exactly one tier; boss helpers are not. */
    private static void tiersHoldEveryStoryEnemyOnce(List<EnemyType> easy,
            List<EnemyType> medium, List<EnemyType> hard) {
        List<EnemyType> all = new ArrayList<EnemyType>(easy);
        all.addAll(medium);
        all.addAll(hard);
        check(all.size() == new HashSet<EnemyType>(all).size(),
                "No enemy is in two tiers");
        Set<EnemyType> expected = EnumSet.allOf(EnemyType.class);
        expected.remove(EnemyType.NORMAL);
        expected.remove(EnemyType.REPAIR_DRONE);
        // Shard Space enemies (GOG-108) are only in Shard Space.
        expected.removeAll(EnumSet.of(EnemyType.SHARDLING, EnemyType.PRISM,
                EnemyType.GEODE, EnemyType.SHARDLET));
        check(new HashSet<EnemyType>(all).equals(expected),
                "Tiers hold every story enemy but Normal, Repair Drone and Shard Space's");
        check(all.size() == 20, "20 enemies in the random list");
        for (EnemyType type : easy)
            check(!type.hasAbility(), type + " in Easy has no ability");
        for (EnemyType type : medium)
            check(type.hasAbility(), type + " in Medium has an ability");
        for (EnemyType type : hard)
            check(type.hasAbility(), type + " in Hard has an ability");
        for (EnemyType type : new EnemyType[] {EnemyType.OVERSEER,
                EnemyType.HUNTER_JET, EnemyType.WARDEN_BOT,
                EnemyType.CRAWLER, EnemyType.SENTRY_DRONE})
            check(easy.contains(type), "Act 1 " + type + " is in Easy");
    }

    /** Waves 1-3 easy only, hard from wave 10, odds capped from wave 20. */
    private static void wavesUnlockHarderTiers(List<EnemyType> easy,
            List<EnemyType> medium, List<EnemyType> hard) {
        Random random = new Random(124);
        for (int wave = 1; wave <= 40; wave++) {
            int[] seen = new int[3];
            for (int run = 0; run < 400; run++) {
                GameSettings settings = EndlessMode.getSettings(wave, random);
                for (int row = 0; row < settings.getFormationHeight(); row++) {
                    EnemyType type = settings.getRowType(row);
                    seen[easy.contains(type) ? 0
                            : medium.contains(type) ? 1 : 2]++;
                }
            }
            if (wave < 4) {
                check(seen[1] == 0 && seen[2] == 0,
                        "Wave " + wave + " has only easy enemies");
            } else if (wave < 10) {
                check(seen[1] > 0, "Wave " + wave + " can have medium enemies");
                check(seen[2] == 0, "Wave " + wave + " has no hard enemies");
            } else {
                check(seen[1] > 0 && seen[2] > 0,
                        "Wave " + wave + " can have medium and hard enemies");
            }
            int total = seen[0] + seen[1] + seen[2];
            if (wave >= 20) {
                // 40% hard and 40% medium, give or take the fallback when a
                // tier runs out within one wave.
                check(Math.abs(seen[2] / (double) total - 0.40) < 0.06,
                        "Wave " + wave + " is about 40% hard: "
                        + seen[2] / (double) total);
                check(seen[0] / (double) total < 0.30,
                        "Wave " + wave + " is mostly not easy");
            }
        }
    }

    /** No enemy shows up in two rows of one wave. */
    private static void rowsNeverRepeatInAWave() {
        Random random = new Random(7);
        for (int wave = 1; wave <= 60; wave++)
            for (int run = 0; run < 200; run++) {
                GameSettings settings = EndlessMode.getSettings(wave, random);
                Set<EnemyType> rows = new HashSet<EnemyType>();
                for (int row = 0; row < settings.getFormationHeight(); row++)
                    rows.add(settings.getRowType(row));
                check(rows.size() == settings.getFormationHeight(),
                        "Wave " + wave + " repeats an enemy: " + rows);
            }
    }

    /** Endless settings set a story enemy on every row. */
    private static void settingsCarryOneTypePerRow() {
        for (int wave = 1; wave <= 30; wave++) {
            GameSettings settings = EndlessMode.getSettings(wave);
            for (int row = 0; row < settings.getFormationHeight(); row++) {
                EnemyType type = settings.getRowType(row);
                check(type != EnemyType.NORMAL
                        && type != EnemyType.REPAIR_DRONE,
                        "Wave " + wave + " row " + row + " is a story enemy");
            }
        }
    }

    /** A formation builds with every enemy, with the right look and points. */
    private static void formationsBuildWithEveryEnemy() throws Exception {
        List<EnemyType> all = new ArrayList<EnemyType>(tier("EASY"));
        all.addAll(tier("MEDIUM"));
        all.addAll(tier("HARD"));
        for (int start = 0; start < all.size(); start += 5) {
            List<EnemyType> rows = all.subList(start,
                    Math.min(start + 5, all.size()));
            GameSettings settings = new GameSettings(7, rows.size(), 60,
                    2000).withRowTypes(rows.toArray(new EnemyType[0]));
            EnemyShipFormation formation = new EnemyShipFormation(settings);
            int ships = 0;
            for (EnemyShip ship : formation) {
                ships++;
                EnemyType type = ship.getType();
                check(rows.contains(type)
                        || type == EnemyType.MITE_ROW_FILLER,
                        "Ship is one of the row enemies: " + type);
                check(ship.getPointValue() == type.getPointValue(),
                        type + " gives its own points");
                check(ship.getSpriteType() == type.getFrameA(),
                        type + " starts on its own sprite");
            }
            check(ships == 7 * rows.size(), "Every slot has a ship");
        }
        // Act 1 enemies keep their story colours and points.
        check(EnemyType.OVERSEER.getColor().equals(EnemyShip.EARTH_CLOUD)
                && EnemyType.OVERSEER.getPointValue() == 50,
                "Overseer keeps earth-cloud and 50 points");
        check(EnemyType.SENTRY_DRONE.getColor().equals(EnemyShip.EARTH_OCEAN)
                && EnemyType.SENTRY_DRONE.getPointValue() == 10,
                "Sentry Drone keeps earth-ocean and 10 points");
    }
}
