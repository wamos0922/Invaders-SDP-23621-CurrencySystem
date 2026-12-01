package screen;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

import engine.Core;
import engine.DrawManager.SpriteType;
import engine.ItemLoadout;
import engine.PurchaseManager;
import entity.Ship.ShipType;
import shop.Currency;
import shop.ShopCatalog;
import shop.ShopCategory;
import shop.ShopItem;
import shop.ShapeSkin;
import shop.Skin;

/**
 * Implements the ship select screen, shown as "Customize" in the menu.
 * The page is a hangar (UI redesign): the ships float as cards at the top,
 * with tabs for what can be equipped below them (Look, Skin, Effect,
 * Items), a SKILL TREE bar and a grid of choices for the open tab.
 * The ship goes through Core.setSelectedShipType() (Mantis), looks and
 * skins through {@link PurchaseManager}. Locked choices can be looked at
 * but not used, and point to the shop. ITEMS opens the item loadouts
 * (GOG-50), SKILL TREE the browsed ship's skill tree (GOG-51).
 * Bought shop effects (VFX team) are switched on or off one by one in the
 * Effect tab; any number can be on, and the ones that are on play in the
 * preview under the effect tiles.
 */
public class ShipSelectScreen extends Screen {

	/** Parts of the page the cursor moves between, top to bottom. */
	enum Focus {
		/** The ship cards. */
		SHIP,
		/** The section tabs. */
		TABS,
		/** The SKILL TREE bar. */
		SKILL_TREE,
		/** The tiles of the open tab. */
		GRID
	}

	/** Tabs under the ship cards, one per thing to equip. */
	enum Section {
		/** Look (shape) of the browsed ship, from the three of its type (A1). */
		LOOK("Look"),
		/** Ship colour, for every ship. */
		SKIN("Skin"),
		/**
		 * Shop effects, switched on/off one by one; any number can be on.
		 * AUTHORED BY: VFX TEAM (Effection)
		 */
		EFFECT("Effect"),
		/** Item loadouts (GOG-50), edited on the Items page. */
		ITEMS("Items");

		/** Label on the tab. */
		private final String label;

		Section(final String label) {
			this.label = label;
		}

		/** @return Label on the tab. */
		String getLabel() {
			return this.label;
		}
	}

	/** Picture behind the page, in res/backgrounds/menu. */
	static final String BACKGROUND = "hangar.png";
	/** How much the picture is darkened (0-255). */
	static final int BACKGROUND_DIM = 80;
	/** Tiles in one row of the grid. */
	static final int COLUMNS = 4;
	/** Space between the screen edge and the tabs, bar and grid. */
	static final int MARGIN = 20;
	/** Top of the centre ship card. */
	static final int CARD_TOP = 78;
	/** Size of the centre ship card. */
	static final int CARD_WIDTH = 150;
	static final int CARD_HEIGHT = 130;
	/** Size of the two side cards (previous and next ship). */
	static final int SIDE_WIDTH = 116;
	static final int SIDE_HEIGHT = 100;
	/** Distance between the centres of two cards. */
	static final int CARD_STEP = 134;
	/** Size of the arrow buttons on the centre card. */
	static final int ARROW_SIZE = 22;
	/** Top and height of the tabs. */
	static final int TABS_TOP = 218;
	static final int TAB_HEIGHT = 26;
	/** Top and height of the SKILL TREE bar. */
	static final int BAR_TOP = 250;
	static final int BAR_HEIGHT = 26;
	/** Top of the first row of tiles; the grid title sits above it. */
	static final int GRID_TOP = 300;
	/** Height of a tile and space between tiles. */
	static final int TILE_HEIGHT = 54;
	static final int TILE_GAP = 6;
	/** Baseline of the status line under the grid. */
	static final int STATUS_Y = 458;

	/** Size of one sprite pixel on the centre card. */
	private static final int CARD_PIXEL = 3;
	/** Size of one sprite pixel on side cards and look tiles. */
	private static final int SMALL_PIXEL = 2;
	/** Size of the effect icons on their tiles. */
	private static final int ICON_SIZE = 24;
	/** Size of one sprite pixel of the ship while effects play. */
	private static final int EFFECT_PREVIEW_PIXEL = 3;
	/** Colour of locked choices. */
	private static final Color LOCKED = new Color(255, 90, 90);
	/** Colour of owned but unused choices. */
	private static final Color OWNED = new Color(49, 216, 255);
	/** Colour of unselected borders. */
	private static final Color BORDER = new Color(43, 51, 64);
	/** See-through fill of cards, tabs and tiles, so the hangar shows. */
	private static final Color PANEL = new Color(10, 12, 20, 150);
	/** Fill of the selected card, tab or tile. */
	private static final Color PANEL_SELECTED = new Color(6, 30, 12, 170);
	/** Dimmed text. */
	private static final Color DIM = new Color(138, 144, 153);
	/** Highest speed and fire rate among the ships, for the stat bars. */
	private static final double MAX_SPEED = maxSpeed();
	private static final double MAX_FIRE_RATE = maxFireRate();

	/** Tab shown last time, so coming back from Items or the skill tree keeps it. */
	private static Section lastSection = Section.SKIN;

	/** Keys watched for presses (not holds). */
	private final KeyPresses keys;
	/** Array of all available ship types. */
	private final ShipType[] availableShips = ShipType.values();
	/** All skins. */
	private final Skin[] availableSkins = Skin.values();
	/** Every effect sold in the shop. AUTHORED BY: VFX TEAM (Effection) */
	private final List<ShopItem> availableEffects =
			ShopCatalog.getByCategory(ShopCategory.EFFECT);

	/** Where the cursor is. */
	private Focus focus = Focus.SHIP;
	/** Open tab. */
	private Section section;
	/** Ship shown on the centre card, which may be locked. */
	private int shipIndex;
	/** Tile under the cursor in the grid. */
	private int tileIndex;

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
	public ShipSelectScreen(final int width, final int height, final int fps) {
		super(width, height, fps);
		this.returnCode = 1; // Default return to main menu
		this.keys = new KeyPresses(this.inputManager, KeyEvent.VK_LEFT,
				KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
				KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S,
				KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE);
		// Open on the ship chosen last time instead of always the first one.
		this.shipIndex = Core.getSelectedShipType().ordinal();
		this.section = lastSection;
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
		this.keys.startFrame();
		if (this.inputDelay.checkFinished()) {
			handleKeys();
			handleMouse();
		}
		this.keys.endFrame();
		draw();
	}

	// --- Input ---

	private void handleKeys() {
		boolean confirm = this.keys.pressed(KeyEvent.VK_SPACE)
				|| this.keys.pressed(KeyEvent.VK_ENTER);
		int dx = this.keys.pressed(KeyEvent.VK_LEFT)
				|| this.keys.pressed(KeyEvent.VK_A) ? -1
				: this.keys.pressed(KeyEvent.VK_RIGHT)
				|| this.keys.pressed(KeyEvent.VK_D) ? 1 : 0;
		int dy = this.keys.pressed(KeyEvent.VK_UP)
				|| this.keys.pressed(KeyEvent.VK_W) ? -1
				: this.keys.pressed(KeyEvent.VK_DOWN)
				|| this.keys.pressed(KeyEvent.VK_S) ? 1 : 0;
		if (this.keys.pressed(KeyEvent.VK_ESCAPE)) {
			if (this.focus == Focus.GRID)
				this.focus = Focus.TABS;
			else
				this.isRunning = false;
		} else if (confirm) {
			confirm();
		} else if (dx != 0) {
			moveSideways(dx);
		} else if (dy != 0) {
			moveVertically(dy);
		}
	}

	/** Space or enter: what it does depends on where the cursor is. */
	private void confirm() {
		switch (this.focus) {
			case SHIP:
				this.focus = Focus.TABS;
				break;
			case TABS:
				if (this.section == Section.ITEMS)
					openItems();
				else
					enterGrid();
				break;
			case SKILL_TREE:
				openSkillTree();
				break;
			default:
				useTile(this.tileIndex);
				break;
		}
	}

	private void moveSideways(final int step) {
		switch (this.focus) {
			case SHIP:
				changeShip(step);
				break;
			case TABS:
				Section[] all = Section.values();
				openSection(all[Math.floorMod(this.section.ordinal() + step,
						all.length)]);
				break;
			case GRID:
				this.tileIndex = moveInGrid(this.tileIndex, tileCount(),
						step, 0);
				break;
			default:
				break;
		}
	}

	private void moveVertically(final int step) {
		if (this.focus == Focus.GRID) {
			int next = moveInGrid(this.tileIndex, tileCount(), 0, step);
			if (next >= 0) {
				this.tileIndex = next;
				return;
			}
			if (step < 0)
				this.focus = Focus.SKILL_TREE;
			return;
		}
		Focus[] all = Focus.values();
		int next = Math.max(0, Math.min(all.length - 1,
				this.focus.ordinal() + step));
		if (all[next] == Focus.GRID)
			enterGrid();
		else
			this.focus = all[next];
	}

	/**
	 * Moves the cursor in a grid of {@link #COLUMNS} tiles per row.
	 *
	 * @param index
	 *            Tile under the cursor.
	 * @param count
	 *            Number of tiles.
	 * @param dx
	 *            -1 left, 1 right (wraps around the whole grid).
	 * @param dy
	 *            -1 up, 1 down.
	 * @return New tile, or -1 when moving up from the first row.
	 */
	static int moveInGrid(final int index, final int count, final int dx,
			final int dy) {
		if (count <= 0)
			return dy < 0 ? -1 : 0;
		if (dx != 0)
			return Math.floorMod(index + dx, count);
		int next = index + dy * COLUMNS;
		if (next < 0)
			return -1;
		if (next >= count)
			return index;
		return next;
	}

	/** Clicking a card, tab, the bar or a tile acts on it. */
	private void handleMouse() {
		if (!this.keys.clicked())
			return;
		int x = this.keys.mouseX();
		int y = this.keys.mouseY();
		if (arrowArea(-1).contains(x, y) || sideCardArea(-1).contains(x, y)) {
			this.focus = Focus.SHIP;
			changeShip(-1);
		} else if (arrowArea(1).contains(x, y)
				|| sideCardArea(1).contains(x, y)) {
			this.focus = Focus.SHIP;
			changeShip(1);
		} else if (centreCardArea().contains(x, y)) {
			this.focus = Focus.SHIP;
		} else if (barArea().contains(x, y)) {
			this.focus = Focus.SKILL_TREE;
			openSkillTree();
		} else {
			for (Section each : Section.values())
				if (tabArea(this.width, each).contains(x, y)) {
					this.focus = Focus.TABS;
					if (each == Section.ITEMS && this.section == each)
						openItems();
					openSection(each);
					return;
				}
			if (this.section == Section.ITEMS) {
				// The loadout tiles open the Items page.
				for (int i = 0; i < loadoutTileCount(); i++)
					if (tileArea(this.width, i).contains(x, y)) {
						openItems();
						return;
					}
				return;
			}
			for (int i = 0; i < tileCount(); i++)
				if (tileArea(this.width, i).contains(x, y)) {
					this.focus = Focus.GRID;
					this.tileIndex = i;
					useTile(i);
					return;
				}
		}
	}

	// --- Actions ---

	/**
	 * Shows the next or previous ship, and uses it right away when it is
	 * unlocked.
	 *
	 * @param step
	 *            1 for next, -1 for previous.
	 */
	private void changeShip(final int step) {
		this.shipIndex = Math.floorMod(this.shipIndex + step,
				this.availableShips.length);
		ShipType ship = browsedShip();
		if (PurchaseManager.getInstance().isShipUnlocked(ship)) {
			// Remember the choice for the menu and the game (Mantis).
			Core.setSelectedShipType(ship);
			this.logger.info("Ship selected: " + ship);
		}
		if (this.section == Section.LOOK)
			this.tileIndex = Math.min(this.tileIndex, tileCount() - 1);
	}

	private void openSection(final Section next) {
		this.section = next;
		lastSection = next;
		this.tileIndex = equippedTile();
	}

	/** Moves the cursor into the grid, on the tile in use. */
	private void enterGrid() {
		if (this.section == Section.ITEMS) {
			this.focus = Focus.SKILL_TREE;
			return;
		}
		this.focus = Focus.GRID;
		this.tileIndex = equippedTile();
	}

	/**
	 * Uses a tile: equips a look or skin, or switches an effect on or off.
	 * Locked tiles do nothing; the status line says where to get them.
	 */
	private void useTile(final int index) {
		if (this.section != Section.ITEMS && !isTileUnlocked(index))
			return;
		PurchaseManager purchases = PurchaseManager.getInstance();
		switch (this.section) {
			case LOOK:
				ShapeSkin shape = lookAt(index);
				if (purchases.selectShape(browsedShip(), shape))
					this.logger.info("Ship look selected: " + (shape == null
							? "original" : shape.name()));
				break;
			case SKIN:
				purchases.selectSkin(this.availableSkins[index]);
				break;
			case EFFECT:
				// AUTHORED BY: VFX TEAM (Effection)
				purchases.toggleEffect(this.availableEffects.get(index));
				break;
			default:
				openItems();
				break;
		}
	}

	/**
	 * Opens the skill tree on the ship shown on the centre card (GOG-51).
	 */
	private void openSkillTree() {
		SkillTreeScreen.openOn(browsedShip());
		this.returnCode = SkillTreeScreen.CODE;
		this.isRunning = false;
	}

	/** Opens the Items page (GOG-50). */
	private void openItems() {
		lastSection = Section.ITEMS;
		this.returnCode = ItemsScreen.CODE;
		this.isRunning = false;
	}

	// --- State ---

	private ShipType browsedShip() {
		return this.availableShips[this.shipIndex];
	}

	/** @return Looks of the browsed ship, not counting its original one. */
	private List<ShapeSkin> browsableShapes() {
		return ShapeSkin.forShip(browsedShip());
	}

	/** @return Look of a Look tile; tile 0 (null) is the original one. */
	private ShapeSkin lookAt(final int index) {
		List<ShapeSkin> shapes = browsableShapes();
		return index <= 0 || index > shapes.size() ? null
				: shapes.get(index - 1);
	}

	/** @return Number of tiles in the open tab. */
	private int tileCount() {
		switch (this.section) {
			case LOOK:
				return browsableShapes().size() + 1;
			case SKIN:
				return this.availableSkins.length;
			case EFFECT:
				return this.availableEffects.size();
			default:
				return 0;
		}
	}

	/** @return Number of slot tiles in the ITEMS tab (all modes). */
	static int loadoutTileCount() {
		int count = 0;
		for (ItemLoadout.Mode mode : ItemLoadout.Mode.values())
			count += mode.getSlots();
		return count;
	}

	/** @return Tile of the look or skin in use (first tile otherwise). */
	private int equippedTile() {
		PurchaseManager purchases = PurchaseManager.getInstance();
		switch (this.section) {
			case LOOK:
				ShapeSkin worn = purchases.getSelectedShape(browsedShip());
				return worn == null ? 0 : browsableShapes().indexOf(worn) + 1;
			case SKIN:
				return purchases.getSelectedSkin().ordinal();
			default:
				return 0;
		}
	}

	/** @return True if a tile of the open tab can be used. */
	private boolean isTileUnlocked(final int index) {
		PurchaseManager purchases = PurchaseManager.getInstance();
		switch (this.section) {
			case LOOK:
				// A locked ship's looks can't be worn yet, not even the original.
				if (!purchases.isShipUnlocked(browsedShip()))
					return false;
				return lookAt(index) == null
						|| purchases.isShapeUnlocked(lookAt(index));
			case SKIN:
				return purchases.isSkinUnlocked(this.availableSkins[index]);
			case EFFECT:
				return purchases.isOwned(this.availableEffects.get(index));
			default:
				return true;
		}
	}

	/** @return True if a tile of the open tab is in use (or switched on). */
	private boolean isTileInUse(final int index) {
		if (this.section == Section.EFFECT)
			return PurchaseManager.getInstance().isEffectOn(
					this.availableEffects.get(index));
		if (this.section == Section.LOOK && !PurchaseManager.getInstance()
				.isShipUnlocked(browsedShip()))
			return false;
		return isTileUnlocked(index) && index == equippedTile();
	}

	/** @return Shop entry that unlocks a tile of the open tab, or null. */
	private ShopItem tileEntry(final int index) {
		switch (this.section) {
			case LOOK:
				return lookAt(index) == null ? null : ShopCatalog.findByRef(
						ShopCategory.SHAPE, lookAt(index).name());
			case SKIN:
				return ShopCatalog.findByRef(ShopCategory.SKIN,
						this.availableSkins[index].name());
			case EFFECT:
				return this.availableEffects.get(index);
			default:
				return null;
		}
	}

	/** @return Name on a tile of the open tab. */
	private String tileName(final int index) {
		switch (this.section) {
			case LOOK:
				return lookAt(index) == null ? "Original"
						: lookAt(index).getDisplayName();
			case SKIN:
				return this.availableSkins[index].getDisplayName();
			default:
				return this.availableEffects.get(index).getName();
		}
	}

	// --- Layout ---

	/** @return Area of the centre ship card. */
	Rectangle centreCardArea() {
		return new Rectangle(this.width / 2 - CARD_WIDTH / 2, CARD_TOP,
				CARD_WIDTH, CARD_HEIGHT);
	}

	/** @return Area of the side card left (-1) or right (1) of the centre. */
	Rectangle sideCardArea(final int side) {
		int centreX = this.width / 2 + side * CARD_STEP;
		return new Rectangle(centreX - SIDE_WIDTH / 2,
				CARD_TOP + (CARD_HEIGHT - SIDE_HEIGHT) / 2, SIDE_WIDTH,
				SIDE_HEIGHT);
	}

	/** @return Arrow button on the left (-1) or right (1) of the centre card. */
	Rectangle arrowArea(final int side) {
		Rectangle card = centreCardArea();
		int x = side < 0 ? card.x - ARROW_SIZE / 2
				: card.x + card.width - ARROW_SIZE / 2;
		return new Rectangle(x, card.y + card.height / 2 - ARROW_SIZE / 2,
				ARROW_SIZE, ARROW_SIZE);
	}

	/** @return Area of a tab. */
	static Rectangle tabArea(final int width, final Section which) {
		int count = Section.values().length;
		int gap = 4;
		int tabWidth = (width - MARGIN * 2 - gap * (count - 1)) / count;
		return new Rectangle(MARGIN + which.ordinal() * (tabWidth + gap),
				TABS_TOP, tabWidth, TAB_HEIGHT);
	}

	/** @return Area of the SKILL TREE bar. */
	Rectangle barArea() {
		return new Rectangle(MARGIN, BAR_TOP, this.width - MARGIN * 2,
				BAR_HEIGHT);
	}

	/** @return Area of a tile, {@link #COLUMNS} per row. */
	static Rectangle tileArea(final int width, final int index) {
		int tileWidth = (width - MARGIN * 2 - TILE_GAP * (COLUMNS - 1))
				/ COLUMNS;
		return new Rectangle(MARGIN + index % COLUMNS * (tileWidth + TILE_GAP),
				GRID_TOP + index / COLUMNS * (TILE_HEIGHT + TILE_GAP),
				tileWidth, TILE_HEIGHT);
	}

	// --- Drawing ---

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		drawManager.initDrawing(this);
		MenuBackground.drawImage(drawManager, this,
				MenuBackground.art(BACKGROUND), BACKGROUND_DIM);

		drawManager.drawScreenTitle(this, MenuItem.SHIP_SELECT.getTitle());
		drawSideCard(-1);
		drawSideCard(1);
		drawCentreCard();
		drawArrow(-1);
		drawArrow(1);
		for (Section each : Section.values())
			drawTab(each);
		drawBar();
		if (this.section == Section.ITEMS)
			drawItemsSummary();
		else
			drawGrid();
		drawStatus();

		drawManager.drawKeyHints(this, hint());
		drawManager.completeDrawing(this);
	}

	/** @return Key hints for where the cursor is. */
	private String hint() {
		switch (this.focus) {
			case SHIP:
				return "left/right ship | down tabs | esc back";
			case TABS:
				return this.section == Section.ITEMS
						? "left/right tab | space open items | esc back"
						: "left/right tab | space choose | esc back";
			case SKILL_TREE:
				return "space open skill tree | up/down move | esc back";
			default:
				return this.section == Section.EFFECT
						? "arrows effect | space on/off | esc tabs"
						: "arrows choose | space equip | esc tabs";
		}
	}

	/** A see-through box with a border, green when selected. */
	private void drawPanel(final Rectangle area, final boolean selected,
			final Color border) {
		drawManager.fillBox(area.x, area.y, area.width, area.height,
				selected ? PANEL_SELECTED : PANEL);
		drawManager.drawBox(area.x, area.y, area.width, area.height, border);
	}

	/** @return Sprite of a ship in the look it wears. */
	private SpriteType wornSprite(final ShipType type) {
		ShapeSkin worn = PurchaseManager.getInstance().getSelectedShape(type);
		return worn == null ? type.getIdleSprite() : worn.getSprite();
	}

	/** @return Skin colour now, darkened when locked. */
	private Color skinColor(final boolean dim) {
		Skin skin = PurchaseManager.getInstance().getSelectedSkin();
		return shipColor(skin, System.currentTimeMillis(), dim);
	}

	/** Draws a sprite centred on a point. */
	private void drawSpriteCentred(final SpriteType sprite, final int centreX,
			final int centreY, final int pixel, final Color color) {
		int[] size = drawManager.getSpriteSize(sprite);
		drawManager.drawSpriteScaled(sprite, centreX - size[0] * pixel / 2,
				centreY - size[1] * pixel / 2, pixel, color);
	}

	/** Previous or next ship, smaller and dimmed. */
	private void drawSideCard(final int side) {
		Rectangle area = sideCardArea(side);
		ShipType type = this.availableShips[Math.floorMod(this.shipIndex
				+ side, this.availableShips.length)];
		drawPanel(area, false, BORDER);
		boolean unlocked = PurchaseManager.getInstance().isShipUnlocked(type);
		Color sprite = skinColor(true);
		drawSpriteCentred(wornSprite(type), area.x + area.width / 2,
				area.y + 40, SMALL_PIXEL, unlocked ? sprite
						: sprite.darker());
		// The name sits in the part of the card the arrow does not cover,
		// on two lines when it is too wide (e.g. TWO-WAY SHOT).
		Rectangle arrow = arrowArea(side);
		int left = side < 0 ? area.x + 4 : arrow.x + arrow.width + 4;
		int right = side < 0 ? arrow.x - 4 : area.x + area.width - 4;
		String name = ShopCatalog.shipName(type).toUpperCase();
		int space = name.lastIndexOf(' ');
		String[] lines = drawManager.getSmallStringWidth(name) <= right - left
				|| space < 0 ? new String[] { name }
				: new String[] { name.substring(0, space),
						name.substring(space + 1) };
		for (int i = 0; i < lines.length; i++)
			drawManager.drawSmallString(lines[i], (left + right) / 2
					- drawManager.getSmallStringWidth(lines[i]) / 2,
					area.y + 72 + i * 11, DIM);
	}

	/** The browsed ship: state, sprite, name and stats. */
	private void drawCentreCard() {
		Rectangle area = centreCardArea();
		ShipType type = browsedShip();
		PurchaseManager purchases = PurchaseManager.getInstance();
		boolean unlocked = purchases.isShipUnlocked(type);
		boolean equipped = unlocked && Core.getSelectedShipType() == type;
		boolean active = this.focus == Focus.SHIP;
		drawPanel(area, active, active ? Color.GREEN
				: unlocked ? new Color(31, 122, 46) : BORDER);

		String tag = equipped ? "EQUIPPED" : unlocked ? "OWNED"
				: "LOCKED - SHOP";
		Color tagColor = equipped ? Color.GREEN : unlocked ? OWNED : LOCKED;
		drawManager.drawSmallString(tag, area.x + area.width / 2
				- drawManager.getSmallStringWidth(tag) / 2, area.y + 16,
				tagColor);
		drawSpriteCentred(wornSprite(type), area.x + area.width / 2,
				area.y + 40, CARD_PIXEL, skinColor(!unlocked));
		String name = ShopCatalog.shipName(type).toUpperCase();
		drawManager.drawRegularString(name, area.x + area.width / 2
				- drawManager.getRegularStringWidth(name) / 2, area.y + 76,
				unlocked ? Color.GREEN : Color.WHITE);

		double fireRate = type.getBulletsPerShot() * 1000.0
				/ type.getShootingInterval();
		drawStat(area, "SPEED", type.getSpeed() / MAX_SPEED,
				Integer.toString(type.getSpeed()), area.y + 94);
		drawStat(area, "SHOTS/S", fireRate / MAX_FIRE_RATE,
				String.format("%.2f", fireRate), area.y + 108);
		drawStat(area, "BULLETS", type.getBulletsPerShot() / 2.0,
				Integer.toString(type.getBulletsPerShot()), area.y + 122);
	}

	private void drawArrow(final int side) {
		Rectangle area = arrowArea(side);
		boolean active = this.focus == Focus.SHIP;
		drawManager.fillBox(area.x, area.y, area.width, area.height,
				new Color(5, 6, 13));
		drawManager.drawBox(area.x, area.y, area.width, area.height,
				active ? Color.GREEN : DIM);
		String arrow = side < 0 ? "<" : ">";
		drawManager.drawRegularString(arrow, area.x + area.width / 2
				- drawManager.getRegularStringWidth(arrow) / 2,
				area.y + area.height - 6, active ? Color.GREEN : DIM);
	}

	private void drawTab(final Section which) {
		Rectangle area = tabArea(this.width, which);
		boolean open = which == this.section;
		boolean active = open && this.focus == Focus.TABS;
		drawPanel(area, open, active ? Color.GREEN
				: open ? new Color(31, 122, 46) : BORDER);
		String label = which.getLabel().toUpperCase();
		drawManager.drawSmallString(label, area.x + area.width / 2
				- drawManager.getSmallStringWidth(label) / 2, area.y + 17,
				open ? Color.GREEN : Color.WHITE);
	}

	/** SKILL TREE bar: opens the browsed ship's tree (converter inside). */
	private void drawBar() {
		Rectangle area = barArea();
		boolean active = this.focus == Focus.SKILL_TREE;
		drawPanel(area, active, active ? Color.GREEN : new Color(31, 122, 46));
		drawManager.drawSmallString("SKILL TREE", area.x + 10, area.y + 17,
				Color.GREEN);
		String detail = ShopCatalog.shipName(browsedShip()).toUpperCase()
				+ " + SHARED - CONVERTER INSIDE";
		drawManager.drawSmallString(detail, area.x + 18
				+ drawManager.getSmallStringWidth("SKILL TREE"), area.y + 17,
				DIM);
		drawManager.drawRegularString(">", area.x + area.width - 16,
				area.y + 19, Color.GREEN);
	}

	/** Title of the open tab, its tiles, and the effect preview. */
	private void drawGrid() {
		String title;
		switch (this.section) {
			case LOOK:
				title = "LOOK - FOR " + ShopCatalog.shipName(browsedShip())
						.toUpperCase() + " ONLY";
				break;
			case SKIN:
				title = "SKIN - THE COLOUR OF EVERY SHIP";
				break;
			default:
				title = "EFFECT - LOOK ONLY, NO GAMEPLAY CHANGE";
				break;
		}
		drawManager.drawSmallString(title, MARGIN, GRID_TOP - 8, DIM);
		for (int i = 0; i < tileCount(); i++)
			drawTile(i);
		if (this.section == Section.EFFECT)
			drawEffects();
	}

	private void drawTile(final int index) {
		Rectangle area = tileArea(this.width, index);
		boolean cursor = this.focus == Focus.GRID && index == this.tileIndex;
		boolean unlocked = isTileUnlocked(index);
		boolean inUse = isTileInUse(index);
		drawPanel(area, cursor, cursor ? Color.GREEN
				: inUse ? new Color(31, 122, 46) : BORDER);

		int centreX = area.x + area.width / 2;
		int pictureY = area.y + 18;
		switch (this.section) {
			case LOOK:
				ShapeSkin shape = lookAt(index);
				drawSpriteCentred(shape == null ? browsedShip().getIdleSprite()
						: shape.getSprite(), centreX, pictureY, SMALL_PIXEL,
						skinColor(!unlocked));
				break;
			case SKIN:
				Color swatch = this.availableSkins[index].colorAt(
						System.currentTimeMillis());
				if (!unlocked)
					swatch = swatch.darker().darker();
				// Square swatch, no ball.
				drawManager.fillBox(centreX - 9, pictureY - 9, 18, 18, swatch);
				break;
			default:
				BufferedImage icon = ShopIcons.of(this.availableEffects
						.get(index));
				if (icon != null)
					drawManager.drawImage(icon, centreX - ICON_SIZE / 2,
							pictureY - ICON_SIZE / 2, ICON_SIZE, ICON_SIZE);
				break;
		}

		String name = tileName(index).toUpperCase();
		if (drawManager.getSmallStringWidth(name) > area.width - 4)
			name = name.substring(0, Math.min(name.length(), 9)) + ".";
		drawManager.drawSmallString(name, centreX
				- drawManager.getSmallStringWidth(name) / 2, area.y + 40,
				unlocked ? Color.WHITE : DIM);
		String state = !unlocked ? "LOCKED"
				: this.section == Section.EFFECT ? (inUse ? "ON" : "OFF")
				: inUse ? "EQUIPPED" : "OWNED";
		Color stateColor = !unlocked ? LOCKED : inUse ? Color.GREEN
				: this.section == Section.EFFECT ? DIM : OWNED;
		drawManager.drawSmallString(state, centreX
				- drawManager.getSmallStringWidth(state) / 2, area.y + 51,
				stateColor);
	}

	/**
	 * Under the effect tiles: the effects that are on, playing around the
	 * ship. AUTHORED BY: VFX TEAM (Effection)
	 */
	private void drawEffects() {
		PurchaseManager effects = PurchaseManager.getInstance();
		boolean lightning = effects.isEffectOn("lightning_chain");
		boolean comet = effects.isEffectOn("comet_trail");
		boolean ghost = effects.isEffectOn("ghost_trail");
		int top = tileArea(this.width, tileCount() - 1).y + TILE_HEIGHT + 10;
		if (!lightning && !comet && !ghost) {
			// Warp In plays as the ship arrives in a run, not in this preview.
			String text = effects.isEffectOn("warp_in")
					? "WARP IN PLAYS WHEN A RUN STARTS"
					: "SWITCH AN EFFECT ON TO SEE IT HERE";
			drawManager.drawSmallString(text, this.width / 2
					- drawManager.getSmallStringWidth(text) / 2, top + 40,
					DIM);
			return;
		}
		ShipType type = browsedShip();
		SpriteType sprite = wornSprite(type);
		boolean dim = !PurchaseManager.getInstance().isShipUnlocked(type);
		int shipHeight = drawManager.getSpriteSize(sprite)[1]
				* EFFECT_PREVIEW_PIXEL;
		drawEffectPreview(sprite, PurchaseManager.getInstance()
				.getSelectedSkin(), dim, this.width / 2, top,
				STATUS_Y - 20 - shipHeight, EFFECT_PREVIEW_PIXEL,
				lightning, comet, ghost);
	}

	/** ITEMS tab: what is equipped, and how to change it. */
	private void drawItemsSummary() {
		drawManager.drawSmallString("ITEMS - WORK ON EVERY SHIP", MARGIN,
				GRID_TOP - 8, DIM);
		ItemLoadout loadout = ItemLoadout.getInstance();
		int index = 0;
		for (ItemLoadout.Mode mode : ItemLoadout.Mode.values())
			for (int slot = 0; slot < mode.getSlots(); slot++)
				drawLoadoutTile(index++, mode, loadout.get(mode, slot));
	}

	private void drawLoadoutTile(final int index, final ItemLoadout.Mode mode,
			final String itemId) {
		Rectangle area = tileArea(this.width, index);
		ShopItem item = itemId == null ? null
				: ShopCatalog.findByRef(ShopCategory.UPGRADE, itemId);
		drawPanel(area, false, item == null ? BORDER : new Color(31, 122, 46));
		int centreX = area.x + area.width / 2;
		String label = mode.getDisplayName().toUpperCase();
		drawManager.drawSmallString(label, centreX
				- drawManager.getSmallStringWidth(label) / 2, area.y + 12, DIM);
		BufferedImage icon = item == null ? null : ShopIcons.of(item);
		if (icon != null)
			drawManager.drawImage(icon, centreX - 10, area.y + 16, 20, 20);
		String name = item == null ? "- EMPTY -" : item.getName().toUpperCase();
		if (drawManager.getSmallStringWidth(name) > area.width - 4)
			name = name.substring(0, Math.min(name.length(), 9)) + ".";
		drawManager.drawSmallString(name, centreX
				- drawManager.getSmallStringWidth(name) / 2, area.y + 49,
				item == null ? DIM : Color.WHITE);
	}

	/** One line under the grid about the choice under the cursor. */
	private void drawStatus() {
		String status;
		Color color = Color.GREEN;
		ShipType ship = browsedShip();
		PurchaseManager purchases = PurchaseManager.getInstance();
		if (this.focus == Focus.SHIP && !purchases.isShipUnlocked(ship)) {
			status = lockedText(ShopCatalog.findByRef(ShopCategory.SHIP,
					ship.name()));
			color = LOCKED;
		} else if (this.focus == Focus.SHIP) {
			status = ShopCatalog.shipName(ship) + " is equipped";
		} else if (this.focus == Focus.SKILL_TREE) {
			status = "Space to open the " + ShopCatalog.shipName(ship)
					+ " skill tree";
		} else if (this.section == Section.ITEMS) {
			status = "Space to equip items for Endless and Story";
		} else if (this.focus == Focus.TABS) {
			status = this.section == Section.EFFECT
					? "Space to switch effects on or off"
					: "Space to choose a " + this.section.getLabel()
							.toLowerCase();
			color = DIM;
		} else if (this.section == Section.LOOK
				&& !purchases.isShipUnlocked(ship)) {
			// Looks are worn by the ship, so it must be bought first.
			status = "Buy the " + ShopCatalog.shipName(ship)
					+ " first to use its looks";
			color = LOCKED;
		} else if (!isTileUnlocked(this.tileIndex)) {
			status = lockedText(tileEntry(this.tileIndex));
			color = LOCKED;
		} else if (this.section == Section.EFFECT) {
			// AUTHORED BY: VFX TEAM (Effection)
			boolean on = isTileInUse(this.tileIndex);
			status = tileName(this.tileIndex) + (on
					? " is on - space to switch off"
					: " is off - space to switch on");
			color = on ? Color.GREEN : DIM;
		} else {
			status = tileName(this.tileIndex) + (isTileInUse(this.tileIndex)
					? " is equipped" : " - space to equip");
		}
		status = status.toUpperCase();
		drawManager.drawSmallString(status, this.width / 2
				- drawManager.getSmallStringWidth(status) / 2, STATUS_Y,
				color);
		if (this.section == Section.SKIN && this.focus == Focus.GRID
				&& this.availableSkins[this.tileIndex].isLimited()) {
			String tag = "LIMITED EDITION";
			drawManager.drawSmallString(tag, this.width / 2
					- drawManager.getSmallStringWidth(tag) / 2,
					STATUS_Y + 14, new Color(255, 120, 200));
		}
	}

	/** @return Text for a locked choice, with its price when it is sold. */
	private static String lockedText(final ShopItem entry) {
		if (entry != null && !ShopCatalog.isOnSale(entry,
				java.time.LocalDate.now()))
			return "Limited edition - no longer sold";
		return "Locked - buy it in the Shop"
				+ (entry == null ? "" : " for " + priceText(entry));
	}

	// --- Effect preview. AUTHORED BY: VFX TEAM (Effection) ---

	/** Time of one shot: fly, hit, respawn (ms). */
	private static final int FX_SHOT_CYCLE_MS = 1200;
	/** Part of the shot cycle the bullet is flying. */
	private static final float FX_FLY_PART = 0.35f;
	/** Part of the shot cycle after which the target is back. */
	private static final float FX_RESPAWN_PART = 0.75f;
	/** Time of one left-right slide (ms). */
	private static final int FX_SLIDE_CYCLE_MS = 2400;
	/** How far the ship slides each way (px). */
	private static final int FX_SLIDE_SWING = 40;
	/** Ghosts: how far back in time each is drawn (ms), nearest first. */
	private static final int[] FX_GHOST_DELAY_MS = { 64, 128, 192, 256 };
	/** Ghosts: opacity (0-255), nearest first. */
	private static final int[] FX_GHOST_ALPHA = { 150, 115, 80, 45 };
	/** Gap between the three preview enemies (px). */
	private static final int FX_ENEMY_GAP = 70;
	/** Size of one sprite pixel for enemies and bullets. */
	private static final int FX_SMALL_PIXEL = 2;
	/** Comet trail colours, hot to cool. */
	private static final Color[] FX_TRAIL = { new Color(255, 214, 64),
			new Color(255, 170, 40), new Color(255, 140, 26),
			new Color(224, 80, 26), new Color(168, 50, 14) };
	/** Lightning colour. */
	private static final Color FX_BOLT = new Color(79, 184, 255);

	/**
	 * Looping preview of the switched-on shop effects around the ship; all
	 * that are on play together. Ghost Trail: the ship slides with fading
	 * copies. Comet Trail: its shots leave an orange tail. Lightning Chain:
	 * a killed enemy chains lightning to its neighbours.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param ship
	 *            Ship sprite.
	 * @param skin
	 *            Skin of the ship.
	 * @param dim
	 *            True to darken the ship (locked ship or skin).
	 * @param centerX
	 *            Horizontal centre.
	 * @param enemyY
	 *            Top of the enemy row.
	 * @param shipY
	 *            Top of the ship.
	 * @param pixel
	 *            Size of one ship sprite pixel.
	 * @param lightning
	 *            True if Lightning Chain is on.
	 * @param comet
	 *            True if Comet Trail is on.
	 * @param ghost
	 *            True if Ghost Trail is on.
	 */
	private void drawEffectPreview(final SpriteType ship, final Skin skin,
			final boolean dim,
			final int centerX, final int enemyY, final int shipY,
			final int pixel, final boolean lightning, final boolean comet,
			final boolean ghost) {
		long now = System.currentTimeMillis();
		int shipWidth = this.drawManager.getSpriteSize(ship)[0] * pixel;

		if (lightning || comet)
			drawShot(now, centerX, enemyY, shipY, shipWidth,
					lightning, comet, ghost);

		if (ghost)
			for (int k = FX_GHOST_DELAY_MS.length - 1; k >= 0; k--) {
				long then = now - FX_GHOST_DELAY_MS[k];
				Color base = shipColor(skin, then, dim);
				this.drawManager.drawSpriteScaled(ship,
						shipLeft(centerX, shipWidth, then, true), shipY,
						pixel, new Color(base.getRed(), base.getGreen(),
								base.getBlue(), FX_GHOST_ALPHA[k]));
			}
		this.drawManager.drawSpriteScaled(ship,
				shipLeft(centerX, shipWidth, now, ghost), shipY, pixel,
				shipColor(skin, now, dim));
	}

	/** Enemies, the flying bullet, the hit and the lightning. */
	private void drawShot(final long now, final int centerX, final int enemyY,
			final int shipY, final int shipWidth, final boolean lightning,
			final boolean comet, final boolean sliding) {
		long fired = now - now % FX_SHOT_CYCLE_MS;
		float k = (now % FX_SHOT_CYCLE_MS) / (float) FX_SHOT_CYCLE_MS;
		int fireX = shipLeft(centerX, shipWidth, fired, sliding)
				+ shipWidth / 2;

		int[] enemyX = { centerX - FX_ENEMY_GAP, centerX,
				centerX + FX_ENEMY_GAP };
		int target = 0;
		for (int i = 1; i < enemyX.length; i++)
			if (Math.abs(enemyX[i] - fireX) < Math.abs(enemyX[target] - fireX))
				target = i;
		int[] size = this.drawManager.getSpriteSize(SpriteType.EnemyShipA1);
		int enemyW = size[0] * FX_SMALL_PIXEL;
		int enemyH = size[1] * FX_SMALL_PIXEL;
		boolean hit = k >= FX_FLY_PART && k < FX_RESPAWN_PART;
		boolean shocked = hit && lightning;

		for (int i = 0; i < enemyX.length; i++) {
			if (i == target && hit)
				continue;
			int jitter = shocked ? (int) (now / 40 % 3) - 1 : 0;
			this.drawManager.drawSpriteScaled(SpriteType.EnemyShipA1,
					enemyX[i] - enemyW / 2 + jitter, enemyY, FX_SMALL_PIXEL,
					shocked ? new Color(200, 230, 255) : Color.WHITE);
		}

		int hitY = enemyY + enemyH / 2;
		if (k < FX_FLY_PART) {
			int startY = shipY - 8;
			int bulletY = startY - (int) (k / FX_FLY_PART
					* (startY - enemyY - enemyH));
			drawBullet(fireX, bulletY, shipY, comet);
		} else if (hit) {
			int tx = enemyX[target];
			if (k < FX_FLY_PART + 0.08f)
				this.drawManager.fillBox(tx - 8, hitY - 6, 16, 12,
						new Color(255, 240, 200, 200));
			if (lightning && (now / 50) % 3 != 2)
				for (int i = 0; i < enemyX.length; i++)
					if (i != target)
						drawBolt(tx, hitY, enemyX[i], hitY);
		}
	}

	/** One player bullet, with a comet tail when that effect is on. */
	private void drawBullet(final int x, final int y, final int shipY,
			final boolean comet) {
		int[] size = this.drawManager.getSpriteSize(SpriteType.Bullet);
		int w = size[0] * FX_SMALL_PIXEL;
		int h = size[1] * FX_SMALL_PIXEL;
		int left = x - w / 2;
		if (comet) {
			for (int i = FX_TRAIL.length; i >= 1; i--) {
				int trailY = y + h + (i - 1) * 4;
				if (trailY + 4 > shipY - 2)
					continue;
				Color c = FX_TRAIL[i - 1];
				int alpha = (int) (200 * (1f - i / (FX_TRAIL.length + 1f)));
				int tw = Math.max(2, 6 - i);
				this.drawManager.fillBox(x - tw / 2, trailY, tw, 4, new Color(
						c.getRed(), c.getGreen(), c.getBlue(), alpha));
			}
			this.drawManager.fillBox(left - 2, y - 2, w + 4, h + 4,
					new Color(255, 176, 64, 80));
			this.drawManager.drawSpriteScaled(SpriteType.Bullet, left, y,
					FX_SMALL_PIXEL, new Color(255, 246, 208));
		} else {
			this.drawManager.drawSpriteScaled(SpriteType.Bullet, left, y,
					FX_SMALL_PIXEL, Color.WHITE);
		}
	}

	/** Jagged pixel bolt between two points: glow plus bright core. */
	private void drawBolt(final int x1, final int y1, final int x2, final int y2) {
		Color glow = new Color(FX_BOLT.getRed(), FX_BOLT.getGreen(),
				FX_BOLT.getBlue(), 90);
		int steps = 8;
		int px = x1;
		int py = y1;
		for (int i = 1; i <= steps; i++) {
			int nx = x1 + (x2 - x1) * i / steps;
			int ny = y1 + (y2 - y1) * i / steps
					+ (i < steps ? (int) (Math.random() * 9) - 4 : 0);
			for (int s = 0; s <= 4; s++) {
				int bx = px + (nx - px) * s / 4;
				int by = py + (ny - py) * s / 4;
				this.drawManager.fillBox(bx - 2, by - 2, 4, 4, glow);
				this.drawManager.fillBox(bx, by, 1, 1, Color.WHITE);
			}
			px = nx;
			py = ny;
		}
	}

	/** @return Left edge of the ship at a time; it slides if asked. */
	private static int shipLeft(final int centerX, final int shipWidth,
			final long time, final boolean sliding) {
		int left = centerX - shipWidth / 2;
		if (!sliding)
			return left;
		double phase = (time % FX_SLIDE_CYCLE_MS) / (double) FX_SLIDE_CYCLE_MS
				* 2 * Math.PI;
		double s = Math.max(-1, Math.min(1, Math.sin(phase) * 1.4));
		return left + (int) Math.round(s * FX_SLIDE_SWING);
	}

	/** @return Ship colour at a time, darkened when locked. */
	private static Color shipColor(final Skin skin, final long time,
			final boolean dim) {
		Color color = skin.colorAt(time);
		return dim ? color.darker().darker() : color;
	}

	/**
	 * @param entry
	 *            Shop entry.
	 * @return Its price in every currency it takes, e.g. "50 coins or 25
	 *         diamonds".
	 */
	private static String priceText(final ShopItem entry) {
		StringBuilder text = new StringBuilder();
		for (Currency currency : Currency.values()) {
			int price = PurchaseManager.getInstance().getPrice(entry,
					currency);
			if (price <= 0)
				continue;
			if (text.length() > 0)
				text.append(" or ");
			text.append(price).append(' ').append(currency.getLabel());
		}
		return text.toString();
	}

	/** One stat bar on the centre card. */
	private void drawStat(final Rectangle card, final String label,
			final double ratio, final String value, final int baseline) {
		int barLeft = card.x + 58;
		int barWidth = card.width - 58 - 34;
		drawManager.drawSmallString(label, card.x + 8, baseline, DIM);
		drawManager.fillBox(barLeft, baseline - 7, barWidth, 6,
				new Color(27, 34, 44));
		drawManager.fillBox(barLeft, baseline - 7,
				(int) Math.round(barWidth * Math.min(1, ratio)), 6,
				Color.GREEN);
		drawManager.drawSmallString(value, barLeft + barWidth + 4, baseline,
				Color.WHITE);
	}

	private static double maxSpeed() {
		double max = 1;
		for (ShipType type : ShipType.values())
			max = Math.max(max, type.getSpeed());
		return max;
	}

	private static double maxFireRate() {
		double max = 0.1;
		for (ShipType type : ShipType.values())
			max = Math.max(max, type.getBulletsPerShot() * 1000.0
					/ type.getShootingInterval());
		return max;
	}
}
