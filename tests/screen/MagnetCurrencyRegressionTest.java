package screen;

import engine.Core;
import engine.CurrencyManager;
import engine.DailyChallenge;
import engine.DiamondManager;
import engine.EndlessMode;
import engine.GameEvents;
import engine.GameState;
import engine.MeteorManager;
import entity.Coin;
import entity.DiamondDrop;
import entity.Ship;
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
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-193: exercise actual coin and meteor collection paths without a window. */
final class MagnetCurrencyRegressionTest {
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

    private Ship ship() throws Exception {
        return (Ship) field(GameScreen.class, "ship").get(screen);
    }

    @SuppressWarnings("unchecked")
    private Set<Coin> coins() throws Exception {
        return (Set<Coin>) field(GameScreen.class, "coins").get(screen);
    }

    private MeteorManager meteors() throws Exception {
        return (MeteorManager) field(GameScreen.class, "meteors").get(screen);
    }

    @SuppressWarnings("unchecked")
    private List<DiamondDrop> diamonds() throws Exception {
        return (List<DiamondDrop>) field(MeteorManager.class, "drops").get(meteors());
    }

    private void equip(String modeName, List<String> equipment) {
        mode(modeName);
        for (String id : equipment) assertTrue(ItemSystem.grantEquipment(id));
        ItemSystem.setRunEquipment(equipment);
        begin(7);
    }

    private void dropAt(int x, int bottom) throws Exception {
        coins().add(new Coin(x, bottom - 6, 5));
        diamonds().add(new DiamondDrop(x, bottom - DiamondDrop.SIZE / 2, 3, 0f, 448));
    }

    private int floor() throws Exception {
        return 520 - 30 + ship().getHeight();
    }

    private void updateCoins() throws Exception {
        invoke("updateCoins", new Class<?>[0]);
    }

    private int updateDiamonds() throws Exception {
        return meteors().update(ship(), screen.getGameState().getLivesRemaining() > 0);
    }

    private int wallet() { return CurrencyManager.getInstance().getCoins(); }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void magnetInAnyEndlessSlotCollectsCurrencyExactlyOnce(int slot) throws Exception {
        List<String> equipment = new java.util.ArrayList<>(List.of("extra_slots", "max_life"));
        equipment.add(slot, "magnet");
        equip("endless", equipment);
        int before = wallet();
        dropAt(20, floor());
        updateCoins();
        int caught = updateDiamonds();
        updateCoins();
        int caughtAgain = updateDiamonds();
        assertAll(() -> assertEquals(before + 5, wallet()),
                () -> assertEquals(5, screen.getGameState().getCoinsCollected()),
                () -> assertTrue(coins().isEmpty()),
                () -> assertEquals(3, caught),
                () -> assertEquals(0, caughtAgain),
                () -> assertEquals(0, meteors().collectRemaining(), "No duplicate credit on clear"));
        invoke("collectRemainingCoins", new Class<?>[0]);
        assertEquals(before + 5, wallet());
    }

    @ParameterizedTest
    @ValueSource(strings = {"story", "daily", "weekly", "shard"})
    void magnetCollectsInOtherModes(String modeName) throws Exception {
        equip(modeName, List.of("magnet"));
        int before = wallet();
        dropAt(20, floor());
        updateCoins();
        int caught = updateDiamonds();
        assertAll(() -> assertEquals(before + 5, wallet()), () -> assertEquals(3, caught));
    }

    @Test void noMagnetDoesNotCollectRemoteCurrency() throws Exception {
        // Owned is not the same as equipped.
        assertTrue(ItemSystem.grantEquipment("magnet"));
        equip("endless", List.of("extra_slots"));
        int before = wallet();
        dropAt(20, floor());
        updateCoins();
        assertEquals(before, wallet());
        assertEquals(0, updateDiamonds());
        assertEquals(1, coins().size());
        assertFalse(diamonds().get(0).isCaught());
        // Clear keeps the existing leftover-currency policy without Magnet.
        invoke("collectRemainingCoins", new Class<?>[0]);
        assertEquals(before + 5, wallet());
        assertEquals(3, meteors().collectRemaining());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void touchingCurrencyStillCollectsBeforeLanding(boolean magnet) throws Exception {
        equip("endless", magnet ? List.of("magnet") : List.of());
        ship().setPositionY(200);
        int before = wallet();
        dropAt(ship().getPositionX() + ship().getWidth() / 2, 210);
        updateCoins();
        assertEquals(before + 5, wallet());
        assertEquals(3, updateDiamonds());
    }

    @Test void flyingUpDoesNotMoveMagnetBoundary() throws Exception {
        equip("endless", List.of("magnet"));
        ship().setPositionY(200);
        int before = wallet();
        dropAt(20, 230);
        updateCoins();
        assertEquals(before, wallet());
        assertEquals(0, updateDiamonds());
        dropAt(20, floor());
        updateCoins();
        int caught = updateDiamonds();
        assertAll(() -> assertEquals(before + 5, wallet()), () -> assertEquals(3, caught));
        assertEquals(1, coins().size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void unavailablePlayerCannotCollect(boolean dead) throws Exception {
        equip("endless", List.of("magnet"));
        int before = wallet();
        if (dead) field(GameScreen.class, "lives").setInt(screen, 0);
        else ship().destroy();
        dropAt(20, floor());
        updateCoins();
        assertEquals(before, wallet());
        assertEquals(0, updateDiamonds());
    }

    @Test void restartRefundsCoinsAndPreservesMagnetLoadout() throws Exception {
        equip("endless", List.of("extra_slots", "magnet"));
        int before = wallet();
        dropAt(20, floor());
        updateCoins();
        assertEquals(before + 5, wallet());
        assertEquals(3, updateDiamonds());
        // The screen normally adds the returned meteor count to pending diamonds.
        field(GameScreen.class, "pendingDiamonds").setInt(screen, 5);
        invoke("restartLevel", new Class<?>[0]);
        assertEquals(before, wallet());
        assertEquals(0, screen.getGameState().getCoinsCollected());
        assertEquals(2, screen.getGameState().getPendingDiamonds());
        assertTrue(coins().isEmpty());
        assertTrue(diamonds().isEmpty());
        dropAt(20, floor());
        updateCoins();
        assertEquals(before + 5, wallet());
        assertEquals(3, updateDiamonds());
    }
}
