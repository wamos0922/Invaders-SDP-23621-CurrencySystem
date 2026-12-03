package screen;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;

import engine.Cooldown;
import engine.Core;
import engine.DailyChallenge;
import engine.ShardSpace;
import engine.ShardSpaceBackgrounds;
import engine.ShardSpace.Mode;

/**
 * Shard Space menu (GOG-49): pick one of the five rarity modes. Shows
 * which modes are open, the clears, the reward and today's plays.
 *
 * Returns {@link #PLAY} with {@link #getChosenMode()} set to start a run,
 * or {@link ChallengeMenuScreen#CODE} to go back.
 */
public class ShardSpaceScreen extends Screen {

	/** Return code: start the chosen mode. */
	public static final int PLAY = 16;

	/** Milliseconds between two menu moves while a key is held. */
	private static final int MOVE_DELAY = 200;
	/** Grey for locked modes. */
	private static final Color DISABLED = new Color(110, 110, 110);
	/** Grey for secondary text. */
	private static final Color MUTED = new Color(170, 170, 170);
	/** Space between two mode rows. */
	static final int ROW_SPACING = 28;
	/** Width of the clickable area of a row. */
	static final int ROW_WIDTH = 260;

	/** The player's Shard Space progress. */
	private final ShardSpace progress;
	/** Row under the cursor: a mode's ordinal, or the Back row after them. */
	private int selected;
	/** Mode whose background is shown (stays while Back is highlighted). */
	private Mode backgroundMode = Mode.COMMON;
	/** Limits how fast the cursor moves while a key is held. */
	private final Cooldown moveCooldown;
	/** Mode picked, or null. */
	private Mode chosen;
	/** Message after Space on a mode that can't start, or null. */
	private String warning;
	/** Mouse clicks and movement, one at a time. */
	private final KeyPresses mouse;

	/**
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second.
	 * @param progress
	 *            The player's Shard Space progress.
	 */
	public ShardSpaceScreen(final int width, final int height, final int fps,
			final ShardSpace progress) {
		super(width, height, fps);
		this.progress = progress;
		this.returnCode = ChallengeMenuScreen.CODE;
		this.moveCooldown = Core.getCooldown(MOVE_DELAY);
		this.moveCooldown.reset();
		this.mouse = new KeyPresses(this.inputManager);
		// Start on the hardest open mode.
		for (Mode mode : Mode.values())
			if (progress.isUnlocked(mode))
				this.selected = mode.ordinal();
	}

	/**
	 * Starts the action.
	 *
	 * @return {@link #PLAY}, or {@link ChallengeMenuScreen#CODE} for back.
	 */
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/** @return Mode picked, or null if the player went back. */
	public final Mode getChosenMode() {
		return this.chosen;
	}

	/** Moves the cursor and handles Space and Escape. */
	protected final void update() {
		super.update();
		draw();
		if (!this.inputDelay.checkFinished())
			return;
		// Pointing at a row selects it; clicking it plays (or goes back).
		this.mouse.startFrame();
		int hit = KeyPresses.indexAt(rowAreas(this.width, this.height),
				this.mouse.mouseX(), this.mouse.mouseY());
		boolean clicked = this.mouse.clicked() && hit >= 0;
		if (hit >= 0 && (this.mouse.moved() || clicked)
				&& hit != this.selected) {
			this.selected = hit;
			this.warning = null;
		}
		this.mouse.endFrame();
		if (clicked) {
			choose();
			return;
		}

		if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
			this.isRunning = false;
			return;
		}
		int rows = Mode.values().length + 1;
		if (this.moveCooldown.checkFinished()) {
			int move = inputManager.isKeyDown(KeyEvent.VK_UP)
					|| inputManager.isKeyDown(KeyEvent.VK_W) ? -1
					: inputManager.isKeyDown(KeyEvent.VK_DOWN)
							|| inputManager.isKeyDown(KeyEvent.VK_S) ? 1 : 0;
			if (move != 0) {
				this.selected = Math.floorMod(this.selected + move, rows);
				this.warning = null;
				this.moveCooldown.reset();
			}
		}
		if (inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| inputManager.isKeyDown(KeyEvent.VK_ENTER))
			choose();
	}

	/**
	 * Plays the selected mode, or shows why it can't start; Back leaves.
	 */
	private void choose() {
		if (this.selected == Mode.values().length) {
			this.isRunning = false;
			return;
		}
		Mode mode = Mode.values()[this.selected];
		this.warning = this.progress.startProblem(mode, LocalDate.now());
		if (this.warning == null) {
			this.chosen = mode;
			this.returnCode = PLAY;
			this.isRunning = false;
		}
	}

	/**
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @return Clickable area of each row: the modes in order, then Back.
	 */
	static Rectangle[] rowAreas(final int width, final int height) {
		Rectangle[] areas = new Rectangle[Mode.values().length + 1];
		int first = height / 5 + 36;
		for (int i = 0; i < areas.length; i++)
			areas[i] = new Rectangle(width / 2 - ROW_WIDTH / 2,
					first + i * ROW_SPACING - 20, ROW_WIDTH, 26);
		return areas;
	}

	/** Draws the modes and the details of the highlighted one. */
	private void draw() {
		this.drawManager.initDrawing(this);
		// The highlighted mode's own Shard Space background.
		if (this.selected < Mode.values().length)
			this.backgroundMode = Mode.values()[this.selected];
		MenuBackground.drawImage(this.drawManager, this,
				ShardSpaceBackgrounds.forMenu(this.backgroundMode));
		this.drawManager.drawScreenTitle(this, "Shard Space");

		LocalDate today = LocalDate.now();
		int y = this.height / 5;
		this.drawManager.drawCenteredRegularString(this, "Plays left today: "
				+ this.progress.playsLeft(today) + " / "
				+ ShardSpace.PLAYS_PER_DAY, y, Color.WHITE);
		y += 36;
		for (Mode mode : Mode.values()) {
			boolean open = this.progress.isUnlocked(mode);
			boolean isSelected = mode.ordinal() == this.selected;
			String text = open ? mode.getTitle() : mode.getTitle() + " (locked)";
			this.drawManager.drawCenteredRegularString(this,
					isSelected ? "> " + text + " <" : text, y,
					!open ? DISABLED
							: isSelected ? mode.getRarity().getColor()
									: Color.WHITE);
			y += ROW_SPACING;
		}
		boolean back = this.selected == Mode.values().length;
		this.drawManager.drawCenteredRegularString(this,
				back ? "> Back <" : "Back", y, back ? Color.GREEN : Color.WHITE);

		y += 44;
		if (!back)
			y = drawDetails(Mode.values()[this.selected], y);
		if (this.progress.playsLeft(today) <= 0) {
			this.drawManager.drawCenteredRegularString(this, "New plays in "
					+ DailyChallenge.formatCountdown(DailyChallenge
							.timeUntilReset(LocalDateTime.now())), y, MUTED);
			y += 22;
		}
		// Right under the details, so it never reaches the key hints.
		if (this.warning != null)
			this.drawManager.drawCenteredRegularString(this, this.warning, y,
					Color.RED);

		this.drawManager.drawKeyHints(this,
				"w/s or mouse, space or click, esc back");
		this.drawManager.completeDrawing(this);
	}

	/**
	 * Draws the run, reward and unlock state of a mode.
	 *
	 * @return The next free y.
	 */
	private int drawDetails(final Mode mode, final int top) {
		int y = top;
		// Shards come only from a full clear; coins drop as usual.
		this.drawManager.drawCenteredRegularString(this, "Clear "
				+ ShardSpace.WAVES + " waves + boss for:", y, Color.WHITE);
		y += 24;
		// The reward range as shard boxes, greyed out while locked.
		y = RewardBoxes.draw(this.drawManager, this, RewardBoxes.ranges(
				mode.getMinReward(), mode.getMaxReward()), y - 6, true,
				!this.progress.isUnlocked(mode)) + 18;
		Mode previous = mode.previous();
		String state = this.progress.isUnlocked(mode)
				? "Cleared " + this.progress.clears(mode) + " times"
				: "Clear " + previous.getTitle() + " "
						+ this.progress.clearsToUnlock(mode) + " more times";
		this.drawManager.drawCenteredRegularString(this, state, y, MUTED);
		return y + 30;
	}
}
