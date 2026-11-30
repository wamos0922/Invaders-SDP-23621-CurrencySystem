package engine;

import java.util.function.BooleanSupplier;

/** GOG-113: Story attempt payment and base-life restoration. */
public final class StoryRun {
    private StoryRun() { }

    public static final int FULL_LIVES = 3;

    /** Pay once at entry. Preserve all checkpoint fields except lives. */
    public static GameState tryStart(GameState checkpoint, BooleanSupplier consume) {
        if (!consume.getAsBoolean()) return null;
        return new GameState(checkpoint.getLevel(), checkpoint.getScore(),
                FULL_LIVES, checkpoint.getBulletsShot(), checkpoint.getShipsDestroyed(),
                checkpoint.getPendingDiamonds(), checkpoint.getLevelsCompletedRun(),
                checkpoint.getCoinsCollected());
    }

    /** Non-Story restarts retain their existing lives and never charge energy. */
    public static int restartLives(boolean story, int initialLives, BooleanSupplier consume) {
        if (!story) return initialLives;
        return consume.getAsBoolean() ? FULL_LIVES : -1;
    }
}
