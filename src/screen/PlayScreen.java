package screen;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import engine.ChallengeRewards;
import engine.Cooldown;
import engine.Core;
import engine.ProfileSession;
import engine.Score;
import engine.ShardSpace;
import engine.StaminaManager;
import engine.StorySaveManager;
import engine.soundEngine.SoundManager;

/**
 * Play tab: one menu entry for every game mode. Each mode is a card with
 * a short description, a live status line (checkpoint, best score, claimed
 * rewards, plays left) and a tag saying whether it uses stamina.
 *
 * Keys or mouse: pointing at a card selects it, clicking opens it.
 *
 * Returns the code of the chosen mode ({@link StoryOptionsPanel#CODE},
 * {@link #ENDLESS}, {@link ChallengeMenuScreen#CODE} or
 * {@link #SHARD_SPACE}), or 1 for the title screen.
 */
public class PlayScreen extends Screen {

	/** Code that opens this screen from the title menu. */
	public static final int CODE = 17;
	/** Return code: start an Endless run (the title menu's old code). */
	public static final int ENDLESS = 8;
	/** Return code: open the Shard Space menu. */
	public static final int SHARD_SPACE = 18;

	/** Milliseconds between two moves while a key is held. */
	private static final int MOVE_DELAY = 200;
	/** Left and right margin of the cards. */
	private static final int CARD_MARGIN = 28;
	/** Height of one card. */
	private static final int CARD_HEIGHT = 74;
	/** Gap between two cards. */
	private static final int CARD_GAP = 10;
	/** Top of the first card. */
	private static final int CARDS_TOP = 106;
	/** Grey for descriptions. */
	private static final Color MUTED = new Color(184, 190, 199);
	/** Card background. */
	private static final Color CARD_FILL = new Color(10, 12, 20, 230);
	/** Selected card background. */
	private static final Color SELECTED_FILL = new Color(6, 30, 12, 235);
	/** Border of a card that is not selected. */
	private static final Color CARD_BORDER = new Color(43, 51, 64);
	/** Tag colour for modes that use stamina. */
	private static final Color STAMINA_TAG = new Color(255, 179, 71);
	/** Tag colour for free modes. */
	private static final Color FREE_TAG = new Color(49, 216, 255);
	/** Tag colour for Shard Space. */
	private static final Color SHARD_TAG = new Color(217, 140, 255);

	/** The four modes, in menu order. */
	enum Mode {
		/** Story mode, through its options panel. */
		STORY("STORY", "4 acts, 40 levels. Stop the invasion.",
				"USES STAMINA", StoryOptionsPanel.CODE),
		/** Endless waves. */
		ENDLESS("ENDLESS", "Waves never stop. Survive as long as you can.",
				"USES STAMINA", PlayScreen.ENDLESS),
		/** Daily and weekly challenges. */
		CHALLENGES("CHALLENGES", "A new daily run, and a weekly one.", "FREE",
				ChallengeMenuScreen.CODE),
		/** Shard Space. */
		SHARD_SPACE("SHARD SPACE", "Farm shards: 3 waves and a boss.",
				"5 PLAYS / DAY", PlayScreen.SHARD_SPACE);

		/** Name on the card. */
		private final String title;
		/** One line on the card. */
		private final String description;
		/** Small tag on the right. */
		private final String tag;
		/** Screen code this mode opens. */
		private final int code;

		Mode(final String title, final String description, final String tag,
				final int code) {
			this.title = title;
			this.description = description;
			this.tag = tag;
			this.code = code;
		}

		/** @return Screen code this mode opens. */
		int getCode() {
			return this.code;
		}
	}

	/** Card the cursor was on last time, so returning keeps it. */
	private static Mode lastSelected = Mode.STORY;

	/** Card under the cursor. */
	private Mode selected;
	/** Limits how fast the cursor moves while a key is held. */
	private final Cooldown moveCooldown;
	/** Status line of each card, worked out once when the screen opens. */
	private final String[] status = new String[Mode.values().length];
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
	 */
	public PlayScreen(final int width, final int height, final int fps) {
		super(width, height, fps);
		this.returnCode = 1;
		this.selected = lastSelected;
		this.moveCooldown = Core.getCooldown(MOVE_DELAY);
		this.moveCooldown.reset();
		this.mouse = new KeyPresses(this.inputManager);

		StorySaveManager.Slot slot = ProfileSession.getActive();
		this.status[Mode.STORY.ordinal()] = slot == null ? "NO PROFILE"
				: storyStatus(slot.started, slot.completed, slot.level);
		this.status[Mode.ENDLESS.ordinal()] = bestScoreStatus(loadScores());
		LocalDate today = LocalDate.now();
		ChallengeRewards rewards = ChallengeRewards.getInstance();
		this.status[Mode.CHALLENGES.ordinal()] = challengeStatus(
				rewards.isDailyClaimed(today), rewards.isWeeklyClaimed(today));
		ShardSpace space = ShardSpace.getInstance();
		int open = 0;
		for (ShardSpace.Mode mode : ShardSpace.Mode.values())
			if (space.isUnlocked(mode))
				open++;
		this.status[Mode.SHARD_SPACE.ordinal()] = shardStatus(
				space.playsLeft(today), open);
	}

	/**
	 * @param started
	 *            True once a story was started.
	 * @param completed
	 *            True once all 40 levels are cleared.
	 * @param level
	 *            Saved checkpoint level.
	 * @return Story card status, e.g. "CONTINUE: LEVEL 14".
	 */
	static String storyStatus(final boolean started, final boolean completed,
			final int level) {
		if (!started)
			return "NO STORY STARTED";
		if (completed)
			return "STORY COMPLETE";
		return "CONTINUE: LEVEL " + level;
	}

	/**
	 * @param scores
	 *            High scores, best first (may be empty).
	 * @return Endless card status, e.g. "BEST SCORE: 4250".
	 */
	static String bestScoreStatus(final List<Score> scores) {
		if (scores == null || scores.isEmpty())
			return "NO HIGH SCORE YET";
		int best = 0;
		for (Score score : scores)
			best = Math.max(best, score.getScore());
		return "BEST SCORE: " + best;
	}

	/**
	 * @param dailyClaimed
	 *            True if today's daily reward was paid.
	 * @param weeklyClaimed
	 *            True if this week's weekly reward was paid.
	 * @return Challenges card status.
	 */
	static String challengeStatus(final boolean dailyClaimed,
			final boolean weeklyClaimed) {
		return (dailyClaimed ? "DAILY CLAIMED" : "DAILY READY") + " - "
				+ (weeklyClaimed ? "WEEKLY CLAIMED" : "WEEKLY READY");
	}

	/**
	 * @param playsLeft
	 *            Shard Space plays left today.
	 * @param modesOpen
	 *            Shard Space modes unlocked.
	 * @return Shard Space card status.
	 */
	static String shardStatus(final int playsLeft, final int modesOpen) {
		return "PLAYS " + playsLeft + "/" + ShardSpace.PLAYS_PER_DAY + " - "
				+ modesOpen + "/" + ShardSpace.Mode.values().length
				+ " MODES OPEN";
	}

	/**
	 * @param width
	 *            Screen width.
	 * @return Area of each card on screen, in {@link Mode} order.
	 */
	static Rectangle[] cardAreas(final int width) {
		Rectangle[] areas = new Rectangle[Mode.values().length];
		for (int i = 0; i < areas.length; i++)
			areas[i] = new Rectangle(CARD_MARGIN,
					CARDS_TOP + i * (CARD_HEIGHT + CARD_GAP),
					width - 2 * CARD_MARGIN, CARD_HEIGHT);
		return areas;
	}

	/** @return Saved high scores, or none if they can't be read. */
	private List<Score> loadScores() {
		try {
			return Core.getFileManager().loadHighScores();
		} catch (IOException e) {
			this.logger.warning("Couldn't load high scores: " + e);
			return null;
		}
	}

	/**
	 * Starts the action.
	 *
	 * @return Code of the chosen mode, or 1 for the title screen.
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
		if (handleMouse())
			return;

		if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
			this.returnCode = 1;
			this.isRunning = false;
			return;
		}
		if (this.moveCooldown.checkFinished()) {
			int move = inputManager.isKeyDown(KeyEvent.VK_UP)
					|| inputManager.isKeyDown(KeyEvent.VK_W) ? -1
					: inputManager.isKeyDown(KeyEvent.VK_DOWN)
							|| inputManager.isKeyDown(KeyEvent.VK_S) ? 1 : 0;
			if (move != 0) {
				Mode[] modes = Mode.values();
				this.selected = modes[Math.floorMod(
						this.selected.ordinal() + move, modes.length)];
				this.warning = null;
				this.moveCooldown.reset();
			}
		}
		if (inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| inputManager.isKeyDown(KeyEvent.VK_ENTER))
			choose();
	}

	/**
	 * Pointing at a card selects it; clicking a card opens it.
	 *
	 * @return True if a click opened a mode.
	 */
	private boolean handleMouse() {
		this.mouse.startFrame();
		int hit = KeyPresses.indexAt(cardAreas(this.width),
				this.mouse.mouseX(), this.mouse.mouseY());
		boolean clicked = this.mouse.clicked();
		if (hit >= 0 && (this.mouse.moved() || clicked)
				&& this.selected != Mode.values()[hit]) {
			this.selected = Mode.values()[hit];
			this.warning = null;
		}
		this.mouse.endFrame();
		if (hit < 0 || !clicked)
			return false;
		choose();
		return !this.isRunning;
	}

	/** Opens the selected mode, if it can start. */
	private void choose() {
		// Story opens its options even without stamina; Core checks there.
		if (this.selected == Mode.ENDLESS
				&& !StaminaManager.getInstance().canStartRun()) {
			this.warning = "NO STAMINA - REFILL ON THE TITLE SCREEN";
			return;
		}
		// The menu music stops when a story or endless game starts.
		if (this.selected == Mode.STORY || this.selected == Mode.ENDLESS)
			SoundManager.getInstance().stopBgm();
		lastSelected = this.selected;
		this.returnCode = this.selected.getCode();
		this.isRunning = false;
	}

	/** Draws the title and the four cards. */
	private void draw() {
		this.drawManager.initDrawing(this);
		MenuBackground.drawStars(this.drawManager, this);
		this.drawManager.drawScreenTitle(this, "Play");
		this.drawManager.drawCenteredRegularString(this, "PICK A MODE", 88,
				MUTED);

		int width = this.width - 2 * CARD_MARGIN;
		for (Mode mode : Mode.values()) {
			int top = cardAreas(this.width)[mode.ordinal()].y;
			boolean on = mode == this.selected;
			this.drawManager.fillBox(CARD_MARGIN, top, width, CARD_HEIGHT,
					on ? SELECTED_FILL : CARD_FILL);
			this.drawManager.drawBox(CARD_MARGIN, top, width - 1,
					CARD_HEIGHT - 1, on ? Color.GREEN : CARD_BORDER);
			this.drawManager.drawRegularString(on ? "> " + mode.title + " <"
					: mode.title, CARD_MARGIN + 12, top + 22,
					on ? Color.GREEN : Color.WHITE);
			Color tagColor = mode == Mode.SHARD_SPACE ? SHARD_TAG
					: mode.tag.equals("FREE") ? FREE_TAG : STAMINA_TAG;
			int tagWidth = this.drawManager.getSmallStringWidth(mode.tag);
			int tagX = CARD_MARGIN + width - 12 - tagWidth;
			this.drawManager.drawBox(tagX - 4, top + 10, tagWidth + 8, 16,
					tagColor);
			this.drawManager.drawSmallString(mode.tag, tagX, top + 22,
					tagColor);
			this.drawManager.drawSmallString(mode.description,
					CARD_MARGIN + 12, top + 44, MUTED);
			this.drawManager.drawSmallString(this.status[mode.ordinal()],
					CARD_MARGIN + 12, top + 62, Color.GREEN);
		}
		if (this.warning != null)
			this.drawManager.drawCenteredRegularString(this, this.warning,
					CARDS_TOP + 4 * (CARD_HEIGHT + CARD_GAP) + 10, Color.RED);

		this.drawManager.drawKeyHints(this,
				"w/s or mouse, space or click, esc back");
		this.drawManager.completeDrawing(this);
	}
}
