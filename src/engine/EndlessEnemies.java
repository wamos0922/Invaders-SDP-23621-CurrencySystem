package engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import entity.EnemyType;

/**
 * Standard enemy system for endless mode (GOG-124): every row of an
 * endless wave is a random story enemy, from any act.
 *
 * Enemies are sorted into three tiers. Each row first picks a tier, with
 * odds that move towards the harder tiers as the waves go up, then picks
 * an enemy from that tier. No enemy appears in two rows of the same wave.
 *
 * <pre>
 * Wave     Easy        Medium      Hard
 * 1-3      100%        -           -
 * 4-9      75% down    25% up      -
 * 10-19    45% down    40%         15% up
 * 20+      20%         40%         40%
 * </pre>
 *
 * Boss helpers (Repair Drone) and the Mite row filler are never picked:
 * the filler is placed by the formation itself, between Mites.
 */
public final class EndlessEnemies {

	/** No ability: they only shoot. */
	static final List<EnemyType> EASY = Collections.unmodifiableList(
			Arrays.asList(
					EnemyType.OVERSEER, EnemyType.HUNTER_JET,
					EnemyType.WARDEN_BOT, EnemyType.CRAWLER,
					EnemyType.SENTRY_DRONE,
					EnemyType.STORM_KING, EnemyType.CLOUD_RAY,
					EnemyType.RING_COMMANDER, EnemyType.MOONLET_POD,
					EnemyType.STAR_EATER, EnemyType.NEBULA_WRAITH));
	/** An ability that is annoying but fair. */
	static final List<EnemyType> MEDIUM = Collections.unmodifiableList(
			Arrays.asList(
					EnemyType.JELLY, EnemyType.BEETLE,
					EnemyType.HEX_SENTINEL, EnemyType.ORBIT_FIGHTER,
					EnemyType.MITE));
	/** An ability that can punish the player hard. */
	static final List<EnemyType> HARD = Collections.unmodifiableList(
			Arrays.asList(
					EnemyType.POLAR, EnemyType.HALO_LANCER,
					EnemyType.COMET, EnemyType.STINGER));

	/** First wave that can have medium enemies. */
	static final int MEDIUM_FROM_WAVE = 4;
	/** First wave that can have hard enemies. */
	static final int HARD_FROM_WAVE = 10;
	/** Medium odds on its first wave. */
	private static final double MEDIUM_START = 0.25;
	/** Hard odds on its first wave. */
	private static final double HARD_START = 0.15;
	/** How much the medium and hard odds go up each wave. */
	private static final double STEP = 0.025;
	/** Highest odds for medium, and for hard. */
	static final double MAX_ODDS = 0.40;

	/** Not used. Static class. */
	private EndlessEnemies() {
	}

	/**
	 * @param wave
	 *            Wave number, starting at 1.
	 * @return Odds (0 to 1) that a row is a medium enemy.
	 */
	static double mediumOdds(final int wave) {
		if (wave < MEDIUM_FROM_WAVE)
			return 0;
		return Math.min(MAX_ODDS,
				MEDIUM_START + (wave - MEDIUM_FROM_WAVE) * STEP);
	}

	/**
	 * @param wave
	 *            Wave number, starting at 1.
	 * @return Odds (0 to 1) that a row is a hard enemy.
	 */
	static double hardOdds(final int wave) {
		if (wave < HARD_FROM_WAVE)
			return 0;
		return Math.min(MAX_ODDS,
				HARD_START + (wave - HARD_FROM_WAVE) * STEP);
	}

	/**
	 * Picks the enemy type of every row of a wave.
	 *
	 * @param wave
	 *            Wave number, starting at 1.
	 * @param rows
	 *            Rows in the formation.
	 * @param random
	 *            Random source.
	 * @return One type per row, top to bottom, all different.
	 */
	public static EnemyType[] rowsFor(final int wave, final int rows,
			final Random random) {
		EnemyType[] types = new EnemyType[rows];
		List<EnemyType> used = new ArrayList<EnemyType>();
		double hard = hardOdds(wave);
		double medium = mediumOdds(wave);
		for (int row = 0; row < rows; row++) {
			double roll = random.nextDouble();
			List<EnemyType> tier = roll < hard ? HARD
					: roll < hard + medium ? MEDIUM : EASY;
			List<EnemyType> choices = unused(tier, used);
			// A tier can run out (5 hard rows, only 4 hard enemies): then
			// any unused enemy from the tiers already unlocked.
			if (choices.isEmpty()) {
				List<EnemyType> unlocked = new ArrayList<EnemyType>(EASY);
				if (medium > 0)
					unlocked.addAll(MEDIUM);
				if (hard > 0)
					unlocked.addAll(HARD);
				choices = unused(unlocked, used);
			}
			types[row] = choices.get(random.nextInt(choices.size()));
			used.add(types[row]);
		}
		return types;
	}

	/** @return The types of a tier that are not used yet. */
	private static List<EnemyType> unused(final List<EnemyType> tier,
			final List<EnemyType> used) {
		List<EnemyType> left = new ArrayList<EnemyType>(tier);
		left.removeAll(used);
		return left;
	}
}
