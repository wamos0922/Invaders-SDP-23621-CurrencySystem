package engine;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-179: diamonds whose wallet save failed were dropped when the player
 * left the Endless run. They are now kept in an unbanked journal and paid
 * on the next game start or wallet save, never twice. Every test uses a
 * temp save folder, never the player's real save.
 */
final class UnbankedDiamondsRegressionTest {
    @TempDir Path temp;
    private String oldSave;
    private File walletFile;
    private File journalFile;

    @BeforeEach void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        walletFile = temp.resolve("diamonds").toFile();
        journalFile = temp.resolve("unbanked-diamonds.properties").toFile();
        writeWallet(10);
        freshWallet();
    }

    @AfterEach void tearDown() {
        FileManager.failUnbankedWritesForTests = false;
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
        DiamondManager.resetInstanceForTests();
        FileManager.resetInstanceForTests();
    }

    /** Like starting the game again: the wallet is loaded from disk. */
    private static DiamondManager freshWallet() {
        DiamondManager.resetInstanceForTests();
        FileManager.resetInstanceForTests();
        return DiamondManager.getInstance();
    }

    private void writeWallet(int balance) throws Exception {
        Files.write(walletFile.toPath(), (balance + "\n").getBytes(StandardCharsets.UTF_8));
    }

    /** A folder where the wallet file should be: only the wallet save fails. */
    private void breakWalletSave() throws Exception {
        Files.delete(walletFile.toPath());
        Files.createDirectories(walletFile.toPath().resolve("blocked"));
    }

    private void fixWalletSave(int balance) throws Exception {
        Files.delete(walletFile.toPath().resolve("blocked"));
        Files.delete(walletFile.toPath());
        writeWallet(balance);
    }

    @Test void banksStraightIntoTheWalletWhenSavingWorks() {
        DiamondManager wallet = DiamondManager.getInstance();

        DiamondManager.BankResult result = wallet.bank(13);

        assertEquals(DiamondManager.BankResult.BANKED, result);
        assertEquals(23, freshWallet().getDiamonds(), "Saved to disk");
        assertEquals(0, wallet.getUnbanked());
        assertFalse(journalFile.exists());
    }

    @Test void failedWalletSaveKeepsTheDiamonds() throws Exception {
        DiamondManager wallet = DiamondManager.getInstance();
        breakWalletSave();

        DiamondManager.BankResult result = wallet.bank(9);

        assertEquals(DiamondManager.BankResult.KEPT_FOR_RETRY, result);
        assertEquals(10, wallet.getDiamonds(), "Wallet unchanged");
        assertEquals(9, wallet.getUnbanked());
        assertTrue(journalFile.exists(), "Kept on disk, not only in memory");
    }

    @Test void keptDiamondsArePaidWhenTheGameStartsAgain() throws Exception {
        DiamondManager.getInstance();
        breakWalletSave();
        DiamondManager.getInstance().bank(9);
        fixWalletSave(10);

        DiamondManager restarted = freshWallet();

        assertEquals(19, restarted.getDiamonds());
        assertEquals(0, restarted.getUnbanked());
        assertFalse(journalFile.exists());
        assertEquals(19, freshWallet().getDiamonds(), "Not paid again on the next start");
    }

    @Test void keptDiamondsArePaidOnTheNextWalletSave() throws Exception {
        DiamondManager wallet = DiamondManager.getInstance();
        breakWalletSave();
        wallet.bank(9);
        fixWalletSave(10);

        wallet.addDiamonds(1);

        assertEquals(20, wallet.getDiamonds());
        assertEquals(20, freshWallet().getDiamonds());
    }

    @Test void retryThatSavedTheWalletButNotTheJournalDoesNotPayTwice() throws Exception {
        // A retry set the wallet to 19 but was interrupted before removing
        // the journal.
        writeWallet(19);
        FileManager.getInstance().saveUnbankedDiamonds(9, 19);

        DiamondManager wallet = freshWallet();

        assertEquals(19, wallet.getDiamonds());
        assertEquals(0, wallet.getUnbanked());
        assertFalse(journalFile.exists());
    }

    @Test void retryInterruptedBeforeTheWalletSavePaysOnce() throws Exception {
        // The journal says the wallet should become 19, but it is still 10.
        FileManager.getInstance().saveUnbankedDiamonds(9, 19);

        DiamondManager wallet = freshWallet();

        assertEquals(19, wallet.getDiamonds());
        assertEquals(19, freshWallet().getDiamonds());
    }

    @Test void paidJournalThatCannotBeRemovedLocksTheWallet() throws Exception {
        // Review (Akif): a retry saved the wallet (10 -> 19) but removing
        // the journal failed. Changing the wallet now would stop it matching
        // applyTo, and the 9 would be paid a second time.
        writeWallet(19);
        FileManager.getInstance().saveUnbankedDiamonds(9, 19);
        FileManager.failUnbankedWritesForTests = true;
        DiamondManager wallet = freshWallet();

        assertFalse(wallet.trySpend(5), "No spending while the paid journal is stuck");
        wallet.addDiamonds(1);
        assertEquals(19, wallet.getDiamonds(), "Wallet unchanged");
        assertEquals(1, wallet.getUnbanked(), "The new diamond is kept, not lost");

        FileManager.failUnbankedWritesForTests = false;
        wallet.retryUnbanked();
        assertEquals(20, wallet.getDiamonds(), "Only the new diamond is added");
        assertFalse(journalFile.exists());
        assertEquals(20, freshWallet().getDiamonds(), "The 9 are not paid again after a restart");
    }

    @Test void nothingCanBeSavedKeepsThemForTheSession() throws Exception {
        DiamondManager wallet = DiamondManager.getInstance();
        File notAFolder = temp.resolve("not-a-folder").toFile();
        Files.write(notAFolder.toPath(), new byte[] {1});
        System.setProperty("game.saveDirectory", notAFolder.getAbsolutePath());

        assertEquals(DiamondManager.BankResult.KEPT_FOR_RETRY, wallet.bank(9));
        assertEquals(9, wallet.getUnbanked(), "Kept in memory");

        System.setProperty("game.saveDirectory", temp.toString());
        wallet.retryUnbanked();
        assertEquals(19, wallet.getDiamonds());
        assertEquals(0, wallet.getUnbanked());
    }

    @Test void endlessResultsShowBankedAndWaitingDiamonds() throws Exception {
        DiamondManager.getInstance();
        breakWalletSave();
        GameState end = new GameState(8, 900, 0, 120, 45, 13, 6, 4);

        GameState after = EndlessRunSummary.bankPending(end);
        EndlessRunSummary summary = EndlessRunSummary.of(after, 1, 10);

        assertEquals(0, after.getPendingDiamonds(), "Nothing left to drop");
        assertEquals(0, summary.getDiamondsBanked());
        assertEquals(13, summary.getDiamondsWaiting());
    }
}
