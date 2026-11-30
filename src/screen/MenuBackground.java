package screen;

import java.awt.image.BufferedImage;

import engine.DrawManager;

/**
 * Backgrounds of the menu screens (Play tab, Challenges, Shard Space).
 * The stars are the title screen's starfield, shared by every menu so
 * they keep moving from one screen to the next. A dark layer on top
 * keeps the text easy to read.
 */
public final class MenuBackground {

	/** Darkness over the starfield, 0 to 255. */
	static final int STARS_DIM = 110;
	/** Darkness over a picture (e.g. a Shard Space background). */
	static final int IMAGE_DIM = 140;

	/** Stars shared by every menu screen. */
	private static Starfield stars;

	/** Not used. Static class. */
	private MenuBackground() {
	}

	/**
	 * Draws the moving starfield, dimmed. Call right after initDrawing.
	 *
	 * @param drawManager
	 *            The screen's draw manager.
	 * @param screen
	 *            Screen to draw on.
	 */
	public static void drawStars(final DrawManager drawManager,
			final Screen screen) {
		if (stars == null)
			stars = new Starfield(screen.getWidth(), screen.getHeight());
		stars.update();
		drawManager.drawStarfield(screen, stars);
		drawManager.drawFadeOverlay(screen, STARS_DIM);
	}

	/**
	 * Draws a picture over the whole screen, dimmed, or the starfield if
	 * there is no picture. Call right after initDrawing.
	 *
	 * @param drawManager
	 *            The screen's draw manager.
	 * @param screen
	 *            Screen to draw on.
	 * @param image
	 *            Picture, or null for the starfield.
	 */
	public static void drawImage(final DrawManager drawManager,
			final Screen screen, final BufferedImage image) {
		if (image == null) {
			drawStars(drawManager, screen);
			return;
		}
		drawManager.drawBackground(screen, image);
		drawManager.drawFadeOverlay(screen, IMAGE_DIM);
	}
}
