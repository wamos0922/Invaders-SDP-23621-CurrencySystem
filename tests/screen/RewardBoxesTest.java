package screen;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import engine.ChallengeRewards;
import engine.ShardReward;
import engine.ShardSpace;
import skilltree.ShardType;
import skilltree.ShardWallet;

/** Standalone checks for the shard reward boxes and the paid amounts they show. */
public final class RewardBoxesTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        // Fixed amounts: one "xN" box per rarity that pays.
        List<RewardBoxes.Box> daily = RewardBoxes.of(ChallengeRewards.DAILY);
        check(daily.size() == 3, "daily has 3 boxes");
        check(daily.get(0).getType() == ShardType.COMMON && daily.get(0).getAmount().equals("x10"), "common x10");
        check(daily.get(2).getType() == ShardType.EPIC && daily.get(2).getAmount().equals("x1"), "epic x1");
        check(RewardBoxes.of(new int[5]).isEmpty(), "nothing paid, no boxes");

        // Ranges: "min-max", or "xN" when fixed.
        List<RewardBoxes.Box> rare = RewardBoxes.ranges(ShardSpace.Mode.RARE.getMinReward(),
                ShardSpace.Mode.RARE.getMaxReward());
        check(rare.size() == 2 && rare.get(0).getAmount().equals("x4") && rare.get(1).getAmount().equals("3-4"),
                "rare range boxes");
        check(RewardBoxes.ranges(ShardSpace.Mode.COMMON.getMinReward(), ShardSpace.Mode.COMMON.getMaxReward())
                .get(0).getAmount().equals("10-14"), "common range");
        check(RewardBoxes.ranges(ShardSpace.Mode.MYTHIC.getMinReward(), ShardSpace.Mode.MYTHIC.getMaxReward())
                .size() == 5, "mythic pays every rarity");

        // Rows are centred and five boxes fit the 448 px screen.
        check(RewardBoxes.left(448, 1, RewardBoxes.BIG) == (448 - RewardBoxes.BIG) / 2, "one box centred");
        int five = RewardBoxes.left(448, 5, RewardBoxes.BIG);
        check(five >= 0 && five + 5 * RewardBoxes.BIG + 4 * RewardBoxes.GAP <= 448, "five big boxes fit");

        // The results screen gets what was really paid, once.
        File dir = Files.createTempDirectory("reward-boxes-test").toFile();
        ShardWallet wallet = ShardWallet.forFile(new File(dir, "shards"));
        ShardReward.takeLastPaid();
        check(ShardReward.takeLastPaid() == null, "nothing paid yet");
        ShardReward.pay(wallet, ShardReward.of(10, 3, 1, 0, 0), 1.1);
        int[] paid = ShardReward.takeLastPaid();
        check(paid != null && paid[0] == 11 && paid[1] == 3 && paid[2] == 1, "paid with Shard Hunter");
        check(ShardReward.takeLastPaid() == null, "shown only once");
        ShardWallet full = ShardWallet.forFile(new File(dir, "full"));
        full.add(ShardType.COMMON, Integer.MAX_VALUE);
        check(ShardReward.pay(full, ShardReward.of(5, 0, 0, 0, 0), 1.0) == null, "full wallet pays nothing");
        check(ShardReward.takeLastPaid() == null, "failed pay leaves no boxes");

        System.out.println("RewardBoxesTest: " + checks + " checks passed");
    }
}
