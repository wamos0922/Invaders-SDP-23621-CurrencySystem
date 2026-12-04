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
 * Now each payment is saved together with its "paid" mark in the coin or
 * diamond file. Save failures are simulated by putting a folder where a
 * save writes its temporary file, so only that one save fails.
 */
final class LevelRewardClaimRegressionTest {
    private static final int START_COINS = 100;
    private static final int FINAL = StoryMode.TOTAL_LEVELS;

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

    /** Forgets every cached balance and the reward list, like a restart. */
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

    @Test void bossRewardIsPaidOnceAndSaved() {
        assertNotNull(LevelRewards.claim(10));
        assertEquals(START_COINS + bossCoins(10), coins());
        assertNull(LevelRewards.claim(10), "The same reward isn't paid twice");

        restart();
        assertTrue(LevelRewards.isClaimed(10), "The claim survives a restart");
        assertNull(LevelRewards.claim(10), "No second payment after a restart");
        assertEquals(START_COINS + bossCoins(10), coins());
    }

    @Test void failedCoinSaveDoesNotMarkTheRewardClaimed() throws Exception {
        breakSave("coins");
        assertNull(LevelRewards.claim(30), "Nothing is paid when the coins can't be saved");
        assertFalse(LevelRewards.isClaimed(30), "The reward isn't marked claimed");

        fixSave("coins");
        restart();
        assertFalse(LevelRewards.isClaimed(30), "It still isn't claimed after a restart");
        assertEquals(START_COINS, coins(), "No coins were paid");
        assertNotNull(LevelRewards.claim(30), "It is paid once saving works");
        assertEquals(START_COINS + bossCoins(30), coins());
    }

    /** Review point 1: stopped before paying, then the coins changed. */
    @Test void rewardStoppedBeforePayingIsNotLostWhenCoinsChange() {
        // The game stopped before paying, so nothing about level 20 was saved.
        CurrencyManager.getInstance().addCoins(37); // coins change before recovery
        restart();

        assertFalse(LevelRewards.isClaimed(20), "An unpaid reward isn't marked claimed");
        assertNotNull(LevelRewards.claim(20), "It is still paid");
        assertEquals(START_COINS + 37 + bossCoins(20), coins(), "It is paid exactly once");
    }

    /** Review point 2: the "paid" list fails, then the balance returns to the old amount. */
    @Test void rewardIsNotPaidTwiceWhenTheListSaveFailsAndCoinsReturn() throws Exception {
        breakSave("level-rewards");
        assertNotNull(LevelRewards.claim(10));
        assertEquals(START_COINS + bossCoins(10), coins());
        assertTrue(CurrencyManager.getInstance().trySpend(bossCoins(10)),
                "Spend the bonus so the balance is back to the old amount");
        assertEquals(START_COINS, coins());

        restart();
        assertTrue(LevelRewards.isClaimed(10), "Still claimed after a restart");
        assertNull(LevelRewards.claim(10), "Not paid a second time");
        assertEquals(START_COINS, coins());
    }

    /** Review point 1 for a half-paid reward: coins paid, diamonds not, coins then changed. */
    @Test void halfPaidFinalRewardOnlyPaysTheMissingDiamonds() throws Exception {
        int coinsAfterBonus = START_COINS + bossCoins(FINAL);
        // The coins were saved with their "paid" mark, then the game stopped.
        Files.write(temp.resolve("coins"),
                (coinsAfterBonus + "\nrewards=boss" + FINAL + "\n").getBytes(StandardCharsets.UTF_8));
        restart();
        CurrencyManager.getInstance().addCoins(9); // coins change before recovery

        assertTrue(LevelRewards.isClaimed(FINAL), "The half-paid reward is finished");
        assertEquals(LevelRewards.rewardFor(FINAL).getDiamonds(), diamonds(), "The diamonds are paid");
        assertEquals(coinsAfterBonus + 9, coins(), "The coins aren't paid twice");
    }

    @Test void failedDiamondSaveIsFinishedLaterWithoutPayingCoinsTwice() throws Exception {
        LevelRewards.Reward reward = LevelRewards.rewardFor(FINAL);
        breakSave("diamonds");
        assertNull(LevelRewards.claim(FINAL), "Not complete while the diamonds can't be saved");
        assertFalse(LevelRewards.isClaimed(FINAL));
        assertEquals(0, diamonds());

        fixSave("diamonds");
        restart();
        assertTrue(LevelRewards.isClaimed(FINAL), "Finished after a restart");
        assertEquals(START_COINS + reward.getCoins(), coins(), "Coins paid exactly once");
        assertEquals(reward.getDiamonds(), diamonds(), "Diamonds paid exactly once");
        assertNull(LevelRewards.claim(FINAL));
        assertEquals(START_COINS + reward.getCoins(), coins());
    }

    @Test void otherCoinChangesKeepThePaidMark() {
        assertNotNull(LevelRewards.claim(10));
        CurrencyManager.getInstance().addCoins(5);
        CurrencyManager.getInstance().trySpend(3);
        CurrencyManager.getInstance().reclaim(2);
        int balance = coins();

        restart();
        assertEquals(balance, coins(), "The balance still loads correctly");
        assertEquals(balance, FileManager.getInstance().loadCoins());
        assertTrue(LevelRewards.isClaimed(10), "Other coin saves keep the paid mark");
        assertNull(LevelRewards.claim(10));
        assertEquals(balance, coins());
    }

    @Test void oldListsAndRewardAmountsAreUnchanged() throws Exception {
        Files.write(temp.resolve("level-rewards"), "10,20".getBytes(StandardCharsets.UTF_8));
        restart();
        assertTrue(LevelRewards.isClaimed(10));
        assertTrue(LevelRewards.isClaimed(20));
        assertNull(LevelRewards.claim(10), "An old claim isn't paid again");
        assertNull(LevelRewards.claim(7), "A normal level has no reward");
        assertEquals(START_COINS, coins());
        assertEquals(20, LevelRewards.rewardFor(10).getCoins(), "Reward amounts are unchanged");
        assertEquals(30, LevelRewards.rewardFor(20).getCoins());
        assertEquals(40, LevelRewards.rewardFor(30).getCoins());
        assertEquals(50, LevelRewards.rewardFor(FINAL).getCoins());
        assertEquals(3, LevelRewards.rewardFor(FINAL).getDiamonds());
    }
}
