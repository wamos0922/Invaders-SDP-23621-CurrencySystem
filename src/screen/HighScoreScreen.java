package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.List;

import engine.Core;
import engine.Score;

/**
 * Implements the high scores screen, it shows player records.
 * 
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 * 
 */
public class HighScoreScreen extends Screen {

	/** List of past high scores. */
	private List<Score> highScores;
	/** Mouse clicks, one at a time. */
	private final KeyPresses mouse;

	/** Rows on the board. */
	static final int ROWS = 10;
	/** Left edge of the board. */
	private static final int BOARD_X = 60;
	/** Top of the board. */
	private static final int BOARD_TOP = 104;
	/** Distance between two rows. */
	private static final int ROW_HEIGHT = 28;
	/** Board background. */
	private static final Color BOARD_FILL = new Color(10, 12, 20, 225);
	/** Board border. */
	private static final Color BOARD_BORDER = new Color(43, 51, 64);
	/** Grey for the header and empty rows. */
	private static final Color MUTED = new Color(150, 156, 166);
	/** Colours of places 1 to 3: gold, silver, bronze. */
	private static final Color[] PODIUM = { new Color(255, 205, 40),
			new Color(200, 204, 216), new Color(205, 127, 50) };

	/**
	 * Constructor, establishes the properties of the screen.
	 * 
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 */
	public HighScoreScreen(final int width, final int height, final int fps) {
		super(width, height, fps);

		this.returnCode = 1;
		this.mouse = new KeyPresses(this.inputManager);

		try {
			this.highScores = Core.getFileManager().loadHighScores();
		} catch (NumberFormatException | IOException e) {
			logger.warning("Couldn't load high scores!");
		}
	}

	/**
	 * Starts the action.
	 * 
	 * @return Next screen code.
	 */
	public final int run() {
		super.run();

		return this.returnCode;
	}

	/**
	 * Updates the elements on screen and checks for events.
	 */
	protected final void update() {
		super.update();

		draw();
		if (!this.inputDelay.checkFinished())
			return;
		// A click anywhere goes back, like Esc.
		this.mouse.startFrame();
		boolean clicked = this.mouse.clicked();
		this.mouse.endFrame();
		if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE) || clicked)
			this.isRunning = false;
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		drawManager.initDrawing(this);
		MenuBackground.drawStars(drawManager, this);

		drawManager.drawScreenTitle(this, MenuItem.HIGH_SCORES.getTitle());
		drawBoard();
		drawManager.drawKeyHints(this, "esc or click back");

		drawManager.completeDrawing(this);
	}

	/**
	 * @param place
	 *            Place on the board, from 0.
	 * @param scores
	 *            Saved scores, best first (may be null).
	 * @return The name and score text of that place, or "- - -" for an
	 *         empty place.
	 */
	static String[] row(final int place, final List<Score> scores) {
		if (scores == null || place >= scores.size())
			return new String[] { "- - -", "- - -" };
		Score score = scores.get(place);
		return new String[] { score.getName(),
				Integer.toString(score.getScore()) };
	}

	/**
	 * Draws the board: a panel with ten places, the top three in gold,
	 * silver and bronze, empty places as "- - -".
	 */
	private void drawBoard() {
		int width = this.getWidth() - 2 * BOARD_X;
		int height = 40 + ROWS * ROW_HEIGHT;
		drawManager.fillBox(BOARD_X, BOARD_TOP, width, height, BOARD_FILL);
		drawManager.drawBox(BOARD_X, BOARD_TOP, width - 1, height - 1,
				BOARD_BORDER);
		int nameX = BOARD_X + 52;
		int scoreRight = BOARD_X + width - 16;
		drawManager.drawSmallString("#", BOARD_X + 16, BOARD_TOP + 22, MUTED);
		drawManager.drawSmallString("PILOT", nameX, BOARD_TOP + 22, MUTED);
		drawManager.drawSmallString("SCORE", scoreRight
				- drawManager.getSmallStringWidth("SCORE"), BOARD_TOP + 22,
				MUTED);
		for (int i = 0; i < ROWS; i++) {
			String[] text = row(i, this.highScores);
			int y = BOARD_TOP + 50 + i * ROW_HEIGHT;
			boolean empty = this.highScores == null
					|| i >= this.highScores.size();
			Color color = i < PODIUM.length ? PODIUM[i]
					: empty ? MUTED : Color.WHITE;
			drawManager.drawRegularString(Integer.toString(i + 1),
					BOARD_X + 16, y, color);
			drawManager.drawRegularString(text[0], nameX, y, color);
			drawManager.drawRegularString(text[1], scoreRight
					- drawManager.getRegularStringWidth(text[1]), y, color);
		}
		if (this.highScores == null || this.highScores.isEmpty())
			drawManager.drawCenteredRegularString(this,
					"Finish a run to get on the board",
					BOARD_TOP + height + 24, MUTED);
	}
}
