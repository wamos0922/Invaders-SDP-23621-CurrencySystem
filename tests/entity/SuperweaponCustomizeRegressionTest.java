package entity;

import engine.WarpIn;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-170: equipment and respawn cosmetics in the second Level 40 encounter. */
final class SuperweaponCustomizeRegressionTest {
    private static final int WIDTH = 448, HEIGHT = 720, DROP_X = 32;
    private static final long TIME_CRYSTAL_MS = 3000L;
    private static final int EXTRA_FRAMES = 180;

    private static SuperweaponFight fight(boolean magnet, long extraMillis) throws Exception {
        SuperweaponFight fight = new SuperweaponFight(WIDTH, HEIGHT, false, 170L);
        fight.setAutomatic(false);
        fight.setAutomaticPickups(false);
        // On the RED revision the encounter ignores both equipment items.
        optionalCall(fight, "configurePickupEquipment",
                new Class<?>[]{boolean.class, long.class}, magnet, extraMillis);
        return fight;
    }

    /** The RED patch compiles against the original implementation; missing APIs use its old behavior. */
    private static Object optionalCall(Object target, String name, Class<?>[] types, Object... args)
            throws Exception {
        Method method;
        try {
            method = target.getClass().getMethod(name, types);
        } catch (NoSuchMethodException beforeFix) {
            return null;
        }
        return method.invoke(target, args);
    }

    private static void advance(SuperweaponFight fight, int frames) {
        for (int i = 0; i < frames; i++) fight.tick(0, false);
    }

    /** Drop far from the ship, advance only until landing, and ensure there is no midair auto-pickup. */
    private static void land(SuperweaponFight fight, SuperweaponFight.PowerUp type) {
        assertTrue(fight.dropForDeveloper(type, DROP_X));
        double floor = fight.getPlayerY() + SuperweaponFight.PLAYER_HEIGHT - 9;
        int ticks = 0;
        while (fight.getPickup() != null && fight.getPickup().y < floor && ticks++ < 600) {
            boolean stillAirborne = fight.getPickup().y + 2.2 < floor;
            fight.tick(0, false);
            if (stillAirborne) {
                assertNotNull(fight.getPickup(), "Magnet must wait until landing");
                assertFalse(fight.isPowerActive(type));
            }
        }
        assertTrue(ticks < 600, "Pickup did not land");
    }

    private static void collectManually(SuperweaponFight fight, SuperweaponFight.PowerUp type) {
        land(fight, type);
        assertNotNull(fight.getPickup(), "Without Magnet the pickup must remain on the ground");
        assertFalse(fight.isPowerActive(type));
        fight.setPlayerX(DROP_X - SuperweaponFight.PLAYER_WIDTH / 2);
        fight.tick(0, false);
        assertNull(fight.getPickup());
        assertTrue(fight.isPowerActive(type));
    }

    @ParameterizedTest(name = "Magnet auto-collects {0} on landing")
    @EnumSource(SuperweaponFight.PowerUp.class)
    void magnetCollectsEveryExclusivePowerUp(SuperweaponFight.PowerUp type) throws Exception {
        SuperweaponFight fight = fight(true, 0);
        int initialX = fight.getPlayerX();
        land(fight, type);
        assertNull(fight.getPickup(), "Magnet failed to collect " + type);
        assertTrue(fight.isPowerActive(type));
        assertEquals(initialX, fight.getPlayerX(), "Magnet must not move the ship");
        if (type == SuperweaponFight.PowerUp.SUPPORT) assertEquals(3, fight.getAllies().size());
        else assertEquals(type.duration, fight.getPowerFramesRemaining(type));
    }

    @ParameterizedTest(name = "Without Magnet {0} needs contact")
    @EnumSource(SuperweaponFight.PowerUp.class)
    void withoutMagnetEveryPowerUpStillRequiresContact(SuperweaponFight.PowerUp type) throws Exception {
        SuperweaponFight fight = fight(false, 0);
        collectManually(fight, type);
        if (type == SuperweaponFight.PowerUp.SUPPORT) assertEquals(3, fight.getAllies().size());
        else assertEquals(type.duration, fight.getPowerFramesRemaining(type));
    }

    @Test
    void uncollectedPowerUpStillExpiresAtOriginalDeadline() throws Exception {
        SuperweaponFight fight = fight(false, 0);
        land(fight, SuperweaponFight.PowerUp.SHIELD);
        advance(fight, SuperweaponFight.PICKUP_GROUND_FRAMES - 1);
        assertNotNull(fight.getPickup());
        fight.tick(0, false);
        assertNull(fight.getPickup());
        assertFalse(fight.isPowerActive(SuperweaponFight.PowerUp.SHIELD));
    }

    @ParameterizedTest(name = "Time Crystal extends {0} by 180 frames")
    @EnumSource(value = SuperweaponFight.PowerUp.class, names = "SUPPORT", mode = EnumSource.Mode.EXCLUDE)
    void timeCrystalExtendsTimedPowerUpsAndExpiresCorrectly(SuperweaponFight.PowerUp type) throws Exception {
        SuperweaponFight fight = fight(false, TIME_CRYSTAL_MS);
        collectManually(fight, type);
        int expected = type.duration + EXTRA_FRAMES;
        assertEquals(expected, fight.getPowerFramesRemaining(type));
        advance(fight, expected - 1);
        assertTrue(fight.isPowerActive(type));
        assertEquals(1, fight.getPowerFramesRemaining(type));
        fight.tick(0, false);
        assertFalse(fight.isPowerActive(type));
    }

    @Test
    void timeCrystalDoesNotChangeUntimedAlliedBackup() throws Exception {
        SuperweaponFight fight = fight(false, TIME_CRYSTAL_MS);
        collectManually(fight, SuperweaponFight.PowerUp.SUPPORT);
        assertEquals(3, fight.getAllies().size());
        assertEquals(0, fight.getPowerFramesRemaining(SuperweaponFight.PowerUp.SUPPORT));
    }

    @Test
    void timeCrystalUsesConfiguredDurationAndHudBarStaysWithinItsSlot() throws Exception {
        SuperweaponFight fight = fight(false, 1500L);
        SuperweaponFight.PowerUp type = SuperweaponFight.PowerUp.EXPLOSIVE;
        collectManually(fight, type);
        assertEquals(type.duration + 90, fight.getPowerFramesRemaining(type));
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try { fight.draw(g); } finally { g.dispose(); }
        assertEquals(type.color.getRGB(), image.getRGB(17, HEIGHT - 3));
        assertEquals(0, image.getRGB(18, HEIGHT - 3), "Duration bar must not overflow");
    }

    private static void startWarp(WarpIn warp, int frame) throws Exception {
        optionalCall(warp, "startSuperweaponRecovery", new Class<?>[]{int.class, int.class},
                frame, SuperweaponFight.PLAYER_INVULNERABILITY);
    }

    private static boolean updateWarp(WarpIn warp, int frame) throws Exception {
        return Boolean.TRUE.equals(optionalCall(warp, "updateSuperweaponRecovery",
                new Class<?>[]{int.class}, frame));
    }

    @Test
    void warpUsesCombatFramesAndNeverHidesVulnerableShip() throws Exception {
        WarpIn warp = new WarpIn();
        int hitFrame = 100;
        startWarp(warp, hitFrame);
        assertFalse(updateWarp(warp, hitFrame));
        assertTrue(updateWarp(warp, hitFrame + 40), "Recovery warp should hide the ship before impact");
        assertTrue(updateWarp(warp, hitFrame + 40), "Repeated combat frame must not advance the effect");
        assertFalse(warp.takeImpact());
        assertTrue(updateWarp(warp, hitFrame + 59));
        assertFalse(updateWarp(warp, hitFrame + 60), "Ship must be visible when recovery ends");
        assertTrue(warp.takeImpact(), "Impact must occur at the recovery boundary");
        assertFalse(warp.takeImpact(), "Impact must only be reported once");
        assertFalse(updateWarp(warp, hitFrame + 90));
    }

    @Test
    void warpDrawsDuringRecoveryAndResetsBetweenEncounters() throws Exception {
        WarpIn warp = new WarpIn();
        startWarp(warp, 100);
        updateWarp(warp, 145);
        Ship ship = new Ship(200, HEIGHT - 30);
        boolean[][] mask = new boolean[13][8];
        for (boolean[] column : mask) java.util.Arrays.fill(column, true);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try { warp.draw(g, mask, ship, Color.GREEN, 40); } finally { g.dispose(); }
        boolean visible = false;
        for (int y = 0; y < HEIGHT && !visible; y++) {
            for (int x = 0; x < WIDTH && !visible; x++) visible = image.getRGB(x, y) != 0;
        }
        assertTrue(visible, "Purchased Warp In should render during Superweapon recovery");
        optionalCall(warp, "resetForSuperweapon", new Class<?>[0]);
        assertFalse(updateWarp(warp, 145));
        assertFalse(warp.takeImpact());
    }

    @Test
    void noWarpIsScheduledBeforeALifeLoss() throws Exception {
        WarpIn warp = new WarpIn();
        assertFalse(updateWarp(warp, 150));
        assertFalse(warp.takeImpact());
    }
}
