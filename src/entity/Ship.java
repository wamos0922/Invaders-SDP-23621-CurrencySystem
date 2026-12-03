package entity;


import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import endless.EndlessCardManager;
import endless.DefensiveCardMechanics;
import endless.EndlessCardSelection;
import engine.EndlessMode;
import engine.Cooldown;
import engine.Core;
import engine.DrawManager.SpriteType;

/**
 * Implements a ship, to be controlled by the player.
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 *
 */
public class Ship extends Entity {

	/** Speed of the bullets shot by the ship. */
	private static final int BULLET_SPEED = -6;
	/** Distance in px from the ship's center to each barrel of a two-way ship. */
	private static final int BARREL_OFFSET = 8;

	/**
	 * Types of player ships. Each type has its own speed, shooting interval
	 * and sprite.
	 */
	/**
	 * Types of player ships. Each type has its own speed, shooting interval
	 * and sprite.
	 */
	public enum ShipType {
		/** Standard ship. */
		STANDARD(2, 750, SpriteType.Ship),
		/** Ship with a high movement speed. */
		FAST_MOVE(4, 750, SpriteType.ShipFastMove),
		/** Ship that shoots a bullet from each of its two barrels. */
		TWO_WAY(1, 1000, SpriteType.ShipTwoWay),
		/** Ship with a high rate of fire. */
		FAST_ATTACK(2, 375, SpriteType.ShipFastAttack),
		/** Ship with a large projectile. */
		BIG_BULLET(2, 1000, SpriteType.ShipBigBullet);

		/** Movement of the ship for each unit of time. */
		private final int speed;
		/** Time between shots, in milliseconds. */
		private final int shootingInterval;
		/** Sprite of the ship while it is not destroyed. */
		private final SpriteType idleSprite;

		/**
		 * Constructor, establishes the properties of the ship type.
		 *
		 * @param speed
		 *            Movement of the ship for each unit of time.
		 * @param shootingInterval
		 *            Time between shots, in milliseconds.
		 * @param idleSprite
		 *            Sprite of the ship while it is not destroyed.
		 */
		ShipType(final int speed, final int shootingInterval,
		         final SpriteType idleSprite) {
			this.speed = speed;
			this.shootingInterval = shootingInterval;
			this.idleSprite = idleSprite;
		}

		/**
		 * Read-only stats, so the Shop and Customize screens can show them
		 * without keeping their own copy (GoG - Currency System).
		 *
		 * @return Movement of the ship for each unit of time.
		 */
		public int getSpeed() {
			return this.speed;
		}

		/** @return Time between shots, in milliseconds. */
		public int getShootingInterval() {
			return this.shootingInterval;
		}

		/** @return Bullets fired per shot. */
		public int getBulletsPerShot() {
			return this == TWO_WAY ? 2 : 1;
		}

		/** @return Sprite of the ship while it is not destroyed. */
		public SpriteType getIdleSprite() {
			return this.idleSprite;
		}
	}

	/** Type of this ship. */
	private final ShipType type;
	/** Sprite drawn while the ship is not destroyed: the type's own, or a shape skin's. */
	private SpriteType idleSprite;

	/**
	 * AUTHORED BY: VFX TEAM (effection)
	 *
	 * Blink settings for low health.
	 */
	private static final int BLINK_INTERVAL = 200;
	private static final Color BASE_COLOR = Color.GREEN;
	private static final Color BLINK_COLOR = new Color(255, 60, 60);

	/** Colour of the ship when not blinking; changed by skins (GoG). */
	private Color skinColor = BASE_COLOR;

	/**
	 * When the ship last fired (0 = not yet). The next shot is allowed once
	 * the current interval has passed since then, so a fire-rate change
	 * (Pickup Rush, Bullet Storm, items) moves the next shot instead of
	 * resetting the timer (GOG-89 review).
	 */
	private long lastShotAt;
	/** Last time the separate Endless Piercing Bullet volley fired. */
	private long lastPiercingShotAt;
	/** Time spent inactive between hits. */
	private Cooldown destructionCooldown;
	/** Extra shots per second from items, added to the base rate (Team CS). */
	private double itemFireRateBonus;
	/** Extra bullet speed from items, added to the base speed (Team CS). */
	private double itemBulletSpeedBonus;
	/** Extra movement speed from items, added to the base speed (Team CS). */
	private int itemMovementSpeedBonus;
	/** Skill tree factors (GOG-89): speed, fire rate, bullet speed, size. */
	private double skillSpeed = 1.0;
	private double skillFireRate = 1.0;
	/** Multiplier for normal bullets from the Endless Rapid Fire card. */
	private double endlessFireRateFactor = 1.0;
	private double skillBulletSpeed = 1.0;
	private double skillBulletSize = 1.0;
	/** Part of a pixel not moved yet, so +8% speed adds up over frames. */
	private double moveCarry;
	/** Current time between shots, in milliseconds. */
	private int shootingIntervalMillis;
	/** Bullets of the last shot, for skill nodes (GOG-89). */
	private final List<Bullet> lastShot = new ArrayList<Bullet>();

	/**
	 * AUTHORED BY: VFX TEAM (effection)
	 *
	 * Blink state for low health.
	 */
	private Cooldown blinkCooldown;
	private boolean blinking;
	private boolean blinkOn;

	/** Tint of the ship while frozen by a Polar bullet (GoG, GOG-84). */
	private static final Color FROZEN_COLOR = EnemyType.FREEZE_BULLET_COLOR;
	/** Time left frozen: no moving, no shooting (GoG, GOG-84). */
	private Cooldown freezeCooldown;
	/** True while the frozen tint is applied, to restore the colour once. */
	private boolean frozenTint;
	/** Story Commander halo: half movement speed for 2.5 seconds. */
	private static final long HALO_SLOW_MILLIS = 2500L;
	private long haloSlowUntil;

	/**
	 * Constructor, establishes the ship's properties.
	 *
	 * @param positionX
	 *            Initial position of the ship in the X axis.
	 * @param positionY
	 *            Initial position of the ship in the Y axis.
	 */
	public Ship(final int positionX, final int positionY) {
		this(positionX, positionY, ShipType.STANDARD);
	}

	/**
	 * Constructor, establishes the ship's properties.
	 *
	 * @param positionX
	 *            Initial position of the ship in the X axis.
	 * @param positionY
	 *            Initial position of the ship in the Y axis.
	 * @param type
	 *            Type of the ship, which defines its speed and sprite.
	 */
	public Ship(final int positionX, final int positionY, final ShipType type) {
		super(positionX, positionY, 13 * 2, 8 * 2, Color.GREEN);

		this.type = type;
		this.idleSprite = type.idleSprite;
		this.spriteType = this.idleSprite;
		this.shootingIntervalMillis = type.shootingInterval;
		this.lastPiercingShotAt = System.currentTimeMillis();
		this.destructionCooldown = Core.getCooldown(1000);
		this.freezeCooldown = Core.getCooldown(EnemyType.FREEZE_MILLIS);

		/**
		 * AUTHORED BY: VFX TEAM (effection)
		 */
		this.blinkCooldown = Core.getCooldown(BLINK_INTERVAL);
	}

	/**
	 * Moves the ship speed uni ts right, or until the right screen border is
	 * reached.
	 */
	public final void moveRight() {
		this.positionX += nextStep();
	}

	/**
	 * Moves the ship speed units left, or until the left screen border is
	 * reached.
	 */
	public final void moveLeft() {
		this.positionX -= nextStep();
	}

	/**
	 * @return Whole pixels to move this frame. Skill bonuses can make the
	 *         speed a fraction (e.g. 4.32), so the leftover is kept for the
	 *         next frame (GOG-89).
	 */
	private int nextStep() {
		double exact = exactSpeed() + this.moveCarry;
		int whole = (int) exact;
		this.moveCarry = exact - whole;
		return whole;
	}

	/** @return Speed in pixels per frame, with item and skill bonuses. */
	private double exactSpeed() {
		double endlessThrusterFactor = 1.0;
		if (EndlessMode.isEnabled()) {
			int level = EndlessCardSelection.getCardLevel(
					EndlessCardManager.EVASIVE_THRUSTERS);
			endlessThrusterFactor += DefensiveCardMechanics.thrusterBonusPercent(level) / 100.0;
		}
		return (this.type.speed + this.itemMovementSpeedBonus)
				* this.skillSpeed * endlessThrusterFactor
				* (isHaloSlowedAt(System.currentTimeMillis()) ? .5 : 1.0);
	}

	/**
	 * Shoots the normal volley. Endless Multiple Shot replaces that volley
	 * with a 3/5/7-bullet spread; only its middle bullet is exposed to the
	 * normal bullet-upgrade hooks. Piercing Bullet is a separate attack.
	 *
	 * @param bullets
	 *            List of bullets on screen, to add the new bullet.
	 * @return Checks if the bullet was shot correctly.
	 */
	public final boolean shoot(final Set<Bullet> bullets) {
		if (isFrozen())
			return false;
		long now = System.currentTimeMillis();
		if (now - this.lastShotAt >= this.shootingIntervalMillis) {
			this.lastShotAt = now;
			final int centerX = positionX + this.width / 2;
			final int bulletSpeed = (int) Math.round(BULLET_SPEED
					* this.skillBulletSpeed)
					- (int) Math.round(this.itemBulletSpeedBonus);
			this.lastShot.clear();

			int multipleShotLevel = endlessCardLevel(
					EndlessCardManager.MULTIPLE_SHOT);
			if (multipleShotLevel > 0) {
				int count = EndlessCardManager.getCard(
						EndlessCardManager.MULTIPLE_SHOT)
						.getLevelValue(multipleShotLevel);
				int middle = count / 2;
				for (int i = 0; i < count; i++) {
					Bullet bullet = createNormalBullet(centerX, bulletSpeed);
					bullet.setSpeedX(i - middle);
					bullets.add(bullet);
					// SkillShots / capstones / future bullet cards receive
					// only the centre projectile, never the outer spread.
					if (i == middle)
						this.lastShot.add(bullet);
				}
			} else if (this.type == ShipType.TWO_WAY) {
				Bullet left = BulletPool.getBullet(centerX - BARREL_OFFSET,
						positionY, bulletSpeed);
				Bullet right = BulletPool.getBullet(centerX + BARREL_OFFSET,
						positionY, bulletSpeed);
				bullets.add(left);
				bullets.add(right);
				this.lastShot.add(left);
				this.lastShot.add(right);
			} else {
				Bullet bullet = createNormalBullet(centerX, bulletSpeed);
				bullets.add(bullet);
				this.lastShot.add(bullet);
			}

			// This attack has its own 2-second timer and uses base bullet
			// speed; it does not receive Rapid Fire or normal-bullet bonuses.
			addPiercingBullets(bullets, centerX, now);
			return true;
		}
		return false;
	}

	/** Creates a normal projectile, retaining the Big Bullet ship's size. */
	private Bullet createNormalBullet(final int centerX, final int bulletSpeed) {
		if (this.type == ShipType.BIG_BULLET) {
			return BulletPool.getCustomBullet(centerX, positionY, bulletSpeed,
					(int) Math.round(9 * 2 * this.skillBulletSize),
					(int) Math.round(15 * 2 * this.skillBulletSize));
		}
		return BulletPool.getBullet(centerX, positionY, bulletSpeed);
	}

	/** Current card level, or zero outside Endless Mode. */
	private static int endlessCardLevel(final String cardId) {
		return EndlessMode.isEnabled()
				? EndlessCardSelection.getCardLevel(cardId) : 0;
	}

	/**
	 * Adds the separate Piercing Bullet volley every two seconds. These
	 * projectiles pierce through multiple enemies and deliberately stay out
	 * of lastShot so normal bullet upgrades affect only the normal volley.
	 */
	private void addPiercingBullets(final Set<Bullet> bullets,
			final int centerX, final long now) {
		int level = endlessCardLevel(EndlessCardManager.PIERCING_BULLET);
		if (level == 0 || now - this.lastPiercingShotAt < 2000L)
			return;

		int count = EndlessCardManager.getCard(
				EndlessCardManager.PIERCING_BULLET).getLevelValue(level);
		for (int i = 0; i < count; i++) {
			// Even-sized volleys stay symmetric around the ship centre.
			int spread = count == 1 ? 0
					: (i < count / 2 ? i - count / 2
							: i - count / 2 + 1);
			Bullet bullet = BulletPool.getBullet(
					centerX + spread * 4, positionY, BULLET_SPEED);
			bullet.setSpeedX(spread);
			bullet.setPierce(Integer.MAX_VALUE);
			bullets.add(bullet);
		}
		this.lastPiercingShotAt = now;
	}

	/**
	 * Sets the bonuses items add on top of the base fire rate and bullet
	 * speed (Team CS - Item System). The base values stay unchanged; with
	 * both bonuses at 0 the ship shoots exactly as before.
	 *
	 * @param fireRateBonus
	 *            Extra shots per second.
	 * @param bulletSpeedBonus
	 *            Extra bullet speed in pixels per frame.
	 */
	public final void setItemBonuses(final double fireRateBonus,
	                                 final double bulletSpeedBonus) {
		setItemBonuses(fireRateBonus, bulletSpeedBonus, 0);
	}

	/**
	 * Same as {@link #setItemBonuses(double, double)}, plus extra movement
	 * speed (e.g. the boost item), added on top of the base speed and rounded
	 * to whole pixels per frame.
	 *
	 * @param fireRateBonus
	 *            Extra shots per second.
	 * @param bulletSpeedBonus
	 *            Extra bullet speed in pixels per frame.
	 * @param movementSpeedBonus
	 *            Extra movement speed in pixels per frame.
	 */
	public final void setItemBonuses(final double fireRateBonus,
	                                 final double bulletSpeedBonus, final double movementSpeedBonus) {
		this.itemMovementSpeedBonus = (int) Math.round(Math.max(0,
				movementSpeedBonus));
		this.itemBulletSpeedBonus = Math.max(0, bulletSpeedBonus);
		double bonus = Math.max(0, fireRateBonus);
		if (bonus != this.itemFireRateBonus) {
			this.itemFireRateBonus = bonus;
			updateShootingInterval();
		}
	}

	/**
	 * Sets the skill tree bonuses of this ship (GOG-89), as factors: 1.0 is
	 * no change, 1.16 is +16%. Item bonuses still add on top.
	 *
	 * @param speed
	 *            Movement speed factor.
	 * @param fireRate
	 *            Shots per second factor.
	 * @param bulletSpeed
	 *            Bullet speed factor.
	 * @param bulletSize
	 *            Bullet size factor (Big Bullet's shell only).
	 */
	public final void setSkillBonuses(final double speed,
	                                  final double fireRate, final double bulletSpeed,
	                                  final double bulletSize) {
		this.skillSpeed = Math.max(0.1, speed);
		this.skillBulletSpeed = Math.max(0.1, bulletSpeed);
		this.skillBulletSize = Math.max(0.1, bulletSize);
		double newSkillFireRate = Math.max(0.1, fireRate);
		boolean changed = newSkillFireRate != this.skillFireRate;
		this.skillFireRate = newSkillFireRate;

		int rapidFireLevel = endlessCardLevel(EndlessCardManager.RAPID_FIRE);
		double newEndlessFactor = rapidFireLevel == 0 ? 1.0
				: 1.0 + EndlessCardManager.getCard(
						EndlessCardManager.RAPID_FIRE)
						.getLevelValue(rapidFireLevel) / 100.0;
		if (Math.abs(newEndlessFactor - this.endlessFireRateFactor) > 1e-9) {
			this.endlessFireRateFactor = newEndlessFactor;
			changed = true;
		}
		if (changed)
			updateShootingInterval();
	}

	/**
	 * (base shots per second x skill factor) + (item bonus) -> time
	 * between shots.
	 */
	private void updateShootingInterval() {
		double perSecond = (1000.0 / this.type.shootingInterval
				* this.skillFireRate + this.itemFireRateBonus)
				* this.endlessFireRateFactor;
		this.shootingIntervalMillis = (int) Math.round(1000.0 / perSecond);
	}

	/** @return The bullets of the last shot, left to right (GOG-89). */
	public final List<Bullet> getLastShot() {
		this.lastShot.sort((a, b) -> a.getPositionX() - b.getPositionX());
		return Collections.unmodifiableList(this.lastShot);
	}

	/**
	 * @return Time between shots right now, in milliseconds, with item and
	 *         skill bonuses (GOG-89).
	 */
	public final int getShootingIntervalMillis() {
		return this.shootingIntervalMillis;
	}

	/**
	 * Paints the ship in a skin colour (GoG - Currency System). The

	 /**
	 * Paints the ship in a skin colour (GoG - Currency System). The
	 * low-health blink still flashes red and returns to this colour.
	 *
	 * @param color
	 *            Skin colour; null goes back to the standard green.
	 */
	public final void setSkinColor(final Color color) {
		this.skinColor = color == null ? BASE_COLOR : color;
		if (!this.blinkOn && !isFrozen())
			setColor(this.skinColor);
	}

	/**
	 * Draws the ship with another shape (A1 - ship skins). Only the sprite
	 * changes: hitbox, speed and shooting stay those of the ship type.
	 *
	 * @param sprite
	 *            Sprite to use while the ship is not destroyed; null goes
	 *            back to the ship type's own sprite.
	 */
	public final void setShapeSprite(final SpriteType sprite) {
		this.idleSprite = sprite == null ? this.type.idleSprite : sprite;
		if (!isDestroyed())
			this.spriteType = this.idleSprite;
	}

	/** Equipped shape even while the ship is temporarily destroyed. */
	public final SpriteType getIdleSprite() {
		return this.idleSprite;
	}

	/**
	 * Updates status of the ship.
	 */
	public final void update() {
		if (!this.destructionCooldown.checkFinished())
			this.spriteType = SpriteType.ShipDestroyed;
		else
			this.spriteType = this.idleSprite;

		/**
		 * AUTHORED BY: VFX TEAM (effection)
		 *
		 * Toggle color each BLINK_INTERVAL ms.
		 */
		if (this.blinking && this.blinkCooldown.checkFinished()) {
			this.blinkOn = !this.blinkOn;
			setColor(this.blinkOn ? BLINK_COLOR : this.skinColor);
			this.blinkCooldown.reset();
		}

		// Frozen by a Polar bullet: tinted until the freeze ends (GOG-84).
		boolean frozen = isFrozen();
		if (frozen)
			setColor(FROZEN_COLOR);
		else if (this.frozenTint)
			setColor(this.blinkOn ? BLINK_COLOR : this.skinColor);
		this.frozenTint = frozen;
	}

	/**
	 * GOG-105: Show the normal ship during non-fatal hit recovery without
	 * resetting or shortening the original damage-protection cooldown.
	 * The no-argument update remains available for the final-life explosion.
	 *
	 * @param canRecover True when the player has lives remaining.
	 */
	public final void update(final boolean canRecover) {
		update();
		if (canRecover && isDestroyed()) {
			this.spriteType = this.idleSprite;
		}
	}

	/**
	 * Freezes the ship for {@link EnemyType#FREEZE_MILLIS}: it can't move
	 * or shoot (GoG, GOG-84). A freeze that lands while the ship is already
	 * frozen is ignored, so the player can't be locked forever.
	 *
	 * @return True if the ship was frozen by this call.
	 */
	public final boolean freeze() {
		if (isFrozen() || isDestroyed())
			return false;
		this.freezeCooldown.reset();
		return true;
	}

	/** @return True while the ship is frozen and can't move or shoot. */
	public final boolean isFrozen() {
		return !this.freezeCooldown.checkFinished();
	}

	/** The halo affects movement only, not firing or lives. Repeated hits refresh it. */
	public final void slowFromHalo() {
		this.haloSlowUntil = System.currentTimeMillis() + HALO_SLOW_MILLIS;
	}

	public final boolean isHaloSlowedAt(final long now) {
		return now < this.haloSlowUntil;
	}

	public final void clearHaloSlow() { this.haloSlowUntil = 0; }

	/**
	 * Pushes the end of the freeze back by the time the game was paused,
	 * so pausing doesn't use up the freeze.
	 *
	 * @param pausedMilliseconds
	 *            How long the game was paused.
	 */
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.freezeCooldown.delayBy(pausedMilliseconds);
		if (pausedMilliseconds > 0 && isHaloSlowedAt(System.currentTimeMillis() - pausedMilliseconds))
			this.haloSlowUntil += pausedMilliseconds;
		if (pausedMilliseconds > 0)
			this.lastPiercingShotAt += pausedMilliseconds;
	}

	/**
	 * AUTHORED BY: VFX TEAM (effection)
	 *
	 * Turns low-health blinking on or off.
	 *
	 * @param blinking
	 *            True to start blinking.
	 */
	public final void setBlinking(final boolean blinking) {
		if (this.blinking == blinking)
			return;
		this.blinking = blinking;
		this.blinkOn = false;
		setColor(this.skinColor);
		this.blinkCooldown.reset();
	}

	/**
	 * Switches the ship to its destroyed state.
	 */
	public final void destroy() {
		this.destructionCooldown.reset();
	}

	/**
	 * Checks if the ship is destroyed.
	 *
	 * @return True if the ship is currently destroyed.
	 */
	public final boolean isDestroyed() {
		return !this.destructionCooldown.checkFinished();
	}

	/**
	 * Getter for the ship's speed.
	 *
	 * @return Speed of the ship, including item and skill bonuses, rounded
	 *         to whole pixels per frame.
	 */
	public final int getSpeed() {
		return (int) Math.round(exactSpeed());
	}

	/**
	 * Returns one fractional-carry movement step for free-roam vertical input.
	 * This keeps small percentage bonuses effective in every direction.
	 */
	public final int getMovementStep() {
		return nextStep();
	}

	/**
	 * Base movement speed without item bonuses (Team CS - Item System).
	 *
	 * @return Base speed in pixels per frame.
	 */
	public final int getBaseSpeed() {
		return this.type.speed;
	}

	/**
	 * Base fire rate without item bonuses (Team CS - Item System).
	 *
	 * @return Base shots per second.
	 */
	public final double getBaseFireRate() {
		return 1000.0 / this.type.shootingInterval;
	}

	/**
	 * Getter for the ship's type.
	 *
	 * @return Type of the ship.
	 */
	public final ShipType getType() {
		return this.type;
	}
}
