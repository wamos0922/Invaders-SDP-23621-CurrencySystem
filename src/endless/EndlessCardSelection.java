package endless;

import java.util.List;

import engine.EndlessMode;
import engine.Frame;
import engine.GameState;
import screen.EndlessCardSelectionScreen;

/** Installs the GOG-9 pick-one-of-three screen between Endless waves. */
public final class EndlessCardSelection {
    public static final int WAVES_PER_SELECTION = 5;

    private static final EndlessCardManager CARD_MANAGER =
            new EndlessCardManager();

    private static Frame frame;
    private static int screenWidth;
    private static int screenHeight;
    private static int fps;
    private static int pickupCollectedWave = -1;

    private static final EndlessMode.LevelClearedListener LISTENER =
            new EndlessMode.LevelClearedListener() {
                @Override
                public GameState onLevelCleared(final GameState state,
                        final int clearedWave) {
                    if (!isSelectionWave(clearedWave)
                            || !consumePickupCollected(clearedWave))
                        return state;

                    List<EndlessCard> choices = CARD_MANAGER.generateChoices();
                    if (choices.isEmpty())
                        return state;

                    frame.setScreen(new EndlessCardSelectionScreen(
                            screenWidth, screenHeight, fps,
                            CARD_MANAGER, choices));
                    return state;
                }
            };

    private EndlessCardSelection() {
    }

    /** Call after EndlessCheckpoint.install so diamond banking runs first. */
    public static void install(final Frame gameFrame, final int width,
            final int height, final int framesPerSecond) {
        if (gameFrame == null)
            throw new IllegalArgumentException("gameFrame");
        frame = gameFrame;
        screenWidth = width;
        screenHeight = height;
        fps = framesPerSecond;
        CARD_MANAGER.reset();
        pickupCollectedWave = -1;

        EndlessMode.removeLevelClearedListener(LISTENER);
        EndlessMode.addLevelClearedListener(LISTENER);
    }

    public static boolean isSelectionWave(final int clearedWave) {
        return clearedWave > 0 && clearedWave % WAVES_PER_SELECTION == 0;
    }

    /** Called by GameScreen only after the player ship touches the card drop. */
    public static void markPickupCollected(final int clearedWave) {
        if (isSelectionWave(clearedWave))
            pickupCollectedWave = clearedWave;
    }

    /** Consumes the matching pickup so a skipped level cannot show the UI. */
    public static boolean consumePickupCollected(final int clearedWave) {
        if (pickupCollectedWave != clearedWave)
            return false;
        pickupCollectedWave = -1;
        return true;
    }

    public static void reset() {
        CARD_MANAGER.reset();
        pickupCollectedWave = -1;
    }
}
