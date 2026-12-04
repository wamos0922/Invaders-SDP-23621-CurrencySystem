package engine;

import java.util.Properties;
import java.util.UUID;

/**
 * Tracks the player's coin balance and keeps it persisted to disk, so it
 * survives between game launches (unlike score, which resets every run)
 * and is shared by every screen that reads or spends it - the in-game HUD
 * and the shop both go through this single instance.
 *
 * Coins are the main currency: earned from enemy drops and meant for
 * gameplay purchases. Diamonds live in {@link DiamondManager}.
 *
 * Every change to the balance is written straight to disk (via
 * {@link FileManager}) rather than only on exit, so a crash or force-quit
 * can't lose earned coins. The balance is stored in its own file, separate
 * from the player profile, so saving coins can never overwrite achievement
 * progress (and vice versa).
 *
 * @author GoG - Currency System
 */
public final class CurrencyManager {

	/** Singleton instance. */
	private static CurrencyManager instance;

	static synchronized void clearProfileCache() {
		instance = null;
	}

	/** Current coin balance, persisted to disk. Never negative. */
	private int coins;

	/**
	 * Private constructor, loads whatever balance was last saved.
	 */
	private CurrencyManager() {
		this.coins = Math.max(0, FileManager.getInstance().loadCoins());
		payPendingRefunds();
	}

	/**
	 * Controls access to the currency manager.
	 *
	 * @return shared instance of CurrencyManager.
	 */
	public static synchronized CurrencyManager getInstance() {
		if (instance == null)
			instance = new CurrencyManager();
		return instance;
	}

	/**
	 * Adds coins to the current balance, e.g. when the player collects a
	 * dropped coin or another system (achievements, challenges) rewards
	 * them, and immediately persists the new balance. The balance is
	 * capped at Integer.MAX_VALUE instead of overflowing into negatives.
	 *
	 * @param amount
	 *            Amount of coins to add. Ignored if not positive.
	 */
	public void addCoins(final int amount) {
		if (amount <= 0)
			return;
		this.coins = (int) Math.min(Integer.MAX_VALUE,
				(long) this.coins + amount);
		save();
	}

	/**
	 * @return current coin balance.
	 */
	public int getCoins() {
		return this.coins;
	}

	/**
	 * Checks whether the balance covers a price, without changing it. Handy
	 * for greying out shop entries; to actually buy, call
	 * {@link #trySpend(int)}, which checks again.
	 *
	 * @param amount
	 *            Price to check.
	 * @return true if the player currently has at least that many coins.
	 */
	public boolean canAfford(final int amount) {
		return amount >= 0 && this.coins >= amount;
	}

	/**
	 * Attempts to spend coins, e.g. for a shop purchase or ship unlock.
	 * Deliberately checks-then-spends in one call so a caller never needs to
	 * call getCoins() first and race against another deduction. The new
	 * balance is saved first and only then kept, so a deduction never
	 * counts unless it is on disk (GOG-176).
	 *
	 * @param amount
	 *            Amount of coins to spend. Must be positive.
	 * @return true if the balance had enough coins and the deduction was
	 *         saved; false if funds were insufficient or the new balance
	 *         could not be saved. On false nothing changed.
	 */
	public boolean trySpend(final int amount) {
		if (amount <= 0)
			throw new IllegalArgumentException("amount must be positive");
		if (this.coins < amount)
			return false;
		int updated = this.coins - amount;
		if (!save(updated))
			return false;
		this.coins = updated;
		return true;
	}

	/**
	 * Pays a one-time reward (GOG-177). The new balance and the reward's id
	 * are saved in one write, so the reward can never be half paid, and it
	 * is never paid twice: a reward the saved balance already includes is
	 * skipped.
	 *
	 * @param amount
	 *            Coins to add.
	 * @param reward
	 *            Reward id, e.g. "boss10".
	 * @return true if it is paid (now or before); false if the save failed
	 *         and nothing changed.
	 */
	public boolean payReward(final int amount, final String reward) {
		if (hasReward(reward))
			return true;
		int updated = (int) Math.min(Integer.MAX_VALUE,
				(long) this.coins + Math.max(0, amount));
		if (!FileManager.getInstance().saveCoinsWithReward(updated, reward))
			return false;
		this.coins = updated;
		return true;
	}

	/**
	 * Gives back coins for a shop purchase that could not be saved
	 * (GOG-183). The refund is saved together with its own id, so it is
	 * never paid twice. If the balance can't be saved now, the refund is
	 * written to a small file and paid the next time the game starts.
	 *
	 * @param amount
	 *            Coins to give back. Nothing happens if not positive.
	 * @return true if the refund is in the saved balance now; false if it
	 *         is kept to be paid later.
	 */
	public boolean refund(final int amount) {
		if (amount <= 0)
			return true;
		payPendingRefunds();
		String id = "refund-" + UUID.randomUUID();
		if (payReward(amount, id))
			return true;
		FileManager files = FileManager.getInstance();
		Properties owed = files.loadPendingCoinRefunds();
		if (owed != null) {
			owed.setProperty(id, Integer.toString(amount));
			if (files.savePendingCoinRefunds(owed)) {
				Core.getLogger().warning("Could not save a refund of "
						+ amount + " coins; it is paid when the game starts.");
				return false;
			}
		}
		// Even that failed: keep the coins for this session. The next coin
		// save that works writes them with the rest of the balance.
		this.coins = (int) Math.min(Integer.MAX_VALUE,
				(long) this.coins + amount);
		Core.getLogger().warning("Could not save a refund of " + amount
				+ " coins; kept for this session.");
		return false;
	}

	/**
	 * Pays the shop refunds a failed save left owed (GOG-183). Each is
	 * paid with its id, so one the balance already includes is skipped and
	 * only removed from the file.
	 */
	private void payPendingRefunds() {
		FileManager files = FileManager.getInstance();
		Properties owed = files.loadPendingCoinRefunds();
		if (owed == null || owed.isEmpty())
			return;
		Properties left = new Properties();
		for (String id : owed.stringPropertyNames()) {
			int amount;
			try {
				amount = Integer.parseInt(owed.getProperty(id).trim());
			} catch (NumberFormatException e) {
				continue;
			}
			if (amount > 0 && !payReward(amount, id))
				left.setProperty(id, Integer.toString(amount));
		}
		files.savePendingCoinRefunds(left);
	}

	/**
	 * @param reward
	 *            Reward id, e.g. "boss10".
	 * @return true if the saved balance already includes that reward.
	 */
	public boolean hasReward(final String reward) {
		return FileManager.getInstance().coinsInclude(reward);
	}

	/**
	 * Resets the balance to zero and persists it. Useful for tests; not
	 * meant to be called during normal play.
	 */
	public void reset() {
		this.coins = 0;
		save();
	}

	/**
	 * Takes back coins when a level is restarted (GOG-176 review). Unlike
	 * {@link #trySpend(int)}, the coins are taken back even if saving fails
	 * right now, so a restarted attempt's coins can't be collected twice.
	 * The balance never goes below zero.
	 *
	 * @param amount
	 *            Coins to take back. Nothing happens if not positive.
	 */
	public void reclaim(final int amount) {
		if (amount <= 0)
			return;
		this.coins = Math.max(0, this.coins - amount);
		save();
	}

	/**
	 * Writes the current balance to disk.
	 */
	private void save() {
		save(this.coins);
	}

	/**
	 * Writes a balance to disk.
	 *
	 * @param balance
	 *            Balance to save.
	 * @return True if it was saved.
	 */
	private boolean save(final int balance) {
		return FileManager.getInstance().saveCoins(balance);
	}
}
