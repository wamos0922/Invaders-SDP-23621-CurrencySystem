package engine;

import entity.Boss;
import entity.ShardSpaceBoss;

/**
 * The Shard Space boss (GOG-49 hook, boss by Ammar, GOG-107): the Shard
 * Guardian, one crystal ship that is stronger in each rarity mode.
 *
 * GameScreen calls {@link #create} on the boss stage of a Shard Space run.
 * If it returned null, the story boss of the mode's act would be used.
 */
public final class ShardSpaceBosses {

	/** Not used. Static class. */
	private ShardSpaceBosses() {
	}

	/**
	 * @param mode
	 *            Mode being played; use mode.ordinal() (0 = Common, 4 =
	 *            Mythic) to scale health, bullets and speed.
	 * @param screenWidth
	 *            Screen width, to center the boss.
	 * @return The Shard Guardian for this mode.
	 */
	public static Boss create(final ShardSpace.Mode mode,
			final int screenWidth) {
		return new ShardSpaceBoss(mode,
				screenWidth / 2 - ShardSpaceBoss.WIDTH / 2, 100);
	}
}
