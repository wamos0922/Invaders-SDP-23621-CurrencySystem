package screen;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import engine.Core;
import engine.GameState;
import engine.ProfileSession;
import engine.Score;
import engine.StorySaveManager;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-158: a new Endless high score asked for a 3-letter name ("AAA"),
 * although high scores are saved per profile and the profile already has
 * a name, and it was only saved after a key was pressed on the game over
 * screen. The record is now saved straight away under the profile's name,
 * and "High scores" is gone from the title menu (the best score is shown
 * in Endless instead). setUp points the save folder at a temp folder and
 * sets a fake active profile; tearDown puts both back.
 */
final class EndlessHighScoreRegressionTest {
    @TempDir Path temp;
    private String oldSave;
    private Object oldProfile;
    private Object oldAchievements;

    @BeforeEach void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        oldProfile = field(ProfileSession.class, "active").get(null);
        oldAchievements = field(Core.class, "achievementManager").get(null);
        field(Core.class, "achievementManager").set(null, null); // fresh, in the temp folder
    }

    @AfterEach void tearDown() throws Exception {
        field(ProfileSession.class, "active").set(null, oldProfile);
        field(Core.class, "achievementManager").set(null, oldAchievements);
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
    }

    @Test void newEndlessRecordIsSavedUnderTheProfileName() throws Exception {
        setProfile("Imran");

        new ScoreScreen(448, 520, 60, endlessRun(4200), true);

        List<Score> saved = Core.getFileManager().loadHighScores();
        assertEquals(1, saved.size(), "Saved without typing a name or pressing a key");
        assertEquals("Imran", saved.get(0).getName());
        assertEquals(4200, saved.get(0).getScore());
    }

    @Test void noActiveProfileSavesAsPlayer() throws Exception {
        setProfile(null);

        new ScoreScreen(448, 520, 60, endlessRun(900), true);

        List<Score> saved = Core.getFileManager().loadHighScores();
        assertEquals(1, saved.size());
        assertEquals("PLAYER", saved.get(0).getName(), "Not the old default \"AAA\"");
    }

    @Test void scoreOffTheBoardIsNotSaved() throws Exception {
        setProfile("Imran");
        List<Score> full = new ArrayList<>();
        for (int i = 0; i < 7; i++)
            full.add(new Score("Imran", 10000 + i));
        Core.getFileManager().saveHighScores(full);

        new ScoreScreen(448, 520, 60, endlessRun(50), true);

        List<Score> saved = Core.getFileManager().loadHighScores();
        assertEquals(7, saved.size());
        assertTrue(saved.stream().noneMatch(score -> score.getScore() == 50));
    }

    @Test void storyGameOverSavesNoHighScore() throws Exception {
        setProfile("Imran");

        new ScoreScreen(448, 520, 60, endlessRun(4200), false);

        assertTrue(Core.getFileManager().loadHighScores().isEmpty());
    }

    @Test void titleMenuHasNoHighScoresEntry() {
        for (MenuItem item : MenuItem.values())
            assertNotEquals("High scores", item.getTitle(),
                    "Best score is shown in Endless instead");
    }

    private static GameState endlessRun(final int score) {
        return new GameState(12, score, 0, 40, 25, 0);
    }

    /** Makes a profile with this name active, or none for null. */
    private static void setProfile(final String name) throws Exception {
        Object slot = null;
        if (name != null) {
            Constructor<StorySaveManager.Slot> make = StorySaveManager.Slot.class.getDeclaredConstructor(
                    String.class, String.class, int.class, int.class, int.class, int.class, int.class,
                    int.class, int.class, int.class, boolean.class, boolean.class, long.class,
                    boolean.class, String.class, int.class);
            make.setAccessible(true);
            slot = make.newInstance("00000000-0000-0000-0000-000000000158", name, 1, 0, 3,
                    0, 0, 0, 0, 0, false, false, 0L, false, name, 0);
        }
        field(ProfileSession.class, "active").set(null, slot);
    }

    private static Field field(final Class<?> type, final String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
