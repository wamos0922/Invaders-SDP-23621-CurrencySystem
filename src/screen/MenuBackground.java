package screen;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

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

	/** Folder of the menu pictures, inside res. */
	static final String ART_FOLDER = "backgrounds/menu/";

	/** Stars shared by every menu screen. */
	private static Starfield stars;
	/** Menu pictures already loaded (null = missing, not tried again). */
	private static final Map<String, BufferedImage> ART =
			new HashMap<String, BufferedImage>();
	/** Logger, for pictures that fail to load. */
	private static final Logger LOGGER = Logger.getLogger(
			MenuBackground.class.getName());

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
		drawImage(drawManager, screen, image, IMAGE_DIM);
	}

	/**
	 * Same as {@link #drawImage(DrawManager, Screen, BufferedImage)}, with
	 * a chosen darkness (lighter for pictures meant to be seen, e.g. the
	 * trophy hall).
	 *
	 * @param drawManager
	 *            The screen's draw manager.
	 * @param screen
	 *            Screen to draw on.
	 * @param image
	 *            Picture, or null for the starfield.
	 * @param dim
	 *            Darkness over the picture, 0 to 255.
	 */
	public static void drawImage(final DrawManager drawManager,
			final Screen screen, final BufferedImage image, final int dim) {
		if (image == null) {
			drawStars(drawManager, screen);
			return;
		}
		drawManager.drawBackground(screen, image);
		drawManager.drawFadeOverlay(screen, dim);
	}

	/**
	 * A menu picture from res/backgrounds/menu, loaded once.
	 *
	 * @param file
	 *            File name, e.g. "trophy_hall.png".
	 * @return The picture, or null if it is missing (then the starfield is
	 *         drawn instead).
	 */
	public static synchronized BufferedImage art(final String file) {
		if (!ART.containsKey(file))
			ART.put(file, load(file));
		return ART.get(file);
	}

	private static BufferedImage load(final String file) {
		try (InputStream in = MenuBackground.class.getClassLoader()
				.getResourceAsStream(ART_FOLDER + file)) {
			if (in != null)
				return ImageIO.read(in);
			File onDisk = new File("res", ART_FOLDER + file);
			return onDisk.isFile() ? ImageIO.read(onDisk) : null;
		} catch (IOException | RuntimeException e) {
			LOGGER.warning("Could not load menu picture " + file + ": " + e);
			return null;
		}
	}
}
