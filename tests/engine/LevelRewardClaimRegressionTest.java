package engine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-177: the boss reward claim and its coins and diamonds were saved
 * separately. A failed save could mark a reward claimed without paying
 * it, or pay it without saving the claim, so it paid again.
 *
 * Save failures are simulated by putting a folder where a save writes its
 * temporary file, so only that one save fails.
 */
final class LevelRewardClaimRegressionTest {
    private static final int START_COINS = 100;

    @TempDir Path temp;
    private String oldSave;

    @BeforeEach void setUp() {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        restart();
        CurrencyManager.getInstance().addCoins(START_COINS);
    }

    @AfterEach void tearDown() {
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
        restart();
    }

    /** Forgets every cached balance and the reward ledger, like a restart. */
    private static void restart() {
        CurrencyManager.clearProfileCache();
        DiamondManager.clearProfileCache();
        LevelRewards.clearProfileCache();
    }

    private void breakSave(final String file) throws Exception {
        Files.createDirectory(temp.resolve(file + ".tmp"));
    }

    private void fixSave(final String file) throws Exception {
        Files.delete(temp.resolve(file + ".tmp"));
    }

    private static int coins() {
        return CurrencyManager.getInstance().getCoins();
    }

    private static int diamonds() {
        return DiamondManager.getInstance().getDiamonds();
    }

    private static int bossCoins(final int level) {
        return LevelRewards.rewardFor(level).getCoins();
    }

    /** Writes the ledger as a claim interrupted after saving "pending". */
    private void writeLedger(final String text) throws Exception {
        Files.write(temp.resolve("level-rewards"), text.getBytes(StandardCharsets.UTF_8));
    }

    @Test void bossRewardIsPaidOnceAndSaved() {
        assertNotNull(LevelRewards.claim(10));
        assertEquals(START_COINS + bossCoins(10), coins());
        assertNull(LevelRewards.claim(10), "The same reward isn't paid twice");
        assertEquals(START_COINS + bossCoins(10), coins());

        restart();
        assertTrue(LevelRewards.isClaimed(10), "The claim survives a restart");
        assertEquals(START_COINS + bossCoins(10), coins(), "The coins survive a restart");
        assertNull(LevelRewards.claim(10), "No second payment after a restart");
        assertEquals(START_COINS + bossCoins(10), coins());
    }

    @Test void failedClaimSavePaysNothingAndCanBeClaimedLater() throws Exception {
        breakSave("level-rewards");
        assertNull(LevelRewards.claim(20), "Nothing is paid when the claim can't be saved");
        assertEquals(START_COINS, coins());
        assertFalse(LevelRewards.isClaimed(20));

        fixSave("level-rewards");
        assertNotNull(LevelRewards.claim(20), "The reward can still be claimed later");
        assertEquals(START_COINS + bossCoins(20), coins());
        restart();
        assertTrue(LevelRewards.isClaimed(20));
        assertEquals(START_COINS + bossCoins(20), coins());
    }

    @Test void failedCoinSaveDoesNotMarkTheRewardClaimed() throws Exception {
        breakSave("coins");
        assertNull(LevelRewards.claim(30), "The claim fails when its coins can't be saved");
        assertFalse(LevelRewards.isClaimed(30), "The reward isn't marked claimed");

        fixSave("coins");
        restart();
        assertFalse(LevelRewards.isClaimed(30), "It still isn't claimed after a restart");
        assertEquals(START_COINS, coins(), "No coins were paid");
        assertNotNull(LevelRewards.claim(30), "It can be claimed once saving works");
        assertEquals(START_COINS + bossCoins(30), coins());
    }

    @Test void interruptedClaimBeforePaymentIsPaidOnRestart() throws Exception {
        // The game stopped after saving "pending" and before paying.
        writeLedger("p10:" + START_COINS + ":0");
        restart();

        assertTrue(LevelRewards.isClaimed(10), "The pending claim is finished on load");
        assertEquals(START_COINS + bossCoins(10), coins(), "Its coins are paid once");
        restart();
        assertEquals(START_COINS + bossCoins(10), coins(), "And not again after another restart");
    }

    @Test void interruptedClaimAfterPaymentIsNotPaidTwice() throws Exception {
        // The game stopped after paying the coins and before saving "paid".
        FileManager.getInstance().saveCoins(START_COINS + bossCoins(10));
        writeLedger("p10:" + START_COINS + ":0");
        restart();

        assertTrue(LevelRewards.isClaimed(10), "The claim is marked paid");
        assertEquals(START_COINS + bossCoins(10), coins(), "The coins aren't paid twice");
    }

    @Test void finalRewardPaysCoinsAndDiamondsOnce() {
        LevelRewards.Reward reward = LevelRewards.claim(StoryMode.TOTAL_LEVELS);
        assertNotNull(reward);
        assertEquals(START_COINS + reward.getCoins(), coins());
        assertEquals(reward.getDiamonds(), diamonds());

        restart();
        assertNull(LevelRewards.claim(StoryMode.TOTAL_LEVELS));
        assertEquals(START_COINS + reward.getCoins(), coins());
        assertEquals(reward.getDiamonds(), diamonds());
    }

    @Test void interruptedFinalRewardPaysOnlyTheMissingDiamonds() throws Exception {
        // Coins were paid, then the game stopped before the diamonds.
        int level = StoryMode.TOTAL_LEVELS;
        LevelRewards.Reward reward = LevelRewards.rewardFor(level);
        FileManager.getInstance().saveCoins(START_COINS + reward.getCoins());
        writeLedger("p" + level + ":" + START_COINS + ":0");
        restart();

        assertTrue(LevelRewards.isClaimed(level));
        assertEquals(START_COINS + reward.getCoins(), coins(), "Coins aren't paid twice");
        assertEquals(reward.getDiamonds(), diamonds(), "The missing diamonds are paid");
    }

    @Test void oldLedgersAndNormalLevelsAreUnchanged() throws Exception {
        writeLedger("5,10,20");
        restart();
        assertTrue(LevelRewards.isClaimed(10));
        assertTrue(LevelRewards.isClaimed(20));
        assertTrue(LevelRewards.isClaimed(5), "An old normal-level entry is kept");
        assertNull(LevelRewards.claim(10), "An old claim isn't paid again");
        assertNull(LevelRewards.claim(7), "A normal level has no reward");
        assertEquals(START_COINS, coins());
        assertEquals(20, LevelRewards.rewardFor(10).getCoins(), "Reward amounts are unchanged");
        assertEquals(30, LevelRewards.rewardFor(20).getCoins());
        assertEquals(40, LevelRewards.rewardFor(30).getCoins());
    }
}
