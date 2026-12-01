import java.io.File;
import java.nio.file.Files;

import engine.EndlessBestWave;

/**
 * Standalone checks for the endless best wave record (GOG-142). Uses
 * temporary save folders, so the player's real save is never touched.
 */
public final class EndlessBestWaveTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        File profileA = Files.createTempDirectory("best-wave-a").toFile();
        File profileB = Files.createTempDirectory("best-wave-b").toFile();
        System.setProperty("game.saveDirectory", profileA.getAbsolutePath());

        check(EndlessBestWave.get() == 0, "a new profile should have no best wave");
        check(EndlessBestWave.record(7), "first run should be a new best");
        check(EndlessBestWave.get() == 7, "best wave should be 7");

        // The record only goes up.
        check(!EndlessBestWave.record(5), "a lower wave is not a new best");
        check(!EndlessBestWave.record(7), "the same wave is not a new best");
        check(EndlessBestWave.get() == 7, "best wave changed by a worse run");
        check(EndlessBestWave.record(12), "a higher wave is a new best");
        check(EndlessBestWave.get() == 12, "best wave should be 12");
        check(new File(profileA, "endless-best-wave").exists(), "best wave not saved to disk");

        // Each profile has its own record.
        System.setProperty("game.saveDirectory", profileB.getAbsolutePath());
        check(EndlessBestWave.get() == 0, "profile B sees profile A's record");
        check(EndlessBestWave.record(3), "profile B's first run is a new best");
        System.setProperty("game.saveDirectory", profileA.getAbsolutePath());
        check(EndlessBestWave.get() == 12, "profile B changed profile A's record");

        System.out.println("EndlessBestWaveTest: " + checks + " checks passed");
    }
}
