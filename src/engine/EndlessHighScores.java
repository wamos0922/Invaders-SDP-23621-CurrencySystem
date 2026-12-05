package engine;

import java.io.IOException;
import java.util.List;

/**
 * Endless high scores (GOG-158). They are saved per profile, so the
 * profile's name is the player's name: no 3-letter name to type at game
 * over. The best score is shown on the run summary next to the best wave.
 */
public final class EndlessHighScores {

	/** Name used when no profile is active (tests, legacy launches). */
	public static final String FALLBACK_NAME = "PLAYER";

	private EndlessHighScores() {
	}

	/**
	 * @return Name to save a high score under: the active profile's name.
	 */
	public static String playerName() {
		StorySaveManager.Slot profile = ProfileSession.getActive();
		if (profile == null || profile.name == null
				|| profile.name.trim().isEmpty())
			return FALLBACK_NAME;
		return profile.name.trim();
	}

	/**
	 * @return Best endless score saved for this profile, or 0.
	 */
	public static int best() {
		try {
			return best(Core.getFileManager().loadHighScores());
		} catch (IOException e) {
			Core.getLogger().warning("Couldn't load high scores.");
			return 0;
		}
	}

	/**
	 * @param scores
	 *            Saved high scores.
	 * @return The highest of them, or 0 if there are none.
	 */
	static int best(final List<Score> scores) {
		int best = 0;
		if (scores != null)
			for (Score score : scores)
				best = Math.max(best, score.getScore());
		return best;
	}
}
