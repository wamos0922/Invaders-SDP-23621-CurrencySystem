package item;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

/**
 * Pixel icons of the power-ups that drop during a run (shield, freeze,
 * ...), from res/icons/drops/&lt;item id&gt;.png. 12 x 12 pixels, drawn at
 * twice the size on the falling drop and as is in the item HUD.
 */
public final class ItemIcons {

    /** Folder of the icons, inside res. */
    static final String FOLDER = "icons/drops/";
    /** Size of an icon file, in pixels. */
    public static final int SIZE = 12;

    /** Icons already loaded (null = missing, not tried again). */
    private static final Map<String, BufferedImage> CACHE = new HashMap<String, BufferedImage>();
    /** Logger, for icons that fail to load. */
    private static final Logger LOGGER = Logger.getLogger(ItemIcons.class.getName());

    /** Not used. Static class. */
    private ItemIcons() {
    }

    /**
     * @param itemId
     *            Item id, e.g. "shield".
     * @return Its icon, or null if there is no file for it (the caller
     *         then draws the old letter).
     */
    public static synchronized BufferedImage of(final String itemId) {
        if (itemId == null)
            return null;
        if (!CACHE.containsKey(itemId))
            CACHE.put(itemId, load(itemId + ".png"));
        return CACHE.get(itemId);
    }

    private static BufferedImage load(final String file) {
        try (InputStream in = ItemIcons.class.getClassLoader()
                .getResourceAsStream(FOLDER + file)) {
            if (in != null)
                return ImageIO.read(in);
            File onDisk = new File("res", FOLDER + file);
            return onDisk.isFile() ? ImageIO.read(onDisk) : null;
        } catch (IOException | RuntimeException e) {
            LOGGER.warning("Could not load item icon " + file + ": " + e);
            return null;
        }
    }
}
