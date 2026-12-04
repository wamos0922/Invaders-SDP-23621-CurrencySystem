package engine;

/** A temporary replay of already-cleared Story levels, scoped to the game thread. */
public final class StoryReplay {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    private StoryReplay() { }

    public static boolean isActive() { return Boolean.TRUE.equals(ACTIVE.get()); }

    /** Always restore normal rewards, even if playback fails. */
    static void run(Runnable playback) {
        if (isActive()) throw new IllegalStateException("Story replay already active");
        ACTIVE.set(true);
        try {
            playback.run();
        } finally {
            ACTIVE.remove();
        }
    }

    /** Match the level selector: never make an uncleared mission accessible. */
    static int lastUnlocked(int checkpoint, boolean completed) {
        return completed ? StoryMode.TOTAL_LEVELS
                : Math.max(0, Math.min(StoryMode.TOTAL_LEVELS, checkpoint - 1));
    }

    /** Carry temporary combat state forward, never a currency balance or checkpoint. */
    static GameState next(GameState cleared, int lastUnlocked) {
        if (cleared.getLivesRemaining() <= 0 || cleared.getLevel() < 1
                || cleared.getLevel() >= Math.min(StoryMode.TOTAL_LEVELS, lastUnlocked)) {
            return null;
        }
        return new GameState(cleared.getLevel() + 1, cleared.getScore(),
                cleared.getLivesRemaining(), cleared.getBulletsShot(),
                cleared.getShipsDestroyed(), 0, cleared.getLevelsCompletedRun(), 0);
    }
}
