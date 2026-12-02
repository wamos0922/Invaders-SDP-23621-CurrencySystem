package engine;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

import screen.Screen;

/**
 * Endless mode's scrolling sector backgrounds (GOG-137, art by Wafi).
 *
 * Every 10 waves the player flies into a new sector: Outer Rim, Canyon,
 * Volcanic, Ruined City, Alien Hive, then back to the Outer Rim. Each
 * sector is a few layers that scroll down at different speeds (parallax),
 * so it feels like flying forward forever. Some layers are animated (a
 * strip of frames): lava, neon signs, egg pods. An optional overlay holds
 * things that move on screen rather than with the ground (meteors, embers,
 * spores, hawks).
 *
 * Files: res/backgrounds/endless/[sector]/sector.properties, one PNG per
 * layer (224 x 260, drawn at twice the size) and overlay.png. Only the
 * current sector is kept in memory.
 */
public final class EndlessSectors {

	/** Waves spent in each sector. */
	public static final int WAVES_PER_SECTOR = 10;
	/** Sector folders, in the order the player meets them. */
	static final String[] SECTORS = {"1_outer_rim", "2_canyon",
			"3_volcanic", "4_ruined_city", "5_alien_hive"};
	/** Folder of the sectors, inside res. */
	static final String FOLDER = "backgrounds/endless/";
	/** Width of one layer frame, in image pixels. */
	static final int TILE_WIDTH = 224;
	/** Height of one layer frame, in image pixels. */
	static final int TILE_HEIGHT = 260;
	/** Height of the HUD strip at the top, kept black. */
	private static final int HUD_HEIGHT = 44;

	/** Logger. */
	private static final Logger LOGGER = Logger.getLogger(
			EndlessSectors.class.getName());
	/** Shared clock, so the scroll carries on smoothly from wave to wave. */
	private static final long START = System.currentTimeMillis();

	/** Index of the sector in memory, or -1. */
	private static int loadedIndex = -1;
	/** The sector in memory, or null if it could not be loaded. */
	private static EndlessSectors loaded;

	/** Layers, back to front. */
	private final List<Layer> layers;
	/** On-screen effects, or null. */
	private final Layer overlay;
	/** Animation frames per second. */
	private final int fps;
	/** Sector folder name. */
	private final String name;

	/** One scrolling picture, possibly animated. */
	static final class Layer {
		/** All frames, stacked top to bottom. */
		final BufferedImage image;
		/** Number of frames in the image. */
		final int frames;
		/** Scroll speed, in screen pixels per second (0 = still). */
		final double speed;

		Layer(final BufferedImage image, final int frames, final double speed) {
			this.image = image;
			this.frames = Math.max(1, frames);
			this.speed = speed;
		}
	}

	private EndlessSectors(final String name, final List<Layer> layers,
			final Layer overlay, final int fps) {
		this.name = name;
		this.layers = Collections.unmodifiableList(layers);
		this.overlay = overlay;
		this.fps = Math.max(1, fps);
	}

	/**
	 * @param wave Endless wave number, starting at 1.
	 * @return Index of the sector for that wave (0-4); it loops after the
	 *         last sector.
	 */
	public static int sectorIndexForWave(final int wave) {
		int w = Math.max(1, wave);
		return ((w - 1) / WAVES_PER_SECTOR) % SECTORS.length;
	}

	/**
	 * Gets the sector for a wave, loading it if the player just entered it.
	 *
	 * @param wave Endless wave number, starting at 1.
	 * @return The sector, or null if its files are missing (endless then
	 *         keeps its other background).
	 */
	public static synchronized EndlessSectors forWave(final int wave) {
		int index = sectorIndexForWave(wave);
		if (index != loadedIndex) {
			loaded = null;                    // let the old sector be freed first
			loaded = load(SECTORS[index]);
			loadedIndex = index;
		}
		return loaded;
	}

	/** @return Sector folder name, for example "3_volcanic". */
	public String getName() {
		return this.name;
	}

	/** @return The layers, back to front. */
	List<Layer> getLayers() {
		return this.layers;
	}

	/** @return The on-screen effects layer, or null. */
	Layer getOverlay() {
		return this.overlay;
	}

	/**
	 * How far a layer has scrolled down, wrapping every screen height.
	 *
	 * @param speed        Screen pixels per second.
	 * @param millis       Time since the shared clock started.
	 * @param screenHeight Height the layer is drawn at.
	 * @return Offset from 0 (inclusive) to screenHeight (exclusive).
	 */
	static int scrollOffset(final double speed, final long millis,
			final int screenHeight) {
		double offset = (speed * millis / 1000.0) % screenHeight;
		int result = (int) Math.floor(offset);
		return result < 0 ? result + screenHeight : result % screenHeight;
	}

	/**
	 * @param frames Frames in the layer.
	 * @param fps    Frames per second.
	 * @param millis Time since the shared clock started.
	 * @return Which frame to show.
	 */
	static int frameIndex(final int frames, final int fps, final long millis) {
		return (int) ((millis * fps / 1000) % Math.max(1, frames));
	}

	/**
	 * Draws the sector behind the game.
	 *
	 * @param drawManager Draw manager.
	 * @param screen      Screen being drawn.
	 */
	public void draw(final DrawManager drawManager, final Screen screen) {
		long millis = System.currentTimeMillis() - START;
		int w = screen.getWidth(), h = screen.getHeight();
		for (Layer layer : this.layers)
			drawLayer(drawManager, layer, w, h, millis, true);
		if (this.overlay != null)
			drawLayer(drawManager, this.overlay, w, h, millis, false);
		drawManager.fillBox(0, 0, w, HUD_HEIGHT, Color.BLACK);
	}

	/** Draws one layer: the current frame, twice, to wrap around the scroll. */
	private void drawLayer(final DrawManager drawManager, final Layer layer,
			final int w, final int h, final long millis, final boolean scroll) {
		int frame = frameIndex(layer.frames, this.fps, millis);
		int sy = frame * TILE_HEIGHT;
		int y = scroll ? scrollOffset(layer.speed, millis, h) : 0;
		drawManager.drawImageRegion(layer.image, 0, y, w, y + h,
				0, sy, TILE_WIDTH, sy + TILE_HEIGHT);
		if (y > 0)
			drawManager.drawImageRegion(layer.image, 0, y - h, w, y,
					0, sy, TILE_WIDTH, sy + TILE_HEIGHT);
	}

	/**
	 * Loads one sector.
	 *
	 * @param folder Sector folder name.
	 * @return The sector, or null if a file is missing or broken.
	 */
	static EndlessSectors load(final String folder) {
		try {
			Properties p = new Properties();
			try (InputStream in = open(folder + "/sector.properties")) {
				if (in == null)
					return null;
				p.load(in);
			}
			int fps = Integer.parseInt(p.getProperty("fps", "8").trim());
			List<Layer> layers = new ArrayList<Layer>();
			for (String id : p.getProperty("layers", "").split(",")) {
				id = id.trim();
				if (id.isEmpty())
					continue;
				Layer layer = loadLayer(folder, id + ".png",
						p.getProperty(id + ".frames", "1"),
						p.getProperty(id + ".speed", "0"));
				if (layer == null)
					return null;
				layers.add(layer);
			}
			if (layers.isEmpty())
				return null;
			Layer overlay = null;
			if (p.getProperty("overlay.frames") != null)
				overlay = loadLayer(folder, "overlay.png",
						p.getProperty("overlay.frames"), "0");
			return new EndlessSectors(folder, layers, overlay, fps);
		} catch (IOException | RuntimeException e) {
			LOGGER.warning("Couldn't load endless sector " + folder + ": "
					+ e.getMessage());
			return null;
		}
	}

	/** Loads one layer image and checks its size against its frame count. */
	private static Layer loadLayer(final String folder, final String file,
			final String frames, final String speed) throws IOException {
		BufferedImage image;
		try (InputStream in = open(folder + "/" + file)) {
			if (in == null)
				return null;
			image = ImageIO.read(in);
		}
		int count = Integer.parseInt(frames.trim());
		if (image == null || image.getWidth() != TILE_WIDTH
				|| image.getHeight() != TILE_HEIGHT * count) {
			LOGGER.warning("Endless sector image has the wrong size: "
					+ folder + "/" + file);
			return null;
		}
		return new Layer(image, count, Double.parseDouble(speed.trim()));
	}

	/** Opens a file from the game files (the jar or the res folder). */
	private static InputStream open(final String path) throws IOException {
		InputStream in = EndlessSectors.class.getClassLoader()
				.getResourceAsStream(FOLDER + path);
		if (in != null)
			return in;
		File file = new File("res", FOLDER + path);
		return file.isFile() ? new java.io.FileInputStream(file) : null;
	}
}
