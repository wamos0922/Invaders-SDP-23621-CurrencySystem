package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;

import engine.Core;
import engine.DiamondManager;
import engine.EndlessRunSummary;

/**
 * Shown when an endless run ends (GOG-141): how far the player got and the
 * diamonds the run banked, and the best wave reached (GOG-142). Space,
 * Enter or Esc continues to the score screen.
 * Opened directly by Core, so it needs no MenuItem entry.
 */
public class EndlessSummaryScreen extends Screen {

	/** Milliseconds before the screen can be closed. */
	private static final int CLOSE_DELAY = 800;
	/** Colour of the labels. */
	private static final Color MUTED = new Color(170, 170, 170);
	/** Space between stat lines. */
	private static final int LINE = 26;

	/** The finished run. */
	private final EndlessRunSummary summary;
	/** Best wave reached in any run, this one included. */
	private final int bestWave;
	/** True if this run set a new best wave. */
	private final boolean newBest;
	/** Best endless score of this profile, this run included (GOG-158). */
	private final int bestScore;
	/** True if this run set a new best score (GOG-158). */
	private final boolean newBestScore;
	/** Achievements unlocked as the run ended (GOG-143). */
	private final java.util.List<engine.Achievement> unlocked;
	/**
	 * True once Space, Enter and Esc are released since the screen opened,
	 * so the Space held for shooting (or the Esc used to quit the run)
	 * cannot skip it by accident.
	 */
	private boolean keysReleased;

	/**
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second.
	 * @param summary
	 *            The finished run.
	 * @param bestWave
	 *            Best wave reached in any run, this one included.
	 * @param newBest
	 *            True if this run set a new best wave.
	 * @param bestScore
	 *            Best endless score, this run included (GOG-158).
	 * @param newBestScore
	 *            True if this run set a new best score.
	 */
	public EndlessSummaryScreen(final int width, final int height,
			final int fps, final EndlessRunSummary summary,
			final int bestWave, final boolean newBest, final int bestScore,
			final boolean newBestScore) {
		super(width, height, fps);
		this.summary = summary;
		this.bestWave = bestWave;
		this.newBest = newBest;
		this.bestScore = bestScore;
		this.newBestScore = newBestScore;
		// GOG-143: achievements unlocked as the run ended (Endless Veteran).
		this.unlocked = Core.getAchievementManager().takeRunEndedUnlocks();
		this.keysReleased = false;
		this.inputDelay = Core.getCooldown(CLOSE_DELAY);
		this.inputDelay.reset();
	}

	/**
	 * Starts the action.
	 *
	 * @return Next screen code (unused: Core opens this screen directly).
	 */
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/** Updates the screen and closes it on Space, Enter or Esc. */
	protected final void update() {
		super.update();
		draw();

		boolean confirm = inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| inputManager.isKeyDown(KeyEvent.VK_ENTER)
				|| inputManager.isKeyDown(KeyEvent.VK_ESCAPE);
		if (!this.keysReleased) {
			this.keysReleased = !confirm;
			return;
		}
		if (this.inputDelay.checkFinished() && confirm)
			this.isRunning = false;
	}

	/** Draws the run's stats and the diamonds it banked. */
	private void draw() {
		this.drawManager.initDrawing(this);

		this.drawManager.drawScreenTitle(this, "Run over");
		this.drawManager.drawCenteredRegularString(this, "Reached wave "
				+ (this.summary.getLastWaveCleared() + 1), this.height / 5,
				Color.GREEN);
		if (this.newBest)
			this.drawManager.drawCenteredRegularString(this, "New best!",
					this.height / 5 + LINE, Color.YELLOW);
		else
			this.drawManager.drawCenteredRegularString(this, "Best: wave "
					+ this.bestWave, this.height / 5 + LINE, MUTED);

		int y = this.height / 5 + 3 * LINE;
		y = stat("Waves cleared", this.summary.getWavesCleared(), y);
		y = stat("Bosses beaten", this.summary.getBossesBeaten(), y);
		y = stat("Enemies destroyed", this.summary.getKills(), y);
		y = stat("Score", this.summary.getScore(), y);
		// Best score next to the best wave (GOG-158).
		if (this.newBestScore)
			this.drawManager.drawCenteredRegularString(this,
					"New best score!", y, Color.YELLOW);
		else
			this.drawManager.drawCenteredRegularString(this,
					"Best score: " + this.bestScore, y, MUTED);
		y += LINE;

		y += LINE;
		this.drawManager.drawDiamondBalance(this,
				this.summary.getDiamondsBanked(), y);
		this.drawManager.drawCenteredRegularString(this, "diamonds banked",
				y + LINE, Color.WHITE);
		this.drawManager.drawCenteredRegularString(this, "You have "
				+ DiamondManager.getInstance().getDiamonds() + " diamonds",
				y + 2 * LINE, MUTED);
		// GOG-179: the wallet couldn't be saved; say they're kept.
		if (this.summary.getDiamondsWaiting() > 0)
			this.drawManager.drawCenteredRegularString(this,
					this.summary.getDiamondsWaiting()
							+ " diamonds not saved yet - will retry",
					y + 3 * LINE, Color.RED);
		for (int i = 0; i < this.unlocked.size(); i++) {
			this.drawManager.drawCenteredRegularString(this,
					"Achievement unlocked: " + this.unlocked.get(i).getName(),
					y + (4 + 2 * i) * LINE, Color.YELLOW);
			// GOG-159: what it paid.
			this.drawManager.drawCenteredRegularString(this,
					engine.AchievementRewards.describe(
							this.unlocked.get(i).getId()),
					y + (5 + 2 * i) * LINE, Color.WHITE);
		}

		this.drawManager.drawKeyHints(this, "space / esc continue");
		this.drawManager.completeDrawing(this);
	}

	/**
	 * Draws one "label: value" line.
	 *
	 * @param label
	 *            What the number is.
	 * @param value
	 *            The number.
	 * @param y
	 *            Baseline of the line.
	 * @return Baseline of the next line.
	 */
	private int stat(final String label, final int value, final int y) {
		this.drawManager.drawCenteredRegularString(this, label + ": " + value,
				y, Color.WHITE);
		return y + LINE;
	}
}
