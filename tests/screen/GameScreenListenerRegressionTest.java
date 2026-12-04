package screen;

import engine.Core;
import engine.CurrencyManager;
import engine.DailyChallenge;
import engine.DamageDimEffect;
import engine.LightningChain;
import engine.DiamondManager;
import engine.EndlessMode;
import engine.GameEvents;
import engine.GameState;
import engine.PurchaseManager;
import engine.ShardSpace;
import engine.StaminaManager;
import engine.StoryMode;
import engine.soundEngine.SoundManager;
import item.ItemSystem;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-190: verify real gameplay listener lifecycle without a window. */
final class GameScreenListenerRegressionTest {
    @TempDir Path temp;
    private final Map<String, String> properties = new LinkedHashMap<>();
    private final Map<Field, Object> caches = new LinkedHashMap<>();
    private boolean oldEndless, oldChallenge, oldMuted;
    private ShardSpace.Mode oldShard;
    private GameScreen screen;
    private List<GameEvents.Listener> originalListeners;
    private int unrelatedHits;
    private final GameEvents.Listener unrelated = (type, value) -> unrelatedHits++;

    @BeforeEach void setUp() throws Exception {
        oldEndless = EndlessMode.isEnabled();
        oldChallenge = DailyChallenge.isRunning();
        oldShard = ShardSpace.activeMode();
        originalListeners = List.copyOf(listeners());
        // Keep other tests' listener objects untouched when emitting PLAYER_HIT.
        for (GameEvents.Listener listener : originalListeners)
            GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, listener);
        GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, unrelated);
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
        ItemSystem.setRunEquipment(List.of());
    }

    @AfterEach void tearDown() throws Exception {
        try {
            if (ItemSystem.current() != null) ItemSystem.current().endLevel();
            StoryMusic.stop();
            SoundManager.getInstance().stopBgm();
        } finally {
            // Restore the original subscriptions, even when the RED test leaks.
            if (originalListeners != null) {
                for (GameEvents.Listener listener : List.copyOf(listeners()))
                    GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, listener);
                for (GameEvents.Listener listener : originalListeners)
                    GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, listener);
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

    private void begin(int level) {
        screen = new GameScreen(new GameState(level, 0, 3, 0, 0, 0),
                StoryMode.getSettings(level), false, 448, 520, 60);
        screen.initialize();
    }

    private void restart() throws Exception {
        Method method = GameScreen.class.getDeclaredMethod("restartLevel");
        method.setAccessible(true);
        method.invoke(screen);
    }

    private DamageDimEffect damageDim() throws Exception {
        return (DamageDimEffect) field(GameScreen.class, "damageDim").get(screen);
    }

    private LightningChain lightning() throws Exception {
        return (LightningChain) field(GameScreen.class, "lightningChain").get(screen);
    }

    private void assertOnlyCurrentListeners() throws Exception {
        List<GameEvents.Listener> registered = List.copyOf(listeners());
        assertAll(
                () -> assertEquals(3, registered.size(), "Two gameplay listeners plus the unrelated listener"),
                () -> assertTrue(registered.contains(damageDim()), "Current damage effect must be registered"),
                () -> assertTrue(registered.contains(lightning()), "Current lightning effect must be registered"),
                () -> assertTrue(registered.contains(unrelated), "Unrelated listener must remain registered"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"story", "endless", "daily", "weekly", "shard"})
    void repeatedRestartsKeepExactlyTwoGameplayListeners(String name) throws Exception {
        mode(name);
        begin("shard".equals(name) ? 3 : 7);
        assertOnlyCurrentListeners();
        for (int attempt = 0; attempt < 5; attempt++) {
            DamageDimEffect oldDamage = damageDim();
            LightningChain oldLightning = lightning();
            restart();
            assertAll(
                    () -> assertNotSame(oldDamage, damageDim()),
                    () -> assertNotSame(oldLightning, lightning()),
                    () -> assertFalse(listeners().contains(oldDamage), "Old damage listener was retained"),
                    () -> assertFalse(listeners().contains(oldLightning), "Old lightning listener was retained"));
            assertOnlyCurrentListeners();
        }
    }

    @Test void playerHitOnlyReachesCurrentGameplayEffects() throws Exception {
        mode("endless");
        begin(7);
        DamageDimEffect oldDamage = damageDim();
        LightningChain oldLightning = lightning();
        restart();
        DamageDimEffect currentDamage = damageDim();
        LightningChain currentLightning = lightning();
        // Set a deterministic state; no sleeping or dependence on animation timing.
        oldDamage.reset();
        currentDamage.reset();
        Field active = field(DamageDimEffect.class, "active");
        Field streak = field(LightningChain.class, "streak");
        streak.setInt(oldLightning, 3);
        streak.setInt(currentLightning, 3);

        GameEvents.emit(GameEvents.Type.PLAYER_HIT, 2);

        assertAll(
                () -> assertFalse(active.getBoolean(oldDamage), "Discarded damage effect received an event"),
                () -> assertEquals(3, streak.getInt(oldLightning), "Discarded lightning effect received an event"),
                () -> assertTrue(active.getBoolean(currentDamage), "Current damage effect did not react"),
                () -> assertEquals(0, streak.getInt(currentLightning), "Current lightning streak did not reset"),
                () -> assertEquals(1, unrelatedHits, "Unrelated listener should receive the event once"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void screenRunFinallyRemovesAllItsListeners(boolean restartFirst) throws Exception {
        mode("endless");
        begin(7);
        if (restartFirst) restart();
        // Force update() to fail before any rendering: run() must still execute
        // its real finally block. Ordinary menu exit is verified manually.
        field(GameScreen.class, "ship").set(screen, null);
        assertThrows(NullPointerException.class, screen::run);
        assertEquals(List.of(unrelated), List.copyOf(listeners()),
                "An exited gameplay screen must not leave any of its listeners registered");
    }
}
