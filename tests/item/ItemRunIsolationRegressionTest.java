package item;

import engine.DailyChallenge;
import entity.Entity;
import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import item.ItemAPI.*;

/** GOG-168: run boundaries must isolate temporary items, not purchased ownership. */
final class ItemRunIsolationRegressionTest {
    @TempDir Path temp;
    private String oldSave, oldBalance;
    private final Entity ship = new Entity(200, 480, 26, 16, Color.WHITE);
    private final ItemSystem.GameHooks hooks = new ItemSystem.GameHooks() {
        public int getLives() { return 3; }
        public void addLife() { fail("Unexpected life pickup"); }
        public void addScore(int points) { fail("Unexpected score change"); }
    };

    @BeforeEach
    void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        oldBalance = System.getProperty(ItemBalance.PATH_PROPERTY);
        System.setProperty("game.saveDirectory", temp.toString());
        Path balance = Files.writeString(temp.resolve("balance.properties"), "");
        System.setProperty(ItemBalance.PATH_PROPERTY, balance.toString());
        ItemSystem.clearProfileCache();
    }

    @AfterEach
    void tearDown() {
        try {
            if (ItemSystem.current() != null) ItemSystem.current().endLevel();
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

    private ItemSystem begin(int level) {
        ItemSystem items = ItemSystem.forLevel(level);
        items.beginLevel(level, 448, ship, hooks);
        return items;
    }

    private ItemSystem newRun(int level, List<String> equipment) {
        // Same boundary used by Core for Story, Endless, replay and Shard Space.
        ItemSystem.setRunEquipment(equipment);
        return begin(level);
    }

    private static void grant(ItemSystem items, String id) {
        GrantResult result = items.api().tryGrant(new GrantRequest("test-" + id,
                id, GrantSource.REWARD, GrantTiming.NOW));
        assertTrue(result.isSuccess(), "Test setup could not grant " + id);
    }

    private static boolean hasItem(ItemSystem items, String id) {
        return items.api().getView().slots.stream()
                .filter(Objects::nonNull).anyMatch(item -> id.equals(item.itemId));
    }

    private static boolean hasEffect(ItemSystem items, String id) {
        return items.api().getView().effects.stream()
                .anyMatch(effect -> id.equals(effect.item.itemId));
    }

    @Test
    void endlessToStoryContinueDoesNotCarryInventory() {
        ItemSystem endless = newRun(1, List.of());
        grant(endless, "shield");
        assertTrue(hasItem(endless, "shield"));
        endless.endLevel();
        ItemSystem story = newRun(15, List.of());
        assertFalse(hasItem(story, "shield"), "Old inventory leaked into Story");
        assertNotSame(endless, story);
    }

    @Test
    void sameModeNewAttemptStartsWithEmptyInventory() {
        ItemSystem previous = newRun(12, List.of());
        grant(previous, "boost");
        assertTrue(hasItem(previous, "boost"));
        previous.endLevel();
        ItemSystem resumed = newRun(12, List.of());
        assertTrue(resumed.api().getView().slots.stream().allMatch(Objects::isNull),
                "A new attempt must be fresh even with the same level and loadout");
        assertNotSame(previous, resumed);
    }

    @Test
    void newModeUsesItsOwnEquipmentAndPreservesOwnership() throws Exception {
        assertTrue(ItemSystem.grantEquipment("magnet"));
        assertTrue(ItemSystem.grantEquipment("long_lasting"));
        assertTrue(ItemSystem.grantEquipment("extra_slots"));
        Path ownership = temp.resolve("equipment");
        byte[] saved = Files.readAllBytes(ownership);
        ItemSystem endless = newRun(1, List.of("magnet", "extra_slots"));
        assertTrue(hasEffect(endless, "magnet"));
        assertTrue(hasEffect(endless, "extra_slots"));
        int oldCapacity = endless.api().getView().slots.size();
        endless.endLevel();
        ItemSystem story = newRun(20, List.of("long_lasting"));
        assertAll(
                () -> assertFalse(hasEffect(story, "magnet")),
                () -> assertFalse(hasEffect(story, "extra_slots")),
                () -> assertTrue(hasEffect(story, "long_lasting")),
                () -> assertEquals(oldCapacity - 1, story.api().getView().slots.size()),
                () -> assertTrue(ItemSystem.isOwned("magnet")),
                () -> assertTrue(ItemSystem.isOwned("long_lasting")),
                () -> assertTrue(ItemSystem.isOwned("extra_slots")),
                () -> assertArrayEquals(saved, Files.readAllBytes(ownership)));
    }

    @Test
    void runWideStacksDoNotLeakIntoNewRun() {
        ItemSystem previous = newRun(1, List.of());
        grant(previous, "rapid_fire");
        assertTrue(hasEffect(previous, "rapid_fire"));
        previous.endLevel();
        ItemSystem next = newRun(30, List.of());
        assertFalse(hasEffect(next, "rapid_fire"), "Run-wide fire rate leaked into new run");
    }

    @Test
    void consecutiveLevelsKeepInventoryAndRunWideEffects() {
        ItemSystem first = newRun(1, List.of());
        grant(first, "shield");
        grant(first, "rapid_fire");
        first.endLevel();
        ItemSystem second = begin(2);
        assertSame(first, second);
        assertTrue(hasItem(second, "shield"));
        assertTrue(hasEffect(second, "rapid_fire"));
    }

    @Test
    void challengeStillStartsFreshAndKeepsItemsBetweenStages() {
        ItemSystem previous = newRun(12, List.of());
        grant(previous, "shield");
        previous.endLevel();
        DailyChallenge.startFreshItemRun(List.of());
        ItemSystem challenge = begin(14);
        assertNotSame(previous, challenge);
        assertFalse(hasItem(challenge, "shield"));
        grant(challenge, "boost");
        challenge.endLevel();
        ItemSystem nextStage = begin(30);
        assertSame(challenge, nextStage);
        assertTrue(hasItem(nextStage, "boost"));
    }
}
