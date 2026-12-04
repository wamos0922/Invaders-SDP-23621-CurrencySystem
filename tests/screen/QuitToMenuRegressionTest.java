package screen;

import engine.GameState;
import engine.StoryMode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-187: Pause, then Quit to menu, set lives to 0, so the next frame
 * played the whole Game Over sequence. At the start of a level it ran on
 * top of the level intro, and right after a clear it threw the clear away.
 * Quit now ends the screen at once, without the Game Over sequence.
 *
 * Runs without a window, like GameOverProgressionRegressionTest.
 */
final class QuitToMenuRegressionTest {
    @TempDir Path temp;
    private String oldSave;
    private GameScreen screen;

    @BeforeEach void setUp() {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        screen = new GameScreen(new GameState(7, 1000, 2, 20, 8, 3, 6, 5),
                StoryMode.getSettings(7), false, 448, 520, 60);
        screen.isRunning = true;
    }

    @AfterEach void tearDown() {
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
    }

    private static Field field(final String name) throws Exception {
        Field field = GameScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private boolean bool(final String name) throws Exception {
        return field(name).getBoolean(screen);
    }

    /** Opens the pause menu and picks "Quit to menu", as the player does. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void pauseAndQuit() throws Exception {
        field("paused").setBoolean(screen, true);
        Field selection = field("pauseSelection");
        selection.set(screen, Enum.valueOf((Class<Enum>) selection.getType(), "QUIT"));
        Method confirm = GameScreen.class.getDeclaredMethod("confirmPauseSelection");
        confirm.setAccessible(true);
        confirm.invoke(screen);
    }

    /** True if the next frame would start the Game Over sequence. */
    private boolean nextFrameStartsGameOver() throws Exception {
        return screen.isRunning && field("lives").getInt(screen) == 0
                && !bool("levelFinished");
    }

    private boolean quitToMenu() throws Exception {
        try {
            return (Boolean) GameScreen.class.getMethod("didQuitToMenu").invoke(screen);
        } catch (NoSuchMethodException beforeFix) {
            return false;
        }
    }

    @Test void quitEndsTheScreenRightAway() throws Exception {
        pauseAndQuit();
        assertFalse(screen.isRunning, "Quit closes the level at once");
        assertTrue(quitToMenu(), "The screen reports that the player quit");
        assertFalse(bool("paused"));
    }

    @Test void quitAtTheStartOfALevelDoesNotPlayGameOver() throws Exception {
        pauseAndQuit();
        assertFalse(nextFrameStartsGameOver(), "No Game Over sequence after quitting");
        assertFalse(bool("gameOverActive"));
        assertFalse(bool("showGameOverText"), "No GAME OVER banner");
    }

    @Test void quitMidLevelStillEndsTheRunWithoutAClear() throws Exception {
        pauseAndQuit();
        assertFalse(screen.didClearLevel(), "Quitting mid-level isn't a clear");
        assertEquals(0, screen.getGameState().getLivesRemaining(),
                "The run ends, so Core keeps the previous checkpoint");
        assertEquals(7, screen.getGameState().getLevel());
    }

    @Test void quitRightAfterAClearKeepsTheClear() throws Exception {
        field("levelFinished").setBoolean(screen, true); // cleared, waiting for the next level
        pauseAndQuit();
        assertFalse(screen.isRunning);
        assertTrue(screen.didClearLevel(), "The level cleared before quitting still counts");
        assertEquals(2, screen.getGameState().getLivesRemaining(), "Lives are kept");
        assertTrue(quitToMenu(), "Core is told to stop after counting the clear");
    }

    @Test void quitDuringGameOverEndsRightAwayWithoutAClear() throws Exception {
        field("levelFinished").setBoolean(screen, true);
        field("gameOverActive").setBoolean(screen, true);
        field("lives").setInt(screen, 0);
        pauseAndQuit();
        assertFalse(screen.isRunning, "No need to wait for the rest of the sequence");
        assertFalse(screen.didClearLevel());
    }

    @Test void notQuitUntilThePlayerChoosesIt() throws Exception {
        assertFalse(quitToMenu(), "A normal level hasn't quit");
        assertTrue(screen.isRunning);
        assertEquals(2, screen.getGameState().getLivesRemaining());
    }
}
