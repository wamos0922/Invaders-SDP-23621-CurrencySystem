package engine;

/**
 * The highest endless wave the player has reached (GOG-142). Saved in the
 * active profile's save folder, so every profile has its own record.
 */
public final class EndlessBestWave {

	/** Not used. Static class. */
	private EndlessBestWave() {
	}

	/** @return The best wave reached so far, 0 if none yet. */
	public static int get() {
		return FileManager.getInstance().loadEndlessBestWave();
	}

	/**
	 * Saves a wave as the new best if it beats the current record.
	 *
	 * @param waveReached
	 *            Wave the finished run reached.
	 * @return True if it is a new best and was saved.
	 */
	public static boolean record(final int waveReached) {
		if (waveReached <= get())
			return false;
		return FileManager.getInstance().saveEndlessBestWave(waveReached);
	}
}
