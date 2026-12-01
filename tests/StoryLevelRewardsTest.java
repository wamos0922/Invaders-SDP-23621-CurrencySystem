import engine.StoryLevelRewards;

/** GOG-99: deterministic reward curve and non-Story regression checks. */
public final class StoryLevelRewardsTest {
    private static int checks;

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int[][] expected = {
            {1, 1, 1, 1, 1, 1, 2, 2, 2, 4},
            {1, 1, 2, 2, 2, 2, 2, 2, 3, 5},
            {2, 2, 2, 2, 2, 3, 3, 3, 3, 6},
            {2, 2, 3, 3, 3, 3, 3, 4, 4, 8}
        };
        int[] expectedActTotals = {16, 22, 28, 35};
        int[] expectedCumulative = {16, 38, 66, 101};
        int total = 0;
        for (int act = 0; act < expected.length; act++) {
            int actTotal = 0;
            for (int stage = 0; stage < expected[act].length; stage++) {
                int level = act * 10 + stage + 1;
                int reward = StoryLevelRewards.diamondsFor(level, true);
                check(reward == expected[act][stage], "Story reward at " + level);
                check(reward > 0, "successful Story clear must pay at " + level);
                if (stage < 9) {
                    check(reward < expected[act][9], "boss reward must exceed normal stages");
                }
                actTotal += reward;
            }
            total += actTotal;
            check(actTotal == expectedActTotals[act], "Act total " + (act + 1));
            check(total == expectedCumulative[act], "Cumulative total " + (act + 1));
        }
        check(total == 101, "full story base rewards must total 101");
        // The existing LevelRewardsTest separately verifies the first-clear ending bonus.
        for (int level : new int[]{Integer.MIN_VALUE, -1, 0, 41, 42, Integer.MAX_VALUE}) {
            check(StoryLevelRewards.diamondsFor(level, true) == 0,
                    "invalid Story level must not pay: " + level);
        }
        // The non-Story path must preserve the original level-number rule,
        // including Endless waves beyond the 40-level Story campaign.
        int firstTen = 0;
        for (int wave = 1; wave <= 200; wave++) {
            int reward = StoryLevelRewards.diamondsFor(wave, false);
            check(reward == wave, "non-Story reward changed at " + wave);
            if (wave <= 10) firstTen += reward;
        }
        check(firstTen == 55, "first ten Endless waves must still pay 55");
        check(StoryLevelRewards.diamondsFor(Integer.MAX_VALUE, false) == Integer.MAX_VALUE,
                "non-Story path must not be capped by the Story table");
        System.out.println("StoryLevelRewardsTest: " + checks + " checks passed");
    }
}
