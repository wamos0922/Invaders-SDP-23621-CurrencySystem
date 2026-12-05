package skilltree;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;

import entity.Ship.ShipType;

/**
 * Which skill nodes the player has unlocked (GOG-88). Nodes unlock in
 * order, so it is enough to keep how many nodes of each branch are owned:
 * Armor and Salvage once for every ship, Specialty per ship. Saved to the
 * "skill-tree" file, e.g. "armor=2", "specialty.FAST_MOVE=3".
 *
 * An unlock touches two files, the shards and the tree (GOG-186). The
 * shards are paid together with a note of the unlock in one save of the
 * shards file; then the node is saved and the note dropped. If the game
 * stops in between, the note is still there on the next start: the unlock
 * is finished, or, if it can't be, the shards are given back.
 *
 * @author GoG - Progression (GOG-70)
 */
public final class SkillTreeProgress {

	/** Result of trying to unlock a node. */
	public enum Unlock {
		/** Unlocked and paid. */
		OK,
		/** Already owned. */
		ALREADY_OWNED,
		/** The node above is not owned yet. */
		LOCKED,
		/** Not enough shards. */
		NOT_ENOUGH_SHARDS,
		/** Could not be saved; nothing changed. */
		SAVE_FAILED
	}

	/** Save file name. */
	private static final String FILE_NAME = "skill-tree";
	/**
	 * Wallet mark of an unlock that is paid but maybe not saved yet
	 * (GOG-186). Value: save key, owned count after it, cost; e.g.
	 * "armor;2;10,0,0,0,0".
	 */
	static final String PENDING_MARK = "skill-unlock";
	/**
	 * Tests only: runs after the shards are paid and before the node is
	 * saved, to stop the unlock there. Null in the game.
	 */
	static Runnable afterPaymentForTests;
	/** Game logger. */
	private static final Logger LOGGER =
			Logger.getLogger(SkillTreeProgress.class.getName());
	/** Shared instance. */
	private static SkillTreeProgress instance;

	public static synchronized void clearProfileCache() {
		instance = null;
	}

	/** Owned Armor nodes (shared). */
	private int armor;
	/** Owned Salvage nodes (shared). */
	private int salvage;
	/** Owned Specialty nodes per ship. */
	private final Map<ShipType, Integer> specialty =
			new EnumMap<ShipType, Integer>(ShipType.class);
	/** Where progress is saved. */
	private final File file;
	/** Durable retry record when a failed unlock could not be refunded. */
	private final File refundFile;
	/** Wallet that pays for nodes. */
	private final ShardWallet wallet;

	private SkillTreeProgress(final File file, final ShardWallet wallet) {
		this.file = file;
		this.refundFile = file.toPath().resolveSibling(FILE_NAME + ".refund").toFile();
		this.wallet = wallet;
		Properties saved = SaveFile.read(file);
		this.armor = Math.min(SkillBranch.ARMOR.size(),
				SaveFile.count(saved, "armor"));
		this.salvage = Math.min(SkillBranch.SALVAGE.size(),
				SaveFile.count(saved, "salvage"));
		for (ShipType ship : ShipType.values())
			this.specialty.put(ship, Math.min(SkillBranch.SPECIALTY.size(),
					SaveFile.count(saved, "specialty." + ship.name())));
		recoverPendingUnlock();
	}

	/** @return The player's progress, saved next to the game. */
	public static synchronized SkillTreeProgress getInstance() {
		if (instance == null)
			instance = new SkillTreeProgress(SaveFile.locate(FILE_NAME),
					ShardWallet.getInstance());
		return instance;
	}

	/**
	 * Progress saved to a given file and paid from a given wallet, for
	 * tests.
	 *
	 * @param file
	 *            Save file.
	 * @param wallet
	 *            Wallet to pay from.
	 * @return New progress reading and writing that file.
	 */
	public static SkillTreeProgress forFile(final File file,
			final ShardWallet wallet) {
		return new SkillTreeProgress(file, wallet);
	}

	/**
	 * @param ship
	 *            Ship (only matters for Specialty).
	 * @param branch
	 *            Branch.
	 * @return How many nodes of the branch are owned.
	 */
	public int owned(final ShipType ship, final SkillBranch branch) {
		switch (branch) {
			case ARMOR:
				return this.armor;
			case SALVAGE:
				return this.salvage;
			default:
				return this.specialty.get(ship);
		}
	}

	/**
	 * @param ship
	 *            Ship whose page is shown.
	 * @param node
	 *            Node.
	 * @return OWNED, AVAILABLE (next to buy) or LOCKED.
	 */
	public NodeState state(final ShipType ship, final SkillNode node) {
		int owned = owned(ship, node.getBranch());
		return node.getIndex() < owned ? NodeState.OWNED
				: node.getIndex() == owned ? NodeState.AVAILABLE
				: NodeState.LOCKED;
	}

	/**
	 * @param ship
	 *            Ship.
	 * @param nodeId
	 *            Node id, e.g. {@link SkillTreeCatalog#QUICK_REPAIR}.
	 * @return True if the ship has that node (shared nodes count for every
	 *         ship).
	 */
	public boolean has(final ShipType ship, final String nodeId) {
		for (SkillBranch branch : SkillBranch.values()) {
			List<SkillNode> nodes = SkillTreeCatalog.nodes(ship, branch);
			for (int i = 0; i < owned(ship, branch); i++)
				if (nodes.get(i).getId().equals(nodeId))
					return true;
		}
		return false;
	}

	/**
	 * @param ship
	 *            Ship.
	 * @return Owned nodes of all three branches on that ship's page.
	 */
	public int ownedCount(final ShipType ship) {
		int count = 0;
		for (SkillBranch branch : SkillBranch.values())
			count += owned(ship, branch);
		return count;
	}

	/**
	 * @return True while a failed unlock still needs its shard refund saved.
	 */
	public boolean hasPendingRefund() {
		return this.refundFile.exists();
	}

	/**
	 * Buys a node: it must be the next one in its branch, and the wallet
	 * must have every shard it costs. Pays and saves, all or nothing; if
	 * the game stops halfway, the next start finishes or undoes it.
	 *
	 * @param ship
	 *            Ship whose page is shown.
	 * @param node
	 *            Node to unlock.
	 * @return What happened.
	 */
	public Unlock unlock(final ShipType ship, final SkillNode node) {
		if (!recoverPendingUnlock())
			return Unlock.SAVE_FAILED;
		NodeState state = state(ship, node);
		if (state == NodeState.OWNED)
			return Unlock.ALREADY_OWNED;
		if (state == NodeState.LOCKED)
			return Unlock.LOCKED;
		int[] cost = node.getCostArray();
		if (!this.wallet.canAfford(cost))
			return Unlock.NOT_ENOUGH_SHARDS;
		int target = node.getIndex() + 1;
		int[] paid = new int[cost.length];
		for (int i = 0; i < cost.length; i++)
			paid[i] = -cost[i];
		// 1. Pay and note the unlock, in one save of the shards file.
		if (!this.wallet.applyWithMark(paid, PENDING_MARK,
				note(key(ship, node.getBranch()), target, cost)))
			return Unlock.SAVE_FAILED;
		if (afterPaymentForTests != null)
			afterPaymentForTests.run();
		// 2. Save the node.
		setOwned(ship, node.getBranch(), target);
		if (!save()) {
			// The node was not saved. Restore the in-memory tree immediately.
			setOwned(ship, node.getBranch(), node.getIndex());
			String pending = note(key(ship, node.getBranch()), target, cost);
			// Record the refund intent separately before trying the wallet save.
			// The wallet and tree files may both be unwritable at this point.
			if (!writeRefundIntent(pending))
				LOGGER.severe("Could not record the pending skill unlock refund.");
			if (this.wallet.applyWithMark(cost, PENDING_MARK, null)) {
				clearRefundIntent();
				return Unlock.SAVE_FAILED;
			}
			LOGGER.warning("Skill unlock failed; its shard refund will be retried.");
			return Unlock.SAVE_FAILED;
		}
		// 3. Done. If dropping the note fails, the next start sees the
		// node saved and drops it then.
		this.wallet.applyWithMark(new int[cost.length], PENDING_MARK, null);
		return Unlock.OK;
	}

	/**
	 * Retries a refund recorded after both the skill-tree save and the first
	 * wallet refund save failed (GOG-185). This record takes precedence over
	 * the normal GOG-186 completion note: a failed unlock must be refunded,
	 * never completed on a later start.
	 */
	private boolean recoverPendingRefund() {
		if (!this.refundFile.exists())
			return true;
		Properties saved = SaveFile.read(this.refundFile);
		String pending = saved.getProperty("pending");
		if (pending == null || pending.trim().isEmpty()) {
			LOGGER.warning("Unreadable skill unlock refund record; retry will be kept.");
			return false;
		}
		String walletNote = this.wallet.getMark(PENDING_MARK);
		// The refund may already have been saved even if removing this
		// sidecar failed. Do not pay it twice.
		if (walletNote == null) {
			clearRefundIntent();
			return !this.refundFile.exists();
		}
		if (!pending.equals(walletNote)) {
			LOGGER.warning("Skill unlock refund does not match the wallet note; retry deferred.");
			return false;
		}
		try {
			int[] cost = costFromNote(pending);
			if (!this.wallet.applyWithMark(cost, PENDING_MARK, null)) {
				LOGGER.warning("Couldn't save skill unlock refund; it will be retried.");
				return false;
			}
			clearRefundIntent();
			return !this.refundFile.exists();
		} catch (RuntimeException e) {
			LOGGER.warning("Unreadable skill unlock refund record; retry deferred.");
			return false;
		}
	}

	/** Saves the exact wallet note as a durable refund instruction. */
	private boolean writeRefundIntent(final String pending) {
		Properties values = new Properties();
		values.setProperty("pending", pending);
		return SaveFile.write(this.refundFile, values,
				"Retry a failed skill unlock refund (GOG-185)");
	}

	/** Removes the refund instruction after the wallet confirms the refund. */
	private void clearRefundIntent() {
		try {
			Files.deleteIfExists(this.refundFile.toPath());
		} catch (IOException e) {
			LOGGER.warning("Could not remove completed skill unlock refund record.");
		}
	}

	/** Reads the cost stored in a pending wallet note. */
	private static int[] costFromNote(final String pending) {
		String[] parts = pending.split(";", -1);
		if (parts.length != 3 || parts[0].trim().isEmpty()
				|| Integer.parseInt(parts[1].trim()) <= 0)
			throw new IllegalArgumentException(pending);
		String[] amounts = parts[2].split(",", -1);
		int[] cost = new int[ShardType.values().length];
		if (amounts.length != cost.length)
			throw new IllegalArgumentException(pending);
		for (int i = 0; i < cost.length; i++) {
			cost[i] = Integer.parseInt(amounts[i].trim());
			if (cost[i] < 0)
				throw new IllegalArgumentException(pending);
		}
		return cost;
	}

	/**
	 * Finishes or undoes an unlock that was paid but maybe not saved, e.g.
	 * the game stopped in between (GOG-186). The node is saved if the tree
	 * is one node short of it; otherwise its shards are given back. A note
	 * that can't be read is dropped.
	 *
	 * @return True if no unlock is left waiting.
	 */
	private boolean recoverPendingUnlock() {
		if (!recoverPendingRefund())
			return false;
		String pending = this.wallet.getMark(PENDING_MARK);
		if (pending == null)
			return true;
		int[] none = new int[ShardType.values().length];
		String[] parts = pending.split(";");
		int target;
		int[] cost = new int[none.length];
		try {
			target = Integer.parseInt(parts[1].trim());
			String[] amounts = parts[2].split(",");
			if (parts.length != 3 || amounts.length != cost.length)
				throw new IllegalArgumentException(pending);
			for (int i = 0; i < cost.length; i++) {
				cost[i] = Integer.parseInt(amounts[i].trim());
				if (cost[i] < 0)
					throw new IllegalArgumentException(pending);
			}
		} catch (RuntimeException e) {
			LOGGER.warning("Unreadable skill unlock note dropped: " + pending);
			return this.wallet.applyWithMark(none, PENDING_MARK, null);
		}
		String key = parts[0].trim();
		int owned = ownedByKey(key);
		if (owned >= target && target > 0) {
			// The node was saved; only the note was left.
			this.wallet.applyWithMark(none, PENDING_MARK, null);
			return true;
		}
		if (owned >= 0 && owned == target - 1 && target <= size(key)) {
			setOwnedByKey(key, target);
			if (!save()) {
				// Still paid and noted: keep the node, try again later.
				LOGGER.warning("Couldn't save a paid skill unlock yet.");
				return false;
			}
			this.wallet.applyWithMark(none, PENDING_MARK, null);
			return true;
		}
		// Can't be finished: give the shards back and drop the note.
		LOGGER.warning("Skill unlock couldn't be finished, shards given back.");
		return this.wallet.applyWithMark(cost, PENDING_MARK, null);
	}

	/** @return Note of an unlock, see {@link #PENDING_MARK}. */
	static String note(final String key, final int target, final int[] cost) {
		StringBuilder text = new StringBuilder(key).append(';')
				.append(target).append(';');
		for (int i = 0; i < cost.length; i++)
			text.append(i == 0 ? "" : ",").append(cost[i]);
		return text.toString();
	}

	/** @return Save key of a branch, e.g. "armor", "specialty.FAST_MOVE". */
	static String key(final ShipType ship, final SkillBranch branch) {
		switch (branch) {
			case ARMOR:
				return "armor";
			case SALVAGE:
				return "salvage";
			default:
				return "specialty." + ship.name();
		}
	}

	/** @return Owned nodes for a save key, or -1 if it is unknown. */
	private int ownedByKey(final String key) {
		ShipType ship = shipOf(key);
		SkillBranch branch = branchOf(key);
		return branch == null || (branch == SkillBranch.SPECIALTY
				&& ship == null) ? -1 : owned(ship, branch);
	}

	private void setOwnedByKey(final String key, final int count) {
		setOwned(shipOf(key), branchOf(key), count);
	}

	/** @return Nodes in the branch of a save key, 0 if unknown. */
	private static int size(final String key) {
		SkillBranch branch = branchOf(key);
		return branch == null ? 0 : branch.size();
	}

	private static SkillBranch branchOf(final String key) {
		if ("armor".equals(key))
			return SkillBranch.ARMOR;
		if ("salvage".equals(key))
			return SkillBranch.SALVAGE;
		return key.startsWith("specialty.") ? SkillBranch.SPECIALTY : null;
	}

	private static ShipType shipOf(final String key) {
		if (!key.startsWith("specialty."))
			return null;
		try {
			return ShipType.valueOf(key.substring("specialty.".length()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private void setOwned(final ShipType ship, final SkillBranch branch,
			final int count) {
		switch (branch) {
			case ARMOR:
				this.armor = count;
				break;
			case SALVAGE:
				this.salvage = count;
				break;
			default:
				this.specialty.put(ship, count);
				break;
		}
	}

	private boolean save() {
		Properties values = new Properties();
		values.setProperty(key(null, SkillBranch.ARMOR),
				Integer.toString(this.armor));
		values.setProperty(key(null, SkillBranch.SALVAGE),
				Integer.toString(this.salvage));
		for (ShipType ship : ShipType.values())
			values.setProperty(key(ship, SkillBranch.SPECIALTY),
					Integer.toString(this.specialty.get(ship)));
		return SaveFile.write(this.file, values,
				"Unlocked skill tree nodes (GOG-88)");
	}
}
