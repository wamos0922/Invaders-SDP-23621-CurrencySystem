package screen;

import engine.Core;
import engine.CurrencyManager;
import engine.DailyChallenge;
import engine.DiamondManager;
import engine.EndlessMode;
import engine.GameEvents;
import engine.GameState;
import engine.PurchaseManager;
import engine.ShardSpace;
import engine.StaminaManager;
import engine.StoryMode;
import engine.soundEngine.SoundManager;
import entity.Entity;
import item.ItemSystem;
import item.ItemAPI.*;
import skilltree.SkillTreeProgress;
import skilltree.ShardWallet;
import story.StoryMusic;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-188: exercise the actual GameScreen restart path, without a window. */
final class RestartItemRegressionTest {
    @TempDir Path temp;
    private final Map<String, String> properties = new LinkedHashMap<>();
    private final Map<Field, Object> caches = new LinkedHashMap<>();
    private boolean oldEndless, oldChallenge, oldMuted;
    private ShardSpace.Mode oldShard;
    private GameScreen screen;
    private List<GameEvents.Listener> originalListeners;

    @BeforeEach void setUp() throws Exception {
        oldEndless = EndlessMode.isEnabled();
        oldChallenge = DailyChallenge.isRunning();
        oldShard = ShardSpace.activeMode();
        originalListeners = List.copyOf(listeners());
        oldMuted = SoundManager.getInstance().isMuted();
        SoundManager.getInstance().setMuted(true);
        property("game.saveDirectory", temp.toString());
        property("game.testerMode", "true"); // Allow Story restart without writing stamina.
        property("invaders.itemBalance", Files.writeString(temp.resolve("balance.properties"), "").toString());
        // Keep the temporary profile's services separate from other tests.
        for (Class<?> type : List.of(CurrencyManager.class, DiamondManager.class,
                PurchaseManager.class, StaminaManager.class, SkillTreeProgress.class, ShardWallet.class)) {
            isolate(type, "instance");
        }
        isolate(Core.class, "achievementManager");
        ItemSystem.clearProfileCache();
        assertTrue(ItemSystem.grantEquipment("magnet"));
        ItemSystem.setRunEquipment(List.of("magnet"));
    }

    @AfterEach void tearDown() throws Exception {
        try {
            if (ItemSystem.current() != null) ItemSystem.current().endLevel();
            StoryMusic.stop();
            SoundManager.getInstance().stopBgm();
        } finally {
            // Also remove old listeners on the unfixed restart path; their lifecycle
            // is a separate issue, not part of this regression.
            if (originalListeners != null) {
                for (GameEvents.Listener listener : List.copyOf(listeners())) {
                    if (!originalListeners.contains(listener))
                        GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, listener);
                }
            }
            ItemSystem.clearProfileCache();
            for (Map.Entry<Field, Object> entry : caches.entrySet())
                entry.getKey().set(null, entry.getValue());
            properties.forEach((key, value) -> {
                if (value == null) System.clearProperty(key);
                else System.setProperty(key, value);
            });
            EndlessMode.setEnabled(oldEndless);
            DailyChallenge.setRunning(oldChallenge);
            ShardSpace.setActiveMode(oldShard);
            SoundManager.getInstance().setMuted(oldMuted);
        }
    }

    private void property(String key, String value) {
        properties.put(key, System.getProperty(key));
        System.setProperty(key, value);
    }

    private void isolate(Class<?> type, String name) throws Exception {
        Field field = field(type, name);
        caches.put(field, field.get(null));
        field.set(null, null);
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    @SuppressWarnings("unchecked")
    private static List<GameEvents.Listener> listeners() throws Exception {
        Map<GameEvents.Type, List<GameEvents.Listener>> map =
                (Map<GameEvents.Type, List<GameEvents.Listener>>) field(GameEvents.class, "LISTENERS").get(null);
        return map.getOrDefault(GameEvents.Type.PLAYER_HIT, List.of());
    }

    private void mode(String mode) {
        EndlessMode.setEnabled("endless".equals(mode));
        DailyChallenge.setRunning(List.of("daily", "weekly", "shard").contains(mode));
        ShardSpace.setActiveMode("shard".equals(mode) ? ShardSpace.Mode.COMMON : null);
    }

    private ItemSystem begin(int level) {
        screen = new GameScreen(new GameState(level, 0, 3, 0, 0, 0),
                StoryMode.getSettings(level), false, 448, 520, 60);
        screen.initialize();
        return ItemSystem.current();
    }

    private ItemSystem restart() throws Exception {
        Method method = GameScreen.class.getDeclaredMethod("restartLevel");
        method.setAccessible(true);
        method.invoke(screen);
        ItemSystem current = ItemSystem.current();
        assertSame(current, field(GameScreen.class, "items").get(screen));
        return current;
    }

    private static void grant(ItemSystem items, String request, String id) {
        assertTrue(items.api().tryGrant(new GrantRequest(request, id,
                GrantSource.REWARD, GrantTiming.NOW)).isSuccess(), "Grant failed: " + id);
    }

    private static boolean hasEffect(ItemSystem items, String id) {
        return items.api().getView().effects.stream().anyMatch(e -> id.equals(e.item.itemId));
    }

    private static void fill(ItemSystem items) {
        grant(items, "shield-1", "shield");
        grant(items, "rapid-1", "rapid_fire");
        grant(items, "rapid-2", "rapid_fire");
        grant(items, "speed-1", "bullet_speed");
        assertTrue(items.api().getView().slots.stream().anyMatch(Objects::nonNull));
        assertTrue(items.fireRateBonus() > 0);
        assertTrue(items.bulletSpeedBonus() > 0);
        assertTrue(hasEffect(items, "magnet"));
    }

    private static void assertFresh(ItemSystem before, ItemSystem after) {
        assertAll(
                () -> assertNotSame(before, after),
                () -> assertTrue(after.api().getView().slots.stream().allMatch(Objects::isNull)),
                () -> assertEquals(0.0, after.fireRateBonus(), 0.0),
                () -> assertEquals(0.0, after.bulletSpeedBonus(), 0.0),
                () -> assertNull(after.shield()),
                () -> assertTrue(after.api().getView().drops.isEmpty()),
                () -> assertTrue(hasEffect(after, "magnet")),
                () -> assertTrue(ItemSystem.isOwned("magnet")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"story", "endless", "daily", "weekly", "shard"})
    void restartClearsTemporaryItemsInEachMode(String name) throws Exception {
        mode(name);
        ItemSystem before = begin("shard".equals(name) ? 3 : 7);
        fill(before);
        // Also activate a temporary shield and retain another item in inventory.
        before.update((Entity) field(GameScreen.class, "ship").get(screen), true);
        assertEquals(UseResult.USED, before.useSlot(0));
        assertNotNull(before.shield());
        grant(before, "boost-1", "boost");
        byte[] ownership = Files.readAllBytes(temp.resolve("equipment"));
        assertFresh(before, restart());
        assertArrayEquals(ownership, Files.readAllBytes(temp.resolve("equipment")));
    }

    @Test void repeatedRestartCannotAccumulateStacks() throws Exception {
        mode("story");
        ItemSystem items = begin(29);
        for (int attempt = 0; attempt < 3; attempt++) {
            fill(items);
            ItemSystem next = restart();
            assertFresh(items, next);
            items = next;
        }
    }

    @Test void nextLevelPreservesItemsAndStacks() {
        mode("story");
        ItemSystem first = begin(7);
        fill(first);
        double rapid = first.fireRateBonus(), speed = first.bulletSpeedBonus();
        first.endLevel();
        ItemSystem next = begin(8);
        assertSame(first, next);
        assertTrue(next.api().getView().slots.stream().anyMatch(Objects::nonNull));
        assertEquals(rapid, next.fireRateBonus(), 0.0);
        assertEquals(speed, next.bulletSpeedBonus(), 0.0);
    }

    @Test void independentAttemptStartsFreshAboveLevelOne() {
        mode("story");
        ItemSystem first = begin(29);
        fill(first);
        first.endLevel();
        // The existing GOG-168 run-entry boundary used by Core.
        ItemSystem.setRunEquipment(List.of("magnet"));
        assertFresh(first, begin(29));
    }
}
