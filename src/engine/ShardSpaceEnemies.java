package engine;

import java.awt.Color;

import entity.EnemyShip;
import entity.EnemyShipFormation;
import entity.EnemyType;

/**
 * The small Shard Space enemies (GOG-49 hook, enemies by Ammar, GOG-108).
 *
 * GameScreen calls {@link #createFormation} on each wave of a Shard Space
 * run. The wave keeps its story level's size, speed and fire rate, but its
 * rows are crystal enemies in the mode's rarity colour: Shardlings at the
 * front, Prisms in the middle, and from Epic up a top row of Geodes that
 * split into 2 Shardlets when they die. Each tier above Common adds
 * {@link #EXTRA_TWO_HIT_PER_TIER} two-hit enemies.
 */
public final class ShardSpaceEnemies {

	/** Extra two-hit enemies per tier above Common. */
	public static final int EXTRA_TWO_HIT_PER_TIER = 2;

	/** Not used. Static class. */
	private ShardSpaceEnemies() {
	}

	/**
	 * @param settings
	 *            Settings of the wave (size, speed, fire rate).
	 * @param mode
	 *            Mode being played, 0 = Common to 4 = Mythic.
	 * @return The wave's formation. GameScreen attaches it, as with the
	 *         story formations.
	 */
	public static EnemyShipFormation createFormation(
			final GameSettings settings, final ShardSpace.Mode mode) {
		EnemyShipFormation formation =
				new EnemyShipFormation(settingsFor(settings, mode));
		Color tint = mode.getRarity().getColor();
		for (EnemyShip ship : formation)
			ship.setBaseColor(tint);
		return formation;
	}

	/**
	 * @param settings
	 *            Settings of the wave's story level (not changed).
	 * @param mode
	 *            Mode being played.
	 * @return New settings: same size, speed, fire rate and tactics, shard
	 *         rows and the extra two-hit enemies (at least one enemy stays
	 *         ordinary).
	 */
	public static GameSettings settingsFor(final GameSettings settings,
			final ShardSpace.Mode mode) {
		int width = settings.getFormationWidth();
		int height = settings.getFormationHeight();
		int twoHit = Math.max(0, Math.min(settings.getTwoHitEnemyCount()
				+ EXTRA_TWO_HIT_PER_TIER * mode.ordinal(), width * height - 1));
		return new GameSettings(width, height, settings.getBaseSpeed(),
				settings.getShootingFrecuency(), settings.isDiagonalMovement(),
				twoHit).withFormationTactics(settings.getFormationTactics())
				.withRowTypes(rowTypes(height, mode));
	}

	/**
	 * @param rows
	 *            Rows in the formation.
	 * @param mode
	 *            Mode being played.
	 * @return Type of each row, top first: Prisms in the top half,
	 *         Shardlings below; from Epic up the top row is Geodes.
	 */
	public static EnemyType[] rowTypes(final int rows,
			final ShardSpace.Mode mode) {
		EnemyType[] types = new EnemyType[rows];
		for (int row = 0; row < rows; row++)
			types[row] = row < (rows + 1) / 2 ? EnemyType.PRISM
					: EnemyType.SHARDLING;
		if (rows > 0 && mode.ordinal() >= ShardSpace.Mode.EPIC.ordinal())
			types[0] = EnemyType.GEODE;
		return types;
	}
}
