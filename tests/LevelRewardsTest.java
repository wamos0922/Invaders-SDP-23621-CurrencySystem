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

        // Which levels pay what.
        int paying = 0;
        for (int level = -1; level <= 42; level++) {
            LevelRewards.Reward r = LevelRewards.rewardFor(level);
            if (r != null) paying++;
            if (level == 40)
                check(r != null && r.getCoins() == 50 && r.getDiamonds() == 3,
                        "final reward wrong");
            else
                check(r == null, "level " + level + " should pay nothing");
        }
        check(paying == 1, "expected only the final level to pay, got " + paying);

        // Claiming pays once, banks straight to the balances.
        int coins0 = CurrencyManager.getInstance().getCoins();
        int diamonds0 = DiamondManager.getInstance().getDiamonds();
        for (int level = 1; level < 40; level++) {
            check(LevelRewards.claim(level) == null, "unexpected bonus at " + level);
            check(!LevelRewards.isClaimed(level), "unexpected claim at " + level);
        }
        check(CurrencyManager.getInstance().getCoins() == coins0, "earlier levels changed coins");
        check(DiamondManager.getInstance().getDiamonds() == diamonds0, "earlier levels changed diamonds");
        LevelRewards.Reward paid = LevelRewards.claim(40);
        check(paid != null, "final level did not pay");
        check(CurrencyManager.getInstance().getCoins() == coins0 + 50,
                "coins not banked");
        check(DiamondManager.getInstance().getDiamonds() == diamonds0 + 3,
                "diamond not banked");
        check(LevelRewards.claim(40) == null, "final level paid twice");
        check(CurrencyManager.getInstance().getCoins() == coins0 + 50,
                "second claim changed coins");
        check(DiamondManager.getInstance().getDiamonds() == diamonds0 + 3,
                "second claim changed diamonds");

        // The claim survives a restart (re-read from the save file).
        Method reload = LevelRewards.class.getDeclaredMethod("reloadForTests");
        reload.setAccessible(true);
        reload.invoke(null);
        check(LevelRewards.isClaimed(40), "claim not saved to disk");
        check(!LevelRewards.isClaimed(5), "unclaimed level marked claimed");
        check(LevelRewards.claim(40) == null, "paid again after restart");
        check(new File(dir, "level-rewards").isFile(), "save file missing");

        System.out.println("LevelRewardsTest: " + checks + " checks passed");
    }
}
