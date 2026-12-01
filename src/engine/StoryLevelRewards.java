package engine;

/**
 * GOG-99: base diamonds awarded on a successful Story Mode level clear.
 * Story progression gives modest rewards; repeatable farming belongs in Endless.
 * Meteor drops and the separate first-clear ending bonus are not included here.
 */
public final class StoryLevelRewards {

    private static final int[] DIAMONDS = {
        // Act I: 16
        1, 1, 1, 1, 1, 1, 2, 2, 2, 4,
        // Act II: 22
        1, 1, 2, 2, 2, 2, 2, 2, 3, 5,
        // Act III: 28
        2, 2, 2, 2, 2, 3, 3, 3, 3, 6,
        // Act IV: 35
        2, 2, 3, 3, 3, 3, 3, 4, 4, 8
    };

    private StoryLevelRewards() { }

    /**
     * Returns the base clear reward. Other modes retain their original
     * level-number reward; out-of-range Story levels have no base reward.
     * Called only on a successful clear by GameScreen, not when loading saves.
     */
    public static int diamondsFor(final int level, final boolean storyAttempt) {
        if (!storyAttempt) return level;
        if (level < 1 || level > DIAMONDS.length) return 0;
        return DIAMONDS[level - 1];
    }
}
