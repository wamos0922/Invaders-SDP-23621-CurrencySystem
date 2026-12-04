package screen;

import java.lang.reflect.Constructor;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-161: replay-specific in-game result state, without creating a window. */
final class StoryReplayResultsRegressionTest {
    private static StoryLevelCompleteScreen.Results replay(int level, int nextLevel) {
        // Resolve the replay-specific constructor at runtime so the exact same
        // test compiles on pre-fix main, where that constructor does not exist.
        return assertDoesNotThrow(() -> {
            Constructor<StoryLevelCompleteScreen.Results> constructor =
                    StoryLevelCompleteScreen.Results.class.getDeclaredConstructor(
                            int.class, int.class, int.class, int.class, int.class,
                            int.class, int.class, int.class,
                            boolean.class, boolean.class, boolean.class);
            return constructor.newInstance(level, 0, 0, 0, 0, 0, 0,
                    nextLevel, false, false, true);
        }, "Replay-specific in-game completion results are missing");
    }

    @Test
    void replayResultsShowNextMissionWithoutSavingOrRewards() {
        var result = replay(12, 13);
        assertEquals("CHECKPOINT UNCHANGED", result.checkpoint());
        assertEquals("NEXT MISSION: LEVEL 13", result.destination());
        assertEquals("CONTINUE", result.primary());
        assertEquals("EXIT REPLAY", result.secondary());
        assertEquals("NO REWARDS / SAVE UNCHANGED", result.note());
        assertEquals(0L, result.totalCoins());
        assertEquals(0L, result.totalDiamonds());
    }

    @Test
    void replayEndingReturnsToStoryMenuWithoutUnlockingAnotherLevel() {
        for (int level : new int[]{16, 40}) {
            var result = replay(level, 0);
            assertEquals("REPLAY COMPLETE", result.title());
            assertEquals("RETURN TO STORY MENU", result.primary());
            assertEquals("LAST UNLOCKED MISSION CLEARED", result.destination());
            assertEquals("CHECKPOINT UNCHANGED", result.checkpoint());
            assertEquals(0L, result.totalCoins());
            assertEquals(0L, result.totalDiamonds());
        }
    }

    @Test
    void normalFirstClearStillDisplaysEarnedRewards() {
        var result = new StoryLevelCompleteScreen.Results(40, 12, 2, 50, 3,
                100, 24, 41, true, false);
        assertEquals("STORY COMPLETE", result.title());
        assertEquals("STORY COMPLETION SAVED", result.checkpoint());
        assertEquals("ALL MISSIONS COMPLETE", result.destination());
        assertEquals("VIEW FINAL RESULTS", result.primary());
        assertEquals(62L, result.totalCoins());
        assertEquals(5L, result.totalDiamonds());
        assertTrue(result.hasBonus());
    }
}
