package engine;

import java.io.File;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * Story boss completion rewards (GOG-38, GOG-99): one-time coin bonuses
 * at levels 10, 20 and 30, plus the existing final story bonus.
 * Normal gameplay earnings are unaffected.
 *
 * The bonus is banked straight away through CurrencyManager and
 * DiamondManager. It is never added to the run's pending diamonds, so the
 * cash-out decision works exactly as before. Each bonus pays out once per
 * profile, so replaying a level cannot farm it. Existing claims are retained.
 * Claimed levels are kept in the "level-rewards" file next to the other
 * save files.
 *
 * GOG-177: each currency is paid in the same save as its "paid" mark (the
 * reward id, e.g. "boss10", stored with the coin or diamond balance). A
 * failed save changes nothing, so a reward is never marked paid without
 * being paid, and never paid twice. If only part of a reward got paid
 * (for example the coins but not the diamonds), the rest is paid the next
 * time the rewards are loaded or the level is cleared. The "level-rewards"
 * file is only a quick list; old entries in it still count as paid.
 */
public final class LevelRewards {

	/** Coins for clearing the final level. */
	static final int FINAL_COINS = 50;
	/** Diamonds for clearing the final level. */
	static final int FINAL_DIAMONDS = 3;
	/** Save file listing the levels whose reward was already claimed. */
	private static final String FILE_NAME = "level-rewards";

	/** Application logger. */
	private static final Logger LOGGER = Logger.getLogger(Core.class
			.getSimpleName());
	/** Levels already claimed; loaded from disk on first use. */
	private static TreeSet<Integer> claimed;

	static synchronized void clearProfileCache() {
		claimed = null;
	}

	/** A bonus for one cleared level. */
	public static final class Reward {
		/** Heading shown on the reward screen. */
		private final String title;
		/** Bonus coins. */
		private final int coins;
		/** Bonus diamonds. */
		private final int diamonds;

		Reward(final String title, final int coins, final int diamonds) {
			this.title = title;
			this.coins = coins;
			this.diamonds = diamonds;
		}

		/** @return Heading shown on the reward screen. */
		public String getTitle() {
			return this.title;
		}

		/** @return Bonus coins. */
		public int getCoins() {
			return this.coins;
		}

		/** @return Bonus diamonds. */
		public int getDiamonds() {
			return this.diamonds;
		}
	}

	/** Not used. Static class. */
	private LevelRewards() {
	}

	/**
	 * The bonus a story level is worth, whether or not it was claimed.
	 *
	 * @param level
	 *            Story level, 1 to the last level.
	 * @return The bonus, or null if the level gives none.
	 */
	public static Reward rewardFor(final int level) {
		if (level == StoryMode.TOTAL_LEVELS)
			return new Reward("Story complete!", FINAL_COINS, FINAL_DIAMONDS);
		if (level == 10)
			return new Reward("Boss defeated!", 20, 0);
		if (level == 20)
			return new Reward("Boss defeated!", 30, 0);
		if (level == 30)
			return new Reward("Boss defeated!", 40, 0);
		return null;
	}

	/**
	 * Pays a level's bonus if it has one and it was never claimed before.
	 * Call once when a story level is cleared alive.
	 *
	 * @param level
	 *            Story level that was just cleared.
	 * @return The bonus that was paid, or null if nothing was paid.
	 */
	public static synchronized Reward claim(final int level) {
		Reward reward = rewardFor(level);
		if (reward == null || isClaimed(level))
			return null;

		// GOG-177: each payment is saved together with its "paid" mark, so
		// a part that was already paid is skipped and a failed save
		// changes nothing.
		String id = rewardId(level);
		boolean coinsPaid = reward.getCoins() <= 0 || CurrencyManager
				.getInstance().payReward(reward.getCoins(), id);
		boolean diamondsPaid = reward.getDiamonds() <= 0 || DiamondManager
				.getInstance().payReward(reward.getDiamonds(), id);
		if (!coinsPaid || !diamondsPaid) {
			LOGGER.warning("Could not save the level " + level
					+ " reward; the unpaid part is paid next time.");
			return null;
		}

		// Only a quick list now: if it can't be saved, the "paid" marks
		// in the balance files still stop a second payment.
		claimedLevels().add(level);
		if (!save())
			LOGGER.warning("Could not save the level rewards list.");
		LOGGER.info("Level " + level + " reward: +" + reward.getCoins()
				+ " coins, +" + reward.getDiamonds() + " diamonds.");
		return reward;
	}

	/**
	 * @param level
	 *            Story level.
	 * @return True if that level's bonus was already paid.
	 */
	public static synchronized boolean isClaimed(final int level) {
		if (claimedLevels().contains(level))
			return true;
		Reward reward = rewardFor(level);
		return reward != null && fullyPaid(level, reward);
	}

	/** @return Id stored with the balances once a level's bonus is paid. */
	static String rewardId(final int level) {
		return "boss" + level;
	}

	/** @return True if every currency of the reward is marked paid. */
	private static boolean fullyPaid(final int level, final Reward reward) {
		String id = rewardId(level);
		return (reward.getCoins() <= 0
				|| CurrencyManager.getInstance().hasReward(id))
				&& (reward.getDiamonds() <= 0
				|| DiamondManager.getInstance().hasReward(id));
	}

	/** @return True if some, but not all, of the reward is marked paid. */
	private static boolean partlyPaid(final int level, final Reward reward) {
		String id = rewardId(level);
		boolean coins = reward.getCoins() > 0
				&& CurrencyManager.getInstance().hasReward(id);
		boolean diamonds = reward.getDiamonds() > 0
				&& DiamondManager.getInstance().hasReward(id);
		return (coins || diamonds) && !fullyPaid(level, reward);
	}

	/**
	 * Pays the rest of any reward that a failed save left half paid
	 * (GOG-177). Already-paid parts are skipped, so nothing is paid twice.
	 */
	private static void finishPartlyPaid() {
		for (int level = 1; level <= StoryMode.TOTAL_LEVELS; level++) {
			Reward reward = rewardFor(level);
			if (reward != null && !claimed.contains(level)
					&& partlyPaid(level, reward)
					&& claim(level) != null)
				LOGGER.info("Finished the half-paid level " + level
						+ " reward.");
		}
	}

	/** Forgets the cached claims so the next call reads the file again. */
	static synchronized void reloadForTests() {
		claimed = null;
	}

	/** @return Claimed levels, loaded from disk on first use. */
	private static synchronized TreeSet<Integer> claimedLevels() {
		if (claimed == null) {
			claimed = new TreeSet<Integer>();
			try {
				File file = saveFile();
				if (file.isFile()) {
					String text = new String(Files.readAllBytes(
							file.toPath()), StandardCharsets.UTF_8).trim();
					for (String part : text.split(",")) {
						if (!part.trim().isEmpty())
							claimed.add(Integer.parseInt(part.trim()));
					}
				}
			} catch (IOException | NumberFormatException e) {
				LOGGER.warning("Could not read level rewards: "
						+ e.getMessage());
			}
			finishPartlyPaid();
		}
		return claimed;
	}

	/** @return True if the claimed levels were written to disk. */
	private static boolean save() {
		StringBuilder text = new StringBuilder();
		for (int level : Collections.unmodifiableSet(claimedLevels())) {
			if (text.length() > 0)
				text.append(',');
			text.append(level);
		}
		try {
			File file = saveFile();
			File temp = new File(file.getPath() + ".tmp");
			Files.write(temp.toPath(),
					text.toString().getBytes(StandardCharsets.UTF_8));
			Files.move(temp.toPath(), file.toPath(),
					StandardCopyOption.REPLACE_EXISTING);
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	/**
	 * Same folder as the other save files (see FileManager), including the
	 * "game.saveDirectory" override used by tests.
	 *
	 * @return The save file.
	 * @throws IOException
	 *             If the application folder cannot be found.
	 */
	private static File saveFile() throws IOException {
		String saveDirectory = System.getProperty("game.saveDirectory");
		if (saveDirectory != null && !saveDirectory.trim().isEmpty())
			return new File(saveDirectory, FILE_NAME);
		String jarPath = LevelRewards.class.getProtectionDomain()
				.getCodeSource().getLocation().getPath();
		jarPath = URLDecoder.decode(jarPath, "UTF-8");
		return new File(new File(jarPath).getParent(), FILE_NAME);
	}
}
