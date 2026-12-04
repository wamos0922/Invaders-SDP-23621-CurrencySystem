package engine;

import java.io.File;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.TreeMap;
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
 * GOG-177: the claim and the payment are separate saves, so a claim is
 * written in two steps. First a pending entry (the level and the coin and
 * diamond balances before paying), then the payment, then the paid entry.
 * The file holds paid levels as "10" and pending ones as "p10:120:3".
 * A pending entry left by a failed or interrupted save is finished the
 * next time the ledger is used: each currency is paid only if its balance
 * is still the balance from before, so nothing is ever paid twice.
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
	/**
	 * Claims being paid (GOG-177): level to {coins before, diamonds
	 * before}. Loaded with the claimed levels.
	 */
	private static TreeMap<Integer, int[]> pending;
	/** True when the ledger changed but could not be saved yet. */
	private static boolean unsaved;

	static synchronized void clearProfileCache() {
		claimed = null;
		pending = null;
		unsaved = false;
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
		if (reward == null || claimedLevels().contains(level))
			return null;

		// 1. Record the claim as pending, with the balances before paying.
		// If even that can't be saved, pay nothing: the level stays
		// unclaimed and can pay out later (GOG-177).
		pending.put(level, new int[] { coins(), diamonds() });
		if (!save()) {
			pending.remove(level);
			LOGGER.warning("Could not save level rewards; level " + level
					+ " reward not paid yet.");
			return null;
		}

		// 2. Pay. If the coins can't be saved, nothing was paid: drop the
		// pending entry so the level can pay out later.
		if (!pay(level, reward)) {
			pending.remove(level);
			saveOrRetryLater();
			LOGGER.warning("Could not save the level " + level
					+ " reward coins; reward not paid yet.");
			return null;
		}
		LOGGER.info("Level " + level + " reward: +" + reward.getCoins()
				+ " coins, +" + reward.getDiamonds() + " diamonds.");
		return reward;
	}

	/**
	 * Pays a pending claim and marks it paid (GOG-177). Each currency is
	 * paid only while its balance is still the one from before the claim;
	 * any other balance means it was already paid, so it is skipped.
	 *
	 * @return False if the coins could not be saved; the claim then stays
	 *         pending and nothing was paid.
	 */
	private static boolean pay(final int level, final Reward reward) {
		int[] before = pending.get(level);
		if (reward.getCoins() > 0 && coins() == before[0]
				&& !CurrencyManager.getInstance().tryAddCoins(
						reward.getCoins()))
			return false;
		// bank() never loses diamonds: a failed save keeps them for a
		// retry (GOG-179), and diamonds() counts those too.
		if (reward.getDiamonds() > 0 && diamonds() == before[1])
			DiamondManager.getInstance().bank(reward.getDiamonds());

		// 3. Mark it paid. If that can't be saved, it counts as paid for
		// the rest of this session, and the save is retried on the next
		// call; the next launch would not pay it twice either, because
		// the balances no longer match "before".
		pending.remove(level);
		claimed.add(level);
		saveOrRetryLater();
		return true;
	}

	/** Finishes claims a failed or interrupted save left pending. */
	private static void finishPending() {
		for (Map.Entry<Integer, int[]> entry
				: new TreeMap<Integer, int[]>(pending).entrySet()) {
			Reward reward = rewardFor(entry.getKey());
			if (reward == null) {
				pending.remove(entry.getKey());
				unsaved = true;
			} else if (pay(entry.getKey(), reward)) {
				LOGGER.info("Finished the level " + entry.getKey()
						+ " reward a failed save left pending.");
			}
		}
		if (unsaved)
			saveOrRetryLater();
	}

	/** Saves the ledger, or remembers to retry on the next call. */
	private static void saveOrRetryLater() {
		unsaved = !save();
		if (unsaved)
			LOGGER.warning("Could not save level rewards; will retry.");
	}

	/** @return Saved coin balance. */
	private static int coins() {
		return CurrencyManager.getInstance().getCoins();
	}

	/** @return Diamonds in the wallet plus those waiting to be banked. */
	private static int diamonds() {
		DiamondManager wallet = DiamondManager.getInstance();
		return wallet.getDiamonds() + wallet.getUnbanked();
	}

	/**
	 * @param level
	 *            Story level.
	 * @return True if that level's bonus was already paid.
	 */
	public static synchronized boolean isClaimed(final int level) {
		return claimedLevels().contains(level);
	}

	/** Forgets the cached claims so the next call reads the file again. */
	static synchronized void reloadForTests() {
		clearProfileCache();
	}

	/**
	 * @return Claimed levels, loaded from disk on first use. Loading also
	 *         finishes any claim a failed save left pending (GOG-177), and
	 *         every call retries a ledger save that failed before.
	 */
	private static synchronized TreeSet<Integer> claimedLevels() {
		if (claimed == null) {
			claimed = new TreeSet<Integer>();
			pending = new TreeMap<Integer, int[]>();
			unsaved = false;
			try {
				File file = saveFile();
				if (file.isFile()) {
					String text = new String(Files.readAllBytes(
							file.toPath()), StandardCharsets.UTF_8).trim();
					for (String part : text.split(","))
						read(part.trim());
				}
			} catch (IOException e) {
				LOGGER.warning("Could not read level rewards: "
						+ e.getMessage());
			}
			finishPending();
		} else if (unsaved) {
			saveOrRetryLater();
		}
		return claimed;
	}

	/**
	 * Reads one ledger entry: "10" for a paid level, "p10:120:3" for a
	 * pending one. A broken entry is skipped instead of losing the rest.
	 */
	private static void read(final String part) {
		if (part.isEmpty())
			return;
		try {
			if (part.startsWith("p")) {
				String[] fields = part.substring(1).split(":");
				pending.put(Integer.parseInt(fields[0]),
						new int[] { Integer.parseInt(fields[1]),
								Integer.parseInt(fields[2]) });
			} else {
				claimed.add(Integer.parseInt(part));
			}
		} catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
			LOGGER.warning("Skipped a broken level rewards entry: " + part);
		}
	}

	/** @return True if the claimed levels were written to disk. */
	private static boolean save() {
		StringBuilder text = new StringBuilder();
		for (int level : claimed) {
			if (text.length() > 0)
				text.append(',');
			text.append(level);
		}
		for (Map.Entry<Integer, int[]> entry : pending.entrySet()) {
			if (text.length() > 0)
				text.append(',');
			text.append('p').append(entry.getKey()).append(':')
					.append(entry.getValue()[0]).append(':')
					.append(entry.getValue()[1]);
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
