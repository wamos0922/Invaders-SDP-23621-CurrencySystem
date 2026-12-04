import java.io.File;
import java.nio.file.Files;
import java.util.List;

import engine.Achievement;
import engine.AchievementManager;
import engine.AchievementRewards;
import engine.AchievementRewards.Tier;
import engine.CurrencyManager;
import engine.DiamondManager;

/**
 * GOG-159: achievement rewards.
 *
 * Checks that every achievement has a tier, that the totals match the
 * plan, and that unlocking pays coins and diamonds exactly once, even
 * after a reload.
 */
public final class AchievementRewardsTest {
    private static int checks;

    private static void check(final boolean ok, final String message) {
        checks++;
        if (!ok)
            throw new AssertionError(message);
    }

    private static int coins() {
        return CurrencyManager.getInstance().getCoins();
    }

    private static int diamonds() {
        return DiamondManager.getInstance().getDiamonds();
    }

    /** Reads AchievementRewards.isListed, which is package-private. */
    private static boolean listed(final String id) throws Exception {
        java.lang.reflect.Method m = AchievementRewards.class
                .getDeclaredMethod("isListed", String.class);
        m.setAccessible(true);
        return (Boolean) m.invoke(null, id);
    }

    public static void main(final String[] args) throws Exception {
        File dir = Files.createTempDirectory("gog159").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());

        // Tiers
        check(Tier.EASY.getCoins() == 5 && Tier.EASY.getDiamonds() == 0, "Easy pays 5 coins");
        check(Tier.MEDIUM.getCoins() == 10 && Tier.MEDIUM.getDiamonds() == 0, "Medium pays 10 coins");
        check(Tier.HARD.getCoins() == 20 && Tier.HARD.getDiamonds() == 1, "Hard pays 20 coins + 1 diamond");
        check(Tier.LEGENDARY.getCoins() == 40 && Tier.LEGENDARY.getDiamonds() == 5, "Legendary pays 40 coins + 5 diamonds");

        // Every achievement has its own tier, and the totals match the plan
        AchievementManager m = new AchievementManager();
        List<Achievement> all = m.getAchievements();
        check(all.size() == 43, "43 achievements");
        int easy = 0, medium = 0, hard = 0, legendary = 0, totalCoins = 0, totalDiamonds = 0;
        for (Achievement a : all) {
            check(listed(a.getId()), a.getId() + " has a tier");
            Tier t = AchievementRewards.tierFor(a.getId());
            totalCoins += t.getCoins();
            totalDiamonds += t.getDiamonds();
            if (t == Tier.EASY) easy++;
            if (t == Tier.MEDIUM) medium++;
            if (t == Tier.HARD) hard++;
            if (t == Tier.LEGENDARY) legendary++;
        }
        check(easy == 15 && medium == 13 && hard == 12 && legendary == 3,
                "15 Easy, 13 Medium, 12 Hard, 3 Legendary (got " + easy + "/" + medium + "/" + hard + "/" + legendary + ")");
        check(totalCoins == 565, "all 43 pay 565 coins (got " + totalCoins + ")");
        check(totalDiamonds == 27, "all 43 pay 27 diamonds (got " + totalDiamonds + ")");

        // Spot checks
        check(AchievementRewards.tierFor("first_kill") == Tier.EASY, "First Flight is Easy");
        check(AchievementRewards.tierFor("gold_hunter") == Tier.HARD, "Gold Hunter is Hard");
        check(AchievementRewards.tierFor(AchievementManager.BOSS_RUSH_ID) == Tier.LEGENDARY, "Boss Rush is Legendary");
        check(AchievementRewards.tierFor("true_ending") == Tier.LEGENDARY, "True Ending is Legendary");
        check(AchievementRewards.tierFor(AchievementManager.HALFWAY_ID) == Tier.MEDIUM, "Halfway There is Medium");
        check(AchievementRewards.tierFor("something_new") == Tier.EASY, "an unknown id falls back to Easy");
        check(!listed("something_new"), "an unknown id is not listed");

        // Text
        check(AchievementRewards.describe("first_kill").equals("+5 coins"), "Easy text");
        check(AchievementRewards.describe("gold_hunter").equals("+20 coins +1 diamond"), "Hard text");
        check(AchievementRewards.describe(AchievementManager.BOSS_RUSH_ID).equals("+40 coins +5 diamonds"), "Legendary text");

        // Unlocking pays once
        int c0 = coins(), d0 = diamonds();
        check(m.recordTutorialCompleted() != null, "Flight School unlocks");
        check(coins() == c0 + 5 && diamonds() == d0, "Flight School pays 5 coins");
        check(m.recordTutorialCompleted() == null, "Flight School does not unlock again");
        check(coins() == c0 + 5 && diamonds() == d0, "a second tutorial pays nothing");

        // Several unlocks at once: a clean boss wave on wave 10 with 1 life left
        int c1 = coins(), d1 = diamonds();
        m.recordEndlessRunStarted();
        List<Achievement> w = m.recordEndlessWaveCleared(10, false, 1, true, 30000);
        int expectC = 0, expectD = 0;
        for (Achievement a : w) {
            expectC += AchievementRewards.tierFor(a.getId()).getCoins();
            expectD += AchievementRewards.tierFor(a.getId()).getDiamonds();
        }
        check(w.size() == 4, "wave 10 unlocks Voyager, Slayer, Clean Sweep and Last Stand (got " + w.size() + ")");
        check(expectC == 5 + 5 + 5 + 10, "they are worth 25 coins");
        check(coins() == c1 + expectC && diamonds() == d1 + expectD, "each unlock is paid");
        int c2 = coins();
        check(m.recordEndlessWaveCleared(10, false, 1, false, 30000).isEmpty(), "the same wave again unlocks nothing");
        check(coins() == c2, "and pays nothing");

        // A Hard one pays a diamond
        int c3 = coins(), d3 = diamonds();
        for (int i = 0; i < 4; i++)
            m.recordFlawlessLevelCompleted(false);
        check(coins() == c3 + 5 + 10, "Bronze and Silver Survivor pay 5 + 10");
        for (int i = 0; i < 6; i++)
            m.recordFlawlessLevelCompleted(false);
        check(coins() == c3 + 5 + 10 + 20, "Gold Survivor pays 20 more");
        check(diamonds() == d3 + 1, "Gold Survivor pays 1 diamond");

        // The balance is saved, and a reloaded profile does not pay again
        int savedCoins = coins(), savedDiamonds = diamonds();
        clearCaches();
        check(coins() == savedCoins, "coins survive a reload");
        check(diamonds() == savedDiamonds, "diamonds survive a reload");
        AchievementManager reloaded = new AchievementManager();
        check(reloaded.recordTutorialCompleted() == null, "Flight School stays unlocked after a reload");
        for (int i = 0; i < 3; i++)
            reloaded.recordFlawlessLevelCompleted(false);
        check(coins() == savedCoins && diamonds() == savedDiamonds, "nothing is paid twice after a reload");

        System.out.println("AchievementRewardsTest: " + checks + " checks passed");
        System.exit(0);
    }

    /** Forgets the cached balances so they are read from disk again. */
    private static void clearCaches() throws Exception {
        for (Class<?> c : new Class<?>[] {CurrencyManager.class, DiamondManager.class}) {
            java.lang.reflect.Method m = c.getDeclaredMethod("clearProfileCache");
            m.setAccessible(true);
            m.invoke(null);
        }
    }
}
