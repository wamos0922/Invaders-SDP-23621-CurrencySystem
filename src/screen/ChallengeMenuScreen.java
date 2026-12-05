package screen;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import engine.ChallengeRewards;
import engine.Cooldown;
import engine.Core;
import engine.DailyChallenge;
import engine.WeeklyChallenge;
import skilltree.ShardType;

/**
 * Challenges menu (GOG-102, GOG-44): pick the daily or the weekly
 * challenge. Shows the stages of the highlighted challenge and the time
 * until they change. Shard Space has its own card in the Play tab.
 *
 * Returns {@link #PLAY_DAILY} or {@link #PLAY_WEEKLY} to start a run, or
 * {@link PlayScreen#CODE} to go back.
 */
public class ChallengeMenuScreen extends Screen {

	/** Code that opens this screen from the title menu. */
	public static final int CODE = 12;
	/** Return code: start the daily challenge. */
	public static final int PLAY_DAILY = 13;
	/** Return code: start the weekly challenge. */
	public static final int PLAY_WEEKLY = 14;

	/** Milliseconds between two menu moves while a key is held. */
	private static final int MOVE_DELAY = 200;
	/** Grey for entries that are not available yet. */
	private static final Color DISABLED = new Color(110, 110, 110);
	/** Grey for secondary text. */
	private static final Color MUTED = new Color(170, 170, 170);
	/** Space between two option rows. */
	static final int ROW_SPACING = 30;
	/** Width of the clickable area of an option row. */
	static final int ROW_WIDTH = 240;

	/** Menu entries. */
	private enum Option {
		/** Play today's daily challenge. */
		DAILY("Daily challenge", true),
		/** Play this week's weekly challenge (GOG-44). */
		WEEKLY("Weekly challenge", true),
		/** Back to the Play tab. */
		BACK("Back", true);

		/** Text shown in the menu. */
		private final String label;
		/** False if it cannot be picked yet. */
		private final boolean enabled;

		Option(final String label, final boolean enabled) {
			this.label = label;
			this.enabled = enabled;
		}
	}

	/** Entry under the cursor. */
	private Option selected;
	/** Limits how fast the cursor moves while a key is held. */
	private final Cooldown moveCooldown;
	/** Today's daily stages. */
	private final List<DailyChallenge.Stage> dailyStages;
	/** This week's weekly stages. */
	private final List<DailyChallenge.Stage> weeklyStages;
	/** Challenge whose details are shown: the last one highlighted. */
	private Option shown;
	/** Mouse clicks and movement, one at a time. */
	private final KeyPresses mouse;

	/**
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second.
	 */
	public ChallengeMenuScreen(final int width, final int height,
			final int fps) {
		super(width, height, fps);
		this.returnCode = PlayScreen.CODE;
		this.selected = Option.DAILY;
		this.moveCooldown = Core.getCooldown(MOVE_DELAY);
		this.moveCooldown.reset();
		this.dailyStages = DailyChallenge.stagesForToday();
		this.weeklyStages = WeeklyChallenge.stagesForThisWeek();
		this.shown = Option.DAILY;
		this.mouse = new KeyPresses(this.inputManager);
	}

	/**
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @return Clickable area of each option row (daily, weekly, back).
	 */
	static Rectangle[] optionAreas(final int width, final int height) {
		Rectangle[] areas = new Rectangle[Option.values().length];
		for (int i = 0; i < areas.length; i++)
			areas[i] = new Rectangle(width / 2 - ROW_WIDTH / 2,
					height / 5 + i * ROW_SPACING - 20, ROW_WIDTH, 28);
		return areas;
	}

	/**
	 * Starts the action.
	 *
	 * @return {@link #PLAY_DAILY}, {@link #PLAY_WEEKLY}, or
	 *         {@link PlayScreen#CODE} to go back.
	 */
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/** Moves the cursor and handles Space and Escape. */
	protected final void update() {
		super.update();
		draw();
		if (!this.inputDelay.checkFinished())
			return;
		// Pointing at an option selects it; clicking it opens it.
		this.mouse.startFrame();
		int hit = KeyPresses.indexAt(optionAreas(this.width, this.height),
				this.mouse.mouseX(), this.mouse.mouseY());
		boolean clicked = this.mouse.clicked() && hit >= 0;
		if (hit >= 0 && (this.mouse.moved() || clicked))
			select(Option.values()[hit]);
		this.mouse.endFrame();
		if (clicked) {
			choose();
			return;
		}

		if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
			this.returnCode = PlayScreen.CODE;
			this.isRunning = false;
			return;
		}
		if (this.moveCooldown.checkFinished()) {
			if (inputManager.isKeyDown(KeyEvent.VK_UP)
					|| inputManager.isKeyDown(KeyEvent.VK_W)) {
				move(-1);
				this.moveCooldown.reset();
			} else if (inputManager.isKeyDown(KeyEvent.VK_DOWN)
					|| inputManager.isKeyDown(KeyEvent.VK_S)) {
				move(1);
				this.moveCooldown.reset();
			}
		}
		if (inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| inputManager.isKeyDown(KeyEvent.VK_ENTER))
			choose();
	}

	/** Opens the selected option. */
	private void choose() {
		if (this.selected == Option.DAILY)
			this.returnCode = PLAY_DAILY;
		else if (this.selected == Option.WEEKLY)
			this.returnCode = PLAY_WEEKLY;
		else
			this.returnCode = PlayScreen.CODE;
		this.isRunning = false;
	}

	/**
	 * Moves the cursor, wrapping around at the ends.
	 *
	 * @param direction
	 *            -1 for up, 1 for down.
	 */
	private void move(final int direction) {
		Option[] options = Option.values();
		select(options[Math.floorMod(this.selected.ordinal() + direction,
				options.length)]);
	}

	/** Puts the cursor on an option; Back keeps the last challenge shown. */
	private void select(final Option option) {
		this.selected = option;
		if (this.selected != Option.BACK)
			this.shown = this.selected;
	}

	/** Draws the menu and today's challenge. */
	private void draw() {
		this.drawManager.initDrawing(this);
		MenuBackground.drawStars(this.drawManager, this);
		this.drawManager.drawScreenTitle(this, "Challenges");

		// Starts higher than before, so the weekly reward fits (GOG-46).
		int y = this.height / 5;
		for (Option option : Option.values()) {
			boolean isSelected = option == this.selected;
			Color color = !option.enabled ? DISABLED
					: isSelected ? Color.GREEN : Color.WHITE;
			String text = isSelected ? "> " + option.label + " <"
					: option.label;
			this.drawManager.drawCenteredRegularString(this, text, y, color);
			y += ROW_SPACING;
		}

		boolean weekly = this.shown == Option.WEEKLY;
		List<DailyChallenge.Stage> stages = weekly ? this.weeklyStages
				: this.dailyStages;
		y += 20;
		this.drawManager.drawCenteredRegularString(this,
				weekly ? "This week's weekly" : "Today's daily", y,
				Color.GREEN);
		// Tighter rows so the weekly's six stages leave room for the
		// countdown above the key hints (GOG-156).
		for (int i = 0; i < stages.size(); i++) {
			y += 19;
			this.drawManager.drawCenteredRegularString(this,
					stages.get(i).describe(), y, Color.WHITE);
		}
		y = drawReward(weekly, y + 22);
		y += 22;
		LocalDateTime now = LocalDateTime.now();
		this.drawManager.drawCenteredRegularString(this, weekly
				? "New weekly in " + DailyChallenge.formatCountdown(
						WeeklyChallenge.timeUntilReset(now))
				: "New daily in " + DailyChallenge.formatCountdown(
						DailyChallenge.timeUntilReset(now)), y, MUTED);

		this.drawManager.drawKeyHints(this,
				"w/s or mouse, space or click, esc back");
		this.drawManager.completeDrawing(this);
	}

	/**
	 * Draws what clearing the challenge pays (GOG-46) as shard boxes,
	 * greyed out once this day's or week's reward was paid.
	 *
	 * @param weekly
	 *            True for the weekly challenge.
	 * @param top
	 *            First line's y.
	 * @return y under the boxes.
	 */
	private int drawReward(final boolean weekly, final int top) {
		ChallengeRewards rewards = ChallengeRewards.getInstance();
		LocalDate today = LocalDate.now();
		boolean claimed = weekly ? rewards.isWeeklyClaimed(today)
				: rewards.isDailyClaimed(today);
		this.drawManager.drawCenteredRegularString(this, claimed
				? (weekly ? "Reward claimed this week" : "Reward claimed today")
				: (weekly ? "Clear reward, once a week" : "Clear reward, once a day"),
				top, claimed ? MUTED : Color.WHITE);
		List<RewardBoxes.Box> boxes = RewardBoxes.of(weekly
				? ChallengeRewards.WEEKLY : ChallengeRewards.DAILY);
		// The weekly's Mythic bonus is a chance, shown as a percentage.
		if (weekly)
			boxes.add(new RewardBoxes.Box(ShardType.MYTHIC, Math.round(
					ChallengeRewards.WEEKLY_MYTHIC_CHANCE * 100) + "%"));
		return RewardBoxes.draw(this.drawManager, this, boxes, top + 8, true,
				claimed);
	}
}