package entity;

import engine.DailyChallenge;

/**
 * Challenge boss nerf (GOG-47): the daily and weekly challenges throw story
 * bosses at players who may not have reached them in story mode, so they
 * are weaker there. One place for the numbers; each boss reads them in its
 * constructor.
 *
 * <ul>
 * <li>Health x 0.5 (rounded up), phase 2 at half of that.</li>
 * <li>Time between attacks x 2 (half as many shots).</li>
 * <li>Bullet speed x 0.75 (rounded, at least 1).</li>
 * <li>Tempest Queen shield: up half as long, down twice as long.</li>
 * <li>AI Warship: 2 Repair Drones instead of 4.</li>
 * </ul>
 *
 * Active while a challenge runs. Shard Space also marks a challenge as
 * running, but it has its own boss, which doesn't read this.
 */
public final class BossNerf {

	/** Health is multiplied by this. */
	public static final double HP_FACTOR = 0.5;
	/** Time between attacks is multiplied by this. */
	public static final int ATTACK_TIME_FACTOR = 2;
	/** Bullet speed is multiplied by this. */
	public static final double BULLET_SPEED_FACTOR = 0.75;
	/**
	 * Tempest Queen: her gas shield stays up (she can't be hurt) for this
	 * fraction of the story time...
	 */
	public static final double SHIELD_UP_FACTOR = 0.5;
	/** ...and down (she can be hit) this many times as long. */
	public static final int SHIELD_DOWN_FACTOR = 2;
	/** AI Warship: Repair Drones it calls in phase 2 (story 4). */
	public static final int WARSHIP_DRONES = 2;

	/** Not used. Static class. */
	private BossNerf() {
	}

	/** @return True while a daily or weekly challenge is being played. */
	public static boolean active() {
		return DailyChallenge.isRunning();
	}

	/**
	 * @param storyHp
	 *            Story health.
	 * @return Nerfed health, e.g. 15 to 8.
	 */
	public static int hp(final int storyHp) {
		return Math.max(1, (int) Math.ceil(storyHp * HP_FACTOR));
	}

	/**
	 * @param storyMillis
	 *            Story time between two attacks.
	 * @return Nerfed time between two attacks.
	 */
	public static int attackMillis(final int storyMillis) {
		return storyMillis * ATTACK_TIME_FACTOR;
	}

	/**
	 * @param storyMillis
	 *            Story time the Tempest Queen's shield stays up.
	 * @return Nerfed time, e.g. 4 s to 2 s.
	 */
	public static int shieldUpMillis(final int storyMillis) {
		return (int) Math.round(storyMillis * SHIELD_UP_FACTOR);
	}

	/**
	 * @param storyMillis
	 *            Story time the Tempest Queen's shield stays down.
	 * @return Nerfed time, e.g. 2 s to 4 s.
	 */
	public static int shieldDownMillis(final int storyMillis) {
		return storyMillis * SHIELD_DOWN_FACTOR;
	}

	/**
	 * @param storySpeed
	 *            Story bullet speed, in pixels per frame.
	 * @return Nerfed bullet speed, e.g. 5 to 4.
	 */
	public static int bulletSpeed(final int storySpeed) {
		return Math.max(1, (int) Math.round(storySpeed * BULLET_SPEED_FACTOR));
	}
}
