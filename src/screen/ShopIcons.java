package screen;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

import shop.ShopCategory;
import shop.ShopItem;

/**
 * Pixel icons of the shop's items and effects (UI redesign), from
 * res/icons/&lt;ref&gt;.png, e.g. "magnet.png" or "comet_trail.png". 16 x 16
 * pixels, drawn bigger without smoothing so they stay blocky.
 */
public final class ShopIcons {

	/** Folder of the icons, inside res. */
	static final String FOLDER = "icons/";

	/** Icons already loaded (null = missing, not tried again). */
	private static final Map<String, BufferedImage> CACHE =
			new HashMap<String, BufferedImage>();
	/** Logger, for icons that fail to load. */
	private static final Logger LOGGER = Logger.getLogger(
			ShopIcons.class.getName());

	/** Not used. Static class. */
	private ShopIcons() {
	}

	/**
	 * @param item
	 *            A shop item.
	 * @return Its icon, or null for ships, skins and looks (they show the
	 *         ship sprite) and for items with no icon file.
	 */
	public static BufferedImage of(final ShopItem item) {
		if (item.getCategory() != ShopCategory.UPGRADE
				&& item.getCategory() != ShopCategory.EFFECT)
			return null;
		return forRef(item.getRef());
	}

	/**
	 * @param ref
	 *            Item or effect id, e.g. "magnet".
	 * @return The icon, or null if there is no file for it.
	 */
	static synchronized BufferedImage forRef(final String ref) {
		if (ref == null)
			return null;
		if (!CACHE.containsKey(ref))
			CACHE.put(ref, load(ref + ".png"));
		return CACHE.get(ref);
	}

	private static BufferedImage load(final String file) {
		try (InputStream in = ShopIcons.class.getClassLoader()
				.getResourceAsStream(FOLDER + file)) {
			if (in != null)
				return ImageIO.read(in);
			File onDisk = new File("res", FOLDER + file);
			return onDisk.isFile() ? ImageIO.read(onDisk) : null;
		} catch (IOException | RuntimeException e) {
			LOGGER.warning("Could not load shop icon " + file + ": " + e);
			return null;
		}
	}
}
