package engine;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-161: replay progression and temporary reward scope, without real saves. */
final class StoryReplayRegressionTest {
    // The replay helper was introduced by GOG-161. Resolve it at runtime so
    // this same test compiles against pre-fix main and reports a JUnit failure.
    private static Method replayMethod(String name, Class<?>... parameters) {
        return assertDoesNotThrow(() -> {
            Method method = Class.forName("engine.StoryReplay")
                    .getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        }, "Continuous Story replay support is missing: " + name);
    }

    private static Object invoke(String name, Class<?>[] parameters, Object... args) {
        try {
            return replayMethod(name, parameters).invoke(null, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new AssertionError(cause);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    private static int lastUnlocked(int checkpoint, boolean completed) {
        return (Integer) invoke("lastUnlocked", new Class<?>[]{int.class, boolean.class},
                checkpoint, completed);
    }

    private static GameState cleared(int level, int lives) {
        return new GameState(level, 1234, lives, 45, 12, 9, 3, 17);
    }

    private static GameState next(GameState state, int lastUnlocked) {
        return (GameState) invoke("next", new Class<?>[]{GameState.class, int.class},
                state, lastUnlocked);
    }

    private static boolean active() {
        return (Boolean) invoke("isActive", new Class<?>[0]);
    }

    private static void runReplay(Runnable action) {
        invoke("run", new Class<?>[]{Runnable.class}, action);
    }

    @Test
    void replayOnlyIncludesClearedLevels() {
        assertEquals(0, lastUnlocked(1, false));
        assertEquals(16, lastUnlocked(17, false));
        assertEquals(40, lastUnlocked(41, true));
        assertEquals(40, lastUnlocked(41, false));
    }

    @Test
    void replayAdvancesAndPreservesTemporaryCombatStats() {
        for (int level = 1; level < 40; level++) {
            GameState next = next(cleared(level, 2), 40);
            assertNotNull(next, "Replay should continue after level " + level);
            assertEquals(level + 1, next.getLevel());
            assertEquals(2, next.getLivesRemaining());
            assertEquals(1234, next.getScore());
            assertEquals(45, next.getBulletsShot());
            assertEquals(12, next.getShipsDestroyed());
            assertEquals(3, next.getLevelsCompletedRun());
        }
    }

    @Test
    void replayDiscardsEarningsWithoutMutatingPreviousState() {
        GameState original = cleared(12, 2);
        GameState next = next(original, 16);
        assertNotNull(next);
        assertEquals(0, next.getCoinsCollected());
        assertEquals(0, next.getPendingDiamonds());
        assertEquals(12, original.getLevel());
        assertEquals(17, original.getCoinsCollected());
        assertEquals(9, original.getPendingDiamonds());
    }

    @Test
    void replayStopsAtLastUnlockedLevelOrDeath() {
        assertNull(next(cleared(16, 2), 16));
        assertNull(next(cleared(40, 2), 40));
        assertNull(next(cleared(40, 2), 99));
        assertNull(next(cleared(10, 0), 40));
        assertNull(next(cleared(0, 2), 40));
    }

    @Test
    void replayScopeIsClearedAfterNormalExit() {
        assertFalse(active());
        runReplay(() -> assertTrue(active()));
        assertFalse(active());
    }

    @Test
    void replayScopeIsClearedAfterException() {
        assertFalse(active());
        IllegalStateException failure = new IllegalStateException("simulated failure");
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> runReplay(() -> { throw failure; })));
        assertFalse(active());
    }
}
