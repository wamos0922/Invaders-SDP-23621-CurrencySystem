package item;

import entity.Entity;
import java.awt.Color;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import item.ItemAPI.*;

/** GOG-167: verify real effect and drop state without sleeping or touching player saves. */
final class ItemTimerRegressionTest {
    @TempDir Path temp;
    private ItemSystem items;
    private Entity ship;
    private Field lastUpdate;
    private String oldSave, oldBalance;

    @BeforeEach
    void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        oldBalance = System.getProperty(ItemBalance.PATH_PROPERTY);
        System.setProperty("game.saveDirectory", temp.toString());
        Path balance = Files.writeString(temp.resolve("balance.properties"), "");
        System.setProperty(ItemBalance.PATH_PROPERTY, balance.toString());
        ItemSystem.clearProfileCache();
        ItemSystem.setRunEquipment(List.of());
        Constructor<ItemSystem> constructor = ItemSystem.class.getDeclaredConstructor(Random.class);
        constructor.setAccessible(true);
        items = constructor.newInstance(new Random(1) {
            @Override public double nextDouble() { return 0.0; }
        });
        // Isolate game/achievement callbacks; real effect/drop manager still runs.
        Field managerField = ItemSystem.class.getDeclaredField("manager");
        managerField.setAccessible(true);
        ((ItemManager) managerField.get(items)).setEventListener(null);
        lastUpdate = ItemSystem.class.getDeclaredField("lastUpdateNanos");
        lastUpdate.setAccessible(true);
        ship = new Entity(200, 480, 26, 16, Color.WHITE);
        items.beginLevel(40, 448, ship, new ItemSystem.GameHooks() {
            public int getLives() { return 3; }
            public void addLife() { fail("Unexpected life pickup"); }
            public void addScore(int points) { fail("Unexpected score change"); }
        });
        items.update(ship, true);
    }

    @AfterEach
    void tearDown() {
        try {
            if (items != null) items.endLevel();
        } finally {
            ItemSystem.clearProfileCache();
            restore("game.saveDirectory", oldSave);
            restore(ItemBalance.PATH_PROPERTY, oldBalance);
        }
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    private long activateShield() {
        GrantResult grant = items.api().tryGrant(new GrantRequest("shield-test", "shield",
                GrantSource.REWARD, GrantTiming.NOW));
        assertEquals(GrantStatus.STORED, grant.status);
        assertEquals(UseResult.USED, items.useSlot(0));
        return remainingShield();
    }

    private long remainingShield() {
        EffectView shield = items.shield();
        assertNotNull(shield, "The timed shield should still be active");
        return shield.remainingMillis;
    }

    private void elapsed(long millis) throws Exception {
        // Simulate elapsed wall time in the original, real ItemSystem clock.
        lastUpdate.setLong(items, System.nanoTime() - millis * 1_000_000L);
    }

    private void resumeAfterInactivity() throws Exception {
        // On old main there is no clock rebase, exactly as in the old GameScreen.
        // Do not fail merely because a new method is missing: check real state below.
        Method suspend;
        try {
            suspend = ItemSystem.class.getMethod("freezeTimers");
        } catch (NoSuchMethodException oldCode) {
            return;
        }
        suspend.invoke(items);
    }

    @Test
    void pausePreservesRemainingEffectAndNormalTimingResumes() throws Exception {
        long before = activateShield();
        elapsed(60_000);
        resumeAfterInactivity();
        items.update(ship, true);
        assertEquals(before, remainingShield(), "Pause must not consume shield duration");
        elapsed(100);
        items.update(ship, true);
        assertTrue(remainingShield() <= before - 100, "Gameplay must consume time again");
    }

    @Test
    void cinematicPreservesGroundedDrop() throws Exception {
        items.onFinalBossHit(true, 30, 496);
        assertEquals(1, items.api().getView().drops.size());
        assertTrue(items.api().getView().drops.get(0).grounded);
        elapsed(60_000);
        resumeAfterInactivity();
        items.update(ship, true);
        assertEquals(1, items.api().getView().drops.size(), "Cinematic must not expire a grounded drop");
        elapsed(60_000);
        items.update(ship, true);
        assertTrue(items.api().getView().drops.isEmpty(), "Drop must expire in active gameplay");
    }

    @Test
    void cinematicDoesNotMoveFallingDrop() throws Exception {
        items.onFinalBossHit(true, 30, 100);
        assertEquals(1, items.api().getView().drops.size());
        DropView before = items.api().getView().drops.get(0);
        assertFalse(before.grounded);
        elapsed(60_000);
        resumeAfterInactivity();
        items.update(ship, true);
        assertEquals(1, items.api().getView().drops.size());
        DropView after = items.api().getView().drops.get(0);
        assertEquals(before.bounds.y, after.bounds.y, 0.0);
        assertFalse(after.grounded);
        elapsed(100);
        items.update(ship, true);
        assertTrue(items.api().getView().drops.get(0).bounds.y > after.bounds.y);
    }

    @Test
    void effectExpiresInNormalGameplay() throws Exception {
        activateShield();
        elapsed(60_000);
        items.update(ship, true);
        assertNull(items.shield());
    }

    @Test
    void unavailableShipDuringCombatDoesNotFreezeEffect() throws Exception {
        activateShield();
        elapsed(60_000);
        items.update(ship, false);
        assertNull(items.shield(), "Recovery disables pickup, not the gameplay clock");
    }
}
