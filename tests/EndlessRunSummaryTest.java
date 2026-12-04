import java.io.File;
import java.nio.file.Files;

import engine.DiamondManager;
import engine.EndlessBosses;
import engine.EndlessRunSummary;
import engine.GameState;

/**
 * Standalone checks for the endless run summary (GOG-141). Uses a
 * temporary save folder, so the player's real diamonds are never touched.
 */
public final class EndlessRunSummaryTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("endless-run-summary-test").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());
        DiamondManager wallet = DiamondManager.getInstance();
        int every = EndlessBosses.BOSS_EVERY;

        // Boss waves counted from the boss interval, not a fixed number.
        check(EndlessRunSummary.bossWavesBetween(1, 0) == 0, "no waves, no bosses");
        check(EndlessRunSummary.bossWavesBetween(1, every - 1) == 0, "just before the first boss");
        check(EndlessRunSummary.bossWavesBetween(1, every) == 1, "first boss wave cleared");
        check(EndlessRunSummary.bossWavesBetween(1, every * 3 + 2) == 3, "three boss waves");
        check(EndlessRunSummary.bossWavesBetween(every + 1, every * 2) == 1, "run started after a boss wave");

        // Dying no longer forfeits: everything pending is banked.
        int start = wallet.getDiamonds();
        // Died on wave 7: Core leaves the level one past it, lives 0, 13 pending.
        GameState dead = new GameState(8, 900, 0, 120, 45, 13, 6, 4);
        GameState banked = EndlessRunSummary.bankPending(dead);
        check(wallet.getDiamonds() == start + 13, "pending diamonds lost on death, wallet " + wallet.getDiamonds());
        check(banked.getPendingDiamonds() == 0, "pending not cleared");
        check(banked.getScore() == 900 && banked.getShipsDestroyed() == 45
                && banked.getLevelsCompletedRun() == 6 && banked.getLivesRemaining() == 0,
                "banking changed something other than pending diamonds");
        check(EndlessRunSummary.bankPending(banked) == banked, "nothing pending should change nothing");
        check(wallet.getDiamonds() == start + 13, "banked twice");

        // The summary of that run.
        EndlessRunSummary summary = EndlessRunSummary.of(banked, 1, start);
        check(summary.getLastWaveCleared() == 6, "last wave cleared should be 6, is " + summary.getLastWaveCleared());
        check(summary.getWavesCleared() == 6, "waves cleared");
        check(summary.getKills() == 45, "kills");
        check(summary.getScore() == 900, "score");
        check(summary.getDiamondsBanked() == 13, "diamonds banked should be 13, is " + summary.getDiamondsBanked());
        check(summary.getBossesBeaten() == EndlessRunSummary.bossWavesBetween(1, 6), "bosses beaten");

        // Died on wave 1 with nothing: an empty but valid summary.
        EndlessRunSummary nothing = EndlessRunSummary.of(new GameState(2, 0, 0, 3, 0, 0, 0, 0), 1, wallet.getDiamonds());
        check(nothing.getLastWaveCleared() == 0 && nothing.getDiamondsBanked() == 0
                && nothing.getBossesBeaten() == 0, "empty run summary");

        // If the wallet cannot be saved, the diamonds are kept instead of
        // vanishing (review by Akif, GOG-179) and banked on a retry. A file
        // in place of the save folder makes every save fail.
        File notAFolder = new File(dir, "not-a-folder");
        Files.write(notAFolder.toPath(), new byte[] {1});
        System.setProperty("game.saveDirectory", notAFolder.getAbsolutePath());
        int before = wallet.getDiamonds();
        GameState unsaved = new GameState(5, 300, 0, 40, 12, 9, 3, 0);
        GameState kept = EndlessRunSummary.bankPending(unsaved);
        check(wallet.getDiamonds() == before, "wallet changed although the save failed");
        check(wallet.getUnbanked() == 9, "diamonds lost when the save failed, kept " + wallet.getUnbanked());
        check(EndlessRunSummary.of(kept, 1, before).getDiamondsWaiting() == 9,
                "summary should say 9 diamonds are waiting");
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());
        wallet.retryUnbanked();
        check(wallet.getDiamonds() == before + 9 && wallet.getUnbanked() == 0,
                "banking did not work again once saving works");

        // Saved to disk, not just in memory.
        File[] saved = dir.listFiles((d, name) -> !name.equals("not-a-folder"));
        check(saved != null && saved.length > 0, "nothing saved to the save folder");

        System.out.println("EndlessRunSummaryTest: " + checks + " checks passed");
    }
}
