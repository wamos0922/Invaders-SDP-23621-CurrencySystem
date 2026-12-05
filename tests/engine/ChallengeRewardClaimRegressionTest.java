package engine;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import skilltree.ShardType;
import skilltree.ShardWallet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-180: the daily/weekly claim and its shards were saved in two
 * different files, so they could disagree: a claim saved without its
 * shards, or shards paid while the claim was lost. The claim is now saved
 * with the shards in one write. A save is made to fail by putting a
 * folder where its ".tmp" file is written. Every test uses a temp folder,
 * never the player's real save.
 */
final class ChallengeRewardClaimRegressionTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 4);
    /** Rolls no Mythic bonus, so the weekly reward is fixed. */
    private static final Random NO_MYTHIC = new Random() {
        @Override public double nextDouble() {
            return 0.99;
        }
    };

    @TempDir Path temp;
    private File claimsFile;
    private File walletFile;

    @BeforeEach void setUp() {
        claimsFile = temp.resolve("challenge-claims").toFile();
        walletFile = temp.resolve("shards").toFile();
    }

    @Test void failedShardSaveLeavesTheRewardUnclaimed() throws Exception {
        ChallengeRewards rewards = ChallengeRewards.forFile(claimsFile);
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        Path blocker = block(walletFile);

        String text = rewards.claimDaily(FRIDAY, wallet, 1.0);

        assertTrue(text.startsWith("Couldn't"), "Player is told: " + text);
        assertFalse(rewards.isDailyClaimed(FRIDAY), "Not claimed without shards");
        assertEquals(0, wallet.get(ShardType.COMMON));

        // After a restart the reward can still be claimed, and is paid once.
        Files.delete(blocker);
        ChallengeRewards reloaded = ChallengeRewards.forFile(claimsFile);
        ShardWallet reloadedWallet = ShardWallet.forFile(walletFile);
        assertFalse(reloaded.isDailyClaimed(FRIDAY), "Not claimed on disk either");
        assertEquals("+10 Common, +3 Rare, +1 Epic shards",
                reloaded.claimDaily(FRIDAY, reloadedWallet, 1.0));
        assertEquals(10, ShardWallet.forFile(walletFile).get(ShardType.COMMON));
    }

    @Test void failedClaimSaveStillPaysTheRewardOnce() throws Exception {
        ChallengeRewards rewards = ChallengeRewards.forFile(claimsFile);
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        Path blocker = block(claimsFile);

        String text = rewards.claimDaily(FRIDAY, wallet, 1.0);

        assertEquals("+10 Common, +3 Rare, +1 Epic shards", text,
                "A claim file that can't be saved must not cost the reward");
        assertEquals(10, wallet.get(ShardType.COMMON));
        assertTrue(rewards.isDailyClaimed(FRIDAY));

        // Restart: the claim was saved with the shards, so no second payment.
        Files.delete(blocker);
        ShardWallet reloadedWallet = ShardWallet.forFile(walletFile);
        assertNull(ChallengeRewards.forFile(claimsFile).claimDaily(FRIDAY, reloadedWallet, 1.0),
                "Already paid today");
        assertEquals(10, ShardWallet.forFile(walletFile).get(ShardType.COMMON), "Paid once");
    }

    @Test void lostClaimFileNeverPaysTheDailyTwice() throws Exception {
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertNotNull(ChallengeRewards.forFile(claimsFile).claimDaily(FRIDAY, wallet, 1.0));
        Files.delete(claimsFile.toPath()); // e.g. its save was lost in a crash

        ChallengeRewards reloaded = ChallengeRewards.forFile(claimsFile);
        assertNull(reloaded.claimDaily(FRIDAY, ShardWallet.forFile(walletFile), 1.0),
                "The shards' save already says today is paid");
        assertTrue(reloaded.isDailyClaimed(FRIDAY), "Menu shows it as claimed again");
        assertEquals(10, ShardWallet.forFile(walletFile).get(ShardType.COMMON), "Paid once");
    }

    @Test void lostClaimFileNeverPaysTheWeeklyTwice() throws Exception {
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertNotNull(ChallengeRewards.forFile(claimsFile).claimWeekly(FRIDAY, wallet, 1.0, NO_MYTHIC));
        Files.delete(claimsFile.toPath());

        ChallengeRewards reloaded = ChallengeRewards.forFile(claimsFile);
        assertNull(reloaded.claimWeekly(FRIDAY.plusDays(1), ShardWallet.forFile(walletFile), 1.0, NO_MYTHIC),
                "Same week, already paid");
        assertEquals(25, ShardWallet.forFile(walletFile).get(ShardType.COMMON), "Paid once");

        // The next week still pays.
        assertNotNull(reloaded.claimWeekly(FRIDAY.plusDays(7), ShardWallet.forFile(walletFile), 1.0, NO_MYTHIC));
        assertEquals(50, ShardWallet.forFile(walletFile).get(ShardType.COMMON));
    }

    @Test void otherShardChangesKeepThePaidMark() {
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertNotNull(ChallengeRewards.forFile(claimsFile).claimDaily(FRIDAY, wallet, 1.0));
        // Spending shards (skill tree, converter) rewrites the same save.
        assertTrue(wallet.spend(ShardReward.of(4, 0, 0, 0, 0)));
        assertTrue(claimsFile.delete());

        assertNull(ChallengeRewards.forFile(claimsFile).claimDaily(FRIDAY, ShardWallet.forFile(walletFile), 1.0),
                "Mark survives later shard saves");
        assertEquals(6, ShardWallet.forFile(walletFile).get(ShardType.COMMON));
    }

    /** Makes the next save of this file fail: a folder sits on its ".tmp" path. */
    private static Path block(final File file) throws Exception {
        Path blocker = file.toPath().resolveSibling(file.getName() + ".tmp");
        Files.createDirectory(blocker);
        return blocker;
    }
}
