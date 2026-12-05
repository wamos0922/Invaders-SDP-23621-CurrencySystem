import java.io.File;
import java.nio.file.Files;
import java.util.Collections;

import engine.DailyChallenge;
import item.ItemSystem;

/**
 * Standalone checks that challenges start with a fresh item run (GOG-110).
 * Uses a temporary save folder, so the player's real save is never touched.
 */
public final class ChallengeItemRunTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("challenge-item-run-test").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());

        // A previous run (e.g. a story run that reached level 7).
        ItemSystem previous = ItemSystem.forLevel(7);
        check(previous != null, "no item run started");

        // The bug: a challenge stage at level 14 got the previous run back.
        check(ItemSystem.forLevel(14) == previous, "forLevel above 1 should reuse the current run");

        // The fix: the challenge drops the previous run before its first
        // stage. The first stage builds the fresh run, after it has set
        // the selected ship's skill bonuses (GOG-189).
        DailyChallenge.startFreshItemRun(Collections.<String>emptyList());
        check(ItemSystem.current() == null, "challenge still holds the previous run's items");
        ItemSystem fresh = ItemSystem.forLevel(14);
        check(fresh != null && fresh != previous, "challenge still uses the previous run's items");

        // Stages of the same challenge share that fresh run.
        check(ItemSystem.forLevel(30) == fresh, "stage 2 did not keep the challenge's items");

        // The next challenge gets its own fresh run again.
        DailyChallenge.startFreshItemRun(null);
        check(ItemSystem.current() != fresh, "second challenge reused the first challenge's items");

        System.out.println("ChallengeItemRunTest: " + checks + " checks passed");
    }
}
