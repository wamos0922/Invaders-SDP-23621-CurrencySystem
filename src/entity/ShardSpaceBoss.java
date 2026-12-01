package entity;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

import engine.DrawManager;
import engine.DrawManager.SpriteType;
import engine.GameSettings;
import engine.ShardSpace;

/**
 * Shard Space boss, the Shard Guardian (GoG - GOG-107): one crystal ship for
 * every Shard Space mode, tinted with the mode's rarity colour and stronger
 * with the rarity. It ends every Shard Space run (see
 * {@link engine.ShardSpaceBosses}).
 *
 * Every tier drifts left and right and fires volleys (the ticket's table):
 *
 * | Mode | HP | Volley | Extra |
 * | Common | 12 | 1 slow aimed bullet | |
 * | Rare | 16 | 2-bullet spread | |
 * | Epic | 20 | 3-bullet spread | moves faster |
 * | Legendary | 25 | 3-bullet spread + aimed shot | phase 2 at half HP |
 * | Mythic | 30 | 5-bullet spread + aimed shot | phase 2, calls 2 drones |
 *
 * Each tier also has one unique attack (only its own):
 * - Common, Shard Rain: glints flash along the top, then crystals drop
 *   straight down from them.
 * - Rare, Ricochet Shard: a big crystal zig-zags down, bouncing off the
 *   side walls.
 * - Epic, Prism Clones: she splits into 3 copies that slide apart; the 2
 *   decoys fire too and shatter in one hit, only the real one (her core
 *   glints every second) takes damage.
 * - Legendary, Crystal Cage: crystal walls slide in from both sides and
 *   leave only the middle of the screen safe for 3 s.
 * - Mythic, Shatter Warp: a dotted path shows, then she bursts into a stream
 *   of shards that swoops down to the floor and up to her new spot, where
 *   she reforms. Don't stand where the stream dips.
 *
 * Phase 2 (Legendary and Mythic, half HP): she flashes, volleys come more
 * often and her unique attack comes sooner; Mythic calls 2 shard drones.
 * Pausing or freezing her stops her clock, so no attack fires unseen. Every
 * tunable number is a constant here.
 */
public class ShardSpaceBoss extends Entity implements Boss {

	// ---- Size ----

	/** Art size in art pixels, drawn at {@link #PIXEL} screen px each. */
	public static final int ART_WIDTH = 40;
	/** Art height in art pixels. */
	public static final int ART_HEIGHT = 24;
	/** Screen pixels per art pixel, like every other sprite. */
	public static final int PIXEL = 2;
	/** Width on screen. */
	public static final int WIDTH = ART_WIDTH * PIXEL;
	/** Height on screen. */
	public static final int HEIGHT = ART_HEIGHT * PIXEL;

	// ---- Tiers, by mode.ordinal() (Common, Rare, Epic, Legendary, Mythic) ----

	/** Health per tier. */
	private static final int[] TIER_HP = {12, 16, 20, 25, 30};
	/** Bullets in a volley's spread. */
	private static final int[] TIER_SPREAD = {1, 2, 3, 3, 5};
	/** Whether a volley adds a bullet aimed at the player. */
	private static final boolean[] TIER_AIMED = {false, false, false, true, true};
	/** Whether the tier has a phase 2 at half health. */
	private static final boolean[] TIER_PHASE_2 = {false, false, false, true, true};
	/** Sideways speed, px per frame (Epic and up move faster). */
	private static final int[] TIER_MOVE_SPEED = {1, 1, 2, 2, 2};
	/** Time between volleys. */
	private static final int[] TIER_VOLLEY_MILLIS = {1500, 1400, 1300, 1200, 1100};
	/** Bullet speed (Common's single bullet is slow). */
	private static final int[] TIER_BULLET_SPEED = {3, 4, 4, 4, 5};

	/** Shown before she appears, first line. */
	public static final String WARNING_TEXT = "WARNING: SHARD GUARDIAN";
	/** How long the intro warning shows. */
	public static final int INTRO_MILLIS = 2000;
	/** Points for each hit (plus 50 per tier). */
	public static final int POINTS_PER_HIT = 100;
	/** Extra points for destroying her (times tier + 1). */
	public static final int POINTS_DESTROYED = 1000;
	/** First unique attack this long after she appears. */
	public static final int FIRST_UNIQUE_MILLIS = 2500;
	/** Time between unique attacks (after one ends). */
	public static final int UNIQUE_EVERY_MILLIS = 6500;
	/** Phase 2: volleys and unique attacks come this much more often. */
	public static final double PHASE_2_SPEEDUP = 0.7;
	/** She flashes this long when phase 2 starts. */
	public static final int PHASE_FLASH_MILLIS = 1000;

	// ---- Common: Shard Rain ----

	/** Crystals in one rain. */
	public static final int RAIN_DROPS = 5;
	/** Glints show this long before the crystals drop. */
	public static final int RAIN_TELL = 600;
	/** Height the crystals drop from (just under the HUD). */
	public static final int RAIN_Y = 52;
	/** Crystals fall at this speed. */
	public static final int RAIN_SPEED = 4;
	/** Glints are at least this far apart. */
	public static final int RAIN_SPACING = 40;

	// ---- Rare: Ricochet Shard ----

	/** Size of the ricochet crystal (its damage box). */
	public static final int RICOCHET_SIZE = 14;
	/** Sideways speed, px per ms (about 4 px per frame). */
	public static final double RICOCHET_SPEED_X = 0.24;
	/** Falling speed, px per ms (about 2.5 px per frame). */
	public static final double RICOCHET_SPEED_Y = 0.15;

	// ---- Epic: Prism Clones ----

	/** How long the clones last. */
	public static final int CLONES_MILLIS = 6000;
	/** Time for the copies to slide apart. */
	public static final int CLONES_SPLIT_MILLIS = 500;
	/** Distance between the copies. */
	public static final int CLONES_SPACING = 120;
	/** The real one's core glints this often... */
	public static final int CLONES_GLINT_EVERY = 1000;
	/** ...for this long. */
	public static final int CLONES_GLINT_MILLIS = 150;

	// ---- Legendary: Crystal Cage ----

	/** Walls slide in for this long. */
	public static final int CAGE_IN = 1000;
	/** Walls hold for this long. */
	public static final int CAGE_HOLD = 3000;
	/** Walls shatter for this long (harmless). */
	public static final int CAGE_SHATTER = 400;
	/** Width of the safe gap in the middle (the ship is 26 px). */
	public static final int CAGE_GAP = 100;
	/** Top of the walls (they reach down to the ground). */
	public static final int CAGE_TOP = 250;

	// ---- Mythic: Shatter Warp ----

	/** The path shows (and she cracks) this long before she shatters. */
	public static final int WARP_TELL = 600;
	/** Shards in the stream. */
	public static final int WARP_SHARDS = 12;
	/** Each shard takes this long along the path. */
	public static final int WARP_SHARD_MILLIS = 700;
	/** Delay between two shards. */
	public static final int WARP_SHARD_GAP = 40;
	/** She moves at least this far. */
	public static final int WARP_MIN_DISTANCE = 160;
	/** The stream dips to this far above the ground (the player's row). */
	public static final int WARP_DIP_FROM_GROUND = 28;
	/** Size of one shard (its damage box). */
	public static final int WARP_SHARD_SIZE = 8;

	// ---- Mythic drones ----

	/** Drones called when Mythic's phase 2 starts. */
	public static final int DRONES = 2;
	/** Hits a drone takes. */
	public static final int DRONE_HP = 2;
	/** Drones hover this far left and right of her centre. */
	public static final int DRONE_OFFSET_X = 70;
	/** Each drone fires straight down this often. */
	public static final int DRONE_SHOT_MILLIS = 1800;
	/** Drone size on screen (12 x 8 art pixels). */
	public static final int DRONE_WIDTH = 24;
	/** Drone height on screen. */
	public static final int DRONE_HEIGHT = 16;
	/** Drones hover this far below her top edge. */
	private static final int DRONE_OFFSET_Y = 16;

	// ---- Other ----

	/** Ground line, measured up from the bottom of the screen. */
	public static final int GROUND_FROM_BOTTOM = 6;
	/** Gap kept from the screen edges. */
	private static final int EDGE_MARGIN = 4;
	/**
	 * A gap this long between updates means the game froze her (item); it
	 * doesn't count, so no attack runs out or fires unseen.
	 */
	private static final int FROZEN_GAP_MILLIS = 100;
	/** Length of her death explosion. */
	private static final int DEATH_MILLIS = 900;
	/** Length of a decoy or drone shattering. */
	private static final int SHATTER_MILLIS = 400;

	/** Her unique attacks, one per tier. */
	public enum Unique {
		/** Common. */
		SHARD_RAIN,
		/** Rare. */
		RICOCHET_SHARD,
		/** Epic. */
		PRISM_CLONES,
		/** Legendary. */
		CRYSTAL_CAGE,
		/** Mythic. */
		SHATTER_WARP
	}

	/** A decoy copy (Prism Clones): as big as she is, shatters in one hit. */
	private static final class Decoy extends EnemyShip {
		/** Slot it slides to, as a left edge. */
		private int slotX;
		/** When it was shot down, -1 while alive. */
		private long diedAt = -1;

		Decoy(final int x, final int y) {
			super(x, y, EnemyType.STAR_EATER, 1);
			this.width = WIDTH;
			this.height = HEIGHT;
		}
	}

	/** A Mythic shard drone: hovers beside her and fires straight down. */
	private static final class Drone {
		private final EnemyShip ship;
		private final int side;
		private long nextShotAt;
		private long diedAt = -1;

		Drone(final EnemyShip ship, final int side, final long firstShot) {
			this.ship = ship;
			this.side = side;
			this.nextShotAt = firstShot;
		}
	}

	private final ShardSpace.Mode mode;
	private final int tier;
	private final Color color;
	private final int maxHp;
	private int hp;
	private boolean started;
	private boolean destroyed;
	private boolean phase2;

	/** Where her clock reads real time; tests swap it for a frozen clock. */
	private static java.util.function.LongSupplier timeSource =
			System::currentTimeMillis;
	/** Time spent paused or frozen, taken off her clock. */
	private long pausedTotal;
	/** Last real time update() ran, to spot freezes. */
	private long lastRealUpdate;

	private long introEndsAt;
	private long nextVolleyAt = Long.MAX_VALUE;
	private long nextUniqueAt = Long.MAX_VALUE;
	/** The unique attack running, or null. */
	private Unique running;
	private long uniqueStart;
	private long phase2StartedAt = -1;
	private long hitFlashUntil;
	private long destroyedAt = -1;

	// Shard Rain.
	private final List<Integer> rainXs = new ArrayList<Integer>();
	private boolean rainDropped;

	// Ricochet Shard.
	private double ricochetX0;
	private double ricochetY0;
	private int ricochetDir;
	private boolean ricochetHitDone;

	// Prism Clones.
	private final List<Decoy> decoys = new ArrayList<Decoy>();
	private int clonesFromX;
	private int clonesSlotX;

	// Crystal Cage.
	private boolean cageHitDone;

	// Shatter Warp.
	private int warpFromX;
	private int warpToX;
	private int warpY;
	private boolean warpHitDone;
	private boolean warpMoved;

	// Drones.
	private final List<Drone> drones = new ArrayList<Drone>();

	/** Player centre, updated every frame by GameScreen. */
	private int targetX = 224;
	private int targetY = 474;
	private int pendingHits;
	private int sideways;
	private int screenWidth = 448;
	private int screenHeight = 520;
	private final Random random = new Random();

	private final BufferedImage bodyImage;
	private final BufferedImage flashImage;
	private final BufferedImage droneImage;

	/**
	 * Creates the Shard Guardian for a mode. She stays hidden until
	 * {@link #startFight()} (end of the level's start countdown).
	 *
	 * @param mode
	 *            Shard Space mode; its rarity sets the tier and colour.
	 * @param positionX
	 *            Left edge.
	 * @param positionY
	 *            Top edge.
	 */
	public ShardSpaceBoss(final ShardSpace.Mode mode, final int positionX,
			final int positionY) {
		super(positionX, positionY, WIDTH, HEIGHT, mode.getRarity().getColor());
		this.mode = mode;
		this.tier = mode.ordinal();
		this.color = mode.getRarity().getColor();
		this.maxHp = TIER_HP[this.tier];
		this.hp = this.maxHp;
		this.sideways = TIER_MOVE_SPEED[this.tier];
		this.spriteType = SpriteType.Explosion; // only seen once destroyed
		this.bodyImage = tint(ART, this.color, 0);
		this.flashImage = tint(ART, this.color, 0.75);
		this.droneImage = tint(DRONE_ART, this.color, 0.15);
	}

	// =====================================================================
	// Tier facts (also used by tests)
	// =====================================================================

	/** @return Her mode. */
	public final ShardSpace.Mode getMode() {
		return this.mode;
	}

	/** @return Her unique attack. */
	public final Unique getUnique() {
		return Unique.values()[this.tier];
	}

	/** @return Bullets in one volley (spread plus aimed shot). */
	public final int volleySize() {
		return TIER_SPREAD[this.tier] + (TIER_AIMED[this.tier] ? 1 : 0);
	}

	/** @return True if the tier has a phase 2. */
	public final boolean hasPhase2() {
		return TIER_PHASE_2[this.tier];
	}

	/** @return True in phase 2. */
	public final boolean isPhase2() {
		return this.phase2;
	}

	/** @return The unique attack running now, or null. */
	public final Unique getRunning() {
		return this.running;
	}

	/** @return True before she appears (countdown and warning). */
	public final boolean isIntro() {
		return !this.started || now() < this.introEndsAt;
	}

	/** @return True once the countdown ended. */
	public final boolean isStarted() {
		return this.started;
	}

	// =====================================================================
	// Clock and timeline
	// =====================================================================

	private static long realTime() {
		return timeSource.getAsLong();
	}

	/** @return Her clock: real time minus pauses and freezes. */
	private long now() {
		return realTime() - this.pausedTotal;
	}

	private long uniqueTime() {
		return now() - this.uniqueStart;
	}

	private long volleyEvery() {
		long v = TIER_VOLLEY_MILLIS[this.tier];
		return this.phase2 ? Math.round(v * PHASE_2_SPEEDUP) : v;
	}

	private long uniqueEvery() {
		return this.phase2 ? Math.round(UNIQUE_EVERY_MILLIS * PHASE_2_SPEEDUP)
				: UNIQUE_EVERY_MILLIS;
	}

	/** @return Length of the unique attack. */
	final long uniqueLength(final Unique u) {
		switch (u) {
		case SHARD_RAIN:
			return RAIN_TELL + 1200;
		case RICOCHET_SHARD:
			return (long) Math.ceil((groundY() - (this.positionY + HEIGHT))
					/ RICOCHET_SPEED_Y) + 100;
		case PRISM_CLONES:
			return CLONES_MILLIS;
		case CRYSTAL_CAGE:
			return CAGE_IN + CAGE_HOLD + CAGE_SHATTER;
		case SHATTER_WARP:
			return WARP_TELL + WARP_SHARD_MILLIS
					+ (long) (WARP_SHARDS - 1) * WARP_SHARD_GAP + 200;
		default:
			return 0;
		}
	}

	@Override
	public final void startFight() {
		if (this.started)
			return;
		this.started = true;
		this.lastRealUpdate = realTime();
		long now = now();
		this.introEndsAt = now + INTRO_MILLIS;
		this.nextVolleyAt = this.introEndsAt + 600;
		this.nextUniqueAt = this.introEndsAt + FIRST_UNIQUE_MILLIS;
	}

	@Override
	public final void update() {
		if (!this.started || this.destroyed)
			return;
		long real = realTime();
		long gap = real - this.lastRealUpdate;
		if (gap > FROZEN_GAP_MILLIS)
			this.pausedTotal += gap; // frozen by an item: stop her clock too
		this.lastRealUpdate = real;
		if (isIntro())
			return;
		long now = now();
		if (this.running == null && now >= this.nextUniqueAt)
			startUnique(now);
		if (this.running != null) {
			long t = uniqueTime();
			if (this.running == Unique.PRISM_CLONES)
				updateClones(t);
			if (this.running == Unique.SHATTER_WARP && !this.warpMoved
					&& t >= WARP_TELL + WARP_SHARD_MILLIS
							+ (long) (WARP_SHARDS - 1) * WARP_SHARD_GAP) {
				this.warpMoved = true;
				this.positionX = this.warpToX - WIDTH / 2;
			}
			if (t >= uniqueLength(this.running))
				endUnique(now);
		}
		updateDecoys(now);
		updateDrones(now);
	}

	/** Shot-down decoys finish shattering, then go. */
	private void updateDecoys(final long now) {
		Iterator<Decoy> it = this.decoys.iterator();
		while (it.hasNext()) {
			Decoy d = it.next();
			if (!d.isDestroyed())
				continue;
			if (d.diedAt < 0)
				d.diedAt = now;
			else if (now - d.diedAt > SHATTER_MILLIS)
				it.remove();
		}
	}

	private void startUnique(final long now) {
		this.running = getUnique();
		this.uniqueStart = now;
		switch (this.running) {
		case SHARD_RAIN:
			this.rainXs.clear();
			this.rainDropped = false;
			for (int tries = 0; this.rainXs.size() < RAIN_DROPS && tries < 200; tries++) {
				int x = 12 + this.random.nextInt(Math.max(1, this.screenWidth - 24));
				boolean ok = true;
				for (int other : this.rainXs)
					ok &= Math.abs(other - x) >= RAIN_SPACING;
				if (ok)
					this.rainXs.add(x);
			}
			break;
		case RICOCHET_SHARD:
			this.ricochetX0 = this.positionX + WIDTH / 2.0 - RICOCHET_SIZE / 2.0;
			this.ricochetY0 = this.positionY + HEIGHT;
			this.ricochetDir = this.targetX < this.positionX + WIDTH / 2 ? -1 : 1;
			this.ricochetHitDone = false;
			break;
		case PRISM_CLONES:
			startClones();
			break;
		case CRYSTAL_CAGE:
			this.cageHitDone = false;
			break;
		case SHATTER_WARP:
			startWarp();
			break;
		default:
			break;
		}
	}

	private void endUnique(final long now) {
		if (this.running == Unique.PRISM_CLONES) {
			// Decoys still flying vanish (no points); shot ones finish shattering.
			Iterator<Decoy> it = this.decoys.iterator();
			while (it.hasNext())
				if (it.next().diedAt < 0)
					it.remove();
		}
		this.running = null;
		this.nextUniqueAt = now + uniqueEvery();
	}

	// ---- Prism Clones ----

	private void startClones() {
		this.decoys.clear();
		int center = this.positionX;
		int min = EDGE_MARGIN + CLONES_SPACING;
		int max = this.screenWidth - WIDTH - EDGE_MARGIN - CLONES_SPACING;
		center = Math.max(min, Math.min(max, center));
		int[] slots = {center - CLONES_SPACING, center, center + CLONES_SPACING};
		int real = this.random.nextInt(3);
		this.clonesFromX = this.positionX;
		this.clonesSlotX = slots[real];
		for (int i = 0; i < 3; i++) {
			if (i == real)
				continue;
			Decoy d = new Decoy(this.positionX, this.positionY);
			d.slotX = slots[i];
			this.decoys.add(d);
		}
	}

	private void updateClones(final long t) {
		double u = Math.min(1.0, t / (double) CLONES_SPLIT_MILLIS);
		double e = 1 - (1 - u) * (1 - u);
		this.positionX = (int) Math.round(this.clonesFromX
				+ (this.clonesSlotX - this.clonesFromX) * e);
		for (Decoy d : this.decoys) {
			if (d.isDestroyed())
				continue;
			d.setPositionX((int) Math.round(this.clonesFromX
					+ (d.slotX - this.clonesFromX) * e));
			d.setPositionY(this.positionY);
		}
	}

	/** @return True while the real one's core glints (Prism Clones). */
	final boolean isGlinting() {
		return this.running == Unique.PRISM_CLONES
				&& uniqueTime() % CLONES_GLINT_EVERY < CLONES_GLINT_MILLIS;
	}

	// ---- Shatter Warp ----

	private void startWarp() {
		this.warpFromX = this.positionX + WIDTH / 2;
		int min = edgeMargin() + WIDTH / 2;
		int max = this.screenWidth - edgeMargin() - WIDTH / 2;
		int to = this.warpFromX;
		for (int tries = 0; tries < 50; tries++) {
			to = min + this.random.nextInt(Math.max(1, max - min + 1));
			if (Math.abs(to - this.warpFromX) >= WARP_MIN_DISTANCE)
				break;
		}
		if (Math.abs(to - this.warpFromX) < WARP_MIN_DISTANCE)
			to = this.warpFromX < this.screenWidth / 2 ? max : min;
		this.warpToX = to;
		this.warpY = this.positionY + HEIGHT / 2;
		this.warpHitDone = false;
		this.warpMoved = false;
	}

	/** @return True while she is shattered (hidden, can't be hit). */
	final boolean isWarping() {
		return this.running == Unique.SHATTER_WARP && uniqueTime() >= WARP_TELL
				&& !this.warpMoved;
	}

	/**
	 * @param u
	 *            0 to 1 along the warp path.
	 * @return Point on the path: from her old centre, down to the player's
	 *         row, up to her new centre.
	 */
	final double[] warpPoint(final double u) {
		double x = this.warpFromX + (this.warpToX - this.warpFromX) * u;
		double dip = groundY() - WARP_DIP_FROM_GROUND;
		double y = this.warpY + (dip - this.warpY) * 4 * u * (1 - u);
		return new double[] {x, y};
	}

	/** @return Centre x of her next spot (Shatter Warp). */
	public final int getWarpTargetX() {
		return this.warpToX;
	}

	// ---- Drones ----

	private void enterPhase2(final long now) {
		this.phase2 = true;
		this.phase2StartedAt = now;
		this.nextVolleyAt = Math.min(this.nextVolleyAt, now + volleyEvery());
		this.nextUniqueAt = Math.min(this.nextUniqueAt, now + uniqueEvery());
		if (this.mode == ShardSpace.Mode.MYTHIC) {
			for (int i = 0; i < DRONES; i++) {
				int side = i == 0 ? -1 : 1;
				EnemyShip ship = new EnemyShip(droneX(side),
						this.positionY + DRONE_OFFSET_Y, EnemyType.STAR_EATER,
						DRONE_HP);
				ship.width = DRONE_WIDTH;
				ship.height = DRONE_HEIGHT;
				this.drones.add(new Drone(ship, side,
						now + 600 + i * (DRONE_SHOT_MILLIS / 2)));
			}
		}
	}

	private void updateDrones(final long now) {
		Iterator<Drone> it = this.drones.iterator();
		while (it.hasNext()) {
			Drone d = it.next();
			if (d.ship.isDestroyed()) {
				if (d.diedAt < 0)
					d.diedAt = now;
				else if (now - d.diedAt > SHATTER_MILLIS)
					it.remove();
				continue;
			}
			d.ship.setPositionX(droneX(d.side));
			d.ship.setPositionY(this.positionY + DRONE_OFFSET_Y);
		}
	}

	/** @return Left edge of the drone on a side (-1 left, 1 right). */
	private int droneX(final int side) {
		return this.positionX + WIDTH / 2 + side * DRONE_OFFSET_X
				- DRONE_WIDTH / 2;
	}

	// =====================================================================
	// Movement and shooting
	// =====================================================================

	/** Drifts left and right; holds still while the clones or warp run. */
	@Override
	public final void moveBoss(final int screenWidth, final int screenHeight,
			final GameSettings settings) {
		this.screenWidth = screenWidth;
		this.screenHeight = screenHeight;
		if (!this.started || this.destroyed || isIntro())
			return;
		if (this.running == Unique.PRISM_CLONES
				|| this.running == Unique.SHATTER_WARP)
			return;
		int minX = edgeMargin();
		int maxX = Math.max(minX, screenWidth - WIDTH - edgeMargin());
		this.positionX += this.sideways;
		int speed = TIER_MOVE_SPEED[this.tier];
		if (this.positionX <= minX) {
			this.positionX = minX;
			this.sideways = speed;
		} else if (this.positionX >= maxX) {
			this.positionX = maxX;
			this.sideways = -speed;
		}
	}

	/** @return Gap she keeps from the edges; with drones out, room for them. */
	private int edgeMargin() {
		return EDGE_MARGIN + (this.drones.isEmpty() ? 0
				: Math.max(0, DRONE_OFFSET_X + DRONE_WIDTH / 2 - WIDTH / 2));
	}

	/**
	 * Volleys from her (and her decoys), the rain once its glints are done,
	 * and the drones' shots. Nothing while hidden, frozen or destroyed.
	 */
	@Override
	public final boolean shoot(final Set<Bullet> bullets,
			final GameSettings settings) {
		if (!this.started || this.destroyed || isIntro())
			return false;
		if (realTime() - this.lastRealUpdate > FROZEN_GAP_MILLIS)
			return false; // frozen by an item
		long now = now();
		boolean fired = false;
		if (this.running == Unique.SHARD_RAIN && !this.rainDropped
				&& uniqueTime() >= RAIN_TELL) {
			this.rainDropped = true;
			for (int x : this.rainXs)
				bullets.add(bullet(x, RAIN_Y, RAIN_SPEED, 0));
			fired = true;
		}
		if (now >= this.nextVolleyAt && !isWarping()
				&& !(this.running == Unique.SHATTER_WARP && !this.warpMoved)) {
			volley(bullets, this.positionX + WIDTH / 2);
			for (Decoy d : this.decoys)
				if (!d.isDestroyed())
					volley(bullets, d.getPositionX() + WIDTH / 2);
			this.nextVolleyAt = now + volleyEvery();
			fired = true;
		}
		for (Drone d : this.drones) {
			if (d.ship.isDestroyed() || now < d.nextShotAt)
				continue;
			bullets.add(bullet(d.ship.getPositionX() + DRONE_WIDTH / 2,
					d.ship.getPositionY() + DRONE_HEIGHT,
					TIER_BULLET_SPEED[this.tier], 0));
			d.nextShotAt = now + DRONE_SHOT_MILLIS;
			fired = true;
		}
		return fired;
	}

	/** One volley from a muzzle at x: the spread, plus the aimed shot. */
	private void volley(final Set<Bullet> bullets, final int x) {
		int y = this.positionY + HEIGHT - 4;
		int speed = TIER_BULLET_SPEED[this.tier];
		int n = TIER_SPREAD[this.tier];
		if (n == 1) {
			bullets.add(bullet(x, y, speed, aimSpeedX(x, y, speed)));
		} else {
			for (int i = 0; i < n; i++) {
				// 2 bullets: -1, +1; 3: -1, 0, +1; 5: -2 .. +2.
				int vx = n % 2 == 1 ? i - n / 2 : (i == 0 ? -1 : 1);
				bullets.add(bullet(x, y, speed, vx));
			}
		}
		if (TIER_AIMED[this.tier])
			bullets.add(bullet(x, y, speed + 1, aimSpeedX(x, y, speed + 1)));
	}

	/** @return A bullet centred on x, in her rarity colour. */
	private Bullet bullet(final int x, final int y, final int speedY,
			final int speedX) {
		Bullet b = BulletPool.getBullet(x, y, speedY); // the pool centres it
		b.setSpeedX(speedX);
		b.setColor(this.color);
		return b;
	}

	private int aimSpeedX(final int x, final int y, final int speedY) {
		int dy = Math.max(40, this.targetY - y);
		long vx = Math.round((this.targetX - x) * (double) speedY / dy);
		return (int) Math.max(-4, Math.min(4, vx));
	}

	@Override
	public final void setTarget(final int x, final int y) {
		this.targetX = x;
		this.targetY = y;
	}

	// =====================================================================
	// Hits
	// =====================================================================

	/** Ricochet, cage and warp hits (once each per attack). */
	@Override
	public final int takePlayerHits(final Entity ship) {
		if (this.started && !this.destroyed && ship != null && !isIntro()
				&& this.running != null) {
			Rectangle body = new Rectangle(ship.getPositionX(),
					ship.getPositionY(), ship.getWidth(), ship.getHeight());
			long t = uniqueTime();
			if (this.running == Unique.RICOCHET_SHARD && !this.ricochetHitDone) {
				Rectangle r = ricochetBounds(t);
				if (r != null && r.intersects(body)) {
					this.ricochetHitDone = true;
					this.pendingHits++;
				}
			}
			if (this.running == Unique.CRYSTAL_CAGE && !this.cageHitDone) {
				for (Rectangle wall : cageWalls(t)) {
					if (wall.intersects(body)) {
						this.cageHitDone = true;
						this.pendingHits++;
						break;
					}
				}
			}
			if (this.running == Unique.SHATTER_WARP && !this.warpHitDone) {
				for (Rectangle s : warpShards(t)) {
					if (s.intersects(body)) {
						this.warpHitDone = true;
						this.pendingHits++;
						break;
					}
				}
			}
		}
		int hits = this.pendingHits;
		this.pendingHits = 0;
		return hits;
	}

	/** @return The ricochet crystal at time t, or null once it has landed. */
	final Rectangle ricochetBounds(final long t) {
		if (this.running != Unique.RICOCHET_SHARD || t < 0)
			return null;
		double y = this.ricochetY0 + RICOCHET_SPEED_Y * t;
		if (y > groundY())
			return null;
		double span = this.screenWidth - RICOCHET_SIZE;
		double p = (this.ricochetX0 + this.ricochetDir * RICOCHET_SPEED_X * t)
				% (2 * span);
		if (p < 0)
			p += 2 * span;
		double x = p <= span ? p : 2 * span - p;
		return new Rectangle((int) Math.round(x), (int) Math.round(y),
				RICOCHET_SIZE, RICOCHET_SIZE);
	}

	/** @return The cage walls at time t (empty when harmless). */
	final List<Rectangle> cageWalls(final long t) {
		List<Rectangle> walls = new ArrayList<Rectangle>();
		if (this.running != Unique.CRYSTAL_CAGE || t < 0
				|| t >= CAGE_IN + CAGE_HOLD)
			return walls;
		double u = Math.min(1.0, t / (double) CAGE_IN);
		double e = 1 - (1 - u) * (1 - u);
		int inner = (int) Math.round((this.screenWidth / 2 - CAGE_GAP / 2) * e);
		if (inner <= 0)
			return walls;
		int h = groundY() - CAGE_TOP;
		walls.add(new Rectangle(0, CAGE_TOP, inner, h));
		walls.add(new Rectangle(this.screenWidth - inner, CAGE_TOP, inner, h));
		return walls;
	}

	/** @return The warp shards in flight at time t. */
	final List<Rectangle> warpShards(final long t) {
		List<Rectangle> shards = new ArrayList<Rectangle>();
		if (this.running != Unique.SHATTER_WARP)
			return shards;
		for (int i = 0; i < WARP_SHARDS; i++) {
			double u = (t - WARP_TELL - i * (double) WARP_SHARD_GAP)
					/ WARP_SHARD_MILLIS;
			if (u < 0 || u > 1)
				continue;
			double[] p = warpPoint(u);
			shards.add(new Rectangle((int) Math.round(p[0]) - WARP_SHARD_SIZE / 2,
					(int) Math.round(p[1]) - WARP_SHARD_SIZE / 2, WARP_SHARD_SIZE,
					WARP_SHARD_SIZE));
		}
		return shards;
	}

	/** @return The rain's glint positions (Shard Rain). */
	public final List<Integer> getRainXs() {
		return new ArrayList<Integer>(this.rainXs);
	}

	/** @return Ground line. */
	public final int groundY() {
		return this.screenHeight - GROUND_FROM_BOTTOM;
	}

	/**
	 * Bullets fly through the gaps in her art. Not before she appears, while
	 * she is shattered (warp) or once destroyed.
	 */
	@Override
	public final boolean isHitBy(final Bullet bullet) {
		if (!this.started || this.destroyed || isIntro() || bullet == null
				|| isWarping())
			return false;
		int x0 = Math.max(0, Math.floorDiv(bullet.getPositionX() - this.positionX, PIXEL));
		int x1 = Math.min(ART_WIDTH - 1, Math.floorDiv(bullet.getPositionX()
				+ bullet.getWidth() - 1 - this.positionX, PIXEL));
		int y0 = Math.max(0, Math.floorDiv(bullet.getPositionY() - this.positionY, PIXEL));
		int y1 = Math.min(ART_HEIGHT - 1, Math.floorDiv(bullet.getPositionY()
				+ bullet.getHeight() - 1 - this.positionY, PIXEL));
		for (int y = y0; y <= y1; y++)
			for (int x = x0; x <= x1; x++)
				if (ART[y].charAt(x) != '.')
					return true;
		return false;
	}

	/** One hit: -1 HP; phase 2 at half (Legendary, Mythic). */
	@Override
	public final int manageCollisionsBoss(final Bullet bullet) {
		if (!this.started || this.destroyed || isIntro() || isWarping())
			return 0;
		long now = now();
		this.hp--;
		this.hitFlashUntil = now + 80;
		int points = POINTS_PER_HIT + 50 * this.tier;
		if (this.hp <= 0) {
			destroy();
			points += POINTS_DESTROYED * (this.tier + 1);
		} else if (hasPhase2() && !this.phase2 && this.hp <= this.maxHp / 2) {
			enterPhase2(now);
		}
		return points;
	}

	@Override
	public final void destroy() {
		if (this.destroyed)
			return;
		this.destroyed = true;
		this.destroyedAt = now();
		this.spriteType = SpriteType.Explosion;
		this.running = null;
		this.decoys.clear();
		for (Drone d : this.drones)
			d.ship.destroy(); // her drones die with her (no points)
	}

	/** Decoys and drones: GameScreen hits them before her. */
	@Override
	public final List<EnemyShip> getMinions() {
		List<EnemyShip> list = new ArrayList<EnemyShip>();
		list.addAll(this.decoys);
		for (Drone d : this.drones)
			list.add(d.ship);
		return list;
	}

	@Override
	public final boolean isVisible() {
		if (isIntro())
			return false;
		return this.destroyed || !isWarping();
	}

	@Override
	public final String getWarningText() {
		return this.started && !this.destroyed && isIntro()
				? WARNING_TEXT + "\n" + this.mode.getRarity().getDisplayName()
						.toUpperCase() + " TIER"
				: null;
	}

	@Override
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.pausedTotal += pausedMilliseconds;
		this.lastRealUpdate += pausedMilliseconds;
	}

	@Override
	public final int getHp() {
		return this.hp;
	}

	@Override
	public final int getMaxHp() {
		return this.maxHp;
	}

	@Override
	public final boolean isDestroyed() {
		return this.destroyed;
	}

	// =====================================================================
	// Drawing
	// =====================================================================

	private static Color lift(final Color c, final double t) {
		return new Color((int) (c.getRed() + (255 - c.getRed()) * t),
				(int) (c.getGreen() + (255 - c.getGreen()) * t),
				(int) (c.getBlue() + (255 - c.getBlue()) * t));
	}

	private static Color shade(final Color c, final double f) {
		return new Color((int) (c.getRed() * f), (int) (c.getGreen() * f),
				(int) (c.getBlue() * f));
	}

	/** @return The art in the rarity colour, lifted towards white by `white`. */
	private static BufferedImage tint(final String[] art, final Color base,
			final double white) {
		Color c = lift(base, white);
		BufferedImage img = new BufferedImage(art[0].length(), art.length,
				BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < art.length; y++)
			for (int x = 0; x < art[y].length(); x++) {
				Color p;
				switch (art[y].charAt(x)) {
				case 'k':
					p = new Color(14, 12, 20);
					break;
				case 'h':
					p = lift(c, 0.45);
					break;
				case 'b':
					p = c;
					break;
				case 'm':
					p = shade(c, 0.72);
					break;
				case 'd':
					p = shade(c, 0.45);
					break;
				case 'w':
					p = Color.WHITE;
					break;
				case 'c':
					p = lift(c, 0.75);
					break;
				default:
					p = null;
					break;
				}
				if (p != null)
					img.setRGB(x, y, p.getRGB());
			}
		return img;
	}

	private Graphics2D graphics(final DrawManager drawManager) {
		Graphics2D g = (Graphics2D) drawManager.getWorldGraphics().create();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		return g;
	}

	private static void alpha(final Graphics2D g, final float a) {
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
				Math.max(0f, Math.min(1f, a))));
	}

	/** Her crystal body (GameScreen calls this only while visible). */
	@Override
	public final void drawBody(final DrawManager drawManager) {
		Graphics2D g = graphics(drawManager);
		try {
			long now = now();
			if (this.destroyed) {
				drawDeath(g, now);
				return;
			}
			boolean flash = now < this.hitFlashUntil
					|| (this.phase2 && now - this.phase2StartedAt < PHASE_FLASH_MILLIS
							&& ((now - this.phase2StartedAt) / 100) % 2 == 0);
			// Shatter Warp tell: she flickers while cracking.
			if (this.running == Unique.SHATTER_WARP && !this.warpMoved
					&& uniqueTime() < WARP_TELL)
				alpha(g, (uniqueTime() / 60) % 2 == 0 ? 1f : 0.45f);
			g.drawImage(flash ? this.flashImage : this.bodyImage,
					this.positionX, this.positionY, WIDTH, HEIGHT, null);
			alpha(g, 1f);
			if (isGlinting())
				drawGlint(g, this.positionX + WIDTH / 2, this.positionY + 24);
			// Reforming after the warp: a short bright ring.
			if (this.running == Unique.SHATTER_WARP && this.warpMoved) {
				long dt = uniqueTime() - (WARP_TELL + WARP_SHARD_MILLIS
						+ (long) (WARP_SHARDS - 1) * WARP_SHARD_GAP);
				if (dt >= 0 && dt < 200) {
					float u = dt / 200f;
					alpha(g, 1f - u);
					g.setColor(lift(this.color, 0.6));
					g.setStroke(new BasicStroke(2f));
					double r = 20 + 30 * u;
					g.draw(new Ellipse2D.Double(this.positionX + WIDTH / 2.0 - r,
							this.positionY + HEIGHT / 2.0 - r, r * 2, r * 2));
				}
			}
		} finally {
			g.dispose();
		}
	}

	private static void drawGlint(final Graphics2D g, final int x, final int y) {
		alpha(g, 0.9f);
		g.setColor(Color.WHITE);
		g.fillRect(x - 9, y - 1, 18, 2);
		g.fillRect(x - 1, y - 9, 2, 18);
		g.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
		alpha(g, 1f);
	}

	private void drawDeath(final Graphics2D g, final long now) {
		long dt = now - this.destroyedAt;
		if (dt >= DEATH_MILLIS)
			return;
		float u = dt / (float) DEATH_MILLIS;
		if (dt < 400 && (dt / 60) % 2 == 0) {
			alpha(g, 1f - dt / 400f);
			g.drawImage(this.flashImage, this.positionX, this.positionY, WIDTH,
					HEIGHT, null);
		}
		drawShatter(g, this.positionX + WIDTH / 2, this.positionY + HEIGHT / 2,
				u, 14, 90);
		alpha(g, 1f);
	}

	/** Crystal pieces flying out from a point. */
	private void drawShatter(final Graphics2D g, final int cx, final int cy,
			final float u, final int pieces, final int reach) {
		for (int i = 0; i < pieces; i++) {
			double a = Math.toRadians(i * 360.0 / pieces + 13);
			double d = 6 + reach * u;
			double x = cx + Math.cos(a) * d;
			double y = cy + Math.sin(a) * d * 0.7 + 40 * u * u;
			alpha(g, 1f - u);
			g.setColor(i % 2 == 0 ? lift(this.color, 0.4) : this.color);
			g.fill(diamond(x, y, 3, 5));
		}
		alpha(g, 1f);
	}

	private static Path2D diamond(final double x, final double y,
			final double rx, final double ry) {
		Path2D p = new Path2D.Double();
		p.moveTo(x, y - ry);
		p.lineTo(x + rx, y);
		p.lineTo(x, y + ry);
		p.lineTo(x - rx, y);
		p.closePath();
		return p;
	}

	/** Decoys, drones and every unique attack, drawn with the playfield. */
	@Override
	public final void drawWarnings(final DrawManager drawManager) {
		if (!this.started)
			return;
		Graphics2D g = graphics(drawManager);
		try {
			long now = now();
			drawDecoys(g, now);
			drawDrones(g, now);
			if (this.destroyed || isIntro() || this.running == null)
				return;
			long t = uniqueTime();
			switch (this.running) {
			case SHARD_RAIN:
				drawRain(g, t);
				break;
			case RICOCHET_SHARD:
				drawRicochet(g, t);
				break;
			case CRYSTAL_CAGE:
				drawCage(g, t);
				break;
			case SHATTER_WARP:
				drawWarp(g, t);
				break;
			default:
				break;
			}
		} finally {
			g.dispose();
		}
	}

	private void drawDecoys(final Graphics2D g, final long now) {
		for (Decoy d : this.decoys) {
			if (d.isDestroyed()) {
				long dt = d.diedAt < 0 ? 0 : now - d.diedAt;
				if (dt < SHATTER_MILLIS)
					drawShatter(g, d.getPositionX() + WIDTH / 2,
							d.getPositionY() + HEIGHT / 2,
							dt / (float) SHATTER_MILLIS, 10, 50);
				continue;
			}
			alpha(g, 1f);
			g.drawImage(this.bodyImage, d.getPositionX(), d.getPositionY(),
					WIDTH, HEIGHT, null);
		}
		alpha(g, 1f);
	}

	private void drawDrones(final Graphics2D g, final long now) {
		for (Drone d : this.drones) {
			if (d.ship.isDestroyed()) {
				long dt = d.diedAt < 0 ? 0 : now - d.diedAt;
				if (dt < SHATTER_MILLIS)
					drawShatter(g, d.ship.getPositionX() + DRONE_WIDTH / 2,
							d.ship.getPositionY() + DRONE_HEIGHT / 2,
							dt / (float) SHATTER_MILLIS, 6, 24);
				continue;
			}
			g.drawImage(this.droneImage, d.ship.getPositionX(),
					d.ship.getPositionY(), DRONE_WIDTH, DRONE_HEIGHT, null);
		}
	}

	private void drawRain(final Graphics2D g, final long t) {
		if (t >= RAIN_TELL)
			return;
		float blink = (t / 100) % 2 == 0 ? 1f : 0.5f;
		for (int x : this.rainXs) {
			alpha(g, 0.35f * blink);
			g.setColor(this.color);
			g.fill(new Ellipse2D.Double(x - 8, RAIN_Y - 8, 16, 16));
			alpha(g, blink);
			g.setColor(Color.WHITE);
			g.fillRect(x - 6, RAIN_Y, 12, 1);
			g.fillRect(x, RAIN_Y - 6, 1, 12);
			// A faint line shows where it will fall.
			alpha(g, 0.18f * blink);
			g.setColor(this.color);
			for (int y = RAIN_Y + 12; y < groundY(); y += 12)
				g.fillRect(x, y, 1, 6);
		}
		alpha(g, 1f);
	}

	private void drawRicochet(final Graphics2D g, final long t) {
		Rectangle r = ricochetBounds(t);
		if (r == null)
			return;
		double cx = r.getCenterX(), cy = r.getCenterY();
		// Trail.
		for (int k = 4; k >= 1; k--) {
			Rectangle p = ricochetBounds(t - k * 40L);
			if (p == null)
				continue;
			alpha(g, 0.12f * (5 - k));
			g.setColor(this.color);
			g.fill(diamond(p.getCenterX(), p.getCenterY(), 6, 9));
		}
		alpha(g, 0.3f);
		g.setColor(this.color);
		g.fill(new Ellipse2D.Double(cx - 14, cy - 14, 28, 28));
		alpha(g, 1f);
		g.setColor(this.color);
		g.fill(diamond(cx, cy, 8, 11));
		g.setColor(lift(this.color, 0.5));
		g.fill(diamond(cx - 2, cy - 2, 3, 6));
		g.setColor(new Color(14, 12, 20));
		g.setStroke(new BasicStroke(1f));
		g.draw(diamond(cx, cy, 8, 11));
		alpha(g, 1f);
	}

	private void drawCage(final Graphics2D g, final long t) {
		float a = 1f;
		long shatterStart = CAGE_IN + CAGE_HOLD;
		List<Rectangle> walls = cageWalls(Math.min(t, shatterStart - 1));
		if (t >= shatterStart)
			a = Math.max(0f, 1f - (t - shatterStart) / (float) CAGE_SHATTER);
		for (Rectangle w : walls) {
			boolean left = w.x == 0;
			int edge = left ? w.x + w.width : w.x;
			alpha(g, 0.28f * a);
			g.setColor(this.color);
			g.fill(w);
			// Crystal edge facing the gap: jagged spikes.
			alpha(g, 0.9f * a);
			Path2D spikes = new Path2D.Double();
			spikes.moveTo(edge, w.y);
			for (int y = w.y; y < w.y + w.height; y += 16) {
				spikes.lineTo(edge + (left ? 8 : -8), y + 8);
				spikes.lineTo(edge, y + 16);
			}
			spikes.lineTo(edge, w.y + w.height);
			spikes.closePath();
			g.fill(spikes);
			g.setColor(lift(this.color, 0.55));
			g.setStroke(new BasicStroke(1.5f));
			g.drawLine(edge, w.y, edge, w.y + w.height);
			// Facet lines inside the wall.
			alpha(g, 0.35f * a);
			for (int y = w.y + 20; y < w.y + w.height; y += 40)
				g.drawLine(w.x, y, w.x + w.width, y - 12);
			g.drawLine(w.x, w.y, w.x + w.width, w.y);
		}
		if (t >= shatterStart)
			for (Rectangle w : walls)
				drawShatter(g, (int) w.getCenterX(), (int) w.getCenterY(),
						(t - shatterStart) / (float) CAGE_SHATTER, 12, 60);
		alpha(g, 1f);
	}

	private void drawWarp(final Graphics2D g, final long t) {
		// Dotted path while she cracks.
		if (t < WARP_TELL) {
			float blink = (t / 100) % 2 == 0 ? 0.8f : 0.4f;
			alpha(g, blink);
			g.setColor(lift(this.color, 0.3));
			for (int i = 0; i <= 40; i++) {
				double[] p = warpPoint(i / 40.0);
				g.fillRect((int) p[0] - 1, (int) p[1] - 1, 3, 3);
			}
			// Where she will reform.
			int x = this.warpToX;
			g.drawRect(x - WIDTH / 2, this.warpY - HEIGHT / 2, WIDTH, HEIGHT);
		}
		if (t >= WARP_TELL && t < WARP_TELL + 250)
			drawShatter(g, this.warpFromX, this.warpY,
					(t - WARP_TELL) / 250f, 12, 30);
		for (Rectangle s : warpShards(t)) {
			alpha(g, 0.3f);
			g.setColor(this.color);
			g.fill(new Ellipse2D.Double(s.getCenterX() - 7, s.getCenterY() - 7, 14, 14));
			alpha(g, 1f);
			g.setColor(lift(this.color, 0.35));
			g.fill(diamond(s.getCenterX(), s.getCenterY(), 4, 6));
		}
		alpha(g, 1f);
	}

	// =====================================================================
	// Art (palette: k outline, h highlight, b base, m mid, d dark, w white,
	// c core; tinted with the rarity colour; . see-through)
	// =====================================================================

	/** Boss art, 40 x 24 (drawn at 2x): one crystal ship. */
	private static final String[] ART = {
		"..........k.......khmk.......k..........",
		".....kk..khk.....khhmmk.....khk..kk.....",
		"....khhkkkhk.....khhmmk.....khkkkhhk....",
		"..kkmhhhhkhk....khhhmmmk....khkhhhhmkk..",
		"kkmhhhhhhhhkk...khhhmmmk...kkhhhhhhhhmkk",
		"mmmmmhhhhhhhhk.khhhhmmmmk.khhhhhhhhmmmmm",
		"kmmmmmmmhhhhhhkkhhhhmmmmkkmhhhhhmmmmmmmk",
		".kmmmmmmmmhhhhhhhhhhmmmmmmmhhhmmmmmmmmk.",
		"..kmmmmmmmmmhhhbhhhccmmmbmmhmmmmmmmmmk..",
		"...kkmmmmmmmmmbbbhccccmbbbmmmmmmmmmkk...",
		".....kmmmmmmmmbbbbwccwbbbbmmmmmmmmk.....",
		"......kmmmmmmmmmmccccccmmmmmmmmmmk......",
		".......kmmmmmmmmccccccccmmmmmmmmk.......",
		"........kkkkkkmmmccccccmmmkkkkkk........",
		"........kbbbbbbmmmccccmmmbbbbbbk........",
		".......kbbbbbbbmmmccccmmmbbbbbbbk.......",
		"......kbbbbbbdddmmmccmmmdddbbbbbbk......",
		".....kbddddddbbbmmmmmmmmbbbddddddbk.....",
		"....kddddddddbhbbmmmmmmbbmbddddddddk....",
		"...kddddkkkkkbhbkmmmmmmkbmbkkkkkddddk...",
		"..kdkkkk.....khbkkmmmmkkbmk.....kkkkdk..",
		"...k.........khbkkmmmmkkbmk.........k...",
		".............khk..kmmk..kmk.............",
		".............kbk..kmmk..kbk............."
	};

	/** Mythic minion: small shard drone, 12 x 8 (drawn at 2x). */
	private static final String[] DRONE_ART = {
		"............",
		"k....kk....k",
		"hk..khhk..kh",
		"bhkkhbbhkkhb",
		".mbhcccchbm.",
		"..mbbccbbm..",
		"...kmbbmk...",
		".....kk....."
	};
}
