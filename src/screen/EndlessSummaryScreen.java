package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;

import engine.Core;
import engine.DiamondManager;
import engine.EndlessRunSummary;

/**
 * Shown when an endless run ends (GOG-141): how far the player got and the
 * diamonds the run banked. Space or Enter continues to the score screen.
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
	/**
	 * True once Space and Enter are released since the screen opened, so
	 * the Space held for shooting cannot skip it by accident.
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
	 */
	public EndlessSummaryScreen(final int width, final int height,
			final int fps, final EndlessRunSummary summary) {
		super(width, height, fps);
		this.summary = summary;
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

	/** Updates the screen and closes it on Space or Enter. */
	protected final void update() {
		super.update();
		draw();

		boolean confirm = inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| inputManager.isKeyDown(KeyEvent.VK_ENTER);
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

		int y = this.height / 5 + 2 * LINE;
		y = stat("Waves cleared", this.summary.getWavesCleared(), y);
		y = stat("Bosses beaten", this.summary.getBossesBeaten(), y);
		y = stat("Enemies destroyed", this.summary.getKills(), y);
		y = stat("Score", this.summary.getScore(), y);

		y += LINE;
		this.drawManager.drawDiamondBalance(this,
				this.summary.getDiamondsBanked(), y);
		this.drawManager.drawCenteredRegularString(this, "diamonds banked",
				y + LINE, Color.WHITE);
		this.drawManager.drawCenteredRegularString(this, "You have "
				+ DiamondManager.getInstance().getDiamonds() + " diamonds",
				y + 2 * LINE, MUTED);

		this.drawManager.drawKeyHints(this, "space continue");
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
