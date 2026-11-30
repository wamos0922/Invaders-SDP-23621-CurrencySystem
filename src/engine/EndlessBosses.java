package engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import entity.AICommander;
import entity.AIWarship;
import entity.Boss;
import entity.RingDreadnought;
import entity.TempestQueen;

/**
 * Boss enemy system for endless mode (GOG-125): every 10th wave is one of
 * the four story bosses, nerfed so endless can still be grinded.
 *
 * The bosses come from a shuffled deck: waves 10, 20, 30 and 40 use all
 * four in a random order, then the deck is shuffled again for waves 50 to
 * 80, and so on. A new deck never starts with the boss that ended the one
 * before, so the same boss never comes twice in a row.
 *
 * Each pass through the deck is a cycle. The first cycle uses the nerfed
 * numbers; every later cycle gives each boss {@link #HP_PER_CYCLE} more
 * health, up to its story health. Each boss's nerf is in its own
 * {@code makeEndless(cycle)}.
 */
public final class EndlessBosses {

	/** The story bosses, in story order. */
	public enum Kind {
		/** Act 1, level 10. */
		AI_WARSHIP,
		/** Act 2, level 20. */
		TEMPEST_QUEEN,
		/** Act 3, level 30. */
		RING_DREADNOUGHT,
		/** Act 4, level 40. */
		AI_COMMANDER
	}

	/** A boss every this many waves. */
	public static final int BOSS_EVERY = 10;
	/** Extra health per cycle after the first. */
	public static final int HP_PER_CYCLE = 2;
	/** Tester switch that forces the boss, see {@link #forcedBoss()}. */
	public static final String FORCE_BOSS_SWITCH = "endless.boss";

	/** Bosses in the order they come this run; grows a deck at a time. */
	private static final List<Kind> ORDER = new ArrayList<Kind>();
	/** Shuffles the decks. */
	private static Random random = new Random();

	/** Not used. Static class. */
	private EndlessBosses() {
	}

	/** Starts a new run: the next boss waves use a fresh deck. */
	public static void newRun() {
		newRun(new Random());
	}

	/**
	 * Starts a new run with a given random source, so tests can repeat it.
	 *
	 * @param source
	 *            Shuffles the decks.
	 */
	public static void newRun(final Random source) {
		ORDER.clear();
		random = source;
	}

	/**
	 * @param wave
	 *            Wave number, starting at 1.
	 * @return True if the wave is a boss wave (10, 20, 30...).
	 */
	public static boolean isBossWave(final int wave) {
		return wave > 0 && wave % BOSS_EVERY == 0;
	}

	/**
	 * @param wave
	 *            A boss wave.
	 * @return Which pass through the deck it is: 1 for waves 10-40, 2 for
	 *         waves 50-80, and so on.
	 */
	public static int cycle(final int wave) {
		return (wave / BOSS_EVERY - 1) / Kind.values().length + 1;
	}

	/**
	 * @param wave
	 *            A boss wave.
	 * @return The boss of that wave. Asking again for the same wave in the
	 *         same run gives the same boss.
	 */
	public static Kind bossFor(final int wave) {
		Kind forced = forcedBoss();
		if (forced != null)
			return forced;
		int index = wave / BOSS_EVERY - 1;
		while (ORDER.size() <= index)
			addDeck();
		return ORDER.get(index);
	}

	/**
	 * Tester switch: {@code -Dendless.boss=AI_COMMANDER} (or AI_WARSHIP,
	 * TEMPEST_QUEEN, RING_DREADNOUGHT) makes every endless boss wave that
	 * boss. Not set, or a wrong name: the normal shuffled deck.
	 *
	 * @return The forced boss, or null.
	 */
	static Kind forcedBoss() {
		String name = System.getProperty(FORCE_BOSS_SWITCH);
		if (name == null)
			return null;
		try {
			return Kind.valueOf(name.trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** Adds one shuffled deck of all bosses, never starting with a repeat. */
	private static void addDeck() {
		List<Kind> deck = new ArrayList<Kind>(Arrays.asList(Kind.values()));
		Collections.shuffle(deck, random);
		if (!ORDER.isEmpty() && deck.get(0) == ORDER.get(ORDER.size() - 1))
			Collections.swap(deck, 0, 1 + random.nextInt(deck.size() - 1));
		ORDER.addAll(deck);
	}

	/**
	 * @param nerfedHp
	 *            The boss's health in the first cycle.
	 * @param storyHp
	 *            The boss's story health, the most it can get.
	 * @param cycle
	 *            Pass through the deck, starting at 1.
	 * @return The boss's health in that cycle.
	 */
	public static int hp(final int nerfedHp, final int storyHp,
			final int cycle) {
		return Math.min(storyHp,
				nerfedHp + HP_PER_CYCLE * (Math.max(1, cycle) - 1));
	}

	/**
	 * Makes the nerfed boss of a boss wave, placed like in story mode.
	 *
	 * @param wave
	 *            A boss wave.
	 * @param screenWidth
	 *            Screen width, to centre the boss.
	 * @return The boss.
	 */
	public static Boss create(final int wave, final int screenWidth) {
		int cycle = cycle(wave);
		switch (bossFor(wave)) {
		case AI_WARSHIP:
			AIWarship warship = new AIWarship(screenWidth / 2 - 24, 100);
			warship.makeEndless(cycle);
			return warship;
		case TEMPEST_QUEEN:
			TempestQueen queen = new TempestQueen(screenWidth / 2 - 24, 100);
			queen.makeEndless(cycle);
			return queen;
		case RING_DREADNOUGHT:
			RingDreadnought dreadnought =
					new RingDreadnought(screenWidth / 2 - 24, 100);
			dreadnought.makeEndless(cycle);
			return dreadnought;
		default:
			AICommander commander = new AICommander(
					screenWidth / 2 - AICommander.WIDTH / 2,
					AICommander.SPAWN_Y);
			commander.makeEndless(cycle);
			return commander;
		}
	}
}
