import java.lang.reflect.Field;
import java.util.Random;

import engine.Core;
import engine.DiamondManager;
import engine.MeteorManager;
import entity.Bullet;
import entity.Meteor;
import entity.Ship;

/**
 * Standalone checks for the meteor diamond HUD fix (GOG-157): a caught
 * meteor diamond counts on the top diamond counter during the level, not
 * only after it is banked.
 */
public final class MeteorDiamondHudTest {
    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        hudTotal();
        caughtDiamondCounts();
        System.out.println("PASS: " + checks + " checks");
    }

    /** The counter shows the wallet plus the diamonds not banked yet. */
    private static void hudTotal() {
        check(DiamondManager.hudTotal(0, 1) == 1, "0 in the wallet + 1 caught shows 1");
        check(DiamondManager.hudTotal(12, 3) == 15, "Wallet 12 + 3 pending shows 15");
        check(DiamondManager.hudTotal(5, 0) == 5, "Nothing pending shows the wallet");
        check(DiamondManager.hudTotal(5, -2) == 5, "Negative pending is ignored");
        check(DiamondManager.hudTotal(Integer.MAX_VALUE, 10) == Integer.MAX_VALUE,
                "Capped instead of overflowing");
    }

    /** Shoot the meteor, catch its diamond: it goes to pending, so the HUD counts it. */
    private static void caughtDiamondCounts() throws Exception {
        MeteorManager meteors = new MeteorManager(1, WIDTH, HEIGHT, 40);
        Meteor meteor = new Meteor(true, 100, WIDTH, 4000, 10, 10, 1, new Random(157));
        meteor.setPositionX(WIDTH / 2); // mid-screen, as when the player shoots it
        Field field = MeteorManager.class.getDeclaredField("meteor");
        field.setAccessible(true);
        field.set(meteors, meteor);

        Bullet bullet = new Bullet(meteor.getPositionX() + Meteor.SIZE / 2,
                meteor.getPositionY() + Meteor.SIZE / 2, -6);
        check(meteors.tryHit(bullet), "Shooting the meteor bursts it");

        // Put the ship on the falling diamond so it is caught.
        Ship ship = new Ship(meteor.getPositionX(), meteor.getPositionY());
        int pending = 0;
        for (int i = 0; i < 20 && pending == 0; i++)
            pending += meteors.update(ship, true);
        check(pending == 1, "Caught diamond adds 1 to pending, got " + pending);
        check(DiamondManager.hudTotal(0, pending) == 1,
                "Counter shows 1 straight after catching, not 0");
        check(meteors.collectRemaining() == 0, "Caught diamond is not given twice");
    }
}
