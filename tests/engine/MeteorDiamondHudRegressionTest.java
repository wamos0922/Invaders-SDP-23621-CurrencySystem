package engine;

import java.lang.reflect.Field;
import java.util.Random;
import entity.Bullet;
import entity.Meteor;
import entity.Ship;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-157: a caught meteor diamond showed 0 on the top counter until the
 * level or run ended. The counter now shows the wallet plus pending
 * diamonds. No setUp or tearDown: hudTotal is a pure function and each
 * test makes its own MeteorManager, without touching the save.
 */
final class MeteorDiamondHudRegressionTest {
    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;

    @Test void caughtDiamondCountsOnTheCounterStraightAway() throws Exception {
        // Arrange: a meteor mid-screen, as when the player shoots it.
        MeteorManager meteors = new MeteorManager(8, WIDTH, HEIGHT, 40);
        Meteor meteor = new Meteor(true, 100, WIDTH, 4000, 10, 10, 1, new Random(157));
        meteor.setPositionX(WIDTH / 2);
        Field field = MeteorManager.class.getDeclaredField("meteor");
        field.setAccessible(true);
        field.set(meteors, meteor);
        Bullet bullet = new Bullet(meteor.getPositionX() + Meteor.SIZE / 2,
                meteor.getPositionY() + Meteor.SIZE / 2, -6);

        // Act: shoot it, then fly the ship onto the falling diamond.
        assertTrue(meteors.tryHit(bullet), "Shooting the meteor bursts it");
        Ship ship = new Ship(meteor.getPositionX(), meteor.getPositionY());
        int pending = 0;
        for (int i = 0; i < 20 && pending == 0; i++)
            pending += meteors.update(ship, true);

        // Assert: 0 in the wallet + 1 caught shows 1, not 0.
        assertEquals(1, pending, "Caught diamond goes to pending");
        assertEquals(1, DiamondManager.hudTotal(0, pending));
        assertEquals(0, meteors.collectRemaining(), "Not given twice at level clear");
    }

    @Test void hudTotalAddsWalletAndPending() {
        assertEquals(15, DiamondManager.hudTotal(12, 3));
        assertEquals(5, DiamondManager.hudTotal(5, 0));
    }

    @Test void hudTotalIgnoresNegativePending() {
        assertEquals(5, DiamondManager.hudTotal(5, -2));
    }

    @Test void hudTotalCapsInsteadOfOverflowing() {
        assertEquals(Integer.MAX_VALUE, DiamondManager.hudTotal(Integer.MAX_VALUE, 10));
    }
}
