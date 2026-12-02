import java.io.File;
import java.nio.file.Files;
import java.util.List;

import engine.Achievement;
import engine.AchievementManager;

/**
 * GOG-148: story and boss achievements.
 *
 * Plays through story progress with a fresh save folder and checks that
 * each new achievement unlocks at the right moment, shows the right
 * progress, and survives a reload.
 */
public final class StoryAchievementsTest {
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

    public static void main(final String[] args) throws Exception {
        File dir = Files.createTempDirectory("gog148").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());

        AchievementManager m = new AchievementManager();
        check(m.getStoryAchievements().size() == 12, "12 story and boss achievements");
        check(m.getAchievements().size() == 43, "21 old + 12 story + 10 endless (GOG-143) achievements");
        for (Achievement a : m.getStoryAchievements())
            check(!a.isUnlocked(), a.getId() + " starts locked");

        // Flight School
        check(m.recordTutorialCompleted() != null, "tutorial unlocks Flight School");
        check(m.recordTutorialCompleted() == null, "Flight School unlocks once");

        // Act 1, levels 1-9: progress only
        for (int level = 1; level <= 9; level++)
            check(m.recordStoryLevelCleared(level, true, -1).isEmpty(), "level " + level + " unlocks nothing");
        check(m.getProgressText(find(m, "story_act1")).equals("9/10"), "act 1 progress 9/10");
        check(m.getProgressText(find(m, AchievementManager.HALFWAY_ID)).equals("9/20"), "halfway progress 9/20");

        // Level 10: the AI Warship, no damage, under a minute
        List<Achievement> l10 = m.recordStoryLevelCleared(10, false, 30000);
        check(has(l10, "story_act1"), "level 10 completes Act 1");
        check(has(l10, "boss_ai_warship"), "level 10 unlocks Warship Down");
        check(has(l10, AchievementManager.UNTOUCHABLE_ID), "no damage unlocks Untouchable");
        check(has(l10, AchievementManager.SPEED_KILL_ID), "30 s fight unlocks Speed Kill");
        check(m.getProgressText(find(m, AchievementManager.BOSS_HUNTER_ID)).equals("1/4"), "boss hunter 1/4");

        // Replaying a level does not count twice
        check(m.recordStoryLevelCleared(10, false, 1000).isEmpty(), "replaying level 10 unlocks nothing new");
        check(m.getProgressText(find(m, AchievementManager.BOSS_HUNTER_ID)).equals("1/4"), "replay keeps 1/4");

        // Act 2: a slow fight with damage still counts for the boss itself
        for (int level = 11; level <= 19; level++)
            m.recordStoryLevelCleared(level, true, -1);
        List<Achievement> l20 = m.recordStoryLevelCleared(20, true, 90000);
        check(has(l20, "boss_tempest_queen"), "level 20 unlocks Calm After the Storm");
        check(has(l20, "story_act2"), "level 20 completes Act 2");
        check(has(l20, AchievementManager.HALFWAY_ID), "20 levels unlock Halfway There");
        check(!has(l20, AchievementManager.SPEED_KILL_ID), "Speed Kill is not repeated");

        // Not a boss level: no boss achievements, even with a fast clear
        check(m.recordStoryLevelCleared(21, false, -1).isEmpty(), "level 21 unlocks nothing");

        // Reload from disk: progress and unlocks are kept per profile
        AchievementManager reloaded = new AchievementManager();
        check(find(reloaded, "boss_ai_warship").isUnlocked(), "Warship Down saved");
        check(find(reloaded, AchievementManager.FLIGHT_SCHOOL_ID).isUnlocked(), "Flight School saved");
        check(reloaded.getProgressText(find(reloaded, AchievementManager.BOSS_HUNTER_ID)).equals("2/4"), "boss count saved");
        check(reloaded.getProgressText(find(reloaded, "story_act3")).equals("1/10"), "act 3 progress saved");
        check(reloaded.getActLevelsCleared(1) == 10 && reloaded.getActLevelsCleared(2) == 10, "acts 1 and 2 saved");

        // Acts 3 and 4: Planet Two Liberated, the last two bosses, Boss Hunter
        List<Achievement> last = new java.util.ArrayList<Achievement>();
        for (int level = 22; level <= 40; level++)
            last.addAll(reloaded.recordStoryLevelCleared(level, true, level % 10 == 0 ? 120000 : -1));
        check(has(last, "story_act3"), "Act 3 completes");
        check(has(last, "boss_ring_dreadnought"), "Ring Breaker unlocks");
        check(has(last, "boss_ai_commander"), "Commander Fallen unlocks");
        check(has(last, AchievementManager.BOSS_HUNTER_ID), "all 4 bosses unlock Boss Hunter");
        for (Achievement a : reloaded.getStoryAchievements())
            check(a.isUnlocked(), a.getId() + " unlocked at the end");
        check(reloaded.getProgressText(find(reloaded, AchievementManager.HALFWAY_ID)).equals("UNLOCKED"), "progress shows UNLOCKED");

        // Every new achievement has a requirement text for the screen
        for (Achievement a : reloaded.getStoryAchievements())
            check(!reloaded.getRequirementText(a).isEmpty(), a.getId() + " has a description");

        System.out.println("StoryAchievementsTest: " + checks + " checks passed");
    }
}
