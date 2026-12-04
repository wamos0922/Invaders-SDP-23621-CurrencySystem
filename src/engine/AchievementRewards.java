package engine;

import java.util.HashMap;
import java.util.Map;

/**
 * Coin and diamond rewards for unlocking achievements (GOG-159).
 *
 * Every achievement belongs to one of four tiers. The reward is paid once,
 * at the moment the achievement unlocks, straight into CurrencyManager and
 * DiamondManager, which save the new balance right away. An achievement
 * that is not listed here (one added later) pays the Easy reward.
 */
public final class AchievementRewards {

	/** Reward tiers, from small first steps to the hardest challenges. */
	public enum Tier {
		/** First steps and Bronze tiers. */
		EASY(5, 0),
		/** Silver tiers and act clears. */
		MEDIUM(10, 0),
		/** Gold tiers and skill challenges. */
		HARD(20, 1),
		/** The hardest achievements in the game. */
		LEGENDARY(40, 5);

		/** Coins paid. */
		private final int coins;
		/** Diamonds paid. */
		private final int diamonds;

		Tier(final int coins, final int diamonds) {
			this.coins = coins;
			this.diamonds = diamonds;
		}

		/** @return Coins paid by this tier. */
		public int getCoins() {
			return this.coins;
		}

		/** @return Diamonds paid by this tier. */
		public int getDiamonds() {
			return this.diamonds;
		}
	}

	/** Tier of every achievement, by achievement id. */
	private static final Map<String, Tier> TIERS = new HashMap<String, Tier>();

	static {
		// Page 1: general.
		put(Tier.EASY, "first_kill", "first_boss_kill");
		put(Tier.MEDIUM, "infinity_void");
		put(Tier.HARD, "starter_ship_win");
		put(Tier.LEGENDARY, AchievementManager.LEVEL10_ALL_SHIPS_ID,
				"true_ending");

		// Page 2: Bronze, Silver and Gold tiers.
		put(Tier.EASY, "bronze_hunter", "bronze_survivor", "accuracy_60",
				"runcoin_10", "item_use_bronze");
		put(Tier.MEDIUM, "silver_hunter", "silver_survivor", "accuracy_90",
				"runcoin_25", "item_use_silver");
		put(Tier.HARD, "gold_hunter", "gold_survivor", "accuracy_100",
				"runcoin_50", "item_use_gold");

		// Page 3: story and bosses. Boss levels already pay a level bonus,
		// so the single boss kills stay Easy.
		put(Tier.EASY, AchievementManager.FLIGHT_SCHOOL_ID,
				AchievementManager.bossId("ai_warship"),
				AchievementManager.bossId("tempest_queen"),
				AchievementManager.bossId("ring_dreadnought"),
				AchievementManager.bossId("ai_commander"));
		put(Tier.MEDIUM, AchievementManager.actId(1),
				AchievementManager.actId(2), AchievementManager.actId(3),
				AchievementManager.HALFWAY_ID);
		put(Tier.HARD, AchievementManager.BOSS_HUNTER_ID,
				AchievementManager.UNTOUCHABLE_ID,
				AchievementManager.SPEED_KILL_ID);

		// Page 4: endless.
		put(Tier.EASY, AchievementManager.VOYAGER_IDS[0],
				AchievementManager.ENDLESS_BOSS_ID,
				AchievementManager.CLEAN_SWEEP_ID);
		put(Tier.MEDIUM, AchievementManager.VOYAGER_IDS[1],
				AchievementManager.LAST_STAND_ID,
				AchievementManager.VETERAN_ID);
		put(Tier.HARD, AchievementManager.VOYAGER_IDS[2],
				AchievementManager.SECTOR_EXPLORER_ID,
				AchievementManager.MARATHON_ID);
		put(Tier.LEGENDARY, AchievementManager.BOSS_RUSH_ID);
	}

	/** Not used. Static class. */
	private AchievementRewards() {
	}

	private static void put(final Tier tier, final String... ids) {
		for (String id : ids)
			TIERS.put(id, tier);
	}

	/**
	 * @param id Achievement id.
	 * @return Its reward tier; Easy when the id is not listed.
	 */
	public static Tier tierFor(final String id) {
		Tier tier = TIERS.get(id);
		return tier == null ? Tier.EASY : tier;
	}

	/**
	 * @param id Achievement id.
	 * @return Whether the id has its own tier (not the Easy fallback).
	 */
	static boolean isListed(final String id) {
		return TIERS.containsKey(id);
	}

	/**
	 * Pays an achievement's reward exactly once per profile (GOG-178). The
	 * coin and diamond files each save the new balance together with the
	 * reward's id (payReward, GOG-177), so a reward they already include
	 * is skipped: calling this again, or after the achievement re-locks,
	 * never pays twice.
	 *
	 * @param id Achievement id.
	 * @return True if the whole reward is saved (now or before); false if
	 *         a part couldn't be saved yet and should be retried.
	 */
	static boolean pay(final String id) {
		Tier tier = tierFor(id);
		String reward = rewardId(id);
		boolean coins = CurrencyManager.getInstance()
				.payReward(tier.getCoins(), reward);
		boolean diamonds = tier.getDiamonds() <= 0 || DiamondManager
				.getInstance().payReward(tier.getDiamonds(), reward);
		return coins && diamonds;
	}

	/**
	 * @param id Achievement id.
	 * @return Its id in the coin and diamond files' reward list.
	 */
	static String rewardId(final String id) {
		return "achievement_" + id;
	}

	/**
	 * Short reward text, e.g. "+20 coins +1 diamond".
	 *
	 * @param id Achievement id.
	 * @return The reward as text.
	 */
	public static String describe(final String id) {
		Tier tier = tierFor(id);
		String text = "+" + tier.getCoins() + " coins";
		if (tier.getDiamonds() > 0)
			text += " +" + tier.getDiamonds()
					+ (tier.getDiamonds() == 1 ? " diamond" : " diamonds");
		return text;
	}
}
