package screen;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import engine.Achievement;
import engine.AchievementManager;
import engine.Cooldown;
import engine.Core;
import engine.DrawManager;

/**
 * Implements the achievements screen, split into pages.
 * Page 1 shows normal achievements, page 2 shows tier achievements.
 */
public class AchievementsScreen extends Screen {
	/**
	 * Colour of the row the player has selected.
	 */
	private static final Color SELECTED = Color.GREEN;
	/**
	 * Colour of rows that are not selected.
	 */
	private static final Color UNSELECTED = Color.WHITE;
	/**
	 * Colour of secondary text and locked items.
	 */
	private static final Color MUTED = Color.GRAY;
	/**
	 * Colour of an unlocked achievement's icon.
	 */
	private static final Color UNLOCKED = Color.YELLOW;
	/**
	 * Colour of a locked achievement's icon.
	 */
	private static final Color LOCKED = Color.DARK_GRAY;
	/**
	 * Vertical position of the page label.
	 */
	private static final int PAGE_LABEL_Y = 95;
	/**
	 * Vertical position of the first row.
	 */
	private static final int FIRST_ROW_Y = 110;
	/**
	 * Vertical distance between rows.
	 */
	private static final int ROW_SPACING = 52;
	/**
	 * Horizontal position of the trophy icon.
	 */
	private static final int TROPHY_X = 30;
	/**
	 * Horizontal position of the name and description.
	 */
	private static final int TEXT_X = 70;
	/**
	 * Horizontal position of the status area.
	 */
	private static final int STATUS_X = 320;
	/**
	 * Time between selection moves, in milliseconds.
	 */
	private static final int SELECTION_INTERVAL = 200;
	/**
	 * Name of each page, in page order.
	 */
	private static final String[] PAGE_NAMES = {"Normal", "Tier", "Story", "Endless"};
	/** Trophy hall picture behind the list (UI redesign). */
	private static final String BACKGROUND = "trophy_hall.png";
	/** Darkness over the trophy hall: light, so the trophies show. */
	private static final int BACKGROUND_DIM = 70;
	/** Card behind each achievement row. */
	private static final Color CARD_FILL = new Color(12, 9, 20, 215);
	/** Card border of a locked achievement. */
	private static final Color CARD_BORDER = new Color(42, 36, 64);
	/** Progress bar background. */
	private static final Color BAR_EMPTY = new Color(27, 21, 48);
	/** Card left and right margin. */
	private static final int CARD_MARGIN = 16;

	/**
	 * Scroll function
	 */
	private int scrollOffset;
	/**
	 * Achievements on each page, in page order.
	 */
	private List<List<Achievement>> pages;
	/**
	 * Index of the page currently shown.
	 */
	private int currentPage;
	/**
	 * Enemies defeated across all games.
	 */
	private int totalKills;
	/**
	 * Index of the selected row on the current page.
	 */
	private int selected;
	/**
	 * Stops the selection moving on every frame.
	 */
	private Cooldown selectionCooldown;
	/** Mouse clicks and movement, one at a time. */
	private final KeyPresses mouse;
	/** Width of the clickable page switcher ("< Normal 1/4 >"). */
	static final int PAGE_SWITCH_WIDTH = 220;
	/** Baseline of the "more below" line, which scrolls down on click. */
	static final int MORE_BELOW_Y = 430;

	/**
	 * Constructor, establishes the properties of the screen.
	 *
	 * @param width  Screen width.
	 * @param height Screen height.
	 * @param fps    Frames per second.
	 */
	public AchievementsScreen(final int width, final int height,
							  final int fps) {
		super(width, height, fps);
		// Return to the main menu when this screen closes.
		this.returnCode = 1;
		AchievementManager manager = Core.getAchievementManager();
		this.pages = new ArrayList<List<Achievement>>();
		this.pages.add(manager.getNormalAchievements());
		this.pages.add(manager.getTierAchievements());
		this.pages.add(manager.getStoryAchievements()); // GOG-148
		this.pages.add(manager.getEndlessAchievements()); // GOG-143
		this.totalKills = manager.getTotalEnemiesKilled();
		this.currentPage = 0;
		this.selected = 0;
		this.scrollOffset = 0;
		this.selectionCooldown = Core.getCooldown(SELECTION_INTERVAL);
		this.selectionCooldown.reset();
		this.mouse = new KeyPresses(this.inputManager);
	}

	/**
	 * @param width
	 *            Screen width.
	 * @param rows
	 *            Rows shown on the page.
	 * @return Area of each shown achievement card, top to bottom.
	 */
	static Rectangle[] rowAreas(final int width, final int rows) {
		Rectangle[] areas = new Rectangle[rows];
		for (int i = 0; i < rows; i++)
			areas[i] = new Rectangle(CARD_MARGIN, FIRST_ROW_Y + i * ROW_SPACING
					- 6, width - 2 * CARD_MARGIN, ROW_SPACING - 6);
		return areas;
	}

	/**
	 * @param width
	 *            Screen width.
	 * @param x
	 *            Mouse x.
	 * @param y
	 *            Mouse y.
	 * @return -1 on the left half of the page switcher (previous page), 1
	 *         on its right half (next page), 0 elsewhere.
	 */
	static int pageStepAt(final int width, final int x, final int y) {
		Rectangle area = new Rectangle(width / 2 - PAGE_SWITCH_WIDTH / 2,
				PAGE_LABEL_Y - 14, PAGE_SWITCH_WIDTH, 18);
		if (!area.contains(x, y))
			return 0;
		return x < width / 2 ? -1 : 1;
	}

	/** Text of the line that says more cards are below. */
	static final String MORE_BELOW = "------  MORE ACHIEVEMENT BELOW  ------";

	/**
	 * @param width
	 *            Screen width.
	 * @param textWidth
	 *            Width of the "more below" text on screen.
	 * @param x
	 *            Mouse x.
	 * @param y
	 *            Mouse y.
	 * @return True if the point is on the "more below" text (not just at
	 *         its height somewhere on the screen).
	 */
	static boolean moreBelowAt(final int width, final int textWidth,
			final int x, final int y) {
		return new Rectangle(width / 2 - textWidth / 2, MORE_BELOW_Y - 16,
				textWidth, 20).contains(x, y);
	}

	/**
	 * Pointing at a card selects it; clicking the page switcher changes
	 * page; clicking "more below" scrolls down one card.
	 */
	private void handleMouse() {
		this.mouse.startFrame();
		int x = this.mouse.mouseX();
		int y = this.mouse.mouseY();
		int hit = KeyPresses.indexAt(rowAreas(this.width, getRowCount()), x,
				y);
		if (hit >= 0 && (this.mouse.moved() || this.mouse.clicked()))
			this.selected = this.scrollOffset + hit;
		if (this.mouse.clicked()) {
			int step = pageStepAt(this.width, x, y);
			int page = this.currentPage + step;
			if (step != 0 && page >= 0 && page < this.pages.size()) {
				this.currentPage = page;
				this.selected = 0;
				this.scrollOffset = 0;
			} else if (moreBelowAt(this.width,
					this.drawManager.getRegularStringWidth(MORE_BELOW), x, y)
					&& this.scrollOffset + getRowCount()
							< this.pages.get(this.currentPage).size()) {
				this.scrollOffset++;
				this.selected = Math.max(this.selected, this.scrollOffset);
			}
		}
		this.mouse.endFrame();
	}

	/**
	 * Starts the screen.
	 *
	 * @return Next screen code.
	 */
	@Override
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/**
	 * Draws the screen and checks for keyboard input.
	 */
	@Override
	protected final void update() {
		super.update();
		draw();
		if (this.inputDelay.checkFinished())
			handleMouse();
		if (this.inputDelay.checkFinished()
				&& this.selectionCooldown.checkFinished()) {
			if (this.inputManager.isKeyDown(KeyEvent.VK_UP)
					|| this.inputManager.isKeyDown(KeyEvent.VK_W)) {
				if (this.selected > 0) {
					this.selected--;
					this.selectionCooldown.reset();
				}
			}
			if (this.inputManager.isKeyDown(KeyEvent.VK_DOWN)
					|| this.inputManager.isKeyDown(KeyEvent.VK_S)) {
				if (this.selected
						< this.pages.get(this.currentPage).size() - 1) {
					this.selected++;
					this.selectionCooldown.reset();
				}
			}
			if (this.inputManager.isKeyDown(KeyEvent.VK_LEFT)
					|| this.inputManager.isKeyDown(KeyEvent.VK_A)) {
				if (this.currentPage > 0) {
					this.currentPage--;
					this.selected = 0;
					this.scrollOffset = 0;
					this.selectionCooldown.reset();
				}
			}
			if (this.inputManager.isKeyDown(KeyEvent.VK_RIGHT)
					|| this.inputManager.isKeyDown(KeyEvent.VK_D)) {
				if (this.currentPage < this.pages.size() - 1) {
					this.currentPage++;
					this.selected = 0;
					this.scrollOffset = 0;
					this.selectionCooldown.reset();
				}
			}
			int visibleRows = AchievementManager.ACHIEVEMENTS_PER_PAGE;

			if (this.selected < this.scrollOffset) {
				this.scrollOffset = this.selected;
			} else if (this.selected >= this.scrollOffset + visibleRows) {
				this.scrollOffset = this.selected - visibleRows + 1;
			}
		}
		if (this.inputManager.isKeyDown(KeyEvent.VK_ESCAPE)
				&& this.inputDelay.checkFinished()) {
			this.isRunning = false;
		}
	}

	/**
	 * @return Number of rows shown on the current page, at most
	 * {@link AchievementManager#ACHIEVEMENTS_PER_PAGE}.
	 */
	private int getRowCount() {
		int remaining = this.pages.get(this.currentPage).size()
				- this.scrollOffset;

		return Math.min(
				remaining,
				AchievementManager.ACHIEVEMENTS_PER_PAGE);
	}

	/**
	 * Draws the title, the page label, the current page's rows, and the
	 * key hints.
	 */
	private void draw() {
		this.drawManager.initDrawing(this);
		MenuBackground.drawImage(this.drawManager, this,
				MenuBackground.art(BACKGROUND), BACKGROUND_DIM);
		this.drawManager.drawScreenTitle(
				this, MenuItem.ACHIEVEMENTS.getTitle());
		drawProgress();

		String pageLabel = "< " + PAGE_NAMES[this.currentPage] + "  "
				+ (this.currentPage + 1) + "/" + this.pages.size() + " >";
		this.drawManager.drawMenuRow(this, pageLabel, PAGE_LABEL_Y, false);

		List<Achievement> page = this.pages.get(this.currentPage);
		if (page.isEmpty()) {
			this.drawManager.drawRegularString("No achievements yet.",
					TEXT_X, FIRST_ROW_Y + 24, MUTED);
		} else {
			for (int i = 0; i < getRowCount(); i++) {
				int achievementIndex = this.scrollOffset + i;

				drawAchievement(
						page.get(achievementIndex),
						FIRST_ROW_Y + i * ROW_SPACING,
						achievementIndex == this.selected);
			}

		}
		if (this.scrollOffset + getRowCount()
				< this.pages.get(this.currentPage).size()) {
			// Centred so it stays on screen at any width (GOG-12).
			this.drawManager.drawCenteredRegularString(this,
					MORE_BELOW, MORE_BELOW_Y, MUTED);
		}


		this.drawManager.drawKeyHints(this,
				"a/d or < > page, w/s or mouse, esc back");
		this.drawManager.completeDrawing(this);
	}

	/**
	 * Draws a single achievement row.
	 *
	 * @param achievement Achievement to draw.
	 * @param positionY   Vertical position of the row's top edge.
	 * @param isSelected  Whether this row is currently highlighted.
	 */
	/**
	 * Draws "N / M UNLOCKED" with a gold bar, over both pages, under the
	 * title.
	 */
	private void drawProgress() {
		int unlocked = 0;
		int total = 0;
		for (List<Achievement> page : this.pages)
			for (Achievement achievement : page) {
				total++;
				if (achievement.isUnlocked())
					unlocked++;
			}
		String text = unlocked + " / " + total + " UNLOCKED";
		int textWidth = this.drawManager.getSmallStringWidth(text);
		int barX = CARD_MARGIN + textWidth + 10;
		int barWidth = this.getWidth() - CARD_MARGIN - barX;
		this.drawManager.drawSmallString(text, CARD_MARGIN, 82, MUTED);
		this.drawManager.fillBox(barX, 76, barWidth, 6, BAR_EMPTY);
		if (total > 0)
			this.drawManager.fillBox(barX, 76, barWidth * unlocked / total, 6,
					UNLOCKED);
	}

	private void drawAchievement(final Achievement achievement,
								 final int positionY, final boolean isSelected) {
		// A card behind the row, so it reads over the trophy hall.
		Color border = isSelected ? SELECTED : achievement.isUnlocked()
				? achievement.getIconColor() : CARD_BORDER;
		this.drawManager.fillBox(CARD_MARGIN, positionY - 6,
				this.getWidth() - 2 * CARD_MARGIN, ROW_SPACING - 6, CARD_FILL);
		this.drawManager.drawBox(CARD_MARGIN, positionY - 6,
				this.getWidth() - 2 * CARD_MARGIN - 1, ROW_SPACING - 7,
				border);

		Color trophyColor = achievement.isUnlocked()
				? achievement.getIconColor() : LOCKED;

		if (achievement.getSpriteType() == DrawManager.SpriteType.FleetMaster) {
			trophyColor = achievement.isUnlocked()
					? Color.WHITE : Color.GRAY;
		}

		Color nameColor = isSelected ? SELECTED : UNSELECTED;

		DrawManager.SpriteType icon = achievement.getSpriteType();

		if (icon == null)
			icon = DrawManager.SpriteType.FirstFlight;

		AchievementManager manager = Core.getAchievementManager();

		if (icon == DrawManager.SpriteType.FleetMaster) {
			this.drawManager.drawSmallSprite(
					icon, TROPHY_X, positionY, trophyColor);
		} else {
			this.drawManager.drawSprite(
					icon, TROPHY_X, positionY, trophyColor);
		}

		this.drawManager.drawRegularString(
				achievement.getName(),
				TEXT_X, positionY + 8, nameColor);

		// GOG-159: the reward sits at the right of the description line,
		// greyed out once it has been paid.
		int rewardX = this.getWidth() - CARD_MARGIN - 8
				- this.drawManager.getAchievementRewardWidth(achievement.getId());
		this.drawManager.drawAchievementReward(achievement.getId(), rewardX,
				positionY + 24, achievement.isUnlocked());

		// Long descriptions shrink to fit the screen width (GOG-12).
		this.drawManager.drawRegularStringFitted(
				manager.getRequirementText(achievement),
				TEXT_X, positionY + 24, MUTED,
				rewardX - TEXT_X - 8);

		this.drawManager.drawRegularString(
				manager.getProgressText(achievement),
				STATUS_X, positionY + 8,
				achievement.isUnlocked() ? SELECTED : MUTED);
	}
}