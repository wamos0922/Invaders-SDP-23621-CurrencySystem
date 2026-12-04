package engine;

import java.util.Properties;

/**
 * Tracks the player's diamond balance and keeps it persisted to disk, the
 * same way {@link CurrencyManager} does for coins.
 *
 * Story clear diamonds follow {@link StoryLevelRewards}; other modes keep
 * their existing rules. Pending run earnings are held in {@link GameState}
 * until the mode's settlement logic banks them. Story also has a separate
 * first-clear ending bonus; meteors can provide additional diamonds.
 * This class persists the wallet, not the per-level reward schedule.
 *
 * @author GoG - Currency System
 */
public final class DiamondManager {

	/** Singleton instance. */
	private static DiamondManager instance;

	static synchronized void clearProfileCache() {
		instance = null;
	}

	/** How {@link #bank(int)} handled a reward (GOG-179). */
	public enum BankResult {
		/** In the saved wallet. */
		BANKED,
		/** The wallet could not be saved; kept and retried later. */
		KEPT_FOR_RETRY
	}

	/** Current diamond balance, persisted to disk. Never negative. */
	private int diamonds;

	/**
	 * Diamonds owed to the wallet that could not even be written to the
	 * unbanked journal (GOG-179). Moved there on the next retry.
	 */
	private int unsavedInMemory;

	/**
	 * Private constructor, loads whatever balance was last saved and pays
	 * any diamonds a failed save left owed (GOG-179).
	 */
	private DiamondManager() {
		this.diamonds = Math.max(0, FileManager.getInstance().loadDiamonds());
		retryUnbanked();
	}

	/**
	 * Controls access to the diamond manager.
	 *
	 * @return shared instance of DiamondManager.
	 */
	public static synchronized DiamondManager getInstance() {
		if (instance == null)
			instance = new DiamondManager();
		return instance;
	}

	/**
	 * Banks diamonds into the permanent balance, e.g. when the player
	 * cashes out a run's pending diamonds, and immediately persists the
	 * new balance. Capped at Integer.MAX_VALUE instead of overflowing.
	 *
	 * @param amount
	 *            Amount of diamonds to add. Ignored if not positive.
	 */
	public synchronized void addDiamonds(final int amount) {
		if (amount <= 0)
			return;
		if (!retryUnbanked()) {
			// A paid journal is still on disk: changing the wallet now could
			// pay it twice, so keep these for a retry instead (GOG-179).
			keepForRetry(amount);
			return;
		}
		int updated = (int) Math.min(Integer.MAX_VALUE,
				(long) this.diamonds + amount);
		if (save(updated))
			this.diamonds = updated;
	}

	/**
	 * @return current diamond balance.
	 */
	public synchronized int getDiamonds() {
		return this.diamonds;
	}

	/**
	 * Diamonds shown on the in-game HUD (GOG-157): the saved balance plus
	 * the diamonds earned this run but not banked yet, such as a caught
	 * meteor diamond. Pending diamonds lost on death drop back out.
	 *
	 * @param wallet
	 *            Saved diamond balance.
	 * @param pending
	 *            Diamonds earned but not banked yet.
	 * @return The total, capped at Integer.MAX_VALUE.
	 */
	public static int hudTotal(final int wallet, final int pending) {
		return (int) Math.min(Integer.MAX_VALUE,
				(long) Math.max(0, wallet) + Math.max(0, pending));
	}

	/**
	 * Checks whether the balance covers a price, without changing it.
	 *
	 * @param amount
	 *            Price to check.
	 * @return true if the player currently has at least that many diamonds.
	 */
	public synchronized boolean canAfford(final int amount) {
		return amount >= 0 && this.diamonds >= amount;
	}

	/**
	 * Attempts to spend diamonds, e.g. buying a skin. Checks-then-spends in
	 * one call so a caller never needs to call getDiamonds() first. Persists
	 * the new balance immediately on success.
	 *
	 * @param amount
	 *            Amount of diamonds to spend. Must be positive.
	 * @return true if the balance had enough diamonds and the amount was
	 *         deducted; false if funds were insufficient and nothing
	 *         changed.
	 */
	public synchronized boolean trySpend(final int amount) {
		if (amount <= 0)
			throw new IllegalArgumentException("amount must be positive");
		if (!retryUnbanked())
			return false; // Wallet locked until a paid journal is removed.
		if (this.diamonds < amount)
			return false;
		int updated = this.diamonds - amount;
		if (!save(updated))
			return false;
		this.diamonds = updated;
		return true;
	}

	/**
	 * Sets the diamond balance for local testing. This operation is available
	 * only when the stamina tester mode is enabled.
	 *
	 * @param amount New balance; must not be negative.
	 * @throws IllegalStateException when tester mode is not enabled.
	 * @throws IllegalArgumentException when amount is negative.
	 */
	public synchronized void setDiamondsForTester(final int amount) {
		requireTesterMode();
		if (amount < 0)
			throw new IllegalArgumentException("amount must not be negative");
		if (!save(amount))
			throw new IllegalStateException("Could not persist tester diamond balance");
		this.diamonds = amount;
	}

	/** Adds diamonds for local testing without changing normal reward rules. */
	public synchronized void addDiamondsForTester(final int amount) {
		requireTesterMode();
		if (amount < 0)
			throw new IllegalArgumentException("amount must not be negative");
		addDiamonds(amount);
	}

	private void requireTesterMode() {
		if (!Boolean.getBoolean(StaminaManager.TESTER_MODE_PROPERTY))
			throw new IllegalStateException("Enable -D"
					+ StaminaManager.TESTER_MODE_PROPERTY
					+ "=true to use tester controls");
	}

	/**
	 * Resets the balance to zero and persists it. Useful for tests; not
	 * meant to be called during normal play.
	 */
	public synchronized void reset() {
		if (save(0))
			this.diamonds = 0;
	}

	/**
	 * Writes the current balance to disk.
	 */
	synchronized boolean trySpendForStaminaRefill(final int stamina,
			final long timestamp) {
		if (!retryUnbanked())
			return false; // Wallet locked until a paid journal is removed.
		if (this.diamonds < 1)
			return false;
		int updated = this.diamonds - 1;
		if (!FileManager.getInstance().saveStaminaAndDiamonds(stamina,
				timestamp, updated))
			return false;
		this.diamonds = updated;
		return true;
	}

	/**
	 * Banks a mode's earned diamonds (GOG-179). If the wallet cannot be
	 * saved they are not lost: they go to the unbanked journal (or stay in
	 * memory if even that fails) and are paid by {@link #retryUnbanked()}.
	 *
	 * @param amount
	 *            Diamonds to bank. Nothing happens if not positive.
	 * @return Whether they are in the wallet or kept for a retry.
	 */
	public synchronized BankResult bank(final int amount) {
		if (amount <= 0)
			return BankResult.BANKED;
		if (!retryUnbanked()) {
			keepForRetry(amount);
			return BankResult.KEPT_FOR_RETRY;
		}
		int updated = add(this.diamonds, amount);
		if (save(updated)) {
			this.diamonds = updated;
			return BankResult.BANKED;
		}
		keepForRetry(amount);
		return BankResult.KEPT_FOR_RETRY;
	}

	/**
	 * Pays diamonds a failed save left owed (GOG-179). Runs when the wallet
	 * loads and before every wallet change. Never pays twice: the journal
	 * first records the balance the retry sets, and a later retry that
	 * finds the wallet already there only removes the journal.
	 *
	 * @return True if the wallet may change now. False while a journal that
	 *         was already paid is still on disk: changing the wallet would
	 *         stop it matching "applyTo", and the journal would be paid
	 *         again on the next retry.
	 */
	public synchronized boolean retryUnbanked() {
		FileManager files = FileManager.getInstance();
		Properties journal = files.loadUnbankedDiamonds();
		if (journal != null && journal.isEmpty())
			return true; // Unreadable: nothing paid from it; retry later.
		int owed = number(journal, "owed", 0);
		if (journal != null && this.diamonds == number(journal, "applyTo", -1)) {
			// A retry already paid these but couldn't remove the journal.
			if (!discardPaidJournal(files))
				return false;
			owed = 0;
		}
		owed = add(owed, this.unsavedInMemory);
		if (owed <= 0)
			return true;
		int updated = add(this.diamonds, owed);
		if (!files.saveUnbankedDiamonds(owed, updated))
			return true; // Not paid; the old journal (if any) still owes.
		this.unsavedInMemory = 0;
		if (!save(updated))
			return true; // Wallet unchanged, so "applyTo" can't match yet.
		this.diamonds = updated;
		Core.getLogger().info("Banked " + owed
				+ " diamonds a failed save had kept.");
		return discardPaidJournal(files);
	}

	/**
	 * Removes a journal whose diamonds are in the wallet, or at least
	 * empties it so it owes nothing.
	 *
	 * @return False if it is still on disk owing diamonds.
	 */
	private boolean discardPaidJournal(final FileManager files) {
		if (files.clearUnbankedDiamonds() || files.saveUnbankedDiamonds(0, -1))
			return true;
		Core.getLogger().warning("Couldn't remove paid unbanked diamonds;"
				+ " the wallet stays as it is until it can.");
		return false;
	}

	/**
	 * @return Diamonds owed to the wallet that are still waiting for a
	 *         save to work (GOG-179).
	 */
	public synchronized int getUnbanked() {
		return add(stillOwed(FileManager.getInstance().loadUnbankedDiamonds()),
				this.unsavedInMemory);
	}

	/**
	 * @return Diamonds the journal still owes: none if a retry already set
	 *         the wallet to its "applyTo" balance.
	 */
	private int stillOwed(final Properties journal) {
		if (journal == null
				|| this.diamonds == number(journal, "applyTo", -1))
			return 0;
		return number(journal, "owed", 0);
	}

	/** Adds diamonds that could not be banked to the unbanked journal. */
	private void keepForRetry(final int amount) {
		FileManager files = FileManager.getInstance();
		int owed = add(stillOwed(files.loadUnbankedDiamonds()),
				add(amount, this.unsavedInMemory));
		if (files.saveUnbankedDiamonds(owed, -1)) {
			this.unsavedInMemory = 0;
			Core.getLogger().warning("Could not save the wallet; kept "
					+ amount + " diamonds to bank later.");
		} else {
			this.unsavedInMemory = add(this.unsavedInMemory, amount);
			Core.getLogger().warning("Could not save " + amount
					+ " diamonds; kept them for this session and will retry.");
		}
	}

	/** @return a + b, capped at Integer.MAX_VALUE. */
	private static int add(final int a, final int b) {
		return (int) Math.min(Integer.MAX_VALUE,
				(long) Math.max(0, a) + Math.max(0, b));
	}

	/** @return A whole number from the journal, or the default. */
	private static int number(final Properties journal, final String key,
			final int fallback) {
		if (journal == null)
			return fallback;
		try {
			return Integer.parseInt(journal.getProperty(key, "").trim());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	private boolean save(final int balance) {
		return FileManager.getInstance().saveDiamonds(balance);
	}

	/**
	 * Pays a one-time reward (GOG-177). The new balance and the reward's id
	 * are saved in one write, so the reward is never half paid or paid
	 * twice. A reward the saved balance already includes is skipped.
	 *
	 * @param amount
	 *            Diamonds to add.
	 * @param reward
	 *            Reward id, e.g. "boss40".
	 * @return true if it is paid (now or before); false if it couldn't be
	 *         saved right now and nothing changed.
	 */
	public synchronized boolean payReward(final int amount,
			final String reward) {
		if (hasReward(reward))
			return true;
		if (!retryUnbanked())
			return false; // Wallet locked until a paid journal is removed.
		int updated = add(this.diamonds, amount);
		if (!FileManager.getInstance().saveDiamondsWithReward(updated, reward))
			return false;
		this.diamonds = updated;
		return true;
	}

	/**
	 * @param reward
	 *            Reward id, e.g. "boss40".
	 * @return true if the saved balance already includes that reward.
	 */
	public synchronized boolean hasReward(final String reward) {
		return FileManager.getInstance().diamondsInclude(reward);
	}

	static void resetInstanceForTests() {
		instance = null;
	}
}
