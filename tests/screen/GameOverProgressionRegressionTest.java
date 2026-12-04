package screen;

import engine.Core;
import engine.GameState;
import engine.StoryMode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-174: terminal state and restart regression checks, without running a window. */
final class GameOverProgressionRegressionTest {
    @TempDir Path temp;
    private String oldSave;
    private GameScreen screen;

    @BeforeEach void setUp() {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        screen = new GameScreen(new GameState(7, 1000, 2, 20, 8, 3, 6, 5),
                StoryMode.getSettings(7), false, 448, 520, 60);
    }

    @AfterEach void tearDown() {
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
    }

    private static Field field(String name) throws Exception {
        Field field = GameScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private void state(boolean running, boolean finished, boolean gameOver, int lives) throws Exception {
        screen.isRunning = running;
        field("levelFinished").setBoolean(screen, finished);
        field("gameOverActive").setBoolean(screen, gameOver);
        field("lives").setInt(screen, lives);
    }

    private boolean cleared() throws Exception {
        try {
            return (Boolean) GameScreen.class.getMethod("didClearLevel").invoke(screen);
        } catch (NoSuchMethodException baseline) {
            // The pre-fix Core uses this exact lives-only predicate.
            return screen.getGameState().getLivesRemaining() > 0;
        }
    }

    @Test void restartClearsAllPreviousGameOverAnimationState() throws Exception {
        state(true, false, true, 2); // lives restored, old animation still present
        field("showGameOverText").setBoolean(screen, true);
        field("shrinkingEnemies").set(screen, new LinkedHashMap<>());
        field("gameOverRowCooldown").set(screen, Core.getCooldown(100));
        field("gameOverRowInterval").setInt(screen, 100);
        field("gameOverLastEnemyGone").setLong(screen, 1234L);
        field("gameOverBannerStart").setLong(screen, 5678L);
        // Exercise the same reset invoked by initialize(), without loading audio
        // or mutating global gameplay services. Old initialize() has no reset.
        try {
            Method reset = GameScreen.class.getDeclaredMethod("resetGameOverState");
            reset.setAccessible(true);
            reset.invoke(screen);
        } catch (NoSuchMethodException baseline) { /* original reset was absent */ }
        assertAll(
                () -> assertFalse(field("gameOverActive").getBoolean(screen)),
                () -> assertFalse(field("showGameOverText").getBoolean(screen)),
                () -> assertNull(field("shrinkingEnemies").get(screen)),
                () -> assertNull(field("gameOverRowCooldown").get(screen)),
                () -> assertEquals(0, field("gameOverRowInterval").getInt(screen)),
                () -> assertEquals(0L, field("gameOverLastEnemyGone").getLong(screen)),
                () -> assertEquals(0L, field("gameOverBannerStart").getLong(screen)));
        assertEquals(7, screen.getGameState().getLevel());
        assertEquals(2, screen.getGameState().getLivesRemaining());
    }

    @Test void staleGameOverWithRestoredLivesIsNotAClear() throws Exception {
        state(false, true, true, 2);
        assertFalse(cleared(), "Game Over must not advance even if lives were restored");
    }

    @Test void unfinishedLevelWithLivesIsNotAClear() throws Exception {
        state(false, false, false, 2);
        assertFalse(cleared());
    }

    @Test void runningScreenCannotAdvanceBeforeCompletionExit() throws Exception {
        state(true, true, false, 2);
        assertFalse(cleared());
    }

    @Test void genuineVictoryCanAdvance() throws Exception {
        state(false, true, false, 2);
        assertTrue(cleared());
        assertEquals(7, screen.getGameState().getLevel());
    }

    @Test void zeroLivesCannotAdvance() throws Exception {
        state(false, true, true, 0);
        assertFalse(cleared());
    }
}
