package engine;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import engine.ShardSpace.Mode;
import skilltree.ShardType;
import skilltree.ShardWallet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-181: a Shard Space clear was counted (towards unlocking the next
 * rarity) even when its shard reward failed to save. The reward is now
 * paid first and the clear only counts once it is saved. A save is made
 * to fail by putting a folder where its ".tmp" file is written. Every
 * test uses a temp folder, never the player's real save.
 */
final class ShardSpaceClearRegressionTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    @TempDir Path temp;
    private File walletFile;
    private File spaceFile;
    private ShardWallet wallet;
    private ShardSpace space;
    private int stages;

    @BeforeEach void setUp() {
        walletFile = temp.resolve("shards").toFile();
        spaceFile = temp.resolve("shard-space").toFile();
        wallet = ShardWallet.forFile(walletFile);
        space = ShardSpace.forFile(spaceFile);
        stages = ShardSpace.stagesFor(Mode.COMMON).size();
        assertTrue(space.startPlay(Mode.COMMON, DAY), "play starts");
    }

    @Test void clearAndPaymentBothSaved() {
        String reward = space.finishRun(Mode.COMMON, stages, stages, wallet, 1.0, new Random(1));

        assertEquals(1, space.clears(Mode.COMMON));
        int shards = wallet.get(ShardType.COMMON);
        assertTrue(shards > 0, "shards paid");
        assertEquals("+" + shards + " Common shards", reward);

        // Both survive a restart.
        assertEquals(1, ShardSpace.forFile(spaceFile).clears(Mode.COMMON));
        assertEquals(shards, ShardWallet.forFile(walletFile).get(ShardType.COMMON));
    }

    @Test void failedWalletSaveDoesNotCountTheClear() throws Exception {
        Path blocker = block(walletFile);

        String reward = space.finishRun(Mode.COMMON, stages, stages, wallet, 1.0, new Random(1));

        assertEquals("Couldn't save the shards", reward);
        assertEquals(0, space.clears(Mode.COMMON), "clear not counted in memory");
        assertEquals(0, wallet.get(ShardType.COMMON), "no shards in memory");
        assertEquals(ShardSpace.PLAYS_PER_DAY - 1, space.playsLeft(DAY), "the play stays used");

        Files.delete(blocker);
        ShardSpace reloaded = ShardSpace.forFile(spaceFile);
        assertEquals(0, reloaded.clears(Mode.COMMON), "clear not counted after restart");
        assertEquals(ShardSpace.PLAYS_PER_DAY - 1, reloaded.playsLeft(DAY));
        assertEquals(0, ShardWallet.forFile(walletFile).get(ShardType.COMMON));
    }

    @Test void failedClearSaveRollsBackTheCountButKeepsTheShards() throws Exception {
        Path blocker = block(spaceFile);

        String reward = space.finishRun(Mode.COMMON, stages, stages, wallet, 1.0, new Random(1));

        int shards = wallet.get(ShardType.COMMON);
        assertTrue(shards > 0, "shards paid");
        assertEquals("+" + shards + " Common shards", reward);
        assertEquals(0, space.clears(Mode.COMMON), "count rolled back in memory");

        Files.delete(blocker);
        ShardSpace reloaded = ShardSpace.forFile(spaceFile);
        assertEquals(0, reloaded.clears(Mode.COMMON), "count rolled back on disk");
        assertEquals(ShardSpace.PLAYS_PER_DAY - 1, reloaded.playsLeft(DAY), "plays untouched");
        assertEquals(shards, ShardWallet.forFile(walletFile).get(ShardType.COMMON), "shards kept");
    }

    @Test void failedPaymentNeverUnlocksTheNextRarity() throws Exception {
        // One clear short of unlocking Rare.
        for (int i = 0; i < ShardSpace.CLEARS_TO_UNLOCK - 1; i++)
            space.recordClear(Mode.COMMON, wallet, 1.0, new Random(i));
        assertFalse(space.isUnlocked(Mode.RARE));
        int shards = wallet.get(ShardType.COMMON);

        Path blocker = block(walletFile);
        space.recordClear(Mode.COMMON, wallet, 1.0, new Random(9));

        assertFalse(space.isUnlocked(Mode.RARE), "unpaid clear must not unlock Rare");
        assertEquals(ShardSpace.CLEARS_TO_UNLOCK - 1, space.clears(Mode.COMMON));
        assertEquals(shards, wallet.get(ShardType.COMMON));

        // Once saving works again, the next clear pays and unlocks.
        Files.delete(blocker);
        space.recordClear(Mode.COMMON, wallet, 1.0, new Random(10));
        assertTrue(space.isUnlocked(Mode.RARE));
        assertTrue(ShardSpace.forFile(spaceFile).isUnlocked(Mode.RARE), "unlock saved");
        assertTrue(ShardWallet.forFile(walletFile).get(ShardType.COMMON) > shards, "paid");
    }

    @Test void failedRunKeepsShardsAndClears() {
        space.recordClear(Mode.COMMON, wallet, 1.0, new Random(1));
        int shards = wallet.get(ShardType.COMMON);

        assertNull(space.finishRun(Mode.COMMON, stages - 1, stages, wallet, 1.0, new Random(2)));

        assertEquals(1, space.clears(Mode.COMMON));
        assertEquals(shards, wallet.get(ShardType.COMMON));
        assertEquals(1, ShardSpace.forFile(spaceFile).clears(Mode.COMMON));
    }

    /** Makes the next save of this file fail: a folder sits on its ".tmp" path. */
    private static Path block(final File file) throws Exception {
        Path blocker = file.toPath().resolveSibling(file.getName() + ".tmp");
        Files.createDirectory(blocker);
        return blocker;
    }
}
