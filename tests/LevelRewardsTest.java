import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;

import engine.CurrencyManager;
import engine.DiamondManager;
import engine.LevelRewards;

/**
 * Standalone checks for level completion rewards (GOG-38). Uses a temporary
 * save folder, so the player's real save is never touched.
 */
public final class LevelRewardsTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("level-rewards-test").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());

        // Check every level, including invalid levels.
        int paying = 0;
        for (int level = -1; level <= 42; level++) {
            LevelRewards.Reward r = LevelRewards.rewardFor(level);
            int expected = switch (level) {
                case 10 -> 20;
                case 20 -> 30;
                case 30 -> 40;
                case 40 -> 50;
                default -> 0;
            };
            if (r != null) paying++;
            if (expected > 0) {
                check(r != null && r.getCoins() == expected, "coins at " + level);
                check(r.getDiamonds() == (level == 40 ? 3 : 0), "diamonds at " + level);
            } else {
                check(r == null, "level " + level + " should pay nothing");
            }
        }
        check(paying == 4, "expected four boss rewards");

        int coins0 = CurrencyManager.getInstance().getCoins();
        int diamonds0 = DiamondManager.getInstance().getDiamonds();
        int coinsExpected = 0;
        for (int level = 1; level <= 40; level++) {
            LevelRewards.Reward expected = LevelRewards.rewardFor(level);
            LevelRewards.Reward paid = LevelRewards.claim(level);
            check((expected == null) == (paid == null), "claim at " + level);
            if (expected != null) {
                coinsExpected += expected.getCoins();
                check(paid.getCoins() == expected.getCoins(), "paid coins at " + level);
                check(paid.getDiamonds() == expected.getDiamonds(), "paid diamonds at " + level);
            }
            check(LevelRewards.isClaimed(level) == (expected != null), "ledger at " + level);
            check(LevelRewards.claim(level) == null, "repeat claim at " + level);
            check(CurrencyManager.getInstance().getCoins() == coins0 + coinsExpected,
                    "coin balance at " + level);
            check(DiamondManager.getInstance().getDiamonds() == diamonds0 + (level == 40 ? 3 : 0),
                    "diamond balance at " + level);
        }
        check(coinsExpected == 140, "total guaranteed bonus coins");

        // Persisted claims cannot pay again after a restart.
        Method reload = LevelRewards.class.getDeclaredMethod("reloadForTests");
        reload.setAccessible(true);
        reload.invoke(null);
        for (int level : new int[]{10, 20, 30, 40}) {
            check(LevelRewards.isClaimed(level), "claim not saved: " + level);
            check(LevelRewards.claim(level) == null, "paid after restart: " + level);
        }
        check(!LevelRewards.isClaimed(5), "normal level marked claimed");
        check(new File(dir, "level-rewards").isFile(), "save file missing");

        // Old reward ledgers remain authoritative, including earlier bonus claims.
        Files.writeString(new File(dir, "level-rewards").toPath(), "5,10,15,20,25,30,35,40");
        reload.invoke(null);
        for (int level : new int[]{10, 20, 30, 40})
            check(LevelRewards.claim(level) == null, "old claim paid again: " + level);
        check(LevelRewards.isClaimed(5), "old normal-level claim lost");
        check(CurrencyManager.getInstance().getCoins() == coins0 + 140, "repeat changed coins");
        check(DiamondManager.getInstance().getDiamonds() == diamonds0 + 3, "repeat changed diamonds");

        System.out.println("LevelRewardsTest: " + checks + " checks passed");
    }
}
