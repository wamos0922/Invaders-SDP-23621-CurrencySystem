package endless;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import engine.EndlessMode;
import entity.Bullet;
import entity.Ship;
import entity.Ship.ShipType;

/** Regression checks for the Rapid Fire, Multiple Shot and Piercing Bullet cards. */
public final class EndlessOffensiveCardsTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition)
            throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        EndlessMode.setEnabled(true);
        freshRun();
        testRapidFire();
        freshRun();
        testMultipleShot();
        freshRun();
        testPiercingBullet();
        testArtwork();
        EndlessCardSelection.reset();
        EndlessMode.setEnabled(false);
        System.out.println("EndlessOffensiveCardsTest: " + checks
                + " checks passed");
    }

    private static void freshRun() {
        EndlessCardSelection.installForTesting(448, 520, 60,
                new EndlessCardSelection.SelectionOpener() {
                    @Override
                    public void open(final int width, final int height,
                            final int fps, final EndlessCardManager manager,
                            final List<EndlessCard> choices) {
                        // No screen is needed for these gameplay tests.
                    }
                });
    }

    private static void acquire(final String cardId) {
        EndlessCardManager manager = EndlessCardSelection.managerForTesting();
        for (int attempt = 0; attempt < 1000; attempt++) {
            List<EndlessCard> choices = manager.generateChoices();
            for (EndlessCard card : choices) {
                if (cardId.equals(card.getId())) {
                    check(manager.selectCard(cardId),
                            cardId + " should be selectable from its offer");
                    return;
                }
            }
        }
        throw new AssertionError("could not offer " + cardId);
    }

    private static void testRapidFire() {
        int[] percentages = {15, 40, 100};
        for (int level = 1; level <= 3; level++) {
            acquire(EndlessCardManager.RAPID_FIRE);
            Ship ship = new Ship(100, 400, ShipType.STANDARD);
            ship.setSkillBonuses(1.0, 1.0, 1.0, 1.0);
            int expected = (int) Math.round(750.0
                    / (1.0 + percentages[level - 1] / 100.0));
            check(ship.getShootingIntervalMillis() == expected,
                    "Rapid Fire level " + level + " interval should be "
                            + expected + " ms, got "
                            + ship.getShootingIntervalMillis());
        }
        check(EndlessCardManager.getCard(EndlessCardManager.RAPID_FIRE)
                .getLevelValue(1) == 15, "Rapid Fire I is +15%");
    }

    private static void testMultipleShot() {
        int[] counts = {3, 5, 7};
        for (int level = 1; level <= 3; level++) {
            acquire(EndlessCardManager.MULTIPLE_SHOT);
            Ship ship = new Ship(100, 400, ShipType.STANDARD);
            Set<Bullet> bullets = new HashSet<Bullet>();
            check(ship.shoot(bullets), "Multiple Shot volley should fire");
            check(bullets.size() == counts[level - 1],
                    "Multiple Shot level " + level + " should fire "
                            + counts[level - 1] + " bullets");
            List<Bullet> upgradedShot = ship.getLastShot();
            check(upgradedShot.size() == 1,
                    "only the middle Multiple Shot bullet gets normal upgrades");
            check(upgradedShot.get(0).getSpeedX() == 0,
                    "the upgradeable bullet must be the straight middle bullet");
            int left = 0;
            int right = 0;
            for (Bullet bullet : bullets) {
                if (bullet.getSpeedX() < 0) left++;
                if (bullet.getSpeedX() > 0) right++;
            }
            check(left == counts[level - 1] / 2
                            && right == counts[level - 1] / 2,
                    "Multiple Shot spread must be symmetric");
        }
    }

    private static void testPiercingBullet() throws InterruptedException {
        int[] counts = {1, 2, 4};
        for (int level = 1; level <= 3; level++) {
            acquire(EndlessCardManager.PIERCING_BULLET);
            Ship ship = new Ship(100, 400, ShipType.STANDARD);
            Set<Bullet> firstVolley = new HashSet<Bullet>();
            check(ship.shoot(firstVolley), "normal shooting remains available");
            check(countPiercing(firstVolley) == 0,
                    "Piercing Bullet must wait for its 2-second interval");

            Thread.sleep(2050L);
            Set<Bullet> secondVolley = new HashSet<Bullet>();
            check(ship.shoot(secondVolley),
                    "normal shooting continues with the piercing attack");
            check(countPiercing(secondVolley) == counts[level - 1],
                    "Piercing Bullet level " + level + " should add "
                            + counts[level - 1] + " piercing projectiles");
            check(ship.getLastShot().size() == 1,
                    "separate piercing projectiles must not enter normal upgrades");
            for (Bullet bullet : secondVolley) {
                if (bullet.getPierce() > 0)
                    check(bullet.getSpeed() == -6,
                            "Piercing Bullet uses its own base speed");
            }
        }
        check(EndlessCardManager.getCard(
                EndlessCardManager.PIERCING_BULLET).getLevelValue(2) == 2,
                "Piercing Bullet II adds two projectiles");
    }

    private static int countPiercing(final Set<Bullet> bullets) {
        int count = 0;
        for (Bullet bullet : bullets)
            if (bullet.getPierce() > 0)
                count++;
        return count;
    }

    private static void testArtwork() {
        String[] ids = {
            EndlessCardManager.RAPID_FIRE,
            EndlessCardManager.MULTIPLE_SHOT,
            EndlessCardManager.PIERCING_BULLET
        };
        for (String id : ids) {
            for (int level = 1; level <= 3; level++) {
                check(EndlessCardVisuals.cardArt(id, level) != null,
                        id + " level " + level + " artwork should load");
            }
        }
    }
}
