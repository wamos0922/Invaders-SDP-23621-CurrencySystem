package engine;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-156: the Challenges menu listed each stage by the story level it is
 * built from ("Act 2 level 4") instead of its place in the run. The menu
 * now shows "Wave 1" ... "Final wave: ??? boss". The stages themselves
 * (which story level is played) don't change. No setUp or tearDown: the
 * stage lists are pure functions of the date and no save is touched.
 */
final class ChallengeStageLabelRegressionTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 5);

    @Test void dailyMenuShowsWaveOrderNotStoryLevels() {
        List<DailyChallenge.Stage> stages = DailyChallenge.stagesFor(DAY);
        assertEquals(2, stages.size(), "Daily is one wave and a boss");

        assertEquals("Wave 1", stages.get(0).describe());
        assertEquals("Final wave: ??? boss", stages.get(1).describe());
    }

    @Test void weeklyMenuShowsWaveOrderNotStoryLevels() {
        List<DailyChallenge.Stage> stages = WeeklyChallenge.stagesFor(DAY);
        assertEquals(6, stages.size(), "Weekly is four waves and two bosses");

        for (int i = 0; i < 4; i++)
            assertEquals("Wave " + (i + 1), stages.get(i).describe());
        assertEquals("Wave 5: ??? boss", stages.get(4).describe());
        assertEquals("Final wave: ??? boss", stages.get(5).describe());
    }

    @Test void menuNeverShowsAStoryLevel() {
        for (int day = 0; day < 14; day++) {
            LocalDate date = DAY.plusDays(day);
            for (List<DailyChallenge.Stage> stages : List.of(
                    DailyChallenge.stagesFor(date), WeeklyChallenge.stagesFor(date)))
                for (DailyChallenge.Stage stage : stages)
                    assertFalse(stage.describe().contains("Act"),
                            "Story level shown on " + date + ": " + stage.describe());
        }
    }

    @Test void newBossesPerAttemptKeepTheWaveOrder() {
        // Each attempt re-rolls the bosses (GOG-47); labels must not change.
        List<DailyChallenge.Stage> stages = DailyChallenge.withRandomBosses(
                WeeklyChallenge.stagesFor(DAY), new Random(156));

        assertEquals("Wave 1", stages.get(0).describe());
        assertEquals("Wave 5: ??? boss", stages.get(4).describe());
        assertEquals("Final wave: ??? boss", stages.get(5).describe());
    }
}
