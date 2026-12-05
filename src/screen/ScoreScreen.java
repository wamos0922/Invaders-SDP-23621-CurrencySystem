
package screen;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

import engine.Core;
import engine.EndlessHighScores;
import engine.GameState;
import engine.Score;

/**
 * Displays game-over results.
 *
 * Endless Mode: high-score entry and saving enabled.
 * Story Mode: results only, no leaderboard recording.
 */
public class ScoreScreen extends Screen {

	private static final int MAX_HIGH_SCORE_NUM = 7;

	private int score;
	private int livesRemaining;
	private int bulletsShot;
	private int shipsDestroyed;

	private List<Score> highScores;
	private boolean isNewRecord;

	private final boolean highScoresEnabled;

	/** Profile name the new record is saved under (GOG-158). */
	private String name;

	/**
	 * Original constructor.
	 * Preserves high-score functionality by default.
	 */
	public ScoreScreen(
			final int width,
			final int height,
			final int fps,
			final GameState gameState) {

		this(width, height, fps, gameState, true);
	}

	/**
	 * Constructor with high-score control.
	 *
	 * @param highScoresEnabled true for Endless Mode,
	 *                          false for Story Mode.
	 */
	public ScoreScreen(
			final int width,
			final int height,
			final int fps,
			final GameState gameState,
			final boolean highScoresEnabled) {

		super(width, height, fps);

		this.highScoresEnabled = highScoresEnabled;

		this.score = gameState.getScore();
		this.livesRemaining = gameState.getLivesRemaining();
		this.bulletsShot = gameState.getBulletsShot();
		this.shipsDestroyed = gameState.getShipsDestroyed();

		Core.getAchievementManager().recordAccuracy(
				this.bulletsShot,
				this.shipsDestroyed,
				gameState.getLevelsCompletedRun()
		);

		this.isNewRecord = false;
		// Scores are saved per profile, so the profile's name is used:
		// no 3-letter name to type (GOG-158).
		this.name = EndlessHighScores.playerName();

		// Only Endless Mode loads and checks high scores.
		if (this.highScoresEnabled) {
			try {
				this.highScores =
						Core.getFileManager().loadHighScores();

				if (highScores.size() < MAX_HIGH_SCORE_NUM
						|| highScores.get(
						highScores.size() - 1
				).getScore() < this.score) {

					this.isNewRecord = true;
				}

				// Saved straight away, once (GOG-158).
				if (this.isNewRecord)
					saveScore();

			} catch (IOException e) {
				logger.warning(
						"Couldn't load high scores!"
				);
			}
		}
	}

	@Override
	public final int run() {
		super.run();
		return this.returnCode;
	}

	@Override
	protected final void update() {
		super.update();

		draw();

		if (this.inputDelay.checkFinished()) {

			if (inputManager.isKeyDown(
					KeyEvent.VK_ESCAPE)) {

				// Return to main menu.
				this.returnCode = 1;
				this.isRunning = false;

			} else if (inputManager.isKeyDown(
					KeyEvent.VK_SPACE)) {

				// Play again.
				this.returnCode = 2;
				this.isRunning = false;
			}
		}
	}

	/**
	 * Saves leaderboard scores for Endless Mode only.
	 */
	private void saveScore() {

		if (!this.highScoresEnabled
				|| this.highScores == null) {
			return;
		}

		highScores.add(
				new Score(this.name, score)
		);

		Collections.sort(highScores);

		if (highScores.size() > MAX_HIGH_SCORE_NUM) {
			highScores.remove(highScores.size() - 1);
		}

		try {
			Core.getFileManager()
					.saveHighScores(highScores);

		} catch (IOException e) {
			logger.warning(
					"Couldn't save high scores!"
			);
		}
	}

	/**
	 * Draws the game-over results.
	 */
	private void draw() {

		drawManager.initDrawing(this);

		boolean showRecord =
				this.highScoresEnabled && this.isNewRecord;

		drawManager.drawGameOver(
				this,
				this.inputDelay.checkFinished(),
				showRecord
		);

		// Prevent division by zero.
		float accuracy =
				this.bulletsShot > 0
						? (float) this.shipsDestroyed
						  / this.bulletsShot
						: 0f;

		drawManager.drawResults(
				this,
				this.score,
				this.livesRemaining,
				this.shipsDestroyed,
				accuracy,
				showRecord
		);

		if (showRecord) {
			drawManager.drawRecordSaved(this, this.name);
		}

		drawManager.completeDrawing(this);
	}
}
