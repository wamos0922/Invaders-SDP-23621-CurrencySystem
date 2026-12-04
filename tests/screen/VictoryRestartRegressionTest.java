package screen;

import engine.Core;
import engine.CurrencyManager;
import engine.DailyChallenge;
import engine.AchievementManager;
import engine.PlayerProfile;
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

/** GOG-191: exercise the real victory and pause-restart paths without a window. */
final class VictoryRestartRegressionTest {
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
        ItemSystem.setRunEquipment(List.of());
    }

    @AfterEach void tearDown() throws Exception {
        try {
            if (ItemSystem.current() != null) ItemSystem.current().endLevel();
            StoryMusic.stop();
            SoundManager.getInstance().stopBgm();
        } finally {
            // Restore original subscriptions, including on the unfixed restart path.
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
        screen = new GameScreen(new GameState(level, 1000, 3, 20, 8, 2, 6, 0),
                StoryMode.getSettings(level), false, 448, 520, 60);
        screen.initialize();
        screen.isRunning = true;
    }

    private Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = GameScreen.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(screen, args);
    }

    private void clearEncounter() throws Exception {
        // Inject the same clear signal used by update() after defeating enemies.
        // The real completion method records rewards, achievements and statistics.
        invoke("finishLevelIfReady", new Class<?>[] {boolean.class}, true);
    }

    private void pauseAndRestart() throws Exception {
        field(GameScreen.class, "paused").setBoolean(screen, true);
        field(GameScreen.class, "pauseStartedAt").setLong(screen, System.currentTimeMillis());
        // Both mouse and keyboard dispatch the Restart option to this method.
        invoke("restartLevel", new Class<?>[0]);
    }

    private int completed() {
        return screen.getGameState().getLevelsCompletedRun();
    }

    private int flawless() throws Exception {
        PlayerProfile profile = (PlayerProfile) field(AchievementManager.class, "playerProfile")
                .get(Core.getAchievementManager());
        return profile.getFlawlessLevelsCleared();
    }

    @ParameterizedTest
    @ValueSource(strings = {"story", "endless", "daily", "weekly", "shard"})
    void victoryRestartCannotCountSameEncounterAgain(String name) throws Exception {
        mode(name);
        begin("shard".equals(name) ? 3 : 7);
        int initialFlawless = flawless();
        clearEncounter();
        assertEquals(7, completed());
        assertEquals(initialFlawless + 1, flawless());
        GameState victory = screen.getGameState();
        ItemSystem items = ItemSystem.current();
        Object damage = field(GameScreen.class, "damageDim").get(screen);
        for (int attempt = 0; attempt < 3; attempt++) {
            pauseAndRestart();
            // The same clear signal may be delivered again on subsequent frames.
            clearEncounter();
        }
        assertAll(
                () -> assertEquals(7, completed(), "One victory must count exactly once"),
                () -> assertEquals(initialFlawless + 1, flawless(), "No extra flawless achievement credit"),
                () -> assertEquals(victory.getPendingDiamonds(), screen.getGameState().getPendingDiamonds()),
                () -> assertEquals(victory.getScore(), screen.getGameState().getScore()),
                () -> assertSame(items, ItemSystem.current(), "Victory must not reset the item run"),
                () -> assertSame(damage, field(GameScreen.class, "damageDim").get(screen)),
                () -> assertTrue(field(GameScreen.class, "levelFinished").getBoolean(screen)),
                () -> assertFalse(field(GameScreen.class, "paused").getBoolean(screen)));
        if (!"story".equals(name))
            assertEquals("Resume victory", invoke("restartLabel", new Class<?>[0]));
    }

    @ParameterizedTest
    @ValueSource(strings = {"story", "endless", "daily", "weekly", "shard"})
    void activeCombatCanStillRestartAndThenClear(String name) throws Exception {
        mode(name);
        begin("shard".equals(name) ? 3 : 7);
        Object oldDamage = field(GameScreen.class, "damageDim").get(screen);
        field(GameScreen.class, "score").setInt(screen, 1500);
        pauseAndRestart();
        assertEquals(6, completed());
        assertEquals(1000, screen.getGameState().getScore());
        assertNotSame(oldDamage, field(GameScreen.class, "damageDim").get(screen));
        assertFalse(field(GameScreen.class, "levelFinished").getBoolean(screen));
        clearEncounter();
        clearEncounter();
        assertEquals(7, completed());
    }

    @Test void endlessBossVictoryCannotInflateBossAchievementCounter() throws Exception {
        mode("endless");
        begin(10);
        AchievementManager achievements = Core.getAchievementManager();
        achievements.recordEndlessRunStarted();
        clearEncounter();
        assertEquals(1, achievements.getRunBossesBeaten());
        for (int attempt = 0; attempt < 3; attempt++) {
            pauseAndRestart();
            clearEncounter();
        }
        assertEquals(1, achievements.getRunBossesBeaten());
        assertEquals(7, completed());
    }

    @Test void quitAfterVictoryStillPreservesCompletedLevel() throws Exception {
        mode("endless");
        begin(7);
        clearEncounter();
        invoke("quitToMenu", new Class<?>[0]);
        assertTrue(screen.didQuitToMenu());
        assertTrue(screen.didClearLevel());
        assertEquals(7, completed());
    }
}
