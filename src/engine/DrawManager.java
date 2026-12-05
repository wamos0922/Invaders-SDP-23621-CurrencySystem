package engine;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import entity.EnemyShip;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import screen.MenuItem;
import screen.EndlessCardSelectionScreen;
import screen.Screen;
import screen.Starfield;
import entity.Boss;
import entity.Coin;
import entity.DiamondDrop;
import entity.Entity;
import entity.Meteor;
import entity.Particle;
import entity.Ship;
import item.ItemAPI;
import item.ItemIcons;
import item.ItemSystem;

/**
 * Manages screen drawing.
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 *
 */
public final class DrawManager {

	/** Singleton instance of the class. */
	private static DrawManager instance;
	/** Current frame. */
	private static Frame frame;
	/** FileManager instance. */
	private static FileManager fileManager;
	/** Application logger. */
	private static Logger logger;
	/** Graphics context. */
	private static Graphics graphics;
	/** Buffer Graphics. */
	private static Graphics backBufferGraphics;
	/** Buffer image. */
	private static BufferedImage backBuffer;
	/** Top of the item panel, right below the HUD line (Team CS). */
	private static final int ITEM_PANEL_TOP = 43;
	private static final int ITEM_SLOT_HEIGHT = 16;
	/** Item panel font size: small and fixed so the panel fits one line. */
	private static final float ITEM_FONT_SIZE = 9f;
	/** Item notice baseline, measured up from the bottom of the screen. */
	private static final int ITEM_NOTICE_BOTTOM_OFFSET = 60;
	/** The shield bubble blinks during this many last milliseconds. */
	private static final long SHIELD_BLINK_MILLIS = 2000;
	/** Current world offset X (screen shake). */
	private static int worldOffsetX;
	/** Current world offset Y (screen shake). */
	private static int worldOffsetY;
	/** Normal sized font. */
	private static Font fontRegular;
	/** Normal sized font properties. */
	private static FontMetrics fontRegularMetrics;
	/** Big sized font. */
	private static Font fontBig;
	/** Big sized font properties. */
	private static FontMetrics fontBigMetrics;

	/** Font used for the highlighted menu item. */
	private static Font fontSelected;
	/** Highlighted menu item font properties. */
	private static FontMetrics fontSelectedMetrics;

	/** Sprite types mapped to their images. */
	private static Map<SpriteType, boolean[][]> spriteMap;

	/** Sprite types. */
	public static enum SpriteType {
		/** Player ship. */
		Ship,
		/** Destroyed player ship. */
		ShipDestroyed,
		/** Player bullet. */
		Bullet,
		/** Enemy bullet. */
		EnemyBullet,
		/** First enemy ship - first form. */
		EnemyShipA1,
		/** First enemy ship - second form. */
		EnemyShipA2,
		/** Second enemy ship - first form. */
		EnemyShipB1,
		/** Second enemy ship - second form. */
		EnemyShipB2,
		/** Third enemy ship - first form. */
		EnemyShipC1,
		/** Third enemy ship - second form. */
		EnemyShipC2,
		/** Bonus ship. */
		EnemyShipSpecial,
		/** Destroyed enemy ship. */
		Explosion,
		/** Player ship with a high movement speed (Fast Move). */
		ShipFastMove,
		/** Player ship that shoots from two barrels (Two-Way Shot). */
		ShipTwoWay,
		/** Fast Attack player ship. */
		ShipFastAttack,
		/** Big Bullet player ship. */
		ShipBigBullet,

		/** First Flight achievement icon. */
		FirstFlight,
		/** Fleet Master achievement icon. */
		FleetMaster,
		/** Weakestship sprite. */
		Weakestship,
		/** Infinity Void achievement icon. */
		InfinityVoid,
		/** First Boss Kill achievement icon. */
		BossKill,
		/** Fast Attack skin A1 (Arrow). */
		ShipSkinA1,
		/** Fast Attack skin A2 (Twin Fang). */
		ShipSkinA2,
		/** Fast Attack skin A3 (Stealth). */
		ShipSkinA3,
		/** Big Bullet skin B1 (Cannon). */
		ShipSkinB1,
		/** Big Bullet skin B2 (Mortar). */
		ShipSkinB2,
		/** Big Bullet skin B3 (Fortress). */
		ShipSkinB3,
		/** Fast Move skin C1 (Jet). */
		ShipSkinC1,
		/** Fast Move skin C2 (Triple Thruster). */
		ShipSkinC2,
		/** Fast Move skin C3 (Stealth). */
		ShipSkinC3,
		/** Two-Way Shot skin D1 (Long Barrels). */
		ShipSkinD1,
		/** Two-Way Shot skin D2 (Twin Spike). */
		ShipSkinD2,
		/** Two-Way Shot skin D3 (Hollow). */
		ShipSkinD3,

		/** Achievement trophy icon. */
		Trophy,
		/** Enemies killed achievement icon. */
		Hunter,
		/** Accuracy target achievement icon. */
		Accuracytarget,
        /** Currency collected in one run achievement icon**/
        Looter,
        /** Item used achievement icon. */
		ItemCol,
		/** Bouncing boss animation frames. */
		MidBoss1,
		MidBoss2,
		FinalBoss1,
		FinalBoss2,

		/** Story tutorial (GOG-31): security drone, first frame. */
		TutorialDrone1,
		/** Story tutorial (GOG-31): security drone, second frame. */
		TutorialDrone2,
		/** Story tutorial (GOG-31): power cell pickup. */
		TutorialCell,
		/** Act 1 (Earth Escape) row 1: Overseer, AI command unit. */
		Overseer1,
		Overseer2,
		/** Act 1 row 2: Hunter Jet, atmospheric interceptor. */
		HunterJet1,
		HunterJet2,
		/** Act 1 row 3: Warden Bot, Human Prison guard. */
		WardenBot1,
		WardenBot2,
		/** Act 1 row 4: Crawler, resource-mining spider mech. */
		Crawler1,
		Crawler2,
		/** Act 1 row 5: Sentry Drone, floating surveillance eye. */
		SentryDrone1,
		SentryDrone2,

		/** Act 2 (Jupiter) Polar / Spore Puff, two frames (GoG, GOG-84). */
		Polar1,
		Polar2,
		/** Act 2 (Jupiter) Gas Jelly, two frames (GoG, GOG-84). */
		Jelly1,
		Jelly2,
		/** Act 2 (Jupiter) Belt Beetle, two frames (GoG, GOG-84). */
		Beetle1,
		Beetle2,
		/** Act 2 (Jupiter) Storm King, no ability, two frames (GoG, GOG-84). */
		StormKing1,
		StormKing2,
		/** Act 2 (Jupiter) Cloud Ray, no ability, two frames (GoG, GOG-84). */
		CloudRay1,
		CloudRay2,
		/** Level 20 boss Tempest Queen, two frames, 24 x 16 (GoG, GOG-75). */
		TempestQueen1,
		TempestQueen2,
		/** Tempest Queen's Gas Shield outline, 28 x 20 (GoG, GOG-75). */
		GasShield,
		/** Level 10 boss AI Warship, two frames, 24 x 16 (GoG, GOG-78). */
		AIWarship1,
		AIWarship2,
		/** Repair Drone that heals the AI Warship, two frames, 12 x 8 (GoG, GOG-78). */
		RepairDrone1,
		RepairDrone2,
		/** Act 4 (Deep Space) Star Eater, no ability (GoG, GOG-86). */
		StarEater1,
		StarEater2,
		/** Act 4 (Deep Space) Comet Rider, kamikaze dive (GoG, GOG-86). */
		Comet1,
		Comet2,
		/** Act 4 (Deep Space) Nebula Wraith, no ability (GoG, GOG-86). */
		Wraith1,
		Wraith2,
		/** Act 4 (Deep Space) Warp Stinger, vulnerable bullet (GoG, GOG-86). */
		Stinger1,
		Stinger2,
		/** Act 4 (Deep Space) Void Mite, boom on death (GoG, GOG-86). */
		Mite1,
		Mite2,
		/** Act 3 (Saturn) row 1, Ring Commander, two frames (GoG, GOG-28). */
		RingCommander1,
		RingCommander2,
		/** Act 3 (Saturn) row 2, Halo Lancer, two frames (GoG, GOG-28). */
		HaloLancer1,
		HaloLancer2,
		/** Act 3 (Saturn) row 3, Hex Sentinel, two frames (GoG, GOG-28). */
		HexSentinel1,
		HexSentinel2,
		/** Act 3 (Saturn) row 4, Orbit Fighter, two frames (GoG, GOG-28). */
		OrbitFighter1,
		OrbitFighter2,
		/** Act 3 (Saturn) row 5, Moonlet Pod, two frames (GoG, GOG-28). */
		MoonletPod1,
		MoonletPod2,
		/** Level 30 boss Ring Dreadnought, two frames, 24 x 16 (GoG, GOG-81). */
		RingDreadnought1,
		RingDreadnought2,
		/** Shard Space Shardling, front rows, two frames (GoG, GOG-108). */
		ShardSpaceShardling1,
		ShardSpaceShardling2,
		/** Shard Space Prism, middle rows, two frames (GoG, GOG-108). */
		ShardSpacePrism1,
		ShardSpacePrism2,
		/** Shard Space Geode, top row, splits on death (GoG, GOG-108). */
		ShardSpaceGeode1,
		ShardSpaceGeode2,
		/** Shard Space Shardlet from a Geode, two frames, 8 x 6 (GoG, GOG-108). */
		ShardSpaceShardlet1,
		ShardSpaceShardlet2
	};

	/**
	 * Private constructor.
	 */
	private DrawManager() {
		fileManager = Core.getFileManager();
		logger = Core.getLogger();
		logger.info("Started loading resources.");

		try {
			spriteMap = new LinkedHashMap<SpriteType, boolean[][]>();

			// Order must match res/graphics exactly. Keep the same groups in
			// both files, and add a new sprite to the end of its team's group.

			// Base game
			spriteMap.put(SpriteType.Ship, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipDestroyed, new boolean[13][8]);
			spriteMap.put(SpriteType.Bullet, new boolean[3][5]);
			spriteMap.put(SpriteType.EnemyBullet, new boolean[3][5]);
			spriteMap.put(SpriteType.EnemyShipA1, new boolean[12][8]);
			spriteMap.put(SpriteType.EnemyShipA2, new boolean[12][8]);
			spriteMap.put(SpriteType.EnemyShipB1, new boolean[12][8]);
			spriteMap.put(SpriteType.EnemyShipB2, new boolean[12][8]);
			spriteMap.put(SpriteType.EnemyShipC1, new boolean[12][8]);
			spriteMap.put(SpriteType.EnemyShipC2, new boolean[12][8]);
			spriteMap.put(SpriteType.EnemyShipSpecial, new boolean[16][7]);
			spriteMap.put(SpriteType.Explosion, new boolean[13][7]);

			// Player ships (A1)
			spriteMap.put(SpriteType.ShipFastMove, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipTwoWay, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipFastAttack, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipBigBullet, new boolean[13][8]);

			// Achievements (Mantis)
			spriteMap.put(SpriteType.FirstFlight, new boolean[11][8]);
			spriteMap.put(SpriteType.FleetMaster, new boolean[23][23]);
			spriteMap.put(SpriteType.Weakestship, new boolean[11][11]);
			spriteMap.put(SpriteType.InfinityVoid, new boolean[11][11]);
			spriteMap.put(SpriteType.BossKill, new boolean[11][11]);
			spriteMap.put(SpriteType.Hunter, new boolean[13][12]);
			spriteMap.put(SpriteType.Trophy, new boolean[11][8]);
			spriteMap.put(SpriteType.Accuracytarget, new boolean[11][11]);
            spriteMap.put(SpriteType.Looter, new boolean[11][11]);
			spriteMap.put(SpriteType.ItemCol, new boolean[12][12]);
			spriteMap.put(SpriteType.MidBoss1, new boolean[16][10]);
			spriteMap.put(SpriteType.MidBoss2, new boolean[16][10]);
			spriteMap.put(SpriteType.FinalBoss1, new boolean[24][16]);
			spriteMap.put(SpriteType.FinalBoss2, new boolean[24][16]);

			// Player ship skins (A1)
			spriteMap.put(SpriteType.ShipSkinA1, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinA2, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinA3, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinB1, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinB2, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinB3, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinC1, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinC2, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinC3, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinD1, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinD2, new boolean[13][8]);
			spriteMap.put(SpriteType.ShipSkinD3, new boolean[13][8]);

			// Story tutorial (GOG-31)
			spriteMap.put(SpriteType.TutorialDrone1, new boolean[12][8]);
			spriteMap.put(SpriteType.TutorialDrone2, new boolean[12][8]);
			spriteMap.put(SpriteType.TutorialCell, new boolean[8][8]);
			// Act 1 (Earth Escape) enemies, one pair of frames per row.
			spriteMap.put(SpriteType.Overseer1, new boolean[12][8]);
			spriteMap.put(SpriteType.Overseer2, new boolean[12][8]);
			spriteMap.put(SpriteType.HunterJet1, new boolean[12][8]);
			spriteMap.put(SpriteType.HunterJet2, new boolean[12][8]);
			spriteMap.put(SpriteType.WardenBot1, new boolean[12][8]);
			spriteMap.put(SpriteType.WardenBot2, new boolean[12][8]);
			spriteMap.put(SpriteType.Crawler1, new boolean[12][8]);
			spriteMap.put(SpriteType.Crawler2, new boolean[12][8]);
			spriteMap.put(SpriteType.SentryDrone1, new boolean[12][8]);
			spriteMap.put(SpriteType.SentryDrone2, new boolean[12][8]);

			// Act 2 Jupiter enemies (GoG, GOG-84)
			spriteMap.put(SpriteType.Polar1, new boolean[12][8]);
			spriteMap.put(SpriteType.Polar2, new boolean[12][8]);
			spriteMap.put(SpriteType.Jelly1, new boolean[12][8]);
			spriteMap.put(SpriteType.Jelly2, new boolean[12][8]);
			spriteMap.put(SpriteType.Beetle1, new boolean[12][8]);
			spriteMap.put(SpriteType.Beetle2, new boolean[12][8]);
			spriteMap.put(SpriteType.StormKing1, new boolean[12][8]);
			spriteMap.put(SpriteType.StormKing2, new boolean[12][8]);
			spriteMap.put(SpriteType.CloudRay1, new boolean[12][8]);
			spriteMap.put(SpriteType.CloudRay2, new boolean[12][8]);

			// Level 20 boss Tempest Queen (GoG, GOG-75)
			spriteMap.put(SpriteType.TempestQueen1, new boolean[24][16]);
			spriteMap.put(SpriteType.TempestQueen2, new boolean[24][16]);
			spriteMap.put(SpriteType.GasShield, new boolean[28][20]);

			// Level 10 boss AI Warship and its Repair Drone (GoG, GOG-78)
			spriteMap.put(SpriteType.AIWarship1, new boolean[24][16]);
			spriteMap.put(SpriteType.AIWarship2, new boolean[24][16]);
			spriteMap.put(SpriteType.RepairDrone1, new boolean[12][8]);
			spriteMap.put(SpriteType.RepairDrone2, new boolean[12][8]);

			// Act 4 Deep Space enemies (GoG, GOG-86)
			spriteMap.put(SpriteType.StarEater1, new boolean[12][8]);
			spriteMap.put(SpriteType.StarEater2, new boolean[12][8]);
			spriteMap.put(SpriteType.Comet1, new boolean[12][8]);
			spriteMap.put(SpriteType.Comet2, new boolean[12][8]);
			spriteMap.put(SpriteType.Wraith1, new boolean[12][8]);
			spriteMap.put(SpriteType.Wraith2, new boolean[12][8]);
			spriteMap.put(SpriteType.Stinger1, new boolean[12][8]);
			spriteMap.put(SpriteType.Stinger2, new boolean[12][8]);
			spriteMap.put(SpriteType.Mite1, new boolean[12][8]);
			spriteMap.put(SpriteType.Mite2, new boolean[12][8]);

			// Act 3 Saturn enemies (GoG, GOG-28)
			spriteMap.put(SpriteType.RingCommander1, new boolean[12][8]);
			spriteMap.put(SpriteType.RingCommander2, new boolean[12][8]);
			spriteMap.put(SpriteType.HaloLancer1, new boolean[12][8]);
			spriteMap.put(SpriteType.HaloLancer2, new boolean[12][8]);
			spriteMap.put(SpriteType.HexSentinel1, new boolean[12][8]);
			spriteMap.put(SpriteType.HexSentinel2, new boolean[12][8]);
			spriteMap.put(SpriteType.OrbitFighter1, new boolean[12][8]);
			spriteMap.put(SpriteType.OrbitFighter2, new boolean[12][8]);
			spriteMap.put(SpriteType.MoonletPod1, new boolean[12][8]);
			spriteMap.put(SpriteType.MoonletPod2, new boolean[12][8]);

			// Level 30 boss Ring Dreadnought (GoG, GOG-81)
			spriteMap.put(SpriteType.RingDreadnought1, new boolean[24][16]);
			spriteMap.put(SpriteType.RingDreadnought2, new boolean[24][16]);

			// Shard Space enemies (GoG, GOG-108)
			spriteMap.put(SpriteType.ShardSpaceShardling1, new boolean[12][8]);
			spriteMap.put(SpriteType.ShardSpaceShardling2, new boolean[12][8]);
			spriteMap.put(SpriteType.ShardSpacePrism1, new boolean[12][8]);
			spriteMap.put(SpriteType.ShardSpacePrism2, new boolean[12][8]);
			spriteMap.put(SpriteType.ShardSpaceGeode1, new boolean[12][8]);
			spriteMap.put(SpriteType.ShardSpaceGeode2, new boolean[12][8]);
			spriteMap.put(SpriteType.ShardSpaceShardlet1, new boolean[8][6]);
			spriteMap.put(SpriteType.ShardSpaceShardlet2, new boolean[8][6]);

			fileManager.loadSprite(spriteMap);
			logger.info("Finished loading the sprites.");

			// Font loading.
			fontRegular = fileManager.loadFont(14f);
			fontBig = fileManager.loadFont(24f);
			logger.info("Finished loading the fonts.");

		} catch (IOException e) {
			logger.warning("Loading failed: " + e.getMessage());
			fontRegular = new Font(Font.MONOSPACED, Font.PLAIN, 14);
			fontBig = new Font(Font.MONOSPACED, Font.PLAIN, 24);
		} catch (FontFormatException e) {
			logger.warning("Font formating failed.");
			fontRegular = new Font(Font.MONOSPACED, Font.PLAIN, 14);
			fontBig = new Font(Font.MONOSPACED, Font.PLAIN, 24);
		}

		// Derived outside the try so it is set on the fallback path too.
		// While it was inside, a missing font file left it null and the game
		// died on the first frame.
		fontSelected = fontRegular.deriveFont(17f);
	}

	/**
	 * Returns shared instance of DrawManager.
	 *
	 * @return Shared instance of DrawManager.
	 */
	protected static DrawManager getInstance() {
		if (instance == null)
			instance = new DrawManager();
		return instance;
	}

	/**
	 * Sets the frame to draw the image on.
	 *
	 * @param currentFrame
	 *            Frame to draw on.
	 */
	public void setFrame(final Frame currentFrame) {
		frame = currentFrame;
	}

	/**
	 * First part of the drawing process. Initialices buffers, draws the
	 * background and prepares the images.
	 *
	 * @param screen
	 *            Screen to draw in.
	 */
	public void initDrawing(final Screen screen) {

		if (fontRegular == null) {
			fontRegular = new Font(Font.MONOSPACED, Font.PLAIN, 14);
		}
		if (fontBig == null) {
			fontBig = new Font(Font.MONOSPACED, Font.PLAIN, 24);
		}
		if (fontSelected == null) {
			fontSelected = fontRegular;
		}
		backBuffer = new BufferedImage(screen.getWidth(), screen.getHeight(),
				BufferedImage.TYPE_INT_RGB);

		graphics = frame.getGraphics();
		backBufferGraphics = backBuffer.getGraphics();
		worldOffsetX = 0;
		worldOffsetY = 0;

		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics
				.fillRect(0, 0, screen.getWidth(), screen.getHeight());

		fontRegularMetrics = backBufferGraphics.getFontMetrics(fontRegular);
		fontBigMetrics = backBufferGraphics.getFontMetrics(fontBig);
		fontSelectedMetrics = backBufferGraphics.getFontMetrics(fontSelected);

		// drawBorders(screen);
		// drawGrid(screen);
	}

	/**
	 * Draws the completed drawing on screen.
	 *
	 * @param screen
	 *            Screen to draw on.
	 */
	public void completeDrawing(final Screen screen) {
		setWorldOffset(0, 0);
		Graphics2D g2 = (Graphics2D) graphics;
		double scale = frame.getScale();
		if (scale == 1.0) {
			g2.drawImage(backBuffer, frame.getInsets().left,
					frame.getInsets().top, frame);
		} else {
			// GOG-5: draw the logical canvas magnified to the bigger window.
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
					screen instanceof EndlessCardSelectionScreen
						? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
						: RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(backBuffer, frame.getInsets().left,
					frame.getInsets().top,
					(int) Math.round(backBuffer.getWidth() * scale),
					(int) Math.round(backBuffer.getHeight() * scale), frame);
		}
	}

	/**
	 * Graphics of the frame being drawn, with the current world offset
	 * (GoG, GOG-77: the AI Commander's laser and claws are drawn as shapes).
	 *
	 * @return Back-buffer graphics.
	 */
	public java.awt.Graphics2D getWorldGraphics() {
		return (java.awt.Graphics2D) backBufferGraphics;
	}

	/**
	 * The game's pixel font (Silkscreen) at any size (GoG, GOG-77).
	 *
	 * @param size
	 *            Font size in pixels.
	 * @param bold
	 *            True for bold.
	 * @return The font.
	 */
	public Font getPixelFont(final float size, final boolean bold) {
		return fontBig.deriveFont(bold ? Font.BOLD : Font.PLAIN, size);
	}

	/**
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * Moves everything drawn after this call by the given offset.
	 * Used for screen shake. Call setWorldOffset(0, 0) before the HUD.
	 *
	 * @param offsetX
	 *            X offset in pixels.
	 * @param offsetY
	 *            Y offset in pixels.
	 */
	public void setWorldOffset(final int offsetX, final int offsetY) {
		backBufferGraphics.translate(offsetX - worldOffsetX,
				offsetY - worldOffsetY);
		worldOffsetX = offsetX;
		worldOffsetY = offsetY;
	}

	/**
	 * Draws an entity, using the apropiate image.
	 *
	 * @param entity
	 *            Entity to be drawn.
	 * @param positionX
	 *            Coordinates for the left side of the image.
	 * @param positionY
	 *            Coordinates for the upper side of the image.
	 */
	public void drawEntity(final Entity entity, final int positionX,
						   final int positionY) {
		// Enemy ships can be see-through while flickering / fading out.
		float alpha = 1f;
		if (entity instanceof EnemyShip)
			alpha = ((EnemyShip) entity).getAlpha();
		if (alpha <= 0f)
			return;

		Graphics2D g2d = (Graphics2D) backBufferGraphics;
		g2d.setComposite(AlphaComposite.getInstance(
				AlphaComposite.SRC_OVER, alpha));

		// If the entity is a Bullet fired by the PLAYER (speed < 0), stretch its sprite to match its actual dimensions.
		if (entity instanceof entity.Bullet && ((entity.Bullet) entity).getSpeed() < 0) {
			drawPlayerProjectile(g2d, entity.getSpriteType(), positionX, positionY,
					entity.getWidth(), entity.getHeight(), entity.getColor());
		} else {
			// For all other entities (ships, enemies, and ENEMY bullets), use the standard 2x pixel drawing
			drawSprite(entity.getSpriteType(), positionX, positionY,
					entity.getColor());
		}

		g2d.setComposite(AlphaComposite.SrcOver); // back to normal
	}

	/** Draw the native player projectile on the supplied world graphics.
	 * Returns false if sprites are unavailable (e.g. standalone boss preview). */
	public static boolean drawPlayerProjectile(final Graphics2D g, final SpriteType spriteType,
			final int x, final int y, final int width, final int height, final Color color) {
		boolean[][] image = spriteMap == null ? null : spriteMap.get(spriteType);
		if (image == null || image.length == 0 || image[0].length == 0)
			return false;
		double scaleX = (double) width / image.length;
		double scaleY = (double) height / image[0].length;
		g.setColor(color);
		for (int i = 0; i < image.length; i++) {
			for (int j = 0; j < image[i].length; j++) {
				if (image[i][j]) {
					g.fillRect(x + (int)(i * scaleX), y + (int)(j * scaleY),
							(int)Math.ceil(scaleX), (int)Math.ceil(scaleY));
				}
			}
		}
		return true;
	}

	/**
	 * Draws a sprite using the game's standard two-pixel scale.
	 *
	 * @param spriteType Sprite to draw.
	 * @param positionX Coordinates for the left side of the image.
	 * @param positionY Coordinates for the upper side of the image.
	 * @param color Color used for filled pixels.
	 */
	public void drawSprite(final SpriteType spriteType, final int positionX,
						   final int positionY, final Color color) {
		boolean[][] image = spriteMap.get(spriteType);

		backBufferGraphics.setColor(color);

		for (int i = 0; i < image.length; i++)
			for (int j = 0; j < image[i].length; j++)
				if (image[i][j])
					backBufferGraphics.drawRect(
							positionX + i * 2,
							positionY + j * 2,
							1, 1);
	}
	/**
	 * Draws regular text at an exact position, left aligned.
	 *
	 * @param string    Text to draw.
	 * @param positionX Horizontal position of the left edge.
	 * @param positionY Vertical position of the baseline.
	 * @param color     Colour of the text.
	 */
	public void drawRegularString(final String string, final int positionX,
								  final int positionY, final Color color) {
		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawString(string, positionX, positionY);
	}

	/**
	 * Draws regular text that must not run past a given width. Text that
	 * fits is drawn exactly like drawRegularString; longer text is drawn
	 * with a smaller font so it fits (GOG-12).
	 *
	 * @param string
	 *            Text to draw.
	 * @param positionX
	 *            Left side of the text.
	 * @param positionY
	 *            Baseline of the text.
	 * @param color
	 *            Text color.
	 * @param maxWidth
	 *            Widest the text may be, in pixels.
	 */
	public void drawRegularStringFitted(final String string,
			final int positionX, final int positionY, final Color color,
			final int maxWidth) {
		int textWidth = fontRegularMetrics.stringWidth(string);
		if (textWidth <= maxWidth || maxWidth <= 0) {
			drawRegularString(string, positionX, positionY, color);
			return;
		}
		// The pixel font only shrinks in whole sizes (13.5 draws like 14),
		// so step down one size at a time until the text fits.
		Font fitted = fontRegular;
		float size = (float) Math.floor(fontRegular.getSize2D());
		while (size > 6f && backBufferGraphics.getFontMetrics(fitted)
				.stringWidth(string) > maxWidth) {
			size -= 1f;
			fitted = fontRegular.deriveFont(size);
		}
		backBufferGraphics.setFont(fitted);
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawString(string, positionX, positionY);
	}

	/**
	 * Draws an empty rectangle outline.
	 *
	 * @param positionX Horizontal position of the left edge.
	 * @param positionY Vertical position of the top edge.
	 * @param width     Width of the box.
	 * @param height    Height of the box.
	 * @param color     Colour of the outline.
	 */
	public void drawBox(final int positionX, final int positionY,
						final int width, final int height, final Color color) {
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawRect(positionX, positionY, width, height);
	}

	/**
	 * Draws a dropped coin as a filled circle (GoG - Currency System).
	 * Coins have no entry in the shared sprite file, so they are drawn
	 * here instead of through drawEntity().
	 *
	 * @param coin
	 *            Coin to be drawn.
	 * @param positionX
	 *            Coordinates for the left side of the coin.
	 * @param positionY
	 *            Coordinates for the upper side of the coin.
	 */
	public void drawCoin(final Coin coin, final int positionX,
						 final int positionY) {
		backBufferGraphics.setColor(coin.getColor());
		backBufferGraphics.fillOval(positionX, positionY, coin.getWidth(),
				coin.getHeight());
	}

	/** Draws the bonus meteor. AUTHORED BY: VFX TEAM (Effection) */
	public void drawMeteor(final Meteor meteor) {
		MeteorManager.drawMeteor(backBufferGraphics, meteor);
	}

	/** Draws a meteor diamond. AUTHORED BY: VFX TEAM (Effection) */
	public void drawDiamondDrop(final DiamondDrop drop) {
		MeteorManager.drawDiamond(backBufferGraphics, drop, fontRegular);
	}

	/** Draws the Endless defensive barrier around the player while active. */
	public void drawEndlessBarrier(final Entity ship, final boolean deflect,
	                               final long now, final long until) {
		if (ship == null || until <= now)
			return;
		int padding = deflect ? 10 : 7;
		int x = ship.getPositionX() - padding;
		int y = ship.getPositionY() - padding;
		int width = ship.getWidth() + padding * 2;
		int height = ship.getHeight() + padding * 2;
		Color previous = backBufferGraphics.getColor();
		Color color = deflect ? new Color(255, 92, 225) : new Color(80, 220, 255);
		int alpha = (int) (105 + 45 * Math.sin(now / 95.0));
		backBufferGraphics.setColor(new Color(color.getRed(), color.getGreen(),
				color.getBlue(), Math.max(45, Math.min(150, alpha))));
		backBufferGraphics.fillOval(x, y, width, height);
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawOval(x, y, width, height);
		if (deflect) {
			backBufferGraphics.drawOval(x - 4, y - 4, width + 8, height + 8);
		} else {
			backBufferGraphics.drawOval(x + 3, y + 3, width - 6, height - 6);
		}
		backBufferGraphics.setColor(previous);
	}

	/**
	 * Draws the persistent Endless Energy Shield while charges remain, then
	 * renders a short break burst after the final charge is consumed.
	 */
	public void drawEndlessEnergyShield(final Entity ship, final int hitsRemaining,
	                                    final long breakStartedAt, final long now) {
		if (ship == null)
			return;
		int x = ship.getPositionX() - 9;
		int y = ship.getPositionY() - 8;
		int width = ship.getWidth() + 18;
		int height = ship.getHeight() + 16;
		Graphics2D g = (Graphics2D) backBufferGraphics.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					RenderingHints.VALUE_ANTIALIAS_ON);
			if (hitsRemaining > 0) {
				double pulse = 0.5 + 0.5 * Math.sin(now / 170.0);
				int alpha = (int) (34 + pulse * 25);
				g.setColor(new Color(70, 190, 255, alpha));
				g.fillOval(x, y, width, height);
				g.setStroke(new java.awt.BasicStroke(2.0f));
				g.setColor(new Color(110, 220, 255, 185));
				g.drawOval(x, y, width, height);
				g.setStroke(new java.awt.BasicStroke(1.0f));
				g.setColor(new Color(205, 247, 255, 145));
				g.drawArc(x + 4, y + 3, width - 8, height - 6,
						(int) (now / 12L % 360L), 205);
				// Small charge lights make the remaining shield capacity legible.
				int dots = Math.min(5, hitsRemaining);
				for (int i = 0; i < dots; i++) {
					int dotX = x + 5 + i * Math.max(5, (width - 12) / Math.max(1, dots));
					g.setColor(new Color(190, 245, 255, 210));
					g.fillOval(dotX, y - 3, 3, 3);
				}
			} else if (breakStartedAt > 0L && now - breakStartedAt < 460L) {
				float progress = Math.max(0f, Math.min(1f,
						(now - breakStartedAt) / 460.0f));
				int alpha = (int) (190 * (1f - progress));
				int spread = (int) (progress * 18);
				g.setStroke(new java.awt.BasicStroke(2.2f));
				g.setColor(new Color(145, 230, 255, alpha));
				g.drawOval(x - spread, y - spread, width + spread * 2,
						height + spread * 2);
				g.setStroke(new java.awt.BasicStroke(1.3f));
				int cx = x + width / 2;
				int cy = y + height / 2;
				for (int i = 0; i < 8; i++) {
					double angle = Math.PI * 2.0 * i / 8.0;
					int inner = 5 + spread / 2;
					int outer = 13 + spread;
					g.drawLine(cx + (int) (Math.cos(angle) * inner),
							cy + (int) (Math.sin(angle) * inner),
							cx + (int) (Math.cos(angle) * outer),
							cy + (int) (Math.sin(angle) * outer));
				}
			}
		} finally {
			g.dispose();
		}
	}

	/** Adds a frosty overlay and small drifting snowflakes to a frozen enemy. */
	public void drawFreezeEffect(final Entity enemy, final long now) {
		if (enemy == null)
			return;
		Graphics2D g = (Graphics2D) backBufferGraphics.create();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					RenderingHints.VALUE_ANTIALIAS_ON);
			int x = enemy.getPositionX() - 2;
			int y = enemy.getPositionY() - 2;
			int width = enemy.getWidth() + 4;
			int height = enemy.getHeight() + 4;
			int alpha = (int) (52 + 18 * (0.5 + 0.5 * Math.sin(now / 125.0)));
			g.setColor(new Color(110, 220, 255, alpha));
			g.fillRoundRect(x, y, width, height, 8, 8);
			g.setColor(new Color(190, 245, 255, 185));
			g.setStroke(new java.awt.BasicStroke(1.2f));
			g.drawRoundRect(x, y, width, height, 8, 8);
			for (int i = 0; i < 3; i++) {
				int fx = x + 3 + (int) ((now / 42L + i * 7L) % Math.max(1, width - 5));
				int fy = y + 2 + (int) ((now / 58L + i * 5L) % Math.max(1, height - 4));
				g.drawLine(fx - 2, fy, fx + 2, fy);
				g.drawLine(fx, fy - 2, fx, fy + 2);
				g.drawLine(fx - 1, fy - 1, fx + 1, fy + 1);
			}
		} finally {
			g.dispose();
		}
	}

	/**
	 * Draws the item drops on the field (Team CS - Item System). Drops have
	 * no entry in the shared sprite file yet, so the item system draws
	 * placeholder shapes on the back buffer.
	 *
	 * @param items
	 *            Item system of the current run.
	 */
	public void drawItemDrops(final ItemSystem items) {
		backBufferGraphics.setFont(fontRegular);
		items.drawDrops(backBufferGraphics);
	}

	/**
	 * Draws the shield item around the player ship while it is active
	 * (Team CS - Item System): a cyan bubble that blinks during its last
	 * seconds.
	 *
	 * @param ship
	 *            Player ship.
	 * @param items
	 *            Item system of the current run.
	 */
	public void drawItemShield(final Entity ship, final ItemSystem items) {
		ItemAPI.EffectView shield = items.shield();
		if (shield == null)
			return;
		long remaining = shield.remainingMillis == null ? Long.MAX_VALUE
				: shield.remainingMillis;
		if (remaining < SHIELD_BLINK_MILLIS
				&& (System.currentTimeMillis() / 150) % 2 == 0)
			return;
		int padding = 6;
		int x = ship.getPositionX() - padding;
		int y = ship.getPositionY() - padding;
		int width = ship.getWidth() + padding * 2;
		int height = ship.getHeight() + padding * 2;
		Color color = ItemSystem.colorOf(shield.item.effectKind);
		backBufferGraphics.setColor(new Color(color.getRed(),
				color.getGreen(), color.getBlue(), 60));
		backBufferGraphics.fillOval(x, y, width, height);
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawOval(x, y, width, height);
	}

	/**
	 * Draws the item panel right below the HUD line (Team CS - Item System):
	 * inventory slots on the left, each with the number key that uses it,
	 * and running effects on the right with stacks or seconds left. The
	 * latest item notice is shown above the player ship.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param items
	 *            Item system of the current run.
	 */
	public void drawItemHud(final Screen screen, final ItemSystem items) {
		ItemAPI.View view = items.api().getView();
		// Small fixed font with two-letter labels, so four slots and every
		// effect fit one line even with the wide pixel font.
		Font font = fontRegular.deriveFont(ITEM_FONT_SIZE);
		FontMetrics metrics = backBufferGraphics.getFontMetrics(font);
		backBufferGraphics.setFont(font);
		int baseline = ITEM_PANEL_TOP + ITEM_SLOT_HEIGHT - 4;
		int boxWidth = metrics.stringWidth("WW") + 8;

		// Slots: "1 [SH]" ... an empty slot is a dark box.
		int x = 6;
		for (int i = 0; i < view.slots.size(); i++) {
			ItemAPI.ItemInfo item = view.slots.get(i);
			backBufferGraphics.setColor(Color.GRAY);
			backBufferGraphics.drawString(Integer.toString(i + 1), x, baseline);
			x += metrics.stringWidth("0") + 3;
			backBufferGraphics.setColor(item == null ? Color.DARK_GRAY
					: ItemSystem.colorOf(item.effectKind));
			backBufferGraphics.drawRect(x, ITEM_PANEL_TOP, boxWidth,
					ITEM_SLOT_HEIGHT);
			BufferedImage icon = item == null ? null
					: ItemIcons.of(item.iconKey);
			if (icon != null) {
				backBufferGraphics.drawImage(icon, x + (boxWidth
						- ItemIcons.SIZE) / 2 + 1, ITEM_PANEL_TOP + (ITEM_SLOT_HEIGHT
						- ItemIcons.SIZE) / 2 + 1, ItemIcons.SIZE,
						ItemIcons.SIZE, null);
			} else if (item != null) {
				String label = shortItemName(item.effectKind);
				backBufferGraphics.drawString(label, x + (boxWidth
						- metrics.stringWidth(label)) / 2, baseline);
			}
			x += boxWidth + 6;
		}

		// Effects, right-aligned and compact: "RFx2 SH8s". The equipped item is
		// not listed here; the countdown hint names it.
		int right = screen.getWidth() - 6;
		for (int i = view.effects.size() - 1; i >= 0; i--) {
			ItemAPI.EffectView effect = view.effects.get(i);
			if (effect.item.activationMode == ItemAPI.ActivationMode.EQUIPPED)
				continue;
			BufferedImage icon = ItemIcons.of(effect.item.iconKey);
			// With an icon the label is only the count: icon "x2", icon "8s".
			String label = icon == null ? shortItemName(effect.item.effectKind)
					: "";
			if (effect.stacks != null)
				label += "x" + effect.stacks;
			else if (effect.remainingMillis != null)
				label += (effect.remainingMillis + 999) / 1000 + "s";
			right -= metrics.stringWidth(label);
			backBufferGraphics.setColor(ItemSystem
					.colorOf(effect.item.effectKind));
			backBufferGraphics.drawString(label, right, baseline);
			if (icon != null) {
				right -= ItemIcons.SIZE + 2;
				backBufferGraphics.drawImage(icon, right, ITEM_PANEL_TOP
						+ (ITEM_SLOT_HEIGHT - ItemIcons.SIZE) / 2,
						ItemIcons.SIZE, ItemIcons.SIZE, null);
			}
			right -= 8;
		}

		String notice = items.getNotice();
		if (notice != null) {
			backBufferGraphics.setColor(Color.YELLOW);
			drawCenteredRegularString(screen, notice, screen.getHeight()
					- ITEM_NOTICE_BOTTOM_OFFSET);
		}
	}

	/**
	 * Explains the items while the level countdown runs and names the
	 * equipped item (Team CS - Item System).
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param items
	 *            Item system of the current run.
	 */
	public void drawItemHint(final Screen screen, final ItemSystem items) {
		int slots = items.api().getView().slots.size();
		backBufferGraphics.setColor(Color.GRAY);
		drawCenteredRegularString(screen, "Catch item drops with your ship",
				screen.getHeight() * 2 / 3);
		drawCenteredRegularString(screen, "Keys 1-" + slots
				+ " use stored items", screen.getHeight() * 2 / 3
				+ fontRegularMetrics.getHeight());
		ItemAPI.ItemInfo equipped = items.equippedThisRun();
		if (equipped != null)
			drawCenteredRegularString(screen, "Equipped: " + equipped.displayName,
					screen.getHeight() * 2 / 3 + fontRegularMetrics.getHeight() * 2);
	}

	/**
	 * Short label for a running item effect in the HUD.
	 *
	 * @param kind
	 *            Effect kind.
	 * @return Two-letter label.
	 */
	private static String shortItemName(final ItemAPI.EffectKind kind) {
		switch (kind) {
			case RAPID_FIRE:
				return "RF";
			case BULLET_SPEED:
				return "BS";
			case SHIELD:
				return "SH";
			case FREEZE:
				return "FZ";
			case BOOST:
				return "BO";
			case SCORE_BOOST:
				return "SC";
			default:
				return kind.name();
		}
	}

	/**
	 * Draws a coin balance as a small coin icon followed by the amount,
	 * centered along the top bar of the screen (GoG - Currency System).
	 * Used by the in-game HUD and the shop.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param coins
	 *            Coin balance to display.
	 */
	public void drawCoinBalance(final Screen screen, final int coins) {
		drawCoinBalance(screen, coins, 25);
	}

	/**
	 * Draws a coin balance as a small coin icon followed by the amount,
	 * centered horizontally at the given baseline (GoG - Currency System).
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param coins
	 *            Coin balance to display.
	 * @param positionY
	 *            Baseline Y coordinate of the text.
	 */
	public void drawCoinBalance(final Screen screen, final int coins,
								final int positionY) {
		final int iconSize = 14;
		final int iconTextGap = 6;

		backBufferGraphics.setFont(fontRegular);
		String balanceString = Integer.toString(coins);
		int totalWidth = iconSize + iconTextGap
				+ fontRegularMetrics.stringWidth(balanceString);
		int startX = (screen.getWidth() - totalWidth) / 2;

		backBufferGraphics.setColor(Color.YELLOW);
		backBufferGraphics.fillOval(startX, positionY - iconSize + 1,
				iconSize, iconSize);
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(balanceString, startX + iconSize
				+ iconTextGap, positionY);
	}

	/**
	 * Draws a diamond balance as a small diamond icon followed by the
	 * amount, centered horizontally at the given baseline, so it can be
	 * stacked with the coin balance (GoG - Currency System).
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param diamonds
	 *            Diamond balance to display.
	 * @param positionY
	 *            Baseline Y coordinate of the text.
	 */
	public void drawDiamondBalance(final Screen screen, final int diamonds,
								   final int positionY) {
		final int iconSize = 14;
		final int iconTextGap = 6;

		backBufferGraphics.setFont(fontRegular);
		String balanceString = Integer.toString(diamonds);
		int totalWidth = iconSize + iconTextGap
				+ fontRegularMetrics.stringWidth(balanceString);
		int startX = (screen.getWidth() - totalWidth) / 2;
		int iconTop = positionY - iconSize + 1;

		int[] xPoints = { startX + iconSize / 2, startX + iconSize,
				startX + iconSize / 2, startX };
		int[] yPoints = { iconTop, iconTop + iconSize / 2,
				iconTop + iconSize, iconTop + iconSize / 2 };

		backBufferGraphics.setColor(Color.CYAN);
		backBufferGraphics.fillPolygon(xPoints, yPoints, 4);
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(balanceString, startX + iconSize
				+ iconTextGap, positionY);
	}

	/** Compatibility entry point for callers without persistent animation state. */
	public void drawBossHealthBar(final Screen screen, final Boss boss, final int positionY) {
		drawBossHealthBar(screen, boss, positionY, new CombatHealthHud.Pulse(), System.currentTimeMillis());
	}

	public CombatHealthHud.Change drawBossHealthBar(final Screen screen, final Boss boss,
			final int positionY, final CombatHealthHud.Pulse pulse, final long now) {
		return CombatHealthHud.drawBoss(getWorldGraphics(), getPixelFont(10f, false),
				screen.getWidth(), positionY - 3, boss, pulse, now);
	}

	/**
	 * Draws a sparkle, see-through according to its age.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param particle
	 *            Particle to draw.
	 */
	public void drawParticle(final Particle particle) {
		java.awt.Graphics2D g2d = (java.awt.Graphics2D) backBufferGraphics;
		g2d.setComposite(java.awt.AlphaComposite.getInstance(
				java.awt.AlphaComposite.SRC_OVER, particle.getAlpha()));
		g2d.setColor(particle.getColor());
		g2d.fillRect(particle.getX(), particle.getY(), particle.getSize(),
				particle.getSize());
		g2d.setComposite(java.awt.AlphaComposite.SrcOver);
	}
	/**
	 * Draws all sparkles, clipped to the play area below the HUD line.
	 * Call while the world offset is applied so they shake with the world.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param particles
	 *            Particles to draw.
	 * @param topY
	 *            Y of the HUD separation line; nothing is drawn above it.
	 */
	public void drawParticles(final Screen screen,
							  final java.util.List<Particle> particles, final int topY) {
		java.awt.Shape oldClip = backBufferGraphics.getClip();
		// Undo the shake offset so the clip stays fixed on screen.
		backBufferGraphics.clipRect(-worldOffsetX, topY - worldOffsetY,
				screen.getWidth(), screen.getHeight() - topY);
		for (Particle particle : particles)
			drawParticle(particle);
		backBufferGraphics.setClip(oldClip);
	}

	/**
	 * For debugging purpouses, draws the canvas borders.
	 *
	 * @param screen
	 *            Screen to draw in.
	 */
	@SuppressWarnings("unused")
	private void drawBorders(final Screen screen) {
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawLine(0, 0, screen.getWidth() - 1, 0);
		backBufferGraphics.drawLine(0, 0, 0, screen.getHeight() - 1);
		backBufferGraphics.drawLine(screen.getWidth() - 1, 0,
				screen.getWidth() - 1, screen.getHeight() - 1);
		backBufferGraphics.drawLine(0, screen.getHeight() - 1,
				screen.getWidth() - 1, screen.getHeight() - 1);
	}

	/**
	 * For debugging purpouses, draws a grid over the canvas.
	 *
	 * @param screen
	 *            Screen to draw in.
	 */
	@SuppressWarnings("unused")
	private void drawGrid(final Screen screen) {
		backBufferGraphics.setColor(Color.DARK_GRAY);
		for (int i = 0; i < screen.getHeight() - 1; i += 2)
			backBufferGraphics.drawLine(0, i, screen.getWidth() - 1, i);
		for (int j = 0; j < screen.getWidth() - 1; j += 2)
			backBufferGraphics.drawLine(j, 0, j, screen.getHeight() - 1);
	}

	/** Margin between the score text and the right edge of the screen. */
	private static final int SCORE_ZONE_MARGIN = 8;
	/** Horizontal gap between the "SCORE" label and the value. */
	private static final int SCORE_LABEL_GAP = 8;

	/**
	 * Draws the current score in the top-right corner, arcade-style: no
	 * border, just the "SCORE" label in white followed by the value in
	 * green, right-aligned so it stays anchored to the same edge as the
	 * digit count grows.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param score
	 *            Current score.
	 */
	public void drawScore(final Screen screen, final int score) {
		int textY = 25;

		backBufferGraphics.setFont(fontRegular);
		String label = "SCORE";
		String scoreString = Integer.toString(score);

		int scoreWidth = fontRegularMetrics.stringWidth(scoreString);
		int labelWidth = fontRegularMetrics.stringWidth(label);
		int scoreX = screen.getWidth() - SCORE_ZONE_MARGIN - scoreWidth;
		int labelX = scoreX - SCORE_LABEL_GAP - labelWidth;

		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(label, labelX, textY);

		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawString(scoreString, scoreX, textY);
	}

	/** Compact pixel hearts; overflow lives are shown as a count. */
	public void drawLives(final Screen screen, final int lives) {
		drawLives(screen, lives, lives, "", new CombatHealthHud.Pulse(), System.currentTimeMillis());
	}

	public void drawLives(final Screen screen, final int active, final int actual,
			final String status, final CombatHealthHud.Pulse pulse, final long now) {
		CombatHealthHud.drawLives(getWorldGraphics(), getPixelFont(10f, false),
				screen.getWidth(), active, actual, status, pulse, now);
	}

	/** Baseline Y of the top-centre level indicator, kept off y=25 so it
	 * doesn't collide with the Currency team's coin balance, which is
	 * also centred there. */
	private static final int LEVEL_INDICATOR_Y = 14;

	/**
	 * Draws the current wave/level number on screen, top-centre, so the
	 * player can see it at a glance during play.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param level
	 *            Current game level.
	 */
	public void drawLevel(final Screen screen, final int level) {
		drawTopIndicator(screen, "LEVEL", Integer.toString(level),
				Color.GREEN);
	}

	/**
	 * Endless (GOG-139): the same top-centre spot shows "WAVE 12", or
	 * "WAVE 20 · BOSS" on a boss wave, instead of "LEVEL 12". The number
	 * is green, and red on a boss wave.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param wave
	 *            Current endless wave.
	 */
	public void drawWave(final Screen screen, final int wave) {
		drawTopIndicator(screen, "WAVE", EndlessBosses.hudValue(wave),
				EndlessBosses.isBossWave(wave) ? Color.RED : Color.GREEN);
	}

	/**
	 * Challenges (GOG-156): the same top-centre spot shows the stage's
	 * place in the run, "WAVE 2/6", or "FINAL WAVE" on the last stage,
	 * instead of the story level the stage is built from. The value is
	 * red on a boss stage.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param stage
	 *            Stage being played, 1-based.
	 * @param total
	 *            Number of stages in the run.
	 * @param boss
	 *            True for a boss stage.
	 */
	public void drawChallengeStage(final Screen screen, final int stage,
			final int total, final boolean boss) {
		Color color = boss ? Color.RED : Color.GREEN;
		if (stage == total)
			drawTopIndicator(screen, "FINAL", "WAVE", color);
		else
			drawTopIndicator(screen, "WAVE", stage + "/" + total, color);
	}

	/** Draws a white label and a coloured value, centred at the top. */
	private void drawTopIndicator(final Screen screen, final String label,
			final String valueString, final Color valueColor) {
		backBufferGraphics.setFont(fontRegular);
		int labelWidth = fontRegularMetrics.stringWidth(label);
		int valueWidth = fontRegularMetrics.stringWidth(valueString);
		int gap = 6;
		int totalWidth = labelWidth + gap + valueWidth;
		int labelX = (screen.getWidth() - totalWidth) / 2;
		int valueX = labelX + labelWidth + gap;

		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(label, labelX, LEVEL_INDICATOR_Y);
		backBufferGraphics.setColor(valueColor);
		backBufferGraphics.drawString(valueString, valueX, LEVEL_INDICATOR_Y);
	}
	/** Y offset of the diamond counter below the score line. */
	private static final int DIAMONDS_Y_OFFSET = 11;
	/** Size, in pixels, of the diamond icon drawn next to the count. */
	private static final int DIAMOND_ICON_SIZE = 10;
	/** Gap between the diamond icon and its number. */
	private static final int DIAMOND_ICON_GAP = 4;

	/**
	 * Draws the player's current diamond balance, left-aligned under the
	 * score (same start X), as a small diamond icon followed by the amount
	 * - pure display, no game logic (the Currency team's DiamondManager /
	 * CashOutScreen own the actual Cash Out / Continue choice and the
	 * persisted balance).
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param diamonds
	 *            Current diamond balance to display.
	 */
	public void drawDiamonds(final Screen screen, final int diamonds) {
		String valueString = Integer.toString(diamonds);
		int textY = 25 + DIAMONDS_Y_OFFSET;
		int startX = screen.getWidth() - 60;
		int iconTop = textY - DIAMOND_ICON_SIZE + 1;

		int[] xPoints = { startX + DIAMOND_ICON_SIZE / 2, startX + DIAMOND_ICON_SIZE,
				startX + DIAMOND_ICON_SIZE / 2, startX };
		int[] yPoints = { iconTop, iconTop + DIAMOND_ICON_SIZE / 2,
				iconTop + DIAMOND_ICON_SIZE, iconTop + DIAMOND_ICON_SIZE / 2 };

		backBufferGraphics.setColor(Color.CYAN);
		backBufferGraphics.fillPolygon(xPoints, yPoints, 4);
		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(valueString, startX + DIAMOND_ICON_SIZE
				+ DIAMOND_ICON_GAP, textY);
	}

	/**
	 * Draws the in-game pause menu: a boxed panel over the frozen game,
	 * same look as the exit confirmation, with a "PAUSED" title and a
	 * vertical list of options. The selected option is green with a
	 * leading cursor, like the main menu.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param options
	 *            Option labels, in the order they are listed.
	 * @param selectedIndex
	 *            Index of the option the cursor is on.
	 */
	public void drawPauseMenu(final Screen screen, final String[] options,
							  final int selectedIndex) {
		String title = "PAUSED";

		int spacing = menuItemSpacing();
		int boxWidth = screen.getWidth() * 3 / 4;
		int boxHeight = spacing * (options.length + 3);
		int boxX = (screen.getWidth() - boxWidth) / 2;
		int boxY = (screen.getHeight() - boxHeight) / 2;

		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics.fillRect(boxX, boxY, boxWidth, boxHeight);
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawRect(boxX, boxY, boxWidth, boxHeight);

		backBufferGraphics.setColor(Color.GREEN);
		drawCenteredBigString(screen, title, boxY + spacing * 3 / 2);

		for (int i = 0; i < options.length; i++) {
			boolean selected = i == selectedIndex;
			String line = (selected ? "> " : " ") + options[i];
			backBufferGraphics.setColor(selected ? Color.GREEN : Color.WHITE);
			drawCenteredRegularString(screen, line,
					boxY + spacing * (i + 3));
		}
	}

	/**
	 * Where one option of {@link #drawPauseMenu} is on screen, so the pause
	 * menu can be used with the mouse. Same layout as the drawing.
	 *
	 * @param screen
	 *            Screen the menu is drawn on.
	 * @param optionCount
	 *            Number of options in the menu.
	 * @param index
	 *            Option, from 0 at the top.
	 * @return The option's row across the menu box.
	 */
	public Rectangle getPauseOptionArea(final Screen screen,
			final int optionCount, final int index) {
		int spacing = menuItemSpacing();
		int boxWidth = screen.getWidth() * 3 / 4;
		int boxHeight = spacing * (optionCount + 3);
		int boxX = (screen.getWidth() - boxWidth) / 2;
		int boxY = (screen.getHeight() - boxHeight) / 2;
		int baseline = boxY + spacing * (index + 3);
		return new Rectangle(boxX, baseline - spacing * 3 / 4, boxWidth,
				spacing);
	}

	/**
	 * Draws a thick line from side to side of the screen.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param positionY
	 *            Y coordinate of the line.
	 */
	public void drawHorizontalLine(final Screen screen, final int positionY) {
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawLine(0, positionY, screen.getWidth(), positionY);
		backBufferGraphics.drawLine(0, positionY + 1, screen.getWidth(),
				positionY + 1);
	}

	/**
	 * Draws game title.
	 *
	 * @param screen
	 *            Screen to draw on.
	 */
	public void drawTitle(final Screen screen) {
		final String[] lines = { "SPACE", "INVADER" };
		Graphics2D g = (Graphics2D) backBufferGraphics;

		// Size the font so the longest line fills ~86% of the screen width,
		// like the big blocky title in the template. Cached per width.
		if (titleFont == null || titleFontScreenWidth != screen.getWidth()) {
			FontMetrics base = g.getFontMetrics(fontBig);
			float size = fontBig.getSize2D() * (screen.getWidth()
					* TITLE_WIDTH_RATIO) / base.stringWidth(lines[1]);
			titleFont = fontBig.deriveFont(size);
			titleFontScreenWidth = screen.getWidth();
		}
		FontMetrics fm = g.getFontMetrics(titleFont);
		int ascent = fm.getAscent();
		int gap = Math.max(6, ascent / 6);
		int firstBaseline = TITLE_TOP + ascent;
		// Letters are placed by their drawn width plus a small gap, instead
		// of the font's wide default advance, so they sit close together.
		int letterGap = Math.max(3, Math.round(titleFont.getSize2D() * 0.10f));

		// Both lines as one outline: used to colour the title and to clip
		// the shine so it only shows on the letters.
		java.awt.geom.Area shape = new java.awt.geom.Area();
		int lastBaseline = firstBaseline;
		for (int i = 0; i < lines.length; i++) {
			java.awt.font.GlyphVector[] glyphs =
					new java.awt.font.GlyphVector[lines[i].length()];
			int lineWidth = -letterGap;
			for (int c = 0; c < glyphs.length; c++) {
				glyphs[c] = titleFont.createGlyphVector(g.getFontRenderContext(),
						String.valueOf(lines[i].charAt(c)));
				lineWidth += (int) Math.ceil(glyphs[c].getVisualBounds()
						.getWidth()) + letterGap;
			}
			int baseline = firstBaseline + i * (ascent + gap);
			lastBaseline = baseline;
			int pen = (screen.getWidth() - lineWidth) / 2;
			for (int c = 0; c < glyphs.length; c++) {
				java.awt.geom.Rectangle2D vb = glyphs[c].getVisualBounds();
				shape.add(new java.awt.geom.Area(glyphs[c].getOutline(
						(float) (pen - vb.getX()), baseline)));
				pen += (int) Math.ceil(vb.getWidth()) + letterGap;
			}
		}
		g.setColor(Color.GREEN);
		g.fill(shape);

		// Shining effect: a slanted light band sweeps left to right across
		// the letters, then pauses (loop matches the 1.3 s template).
		long phase = System.currentTimeMillis() % TITLE_SHINE_CYCLE_MS;
		if (phase < TITLE_SHINE_SWEEP_MS) {
			java.awt.Rectangle box = shape.getBounds();
			int slant = box.height / 2;
			int bandWidth = Math.max(16, box.width / 9);
			float progress = (float) phase / TITLE_SHINE_SWEEP_MS;
			int travel = box.width + slant + bandWidth * 3;
			int x = box.x - slant - bandWidth + (int) (progress * travel);

			java.awt.Shape oldClip = g.getClip();
			g.clip(shape);
			g.setColor(new Color(255, 255, 255, 150));
			fillSlantedBand(g, x, bandWidth, box, slant);
			g.setColor(new Color(255, 255, 255, 90));
			fillSlantedBand(g, x - bandWidth * 2, Math.max(4, bandWidth / 4),
					box, slant);
			g.setClip(oldClip);
		}

		// Small developer credit under the title.
		g.setFont(fontRegular);
		g.setColor(Color.GRAY);
		drawCenteredRegularString(screen, "BY GOG", lastBaseline + 28);
		titleBottomBaseline = lastBaseline + 28;
	}

	/** Cached title font and the screen width it was sized for. */
	private Font titleFont;
	private int titleFontScreenWidth = -1;
	/** Share of the screen width the longest title line fills. */
	private static final float TITLE_WIDTH_RATIO = 0.98f;
	/** Gap above the title, in pixels. */
	private static final int TITLE_TOP = 36;
	/** Baseline of the "BY GOG" line, set by drawTitle; 0 until drawn. */
	private int titleBottomBaseline = 0;
	/** Time the shine takes to cross the title. */
	private static final long TITLE_SHINE_SWEEP_MS = 450;
	/** Time between the start of two shines. */
	private static final long TITLE_SHINE_CYCLE_MS = 1300;

	/** Fills one "/" leaning band across the height of the given box. */
	private static void fillSlantedBand(final Graphics2D g, final int x,
			final int width, final java.awt.Rectangle box, final int slant) {
		int top = box.y;
		int bottom = box.y + box.height;
		g.fillPolygon(new int[] { x + slant, x + slant + width, x + width, x },
				new int[] { top, top, bottom, bottom }, 4);
	}

	/**
	 * Draws the main menu, one row per item, through drawMenuRow so the
	 * main menu and every other screen share one selected-row style.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param selected
	 *            Item the cursor is on.
	 */
	public void drawMenu(final Screen screen, final MenuItem selected) {
		int stamina = StaminaManager.getInstance().getStamina();
		for (MenuItem item : MenuItem.values())
			drawMenuRow(screen, item.getTitle(),
					menuItemBaseline(screen, item.ordinal()),
					item == selected, isMenuItemEnabled(item, stamina));
	}

	/**
	 * Every title entry stays enabled: Play also holds the free modes
	 * (Challenges, Shard Space), and it warns about stamina itself.
	 */
	public static boolean isMenuItemEnabled(final MenuItem item,
			final int stamina) {
		return item.isEnabled();
	}

	/** Draws the compact, clickable stamina and diamond status strip. */
	public void drawStaminaPanel(final Screen screen, final int stamina,
			final int maximum, final int diamonds) {
		final int panelWidth = Math.min(432, screen.getWidth() - 16);
		final int x = (screen.getWidth() - panelWidth) / 2;
		final int y = 4;
		final int safeMaximum = Math.max(1, maximum);
		final int safeStamina = Math.max(0, Math.min(safeMaximum, stamina));
		final Color energyColor = staminaColor(safeStamina, safeMaximum);
		backBufferGraphics.setColor(new Color(8, 13, 24, 235));
		backBufferGraphics.fillRoundRect(x, y, panelWidth, 25, 6, 6);
		backBufferGraphics.setColor(new Color(75, 115, 150));
		backBufferGraphics.drawRoundRect(x, y, panelWidth, 25, 6, 6);

		// Pixel-art battery: body, terminal and a dark inset.
		final int batteryX = x + 10;
		final int batteryY = y + 6;
		backBufferGraphics.setColor(energyColor);
		backBufferGraphics.fillRect(batteryX + 15, batteryY + 4, 3, 7);
		backBufferGraphics.drawRect(batteryX, batteryY, 14, 14);
		backBufferGraphics.setColor(new Color(15, 20, 28));
		backBufferGraphics.fillRect(batteryX + 2, batteryY + 2, 11, 11);
		backBufferGraphics.setColor(energyColor);
		for (int i = 0; i < safeStamina; i++)
			backBufferGraphics.fillRect(batteryX + 3 + i * 2, batteryY + 3,
					1, 9);

		// Five-segment energy bar inspired by Shadow Fight 2.
		final int barX = x + 37;
		final int barY = y + 8;
		final int barWidth = Math.min(112, Math.max(58, panelWidth / 4));
		final int segmentGap = 2;
		final int segmentWidth = (barWidth - (safeMaximum - 1) * segmentGap)
				/ safeMaximum;
		for (int i = 0; i < safeMaximum; i++) {
			int sx = barX + i * (segmentWidth + segmentGap);
			backBufferGraphics.setColor(new Color(37, 42, 53));
			backBufferGraphics.fillRect(sx, barY, segmentWidth, 9);
			backBufferGraphics.setColor(new Color(100, 110, 125));
			backBufferGraphics.drawRect(sx, barY, segmentWidth, 9);
			if (i < safeStamina) {
				backBufferGraphics.setColor(energyColor);
				backBufferGraphics.fillRect(sx + 1, barY + 1,
						Math.max(1, segmentWidth - 1), 7);
			}
		}

		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(safeStamina + "/" + safeMaximum,
				barX + barWidth + 7, y + 18);

		// Use the same diamond glyph as the existing currency HUD.
		final String diamondText = Integer.toString(diamonds);
		final int diamondTextWidth = fontRegularMetrics.stringWidth(diamondText);
		final int refillWidth = fontRegularMetrics.stringWidth("[R] REFILL");
		final int diamondX = x + panelWidth - diamondTextWidth - refillWidth - 48;
		drawCurrencyIcon(diamondX, y + 19, true, 12);
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(diamondText, diamondX + 17, y + 18);
		backBufferGraphics.setColor(stamina >= maximum || diamonds <= 0
				? Color.GRAY : Color.YELLOW);
		backBufferGraphics.drawString("[R] REFILL",
				x + panelWidth - refillWidth - 9, y + 18);
	}

	/** Returns the status colour for the current battery level. */
	public static Color staminaColor(final int stamina, final int maximum) {
		if (stamina <= 0)
			return new Color(245, 65, 65);
		if (stamina <= 2)
			return new Color(255, 205, 55);
		return new Color(65, 235, 85);
	}

	/** Draws the stamina regeneration information panel. */
	public void drawStaminaInfo(final Screen screen, final int stamina,
			final int maximum, final String countdown,
			final long remainingMillis, final long intervalMillis) {
		// Use almost the full logical screen width: the pixel font's longer
		// messages must remain inside the panel at every supported scale.
		final int boxWidth = Math.min(420, screen.getWidth() - 20);
		final int boxHeight = 166;
		final int x = (screen.getWidth() - boxWidth) / 2;
		final int y = (screen.getHeight() - boxHeight) / 2;
		final int textWidth = Math.max(1, boxWidth - 32);
		backBufferGraphics.setColor(new Color(0, 0, 0, 205));
		backBufferGraphics.fillRect(0, 0, screen.getWidth(), screen.getHeight());
		backBufferGraphics.setColor(new Color(13, 20, 35));
		backBufferGraphics.fillRoundRect(x, y, boxWidth, boxHeight, 10, 10);
		backBufferGraphics.setColor(new Color(75, 190, 105));
		backBufferGraphics.drawRoundRect(x, y, boxWidth, boxHeight, 10, 10);

		backBufferGraphics.setFont(fontBig);
		backBufferGraphics.setColor(new Color(125, 255, 125));
		drawCenteredBigString(screen, "ENERGY STATUS", y + 32);
		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.setColor(Color.WHITE);
		if (stamina >= maximum) {
			drawCenteredRegularStringFitted(screen,
					"Your energy is fully charged!", y + 70, textWidth,
					Color.WHITE);
			drawCenteredRegularStringFitted(screen,
					"You are ready for your next mission.", y + 96,
					textWidth, Color.WHITE);
		} else {
			drawCenteredRegularStringFitted(screen,
					"Your energy is recovering!", y + 60, textWidth,
					Color.WHITE);
			drawCenteredRegularStringFitted(screen,
					"Next energy point in " + countdown, y + 82,
					textWidth, Color.WHITE);
			long safeInterval = Math.max(1L, intervalMillis);
			int progress = (int) Math.max(0L, Math.min(100L,
					(safeInterval - Math.max(0L, remainingMillis)) * 100L
					/ safeInterval));
			int progressWidth = boxWidth - 70;
			int progressX = x + 35;
			int progressY = y + 99;
			backBufferGraphics.setColor(new Color(35, 42, 55));
			backBufferGraphics.fillRect(progressX, progressY, progressWidth, 10);
			backBufferGraphics.setColor(new Color(90, 225, 115));
			backBufferGraphics.fillRect(progressX + 1, progressY + 1,
					Math.max(0, (progressWidth - 2) * progress / 100), 8);
			drawCenteredRegularStringFitted(screen,
					"One point regenerates every 10 minutes.", y + 130,
					textWidth, new Color(90, 225, 115));
		}
		drawCenteredRegularStringFitted(screen,
				"Click anywhere or press ESC to close",
				y + boxHeight - 11, textWidth, new Color(165, 175, 190));
	}

	/** Returns true when the pointer is over the battery or energy bar. */
	public boolean isStaminaInfoAt(final Screen screen,
			final int positionX, final int positionY) {
		int panelWidth = Math.min(432, screen.getWidth() - 16);
		int panelX = (screen.getWidth() - panelWidth) / 2;
		return positionX >= panelX + 6 && positionX < panelX + 190
				&& positionY >= 4 && positionY < 29;
	}

	/** Draws the stamina refill confirmation over the title menu. */
	public void drawStaminaRefillConfirm(final Screen screen,
			final boolean yesSelected, final int diamonds) {
		int boxWidth = Math.min(330, screen.getWidth() - 30);
		int boxHeight = menuItemSpacing() * 4;
		int x = (screen.getWidth() - boxWidth) / 2;
		int y = (screen.getHeight() - boxHeight) / 2;
		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics.fillRoundRect(x, y, boxWidth, boxHeight, 8, 8);
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawRoundRect(x, y, boxWidth, boxHeight, 8, 8);
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.setFont(fontRegular);
		drawCenteredRegularString(screen, "Refill stamina to 5/5?",
				y + menuItemSpacing() * 2);
		drawCenteredRegularString(screen, "Cost: 1 diamond (you have "
				+ diamonds + ")", y + menuItemSpacing() * 3);
		String yes = yesSelected ? "> YES <" : "YES";
		String no = yesSelected ? "NO" : "> NO <";
		int baseline = y + menuItemSpacing() * 4 - 2;
		backBufferGraphics.setColor(yesSelected ? Color.GREEN : Color.WHITE);
		backBufferGraphics.drawString(yes, x + boxWidth / 4
				- fontRegularMetrics.stringWidth(yes) / 2, baseline);
		backBufferGraphics.setColor(yesSelected ? Color.WHITE : Color.GREEN);
		backBufferGraphics.drawString(no, x + boxWidth * 3 / 4
				- fontRegularMetrics.stringWidth(no) / 2, baseline);
	}

	/** Returns the refill answer under the pointer, or null outside the buttons. */
	public Boolean staminaRefillAnswerAt(final Screen screen,
			final int positionX, final int positionY) {
		int boxWidth = Math.min(330, screen.getWidth() - 30);
		int boxHeight = menuItemSpacing() * 4;
		int x = (screen.getWidth() - boxWidth) / 2;
		int y = (screen.getHeight() - boxHeight) / 2;
		int baseline = y + menuItemSpacing() * 4 - 2;
		int top = baseline - fontRegularMetrics.getAscent();
		if (positionY < top || positionY >= top + fontRegularMetrics.getHeight()
				|| positionX < x || positionX >= x + boxWidth)
			return null;
		return positionX < screen.getWidth() / 2;
	}

	/** Returns true when the pointer is over the title-screen refill action. */
	public boolean isStaminaRefillAt(final Screen screen,
			final int positionX, final int positionY) {
		int panelWidth = Math.min(432, screen.getWidth() - 16);
		int panelX = (screen.getWidth() - panelWidth) / 2;
		int actionWidth = fontRegularMetrics.stringWidth("[R] REFILL");
		int actionX = panelX + panelWidth - actionWidth - 9;
		int actionTop = 4 + 18 - fontRegularMetrics.getAscent();
		return positionX >= actionX - 4
				&& positionX < panelX + panelWidth - 6
				&& positionY >= actionTop
				&& positionY < actionTop + fontRegularMetrics.getHeight();
	}

	/**
	 * Finds the menu item drawn at a given height. Each item owns a full-width
	 * row as tall as the spacing between items, so the whole row is clickable,
	 * not just the text.
	 *
	 * @param screen
	 *            Screen the menu is drawn on.
	 * @param positionY
	 *            Height to check, in screen coordinates.
	 * @return Item on that row, or null if there is none or nothing has been
	 *         drawn yet.
	 */
	public MenuItem menuItemAt(final Screen screen, final int positionY) {
		if (fontRegularMetrics == null)
			return null;
		int spacing = mainMenuSpacing(screen);
		for (MenuItem item : MenuItem.values()) {
			if (isOnMenuRow(menuItemBaseline(screen, item.ordinal()),
					spacing, positionY))
				return item;
		}
		return null;
	}

	/**
	 * Checks whether a height falls on a row of regular text. The row is
	 * centred on the text and as tall as the gap to the next row, so rows
	 * touch and the whole width is hoverable, not just the glyphs. Screens
	 * pass the same baseline they draw at, so drawing and hit-testing
	 * cannot drift apart.
	 *
	 * @param baseline
	 *            Baseline the row's text is drawn at.
	 * @param rowHeight
	 *            Distance between this row and the next one.
	 * @param positionY
	 *            Height to check, in screen coordinates.
	 * @return True if the height is on the row, false otherwise or if
	 *         nothing has been drawn yet.
	 */
	public boolean isOnMenuRow(final int baseline, final int rowHeight,
							   final int positionY) {
		if (fontRegularMetrics == null)
			return false;
		int top = baseline - fontRegularMetrics.getAscent()
				- (rowHeight - fontRegularMetrics.getHeight()) / 2;
		return positionY >= top && positionY < top + rowHeight;
	}

	/**
	 * Height of the baseline of a menu item. Drawing and hit-testing both use
	 * this, so they cannot drift apart.
	 *
	 * @param screen
	 *            Screen the menu is drawn on.
	 * @param index
	 *            Position of the item in the menu, from the top.
	 * @return Baseline of the item's text.
	 */
	private int menuItemBaseline(final Screen screen, final int index) {
		int spacing = mainMenuSpacing(screen);
		int first = screen.getHeight() / 2 + menuItemSpacing() * 2;
		int count = MenuItem.values().length;
		int last = lastMenuBaseline(screen);
		// Too many items to fit above the key hints (GOG-12): start the
		// menu higher, but never above the "BY GOG" line.
		if (first + spacing * (count - 1) > last)
			first = Math.max(firstMenuBaselineLimit(screen),
					last - spacing * (count - 1));
		return first + spacing * index;
	}

	/**
	 * Distance between two main-menu items. Normally the usual spacing;
	 * squeezed (down to one text line) when the menu would otherwise run
	 * into the key hints at the bottom of the screen (GOG-12).
	 *
	 * @param screen
	 *            Screen the menu is drawn on.
	 * @return Spacing, in pixels.
	 */
	private int mainMenuSpacing(final Screen screen) {
		int spacing = menuItemSpacing();
		int count = MenuItem.values().length;
		if (count < 2)
			return spacing;
		int first = screen.getHeight() / 2 + spacing * 2;
		int last = lastMenuBaseline(screen);
		if (first + spacing * (count - 1) <= last)
			return spacing;
		int room = last - firstMenuBaselineLimit(screen);
		return Math.max(fontRegularMetrics.getHeight(),
				Math.min(spacing, room / (count - 1)));
	}

	/**
	 * Lowest baseline the last menu item may use: one and a half lines
	 * above the key hints drawn by drawKeyHints.
	 *
	 * @param screen
	 *            Screen the menu is drawn on.
	 * @return Baseline, in pixels.
	 */
	private int lastMenuBaseline(final Screen screen) {
		int hints = screen.getHeight() - fontRegularMetrics.getHeight() * 2;
		return hints - fontRegularMetrics.getHeight() * 3 / 2;
	}

	/**
	 * Highest baseline the first menu item may use: one and a half lines
	 * below the "BY GOG" line, or the middle of the screen if the title
	 * has not been drawn yet.
	 *
	 * @param screen
	 *            Screen the menu is drawn on.
	 * @return Baseline, in pixels.
	 */
	private int firstMenuBaselineLimit(final Screen screen) {
		if (titleBottomBaseline <= 0)
			return screen.getHeight() / 2;
		return titleBottomBaseline + fontRegularMetrics.getHeight() * 3 / 2;
	}

	/**
	 * Distance between two menu items.
	 *
	 * @return Spacing, in pixels.
	 */
	private int menuItemSpacing() {
		return fontRegularMetrics.getHeight() * 5 / 4;
	}

	/**
	 * Draws the keys available on the current screen, one line along the
	 * bottom.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param hints
	 *            Keys to show, already worded for the current state.
	 */
	public void drawKeyHints(final Screen screen, final String hints) {
		Font hintFont = fontRegular;
		FontMetrics metrics = fontRegularMetrics;
		int maxWidth = screen.getWidth() - 20;
		int textWidth = metrics.stringWidth(hints);
		if (textWidth > maxWidth) {
			hintFont = fontRegular.deriveFont(
					fontRegular.getSize2D() * maxWidth / textWidth);
			metrics = backBufferGraphics.getFontMetrics(hintFont);
		}
		backBufferGraphics.setFont(hintFont);
		backBufferGraphics.setColor(Color.GRAY);
		backBufferGraphics.drawString(hints,
				(screen.getWidth() - metrics.stringWidth(hints)) / 2,
				screen.getHeight() - fontRegularMetrics.getHeight() * 2);
	}

	/**
	 * Draws the exit confirmation over the menu. Filled first so the menu
	 * behind it does not show through.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param yesSelected
	 *            Whether the cursor is on Yes.
	 */
	public void drawExitConfirm(final Screen screen,
								final boolean yesSelected) {
		String question = "Really quit?";
		String yesString = "Yes";
		String noString = "No";

		int spacing = menuItemSpacing();
		int boxWidth = exitConfirmBoxWidth(screen);
		int boxX = exitConfirmBoxX(screen);
		int boxY = exitConfirmBoxY(screen);

		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics.fillRect(boxX, boxY, boxWidth, spacing * 4);
		backBufferGraphics.setColor(Color.GRAY);
		backBufferGraphics.drawRect(boxX, boxY, boxWidth, spacing * 4);

		backBufferGraphics.setColor(Color.WHITE);
		drawCenteredRegularString(screen, question, boxY + spacing * 3 / 2);

		// Yes and No sit either side of the centre, so they need their own
		// x positions rather than the centred helper.
		int answerY = exitConfirmAnswerBaseline(screen);
		int yesX = screen.getWidth() / 2 - boxWidth / 4
				- fontRegularMetrics.stringWidth(yesString) / 2;
		int noX = screen.getWidth() / 2 + boxWidth / 4
				- fontRegularMetrics.stringWidth(noString) / 2;

		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.setColor(yesSelected ? Color.GREEN : Color.WHITE);
		backBufferGraphics.drawString(yesString, yesX, answerY);
		backBufferGraphics.setColor(yesSelected ? Color.WHITE : Color.GREEN);
		backBufferGraphics.drawString(noString, noX, answerY);
	}

	/**
	 * Finds the answer the exit confirmation offers at a given point. Each
	 * answer owns half the width of the box on the answer row, so the whole
	 * half is clickable, not just the text.
	 *
	 * @param screen
	 *            Screen the confirmation is drawn on.
	 * @param positionX
	 *            Horizontal position to check, in screen coordinates.
	 * @param positionY
	 *            Height to check, in screen coordinates.
	 * @return True for Yes, false for No, or null when the point is outside
	 *         the answer row or nothing has been drawn yet.
	 */
	public Boolean exitConfirmAnswerAt(final Screen screen,
									   final int positionX, final int positionY) {
		if (fontRegularMetrics == null)
			return null;
		int spacing = menuItemSpacing();
		int top = exitConfirmAnswerBaseline(screen)
				- fontRegularMetrics.getAscent()
				- (spacing - fontRegularMetrics.getHeight()) / 2;
		if (positionY < top || positionY >= top + spacing)
			return null;
		int boxX = exitConfirmBoxX(screen);
		if (positionX < boxX
				|| positionX >= boxX + exitConfirmBoxWidth(screen))
			return null;
		return positionX < screen.getWidth() / 2;
	}

	/**
	 * Width of the exit confirmation box. Drawing and hit-testing both use
	 * this, so they cannot drift apart.
	 *
	 * @param screen
	 *            Screen the confirmation is drawn on.
	 * @return Width of the box, in pixels.
	 */
	private int exitConfirmBoxWidth(final Screen screen) {
		return screen.getWidth() / 2;
	}

	/**
	 * Left edge of the exit confirmation box.
	 *
	 * @param screen
	 *            Screen the confirmation is drawn on.
	 * @return X coordinate of the left edge.
	 */
	private int exitConfirmBoxX(final Screen screen) {
		return (screen.getWidth() - exitConfirmBoxWidth(screen)) / 2;
	}

	/**
	 * Top edge of the exit confirmation box.
	 *
	 * @param screen
	 *            Screen the confirmation is drawn on.
	 * @return Y coordinate of the top edge.
	 */
	private int exitConfirmBoxY(final Screen screen) {
		return (screen.getHeight() - menuItemSpacing() * 4) / 2;
	}

	/**
	 * Baseline of the row the Yes and No answers sit on.
	 *
	 * @param screen
	 *            Screen the confirmation is drawn on.
	 * @return Baseline of the answer row.
	 */
	private int exitConfirmAnswerBaseline(final Screen screen) {
		return exitConfirmBoxY(screen) + menuItemSpacing() * 3;
	}

	/**
	 * Draws an achievement-unlocked popup over the game.
	 *
	 * @param screen Screen where the popup is drawn.
	 * @param achievement Newly unlocked achievement.
	 * @param elapsedMilliseconds Time since the popup started.
	 * @param durationMilliseconds Total popup duration.
	 * @param slideInMilliseconds Slide-in duration.
	 * @param slideOutMilliseconds Slide-out duration.
	 */
	public void drawAchievementUnlocked(final Screen screen,
										final Achievement achievement, final long elapsedMilliseconds,
										final int durationMilliseconds, final int slideInMilliseconds,
										final int slideOutMilliseconds) {
		int boxWidth = 218;
		int boxHeight = 56; // GOG-159: room for the reward line
		int visibleX = screen.getWidth() - boxWidth - 6;
		int hiddenX = screen.getWidth() + 2;
		int boxY = 46;
		int boxX = visibleX;

		if (elapsedMilliseconds < slideInMilliseconds)
			boxX = hiddenX - (hiddenX - visibleX) * (int) elapsedMilliseconds
					/ slideInMilliseconds;
		else if (elapsedMilliseconds > durationMilliseconds
				- slideOutMilliseconds)
			boxX = visibleX + (hiddenX - visibleX) * (int) (elapsedMilliseconds
					- (durationMilliseconds - slideOutMilliseconds))
					/ slideOutMilliseconds;

		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics.fillRect(boxX, boxY, boxWidth, boxHeight);
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawRect(boxX, boxY, boxWidth, boxHeight);
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.drawString("ACHIEVEMENT UNLOCKED", boxX + 34,
				boxY + 16);
		if (achievement.getSpriteType() == SpriteType.FleetMaster) {
			drawSmallSprite(
					achievement.getSpriteType(),
					boxX + 8,
					boxY + (boxHeight - 23) / 2,
					Color.WHITE);
		} else {
			drawSprite(
					achievement.getSpriteType(),
					boxX + 8,
					boxY + 20,
					achievement.getIconColor());
		}
		backBufferGraphics.setColor(Color.WHITE);
		backBufferGraphics.drawString(achievement.getName(), boxX + 34,
				boxY + 35);
		drawAchievementReward(achievement.getId(), boxX + 34, boxY + 50,
				false);
	}

	/**
	 * Draws an achievement's reward as a coin icon and amount, then a
	 * diamond icon and amount when it pays diamonds (GOG-159).
	 *
	 * @param id        Achievement id.
	 * @param positionX Left edge of the reward.
	 * @param baselineY Baseline of the numbers.
	 * @param dim       true to draw it greyed out (already paid).
	 * @return Width of what was drawn, in pixels.
	 */
	public int drawAchievementReward(final String id, final int positionX,
			final int baselineY, final boolean dim) {
		AchievementRewards.Tier tier = AchievementRewards.tierFor(id);
		final int icon = 8;
		final int gap = 3;
		int iconTop = baselineY - icon;
		int x = positionX;
		Font previousFont = backBufferGraphics.getFont();
		backBufferGraphics.setFont(smallFont());
		FontMetrics metrics = backBufferGraphics.getFontMetrics();

		backBufferGraphics.setColor(dim ? Color.GRAY : Color.YELLOW);
		backBufferGraphics.fillOval(x, iconTop, icon, icon);
		x += icon + gap;
		String coins = "+" + tier.getCoins();
		backBufferGraphics.setColor(dim ? Color.GRAY : Color.WHITE);
		backBufferGraphics.drawString(coins, x, baselineY);
		x += metrics.stringWidth(coins);

		if (tier.getDiamonds() > 0) {
			x += gap * 2;
			int[] xs = { x + icon / 2, x + icon, x + icon / 2, x };
			int[] ys = { iconTop, iconTop + icon / 2, iconTop + icon,
					iconTop + icon / 2 };
			backBufferGraphics.setColor(dim ? Color.GRAY : Color.CYAN);
			backBufferGraphics.fillPolygon(xs, ys, 4);
			x += icon + gap;
			String diamonds = "+" + tier.getDiamonds();
			backBufferGraphics.setColor(dim ? Color.GRAY : Color.WHITE);
			backBufferGraphics.drawString(diamonds, x, baselineY);
			x += metrics.stringWidth(diamonds);
		}
		backBufferGraphics.setFont(previousFont);
		return x - positionX;
	}

	/**
	 * Measures {@link #drawAchievementReward} without drawing (GOG-159).
	 *
	 * @param id Achievement id.
	 * @return Width in pixels.
	 */
	public int getAchievementRewardWidth(final String id) {
		AchievementRewards.Tier tier = AchievementRewards.tierFor(id);
		int width = 8 + 3 + getSmallStringWidth("+" + tier.getCoins());
		if (tier.getDiamonds() > 0)
			width += 6 + 8 + 3 + getSmallStringWidth("+" + tier.getDiamonds());
		return width;
	}

	/**
	 * Draws an achievement icon alongside its name, status, and description.
	 *
	 * @param screen Screen where the achievement is drawn.
	 * @param achievement Achievement to display.
	 */
	public void drawAchievement(final Screen screen,
								final Achievement achievement) {
		int iconX = screen.getWidth() / 5;
		int contentX = iconX + 40;
		int nameY = screen.getHeight() / 2;
		String status = achievement.isUnlocked() ? "UNLOCKED" : "LOCKED";
		drawSprite(achievement.getSpriteType(),
				iconX, nameY - 20,
				achievement.isUnlocked() ? achievement.getIconColor() : Color.DARK_GRAY);
		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.setColor(achievement.isUnlocked() ? Color.WHITE
				: Color.GRAY);
		backBufferGraphics.drawString(achievement.getName() + " - " + status,
				contentX, nameY);
		backBufferGraphics.setColor(Color.GRAY);
		backBufferGraphics.drawString(Core.getAchievementManager()
						.getRequirementText(achievement), contentX,
				nameY + fontRegularMetrics.getHeight() * 2);
	}
	/**Draw smaller sprite in achievement
	 *
	 */
	public void drawSmallSprite(final SpriteType spriteType,
								final int positionX, final int positionY, final Color color) {

		boolean[][] image = spriteMap.get(spriteType);
		backBufferGraphics.setColor(color);

		for (int x = 0; x < image.length; x++) {
			for (int y = 0; y < image[x].length; y++) {
				if (image[x][y]) {
					backBufferGraphics.fillRect(
							positionX + x,
							positionY + y,
							1, 1);
				}
			}
		}
	}


	/**
	 * Draws a full-screen story background (GOG-14). Call it right after
	 * initDrawing so everything else is drawn on top.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param background
	 *            Image to stretch over the whole screen.
	 */
	public void drawBackground(final Screen screen,
			final BufferedImage background) {
		backBufferGraphics.drawImage(background, 0, 0, screen.getWidth(),
				screen.getHeight(), null);
	}

	/**
	 * Draws the scrolling stars behind the main menu. Call it right after
	 * initDrawing so everything else is drawn on top.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param starfield
	 *            Stars to draw.
	 */
	public void drawStarfield(final Screen screen, final Starfield starfield) {
		// Dark nebula, enlarged without smoothing so it stays blocky.
		backBufferGraphics.drawImage(starfield.getNebula(), 0, 0,
				starfield.getNebula().getWidth() * starfield.getNebulaPixel(),
				starfield.getNebula().getHeight() * starfield.getNebulaPixel(),
				null);

		// Planets sit on the nebula, behind the stars.
		for (screen.Planet planet : starfield.getPlanets())
			backBufferGraphics.drawImage(planet.getFrame(), planet.getX(),
					planet.getY(), null);

		// Twinkling stars: a centre dot with four arms that grow and shrink.
		// The outer part of a long arm is dotted, like the template.
		int u = starfield.getStarPixel();
		for (int i = 0; i < starfield.getCount(); i++) {
			int cx = starfield.getX(i);
			int cy = starfield.getY(i);
			int arm = starfield.getArm(i);
			backBufferGraphics.setColor(starfield.getColor(i));
			backBufferGraphics.fillRect(cx, cy, u, u);
			for (int d = 1; d <= arm; d++) {
				if (d > 2 && d % 2 == 1)
					continue;
				backBufferGraphics.fillRect(cx + d * u, cy, u, u);
				backBufferGraphics.fillRect(cx - d * u, cy, u, u);
				backBufferGraphics.fillRect(cx, cy + d * u, u, u);
				backBufferGraphics.fillRect(cx, cy - d * u, u, u);
			}
		}
	}

	/**
	 * Draws the title of a screen reached from the main menu, in the same
	 * colour and place on every screen. Sets its own colour, so it does not
	 * depend on what was drawn before it.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param title
	 *            Title to draw.
	 */
	public void drawScreenTitle(final Screen screen, final String title) {
		backBufferGraphics.setColor(Color.GREEN);
		drawCenteredBigString(screen, title, screen.getHeight() / 8);
	}

	/**
	 * Draws game results.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param score
	 *            Score obtained.
	 * @param livesRemaining
	 *            Lives remaining when finished.
	 * @param shipsDestroyed
	 *            Total ships destroyed.
	 * @param accuracy
	 *            Total accuracy.
	 * @param isNewRecord
	 *            If the score is a new high score.
	 */
	public void drawResults(final Screen screen, final int score,
							final int livesRemaining, final int shipsDestroyed,
							final float accuracy, final boolean isNewRecord) {
		String scoreString = String.format("score %04d", score);
		String livesRemainingString = "lives remaining " + livesRemaining;
		String shipsDestroyedString = "enemies destroyed " + shipsDestroyed;
		String accuracyString = String
				.format("accuracy %.2f%%", accuracy * 100);

		int height = isNewRecord ? 4 : 2;

		backBufferGraphics.setColor(Color.WHITE);
		drawCenteredRegularString(screen, scoreString, screen.getHeight()
				/ height);
		drawCenteredRegularString(screen, livesRemainingString,
				screen.getHeight() / height + fontRegularMetrics.getHeight()
						* 2);
		drawCenteredRegularString(screen, shipsDestroyedString,
				screen.getHeight() / height + fontRegularMetrics.getHeight()
						* 4);
		drawCenteredRegularString(screen, accuracyString, screen.getHeight()
				/ height + fontRegularMetrics.getHeight() * 6);
	}

	/**
	 * Draws the new-record message on the game over screen (GOG-158). The
	 * score is saved under the profile's name, so there is no name to
	 * type any more.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param name
	 *            Profile name the record was saved under.
	 */
	public void drawRecordSaved(final Screen screen, final String name) {
		backBufferGraphics.setColor(Color.GREEN);
		drawCenteredRegularString(screen, "New Record!", screen.getHeight()
				/ 4 + fontRegularMetrics.getHeight() * 10);
		backBufferGraphics.setColor(Color.WHITE);
		drawCenteredRegularString(screen, "Saved for " + name,
				screen.getHeight() / 4 + fontRegularMetrics.getHeight() * 12);
	}

	/**
	 * Draws basic content of game over screen.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param acceptsInput
	 *            If the screen accepts input.
	 * @param isNewRecord
	 *            If the score is a new high score.
	 */
	public void drawGameOver(final Screen screen, final boolean acceptsInput,
							 final boolean isNewRecord) {
		String gameOverString = "Game Over";
		String continueOrExitString =
				"Press Space to play again, Escape to exit";

		int height = isNewRecord ? 4 : 2;

		backBufferGraphics.setColor(Color.GREEN);
		drawCenteredBigString(screen, gameOverString, screen.getHeight()
				/ height - fontBigMetrics.getHeight() * 2);

		if (acceptsInput)
			backBufferGraphics.setColor(Color.GREEN);
		else
			backBufferGraphics.setColor(Color.GRAY);
		drawCenteredRegularString(screen, continueOrExitString,
				screen.getHeight() / 2 + fontRegularMetrics.getHeight() * 10);
	}

	/**
	 * Draws high score screen title and instructions.
	 *
	 * @param screen
	 *            Screen to draw on.
	 */
	public void drawHighScoreMenu(final Screen screen) {
		String highScoreString = "High Scores";
		String instructionsString = "Press Space to return";

		backBufferGraphics.setColor(Color.GREEN);
		drawCenteredBigString(screen, highScoreString, screen.getHeight() / 8);

		backBufferGraphics.setColor(Color.GRAY);
		drawCenteredRegularString(screen, instructionsString,
				screen.getHeight() / 5);
	}

	/**
	 * Draws high scores.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param highScores
	 *            List of high scores.
	 */
	public void drawHighScores(final Screen screen,
							   final List<Score> highScores) {
		backBufferGraphics.setColor(Color.WHITE);
		int i = 0;
		String scoreString = "";

		for (Score score : highScores) {
			scoreString = String.format("%s        %04d", score.getName(),
					score.getScore());
			drawCenteredRegularString(screen, scoreString, screen.getHeight()
					/ 4 + fontRegularMetrics.getHeight() * (i + 1) * 2);
			i++;
		}
	}

	/** Draws centered regular text, shrinking it only when needed to fit. */
	private void drawCenteredRegularStringFitted(final Screen screen,
			final String string, final int baseline, final int maxWidth,
			final Color color) {
		Font fitted = fontRegular;
		float size = (float) Math.floor(fontRegular.getSize2D());
		FontMetrics metrics = backBufferGraphics.getFontMetrics(fitted);
		while (metrics.stringWidth(string) > maxWidth && size > 7f) {
			size -= 1f;
			fitted = fontRegular.deriveFont(size);
			metrics = backBufferGraphics.getFontMetrics(fitted);
		}
		backBufferGraphics.setFont(fitted);
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawString(string,
				(screen.getWidth() - metrics.stringWidth(string)) / 2,
				baseline);
		backBufferGraphics.setFont(fontRegular);
	}

	/**
	 * Draws a centered string on regular font.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param string
	 *            String to draw.
	 * @param height
	 *            Height of the drawing.
	 */
	public void drawCenteredRegularString(final Screen screen,
										  final String string, final int height) {
		backBufferGraphics.setFont(fontRegular);
		backBufferGraphics.drawString(string, screen.getWidth() / 2
				- fontRegularMetrics.stringWidth(string) / 2, height);
	}

	/**
	 * Draws regular text centred horizontally, in a given colour.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param string
	 *            Text to draw.
	 * @param height
	 *            Baseline of the text.
	 * @param color
	 *            Text colour.
	 */
	public void drawCenteredRegularString(final Screen screen,
			final String string, final int height, final Color color) {
		backBufferGraphics.setColor(color);
		drawCenteredRegularString(screen, string, height);
	}

	/**
	 * Draws a centered string on big font.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param string
	 *            String to draw.
	 * @param height
	 *            Height of the drawing.
	 */
	public void drawCenteredBigString(final Screen screen, final String string,
									  final int height) {
		backBufferGraphics.setFont(fontBig);
		backBufferGraphics.drawString(string, screen.getWidth() / 2
				- fontBigMetrics.stringWidth(string) / 2, height);
	}

	/**
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 * Draws an entity shrunk around its center and faded, used when enemies
	 * disappear on game over.
	 *
	 * @param entity
	 *            Entity to be drawn.
	 * @param scale
	 *            Size of the entity, from 0 (gone) to 1 (normal size).
	 */
	public void drawEntityShrunk(final Entity entity, final double scale) {
		if (scale <= 0)
			return;
		boolean[][] image = spriteMap.get(entity.getSpriteType());
		Color color = entity.getColor();
		int alpha = (int) (255 * Math.min(1, scale));

		double centerX = entity.getPositionX() + entity.getWidth() / 2.0;
		double centerY = entity.getPositionY() + entity.getHeight() / 2.0;
		int pixelSize = Math.max(1, (int) Math.round(2 * scale));

		backBufferGraphics.setColor(new Color(color.getRed(),
				color.getGreen(), color.getBlue(), alpha));
		for (int i = 0; i < image.length; i++)
			for (int j = 0; j < image[i].length; j++)
				if (image[i][j])
					backBufferGraphics.fillRect(
							(int) (centerX + (i * 2 - entity.getWidth()
									/ 2.0) * scale),
							(int) (centerY + (j * 2 - entity.getHeight()
									/ 2.0) * scale),
							pixelSize, pixelSize);
	}

	/**
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 * Draws the game over banner shown on the game screen, typed out up to
	 * the given number of characters. The text stays centered as a whole so
	 * letters do not shift while typing.
	 *
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param text
	 *            Full banner text.
	 * @param visibleChars
	 *            Number of characters typed so far.
	 */
	public void drawGameOverBanner(final Screen screen, final String text,
								   final int visibleChars) {
		backBufferGraphics.setColor(Color.GREEN);
		backBufferGraphics.setFont(fontBig);
		backBufferGraphics.drawString(
				text.substring(0, Math.min(visibleChars, text.length())),
				screen.getWidth() / 2 - fontBigMetrics.stringWidth(text) / 2,
				screen.getHeight() / 2);
	}

	/**
	 * Covers the screen with a translucent black layer, used to fade out.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param alpha
	 *            Opacity of the layer, from 0 (clear) to 255 (black).
	 */
	public void drawFadeOverlay(final Screen screen, final int alpha) {
		backBufferGraphics.setColor(new Color(0, 0, 0,
				Math.max(0, Math.min(255, alpha))));
		backBufferGraphics.fillRect(0, 0, screen.getWidth(),
				screen.getHeight());
	}

	/**
	 * Draws the end-of-Act-1 black hole (GoG, GOG-74): a black core with a
	 * glowing rim and spinning spiral arms made of square pixels, so it
	 * matches the sprites. Colours: earth-magma arms fading to earth-cloud
	 * near the core.
	 *
	 * @param centerX
	 *            Centre of the hole.
	 * @param centerY
	 *            Centre of the hole.
	 * @param radius
	 *            Radius of the black core; nothing is drawn at 0.
	 * @param spin
	 *            Swirl angle, in radians.
	 */
	public void drawBlackHole(final int centerX, final int centerY,
			final int radius, final double spin) {
		if (radius <= 0)
			return;
		final int arms = 4;
		final int dotsPerArm = 14;
		final int dot = 3;
		for (int arm = 0; arm < arms; arm++) {
			for (int i = 0; i < dotsPerArm; i++) {
				double t = i / (double) (dotsPerArm - 1);
				// Arms curl inwards: further out, further behind the spin.
				double angle = spin + arm * 2 * Math.PI / arms - t * 2.4;
				double distance = radius * (1.0 + 1.6 * t);
				int x = (int) Math.round(centerX + Math.cos(angle) * distance);
				int y = (int) Math.round(centerY + Math.sin(angle) * distance
						* 0.8);
				int alpha = (int) Math.round(255 * (1 - t * 0.85));
				Color mix = blend(new Color(0xEEF3F7), new Color(0xFF6A3D), t);
				backBufferGraphics.setColor(new Color(mix.getRed(),
						mix.getGreen(), mix.getBlue(), alpha));
				backBufferGraphics.fillRect(x - dot / 2, y - dot / 2, dot, dot);
			}
		}
		// Glowing rim, then the black core over the inner ends of the arms.
		backBufferGraphics.setColor(new Color(0xFF6A3D));
		backBufferGraphics.fillOval(centerX - radius - 2, centerY - radius - 2,
				radius * 2 + 4, radius * 2 + 4);
		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics.fillOval(centerX - radius, centerY - radius,
				radius * 2, radius * 2);
	}

	/** @return Colour between a (t = 0) and b (t = 1). */
	private static Color blend(final Color a, final Color b, final double t) {
		return new Color(
				(int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
				(int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
				(int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}

	/**
	 * Countdown to game start.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param level
	 *            Game difficulty level.
	 * @param number
	 *            Countdown number.
	 * @param bonusLife
	 *            Checks if a bonus life is received.
	 */
	public void drawCountDown(final Screen screen, final int level,
							  final int number, final boolean bonusLife) {
		int rectWidth = screen.getWidth();
		int rectHeight = screen.getHeight() / 6;
		backBufferGraphics.setColor(Color.BLACK);
		backBufferGraphics.fillRect(0, screen.getHeight() / 2 - rectHeight / 2,
				rectWidth, rectHeight);
		backBufferGraphics.setColor(Color.GREEN);
		// Endless calls its levels waves (GOG-138).
		String title = (EndlessMode.isEnabled() ? "Wave " : "Level ") + level;
		if (number >= 4)
			if (!bonusLife) {
				drawCenteredBigString(screen, title,
						screen.getHeight() / 2
								+ fontBigMetrics.getHeight() / 3);
			} else {
				drawCenteredBigString(screen, title
								+ " - Bonus life!",
						screen.getHeight() / 2
								+ fontBigMetrics.getHeight() / 3);
			}
		else if (number != 0)
			drawCenteredBigString(screen, Integer.toString(number),
					screen.getHeight() / 2 + fontBigMetrics.getHeight() / 3);
		else
			drawCenteredBigString(screen, "GO!", screen.getHeight() / 2
					+ fontBigMetrics.getHeight() / 3);
	}

	/**
	 * Draws a centered row of text in the menu style, as enabled. See the
	 * five-argument version.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param string
	 *            Text to draw.
	 * @param height
	 *            Height of the drawing.
	 * @param selected
	 *            Whether the row is currently selected.
	 */
	public void drawMenuRow(final Screen screen, final String string,
			final int height, final boolean selected) {
		drawMenuRow(screen, string, height, selected, true);
	}

	/**
	 * Draws a centered row of text in the menu style shared by every screen,
	 * the main menu included: the selected row is green, in the larger font
	 * and between "> <" markers; a disabled row is dark grey; any other row
	 * is white.
	 *
	 * @param screen
	 *            Screen to draw on.
	 * @param string
	 *            Text to draw.
	 * @param height
	 *            Height of the drawing.
	 * @param selected
	 *            Whether the row is currently selected.
	 * @param enabled
	 *            Whether the row can be chosen.
	 */
	public void drawMenuRow(final Screen screen, final String string,
			final int height, final boolean selected,
			final boolean enabled) {
		if (selected) {
			String text = "> " + string + " <";
			backBufferGraphics.setColor(enabled ? Color.GREEN : Color.GRAY);
			backBufferGraphics.setFont(fontSelected);
			backBufferGraphics.drawString(text,
					(screen.getWidth()
							- fontSelectedMetrics.stringWidth(text)) / 2,
					height);
		} else {
			backBufferGraphics.setColor(
					enabled ? Color.WHITE : Color.GRAY);
			drawCenteredRegularString(screen, string, height);
		}
	}
	/**
	 * Draws the damage dim overlay when the player is hit.
	 *AUTHORED BY: VFX TEAM (Effection)
	 *Any further inquiries please contact us.
	 * @param screen
	 *            Screen to draw on.
	 * @param effect
	 *            Dim effect to draw.
	 */
	public void drawDamageDim(final Screen screen,
							  final DamageDimEffect effect) {
		if (effect != null)
			effect.draw(backBufferGraphics, screen.getWidth(),
					screen.getHeight());
	}

	/**
	 * Draws the comet trail behind a player bullet.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param bullet Player bullet.
	 */
	public void drawBulletTrail(final Entity bullet) {
		if (bullet != null)
			BulletTrail.draw(backBufferGraphics, bullet.getPositionX(),
					bullet.getPositionY(), bullet.getWidth(),
					bullet.getHeight());
	}

	/**
	 * Draws the Lightning Chain kill effect.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param effect
	 *            Effect to draw.
	 */
	public void drawLightningChain(final LightningChain effect) {
		if (effect != null)
			effect.draw(backBufferGraphics);
	}

	/**
	 * Draws the low-health glitch effect.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *Any further inquiries please contact us.
	 *
	 * @param screen Screen to draw on.
	 * @param effect Glitch effect to draw.
	 */
	public void drawGlitch(final Screen screen, final GlitchEffect effect) {
		if (effect != null)
			effect.draw(backBuffer, backBufferGraphics);
	}


	/**
	 * Draws the points shown when enemies are destroyed.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 *
	 * @param screen Screen to draw on.
	 * @param effect Points effect to draw.
	 */
	public void drawPointsEffect(final Screen screen,
								 final PointsEffect effect) {
		if (effect != null)
			effect.draw(backBufferGraphics, screen.getWidth(), fontRegular);
	}

	/**
	 * Draws the Warp In effect while the ship beams in.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param warpIn Warp In effect, may be null.
	 * @param ship   Player ship.
	 * @param color  Ship colour this frame.
	 * @param topY   Top of the play area.
	 */
	public void drawWarpIn(final WarpIn warpIn, final Ship ship,
			final Color color, final int topY) {
		if (warpIn != null)
			warpIn.draw((Graphics2D) backBufferGraphics,
					spriteMap.get(ship.getIdleSprite()), ship,
					color, topY);
	}

	/**
	 * Draws the looping Warp In preview for the shop.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param shipSprite Sprite of the selected ship.
	 * @param color      Colour of the selected skin.
	 * @param centerX    Centre of the preview.
	 * @param top        Top of the preview.
	 */
	public void drawWarpInPreview(final SpriteType shipSprite,
			final Color color, final int centerX, final int top) {
		WarpIn.drawPreview((Graphics2D) backBufferGraphics,
				spriteMap.get(shipSprite), color, centerX, top, 50);
	}

	/** Point size of the small text used in the shop and Customize panels. */
	private static final float SMALL_FONT_SIZE = 8f;
	/** Small version of the regular game font, made on first use. */
	private static Font fontSmall;

	/**
	 * @return Small version of the regular game font.
	 */
	private static Font smallFont() {
		if (fontSmall == null
				|| !fontSmall.getFamily().equals(fontRegular.getFamily()))
			fontSmall = fontRegular.deriveFont(SMALL_FONT_SIZE);
		return fontSmall;
	}

	/**
	 * Draws a filled rectangle, e.g. a highlighted tab or row.
	 *
	 * @param positionX Horizontal position of the left edge.
	 * @param positionY Vertical position of the top edge.
	 * @param width     Width of the box.
	 * @param height    Height of the box.
	 * @param color     Fill colour.
	 */
	public void fillBox(final int positionX, final int positionY,
						final int width, final int height, final Color color) {
		backBufferGraphics.setColor(color);
		backBufferGraphics.fillRect(positionX, positionY, width, height);
	}

	/**
	 * Draws part of a picture into a box on screen, scaled, keeping hard
	 * pixel edges (endless sector layers, GOG-137).
	 *
	 * @param image Picture to draw; nothing is drawn if null.
	 * @param dx1   Left edge on screen.
	 * @param dy1   Top edge on screen.
	 * @param dx2   Right edge on screen.
	 * @param dy2   Bottom edge on screen.
	 * @param sx1   Left edge in the picture.
	 * @param sy1   Top edge in the picture.
	 * @param sx2   Right edge in the picture.
	 * @param sy2   Bottom edge in the picture.
	 */
	public void drawImageRegion(final BufferedImage image, final int dx1,
			final int dy1, final int dx2, final int dy2, final int sx1,
			final int sy1, final int sx2, final int sy2) {
		if (image == null)
			return;
		backBufferGraphics.drawImage(image, dx1, dy1, dx2, dy2, sx1, sy1, sx2,
				sy2, null);
	}

	/**
	 * Draws a picture scaled to a box, keeping hard pixel edges
	 * (shard icons, GOG-51).
	 *
	 * @param image     Picture to draw; nothing is drawn if null.
	 * @param positionX Horizontal position of the left edge.
	 * @param positionY Vertical position of the top edge.
	 * @param width     Width on screen.
	 * @param height    Height on screen.
	 */
	public void drawImage(final BufferedImage image, final int positionX,
						  final int positionY, final int width, final int height) {
		if (image == null)
			return;
		backBufferGraphics.drawImage(image, positionX, positionY, width,
				height, null);
	}

	/**
	 * Measures text in the regular font, for centring and right-aligning.
	 *
	 * @param string Text to measure.
	 * @return Width in pixels; an estimate before the first frame is drawn.
	 */
	public int getRegularStringWidth(final String string) {
		if (fontRegularMetrics == null)
			return string.length() * 10;
		return fontRegularMetrics.stringWidth(string);
	}

	/**
	 * Draws small text at an exact position, left aligned.
	 *
	 * @param string    Text to draw.
	 * @param positionX Horizontal position of the left edge.
	 * @param positionY Vertical position of the baseline.
	 * @param color     Colour of the text.
	 */
	public void drawSmallString(final String string, final int positionX,
								final int positionY, final Color color) {
		backBufferGraphics.setFont(smallFont());
		backBufferGraphics.setColor(color);
		backBufferGraphics.drawString(string, positionX, positionY);
	}

	/**
	 * Measures text in the small font.
	 *
	 * @param string Text to measure.
	 * @return Width in pixels; an estimate before the first frame is drawn.
	 */
	public int getSmallStringWidth(final String string) {
		if (backBufferGraphics == null)
			return string.length() * 7;
		return backBufferGraphics.getFontMetrics(smallFont())
				.stringWidth(string);
	}

	/**
	 * @return Distance between two lines of small text, in pixels.
	 */
	public int getSmallLineHeight() {
		if (backBufferGraphics == null)
			return 12;
		return backBufferGraphics.getFontMetrics(smallFont()).getHeight()
				+ 2;
	}

	/**
	 * Draws a coin or diamond icon in the same colours as the balance HUD.
	 *
	 * @param positionX Horizontal position of the left edge.
	 * @param baseline  Baseline of the text the icon sits next to.
	 * @param diamond   true for a diamond, false for a coin.
	 * @param size      Icon size in pixels.
	 */
	public void drawCurrencyIcon(final int positionX, final int baseline,
								 final boolean diamond, final int size) {
		int top = baseline - size + 1;
		if (diamond) {
			int[] xPoints = { positionX + size / 2, positionX + size,
					positionX + size / 2, positionX };
			int[] yPoints = { top, top + size / 2, top + size,
					top + size / 2 };
			backBufferGraphics.setColor(Color.CYAN);
			backBufferGraphics.fillPolygon(xPoints, yPoints, 4);
		} else {
			backBufferGraphics.setColor(Color.YELLOW);
			backBufferGraphics.fillOval(positionX, top, size, size);
		}
	}

	/**
	 * Draws a sprite with square pixels of any size, for big previews.
	 *
	 * @param spriteType Sprite to draw.
	 * @param positionX  Horizontal position of the left edge.
	 * @param positionY  Vertical position of the top edge.
	 * @param pixelSize  Size of one sprite pixel on screen (2 = in game).
	 * @param color      Colour of the filled pixels.
	 */
	public void drawSpriteScaled(final SpriteType spriteType,
								 final int positionX, final int positionY, final int pixelSize,
								 final Color color) {
		boolean[][] image = spriteMap.get(spriteType);
		if (image == null)
			return;
		backBufferGraphics.setColor(color);
		for (int i = 0; i < image.length; i++)
			for (int j = 0; j < image[i].length; j++)
				if (image[i][j])
					backBufferGraphics.fillRect(positionX + i * pixelSize,
							positionY + j * pixelSize, pixelSize, pixelSize);
	}

	/**
	 * @param spriteType Sprite to measure.
	 * @return Sprite width and height in sprite pixels, {0, 0} if unknown.
	 */
	public int[] getSpriteSize(final SpriteType spriteType) {
		boolean[][] image = spriteMap == null ? null
				: spriteMap.get(spriteType);
		if (image == null || image.length == 0)
			return new int[] { 0, 0 };
		return new int[] { image.length, image[0].length };
	}
}
