package screen;

import engine.DailyChallenge;
import engine.EndlessMode;
import engine.GameState;
import engine.ShardSpace;
import engine.StoryMode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-171: exercise the real pause menu action, without running a window or saving a checkpoint. */
final class SuperweaponVictoryRegressionTest {
    @TempDir Path temp;
    private String oldSave;
    private boolean oldEndless, oldChallenge;
    private ShardSpace.Mode oldShard;

    @BeforeEach
    void setUp() {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        oldEndless = EndlessMode.isEnabled();
        oldChallenge = DailyChallenge.isRunning();
        oldShard = ShardSpace.activeMode();
        if (oldEndless) EndlessMode.setEnabled(false);
        DailyChallenge.setRunning(false);
        ShardSpace.setActiveMode(null);
    }

    @AfterEach
    void tearDown() {
        if (EndlessMode.isEnabled() != oldEndless) EndlessMode.setEnabled(oldEndless);
        DailyChallenge.setRunning(oldChallenge);
        ShardSpace.setActiveMode(oldShard);
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
    }

    private static void advance(SuperweaponSequence sequence, int frames) {
        for (int i = 0; i < frames; i++) sequence.tick(0, false);
    }

    private static SuperweaponSequence won(int frames) {
        var sequence = new SuperweaponSequence(448, 520, true, 171L, 2, 211, 152, 100);
        sequence.skipIntro();
        sequence.getFight().defeatForDeveloper();
        sequence.tick(0, false);
        assertTrue(sequence.getFight().isWon());
        assertEquals(SuperweaponSequence.Phase.OUTRO, sequence.getPhase());
        advance(sequence, frames);
        return sequence;
    }

    private static Field field(String name) throws Exception {
        Field field = GameScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static GameScreen screen(SuperweaponSequence sequence) throws Exception {
        var screen = new GameScreen(new GameState(40, 12000, 2, 50, 30, 4, 39, 17),
                StoryMode.getSettings(40), false, 448, 520, 60);
        field("superweaponSequence").set(screen, sequence);
        // The actual battle has already awarded its encounter score once.
        field("superweaponRewarded").setBoolean(screen, sequence.getFight().isWon());
        screen.isRunning = true;
        return screen;
    }

    private static Object call(GameScreen screen, String name) throws Exception {
        Method method = GameScreen.class.getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(screen);
    }

    private static void choose(GameScreen screen, String name) throws Exception {
        Field selection = field("pauseSelection");
        for (Object option : selection.getType().getEnumConstants()) {
            if (((Enum<?>) option).name().equals(name)) {
                selection.set(screen, option);
                field("paused").setBoolean(screen, true);
                call(screen, "confirmPauseSelection");
                return;
            }
        }
        fail("Unknown pause action: " + name);
    }

    private static void assertPreserved(GameScreen screen) {
        GameState state = screen.getGameState();
        assertEquals(2, state.getLivesRemaining(), "A won battle must not become a loss");
        assertEquals(12000, state.getScore(), "Skipping must not pay encounter score again");
        assertEquals(4, state.getPendingDiamonds());
        assertEquals(17, state.getCoinsCollected());
        assertEquals(39, state.getLevelsCompletedRun(), "Normal completion still needs to run");
        assertTrue(screen.isRunning, "Do not exit before the normal completion path executes");
    }

    private static void assertQuitPreservesVictory(int frames) throws Exception {
        var sequence = won(frames);
        var screen = screen(sequence);
        choose(screen, "QUIT");
        assertPreserved(screen);
        assertTrue(sequence.isFinished(), "Skip only the visual outro");
        assertFalse(field("paused").getBoolean(screen));
        // A second skip before the next gameplay update cannot pay again.
        choose(screen, "QUIT");
        assertPreserved(screen);
    }

    @Test void quitAtStartOfOutroPreservesVictory() throws Exception {
        assertQuitPreservesVictory(0);
    }

    @Test void quitInMiddleOfOutroPreservesVictory() throws Exception {
        assertQuitPreservesVictory(115);
    }

    @Test void quitAtEndOfOutroPreservesVictory() throws Exception {
        assertQuitPreservesVictory(229);
    }

    @Test void quitAfterOutroBeforeCompletionPreservesVictory() throws Exception {
        assertQuitPreservesVictory(230);
    }

    @Test void restartAfterVictoryResumesRatherThanDiscardingRun() throws Exception {
        var sequence = won(115);
        var screen = screen(sequence);
        // On the old implementation this is a paid restart; do not invoke it
        // before the guard exists, since that would initialize an entire level.
        assertEquals("Resume victory", call(screen, "restartLabel"));
        choose(screen, "RESTART");
        assertPreserved(screen);
        assertFalse(field("paused").getBoolean(screen));
        assertEquals(SuperweaponSequence.Phase.OUTRO, sequence.getPhase());
        assertEquals(115, sequence.getPhaseFrame());
    }

    @Test void quitBeforeVictoryStillAbandonsRun() throws Exception {
        var sequence = new SuperweaponSequence(448, 520, true, 172L);
        sequence.skipIntro();
        var screen = screen(sequence);
        choose(screen, "QUIT");
        assertEquals(0, screen.getGameState().getLivesRemaining());
        assertFalse(sequence.isFinished());
    }

    @Test void normalOutroStillFinishesAtOriginalBoundary() {
        var sequence = won(229);
        assertFalse(sequence.isFinished());
        sequence.tick(0, false);
        assertTrue(sequence.isFinished());
    }
}
