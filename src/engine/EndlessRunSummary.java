package engine;

import java.util.logging.Logger;

/**
 * The result of an endless run (GOG-141): how far the player got and what
 * the run paid. Agreed with Amani: endless has no checkpoint screen, and
 * every diamond earned in the run is banked when the run ends, even if the
 * player died.
 */
public final class EndlessRunSummary {

	/** Logs what the end of the run banked. */
	private static final Logger LOGGER = Logger.getLogger(
			EndlessRunSummary.class.getSimpleName());

	/** Highest wave cleared in the run (0 if none). */
	private final int lastWaveCleared;
	/** Waves cleared in the run. */
	private final int wavesCleared;
	/** Boss waves cleared in the run. */
	private final int bossesBeaten;
	/** Enemies destroyed in the run. */
	private final int kills;
	/** Final score. */
	private final int score;
	/** Diamonds the run added to the wallet, checkpoints included. */
	private final int diamondsBanked;
	/** Diamonds kept because the wallet could not be saved (GOG-179). */
	private final int diamondsWaiting;

	/**
	 * @param lastWaveCleared
	 *            Highest wave cleared.
	 * @param wavesCleared
	 *            Waves cleared.
	 * @param bossesBeaten
	 *            Boss waves cleared.
	 * @param kills
	 *            Enemies destroyed.
	 * @param score
	 *            Final score.
	 * @param diamondsBanked
	 *            Diamonds the run added to the wallet.
	 */
	public EndlessRunSummary(final int lastWaveCleared,
			final int wavesCleared, final int bossesBeaten, final int kills,
			final int score, final int diamondsBanked) {
		this(lastWaveCleared, wavesCleared, bossesBeaten, kills, score,
				diamondsBanked, 0);
	}

	/**
	 * @param lastWaveCleared
	 *            Highest wave cleared.
	 * @param wavesCleared
	 *            Waves cleared.
	 * @param bossesBeaten
	 *            Boss waves cleared.
	 * @param kills
	 *            Enemies destroyed.
	 * @param score
	 *            Final score.
	 * @param diamondsBanked
	 *            Diamonds the run added to the wallet.
	 * @param diamondsWaiting
	 *            Diamonds kept because the wallet could not be saved.
	 */
	public EndlessRunSummary(final int lastWaveCleared,
			final int wavesCleared, final int bossesBeaten, final int kills,
			final int score, final int diamondsBanked,
			final int diamondsWaiting) {
		this.diamondsWaiting = Math.max(0, diamondsWaiting);
		this.lastWaveCleared = Math.max(0, lastWaveCleared);
		this.wavesCleared = Math.max(0, wavesCleared);
		this.bossesBeaten = Math.max(0, bossesBeaten);
		this.kills = Math.max(0, kills);
		this.score = Math.max(0, score);
		this.diamondsBanked = Math.max(0, diamondsBanked);
	}

	/**
	 * Banks every pending diamond of a finished endless run, even if the
	 * player died. If the wallet could not be saved, the diamonds are kept
	 * by {@link DiamondManager#bank(int)} and banked on a later retry, so
	 * leaving the run or restarting the game doesn't lose them (GOG-179).
	 *
	 * @param state
	 *            State at the end of the run.
	 * @return The state with no pending diamonds.
	 */
	public static GameState bankPending(final GameState state) {
		int pending = state.getPendingDiamonds();
		if (pending <= 0)
			return state;
		if (DiamondManager.getInstance().bank(pending)
				== DiamondManager.BankResult.BANKED)
			LOGGER.info("Endless run ended, banked " + pending + " diamonds.");
		else
			LOGGER.warning("Endless run ended: could not save " + pending
					+ " diamonds, kept them to bank later.");
		return new GameState(state.getLevel(), state.getScore(),
				state.getLivesRemaining(), state.getBulletsShot(),
				state.getShipsDestroyed(), 0, state.getLevelsCompletedRun(),
				state.getCoinsCollected());
	}

	/**
	 * Builds the summary of a finished run.
	 *
	 * @param end
	 *            State after the run, as Core leaves it: its level is one
	 *            past the wave the player died on.
	 * @param firstWave
	 *            Wave the run started on (1 normally).
	 * @param walletAtStart
	 *            Diamond balance when the run started.
	 * @return The run's summary.
	 */
	public static EndlessRunSummary of(final GameState end,
			final int firstWave, final int walletAtStart) {
		int lastCleared = Math.max(firstWave - 1, end.getLevel() - 2);
		DiamondManager wallet = DiamondManager.getInstance();
		int banked = wallet.getDiamonds() - walletAtStart;
		return new EndlessRunSummary(lastCleared,
				end.getLevelsCompletedRun(),
				bossWavesBetween(firstWave, lastCleared),
				end.getShipsDestroyed(), end.getScore(), banked,
				wallet.getUnbanked());
	}

	/**
	 * @param firstWave
	 *            First wave played.
	 * @param lastCleared
	 *            Last wave cleared.
	 * @return How many boss waves (GOG-125) lie in that range.
	 */
	public static int bossWavesBetween(final int firstWave,
			final int lastCleared) {
		int bosses = 0;
		for (int wave = Math.max(1, firstWave); wave <= lastCleared; wave++)
			if (EndlessBosses.isBossWave(wave))
				bosses++;
		return bosses;
	}

	/** @return Highest wave cleared (0 if none). */
	public int getLastWaveCleared() {
		return this.lastWaveCleared;
	}

	/** @return Waves cleared in the run. */
	public int getWavesCleared() {
		return this.wavesCleared;
	}

	/** @return Boss waves cleared in the run. */
	public int getBossesBeaten() {
		return this.bossesBeaten;
	}

	/** @return Enemies destroyed in the run. */
	public int getKills() {
		return this.kills;
	}

	/** @return Final score. */
	public int getScore() {
		return this.score;
	}

	/** @return Diamonds the run added to the wallet. */
	public int getDiamondsBanked() {
		return this.diamondsBanked;
	}

	/**
	 * @return Diamonds still waiting for the wallet to be saved (GOG-179),
	 *         0 when everything was banked.
	 */
	public int getDiamondsWaiting() {
		return this.diamondsWaiting;
	}
}
