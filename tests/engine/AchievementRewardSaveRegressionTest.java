package engine;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-178: an achievement's coins and diamonds were paid before the
 * profile saying it is unlocked was saved, and through saves that could
 * fail silently. A failed profile save let the reward be paid twice; a
 * failed coin or diamond save lost it. Every test uses a temp save
 * folder, never the player's real save.
 */
final class AchievementRewardSaveRegressionTest {
    /** Hard tier: 20 coins + 1 diamond. */
    private static final String HARD_ID = "starter_ship_win";

    @TempDir Path temp;
    private String oldSave;

    @BeforeEach void setUp() {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        restart();
    }

    @AfterEach void tearDown() {
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
        restart();
    }

    /** Like starting the game again: everything is loaded from disk. */
    private static AchievementManager restart() {
        FileManager.resetInstanceForTests();
        CurrencyManager.clearProfileCache();
        DiamondManager.clearProfileCache();
        return new AchievementManager();
    }

    private static Achievement find(AchievementManager manager, String id) {
        for (Achievement a : manager.getAchievements())
            if (a.getId().equals(id)) return a;
        throw new AssertionError("No achievement " + id);
    }

    /** Unlocks an achievement and saves the profile, as gameplay does. */
    private static void earn(AchievementManager manager, String id) throws Exception {
        Method unlock = AchievementManager.class.getDeclaredMethod("unlock", Achievement.class);
        unlock.setAccessible(true);
        unlock.invoke(manager, find(manager, id));
        save(manager);
    }

    private static void save(AchievementManager manager) throws Exception {
        Method save = AchievementManager.class.getDeclaredMethod("saveProfile");
        save.setAccessible(true);
        save.invoke(manager);
    }

    private static int coins() {
        return CurrencyManager.getInstance().getCoins();
    }

    private static int diamonds() {
        return DiamondManager.getInstance().getDiamonds();
    }

    /** A folder where the save file should be makes only that save fail. */
    private void block(String file) throws Exception {
        Files.deleteIfExists(temp.resolve(file));
        Files.createDirectories(temp.resolve(file).resolve("blocked"));
    }

    private void unblock(String file) throws Exception {
        Files.delete(temp.resolve(file).resolve("blocked"));
        Files.delete(temp.resolve(file));
    }

    @Test void firstUnlockPaysTheRewardOnce() throws Exception {
        AchievementManager manager = restart();

        earn(manager, HARD_ID);

        assertEquals(20, coins());
        assertEquals(1, diamonds());
        AchievementManager reloaded = restart();
        assertTrue(find(reloaded, HARD_ID).isUnlocked(), "Unlock saved");
        assertEquals(20, coins(), "Not paid again on restart");
        assertEquals(1, diamonds());
    }

    @Test void failedProfileSaveDoesNotPayTheRewardTwice() throws Exception {
        // The reward is paid, but the profile saying it is unlocked can't
        // be saved, so after a restart the achievement is locked again.
        block("player-profile");
        earn(restart(), HARD_ID);
        unblock("player-profile");
        AchievementManager reloaded = restart();
        assertFalse(find(reloaded, HARD_ID).isUnlocked(), "Unlock was not saved");

        earn(reloaded, HARD_ID);

        assertTrue(find(restart(), HARD_ID).isUnlocked());
        assertEquals(20, coins(), "Coins paid twice");
        assertEquals(1, diamonds(), "Diamonds paid twice");
    }

    @Test void failedCoinSaveIsPaidOnTheNextStart() throws Exception {
        block("coins");
        earn(restart(), HARD_ID);
        unblock("coins");

        AchievementManager reloaded = restart();

        assertTrue(find(reloaded, HARD_ID).isUnlocked());
        assertEquals(20, coins(), "Coins lost");
        assertEquals(1, diamonds());
        restart();
        assertEquals(20, coins(), "Paid again on the next start");
    }

    @Test void failedCoinSaveIsPaidOnTheNextProfileSave() throws Exception {
        AchievementManager manager = restart();
        block("coins");
        earn(manager, HARD_ID);
        unblock("coins");

        save(manager);

        assertEquals(20, coins(), "Coins lost");
        restart();
        assertEquals(20, coins());
    }

    @Test void interruptedPaymentPaysOnlyTheMissingPart() throws Exception {
        // Coins saved, diamonds didn't.
        block("diamonds");
        earn(restart(), HARD_ID);
        unblock("diamonds");

        restart();

        assertEquals(20, coins(), "Coins paid twice");
        assertEquals(1, diamonds(), "Diamond lost");
    }

    @Test void achievementsUnlockedBeforeThisFixAreNotPaidAgain() throws Exception {
        // An old profile: unlocked (and paid by the old code), no record
        // of the payment.
        Files.write(temp.resolve("player-profile"),
                ("unlockedAchievements=" + HARD_ID + "\n").getBytes(StandardCharsets.UTF_8));

        AchievementManager reloaded = restart();
        save(reloaded);

        assertTrue(find(reloaded, HARD_ID).isUnlocked());
        assertEquals(0, coins());
        assertEquals(0, diamonds());
    }

    @Test void rewardTextIsUnchanged() {
        assertEquals("+20 coins +1 diamond", AchievementRewards.describe(HARD_ID));
    }
}
