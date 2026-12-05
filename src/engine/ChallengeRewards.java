package engine;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Properties;
import java.util.Random;

import skilltree.SaveFile;
import skilltree.ShardType;
import skilltree.ShardWallet;

/**
 * Shard rewards of the daily and weekly challenges (GOG-46): paid once per
 * day and once per week (the week starts on Sunday). Replaying a cleared
 * challenge is allowed, it just pays nothing until the next reset.
 *
 * Saved per profile in the "challenge-claims" file: the last day and the
 * last week whose reward was paid. Since GOG-180 the claim is also saved
 * with the shards themselves, in the same write, so a reward is never
 * marked claimed without its shards and never paid twice. Shard Hunter is
 * applied by {@link ShardReward}.
 */
public final class ChallengeRewards {

	/** Daily reward: 10 Common, 3 Rare, 1 Epic. */
	public static final int[] DAILY = ShardReward.of(10, 3, 1, 0, 0);
	/** Weekly reward: 25 Common, 8 Rare, 3 Epic, 1 Legendary. */
	public static final int[] WEEKLY = ShardReward.of(25, 8, 3, 1, 0);
	/** Chance of 1 extra Mythic shard with the weekly reward. */
	public static final double WEEKLY_MYTHIC_CHANCE = 0.2;
	/** Save file name. */
	private static final String FILE_NAME = "challenge-claims";
	/** Paid marks saved with the shards (GOG-180). */
	private static final String DAILY_MARK = "daily";
	private static final String WEEKLY_MARK = "weekly";
	/** Results text when the shards couldn't be saved; nothing claimed. */
	static final String COULDNT_PAY = "Couldn't save the shards, try again";

	/** Shared instance. */
	private static ChallengeRewards instance;

	static synchronized void clearProfileCache() {
		instance = null;
	}

	/** Where the claims are saved. */
	private final File file;
	/** Last day whose daily reward was paid, or null. */
	private LocalDate dailyClaimed;
	/** Start (Sunday) of the last week whose reward was paid, or null. */
	private LocalDate weeklyClaimed;

	private ChallengeRewards(final File file) {
		this.file = file;
		Properties saved = SaveFile.read(file);
		this.dailyClaimed = date(saved, "daily");
		this.weeklyClaimed = date(saved, "weekly");
	}

	/** @return The player's claims, saved per profile. */
	public static synchronized ChallengeRewards getInstance() {
		if (instance == null) {
			instance = new ChallengeRewards(SaveFile.locate(FILE_NAME));
			instance.syncFrom(ShardWallet.getInstance());
		}
		return instance;
	}

	/**
	 * Claims saved to a given file, for tests.
	 *
	 * @param file
	 *            Save file.
	 * @return New claims reading and writing that file.
	 */
	public static ChallengeRewards forFile(final File file) {
		return new ChallengeRewards(file);
	}

	/**
	 * Connects the rewards to the daily and weekly challenges. Safe to
	 * call more than once.
	 */
	public static void install() {
		DailyChallenge.setRewardHandler(day -> getInstance().claimDaily(day,
				ShardWallet.getInstance(), ShardReward.playerFactor()));
		WeeklyChallenge.setRewardHandler(week -> getInstance().claimWeekly(
				week, ShardWallet.getInstance(), ShardReward.playerFactor(),
				new Random()));
	}

	/**
	 * @param day
	 *            A day.
	 * @return True if that day's daily reward was already paid.
	 */
	public boolean isDailyClaimed(final LocalDate day) {
		return day.equals(this.dailyClaimed);
	}

	/**
	 * @param day
	 *            Any day of the week.
	 * @return True if that week's weekly reward was already paid.
	 */
	public boolean isWeeklyClaimed(final LocalDate day) {
		return WeeklyChallenge.weekStart(day).equals(this.weeklyClaimed);
	}

	/**
	 * Pays the daily reward, once per day.
	 *
	 * @param day
	 *            Day of the cleared challenge.
	 * @param wallet
	 *            Wallet to pay into.
	 * @param factor
	 *            1.0, or 1.1 with Shard Hunter.
	 * @return Text for the results screen, or null if already paid today.
	 */
	public String claimDaily(final LocalDate day, final ShardWallet wallet,
			final double factor) {
		syncFrom(wallet);
		if (isDailyClaimed(day))
			return null;
		int[] paid = ShardReward.pay(wallet, DAILY, factor, DAILY_MARK,
				day.toString());
		if (paid == null)
			return COULDNT_PAY;
		this.dailyClaimed = day;
		saveClaims();
		return ShardReward.describe(paid);
	}

	/**
	 * Pays the weekly reward, once per week.
	 *
	 * @param day
	 *            Any day of the cleared week.
	 * @param wallet
	 *            Wallet to pay into.
	 * @param factor
	 *            1.0, or 1.1 with Shard Hunter.
	 * @param random
	 *            Rolls the Mythic bonus chance.
	 * @return Text for the results screen, or null if already paid this
	 *         week.
	 */
	public String claimWeekly(final LocalDate day, final ShardWallet wallet,
			final double factor, final Random random) {
		syncFrom(wallet);
		if (isWeeklyClaimed(day))
			return null;
		int[] reward = WEEKLY.clone();
		if (random.nextDouble() < WEEKLY_MYTHIC_CHANCE)
			reward[ShardType.MYTHIC.ordinal()] = 1;
		LocalDate week = WeeklyChallenge.weekStart(day);
		int[] paid = ShardReward.pay(wallet, reward, factor, WEEKLY_MARK,
				week.toString());
		if (paid == null)
			return COULDNT_PAY;
		this.weeklyClaimed = week;
		saveClaims();
		return ShardReward.describe(paid);
	}

	/**
	 * Reads the paid marks saved with the shards (GOG-180). The wallet is
	 * the source of truth: a reward is claimed exactly when its shards are
	 * saved. This file is only a copy for the menus, so if saving it
	 * failed, the claim comes back from the wallet here.
	 *
	 * @param wallet
	 *            Wallet the rewards are paid into.
	 */
	void syncFrom(final ShardWallet wallet) {
		LocalDate daily = date(wallet.getMark(DAILY_MARK));
		LocalDate weekly = date(wallet.getMark(WEEKLY_MARK));
		boolean changed = false;
		if (daily != null && (this.dailyClaimed == null
				|| daily.isAfter(this.dailyClaimed))) {
			this.dailyClaimed = daily;
			changed = true;
		}
		if (weekly != null && (this.weeklyClaimed == null
				|| weekly.isAfter(this.weeklyClaimed))) {
			this.weeklyClaimed = weekly;
			changed = true;
		}
		if (changed)
			saveClaims();
	}

	/** Saves the menu copy; the claim itself is already in the wallet. */
	private void saveClaims() {
		if (!save())
			Core.getLogger().warning("Couldn't save challenge claims; "
					+ "kept with the shards, so nothing is paid twice.");
	}

	private boolean save() {
		Properties values = new Properties();
		if (this.dailyClaimed != null)
			values.setProperty("daily", this.dailyClaimed.toString());
		if (this.weeklyClaimed != null)
			values.setProperty("weekly", this.weeklyClaimed.toString());
		return SaveFile.write(this.file, values,
				"Daily and weekly rewards claimed (GOG-46)");
	}

	private static LocalDate date(final Properties saved, final String key) {
		return date(saved.getProperty(key));
	}

	private static LocalDate date(final String value) {
		try {
			return value == null ? null : LocalDate.parse(value.trim());
		} catch (DateTimeParseException e) {
			return null;
		}
	}
}
