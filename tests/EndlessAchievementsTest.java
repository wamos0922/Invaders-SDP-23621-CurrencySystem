import java.io.File;
import java.nio.file.Files;
import java.util.List;

import engine.Achievement;
import engine.AchievementManager;
import engine.EndlessBestWave;
import engine.EndlessMode;
import engine.EndlessRunSummary;

/**
 * GOG-143: endless achievements.
 *
 * Plays through endless runs with a fresh save folder and checks that each
 * endless achievement unlocks at the right moment, shows its progress, and
 * survives a reload.
 */
public final class EndlessAchievementsTest {
    private static int checks;

    private static void check(final boolean ok, final String message) {
        checks++;
        if (!ok)
            throw new AssertionError(message);
    }

    private static boolean has(final List<Achievement> list, final String id) {
        for (Achievement a : list)
            if (a.getId().equals(id))
                return true;
        return false;
    }

    private static Achievement find(final AchievementManager m, final String id) {
        for (Achievement a : m.getAchievements())
            if (a.getId().equals(id))
                return a;
        throw new AssertionError("missing achievement " + id);
    }

    private static final long MINUTE = 60000;

    /** Ends a run like Core does: best wave record first, then the run-ended hook. */
    private static void endRun(final int lastWaveCleared, final int bosses) {
        EndlessBestWave.record(lastWaveCleared + 1);
        EndlessMode.fireRunEnded(new EndlessRunSummary(lastWaveCleared, lastWaveCleared, bosses, 10, 100, 0));
    }

    /** Makes the game use this manager, as it does for the loaded profile. */
    private static void useInGame(final AchievementManager manager) throws Exception {
        java.lang.reflect.Field f = engine.Core.class.getDeclaredField("achievementManager");
        f.setAccessible(true);
        f.set(null, manager);
    }

    public static void main(final String[] args) throws Exception {
        File dir = Files.createTempDirectory("gog143").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());

        AchievementManager m = new AchievementManager();
        useInGame(m);
        check(m.getEndlessAchievements().size() == 10, "10 endless achievements");
        check(m.getAchievements().size() == 43, "43 achievements in total");
        for (Achievement a : m.getEndlessAchievements())
            check(!a.isUnlocked(), a.getId() + " starts locked");

        // Run 1: hit on every wave, 3 lives, short waves
        m.recordEndlessRunStarted();
        for (int wave = 1; wave <= 9; wave++)
            check(m.recordEndlessWaveCleared(wave, true, 3, false, 20000).isEmpty(), "wave " + wave + " unlocks nothing");
        List<Achievement> w10 = m.recordEndlessWaveCleared(10, true, 3, true, 30000);
        check(has(w10, "endless_wave10"), "wave 10 unlocks Bronze Voyager");
        check(has(w10, AchievementManager.ENDLESS_BOSS_ID), "boss wave unlocks Deep Space Slayer");
        check(!has(w10, AchievementManager.CLEAN_SWEEP_ID), "a hit wave is not a Clean Sweep");
        check(!has(w10, AchievementManager.LAST_STAND_ID), "3 lives is not a Last Stand");

        // Clean Sweep and Last Stand
        check(has(m.recordEndlessWaveCleared(11, false, 3, false, 20000), AchievementManager.CLEAN_SWEEP_ID), "no hit unlocks Clean Sweep");
        check(has(m.recordEndlessWaveCleared(12, true, 1, false, 20000), AchievementManager.LAST_STAND_ID), "1 life left unlocks Last Stand");

        // Marathon: 15 minutes of play in one run (12 waves so far = 4 min 10 s)
        check(!has(m.recordEndlessWaveCleared(13, true, 2, false, 10 * MINUTE), AchievementManager.MARATHON_ID), "14 min is not enough");
        check(has(m.recordEndlessWaveCleared(14, true, 2, false, MINUTE), AchievementManager.MARATHON_ID), "15 min unlocks Marathon");

        // Run ends the way Core ends it: best wave record (GOG-142), then the hook
        endRun(14, 1);
        check(m.getProgressText(find(m, AchievementManager.VETERAN_ID)).equals("1/10"), "veteran 1/10");
        check(m.getProgressText(find(m, "endless_wave25")).equals("14/25"), "voyager progress uses the best wave record");
        check(m.getProgressText(find(m, AchievementManager.SECTOR_EXPLORER_ID)).equals("14/40"), "sector progress uses the best wave record");
        check(m.takeRunEndedUnlocks().isEmpty(), "run 1 unlocks nothing at the end");

        // Run 2: a new run starts the boss count again; Boss Rush needs 5 in one run
        m.recordEndlessRunStarted();
        check(m.getRunBossesBeaten() == 0, "new run, no bosses yet");
        for (int boss = 1; boss <= 3; boss++)
            check(!has(m.recordEndlessWaveCleared(boss * 10, true, 3, true, 30000), AchievementManager.BOSS_RUSH_ID), "boss " + boss + " is not Boss Rush yet");
        check(!find(m, AchievementManager.SECTOR_EXPLORER_ID).isUnlocked(), "wave 30 is not the 5th sector yet");
        List<Achievement> w40 = m.recordEndlessWaveCleared(40, true, 3, true, 30000);
        check(has(w40, AchievementManager.SECTOR_EXPLORER_ID), "clearing wave 40 reaches the 5th sector");
        check(!has(w40, AchievementManager.BOSS_RUSH_ID), "4 bosses is not Boss Rush yet");
        check(has(m.recordEndlessWaveCleared(50, true, 3, true, 30000), AchievementManager.BOSS_RUSH_ID), "5th boss in one run unlocks Boss Rush");
        check(find(m, "endless_wave25").isUnlocked() && find(m, "endless_wave50").isUnlocked(), "Silver and Gold Voyager unlock");
        endRun(50, 5);

        // Reload: best wave, run count and unlocks are kept per profile
        AchievementManager reloaded = new AchievementManager();
        check(find(reloaded, AchievementManager.BOSS_RUSH_ID).isUnlocked(), "Boss Rush saved");
        check(reloaded.getProgressText(find(reloaded, AchievementManager.VETERAN_ID)).equals("2/10"), "run count saved");
        check(reloaded.getProgressText(find(reloaded, "endless_wave50")).equals("UNLOCKED"), "Gold Voyager saved");

        // 8 more runs for Endless Veteran
        useInGame(reloaded);
        for (int run = 3; run <= 9; run++)
            endRun(3, 0);
        check(reloaded.takeRunEndedUnlocks().isEmpty(), "9 runs: nothing for the summary screen yet");
        endRun(3, 0);
        check(find(reloaded, AchievementManager.VETERAN_ID).isUnlocked(), "10 runs unlock Endless Veteran");
        List<Achievement> shown = reloaded.takeRunEndedUnlocks();
        check(shown.size() == 1 && shown.get(0).getId().equals(AchievementManager.VETERAN_ID), "the summary screen gets Endless Veteran");
        check(reloaded.takeRunEndedUnlocks().isEmpty(), "it is shown only once");
        check(reloaded.getProgressText(find(reloaded, "endless_wave50")).equals("UNLOCKED"), "best wave kept, 50 is not lowered by a short run");
        for (Achievement a : reloaded.getEndlessAchievements())
            check(a.isUnlocked(), a.getId() + " unlocked at the end");

        // Every endless achievement has a description for the screen
        for (Achievement a : reloaded.getEndlessAchievements())
            check(!reloaded.getRequirementText(a).isEmpty(), a.getId() + " has a description");

        System.out.println("EndlessAchievementsTest: " + checks + " checks passed");
    }
}
