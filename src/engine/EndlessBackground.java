package engine;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

/**
 * Endless mode's own background (GOG-131, art by Wafi in GOG-137), so
 * endless doesn't look like story mode.
 *
 * Looks for res/backgrounds/endless.png. Any size works: it is stretched to
 * the window, so the game window's shape (448 x 520) looks best. Until the
 * image exists, endless keeps its usual background.
 */
public final class EndlessBackground {

	/** Path of the image, inside res. */
	static final String PATH = "backgrounds/endless.png";
	/** Logger. */
	private static final Logger LOGGER = Logger.getLogger(
			EndlessBackground.class.getName());

	/** The image, once looked for. */
	private static BufferedImage cached;
	/** True once the image was looked for (missing images too). */
	private static boolean loaded;

	/** Not used. Static class. */
	private EndlessBackground() {
	}

	/**
	 * @return Endless mode's background, or null if there is none yet.
	 */
	public static synchronized BufferedImage get() {
		if (!loaded) {
			cached = load();
			loaded = true;
		}
		return cached;
	}

	/**
	 * Reads the image from the game files (the jar or the res folder).
	 *
	 * @return The image, or null if it is missing or unreadable.
	 */
	private static BufferedImage load() {
		try (InputStream in = EndlessBackground.class.getClassLoader()
				.getResourceAsStream(PATH)) {
			if (in != null)
				return ImageIO.read(in);
		} catch (IOException | RuntimeException e) {
			LOGGER.warning("Couldn't load the endless background: "
					+ e.getMessage());
			return null;
		}
		return loadFrom(new File("res", PATH));
	}

	/**
	 * Reads an image file.
	 *
	 * @param file
	 *            Image file.
	 * @return The image, or null if the file is missing or not an image.
	 */
	static BufferedImage loadFrom(final File file) {
		if (file == null || !file.isFile())
			return null;
		try {
			return ImageIO.read(file);
		} catch (IOException | RuntimeException e) {
			LOGGER.warning("Couldn't load the endless background "
					+ file.getName() + ": " + e.getMessage());
			return null;
		}
	}
}
