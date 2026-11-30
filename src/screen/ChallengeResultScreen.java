package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.time.LocalDateTime;

import engine.Core;
import engine.DailyChallenge;
import engine.WeeklyChallenge;


/**
 * Results of a daily, weekly or Shard Space run (GOG-102, GOG-44,
 * GOG-49): cleared or failed, stages cleared, score and reward. Space or
 * Enter goes back to the challenges menu.
 */
public class ChallengeResultScreen extends Screen {

	/** Milliseconds before the screen can be closed. */
	private static final int CLOSE_DELAY = 800;
	/** Grey for secondary text. */
	private static final Color MUTED = new Color(170, 170, 170);

	/** True for the weekly challenge, false for the daily one. */
	private final boolean weekly;
	/** Name in the title, e.g. "Daily", "Weekly" or "Epic". */
	private final String mode;
	/** Last line, or null for the time until the next challenge. */
	private final String footer;
	/** True if every stage was cleared. */
	private final boolean cleared;
	/** Stages cleared. */
	private final int stagesCleared;
	/** Stages in the run. */
	private final int stageCount;
	/** Final score. */
	private final int score;
	/** Reward text, or null if the run failed. */
	private final String reward;
	/** Shards paid per rarity, shown as boxes, or null. */
	private int[] rewardShards;
	/** Picture behind the results, or null for the starfield. */
	private java.awt.image.BufferedImage background;
	/** True once Space and Enter are released since the screen opened. */
	private boolean keysReleased;

	/**
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second.
	 * @param weekly
	 *            True for the weekly challenge, false for the daily one.
	 * @param cleared
	 *            True if every stage was cleared.
	 * @param stagesCleared
	 *            Stages cleared.
	 * @param stageCount
	 *            Stages in the run.
	 * @param score
	 *            Final score.
	 * @param reward
	 *            Reward text, or null if the run failed.
	 */
	public ChallengeResultScreen(final int width, final int height,
			final int fps, final boolean weekly, final boolean cleared,
			final int stagesCleared,
			final int stageCount, final int score, final String reward) {
		this(width, height, fps, weekly, weekly ? "Weekly" : "Daily", null,
				cleared, stagesCleared, stageCount, score, reward);
	}

	/**
	 * Results of a Shard Space run (GOG-49).
	 *
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second.
	 * @param mode
	 *            Mode name for the title, e.g. "Epic" (the rarity only:
	 *            "Legendary Shard Space cleared!" is wider than the
	 *            screen).
	 * @param footer
	 *            Last line, e.g. "Plays left today: 3 / 5".
	 * @param cleared
	 *            True if every stage was cleared.
	 * @param stagesCleared
	 *            Stages cleared.
	 * @param stageCount
	 *            Stages in the run.
	 * @param score
	 *            Final score.
	 * @param reward
	 *            Reward text, or null if the run failed.
	 */
	public ChallengeResultScreen(final int width, final int height,
			final int fps, final String mode, final String footer,
			final boolean cleared, final int stagesCleared,
			final int stageCount, final int score, final String reward) {
		this(width, height, fps, false, mode, footer, cleared, stagesCleared,
				stageCount, score, reward);
	}

	private ChallengeResultScreen(final int width, final int height,
			final int fps, final boolean weekly, final String mode,
			final String footer, final boolean cleared,
			final int stagesCleared, final int stageCount, final int score,
			final String reward) {
		super(width, height, fps);
		this.weekly = weekly;
		this.mode = mode;
		this.footer = footer;
		this.cleared = cleared;
		this.stagesCleared = stagesCleared;
		this.stageCount = stageCount;
		this.score = score;
		this.reward = reward;
		this.keysReleased = false;
		this.returnCode = ChallengeMenuScreen.CODE;
		this.inputDelay = Core.getCooldown(CLOSE_DELAY);
		this.inputDelay.reset();
	}

	/**
	 * Sets the picture behind the results, e.g. the Shard Space mode's
	 * background. Without one, the menu starfield is drawn.
	 *
	 * @param image
	 *            Picture, or null for the starfield.
	 */
	public final void setBackground(final java.awt.image.BufferedImage image) {
		this.background = image;
	}

	/**
	 * Sets the shards that were paid, shown as shard boxes instead of the
	 * reward text.
	 *
	 * @param shards
	 *            Shards per rarity, or null to show the reward text.
	 */
	public final void setRewardShards(final int[] shards) {
		this.rewardShards = shards == null ? null : shards.clone();
	}

	/**
	 * Starts the action.
	 *
	 * @return Code of the challenges menu.
	 */
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/** Closes on Space or Enter. */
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

	/** Draws the results. */
	private void draw() {
		this.drawManager.initDrawing(this);
		MenuBackground.drawImage(this.drawManager, this, this.background);
		String mode = this.mode;
		this.drawManager.drawScreenTitle(this,
				mode + (this.cleared ? " cleared!" : " failed"));

		int y = this.height / 3;
		this.drawManager.drawCenteredRegularString(this, "Stages cleared: "
				+ this.stagesCleared + " / " + this.stageCount, y,
				Color.WHITE);
		y += 28;
		this.drawManager.drawCenteredRegularString(this, "Score: "
				+ this.score, y, Color.WHITE);
		y += 40;
		if (this.rewardShards != null) {
			// What was paid, as shard boxes.
			this.drawManager.drawCenteredRegularString(this, "Reward", y,
					MUTED);
			y = RewardBoxes.draw(this.drawManager, this,
					RewardBoxes.of(this.rewardShards), y + 10, false, false);
			y += 26;
		} else {
			// Nothing paid: why (failed, or already claimed).
			this.drawManager.drawCenteredRegularString(this, this.reward != null
					? this.reward : "Shards only for clearing every stage", y,
					this.reward != null ? Color.GREEN : MUTED);
			y += 40;
		}
		LocalDateTime now = LocalDateTime.now();
		this.drawManager.drawCenteredRegularString(this, this.footer != null
				? this.footer : "New "
				+ mode.toLowerCase() + " in "
				+ DailyChallenge.formatCountdown(this.weekly
						? WeeklyChallenge.timeUntilReset(now)
						: DailyChallenge.timeUntilReset(now)), y, MUTED);

		this.drawManager.drawKeyHints(this, "space continue");
		this.drawManager.completeDrawing(this);
	}
}
