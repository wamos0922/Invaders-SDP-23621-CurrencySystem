package skilltree;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.Ship.ShipType;
import skilltree.SkillTreeProgress.Unlock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-186: an unlock saved the shards and the tree in two writes, so a game
 * that stopped in between lost the shards without the node. The shards are
 * now paid together with a note of the unlock, and the next start finishes
 * the unlock or gives the shards back. "The game stops" is a throw from
 * {@link SkillTreeProgress#afterPaymentForTests}; a save is made to fail
 * by putting a folder where its ".tmp" file is written. Every test uses a
 * temp folder, never the player's real save.
 */
final class SkillTreeUnlockRegressionTest {
    private static final int START = 1000;
    /**
     * Wallet mark of a paid unlock, as SkillTreeProgress.PENDING_MARK.
     * Spelled out so this test also compiles against the code before the
     * fix (with only the test hook added), for the before/after run.
     */
    private static final String NOTE = "skill-unlock";

    @TempDir Path temp;
    private File walletFile;
    private File treeFile;
    private List<SkillNode> armor;
    private List<SkillNode> fastMove;

    @BeforeEach void setUp() {
        walletFile = temp.resolve("shards").toFile();
        treeFile = temp.resolve("skill-tree").toFile();
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        for (ShardType type : ShardType.values())
            assertTrue(wallet.add(type, START));
        armor = SkillTreeCatalog.nodes(ShipType.STANDARD, SkillBranch.ARMOR);
        fastMove = SkillTreeCatalog.nodes(ShipType.FAST_MOVE, SkillBranch.SPECIALTY);
    }

    @AfterEach void tearDown() {
        SkillTreeProgress.afterPaymentForTests = null;
    }

    /** Like a restart: fresh objects reading the files. */
    private SkillTreeProgress reload() {
        return SkillTreeProgress.forFile(treeFile, ShardWallet.forFile(walletFile));
    }

    private static int[] left(ShardWallet wallet) {
        int[] counts = new int[ShardType.values().length];
        for (ShardType type : ShardType.values())
            counts[type.ordinal()] = wallet.get(type);
        return counts;
    }

    private static int[] afterPaying(int[] before, int[] cost) {
        int[] after = before.clone();
        for (int i = 0; i < after.length; i++)
            after[i] -= cost[i];
        return after;
    }

    private static int[] full() {
        int[] counts = new int[ShardType.values().length];
        java.util.Arrays.fill(counts, START);
        return counts;
    }

    /** @return Note of an unlock, e.g. "armor;1;10,0,0,0,0". */
    private static String note(String key, int target, int[] cost) {
        StringBuilder text = new StringBuilder(key + ";" + target + ";");
        for (int i = 0; i < cost.length; i++)
            text.append(i == 0 ? "" : ",").append(cost[i]);
        return text.toString();
    }

    /** Stops the next unlock right after its shards are paid. */
    private static void stopAfterPayment() {
        SkillTreeProgress.afterPaymentForTests = () -> {
            throw new IllegalStateException("game stopped");
        };
    }

    private static Path block(File file) throws Exception {
        return Files.createDirectory(file.toPath().resolveSibling(file.getName() + ".tmp"));
    }

    @Test void normalUnlockIsSavedAfterRestart() {
        SkillTreeProgress progress = reload();
        assertEquals(Unlock.OK, progress.unlock(ShipType.STANDARD, armor.get(0)));

        SkillTreeProgress restarted = reload();
        assertEquals(NodeState.OWNED, restarted.state(ShipType.STANDARD, armor.get(0)));
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertArrayEquals(afterPaying(full(), armor.get(0).getCostArray()), left(wallet));
        assertNull(wallet.getMark(NOTE), "No note left after a normal unlock");
    }

    @Test void unlockStoppedAfterPaymentIsFinishedOnNextStart() {
        SkillTreeProgress progress = reload();
        stopAfterPayment();
        assertThrows(IllegalStateException.class, () -> progress.unlock(ShipType.STANDARD, armor.get(0)));
        SkillTreeProgress.afterPaymentForTests = null;
        // On disk: shards paid, tree not saved, note left.
        assertEquals(0, SaveFile.count(SaveFile.read(treeFile), "armor"));

        SkillTreeProgress restarted = reload();

        assertEquals(NodeState.OWNED, restarted.state(ShipType.STANDARD, armor.get(0)), "Finished on start");
        assertEquals(1, SaveFile.count(SaveFile.read(treeFile), "armor"), "And saved");
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertArrayEquals(afterPaying(full(), armor.get(0).getCostArray()), left(wallet), "Paid once");
        assertNull(wallet.getMark(NOTE), "Note dropped");
        // A second restart changes nothing.
        reload();
        assertArrayEquals(afterPaying(full(), armor.get(0).getCostArray()),
                left(ShardWallet.forFile(walletFile)));
        assertEquals(1, reload().owned(ShipType.STANDARD, SkillBranch.ARMOR));
    }

    @Test void unlockThatCantBeFinishedGivesTheShardsBack() throws Exception {
        SkillTreeProgress progress = reload();
        assertEquals(Unlock.OK, progress.unlock(ShipType.STANDARD, armor.get(0)));
        int[] beforeSecond = left(ShardWallet.forFile(walletFile));
        stopAfterPayment();
        assertThrows(IllegalStateException.class, () -> progress.unlock(ShipType.STANDARD, armor.get(1)));
        SkillTreeProgress.afterPaymentForTests = null;
        // The tree file no longer matches the note (e.g. it was reset).
        Properties reset = SaveFile.read(treeFile);
        reset.setProperty("armor", "0");
        assertTrue(SaveFile.write(treeFile, reset, "test"));

        SkillTreeProgress restarted = reload();

        assertEquals(0, restarted.owned(ShipType.STANDARD, SkillBranch.ARMOR), "Tree kept as saved");
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertArrayEquals(beforeSecond, left(wallet), "Second node's shards given back");
        assertNull(wallet.getMark(NOTE));
    }

    @Test void failedTreeSaveGivesTheShardsBack() throws Exception {
        SkillTreeProgress progress = reload();
        Path blocker = block(treeFile);

        assertEquals(Unlock.SAVE_FAILED, progress.unlock(ShipType.STANDARD, armor.get(0)));

        assertEquals(NodeState.AVAILABLE, progress.state(ShipType.STANDARD, armor.get(0)));
        assertArrayEquals(full(), left(ShardWallet.forFile(walletFile)), "Nothing spent");
        assertNull(ShardWallet.forFile(walletFile).getMark(NOTE));
        Files.delete(blocker);
        assertEquals(Unlock.OK, reload().unlock(ShipType.STANDARD, armor.get(0)), "Can buy it after");
    }

    @Test void failedWalletSaveChangesNothing() throws Exception {
        SkillTreeProgress progress = reload();
        Path blocker = block(walletFile);

        assertEquals(Unlock.SAVE_FAILED, progress.unlock(ShipType.STANDARD, armor.get(0)));

        Files.delete(blocker);
        SkillTreeProgress restarted = reload();
        assertEquals(0, restarted.owned(ShipType.STANDARD, SkillBranch.ARMOR));
        assertArrayEquals(full(), left(ShardWallet.forFile(walletFile)));
    }

    @Test void stoppedSpecialtyUnlockOnlyTouchesThatShip() {
        SkillTreeProgress progress = reload();
        stopAfterPayment();
        assertThrows(IllegalStateException.class, () -> progress.unlock(ShipType.FAST_MOVE, fastMove.get(0)));
        SkillTreeProgress.afterPaymentForTests = null;

        SkillTreeProgress restarted = reload();

        for (ShipType ship : ShipType.values())
            assertEquals(ship == ShipType.FAST_MOVE ? 1 : 0, restarted.owned(ship, SkillBranch.SPECIALTY),
                    ship + " specialty");
        assertEquals(0, restarted.owned(ShipType.FAST_MOVE, SkillBranch.ARMOR));
        assertEquals(0, restarted.owned(ShipType.FAST_MOVE, SkillBranch.SALVAGE));
    }

    @Test void noteLeftAfterTheNodeWasSavedIsJustDropped() {
        SkillTreeProgress progress = reload();
        assertEquals(Unlock.OK, progress.unlock(ShipType.STANDARD, armor.get(0)));
        int[] paid = left(ShardWallet.forFile(walletFile));
        // As if the game stopped right before the note was dropped.
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertTrue(wallet.applyWithMark(new int[paid.length], NOTE,
                note("armor", 1, armor.get(0).getCostArray())));

        SkillTreeProgress restarted = reload();

        assertEquals(1, restarted.owned(ShipType.STANDARD, SkillBranch.ARMOR));
        assertArrayEquals(paid, left(ShardWallet.forFile(walletFile)), "Not refunded, not paid twice");
        assertNull(ShardWallet.forFile(walletFile).getMark(NOTE));
    }

    @Test void unreadableNoteIsDroppedWithoutChanges() {
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertTrue(wallet.applyWithMark(new int[ShardType.values().length],
                NOTE, "armor;x;broken"));

        SkillTreeProgress restarted = reload();

        assertEquals(0, restarted.owned(ShipType.STANDARD, SkillBranch.ARMOR));
        assertArrayEquals(full(), left(ShardWallet.forFile(walletFile)));
        assertNull(ShardWallet.forFile(walletFile).getMark(NOTE));
    }

    @Test void otherMarksInTheWalletAreKept() {
        ShardWallet wallet = ShardWallet.forFile(walletFile);
        assertTrue(wallet.applyWithMark(new int[ShardType.values().length], "daily", "2026-12-05"));
        stopAfterPayment();
        assertThrows(IllegalStateException.class, () -> reload().unlock(ShipType.STANDARD, armor.get(0)));
        SkillTreeProgress.afterPaymentForTests = null;

        reload();

        assertEquals("2026-12-05", ShardWallet.forFile(walletFile).getMark("daily"),
                "GOG-180's daily claim survives");
    }

    @Test void failedTreeSaveAndFailedRefundAreRetriedWithoutUnlocking() throws Exception {
        SkillTreeProgress progress = reload();
        Path treeBlocker = block(treeFile);

        // Let the initial payment succeed, then block the wallet save so
        // the refund cannot be persisted after the tree save fails.
        SkillTreeProgress.afterPaymentForTests = () -> {
            try {
                block(walletFile);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };

        Unlock result = progress.unlock(ShipType.STANDARD, armor.get(0));
        SkillTreeProgress.afterPaymentForTests = null;

        assertTrue(progress.hasPendingRefund(), "A failed refund must leave a durable retry record");

        // The tree is readable again, but keep the wallet blocked to prove
        // that a failed retry remains pending instead of completing the node.
        Files.delete(treeBlocker);
        SkillTreeProgress firstRetry = reload();
        assertTrue(firstRetry.hasPendingRefund(), "The refund must stay pending while saving still fails");
        assertEquals(NodeState.AVAILABLE, firstRetry.state(ShipType.STANDARD, armor.get(0)),
                "A failed refund retry must not unlock the node");

        // Once the wallet can be written again, the next retry must refund it.
        Files.delete(walletFile.toPath().resolveSibling(walletFile.getName() + ".tmp"));
        SkillTreeProgress restarted = reload();
        ShardWallet wallet = ShardWallet.forFile(walletFile);

        assertAll("A failed unlock must be refunded, not completed later",
                () -> assertEquals(Unlock.SAVE_FAILED, result,
                        "The player should be told the unlock did not complete"),
                () -> assertEquals(NodeState.AVAILABLE,
                        restarted.state(ShipType.STANDARD, armor.get(0)),
                        "The skill tree must keep its original progress"),
                () -> assertArrayEquals(full(), left(wallet),
                        "The original shard balance must be restored"),
                () -> assertNull(wallet.getMark(NOTE),
                        "The pending refund must be cleared after it succeeds"));
    }
}
