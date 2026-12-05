package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

import endless.EndlessCardSelection;
import endless.EndlessCardManager;
import endless.OffensiveCardMechanics;
import endless.DefensiveCardMechanics;
import endless.EndlessDefensiveState;
import endless.EndlessCardVisuals;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import story.StoryMusic;
import engine.CoinDropManager;
import engine.Cooldown;
import engine.CombatHealthHud;
import engine.Core;
import engine.DrawManager;
import engine.CurrencyManager;
import engine.DailyChallenge;
import engine.DeveloperGame;
import engine.EndlessMode;
import engine.StaminaManager;
import engine.StoryRun;
import engine.StoryReplay;
import engine.StoryLevelRewards;
import engine.GameSettings;
import engine.GameState;
import engine.Achievement;
import engine.DamageDimEffect;
import engine.LightningChain;
import engine.GameEvents;
import engine.GlitchEffect;
import engine.PurchaseManager;
import engine.MeteorManager;
import engine.ScreenShake;
import engine.PointsEffect;
import engine.PlayerSounds;
import engine.soundEngine.ItemSounds;
import entity.AIWarship;
import entity.Bullet;
import entity.BulletPool;
import entity.Coin;
import entity.CoinPool;
import entity.EnemyShip;
import entity.Boss;
import entity.EnemyType;
import entity.FinalBoss;
import entity.TempestQueen;
import entity.AICommander;
import entity.SuperweaponFight;
import entity.EnemyShipFormation;
import entity.RingDreadnought;
import entity.Entity;
import entity.Particle;
import entity.Ship;
import item.ItemSystem;
import skilltree.SkillArmor;
import skilltree.SkillCapstones;
import skilltree.SkillEffects;
import skilltree.SkillSalvage;
import skilltree.SkillShots;
import skilltree.SkillStat;
import item.ItemAPI.EventType;
import item.ItemAPI.ItemEvent;

/**
 * Implements the game screen, where the action happens.
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 *
 */
public class GameScreen extends Screen {

	/** Milliseconds until the screen accepts user input. */
	private static final int INPUT_DELAY = 6000;
	/** Bonus score for each life remaining at the end of the level. */
	private static final int LIFE_SCORE = 100;
	/** Minimum time between bonus ship's appearances. */
	private static final int BONUS_SHIP_INTERVAL = 20000;
	/** Maximum variance in the time between bonus ship's appearances. */
	private static final int BONUS_SHIP_VARIANCE = 10000;
	/** Time until bonus ship explosion disappears. */
	private static final int BONUS_SHIP_EXPLOSION = 500;
	/** Time from finishing the level to screen change. */
	private static final int SCREEN_CHANGE_INTERVAL = 1500;
	// Game over animation timings. AUTHORED BY: VFX TEAM (Effection)
	/** Pause after the player ship explodes, before enemies disappear. */
	private static final int GAME_OVER_PAUSE = 500;
	/** Time between the first enemy rows starting to shrink on game over. */
	private static final int GAME_OVER_ROW_INTERVAL_START = 400;
	/** Fastest time between enemy rows starting to shrink on game over. */
	private static final int GAME_OVER_ROW_INTERVAL_MIN = 250;
	/** Reduction of the row interval after each enemy row starts. */
	private static final int GAME_OVER_ROW_INTERVAL_STEP = 50;
	/** Time an enemy takes to shrink and fade out on game over. */
	private static final int GAME_OVER_SHRINK_DURATION = 450;
	/** Time after the last enemy disappears before the banner appears. */
	private static final int GAME_OVER_LAST_ROW_HOLD = 400;
	/** Text of the game over banner. */
	private static final String GAME_OVER_TEXT = "GAME OVER";
	/** Time between each letter of the game over banner appearing. */
	private static final int GAME_OVER_TYPE_INTERVAL = 100;
	/** Time the game over banner stays on or off while blinking. */
	private static final int GAME_OVER_BLINK_INTERVAL = 200;
	/** Number of times the game over banner blinks. */
	private static final int GAME_OVER_BLINK_COUNT = 3;
	/** Time the game over banner stays steady before fading out. */
	private static final int GAME_OVER_TEXT_HOLD = 600;
	/** Time the fade to black takes before the game over menu. */
	private static final int GAME_OVER_FADE_DURATION = 800;
	/** How long an achievement unlock popup remains visible. */
	private static final int ACHIEVEMENT_POPUP_INTERVAL = 3000;
	/** Time used for the popup to slide in. */
	private static final int ACHIEVEMENT_POPUP_SLIDE_IN = 250;
	/** Time used for the popup to slide out. */
	private static final int ACHIEVEMENT_POPUP_SLIDE_OUT = 350;
	/** Height of the interface separation line. */
	private static final int SEPARATION_LINE_HEIGHT = 40;
	/** Distance between the lines of a boss warning (GOG-77). */
	private static final int WARNING_LINE_HEIGHT = 22;
	/** Speed of a Mite's shrapnel bullets (GOG-86). */
	private static final int MITE_SHRAPNEL_SPEED = 4;
	/**
	 * Highest the ship may fly in endless free roam (GOG-7): below the HUD,
	 * the item slots and the bonus ship's lane.
	 */
	private static final int FREE_ROAM_TOP = SEPARATION_LINE_HEIGHT + 36;
	/** Distance from the bottom of the screen to the ship's starting row. */
	private static final int SHIP_ROW_FROM_BOTTOM = 30;
	/** Lives at or below this value start the glitch. */
	private static final int LOW_HEALTH_LIVES = 1;
	/** Low-life effect duration (ms). */
	private static final int LOW_HEALTH_EFFECT_DURATION = 5000;
	/** Coins awarded when a regular enemy's drop chance succeeds. */
	private static final int COIN_VALUE = 1;
	/** Coins guaranteed when the special bonus ship is destroyed. */
	private static final int BONUS_COIN_VALUE = 5;
	/** Delay before the extra score boost popup follows the normal one (ms, Team CS). */
	private static final int SCORE_BOOST_POPUP_DELAY = 250;
	/** The extra score boost popup starts this much lower, so the two can be told apart (px, Team CS). */
	private static final int SCORE_BOOST_POPUP_OFFSET_Y = 14;
	/** Minimum time between two pause-key toggles, to debounce the key. */
	private static final int PAUSE_KEY_DEBOUNCE = 200;
	/** Minimum time between two pause-menu cursor moves. */
	private static final int PAUSE_SELECTION_DEBOUNCE = 200;

	/**
	 * Options listed in the pause menu, in the order they are drawn.
	 */
	private enum PauseOption {
		/** Closes the pause menu and continues the level. */
		RESUME("Resume"),
		/** Restarts the current level from the beginning. */
		RESTART("Restart"),
		/** Ends the run and returns to the score / main menu flow. */
		QUIT("Quit to menu");

		/** Text drawn for this option. */
		private final String label;

		PauseOption(final String label) {
			this.label = label;
		}

		/**
		 * @return Text drawn for this option.
		 */
		private String getLabel() {
			return this.label;
		}

		/**
		 * @return Option below this one, wrapping around to the top.
		 */
		private PauseOption next() {
			PauseOption[] values = values();
			return values[(this.ordinal() + 1) % values.length];
		}

		/**
		 * @return Option above this one, wrapping around to the bottom.
		 */
		private PauseOption previous() {
			PauseOption[] values = values();
			return values[(this.ordinal() - 1 + values.length) % values.length];
		}
	}

	/** Current game difficulty settings. */
	private GameSettings gameSettings;
	/** Current difficulty level number. */
	private int level;
	/** Formation of enemy ships. */
	private EnemyShipFormation enemyShipFormation;
	/** Player's ship. */
	private Ship ship;
	/** Warp In effect, null if not bought. AUTHORED BY: VFX TEAM (Effection) */
	private engine.WarpIn warpIn;
	/** Bonus enemy ship that appears sometimes. */
	private EnemyShip enemyShipSpecial;
	/** Minimum time between bonus ship appearances. */
	private Cooldown enemyShipSpecialCooldown;
	/** Time until bonus ship explosion disappears. */
	private Cooldown enemyShipSpecialExplosionCooldown;
	/** Time from finishing the level to screen change. */
	private Cooldown screenFinishedCooldown;

	// Game over animation state. AUTHORED BY: VFX TEAM (Effection)
	/** Time until the next enemy row explodes on game over. */
	private Cooldown gameOverRowCooldown;
	/** Current time between enemy rows starting to shrink on game over. */
	private int gameOverRowInterval;
	/** Enemies shrinking on game over, with the moment each one started. */
	private Map<EnemyShip, Long> shrinkingEnemies;
	/** Moment the last enemy disappeared, 0 while enemies remain. */
	private long gameOverLastEnemyGone;
	/** Moment the game over banner starts appearing. */
	private long gameOverBannerStart;
	/** Checks if the game over sequence is playing. */
	private boolean gameOverActive;
	/** Checks if the game over banner is shown. */
	private boolean showGameOverText;
	/** True once the player chose Quit to menu (GOG-187). */
	private boolean quitToMenu;

	/** Time until the achievement unlock popup closes. */
	private Cooldown achievementPopupCooldown;
	/** Achievement currently shown in the unlock popup. */
	private Achievement unlockedAchievement;
	/** Achievements waiting to be shown in the unlock popup. */
	private Queue<Achievement> achievementPopupQueue;
	/** Time when the current achievement popup started. */
	private long achievementPopupStartedAt;
	/** Set of all bullets fired by on screen ships. */
	private Set<Bullet> bullets;
	/** Last time the separate Endless RPG volley was launched. */
	private long lastRpgShotAt;
	/** Runtime Energy Shield and temporary barrier state for this level. */
	private final EndlessDefensiveState endlessDefensiveState =
			new EndlessDefensiveState();
	/** Time when the Energy Shield consumed its final charge; -1 when unused. */
	private long energyShieldBreakStartedAt = -1L;
	/** Whether the Freeze Enemy ambience loop is currently registered. */
	private boolean freezeAmbiencePlaying;
	/** Fractional frame accumulator used to slow enemy movement without slowing fire. */
	private double enemyMovementCarry;
	/** Short-lived orange blast rings and yellow card-lightning segments. */
	private final List<long[]> rpgExplosionMarks = new ArrayList<long[]>();
	private final List<long[]> cardLightningArcs = new ArrayList<long[]>();
	/** Set of coins currently dropped and falling on screen. */
	private Set<Coin> coins;
	/** Story background for this level, or null for endless mode (GOG-14). */
	private java.awt.image.BufferedImage storyBackground;
	/** Scrolling endless sector behind the waves, or null (GOG-137). */
	private engine.EndlessSectors endlessSector;
	/** Small animations on top of the story background (GOG-14). */
	private engine.StoryBackgroundEffects backgroundEffects;

	/** Coins picked up since this level (or its last restart) began. They
	 * are already banked in CurrencyManager, so a restart has to take them
	 * back, or restarting would be a free coin farm. */
	private int coinsCollectedThisLevel;
	/** Decides, with a low configurable chance, whether a kill drops a
	 * coin, so currency income doesn't scale 1:1 with kills. */
	private CoinDropManager coinDropManager;
	/** Current score. */
	private int score;
	/** Player lives left. */
	private int lives;
	/** Total bullets shot by the player. */
	private int bulletsShot;
	/** Total ships destroyed by the player. */
	private int shipsDestroyed;
	/** Total coins collected by the player. */
	private int coinsCollected;
	/** Moment the game starts. */
	private long gameStartTime;
	/** Short introduction for all Story levels (GOG-101). */
	private boolean quickStoryIntro;
	/** Checks if the level is finished. */
	private boolean levelFinished;
	/** GOG-9 collectible card drop shown after milestone waves are cleared. */
	private boolean cardPickupActive;
	private boolean cardPickupCollected;
	private double cardPickupX;
	private double cardPickupY;
	private long cardPickupStartedAt;
	/** True once the boss's clock was started at the end of the countdown (GOG-75). */
	private boolean bossFightStarted;
	/** Visual clock for the incoming-boss warning (GOG-101). */
	private long bossWarningStartedAt;
	private final BossWarningAlarm bossWarningAlarm = new BossWarningAlarm(
			() -> SoundManager.getInstance().playSfx(Sound.BOSS_WARNING),
			() -> SoundManager.getInstance().stopSfx(Sound.BOSS_WARNING));
	private final CombatHealthHud.Pulse lifeHud = new CombatHealthHud.Pulse();
	private final CombatHealthHud.Pulse bossHud = new CombatHealthHud.Pulse();

	/** Only new boss cues; existing player hit and pickup sounds remain unchanged. */
	private void playHealthCue(CombatHealthHud.Change change) {
		if (this.paused || this.levelFinished || this.lives <= 0) return;
		if (change == CombatHealthHud.Change.PHASE)
			SoundManager.getInstance().playSfx(Sound.BOSS_PHASE_CHANGE);
		else if (change == CombatHealthHud.Change.HEAL)
			SoundManager.getInstance().playSfx(Sound.BOSS_HEAL);
	}
	/**
	 * End of Act 1 (GOG-74): the black hole that swallows the player after
	 * the AI Warship is destroyed; null on every other level.
	 */
	private BlackHoleScene blackHole;
	/** GOG-101: presentation-only boss victory escape for Levels 20 and 30. */
	private StoryBossVictory bossVictory;
	/** True while a Stinger hit keeps the player at 1 life (GOG-86). */
	private boolean vulnerableActive;
	/** Lives the player had when the Stinger hit, given back later (GOG-86). */
	private int livesBeforeVulnerable;
	/** When the 1-life period ends (GOG-86). */
	private long vulnerableUntil;
	/** Sparkles from destroyed ships. AUTHORED BY: VFX TEAM (Effection) */
	private List<Particle> particles = new ArrayList<Particle>();
	/** Colors the sparkles can have. AUTHORED BY: VFX TEAM (Effection) */
	private static final Color[] SPARKLE_COLORS = { Color.WHITE,
			Color.YELLOW, Color.ORANGE, Color.CYAN };
	/** Checks if a bonus life is received. */
	private boolean bonusLife;
	/** Timer for the low-life effect. */
	private Cooldown lowHealthTimer;
	/** Lives in the last frame. */
	private int prevLives;
	/** True while the low-life effect is on. */
	private boolean lowHealthActive;

	/** Whether the player has taken actual damage during this run. */
	private boolean tookDamage;
	/** Dims the screen when the player is hit. */
	private DamageDimEffect damageDim;
	/** Lightning Chain kill effect. AUTHORED BY: VFX TEAM (Effection) */
	private LightningChain lightningChain;
	/** Test switch: java -Dvfx.lightning=true turns it on without buying. */
	private static final boolean LIGHTNING_ON = Boolean.getBoolean("vfx.lightning");
	/** Test switch: java -Dgame.invincible=true never loses a life (GOG-77 testing). */
	private static final boolean INVINCIBLE = Boolean.getBoolean("game.invincible");
	/** True when Lightning Chain is bought and switched on (or the test switch is on). */
	private boolean lightningOn;
	/** Glitch effect for low health. */
	private GlitchEffect glitch;
	/** Screen shake when an enemy is destroyed. */
	private ScreenShake screenShake;
	/** True if Comet Trail is bought and switched on. AUTHORED BY: VFX TEAM (Effection) */
	private boolean cometTrailOn;
	/** Bonus meteor and its diamonds. AUTHORED BY: VFX TEAM (Effection) */
	private MeteorManager meteors;
	/** Points shown when enemies are destroyed. AUTHORED BY: VFX TEAM (Effection) */
	private PointsEffect pointsEffect;
	/** Ghost Trail ship effect, null if not bought or switched off. AUTHORED BY: VFX TEAM (Effection) */
	private engine.GhostTrail ghostTrail;
	/** Diamonds earned this run but not yet cashed out; lost on death,
	 * banked into DiamondManager only when the player cashes out. */
	private int pendingDiamonds;
	/** Levels cleared alive during the current run. */
	private int levelsCompletedRun;
	/** Score boost popups waiting to be shown (Team CS): {due time, x, y, points, bonus ship 1/0}. */
	private List<long[]> scoreBoostPopups;
	/** Item system of this run (Team CS). Kept across levels by ItemSystem. */
	private ItemSystem items;
	/** Effects of the ship's unlocked skill tree nodes (GOG-89). */
	private SkillEffects skills;
	/** Armor skill nodes in this level: shields and blocked hits (GOG-89). */
	private SkillArmor armor;
	/** Specialty skill nodes that change shots and hits (GOG-89). */
	private SkillShots skillShots;
	/** Capstone skill nodes (GOG-91). */
	private SkillCapstones capstones;
	/** Left / right held last frame, to spot Blink Dash double-taps (GOG-91). */
	private boolean leftWasDown;
	private boolean rightWasDown;
	/** Item slot keys (1-9) held last frame, so holding a key uses it once. */
	private boolean[] itemSlotKeysHeld = new boolean[9];
	/** Skin chosen in Customize; animated skins change colour each frame (GoG). */
	private shop.Skin skin;
	/** Whether gameplay is currently paused. */
	private boolean paused;
	/** Wall-clock time when the current pause began. */
	private long pauseStartedAt;
	/** Time spent paused this wave, for endless play time (GOG-143). */
	private long pausedTotalMillis;
	/** Debounces the pause key so holding it doesn't toggle every frame. */
	private Cooldown pauseKeyCooldown;
	/** Mouse clicks and movement in the pause menu; new for each pause. */
	private KeyPresses pauseMouse;
	/** Debounces cursor moves in the pause menu. */
	private Cooldown pauseSelectionCooldown;
	/** Option the cursor is on in the pause menu. */
	private PauseOption pauseSelection;
	/** Score the level started with, restored by "Restart". */
	private final int initialScore;
	/** Lives the level started with (bonus life included), restored by
	 * "Restart". */
	private final int initialLives;
	/** Bullets-shot count the level started with, restored by "Restart". */
	private final int initialBulletsShot;
	/** Ships-destroyed count the level started with, restored by
	 * "Restart". */
	private final int initialShipsDestroyed;
	/** Pending diamonds the level started with, restored by "Restart". */
	private final int initialPendingDiamonds;

	/** Boss encounter; normal stages use enemyShipFormation instead. */
	private Boss midBoss;
	/** Final Story Level 40 encounter; absent in Endless and challenges. */
	private SuperweaponSequence superweaponSequence;
	private boolean superweaponRewarded;
	private boolean developerF8Held, developerF9Held;
	private static final boolean DEVELOPER = Boolean.getBoolean("game.developer");

	/**
	 * Constructor, establishes the properties of the screen.
	 *
	 * @param gameState
	 *            Current game state.
	 * @param gameSettings
	 *            Current game settings.
	 * @param bonusLife
	 *            Checks if a bonus life is awarded this level.
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 */
	public GameScreen(final GameState gameState,
	                  final GameSettings gameSettings, final boolean bonusLife,
	                  final int width, final int height, final int fps) {
		super(width, height, fps);

		this.gameSettings = gameSettings;
		this.bonusLife = bonusLife;
		this.level = gameState.getLevel();
		// GOG-14: each part of the story has its own background.
		this.storyBackground = EndlessMode.isEnabled() ? null
				: engine.StoryBackgrounds.forLevel(this.level);
		this.backgroundEffects = this.storyBackground == null ? null
				: new engine.StoryBackgroundEffects(this.level, this.storyBackground);
		// GOG-49: each Shard Space mode can have its own background (Wafi).
		java.awt.image.BufferedImage shardBackground = engine.ShardSpace
				.isRunning() ? engine.ShardSpaceBackgrounds.forMode(
						engine.ShardSpace.activeMode()) : null;
		if (shardBackground != null) {
			this.storyBackground = shardBackground;
			// The story animations belong to the story art (GOG-106).
			this.backgroundEffects = null;
		}
		// GOG-131: endless has its own background (art by Wafi, GOG-137).
		// Without the image, endless keeps its usual background.
		java.awt.image.BufferedImage endlessBackground = EndlessMode
				.isEnabled() ? engine.EndlessBackground.get() : null;
		if (endlessBackground != null) {
			this.storyBackground = endlessBackground;
			this.backgroundEffects = null;
		}
		// GOG-137: endless flies through a new scrolling sector every 10
		// waves. It replaces the single image above when its files exist.
		this.endlessSector = EndlessMode.isEnabled()
				? engine.EndlessSectors.forWave(this.level) : null;
		if (this.endlessSector != null) {
			this.storyBackground = null;
			this.backgroundEffects = null;
		}
		this.score = gameState.getScore();
		this.lives = gameState.getLivesRemaining();
		if (this.bonusLife)
			this.lives++;
		this.bulletsShot = gameState.getBulletsShot();
		this.shipsDestroyed = gameState.getShipsDestroyed();
		this.pendingDiamonds = gameState.getPendingDiamonds();
		this.levelsCompletedRun = gameState.getLevelsCompletedRun();
		this.coinsCollected = gameState.getCoinsCollected();
		this.tookDamage = false;



		// Snapshot of how the level started, so "Restart" has something to
		// come back to.
		this.initialScore = this.score;
		this.initialLives = this.lives;
		this.initialBulletsShot = this.bulletsShot;
		this.initialShipsDestroyed = this.shipsDestroyed;
		this.initialPendingDiamonds = this.pendingDiamonds;
	}

	/**
	 * Initializes basic screen properties, and adds necessary elements.
	 */

	public final void initialize() {
		super.initialize();
		resetGameOverState();
		// GOG-98: each initialization starts a fresh HUD encounter.
		this.lifeHud.reset();
		this.bossHud.reset();
		this.bossWarningAlarm.setActive(false);
		this.bossVictory = null;
		this.cardPickupActive = false;
		this.cardPickupCollected = false;
		this.cardPickupX = 0;
		this.cardPickupY = 0;
		this.cardPickupStartedAt = 0;
		SoundManager.getInstance().stopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
		this.freezeAmbiencePlaying = false;
		this.energyShieldBreakStartedAt = -1L;
		int energyShieldHits = EndlessMode.isEnabled()
				? DefensiveCardMechanics.shieldHits(EndlessCardSelection.getCardLevel(
						EndlessCardManager.ENERGY_SHIELD)) : 0;
		this.endlessDefensiveState.beginLevel(energyShieldHits);
		if (energyShieldHits > 0)
			SoundManager.getInstance().playSfx(Sound.ENERGY_SHIELD_ACTIVATE);
		int freezeLevelAtStart = EndlessMode.isEnabled()
				? EndlessCardSelection.getCardLevel(EndlessCardManager.FREEZE_ENEMY) : 0;
		if (freezeLevelAtStart > 0)
			SoundManager.getInstance().playSfx(Sound.FREEZE_ENEMY_ACTIVATE);
		this.enemyMovementCarry = 0.0;
		this.superweaponSequence = null;
		this.superweaponRewarded = false;
		this.developerF8Held = false;
		this.developerF9Held = false;
		// GOG-35: Dedicated gameplay music for Story Mode level ranges.
		// Endless and Daily Challenges retain their normal gameplay BGM.
		if (EndlessMode.isEnabled() || DailyChallenge.isRunning()) {
			StoryMusic.stop();
			SoundManager.getInstance().playBgm(Sound.BGM_GAME);
		} else {
			SoundManager.getInstance().stopBgm();
			// Levels 1-9: FirstPhase, 11-19: SecondPhase.
			// Level 40 still continues Panel 27's finalBoss.wav.
			StoryMusic.playForLevel(this.level);
		}

		// Initialize the player in both boss and normal stages.
		this.ship = new Ship(this.width / 2, this.height - SHIP_ROW_FROM_BOTTOM,
				Core.getSelectedShipType());

		// Endless: every 10th wave is a random, nerfed story boss
		// (GOG-125, engine.EndlessBosses).
		if (EndlessMode.isEnabled()
				&& engine.EndlessBosses.isBossWave(this.level)) {
			this.midBoss = engine.EndlessBosses.create(this.level, this.width);
			this.bossFightStarted = false;
		// Story mode boss levels. Game design draft: only every 10th level
		// (10, 20, 30, 40) has a boss; there is no mid-boss, so levels 5,
		// 15, 25 and 35 are normal formations. GOG-24: the existing final
		// boss is the placeholder for every boss level.
		} else if (!EndlessMode.isEnabled()
				&& this.level >= 1
				&& this.level <= 40
				&& this.level % 10 == 0) {
			// GOG-74: level 10 is the AI Warship; GOG-75: level 20 is the
			// Tempest Queen; GOG-76: level 30 is the Ring Dreadnought;
			// GOG-77: level 40 is the AI Commander.
			if (this.level == 10)
				this.midBoss = new AIWarship(this.width / 2 - 24, 100);
			else if (this.level == 20)
				this.midBoss = new TempestQueen(this.width / 2 - 24, 100);
			else if (this.level == 30)
				this.midBoss = new RingDreadnought(this.width / 2 - 24, 100);
			else if (this.level == 40)
				this.midBoss = new AICommander(
						this.width / 2 - AICommander.WIDTH / 2, AICommander.SPAWN_Y);
			else
				this.midBoss = new FinalBoss(this.width / 2 - 24, 60,
						DrawManager.SpriteType.FinalBoss1);
			// GOG-49: the Shard Space boss replaces the story boss (Ammar).
			if (engine.ShardSpace.isRunning()) {
				Boss shardBoss = engine.ShardSpaceBosses.create(
						engine.ShardSpace.activeMode(), this.width);
				if (shardBoss != null)
					this.midBoss = shardBoss;
			}
			this.bossFightStarted = false;
		} else {
			// Act 1 (story levels 1-10) uses the Earth Escape enemies.
			boolean earthAct = !EndlessMode.isEnabled()
					&& this.level >= 1 && this.level <= 10;
			// GOG-49: Shard Space waves can have their own enemies (Ammar).
			EnemyShipFormation shardWave = engine.ShardSpace.isRunning()
					? engine.ShardSpaceEnemies.createFormation(
							this.gameSettings, engine.ShardSpace.activeMode())
					: null;
			this.enemyShipFormation = shardWave != null ? shardWave
					: new EnemyShipFormation(this.gameSettings, earthAct);
			this.enemyShipFormation.attach(this);
		}
		// Skin chosen in Customize (GoG - Currency System).
		this.skin = PurchaseManager.getInstance().getSelectedSkin();
		this.ship.setSkinColor(this.skin.getColor());
		// Ship look chosen in Customize (A1): only the sprite changes.
		shop.ShapeSkin shape = PurchaseManager.getInstance()
				.getSelectedShape(this.ship.getType());
		this.ship.setShapeSprite(shape == null ? null : shape.getSprite());
		// Skill tree nodes unlocked for this ship (GOG-89).
		this.skills = SkillEffects.forShip(this.ship.getType());
		this.skillShots = new SkillShots(this.skills);
		this.ship.setSkillBonuses(this.skills.multiplier(SkillStat.SPEED),
				this.skills.multiplier(SkillStat.FIRE_RATE),
				this.skills.multiplier(SkillStat.BULLET_SPEED),
				this.skills.multiplier(SkillStat.BULLET_SIZE));
		// Appears each 10-30 seconds.
		this.enemyShipSpecialCooldown = Core.getVariableCooldown(
				BONUS_SHIP_INTERVAL, BONUS_SHIP_VARIANCE);
		this.enemyShipSpecialCooldown.reset();
		this.enemyShipSpecialExplosionCooldown = Core
				.getCooldown(BONUS_SHIP_EXPLOSION);
		this.screenFinishedCooldown = Core.getCooldown(SCREEN_CHANGE_INTERVAL);
		this.lowHealthTimer = Core.getCooldown(LOW_HEALTH_EFFECT_DURATION);
		this.prevLives = this.lives;
		this.lowHealthActive = false;
		this.bullets = new HashSet<Bullet>();
		this.cometTrailOn = PurchaseManager.getInstance().isEffectOn("comet_trail"); // AUTHORED BY: VFX TEAM (Effection)
		this.damageDim = new DamageDimEffect(900, 0.75f,
				new java.awt.Color(150, 0, 0));  //new update dim effect
		GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
		this.lightningChain = new LightningChain(); // AUTHORED BY: VFX TEAM (Effection)
		this.lightningOn = LIGHTNING_ON || PurchaseManager.getInstance().isEffectOn("lightning_chain");   // Lightning Chain, on unless switched off in Customize.
		GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		this.glitch = new GlitchEffect();
		this.screenShake = new ScreenShake();
		this.meteors = new MeteorManager(this.level, this.width, this.height,SEPARATION_LINE_HEIGHT);
		this.pointsEffect = new PointsEffect(SEPARATION_LINE_HEIGHT);
		this.scoreBoostPopups = new ArrayList<long[]>(); // Item System (Team CS)
		this.quickStoryIntro = StoryLevelIntro.isEnabled(isStoryAttempt());
		final int startDelay = this.quickStoryIntro ? StoryLevelIntro.COUNTDOWN_MS : INPUT_DELAY;
		// Warp In effect, null if not bought or switched off. AUTHORED BY: VFX TEAM (Effection) */
		if (PurchaseManager.getInstance().isEffectOn("warp_in")) {
			this.warpIn = new engine.WarpIn();
			if (!this.quickStoryIntro) this.warpIn.startLevel(INPUT_DELAY);
		}
		if (PurchaseManager.getInstance().isEffectOn("ghost_trail"))        // Ghost Trail, on unless switched off in Customize. AUTHORED BY: VFX TEAM (Effection)
			this.ghostTrail = new engine.GhostTrail();
		this.coins = new HashSet<Coin>();
		this.coinsCollectedThisLevel = 0;
		this.achievementPopupQueue = new LinkedList<Achievement>();
		this.coinDropManager = new CoinDropManager();
		// Scavenger skill node: more coins (GOG-89).
		this.coinDropManager.setDropChance(Math.min(1.0,
				CoinDropManager.DEFAULT_DROP_CHANCE
						+ SkillSalvage.coinChanceBonus(this.skills)));
		this.pauseKeyCooldown = Core.getCooldown(PAUSE_KEY_DEBOUNCE);
		this.pauseSelectionCooldown = Core.getCooldown(PAUSE_SELECTION_DEBOUNCE);
		this.pauseSelection = PauseOption.RESUME;
		this.pauseStartedAt = 0;
		this.pausedTotalMillis = 0; // GOG-143: a restarted wave starts again

		// Item System (Team CS): level 1 starts a new run, later levels keep it.
		// Salvage and Cooled Barrel skill nodes change its drops (GOG-89).
		ItemSystem.setRunBonuses(SkillSalvage.itemChanceBonus(this.skills),
				SkillSalvage.groundTimeBonus(this.skills),
				SkillSalvage.rapidFireExtraStacks(this.skills));
		this.items = ItemSystem.forLevel(this.level);
		this.meteors.configureMagnet(this.items.hasMagnet(), currencyFloorY());
		this.items.beginLevel(this.level, this.width, this.ship,
				new ItemSystem.GameHooks() {
					// Real lives, also while a Stinger holds them at 1, so the
					// life item respects the cap (GOG-86).
					public int getLives() { return realLives(); }
					public void addLife() {
						lives++;
						if (superweaponSequence != null)
							superweaponSequence.getFight().addLife();
					}
					public void addScore(final int points) { score += points; }
				});

		// Special input delay / countdown.
		this.gameStartTime = System.currentTimeMillis();
		this.inputDelay = Core.getCooldown(startDelay);
		this.inputDelay.reset();
		// WarpIn schedules impact one second before its argument; align it with GO.
		if (this.quickStoryIntro && this.warpIn != null)
			this.warpIn.startLevel(startDelay + 1000);
		// Armor skill nodes: Launch Shield starts when the countdown ends (GOG-89).
		this.armor = new SkillArmor(this.skills, this.midBoss != null);
		this.armor.startLevel(this.gameStartTime + startDelay);
		// Capstones: Bullet Storm counts from when play starts (GOG-91).
		this.capstones = new SkillCapstones(this.skills,
				this.gameStartTime + startDelay);
	}


	/**
	 * Starts the 5 s low-life effect when lives become 1. Stops on timeout
	 * or life gain.
	 * AUTHORED BY: VFX TEAM (Effection)
	 */
	private void updateLowHealthEffect() {
		boolean lowHealth = this.lives > 0 && this.lives <= LOW_HEALTH_LIVES;
		if (lowHealth && this.lives != this.prevLives)
			this.lowHealthTimer.reset();
		this.prevLives = this.lives;
		this.lowHealthActive = lowHealth && !this.lowHealthTimer.checkFinished();
	}

	/**
	 * Starts the action.
	 *
	 * @return Next screen code.
	 */
	public final int run() {
		boolean clearedNormally = false;
		if (DEVELOPER) DeveloperGame.beginLevelSkipInput();
		try {
			super.run();
			// An interrupted or otherwise abnormal exit must not retain music.
			clearedNormally = !this.isRunning && this.levelFinished
					&& !this.gameOverActive && this.lives > 0;
		} finally {
			this.bossWarningAlarm.setActive(false);
			if (DEVELOPER) DeveloperGame.endLevelSkipInput();
			GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
			GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
			// Stop gameplay music at the end of every level (GOG-101).
			if (!StoryMusic.shouldContinueAfterLevel(this.level,
					!EndlessMode.isEnabled() && !DailyChallenge.isRunning(),
					clearedNormally)) {
				StoryMusic.stop();
			}
		}

		this.items.endLevel(); // Item System (Team CS)


		this.score += LIFE_SCORE * (this.lives - 1);
		this.logger.info("Screen cleared with a score of " + this.score);

		return this.returnCode;
	}

	/**
	 * Updates the elements on screen and checks for events.
	 */
	protected final void update() {
		super.update();
		// F7 exits this gameplay screen through Core's normal progression path.
		// Unlike F8/F9 it skips the entire encounter, including a final cinematic.
		if (DEVELOPER && DeveloperGame.consumeLevelSkip()
				&& !DailyChallenge.isRunning() && !this.levelFinished && this.lives > 0) {
			endVulnerable();
			BulletPool.recycle(this.bullets);
			this.bullets.clear();
			SoundManager.getInstance().stopBgm();
			this.levelFinished = true;
			SoundManager.getInstance().stopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
			this.freezeAmbiencePlaying = false;
			this.isRunning = false;
			this.logger.info("Developer: skipped level " + this.level);
			return;
		}
		// Item System (Team CS): item bonuses on top of the base fire rate,
		// bullet speed and movement speed (stacks and the boost item).
		this.ship.setItemBonuses(
				this.items.fireRateBonus(this.ship.getBaseFireRate()),
				this.items.bulletSpeedBonus(),
				this.items.movementSpeedBonus(this.ship.getBaseSpeed()));
		// Skill nodes (GOG-89); Pickup Rush raises the fire rate for a while.
		this.ship.setSkillBonuses(this.skills.multiplier(SkillStat.SPEED),
				this.skills.multiplier(SkillStat.FIRE_RATE)
						* this.skillShots.fireRateFactor(System.currentTimeMillis())
						* this.capstones.fireRateFactor(System.currentTimeMillis()),
				this.skills.multiplier(SkillStat.BULLET_SPEED),
				this.skills.multiplier(SkillStat.BULLET_SIZE));
		// Animated skins (GoG); plain skins return the same colour.
		this.ship.setSkinColor(this.skin.colorAt(System.currentTimeMillis()));

		if (inputManager.isKeyDown(KeyEvent.VK_P)
				&& this.pauseKeyCooldown.checkFinished()) {
			if (this.paused)
				resumeGameplay();
			else {
				this.paused = true;
				this.pauseStartedAt = System.currentTimeMillis();
				// A click held when pausing doesn't choose an option.
				this.pauseMouse = null;
			}
			this.pauseKeyCooldown.reset();
			// Ghost Trail starts fresh after a pause. AUTHORED BY: VFX TEAM (Effection)
			if (this.ghostTrail != null)
				this.ghostTrail.clear();
			this.pauseSelection = PauseOption.RESUME;
			this.logger.info(this.paused ? "Game paused" : "Game resumed");
		}

		updateDefensiveCardAudio();
		if (this.paused) {
			this.items.freezeTimers();
			if (this.superweaponSequence != null) this.superweaponSequence.requireConfirmationRelease();
			updatePauseMenu();
			draw();
			return;
		}

		// After a Story boss is cleared, only the cinematic and achievement queue advance.
		// No residual bullets, item timers, collisions, or attacks can alter the victory.
		if (hasBossVictoryScene() && this.lives > 0) {
			this.items.freezeTimers();
			long now = System.currentTimeMillis();
			if (this.blackHole != null) this.blackHole.pull(this.ship, now);
			updateAchievementPopup();
			draw();
			finishLevelIfReady(true);
			return;
		}

		if (this.superweaponSequence != null) {
			updateSuperweapon();
			return;
		}
		// Developer F8 kills the actual Commander, never skips the transformation.
		if (DEVELOPER && isStoryFinalBoss() && !this.levelFinished
				&& this.lives > 0 && inputManager.isKeyDown(KeyEvent.VK_F8)
				&& !this.midBoss.isDestroyed()) {
			this.midBoss.destroy();
			this.logger.info("Developer: AI Commander defeated for transition test.");
		}
		if (isStoryFinalBoss() && this.midBoss.isDestroyed() && !this.levelFinished && this.lives > 0) {
			beginSuperweapon();
			draw();
			return;
		}

		boolean advanceEnemyMovement = false;
		if (this.inputDelay.checkFinished() && !this.levelFinished) {
			int freezeLevel = EndlessMode.isEnabled()
					? EndlessCardSelection.getCardLevel(EndlessCardManager.FREEZE_ENEMY) : 0;
			double movementFactor = DefensiveCardMechanics.enemyMovementFactor(
					DefensiveCardMechanics.freezePercent(freezeLevel));
			this.enemyMovementCarry += movementFactor;
			if (this.enemyMovementCarry >= 1.0) {
				advanceEnemyMovement = true;
				this.enemyMovementCarry -= 1.0;
			}

			// The boss's clock starts when the countdown ends, so its
			// warning and timers don't run out during it (GOG-75).
			if (this.midBoss != null && !this.bossFightStarted) {
				this.midBoss.startFight();
				this.bossWarningStartedAt = System.currentTimeMillis();
				this.bossFightStarted = true;
			}

			// GOG-105: movement is allowed during post-hit invincibility.
			// Polar freeze still locks movement and shooting (GOG-84).
			if (this.lives > 0 && !this.ship.isFrozen()) {
				boolean moveRight = inputManager.isKeyDown(KeyEvent.VK_RIGHT)
						|| inputManager.isKeyDown(KeyEvent.VK_D);
				boolean moveLeft = inputManager.isKeyDown(KeyEvent.VK_LEFT)
						|| inputManager.isKeyDown(KeyEvent.VK_A);
				if (!this.ship.isDestroyed()) {
					blinkDash(moveLeft, moveRight); // Blink Dash capstone (GOG-91)
				} else {
					// Track held keys without activating a dash during recovery.
					this.leftWasDown = moveLeft;
					this.rightWasDown = moveRight;
				}

				boolean isRightBorder = this.ship.getPositionX()
						+ this.ship.getWidth() + this.ship.getSpeed() > this.width - 1;
				boolean isLeftBorder = this.ship.getPositionX()
						- this.ship.getSpeed() < 1;

				if (moveRight && !isRightBorder) {
					this.ship.moveRight();
				}
				if (moveLeft && !isLeftBorder) {
					this.ship.moveLeft();
				}
				// Endless free roam (GOG-7): the ship can also fly up and
				// down, anywhere between the HUD and its starting row.
				if (EndlessMode.isEnabled())
					moveFreeRoam();
				// Recovery allows repositioning, not shooting.
				if (!this.ship.isDestroyed()
						&& inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
					// Count bullets, not trigger pulls: Two Way fires two at
					// once, and accuracy is kills per bullet.
					int bulletsBefore = this.bullets.size();
					if (this.ship.shoot(this.bullets)) {
						markNormalCardProjectiles();
						this.bulletsShot += this.bullets.size() - bulletsBefore;
						// Skill nodes change the new bullets (GOG-89).
						this.skillShots.onShot(this.ship.getLastShot(),
								moveLeft || moveRight);
						this.capstones.onShot(this.ship.getLastShot(),
								System.currentTimeMillis()); // Adaptive Core (GOG-91)
						addMiddleBullet(); // Triple Barrel (GOG-91)
					}
				}
			}
			if (!this.ship.isDestroyed())
				useItemSlots(); // Item System (Team CS)

			if (this.enemyShipSpecial != null) {
				if (!this.enemyShipSpecial.isDestroyed())
					this.enemyShipSpecial.move(
							this.items.enemiesFrozen() || !advanceEnemyMovement ? 0 : 2, 0);
				else if (this.enemyShipSpecialExplosionCooldown.checkFinished())
					this.enemyShipSpecial = null;

			}
			if (this.enemyShipSpecial == null
					&& this.enemyShipSpecialCooldown.checkFinished()) {
				this.enemyShipSpecial = new EnemyShip();
				this.enemyShipSpecialCooldown.reset();
				this.logger.info("A special ship appears");
			}
			if (this.enemyShipSpecial != null
					&& this.enemyShipSpecial.getPositionX() > this.width) {
				this.enemyShipSpecial = null;
				this.logger.info("The special ship has escaped");
			}

			this.ship.update(this.lives > 0);
			if (this.midBoss != null) {
				if (!this.items.enemiesFrozen()) {
					this.midBoss.update();
					if (advanceEnemyMovement)
						this.midBoss.moveBoss(this.width, this.height, this.gameSettings);
				}
				this.midBoss.setTarget(
						this.ship.getPositionX() + this.ship.getWidth() / 2,
						this.ship.getPositionY() + this.ship.getHeight() / 2);
				this.midBoss.shoot(this.bullets, this.gameSettings);
				manageBossAttackHits(); // AI Commander laser and claw (GOG-77)
			} else {
				// Always update formation bookkeeping, shooting cooldown setup and
				// destroyed-ship cleanup. Freeze Enemy only suppresses movement.
				this.enemyShipFormation.update(
						advanceEnemyMovement && !this.items.enemiesFrozen());
				if (!this.items.enemiesFrozen() && advanceEnemyMovement)
					this.enemyShipFormation.updateDives(); // Comet kamikaze (GOG-86)
				// Halo Lancer snipers aim at the player (GOG-85).
				this.enemyShipFormation.setTarget(
						this.ship.getPositionX() + this.ship.getWidth() / 2,
						this.ship.getPositionY() + this.ship.getHeight() / 2);
				this.enemyShipFormation.shoot(this.bullets);
				// No bonus meteor in challenges: challenges pay no
				// diamonds, so its diamonds would be lost (GOG-104).
				if (!DailyChallenge.isRunning())
					this.meteors.trySpawn(this.enemyShipFormation, this.ship); // VFX meteor needs a normal formation.
			}
			updateExplosiveRpgCard();
			updateLowHealthEffect();
			this.ship.setBlinking(this.lowHealthActive);
		}

		// Item time advances only during gameplay, including post-hit recovery.
		if (this.inputDelay.checkFinished() && !this.levelFinished && this.lives > 0) {
			this.items.update(this.ship, !this.ship.isDestroyed());
		} else {
			this.items.freezeTimers();
		}
		manageCollisions();
		handleCometBlasts(); // GOG-86
		handleFighterDrops(); // GOG-85
		handleMiteBooms(); // GOG-86
		updateVulnerable(); // GOG-86
		manageFreeRoamCrashes();
		showScoreBoostPopups(); // Item System (Team CS)
		cleanBullets();
		updateParticles(); // AUTHORED BY: VFX TEAM (Effection)
		this.lightningChain.update();
		updateCoins();
		int meteorDiamonds = this.meteors.update(this.ship, this.lives > 0);
		if (!StoryReplay.isActive()) this.pendingDiamonds += meteorDiamonds;
		handleItemEvents();
		updateAchievementPopup();
		boolean isCleared = this.midBoss != null
				? this.midBoss.isDestroyed() : this.enemyShipFormation.isEmpty();
		if (isCleared && this.lives > 0 && EndlessMode.isEnabled()
				&& EndlessCardSelection.isSelectionWave(this.level)
				&& !this.cardPickupCollected)
			updateEndlessCardPickup();
		// End of Act 1: the black hole pulls the ship in (GOG-74).
		if (this.blackHole != null)
			this.blackHole.pull(this.ship, System.currentTimeMillis());
		draw();

		// Game over sequence, only when the player runs out of lives. AUTHORED BY: VFX TEAM (Effection)
		if (this.lives == 0 && !this.levelFinished)
			startGameOverSequence();
		if (this.gameOverActive) {
			updateGameOverSequence();
			return;
		}

		if (isStoryFinalBoss() && this.midBoss.isDestroyed() && !this.levelFinished && this.lives > 0) {
			beginSuperweapon();
			return;
		}
		if (isCleared && this.lives > 0 && EndlessMode.isEnabled()
				&& EndlessCardSelection.isSelectionWave(this.level)
				&& !this.cardPickupCollected)
			return;
		finishLevelIfReady(isCleared);
	}

	/** Drops a small blinking, vertically spinning card for the player to collect. */
	private void updateEndlessCardPickup() {
		if (!this.cardPickupActive) {
			this.cardPickupActive = true;
			this.cardPickupX = this.width / 2.0;
			this.cardPickupY = SEPARATION_LINE_HEIGHT + 70;
			this.cardPickupStartedAt = System.currentTimeMillis();
		}
		if (this.cardPickupY < this.height - 95)
			this.cardPickupY = Math.min(this.height - 95, this.cardPickupY + 2.0);
		double shipX = this.ship.getPositionX() + this.ship.getWidth() / 2.0;
		double shipY = this.ship.getPositionY() + this.ship.getHeight() / 2.0;
		if (Math.abs(shipX - this.cardPickupX) < (this.ship.getWidth() + 22) / 2.0
				&& Math.abs(shipY - this.cardPickupY) < (this.ship.getHeight() + 30) / 2.0) {
			this.cardPickupCollected = true;
			this.cardPickupActive = false;
			EndlessCardSelection.markPickupCollected(this.level);
			this.logger.info("GOG-9 card pickup collected at wave " + this.level);
		}
	}

	/** The same original reward/achievement/exit flow for both kinds of encounter. */
	private void finishLevelIfReady(boolean isCleared) {
		if ((isCleared || this.lives == 0)
				&& !this.levelFinished) {
			// Lives held at 1 by a Stinger come back when the level is won.
			if (isCleared)
				endVulnerable();
			this.levelFinished = true;
			SoundManager.getInstance().stopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
			this.freezeAmbiencePlaying = false;
			this.screenFinishedCooldown.reset();

			// GOG-99: Story uses a tuned base reward; other modes retain
			// the level-number rule. Existing banking and drops are unchanged.
			if (isCleared && this.lives > 0) {
				this.levelsCompletedRun++; // Sharpshooter tiers (Mantis)
				SoundManager.getInstance().stopBgm();
				// All Story levels stop their soundtrack on victory (GOG-101).
				if (!StoryMusic.shouldContinueAfterLevel(this.level,
						!EndlessMode.isEnabled() && !DailyChallenge.isRunning(), true)) {
					StoryMusic.stop();
				}
				SoundManager.getInstance().playSfx(Sound.VICTORY);
				if (!StoryReplay.isActive()) this.pendingDiamonds += StoryLevelRewards.diamondsFor(
						this.level, isStoryAttempt());
				collectRemainingCoins();
				int meteorDiamonds = this.meteors.collectRemaining();
				if (!StoryReplay.isActive()) this.pendingDiamonds += meteorDiamonds;
				// Act 1 ends: the AI Warship's wreck opens a black hole
				// that swallows the player (GOG-74). Not in endless (GOG-125)
				// or challenges (GOG-47), where the run goes on.
				if (this.midBoss instanceof AIWarship
						&& !EndlessMode.isEnabled()
						&& !DailyChallenge.isRunning()) {
					AIWarship warship = (AIWarship) this.midBoss;
					this.blackHole = new BlackHoleScene(warship.getCenterX(),
							warship.getCenterY(), System.currentTimeMillis());
					// Bullets stop moving once the level is over; clear
					// them so none hang in the air during the scene.
					BulletPool.recycle(this.bullets);
					this.bullets.clear();
				} else if (isStoryAttempt() && ((this.level == 20 && this.midBoss instanceof TempestQueen)
						|| (this.level == 30 && this.midBoss instanceof RingDreadnought))) {
					Entity boss = (Entity) this.midBoss;
					this.bossVictory = new StoryBossVictory(this.level, this.width, this.height,
							boss.getPositionX() + boss.getWidth() / 2,
							boss.getPositionY() + boss.getHeight() / 2,
							this.ship.getPositionX() + this.ship.getWidth() / 2.0,
							this.ship.getPositionY() + this.ship.getHeight() / 2.0,
							System.currentTimeMillis());
					BulletPool.recycle(this.bullets);
					this.bullets.clear();
				}
				if (hasBossVictoryScene()) this.bossWarningAlarm.setActive(false);
				if (!StoryReplay.isActive()) {
					showUnlockedAchievements(Core.getAchievementManager()
							.recordFlawlessLevelCompleted(this.tookDamage));
					// Story progress achievements do not count in challenges,
					// which jump straight to later story levels (GOG-102).
					if (!DailyChallenge.isRunning())
						showUnlockedAchievement(Core.getAchievementManager()
								.recordLevelCompleted(this.level));
					showUnlockedAchievement(Core.getAchievementManager().recordRunCoins(this.coinsCollected));
					// GOG-143: endless achievements, endless runs only.
					if (EndlessMode.isEnabled() && !DailyChallenge.isRunning())
						showUnlockedAchievements(Core.getAchievementManager()
								.recordEndlessWaveCleared(this.level, this.tookDamage,
										this.lives,
										engine.EndlessBosses.isBossWave(this.level),
										System.currentTimeMillis() - this.gameStartTime
												- this.pausedTotalMillis));
					// GOG-148: story and boss achievements, real story runs only.
					if (isStoryAttempt())
						showUnlockedAchievements(Core.getAchievementManager()
								.recordStoryLevelCleared(this.level, this.tookDamage,
										this.midBoss != null && this.bossFightStarted
												? System.currentTimeMillis()
														- this.bossWarningStartedAt
												: -1));

					// Level 10 / game won only count in story mode (GOG-7).
					if (!EndlessMode.isEnabled() && !DailyChallenge.isRunning())
						showUnlockedAchievement(Core.getAchievementManager()
								.recordLevelCompleted(
										this.level,
										Core.getShipId(this.ship.getType()),
										true));

					// Last level cleared alive: the game is beaten.
					if (!EndlessMode.isEnabled() && !DailyChallenge.isRunning()
							&& this.level == Core.getNumLevels())
						showUnlockedAchievement(Core.getAchievementManager()
								.recordGameWon(Core.getSelectedShipId()));
				}
			}
		}

		if (this.levelFinished && this.screenFinishedCooldown.checkFinished()
				&& (this.blackHole == null
				|| this.blackHole.isFinished(System.currentTimeMillis()))
				&& (this.bossVictory == null || this.bossVictory.isFinished(System.currentTimeMillis()))
				&& this.unlockedAchievement == null
				&& this.achievementPopupQueue.isEmpty())
			this.isRunning = false;

	}

	/** Gate specifically on the real Story final boss, not challenge Level 40. */
	private boolean isStoryFinalBoss() {
		return this.level == 40 && this.midBoss instanceof AICommander
				&& !EndlessMode.isEnabled() && !DailyChallenge.isRunning();
	}

	private void beginSuperweapon() {
		this.items.freezeTimers();
		// The Level 40 soundtrack belongs to AI Commander, not the next fight.
		StoryMusic.stop();
		SoundManager.getInstance().stopBgm();
		endVulnerable();
		this.ship.clearHaloSlow(); // A fresh encounter starts without the Commander debuff.
		AICommander commander = (AICommander) this.midBoss;
		// The Commander is defeated, but Level 40 is not cleared yet.
		BulletPool.recycle(this.bullets);
		this.bullets.clear();
		this.enemyShipSpecial = null;
		this.superweaponSequence = new SuperweaponSequence(this.width, this.height,
				INVINCIBLE, System.nanoTime(), this.lives, this.ship.getPositionX(),
				commander.getPositionX(), commander.getPositionY());
		SuperweaponFight fight = this.superweaponSequence.getFight();
		fight.setCometTrailEnabled(this.cometTrailOn);
		fight.configureCombatSkills(this.skillShots, this.capstones.hasShockwave(),
				this.skills.has(skilltree.SkillTreeCatalog.NEAR_MISS),
				() -> this.skillShots.onItemCollected(System.currentTimeMillis()), this.items::scoreFor);
		// Story has one equipped item; use the active run, never the saved menu selection.
		var equipment = this.items.equippedThisRun();
		boolean magnet = equipment != null && equipment.effectKind == item.ItemAPI.EffectKind.MAGNET;
		long extraMillis = equipment != null && equipment.effectKind == item.ItemAPI.EffectKind.LONG_LASTING
				? equipment.magnitude.longValue() : 0L;
		fight.configurePickupEquipment(magnet, extraMillis);
		if (this.warpIn != null) this.warpIn.resetForSuperweapon();
		fight.setPlayerBossHitListener((x, y) -> {
			if (isStoryAttempt()) this.items.onFinalBossHit(true, x, y);
		});
		if (this.ghostTrail != null) this.ghostTrail.clear();
		this.lightningChain.reset();
		fight.setDroneDestroyedListener(drone -> {
			int x = (int) Math.round(drone.x), y = (int) Math.round(drone.y);
			if (this.lightningOn) {
				List<java.awt.Point> alive = new ArrayList<>();
				for (SuperweaponFight.Drone other : fight.getDrones())
					alive.add(new java.awt.Point((int) Math.round(other.x), (int) Math.round(other.y)));
				this.lightningChain.onKill(x, y, alive);
			}
			this.screenShake.trigger();
			this.pointsEffect.spawn(x, y, this.items.scoreFor(100));
		});
		this.superweaponSequence.getFight().setHitBlocker(() ->
				this.capstones.dashInvincible(System.currentTimeMillis())
						|| this.armor.tryBlockHit(System.currentTimeMillis())
						|| this.items.tryBlockHit());
		this.developerF8Held = inputManager.isKeyDown(KeyEvent.VK_F8);
		this.developerF9Held = inputManager.isKeyDown(KeyEvent.VK_F9);
		this.logger.info("AI Commander defeated: Superweapon assembly begins.");
	}

	/** One final-encounter frame. The current ship, inventory and run are retained. */
	private void updateSuperweapon() {
		SuperweaponFight fight = this.superweaponSequence.getFight();
		if (!this.superweaponSequence.isFightActive() || fight.isWon() || fight.isLost()) {
			this.items.freezeTimers();
		}
		// Pause/quit is processed before this method by the normal pause menu.
		if (this.lives <= 0) {
			this.superweaponSequence = null;
			startGameOverSequence();
			draw();
			return;
		}
		// Freeze the wreck and combat until a fresh confirmation. The normal pause menu still works.
		if (!this.superweaponSequence.isFightActive() && !fight.isWon()) {
			boolean confirm = inputManager.isKeyDown(KeyEvent.VK_SPACE)
					|| inputManager.isKeyDown(KeyEvent.VK_ENTER) || inputManager.isLeftMousePressed();
			boolean wasWaiting = this.superweaponSequence.isWaitingForConfirmation();
			this.superweaponSequence.tick(0, false, confirm);
			if (wasWaiting && this.superweaponSequence.getPhase() == SuperweaponSequence.Phase.ASSEMBLY) {
				// Start at 0:51 on confirmation, not after the animation finishes.
				StoryMusic.playForSuperweapon();
			}
			this.developerF8Held = inputManager.isKeyDown(KeyEvent.VK_F8);
			this.developerF9Held = inputManager.isKeyDown(KeyEvent.VK_F9);
			draw();
			return;
		}
		boolean left = inputManager.isKeyDown(KeyEvent.VK_LEFT) || inputManager.isKeyDown(KeyEvent.VK_A);
		boolean right = inputManager.isKeyDown(KeyEvent.VK_RIGHT) || inputManager.isKeyDown(KeyEvent.VK_D);
		boolean f8 = inputManager.isKeyDown(KeyEvent.VK_F8), f9 = inputManager.isKeyDown(KeyEvent.VK_F9);
		if (DEVELOPER && this.superweaponSequence.isFightActive()) {
			if (f8 && !this.developerF8Held) fight.skipShield();
			if (f9 && !this.developerF9Held) fight.defeatForDeveloper();
		}
		this.developerF8Held = f8; this.developerF9Held = f9;
		int previousLives = fight.getRealLives();
		int previousHits = fight.getAcceptedHits();
		int previousDrones = fight.getDefeatedDrones();
		int previousSkillScore = fight.getSkillBonusScore();
		if (this.superweaponSequence.isFightActive() && !fight.isWon() && !fight.isLost()) {
			// Real ship model (including selected skin/shape, movement and firing bonuses).
			if (!fight.isFrozen() && !fight.isRecovering() && !this.ship.isFrozen()) {
				int beforeDash = this.ship.getPositionX();
				blinkDash(left, right);
				if (this.ship.getPositionX() != beforeDash) fight.setPlayerX(this.ship.getPositionX());
				useItemSlots();
				if (inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
					// Use the native ship's gun/cooldown and convert newly fired bullets.
					if (this.ship.shoot(this.bullets)) {
						markNormalCardProjectiles();
						this.bulletsShot += this.bullets.size();
						this.skillShots.onShot(this.ship.getLastShot(), left || right);
						this.capstones.onShot(this.ship.getLastShot(), System.currentTimeMillis());
						addMiddleBullet();
						for (Bullet b : this.bullets)
							fight.addPlayerProjectile(b);
						BulletPool.recycle(this.bullets);
						this.bullets.clear();
					}
				}
			} else {
				this.leftWasDown = left; this.rightWasDown = right;
			}
			fight.setMovementSpeed(this.ship.isFrozen() ? 0 : this.ship.getSpeed());
			fight.setEnemiesFrozen(this.items.enemiesFrozen());
			this.items.update(this.ship, !fight.isRecovering());
			handleItemEvents();
		}
		this.superweaponSequence.tick((right ? 1 : 0) - (left ? 1 : 0), false);
		this.lives = fight.getRealLives();
		this.ship.setPositionX(fight.getPlayerX());
		this.ship.setPositionY(fight.getPlayerY());
		this.ship.setSkinColor(fight.isFrozen() ? new Color(74,185,232)
				: fight.isSlowed() ? new Color(255,172,65) : this.skin.colorAt(System.currentTimeMillis()));
		updateLowHealthEffect();
		this.ship.setBlinking(this.lowHealthActive);
		this.ship.update(this.lives > 0);
		if (this.lives < previousLives) {
			this.tookDamage = true;
			if (this.warpIn != null && this.lives > 0)
				this.warpIn.startSuperweaponRecovery(fight.getFrame(), SuperweaponFight.PLAYER_INVULNERABILITY);
			this.armor.onLifeLost(this.lives, System.currentTimeMillis());
			PlayerSounds.playHit(this.lives);
			GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives);
		}
		int accepted = fight.getAcceptedHits() - previousHits;
		if (accepted > 0) {
			this.score += this.items.scoreFor(accepted * 100);
			SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
		}
		int drones = fight.getDefeatedDrones() - previousDrones;
		this.shipsDestroyed += drones;
		if (drones > 0) this.score += this.items.scoreFor(drones * 100);
		this.score += fight.getSkillBonusScore() - previousSkillScore;
		this.lightningChain.update();
		updateCoins();
		updateAchievementPopup();
		if (fight.isLost()) {
			this.ship.destroy();
			this.superweaponSequence = null;
			startGameOverSequence();
			draw();
			return;
		}
		if (fight.isWon() && !this.superweaponRewarded) {
			StoryMusic.stop();
			this.superweaponRewarded = true;
			this.shipsDestroyed++;
			this.score += this.items.scoreFor(5000);
			if (!StoryReplay.isActive())
				showUnlockedAchievement(Core.getAchievementManager().recordBossDefeated());
			if (!StoryReplay.isActive())
				showUnlockedAchievement(Core.getAchievementManager().recordEnemyDefeated());
		}
		// No victory rewards or ending panels until the final debris animation ends.
		if (this.superweaponSequence.isFinished()) finishLevelIfReady(true);
		draw();
	}

	private void drawSuperweaponScene() {
		drawManager.initDrawing(this);
		if (this.storyBackground != null) {
			drawManager.drawBackground(this, this.storyBackground);
			if (this.backgroundEffects != null)
				this.backgroundEffects.draw(drawManager, this);
		}
		SuperweaponFight fight = this.superweaponSequence.getFight();
		java.awt.Graphics2D g = drawManager.getWorldGraphics();
		java.awt.Font font = drawManager.getPixelFont(12f, false);
		if (!this.paused) {
			boolean active = this.superweaponSequence.isFightActive() && !fight.isWon() && !fight.isLost();
			if (active) {
				this.screenShake.update();
				drawManager.setWorldOffset(this.screenShake.getOffsetX(), this.screenShake.getOffsetY());
			}
			// GOG-101: corrupt only the backdrop, before real boss, attacks and HUD.
			if (isStoryAttempt() && this.superweaponSequence.isFightActive()
					&& !fight.isWon() && !fight.isLost()) {
				boolean megaCharge = false;
				for (SuperweaponFight.Beam beam : fight.getBeams()) {
					if (beam.mega && fight.getFrame() >= beam.start && fight.getFrame() < beam.fire) {
						megaCharge = true;
						break;
					}
				}
				SuperweaponInterference.draw(g, this.width, this.height, fight.getFrame(),
						fight.isPhaseTwo(), megaCharge);
			}
			this.superweaponSequence.drawWorld(g);
			if (this.ghostTrail != null) {
				if (active && !fight.isRecovering())
					this.ghostTrail.draw(drawManager, this.ship, this.skin.colorAt(System.currentTimeMillis()),
							engine.GhostTrail.isBoosting(this.items));
				else this.ghostTrail.clear();
			}
			boolean warping = false;
			if (active && this.warpIn != null) {
				boolean hiding = this.warpIn.updateSuperweaponRecovery(fight.getFrame());
				warping = fight.isRecovering() && hiding;
			}
			if (!warping && !fight.isLost() && (!fight.isRecovering() || (fight.getFrame()/6)%2 == 0))
				drawManager.drawEntity(this.ship, this.ship.getPositionX(), this.ship.getPositionY());
			if (active && this.warpIn != null) {
				drawManager.drawWarpIn(this.warpIn, this.ship, this.skin.colorAt(System.currentTimeMillis()),
						SEPARATION_LINE_HEIGHT);
				if (this.warpIn.takeImpact()) this.screenShake.trigger();
			}
			drawManager.drawItemShield(this.ship, this.items);
			drawManager.drawEndlessEnergyShield(this.ship,
					this.endlessDefensiveState.getShieldHitsRemaining(),
					this.energyShieldBreakStartedAt, System.currentTimeMillis());
			drawManager.drawEndlessBarrier(this.ship,
					this.endlessDefensiveState.isDeflectBarrier(), System.currentTimeMillis(),
					this.endlessDefensiveState.getBarrierUntil());
			if (active && this.armor.shieldActive(System.currentTimeMillis()))
				drawManager.drawBox(this.ship.getPositionX() - 4, this.ship.getPositionY() - 4,
						this.ship.getWidth() + 8, this.ship.getHeight() + 8, new Color(120, 220, 255));
			if (active) drawManager.drawLightningChain(this.lightningChain);
			for (Coin coin : this.coins) drawManager.drawCoin(coin, coin.getPositionX(), coin.getPositionY());
			drawManager.drawItemDrops(this.items);
			drawManager.setWorldOffset(0, 0);
			if (active) {
				drawManager.drawDamageDim(this, this.damageDim);
				drawManager.drawPointsEffect(this, this.pointsEffect);
			}
			fight.drawStoryStatus(g, font);
		}
		// Same score, lives, currency, level and item HUD as the first encounter.
		drawManager.drawScore(this, this.score);
		drawManager.drawLives(this, fight.getLives(), fight.getRealLives(),
				fight.isVulnerable() && !fight.isInvincible() ? "VULNERABLE" : "",
				this.lifeHud, System.currentTimeMillis());
		drawLevelIndicator();
		drawManager.drawCoinBalance(this, CurrencyManager.getInstance().getCoins(), 36);
		drawManager.drawDiamonds(this, engine.DiamondManager.hudTotal(
				engine.DiamondManager.getInstance().getDiamonds(),
				this.pendingDiamonds)); // GOG-157: count caught diamonds
		drawManager.drawHorizontalLine(this, SEPARATION_LINE_HEIGHT-1);
		drawManager.drawItemHud(this, this.items);
		if (this.superweaponSequence.isFightActive() && !fight.isWon())
			playHealthCue(fight.drawBossBarFeedback(g, font));
		else if (!this.paused) drawManager.drawCenteredRegularString(this,
				this.superweaponSequence.getCinematicLabel(), 74,
				this.superweaponSequence.isWaitingForConfirmation() ? Color.WHITE : Color.RED);
		if (this.paused) {
			String[] options = {PauseOption.RESUME.getLabel(), restartLabel(),
					canSkipBossVictory() ? "Skip animation" : PauseOption.QUIT.getLabel()};
			drawManager.drawPauseMenu(this, options, this.pauseSelection.ordinal());
			drawManager.drawKeyHints(this, "w/s or mouse, space or click, P to resume");
		}
		if (this.unlockedAchievement != null)
			drawManager.drawAchievementUnlocked(this, this.unlockedAchievement,
					System.currentTimeMillis()-this.achievementPopupStartedAt,
					ACHIEVEMENT_POPUP_INTERVAL, ACHIEVEMENT_POPUP_SLIDE_IN, ACHIEVEMENT_POPUP_SLIDE_OUT);
		drawManager.completeDrawing(this);
	}

	/**
	 * Starts the game over sequence: the player ship explodes, then after a
	 * pause the remaining enemies shrink away row by row.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void startGameOverSequence() {
		this.bossWarningAlarm.setActive(false);
		SoundManager.getInstance().stopBgm();
		// The final boss music stops as soon as the player runs out of lives.
		StoryMusic.stop();
		SoundManager.getInstance().stopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
		this.freezeAmbiencePlaying = false;
		SoundManager.getInstance().playSfx(Sound.GAME_OVER);
		this.levelFinished = true;
		this.gameOverActive = true;

		// Shows the player ship explosion; it stays since the ship is no
		// longer updated.
		this.ship.update();

		BulletPool.recycle(this.bullets);
		this.bullets.clear();
		this.meteors.clear(); // VFX TEAM (Effection):

		// Clears explosions left from enemies shot just before.
		if (this.enemyShipFormation != null)
			this.enemyShipFormation.removeDestroyed();
		this.shrinkingEnemies = new LinkedHashMap<EnemyShip, Long>();
		if (this.midBoss != null)
			this.midBoss.destroy();

		this.gameOverRowInterval = GAME_OVER_ROW_INTERVAL_START;
		this.gameOverRowCooldown = Core.getCooldown(GAME_OVER_PAUSE);
		this.gameOverRowCooldown.reset();
		this.logger.info("Game over, starting disappear sequence.");
	}

	/**
	 * Makes the next enemy row start shrinking, speeding up after each row,
	 * shows the game over banner once no enemies are left, then ends the
	 * screen.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void updateGameOverSequence() {
		long now = System.currentTimeMillis();
		if (this.showGameOverText) {
			if (now - this.gameOverBannerStart
					>= getGameOverFadeStart() + GAME_OVER_FADE_DURATION)
				this.isRunning = false;
			return;
		}

		// Clears a bonus ship explosion (shot just before game over) after
		// its usual time, as gameplay does, since that update no longer runs.
		if (this.enemyShipSpecial != null
				&& this.enemyShipSpecial.isDestroyed()
				&& this.enemyShipSpecialExplosionCooldown.checkFinished())
			this.enemyShipSpecial = null;

		// Removes enemies that finished shrinking.
		Iterator<Long> starts = this.shrinkingEnemies.values().iterator();
		while (starts.hasNext())
			if (now - starts.next() >= GAME_OVER_SHRINK_DURATION)
				starts.remove();

		if (!this.gameOverRowCooldown.checkFinished())
			return;

		List<EnemyShip> row = this.enemyShipFormation == null
				? java.util.Collections.<EnemyShip>emptyList()
				: this.enemyShipFormation.removeBottomRow();
		if (!row.isEmpty()) {
			for (EnemyShip enemyShip : row)
				this.shrinkingEnemies.put(enemyShip, now);
			this.gameOverRowCooldown = Core.getCooldown(
					this.gameOverRowInterval);
			this.gameOverRowCooldown.reset();
			this.gameOverRowInterval = Math.max(GAME_OVER_ROW_INTERVAL_MIN,
					this.gameOverRowInterval - GAME_OVER_ROW_INTERVAL_STEP);
		} else if (this.enemyShipSpecial != null
				&& !this.enemyShipSpecial.isDestroyed()) {
			// The bonus ship sits above the formation, so it goes last.
			this.shrinkingEnemies.put(this.enemyShipSpecial, now);
			this.enemyShipSpecial = null;
		} else if (this.shrinkingEnemies.isEmpty()) {
			// Short beat on the empty screen before the banner.
			if (this.gameOverLastEnemyGone == 0)
				this.gameOverLastEnemyGone = now;
			if (now - this.gameOverLastEnemyGone >= GAME_OVER_LAST_ROW_HOLD) {
				this.enemyShipSpecial = null;
				this.showGameOverText = true;
				this.gameOverBannerStart = now;
			}
		}
	}

	/**
	 * Draws the enemies shrinking and fading away on game over.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void drawShrinkingEnemies() {
		long now = System.currentTimeMillis();
		for (Map.Entry<EnemyShip, Long> entry
				: this.shrinkingEnemies.entrySet()) {
			double progress = (double) (now - entry.getValue())
					/ GAME_OVER_SHRINK_DURATION;
			drawManager.drawEntityShrunk(entry.getKey(), 1 - progress);
		}
	}

	/**
	 * Gets the time, from the banner start, when the fade to black begins.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 *
	 * @return Milliseconds after the banner starts.
	 */
	private int getGameOverFadeStart() {
		return GAME_OVER_TEXT.length() * GAME_OVER_TYPE_INTERVAL
				+ GAME_OVER_BLINK_COUNT * GAME_OVER_BLINK_INTERVAL * 2
				+ GAME_OVER_TEXT_HOLD;
	}

	/**
	 * Draws the game over banner: typed out letter by letter, then blinking,
	 * then the screen fades to black.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void drawGameOverSequence() {
		long elapsed = System.currentTimeMillis() - this.gameOverBannerStart;
		int typeTime = GAME_OVER_TEXT.length() * GAME_OVER_TYPE_INTERVAL;
		int blinkTime = GAME_OVER_BLINK_COUNT * GAME_OVER_BLINK_INTERVAL * 2;

		if (elapsed < typeTime) {
			drawManager.drawGameOverBanner(this, GAME_OVER_TEXT,
					(int) (elapsed / GAME_OVER_TYPE_INTERVAL) + 1);
		} else {
			long blinkElapsed = elapsed - typeTime;
			boolean visible = blinkElapsed >= blinkTime
					|| (blinkElapsed / GAME_OVER_BLINK_INTERVAL) % 2 == 1;
			if (visible)
				drawManager.drawGameOverBanner(this, GAME_OVER_TEXT,
						GAME_OVER_TEXT.length());
		}

		long fadeElapsed = elapsed - getGameOverFadeStart();
		if (fadeElapsed > 0)
			drawManager.drawFadeOverlay(this, (int) (fadeElapsed * 255
					/ GAME_OVER_FADE_DURATION));
	}

	/**
	 * Handles cursor movement and selection while the pause menu is open.
	 */
	private void updatePauseMenu() {
		// Mouse: pointing at an option selects it, clicking chooses it.
		if (this.pauseMouse == null)
			this.pauseMouse = new KeyPresses(inputManager);
		this.pauseMouse.startFrame();
		int hit = pauseOptionAt(this.pauseMouse.mouseX(),
				this.pauseMouse.mouseY());
		boolean clicked = this.pauseMouse.clicked() && hit >= 0;
		if (hit >= 0 && (this.pauseMouse.moved() || clicked))
			this.pauseSelection = PauseOption.values()[hit];
		this.pauseMouse.endFrame();
		if (clicked) {
			this.pauseSelectionCooldown.reset();
			confirmPauseSelection();
			return;
		}

		if (!this.pauseSelectionCooldown.checkFinished())
			return;

		if (inputManager.isKeyDown(KeyEvent.VK_UP)
				|| inputManager.isKeyDown(KeyEvent.VK_W)) {
			this.pauseSelection = this.pauseSelection.previous();
			this.pauseSelectionCooldown.reset();
		} else if (inputManager.isKeyDown(KeyEvent.VK_DOWN)
				|| inputManager.isKeyDown(KeyEvent.VK_S)) {
			this.pauseSelection = this.pauseSelection.next();
			this.pauseSelectionCooldown.reset();
		} else if (inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
			this.pauseSelectionCooldown.reset();
			confirmPauseSelection();
		}
	}

	/**
	 * @param x
	 *            Mouse x.
	 * @param y
	 *            Mouse y.
	 * @return Pause option under the mouse (its ordinal), or -1.
	 */
	private int pauseOptionAt(final int x, final int y) {
		int count = PauseOption.values().length;
		for (int i = 0; i < count; i++)
			if (drawManager.getPauseOptionArea(this, count, i).contains(x, y))
				return i;
		return -1;
	}

	/**
	 * Carries out whichever pause menu option the cursor was on.
	 */
	private void confirmPauseSelection() {
		switch (this.pauseSelection) {
			case RESUME:
				resumeGameplay();
				break;
			case RESTART:
				restartLevel();
				break;
			case QUIT:
				// The boss is already cleared. Skip to the normal completion screen,
				// where the player can exit without losing the checkpoint.
				if (canSkipBossVictory()) {
					this.paused = false;
					this.pauseStartedAt = 0;
					if (hasSuperweaponVictory()) {
						// Only skip the visuals. The next update must still register the clear,
						// collect rewards once, and let Core save/play the ending as usual.
						this.superweaponSequence.skipOutro();
					} else {
						this.isRunning = false;
					}
					break;
				}
				// Stop the custom final boss soundtrack immediately on quit.
				StoryMusic.stop();
				quitToMenu();
				break;
			default:
				break;
		}
	}

	/**
	 * Quit to menu (GOG-187). Ends the screen right away instead of setting
	 * lives to 0 and letting the next frame play the Game Over sequence,
	 * which overlapped a level's start. A level that was already cleared
	 * keeps its clear; Core then ends the run after counting it. Otherwise
	 * the run ends as before (checkpoint intact, then the score screen),
	 * just without the Game Over sequence.
	 */
	private void quitToMenu() {
		SoundManager.getInstance().stopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
		this.freezeAmbiencePlaying = false;
		this.quitToMenu = true;
		this.paused = false;
		this.pauseStartedAt = 0;
		boolean alreadyCleared = this.levelFinished && !this.gameOverActive
				&& this.lives > 0;
		if (!alreadyCleared) {
			this.lives = 0;
			this.levelFinished = true;
		}
		this.isRunning = false;
		this.logger.info(alreadyCleared ? "Quit to menu after clearing the level."
				: "Quit to menu.");
	}

	/** @return True if the player left this screen with Quit to menu. */
	public boolean didQuitToMenu() {
		return this.quitToMenu;
	}

	/** Resumes the level without consuming the boss's warning time. */
	private void resumeGameplay() {
		if (this.paused)
			this.pausedTotalMillis += Math.max(0L,
					System.currentTimeMillis() - this.pauseStartedAt);
		if (this.paused && this.quickStoryIntro) {
			long elapsedAtPause = this.pauseStartedAt - this.gameStartTime;
			if (StoryLevelIntro.isVisible(elapsedAtPause, this.midBoss != null)) {
				long pausedMillis = Math.max(0L, System.currentTimeMillis() - this.pauseStartedAt);
				this.gameStartTime += pausedMillis;
				if (!StoryLevelIntro.combatReady(elapsedAtPause))
					this.inputDelay.delayBy(pausedMillis);
				if (this.warpIn != null) this.warpIn.delayBy(pausedMillis);
			}
		}
		if (this.paused && this.midBoss != null) {
			long pausedMillis = System.currentTimeMillis() - this.pauseStartedAt;
			this.midBoss.resumeAfterPause(pausedMillis);
			if (this.bossFightStarted) this.bossWarningStartedAt += pausedMillis;
		}
		// Pausing doesn't use up the 1-life period (GOG-86).
		if (this.paused && this.vulnerableActive)
			this.vulnerableUntil += System.currentTimeMillis() - this.pauseStartedAt;
		// Pausing doesn't use up a freeze (GOG-84).
		if (this.paused)
			this.ship.resumeAfterPause(
					System.currentTimeMillis() - this.pauseStartedAt);
		// Nor the black hole scene (GOG-74).
		if (this.paused && this.blackHole != null)
			this.blackHole.resumeAfterPause(
					System.currentTimeMillis() - this.pauseStartedAt);
		if (this.paused && this.bossVictory != null)
			this.bossVictory.resumeAfterPause(System.currentTimeMillis() - this.pauseStartedAt);
		// Nor the Armor skill shields (GOG-89).
		if (this.paused)
			this.armor.resumeAfterPause(
					System.currentTimeMillis() - this.pauseStartedAt);
		// Nor Pickup Rush (GOG-89).
		if (this.paused)
			this.skillShots.resumeAfterPause(
					System.currentTimeMillis() - this.pauseStartedAt);
		// Nor the capstone timers: Bullet Storm, Adaptive Core, Blink Dash (GOG-91).
		if (this.paused)
			this.capstones.resumeAfterPause(
					System.currentTimeMillis() - this.pauseStartedAt);
		// Temporary Endless barriers and item timers must not expire while paused.
		if (this.paused) {
			this.endlessDefensiveState.resumeAfterPause(
					this.pauseStartedAt, System.currentTimeMillis());
			this.items.freezeTimers();
		}
		this.paused = false;
		this.pauseStartedAt = 0;
	}

	/** Daily, weekly and Shard Space must not inherit Story stamina rules. */
	private boolean isStoryAttempt() {
		return !EndlessMode.isEnabled() && !DailyChallenge.isRunning()
				&& !engine.ShardSpace.isRunning();
	}

	/** GOG-191: a credited victory cannot be restarted in any mode. */
	private boolean hasCompletedVictory() {
		return this.levelFinished && !this.gameOverActive && this.lives > 0;
	}

	private String restartLabel() {
		if (hasSuperweaponVictory() || hasCompletedVictory()) return "Resume victory";
		return isStoryAttempt() ? "Restart (-1 energy)" : PauseOption.RESTART.getLabel();
	}

	/** Restore the level snapshot; a paid Story restart also restores full lives. */
	private void restartLevel() {
		// Once the final boss is defeated, never charge energy or restart combat.
		if (hasSuperweaponVictory()) {
			this.paused = false;
			this.pauseStartedAt = 0;
			return;
		}
		final boolean story = isStoryAttempt();
		if (hasCompletedVictory()
				|| (story && (this.levelFinished || this.gameOverActive || this.lives <= 0))) {
			resumeGameplay();
			return;
		}
		int restartLives = StoryRun.restartLives(story, this.initialLives,
				() -> StaminaManager.getInstance().tryConsumeForRun());
		if (restartLives < 0) {
			// Do not alter any state when the stamina transaction fails.
			javax.swing.JOptionPane.showMessageDialog(null,
					"Not enough energy to restart. Resume or quit to menu.");
			inputManager.releaseAll();
			return;
		}
		// Restart Level 40 from the Commander cue; the Superweapon cue will
		// start at 0:51 again only after the next confirmation.
		if (isStoryFinalBoss()) StoryMusic.stop();
		this.score = this.initialScore;
		this.lives = restartLives;
		this.vulnerableActive = false; // GOG-86
		this.bulletsShot = this.initialBulletsShot;
		this.shipsDestroyed = this.initialShipsDestroyed;
		this.pendingDiamonds = this.initialPendingDiamonds;
		refundCoinsCollectedThisLevel();
		this.tookDamage = false; // a restarted level can still be flawless
		this.levelFinished = false;
		this.blackHole = null;
		// GOG-190: all modes replace these listeners during initialization.
		GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
		GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		// GOG-188: restart discards temporary items, not the equipped loadout.
		this.items.endLevel();
		ItemSystem.resetRun();
		initialize();
		this.paused = false;
	}

	private boolean hasBossVictoryScene() {
		return isStoryAttempt() && (this.blackHole != null || this.bossVictory != null);
	}

	/** GOG-171: final victory exists before its cinematic marks the level finished. */
	private boolean hasSuperweaponVictory() {
		return isStoryAttempt() && this.level == 40 && this.lives > 0
				&& this.superweaponSequence != null && this.superweaponSequence.getFight().isWon();
	}

	/** Keep the pause label and action in agreement. */
	private boolean canSkipBossVictory() {
		return hasSuperweaponVictory()
				|| (hasBossVictoryScene() && this.levelFinished && this.lives > 0);
	}

	/** GOG-101: cinematic layer only; keep the normal pause menu and achievement queue. */
	private void drawBossVictoryScene() {
		drawManager.initDrawing(this);
		if (this.storyBackground != null) {
			drawManager.drawBackground(this, this.storyBackground);
			if (this.backgroundEffects != null) this.backgroundEffects.draw(drawManager, this);
		}
		long now = System.currentTimeMillis();
		int fade;
		if (this.blackHole != null) {
			StoryBossVictory.drawBlackHole(drawManager, this.blackHole, this.ship, this.skin.colorAt(now), now);
			fade = this.blackHole.getFadeAlpha(now);
		} else {
			this.bossVictory.draw(drawManager, this.ship, this.skin.colorAt(now), now);
			fade = this.bossVictory.fade(this.bossVictory.elapsed(now));
		}
		drawManager.drawFadeOverlay(this, fade);
		if (this.unlockedAchievement != null)
			drawManager.drawAchievementUnlocked(this, this.unlockedAchievement,
					now - this.achievementPopupStartedAt, ACHIEVEMENT_POPUP_INTERVAL,
					ACHIEVEMENT_POPUP_SLIDE_IN, ACHIEVEMENT_POPUP_SLIDE_OUT);
		drawManager.completeDrawing(this);
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		if (this.superweaponSequence != null) {
			drawSuperweaponScene();
			return;
		}
		if (!this.paused && this.lives > 0 && hasBossVictoryScene()) {
			drawBossVictoryScene();
			return;
		}
		drawManager.initDrawing(this);
		if (this.endlessSector != null)
			this.endlessSector.draw(drawManager, this);
		if (this.storyBackground != null) {
			drawManager.drawBackground(this, this.storyBackground);
			if (this.backgroundEffects != null)
				this.backgroundEffects.draw(drawManager, this);
		}

		if (!this.paused) {
			// Screen shake: move game world only. AUTHORED BY: VFX TEAM (Effection)
			this.screenShake.update();
			// GOG-101: reveal the real Queen/Commander art during their existing
			// warning window, without making either boss hittable earlier.
			boolean arrival = !this.levelFinished && this.lives > 0
					&& ((this.level == 20 && this.midBoss instanceof TempestQueen)
							|| (this.level == 40 && this.midBoss instanceof AICommander))
					&& !this.midBoss.isVisible()
					&& StoryBossEntrance.isActive(isStoryAttempt(), this.level,
							this.midBoss.getWarningText());
			long arrivalElapsed = arrival
					? Math.max(0L, System.currentTimeMillis() - this.bossWarningStartedAt) : -1L;
			int arrivalShakeX = StoryBossEntrance.shakeX(this.level, arrivalElapsed);
			int arrivalShakeY = StoryBossEntrance.shakeY(this.level, arrivalElapsed);
			drawManager.setWorldOffset(shakeX() + arrivalShakeX, shakeY() + arrivalShakeY);

			// Ship, enemies, bullets and falling coins are hidden while
			// paused, so the pause menu isn't cluttered by the frozen
			// battlefield behind it - only the top HUD stays visible.
			// Warp In draws the ship itself while it beams in. AUTHORED BY: VFX TEAM (Effection)
			boolean warping = this.warpIn != null
					&& this.warpIn.update(this.ship, this.lives > 0);
			// Ghost Trail behind the ship, gone once the level ends (game over or level clear).
			// AUTHORED BY: VFX TEAM (Effection)
			if (this.ghostTrail != null && (this.levelFinished || warping))
				this.ghostTrail.clear();
			else if (this.ghostTrail != null)
				this.ghostTrail.draw(drawManager, this.ship,
						this.skin.colorAt(System.currentTimeMillis()),
						engine.GhostTrail.isBoosting(this.items));
			// End of Act 1 (GOG-74): the black hole sits behind the ship,
			// which shrinks away while it is pulled in.
			long sceneNow = System.currentTimeMillis();
			// GOG-105: Blink the ship during non-fatal hit recovery.
			// This is visual only; the existing damage cooldown is unchanged.
			boolean recoveryBlinkHidden = this.lives > 0
					&& this.ship.isDestroyed() && !this.levelFinished
					&& (sceneNow / 100L) % 2L == 1L;
			if (this.blackHole != null)
				drawManager.drawBlackHole(this.blackHole.getCenterX(),
						this.blackHole.getCenterY(),
						this.blackHole.getRadius(sceneNow),
						this.blackHole.getSpin(sceneNow));
			if (this.blackHole != null && this.blackHole.isPulling(sceneNow))
				drawManager.drawEntityShrunk(this.ship,
						this.blackHole.getShipScale(sceneNow));
			else if (!warping && !recoveryBlinkHidden)
				drawManager.drawEntity(this.ship, this.ship.getPositionX(),
						this.ship.getPositionY());
			drawManager.drawWarpIn(this.warpIn, this.ship,
					this.skin.colorAt(System.currentTimeMillis()),
					SEPARATION_LINE_HEIGHT);
			if (this.warpIn != null && this.warpIn.takeImpact())
				this.screenShake.trigger();
			drawManager.drawItemShield(this.ship, this.items); // Item System (Team CS)
			drawManager.drawEndlessEnergyShield(this.ship,
					this.endlessDefensiveState.getShieldHitsRemaining(),
					this.energyShieldBreakStartedAt, System.currentTimeMillis());
			drawManager.drawEndlessBarrier(this.ship,
					this.endlessDefensiveState.isDeflectBarrier(), System.currentTimeMillis(),
					this.endlessDefensiveState.getBarrierUntil());
			if (this.armor.shieldActive(System.currentTimeMillis())) // Armor skill shield (GOG-89)
				drawManager.drawBox(this.ship.getPositionX() - 4,
						this.ship.getPositionY() - 4, this.ship.getWidth() + 8,
						this.ship.getHeight() + 8, new java.awt.Color(120, 220, 255));
			if (this.enemyShipSpecial != null)
				drawManager.drawEntity(this.enemyShipSpecial,
						this.enemyShipSpecial.getPositionX(),
						this.enemyShipSpecial.getPositionY());

			if (this.midBoss != null) {
				if (this.midBoss.isVisible())
					this.midBoss.drawBody(drawManager); // own art, GOG-77
				else if (arrival) {
					Entity body = (Entity) this.midBoss;
					StoryBossEntrance.draw(drawManager.getWorldGraphics(), this.level,
							arrivalElapsed, this.width, this.height, body.getPositionX(),
							body.getPositionY(), body.getWidth(), body.getHeight(),
							() -> this.midBoss.drawBody(drawManager));
				}
				this.midBoss.drawWarnings(drawManager);
			} else {
				this.enemyShipFormation.draw();
			}
			drawFreezeEnemyEffects();

			// Hit sparkles move with the game world.
			drawManager.drawParticles(this, this.particles,
					SEPARATION_LINE_HEIGHT);
			drawCardCombatEffects();
			drawManager.drawLightningChain(this.lightningChain);

			for (Bullet bullet : this.bullets) {
				// Comet trail, player bullets only. AUTHORED BY: VFX TEAM (Effection)
				if (this.cometTrailOn && bullet.getSpeed() < 0 && !bullet.isRpg())
					drawManager.drawBulletTrail(bullet);
				if (bullet.isRpg())
					drawRpgMissile(drawManager.getWorldGraphics(), bullet);
				else
					drawManager.drawEntity(bullet, bullet.getPositionX(),
							bullet.getPositionY());
			}
			// Stop shake offset before full-screen dim.
			drawManager.setWorldOffset(0, 0);
			// Damage dim (under HUD, so score/lives stay bright). AUTHORED BY: VFX TEAM (Effection)
			drawManager.drawDamageDim(this, this.damageDim);

			// Coins are part of the game world, so they shake too.
			drawManager.setWorldOffset(shakeX() + arrivalShakeX, shakeY() + arrivalShakeY);
			for (Coin coin : this.coins)
				drawManager.drawCoin(coin, coin.getPositionX(),
						coin.getPositionY());
			if (this.cardPickupActive && !this.cardPickupCollected) {
				double spin = (System.currentTimeMillis()
						- this.cardPickupStartedAt) * 0.014;
				EndlessCardVisuals.drawFlip(drawManager.getWorldGraphics(),
						EndlessCardVisuals.pickupFrame(), this.cardPickupX,
						this.cardPickupY, 22, 30, spin, true);
			}
			this.meteors.draw(drawManager); // VFX TEAM (Effection): draws the meteor and its diamonds
			drawManager.drawItemDrops(this.items); // Item System (Team CS)
			// HUD must stay still: remove shake offset.
			drawManager.setWorldOffset(0, 0);
			// Boss full-screen effects, e.g. the claw flash (GOG-77).
			if (this.midBoss != null)
				this.midBoss.drawOverlay(drawManager);
			// Black hole scene ends by fading to black (GOG-74).
			if (this.blackHole != null)
				drawManager.drawFadeOverlay(this,
						this.blackHole.getFadeAlpha(sceneNow));
		}

		// Points popups (above the dim, under the HUD). AUTHORED BY: VFX TEAM (Effection)
		drawManager.drawPointsEffect(this, this.pointsEffect);

		// Interface.
		drawManager.drawScore(this, this.score);
		long hudNow = System.currentTimeMillis();
		// Temporary vulnerability locks reserve hearts without treating them as lost.
		long left = Math.max(0, this.vulnerableUntil - (this.paused ? this.pauseStartedAt : hudNow));
		drawManager.drawLives(this, this.lives, realLives(),
				this.vulnerableActive ? "VULNERABLE " + ((left + 999) / 1000) + "s"
						: this.ship.isHaloSlowedAt(this.paused ? this.pauseStartedAt : hudNow) ? "SLOWED" : "",
				this.lifeHud, hudNow);
		drawLevelIndicator();
		// Explicit Y (36, not the 25 default): the level indicator now
		// sits centred at y=14, and the coin icon is tall enough that at
		// y=25 it climbs into the level text above it. Dropping it to its
		// own row below clears both.
		drawManager.drawCoinBalance(this, CurrencyManager.getInstance()
				.getCoins(), 36);
		drawManager.drawDiamonds(this, engine.DiamondManager.hudTotal(
				engine.DiamondManager.getInstance().getDiamonds(),
				this.pendingDiamonds)); // GOG-157: count caught diamonds
		drawManager.drawHorizontalLine(this, SEPARATION_LINE_HEIGHT - 1);
		drawManager.drawItemHud(this, this.items); // Item System (Team CS)
		// Boss health bar: fixed overlay a row below the item HUD slots
		// (y 43-59, Team CS), so the two never collide.
		playHealthCue(drawManager.drawBossHealthBar(this, this.midBoss, 64, this.bossHud, hudNow));
		// GOG-101: upgrade only the incoming Story boss warning. Other
		// boss hints (e.g. repair drones) and other modes keep their old UI.
		String warning = this.midBoss == null ? null : this.midBoss.getWarningText();
		boolean incoming = BossWarningOverlay.isIncoming(isStoryAttempt(), this.level, warning);
		boolean warningVisible = incoming && !this.paused && !this.levelFinished && this.lives > 0;
		// Endless boss waves warn in the countdown instead (GOG-138).
		long countdownElapsed = System.currentTimeMillis() - this.gameStartTime;
		boolean endlessWarning = !this.paused && !this.levelFinished && this.lives > 0
				&& !this.quickStoryIntro && !this.inputDelay.checkFinished()
				&& BossWarningOverlay.isEndlessWarning(EndlessMode.isEnabled(),
						this.midBoss != null && engine.EndlessBosses.isBossWave(this.level),
						countdownElapsed);
		// The alarm plays over BGM, once per visible warning (not every frame).
		this.bossWarningAlarm.setActive((warningVisible || endlessWarning)
				&& !SoundManager.getInstance().isMuted());
		if (incoming) {
			if (warningVisible)
				BossWarningOverlay.draw(drawManager.getWorldGraphics(),
						drawManager.getPixelFont(16f, true), this.width, this.height,
						this.level, System.currentTimeMillis() - this.bossWarningStartedAt);
		} else if (warning != null && (System.currentTimeMillis() / 250) % 2 == 0) {
			String[] lines = warning.split("\n");
			int top = this.height / 2
					- (lines.length - 1) * WARNING_LINE_HEIGHT / 2;
			for (int i = 0; i < lines.length; i++)
				drawManager.drawCenteredRegularString(this, lines[i],
						top + i * WARNING_LINE_HEIGHT, Color.RED);
		}
		// Low-health glitch (covers game + HUD). AUTHORED BY: VFX TEAM (Effection)
		this.glitch.setEnabled(this.lowHealthActive && !this.levelFinished);
		drawManager.drawGlitch(this, this.glitch);

		if (this.paused) {
			String[] options = { PauseOption.RESUME.getLabel(),
					restartLabel(),
					canSkipBossVictory() ? "Skip animation" : PauseOption.QUIT.getLabel() };
			drawManager.drawPauseMenu(this, options,
					this.pauseSelection.ordinal());
			drawManager.drawKeyHints(this,
					"w/s or mouse, space or click, P to resume");
		}

		// Countdown to game start (skipped while paused, so the pause menu
		// stays visible instead of being painted over).
		if (!this.paused && this.quickStoryIntro && !this.levelFinished && this.lives > 0) {
			long elapsed = System.currentTimeMillis() - this.gameStartTime;
			if (StoryLevelIntro.isVisible(elapsed, this.midBoss != null)) {
				StoryLevelIntro.draw(drawManager.getWorldGraphics(),
						drawManager.getPixelFont(16f, true), this.width, this.height,
						this.level, elapsed);
			}
		} else if (!this.quickStoryIntro && !this.paused && !this.inputDelay.checkFinished()) {
			int countdown = (int) ((INPUT_DELAY
					- (System.currentTimeMillis()
					- this.gameStartTime)) / 1000);
			if (endlessWarning) {
				// Endless boss wave (GOG-138): the story boss panel with
				// the boss's name, the alarm and a short shake, then
				// 3-2-1-GO as usual.
				BossWarningOverlay.drawBoss(drawManager.getWorldGraphics(),
						drawManager.getPixelFont(16f, true), this.width, this.height,
						engine.EndlessBosses.bossName(this.level), countdownElapsed);
				if (countdownElapsed < BossWarningOverlay.ENDLESS_SHAKE_MILLIS)
					this.screenShake.trigger();
			} else {
				drawManager.drawCountDown(this, this.level, countdown,
						this.bonusLife);
				drawManager.drawHorizontalLine(this, this.height / 2 - this.height
						/ 12);
				drawManager.drawHorizontalLine(this, this.height / 2 + this.height
						/ 12);
			}
			drawManager.drawItemHint(this, this.items); // Item System (Team CS)
			drawManager.drawKeyHints(this, EndlessMode.isEnabled()
					? "arrows / WASD fly anywhere, P to pause"
					: "P to pause");
		}


		// Game over animation. AUTHORED BY: VFX TEAM (Effection)
		if (this.shrinkingEnemies != null)
			drawShrinkingEnemies();
		if (this.showGameOverText)
			drawGameOverSequence();

		// Draw the notification after every gameplay and HUD element.
		if (this.unlockedAchievement != null)
			drawManager.drawAchievementUnlocked(this, this.unlockedAchievement,
					System.currentTimeMillis() - this.achievementPopupStartedAt,
					ACHIEVEMENT_POPUP_INTERVAL, ACHIEVEMENT_POPUP_SLIDE_IN,
					ACHIEVEMENT_POPUP_SLIDE_OUT);

		drawManager.completeDrawing(this);
	}

	/**
	 * Scatters sparkles from the center of a destroyed ship.
	 * Must be called BEFORE the ship is destroyed, while its position and
	 * size are still valid.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param ship
	 *            Ship that was destroyed.
	 */
	/**
	 * Blink Dash capstone (GOG-91): a double-tap of left or right moves
	 * the ship 80 px at once, kept on screen.
	 *
	 * @param leftDown
	 *            Left held this frame.
	 * @param rightDown
	 *            Right held this frame.
	 */
	private void blinkDash(final boolean leftDown, final boolean rightDown) {
		long now = System.currentTimeMillis();
		int dash = 0;
		if (leftDown && !this.leftWasDown)
			dash = this.capstones.onDirectionPressed(-1, now);
		if (rightDown && !this.rightWasDown)
			dash = this.capstones.onDirectionPressed(1, now);
		this.leftWasDown = leftDown;
		this.rightWasDown = rightDown;
		if (dash != 0)
			this.ship.setPositionX(Math.max(1, Math.min(this.width - 1
					- this.ship.getWidth(), this.ship.getPositionX() + dash)));
	}

	/**
	 * Triple Barrel capstone (GOG-91): every 3rd volley gets a third bullet
	 * straight up the middle.
	 */
	private void addMiddleBullet() {
		if (this.ship.getLastShot().isEmpty()
				|| !this.capstones.addsMiddleBullet())
			return;
		Bullet first = this.ship.getLastShot().get(0);
		this.bullets.add(BulletPool.getBullet(this.ship.getPositionX()
						+ this.ship.getWidth() / 2, first.getPositionY(),
				first.getSpeed()));
		this.bulletsShot++;
	}

	/**
	 * Shockwave capstone (GOG-91): a kill also hits the enemies right next
	 * to it, with the usual rewards. Those hits don't make new shockwaves.
	 *
	 * @param hit
	 *            Enemy that was just destroyed.
	 */
	private void shockwave(final EnemyShip hit) {
		if (!this.capstones.hasShockwave())
			return;
		int centerX = hit.getPositionX() + hit.getWidth() / 2;
		int centerY = hit.getPositionY() + hit.getHeight() / 2;
		List<EnemyShip> near = new ArrayList<EnemyShip>();
		for (EnemyShip other : this.enemyShipFormation)
			if (other != hit && !other.isDestroyed()
					&& SkillCapstones.isNextTo(centerX, centerY, other))
				near.add(other);
		for (EnemyShip other : near) {
			if (!other.takeDamage(1))
				continue;
			rewardKill(other);
			this.enemyShipFormation.destroy(other);
		}
	}

	private void spawnSparkles(final EnemyShip ship) {
		float centerX = ship.getPositionX() + ship.getWidth() / 2f;
		float centerY = ship.getPositionY() + ship.getHeight() / 2f;
		for (int i = 0; i < 14; i++) {
			Color color = SPARKLE_COLORS[(int) (Math.random()
					* SPARKLE_COLORS.length)];
			this.particles.add(new Particle(centerX, centerY, color));
		}
	}

	/**
	 * Moves the sparkles and removes the ones that faded away or left the
	 * play area. Called every frame, outside the levelFinished gate, so
	 * sparkles keep fading after a level ends instead of piling up.
	 * Removal happens after the update loop, never during iteration.
	 * AUTHORED BY: VFX TEAM (Effection)
	 */
	private void updateParticles() {
		for (Particle particle : this.particles)
			particle.update();
		this.particles.removeIf(particle -> particle.isDead()
				|| !particle.isInside(0, SEPARATION_LINE_HEIGHT,
				this.width, this.height));
	}

	/**
	 * Cleans bullets that go off screen.
	 */
	private void cleanBullets() {
		Set<Bullet> recyclable = new HashSet<Bullet>();
		refreshRpgMissileTargets();
		for (Bullet bullet : this.bullets) {
			bullet.update();
			if (bullet.getPositionY() < SEPARATION_LINE_HEIGHT
					|| bullet.getPositionY() > this.height
					|| bullet.getPositionY() > bullet.getMaxY() // short range (GOG-76)
					|| bullet.getPositionX() + bullet.getWidth() < 0
					|| bullet.getPositionX() > this.width)
				recyclable.add(bullet);
		}
		this.bullets.removeAll(recyclable);
		BulletPool.recycle(recyclable);
	}

	/**
	 * Moves the ship up or down in endless free roam (GOG-7). It stays
	 * between FREE_ROAM_TOP and its starting row at the bottom.
	 */
	private void moveFreeRoam() {
		boolean moveUp = inputManager.isKeyDown(KeyEvent.VK_UP)
				|| inputManager.isKeyDown(KeyEvent.VK_W);
		boolean moveDown = inputManager.isKeyDown(KeyEvent.VK_DOWN)
				|| inputManager.isKeyDown(KeyEvent.VK_S);
		int speed = moveUp != moveDown ? this.ship.getMovementStep() : 0;
		int y = this.ship.getPositionY();
		if (moveUp && !moveDown)
			this.ship.setPositionY(Math.max(FREE_ROAM_TOP, y - speed));
		if (moveDown && !moveUp)
			this.ship.setPositionY(Math.min(
					this.height - SHIP_ROW_FROM_BOTTOM, y + speed));
	}

	/**
	 * Free roam (GOG-7): flying into an enemy costs a life, like being shot
	 * (a shield blocks it), and sends the ship back to its starting row.
	 * The enemy is wrecked too, but gives no score, coins or drops, so
	 * ramming is not a way to farm rewards.
	 *
	 * Boss waves (GOG-125) have no formation: flying into the boss or one
	 * of its helpers costs a life the same way, but leaves them unhurt.
	 */
	private void manageFreeRoamCrashes() {
		if (!EndlessMode.isEnabled() || this.levelFinished
				|| this.ship.isDestroyed() || this.lives <= 0)
			return;
		if (this.enemyShipFormation != null) {
			EnemyShip rammed = null;
			for (EnemyShip enemyShip : this.enemyShipFormation) {
				if (!enemyShip.isDestroyed()
						&& checkCollision(enemyShip, this.ship)) {
					rammed = enemyShip;
					break;
				}
			}
			if (rammed == null)
				return;
			spawnSparkles(rammed);
			this.enemyShipFormation.destroy(rammed);
		} else if (!rammedBoss()) {
			return;
		}
		this.screenShake.trigger();
		// Back to the starting row, so the ship does not crash again
		// straight away into the enemies next to the one it hit.
		this.ship.setPositionY(this.height - SHIP_ROW_FROM_BOTTOM);
		if (INVINCIBLE)
			return;
		if (this.capstones.dashInvincible(System.currentTimeMillis()) // Blink Dash (GOG-91)
				|| this.armor.tryBlockHit(System.currentTimeMillis())) { // Armor skill nodes (GOG-89)
			this.logger.info("Crashed into an enemy, blocked by Armor.");
			return;
		}
		if (this.items.tryBlockHit()) { // Shield item (Team CS)
			this.logger.info("Crashed into an enemy, blocked by shield.");
			return;
		}
		if (shouldBlockEndlessHit()) {
			this.logger.info("Crashed into an enemy, blocked by an Endless defensive card.");
			return;
		}
		this.ship.destroy();
		this.lives--;
		activateEndlessBarrierAfterCleanHit();
		this.armor.onLifeLost(this.lives, System.currentTimeMillis()); // GOG-89
		PlayerSounds.playHit(this.lives);
		this.tookDamage = true;
		GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives);
		this.logger.info("Crashed into an enemy, " + this.lives
				+ " lives remaining.");
	}

	/**
	 * @return True if the ship touches the boss (while it can be seen) or
	 *         one of its helpers (GOG-125).
	 */
	private boolean rammedBoss() {
		if (this.midBoss == null || this.midBoss.isDestroyed())
			return false;
		if (this.midBoss instanceof Entity && this.midBoss.isVisible()
				&& checkCollision((Entity) this.midBoss, this.ship))
			return true;
		for (EnemyShip minion : this.midBoss.getMinions())
			if (!minion.isDestroyed() && checkCollision(minion, this.ship))
				return true;
		return false;
	}

	/** @return Screen shake x, plus the boss's own shake (GOG-77). */
	private int shakeX() {
		java.awt.Point boss = this.midBoss != null
				? this.midBoss.getShakeOffset() : null;
		return this.screenShake.getOffsetX() + (boss != null ? boss.x : 0);
	}

	/** @return Screen shake y, plus the boss's own shake (GOG-77). */
	private int shakeY() {
		java.awt.Point boss = this.midBoss != null
				? this.midBoss.getShakeOffset() : null;
		return this.screenShake.getOffsetY() + (boss != null ? boss.y : 0);
	}

	/**
	 * Boss attacks that aren't bullets (GOG-77: AI Commander laser and Claw
	 * Slam). Story Commander halos slow instead of taking a life.
	 */
	private void manageBossAttackHits() {
		int hits;
		if (isStoryFinalBoss() && isStoryAttempt()) {
			hits = ((AICommander) this.midBoss).takePlayerHits(this.ship, () -> {
				if (!INVINCIBLE && !this.levelFinished && this.lives > 0
						&& !this.ship.isDestroyed()
						&& !this.capstones.dashInvincible(System.currentTimeMillis()))
					this.ship.slowFromHalo();
			});
		} else {
			hits = this.midBoss.takePlayerHits(this.ship);
		}
		for (int i = 0; i < hits; i++) {
			if (this.levelFinished || this.ship.isDestroyed()
					|| this.lives <= 0)
				return;
			if (INVINCIBLE)
				continue;
			if (this.capstones.dashInvincible(System.currentTimeMillis()) // Blink Dash (GOG-91)
					|| this.armor.tryBlockHit(System.currentTimeMillis()) // Armor skill nodes (GOG-89)
					|| this.items.tryBlockHit() || shouldBlockEndlessHit()) { // Shield item / Endless defensive cards
				this.midBoss.onPlayerHitBlocked();
				this.logger.info("Boss attack blocked by a shield.");
				continue;
			}
			this.ship.destroy();
			this.lives--;
			activateEndlessBarrierAfterCleanHit();
			this.armor.onLifeLost(this.lives, System.currentTimeMillis()); // GOG-89
			PlayerSounds.playHit(this.lives);
			this.tookDamage = true;
			GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives);
			this.logger.info("Hit by a boss attack, " + this.lives
					+ " lives remaining.");
		}
	}

	/**
	 * Manages collisions between bullets and ships.
	 */
	private void manageCollisions() {
		Set<Bullet> recyclable = new HashSet<Bullet>();
		// Bullets Hex Sentinel shields send back (GOG-85); added after the
		// loop so the bullet set isn't changed while it is being read.
		Set<Bullet> reflected = new HashSet<Bullet>();
		for (Bullet bullet : this.bullets) {
			if (bullet.getSpeed() > 0 && !bullet.isRpg()) {
				if (!this.levelFinished && !this.ship.isDestroyed()
						&& !checkCollision(bullet, this.ship)
						&& this.skillShots.nearMiss(bullet, this.ship)) {
					this.score += SkillShots.NEAR_MISS_SCORE; // Near Miss (GOG-89)
					this.pointsEffect.spawn(bullet.getPositionX(),
							this.ship.getPositionY(), SkillShots.NEAR_MISS_SCORE);
				}
				if (checkCollision(bullet, this.ship) && !this.levelFinished
						&& !recyclable.contains(bullet)) {
					if (tryDeflectEndlessBullet(bullet)) {
						this.logger.info("Enemy projectile reflected by the Endless Deflect Barrier.");
						continue;
					}
					recyclable.add(bullet);
					if (bullet.isVulnerable()) {
						// Energy Shield / active barrier can absorb the Stinger hit too.
						if (!this.ship.isDestroyed() && !INVINCIBLE
								&& shouldBlockEndlessHit()) {
							this.logger.info("Stinger hit blocked by an Endless defensive card.");
						} else {
							// Stinger bullet: 1 life left for 5 s (GOG-86).
							startVulnerable();
						}
					} else if (bullet.isFreezing()) {
						// Polar freeze bullet: locks the ship, no life lost (GOG-84).
						if (this.ship.freeze())
							this.logger.info("Player ship frozen by a Polar bullet.");
					} else if (!this.ship.isDestroyed() && !INVINCIBLE
							&& !this.capstones.dashInvincible(System.currentTimeMillis()) // Blink Dash (GOG-91)
							&& !this.armor.tryBlockHit(System.currentTimeMillis()) // Armor skill nodes (GOG-89)
							&& !this.items.tryBlockHit() // Shield item (Team CS)
							&& !shouldBlockEndlessHit()) { // Energy Shield / active barrier
						this.ship.destroy();
						this.lives--;
						activateEndlessBarrierAfterCleanHit();
						this.armor.onLifeLost(this.lives, System.currentTimeMillis()); // GOG-89
						PlayerSounds.playHit(this.lives); // <-- Ajout du son
						this.tookDamage = true; // Survivor tiers (Mantis)
						GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives); // AUTHORED BY: VFX TEAM (Effection)
						this.logger.info("Hit on player ship, " + this.lives
								+ " lives remaining.");
					}
				}
			} else {
				// Explosive RPG is a separate projectile: one impact, one area-damage pass.
				if (bullet.isRpg()) {
					if (rpgTouchesEnemy(bullet)) {
						explodeRpg(bullet);
						recyclable.add(bullet);
					} else if (this.meteors.tryHit(bullet)) {
						recyclable.add(bullet);
					}
					continue;
				}
				// Stinger bullets can be shot down (GOG-86).
				Bullet shotDown = findVulnerableBulletHit(bullet, recyclable);
				if (shotDown != null) {
					recyclable.add(bullet);
					recyclable.add(shotDown);
					continue;
				}
				// Boss stages are the ones that actually spawned a boss, so
				// endless waves 5 and 10 hit their formation (GOG-7).
				if (this.midBoss != null) {
					// Boss minions (GOG-75 Tempest Queen mobs) are hit first.
					if (hitBossMinion(bullet)) {
						recyclable.add(bullet);
					} else if (!this.midBoss.isDestroyed()
							&& checkCollision(bullet, (Entity) this.midBoss)
							&& this.midBoss.isHitBy(bullet)) { // gaps in the art, GOG-77
						int hpBefore = this.midBoss.getHp();
						this.score += this.midBoss.manageCollisionsBoss(bullet);
						triggerCardChainLightning((Entity) this.midBoss, bullet);
						// Heavy Impact: every 5th boss hit counts twice (GOG-89).
						if (!this.midBoss.isDestroyed()
								&& this.skillShots.heavyImpact())
							this.score += this.midBoss.manageCollisionsBoss(bullet);
						// Only genuine, nonlethal hits on the Story Commander can drop life.
						if (!this.midBoss.isDestroyed() && this.lives > 0
								&& isStoryFinalBoss() && isStoryAttempt()
								&& this.midBoss.getHp() < hpBefore)
							this.items.onFinalBossHit(false,
									bullet.getPositionX() + bullet.getWidth() / 2.0,
									bullet.getPositionY());
						if (this.midBoss.isDestroyed()) {
							this.shipsDestroyed++;
							this.screenShake.trigger();
							if (!StoryReplay.isActive())
								showUnlockedAchievement(Core.getAchievementManager()
										.recordBossDefeated());
							if (!StoryReplay.isActive())
								showUnlockedAchievement(Core.getAchievementManager()
										.recordEnemyDefeated());
						}
						recyclable.add(bullet);
					}
				} else {
					for (EnemyShip enemyShip : this.enemyShipFormation) {
						if (!enemyShip.isDestroyed()
								&& checkCollision(bullet, enemyShip)) {
							// Comet: the first hit sends it diving at the
							// player instead of killing it (GOG-86).
							if (this.enemyShipFormation.startDive(enemyShip,
									this.ship)) {
								recyclable.add(bullet);
								SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
								continue;
							}
							// Surviving hits consume the bullet without awarding kill rewards.
							boolean shielded = enemyShip.getShield() > 0;
							if (!enemyShip.takeDamage(1)) {
								SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
								// Hex Sentinel: its shield sends the bullet back at the player.
								if (shielded && enemyShip.getType() == EnemyType.HEX_SENTINEL) {
									recyclable.add(bullet);
									this.enemyShipFormation.reflectShot(bullet, reflected);
								} else {
									if (!shielded)
										triggerCardChainLightning(enemyShip, bullet);
									if (this.skillShots.passThrough(bullet)) {
										if (bullet.isPiercingCard())
											SoundManager.getInstance().playSfx(Sound.PIERCING_BULLET_HIT);
										bullet.setPositionY(enemyShip.getPositionY() - bullet.getHeight());
									} else
										recyclable.add(bullet);
								}
								continue;
							}
							int killPoints = this.items.scoreFor(enemyShip.getPointValue());
							this.score += killPoints;
							// Crossfire: both bullets of a volley kill (GOG-89).
							this.score += this.skillShots.crossfireBonus(bullet, killPoints);
							this.shipsDestroyed++;
							spawnSparkles(enemyShip);
							this.enemyShipFormation.destroy(enemyShip);
							triggerCardChainLightning(enemyShip, bullet);
							if (this.lightningOn) // Lightning Chain. AUTHORED BY: VFX TEAM (Effection)
								this.lightningChain.onKill(
										enemyShip.getPositionX() + enemyShip.getWidth() / 2,
										enemyShip.getPositionY() + enemyShip.getHeight() / 2,
										aliveEnemyCenters());
							this.screenShake.trigger();
							this.pointsEffect.spawn(
									enemyShip.getPositionX() + enemyShip.getWidth() / 2,
									enemyShip.getPositionY() + enemyShip.getHeight() / 2,
									enemyShip.getPointValue());
							queueScoreBoostPopup(enemyShip, false); // Item System (Team CS)
							maybeDropCoin(enemyShip);
							this.items.onEnemyDefeated(enemyShip, false);
							if (!StoryReplay.isActive())
								showUnlockedAchievement(Core.getAchievementManager()
										.recordEnemyDefeated());
							shockwave(enemyShip); // Shockwave capstone (GOG-91)
							// Piercing skill nodes and the Piercing Bullet card let
							// the projectile continue through the defeated enemy.
							boolean passedThrough = this.skillShots.passThrough(bullet);
							if (passedThrough) {
								if (bullet.isPiercingCard())
									SoundManager.getInstance().playSfx(Sound.PIERCING_BULLET_HIT);
							} else
								recyclable.add(bullet);
						}
					}
				}
				if (this.enemyShipSpecial != null
						&& !this.enemyShipSpecial.isDestroyed()
						&& checkCollision(bullet, this.enemyShipSpecial)) {
					this.score += this.items.scoreFor(this.enemyShipSpecial.getPointValue()); // score boost (Team CS)
					this.shipsDestroyed++;
					spawnSparkles(this.enemyShipSpecial); // AUTHORED BY: VFX TEAM (Effection)
					this.enemyShipSpecial.destroy();
					triggerCardChainLightning(this.enemyShipSpecial, bullet);
					this.screenShake.trigger();
					// Bonus points popup. AUTHORED BY: VFX TEAM (Effection)
					this.pointsEffect.spawnBonus(
							this.enemyShipSpecial.getPositionX() + this.enemyShipSpecial.getWidth() / 2,
							this.enemyShipSpecial.getPositionY() + this.enemyShipSpecial.getHeight() / 2,
							this.enemyShipSpecial.getPointValue());
					queueScoreBoostPopup(this.enemyShipSpecial, true); // Item System (Team CS)
					dropCoin(this.enemyShipSpecial, BONUS_COIN_VALUE);
					this.items.onEnemyDefeated(this.enemyShipSpecial, true);
					if (!StoryReplay.isActive())
						showUnlockedAchievement(Core.getAchievementManager()
								.recordEnemyDefeated());
					this.enemyShipSpecialExplosionCooldown.reset();
					recyclable.add(bullet);
				}
				// Bonus meteor: only player bullets hit it. VFX TEAM (Effection)
				if (!recyclable.contains(bullet) && this.meteors.tryHit(bullet))
					recyclable.add(bullet);
			}
		}
		this.bullets.removeAll(recyclable);
		BulletPool.recycle(recyclable);
		this.bullets.addAll(reflected);
	}

	/** Marks only Ship.getLastShot() as normal-bullet card eligible. */
	private void markNormalCardProjectiles() {
		for (Bullet bullet : this.ship.getLastShot())
			bullet.setChainEligible(true);
		for (Bullet bullet : this.bullets)
			if (bullet.getSpeed() < 0 && bullet.getPierce() == Integer.MAX_VALUE)
				bullet.setPiercingCard(true);
	}

	/** Builds the current set of valid arcade-missile targets. */
	private List<Entity> getRpgTargets() {
		List<Entity> targets = new ArrayList<Entity>();
		if (this.midBoss != null) {
			for (EnemyShip minion : this.midBoss.getMinions())
				if (!minion.isDestroyed())
					targets.add(minion);
			if (!this.midBoss.isDestroyed())
				targets.add((Entity) this.midBoss);
		} else {
			for (EnemyShip enemy : this.enemyShipFormation)
				if (!enemy.isDestroyed())
					targets.add(enemy);
		}
		if (this.enemyShipSpecial != null && !this.enemyShipSpecial.isDestroyed())
			targets.add(this.enemyShipSpecial);
		return targets;
	}

	/** Fires independent, slow homing missiles every five seconds. */
	private void updateExplosiveRpgCard() {
		if (!EndlessMode.isEnabled() || this.paused || this.levelFinished
				|| this.ship.isDestroyed())
			return;
		int level = EndlessCardSelection.getCardLevel(
				EndlessCardManager.EXPLOSIVE_RPG);
		if (level < 1 || System.currentTimeMillis() - this.lastRpgShotAt < 5000L)
			return;
		List<Entity> targets = getRpgTargets();
		if (targets.isEmpty())
			return;

		int count = OffensiveCardMechanics.rpgProjectileCount(level);
		int missileWidth = Math.max(14, this.ship.getWidth() / 2);
		int missileHeight = Math.max(22, this.ship.getHeight() / 2);
		int launchX = this.ship.getPositionX() + this.ship.getWidth() / 2;
		int launchY = this.ship.getPositionY();
		SoundManager.getInstance().playSfx(Sound.EXPLOSIVE_RPG_LAUNCH);
		SoundManager.getInstance().playSfx(Sound.EXPLOSIVE_RPG_TARGET_LOCK);
		for (int i = 0; i < count; i++) {
			Entity target = targets.get(java.util.concurrent.ThreadLocalRandom
					.current().nextInt(targets.size()));
			Bullet missile = new Bullet(launchX - missileWidth / 2,
					launchY - missileHeight, -2, missileWidth, missileHeight);
			missile.setRpg(true);
			missile.setRpgTarget(target);
			this.bullets.add(missile);
		}
		this.lastRpgShotAt = System.currentTimeMillis();
	}

	/** Reacquires a live target if a missile's previous target disappeared. */
	private void refreshRpgMissileTargets() {
		List<Entity> targets = getRpgTargets();
		for (Bullet bullet : this.bullets) {
			if (!bullet.isRpg())
				continue;
			Entity target = bullet.getRpgTarget();
			if (target == null || !bullet.isRpgTargetAlive()) {
				Entity newTarget = targets.isEmpty() ? null : targets.get(
						java.util.concurrent.ThreadLocalRandom.current()
						.nextInt(targets.size()));
				bullet.setRpgTarget(newTarget);
				if (newTarget != null && newTarget != target)
					SoundManager.getInstance().playSfx(Sound.EXPLOSIVE_RPG_TARGET_LOCK);
			}
		}
	}

	/** True when an RPG touches any live enemy, boss or boss minion. */
	private boolean rpgTouchesEnemy(final Bullet bullet) {
		if (this.midBoss != null) {
			if (!this.midBoss.isDestroyed()
					&& checkCollision(bullet, (Entity) this.midBoss))
				return true;
			for (EnemyShip minion : this.midBoss.getMinions())
				if (!minion.isDestroyed() && checkCollision(bullet, minion))
					return true;
		} else {
			for (EnemyShip enemy : this.enemyShipFormation)
				if (!enemy.isDestroyed() && checkCollision(bullet, enemy))
					return true;
		}
		return this.enemyShipSpecial != null && !this.enemyShipSpecial.isDestroyed()
				&& checkCollision(bullet, this.enemyShipSpecial);
	}

	/**
	 * Applies one 3-by-3 enemy-area blast. Every enemy is visited once, and
	 * this direct damage path never re-enters bullet collision or kill hooks.
	 */
	private void explodeRpg(final Bullet bullet) {
		SoundManager.getInstance().playSfx(Sound.EXPLOSIVE_RPG_EXPLOSION);
		int centerX = bullet.getPositionX() + bullet.getWidth() / 2;
		int centerY = bullet.getPositionY() + bullet.getHeight() / 2;
		long now = System.currentTimeMillis();
		this.rpgExplosionMarks.add(new long[] { centerX, centerY, now });
		for (int i = 0; i < 32; i++)
			this.particles.add(new Particle(centerX, centerY,
					i % 3 == 0 ? new Color(255, 210, 70) : new Color(255, 115, 25)));
		if (this.midBoss != null) {
			for (EnemyShip minion : this.midBoss.getMinions()) {
				if (!minion.isDestroyed() && insideBlast(minion, centerX, centerY)) {
					if (minion.takeDamage(1)) {
						minion.destroy();
						rewardKill(minion);
					} else {
						SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
					}
				}
			}
			Entity boss = (Entity) this.midBoss;
			if (!this.midBoss.isDestroyed() && insideBlast(boss, centerX, centerY)
					&& this.midBoss.isHitBy(bullet)) {
				this.score += this.midBoss.manageCollisionsBoss(bullet);
				if (this.midBoss.isDestroyed()) {
					this.shipsDestroyed++;
					this.screenShake.trigger();
					if (!StoryReplay.isActive())
						showUnlockedAchievement(Core.getAchievementManager().recordBossDefeated());
					if (!StoryReplay.isActive())
						showUnlockedAchievement(Core.getAchievementManager().recordEnemyDefeated());
				}
			}
		} else {
			for (EnemyShip enemy : this.enemyShipFormation) {
				if (enemy.isDestroyed() || !insideBlast(enemy, centerX, centerY))
					continue;
				if (enemy.takeDamage(1)) {
					this.enemyShipFormation.destroy(enemy);
					rewardKill(enemy);
				} else {
					SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
				}
			}
		}
		if (this.enemyShipSpecial != null && !this.enemyShipSpecial.isDestroyed()
				&& insideBlast(this.enemyShipSpecial, centerX, centerY)
				&& this.enemyShipSpecial.takeDamage(1)) {
			this.enemyShipSpecial.destroy();
			this.score += this.items.scoreFor(this.enemyShipSpecial.getPointValue());
			this.shipsDestroyed++;
			spawnSparkles(this.enemyShipSpecial);
			this.screenShake.trigger();
			this.pointsEffect.spawnBonus(
					this.enemyShipSpecial.getPositionX() + this.enemyShipSpecial.getWidth() / 2,
					this.enemyShipSpecial.getPositionY() + this.enemyShipSpecial.getHeight() / 2,
					this.enemyShipSpecial.getPointValue());
			queueScoreBoostPopup(this.enemyShipSpecial, true);
			dropCoin(this.enemyShipSpecial, BONUS_COIN_VALUE);
			this.items.onEnemyDefeated(this.enemyShipSpecial, true);
			if (!StoryReplay.isActive())
				showUnlockedAchievement(Core.getAchievementManager().recordEnemyDefeated());
			this.enemyShipSpecialExplosionCooldown.reset();
		}
	}

	/** Starts or stops the Freeze Enemy ambience with the gameplay lifecycle. */
	private void updateDefensiveCardAudio() {
		boolean shouldPlay = EndlessMode.isEnabled()
				&& EndlessCardSelection.getCardLevel(EndlessCardManager.FREEZE_ENEMY) > 0
				&& !this.paused && !this.levelFinished && this.lives > 0;
		SoundManager sounds = SoundManager.getInstance();
		if (shouldPlay && !this.freezeAmbiencePlaying) {
			sounds.loopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
			this.freezeAmbiencePlaying = true;
		} else if (!shouldPlay && this.freezeAmbiencePlaying) {
			sounds.stopSfx(Sound.FREEZE_ENEMY_AMBIENCE);
			this.freezeAmbiencePlaying = false;
		}
	}

	/** Draws the icy overlay over all enemies, including detached and special enemies. */
	private void drawFreezeEnemyEffects() {
		if (!EndlessMode.isEnabled() || this.paused || this.levelFinished
				|| this.lives <= 0
				|| EndlessCardSelection.getCardLevel(EndlessCardManager.FREEZE_ENEMY) <= 0)
			return;
		long now = System.currentTimeMillis();
		drawFreezeEnemyFormation(this.enemyShipFormation, drawManager, now);
		if (this.enemyShipSpecial != null && !this.enemyShipSpecial.isDestroyed())
			drawManager.drawFreezeEffect(this.enemyShipSpecial, now);
		if (this.midBoss != null && this.midBoss.isVisible() && !this.midBoss.isDestroyed())
			drawManager.drawFreezeEffect((Entity) this.midBoss, now);
	}

	/**
	 * Draws freeze overlays for a regular enemy formation when one exists.
	 * Boss waves do not create an EnemyShipFormation, so a null formation is
	 * expected while Freeze Enemy is active on those waves (GOG-122).
	 */
	static void drawFreezeEnemyFormation(final EnemyShipFormation formation,
	                                     final DrawManager manager, final long now) {
		if (formation == null)
			return;
		for (EnemyShip enemy : formation)
			if (enemy != null && !enemy.isDestroyed())
				manager.drawFreezeEffect(enemy, now);
	}

	/**
	 * Consumes one Energy Shield hit or blocks a hit during an active barrier.
	 * Call only after the existing dash, armor and item blockers have declined.
	 */
	private boolean shouldBlockEndlessHit() {
		if (!EndlessMode.isEnabled())
			return false;
		long now = System.currentTimeMillis();
		int shieldBefore = this.endlessDefensiveState.getShieldHitsRemaining();
		boolean blocked = this.endlessDefensiveState.blocksHit(now);
		if (blocked && shieldBefore > 0
				&& this.endlessDefensiveState.getShieldHitsRemaining() == 0) {
			this.energyShieldBreakStartedAt = now;
			SoundManager.getInstance().playSfx(Sound.ENERGY_SHIELD_BREAK);
		}
		return blocked;
	}

	/** Starts the selected barrier only after a hit has actually cost one life. */
	private void activateEndlessBarrierAfterCleanHit() {
		if (!EndlessMode.isEnabled())
			return;
		int emergencyLevel = EndlessCardSelection.getCardLevel(
				EndlessCardManager.EMERGENCY_BARRIER);
		int deflectLevel = EndlessCardSelection.getCardLevel(
				EndlessCardManager.DEFLECT_BARRIER);
		boolean deflect = deflectLevel > 0 && emergencyLevel == 0;
		int level = deflect ? deflectLevel : emergencyLevel;
		long duration = DefensiveCardMechanics.barrierDurationMillis(level);
		if (duration <= 0L)
			return;
		this.endlessDefensiveState.activateBarrier(
				System.currentTimeMillis(), duration, deflect);
		SoundManager.getInstance().playSfx(deflect
				? Sound.DEFLECT_BARRIER_ACTIVATE
				: Sound.EMERGENCY_BARRIER_ACTIVATE);
	}

	/** Reflects a projectile that touches an active Deflect Barrier back upward. */
	private boolean tryDeflectEndlessBullet(final Bullet bullet) {
		if (!EndlessMode.isEnabled() || bullet == null
				|| !this.endlessDefensiveState.isDeflectBarrierActive(System.currentTimeMillis()))
			return false;
		bullet.setSpeed(-Math.max(1, Math.abs(bullet.getSpeed())));
		bullet.setSpeedX(-bullet.getSpeedX());
		bullet.setSprite();
		SoundManager.getInstance().playSfx(Sound.DEFLECT_BARRIER_HIT);
		return true;
	}

	private boolean insideBlast(final Entity enemy, final int x, final int y) {
		return OffensiveCardMechanics.rpgBlastOverlapsBounds(
				enemy.getPositionX(), enemy.getPositionY(),
				enemy.getWidth(), enemy.getHeight(), x, y);
	}

	/**
	 * Chains from the original hit through immediately adjacent formation cells.
	 * The Jira level value is the TOTAL number of enemies hit, including the
	 * original bullet target.
	 */
	private void triggerCardChainLightning(final Entity source,
			final Bullet bullet) {
		if (!EndlessMode.isEnabled() || source == null
				|| !(source instanceof EnemyShip))
			return;
		int level = EndlessCardSelection.getCardLevel(EndlessCardManager.CHAIN_LIGHTNING);
		if (level < 1 || !OffensiveCardMechanics.beginChain(bullet))
			return;

		int totalTargets = OffensiveCardMechanics.chainTargetCount(level);
		int additionalTargets = Math.max(0, totalTargets - 1);
		EnemyShip current = (EnemyShip) source;
		Set<EnemyShip> chained = new HashSet<EnemyShip>();
		chained.add(current);
		// Different short variants keep rapid consecutive hops audible instead
		// of repeatedly restarting one clip before it can be heard.
		Sound[] chainLinkSounds = {
				Sound.CHAIN_LIGHTNING_LINK_1,
				Sound.CHAIN_LIGHTNING_LINK_2,
				Sound.CHAIN_LIGHTNING_LINK_3,
				Sound.CHAIN_LIGHTNING_LINK_4
		};

		for (int i = 0; i < additionalTargets; i++) {
			List<EnemyShip> adjacent = this.midBoss == null
					? this.enemyShipFormation.getAdjacentEnemies(current)
					: new ArrayList<EnemyShip>();
			adjacent.removeIf(candidate -> candidate == null
					|| candidate.isDestroyed() || chained.contains(candidate));
			EnemyShip next = OffensiveCardMechanics.chooseRandomAdjacent(
					adjacent, java.util.concurrent.ThreadLocalRandom.current());
			if (next == null)
				break;

			chained.add(next);
			SoundManager.getInstance().playSfx(chainLinkSounds[i % chainLinkSounds.length]);
			int fromX = current.getPositionX() + current.getWidth() / 2;
			int fromY = current.getPositionY() + current.getHeight() / 2;
			int toX = next.getPositionX() + next.getWidth() / 2;
			int toY = next.getPositionY() + next.getHeight() / 2;
			this.cardLightningArcs.add(new long[] {
					fromX, fromY, toX, toY, System.currentTimeMillis() });
			if (next.takeDamage(1)) {
				this.enemyShipFormation.destroy(next);
				rewardKill(next);
			} else {
				SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
			}
			current = next;
		}
	}

	/** Draws a large arcade missile and its individual target-lock reticle. */
	private void drawRpgMissile(final java.awt.Graphics2D graphics,
			final Bullet missile) {
		java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
		try {
			int cx = missile.getPositionX() + missile.getWidth() / 2;
			int cy = missile.getPositionY() + missile.getHeight() / 2;
			Entity target = missile.getRpgTarget();
			double angle = -Math.PI / 2.0;
			if (target != null && missile.isRpgTargetAlive())
				angle = Math.atan2(target.getPositionY() + target.getHeight() / 2.0 - cy,
						target.getPositionX() + target.getWidth() / 2.0 - cx);
			g.translate(cx, cy);
			g.rotate(angle + Math.PI / 2.0);
			int w = Math.max(10, missile.getWidth() * 2 / 3);
			int h = Math.max(18, missile.getHeight());
			int[] xs = { 0, w / 2, w / 3, w / 3, -w / 3, -w / 3, -w / 2 };
			int[] ys = { -h / 2, -h / 5, h / 4, h / 2, h / 2, h / 4, -h / 5 };
			g.setColor(new Color(255, 145, 35));
			g.fillPolygon(xs, ys, xs.length);
			g.setColor(new Color(255, 235, 130));
			g.fillRect(-2, -h / 4, 4, h / 2);
			g.setColor(new Color(255, 75, 30));
			g.fillPolygon(new int[] { -w / 4, w / 4, 0 },
					new int[] { h / 3, h / 3, h / 2 + 5 }, 3);
		} finally { g.dispose(); }
		Entity target = missile.getRpgTarget();
		if (target != null && missile.isRpgTargetAlive()) {
			int tx = target.getPositionX() + target.getWidth() / 2;
			int ty = target.getPositionY() + target.getHeight() / 2;
			int r = 12;
			g = (java.awt.Graphics2D) graphics.create();
			try {
				g.setColor(new Color(255, 80, 65, 220));
				g.setStroke(new java.awt.BasicStroke(1.5f));
				g.drawOval(tx - r, ty - r, r * 2, r * 2);
				g.drawLine(tx - r - 5, ty, tx - 4, ty);
				g.drawLine(tx + 4, ty, tx + r + 5, ty);
				g.drawLine(tx, ty - r - 5, tx, ty - 4);
				g.drawLine(tx, ty + 4, tx, ty + r + 5);
			} finally { g.dispose(); }
		}
	}

	/** Renders brief, card-specific blast rings and yellow chain segments. */
	private void drawCardCombatEffects() {
		java.awt.Graphics2D g = drawManager.getWorldGraphics();
		java.awt.Color oldColor = g.getColor();
		java.awt.Stroke oldStroke = g.getStroke();
		long now = System.currentTimeMillis();
		java.util.Iterator<long[]> blasts = this.rpgExplosionMarks.iterator();
		while (blasts.hasNext()) {
			long[] blast = blasts.next();
			long age = now - blast[2];
			if (age > 350L) {
				blasts.remove();
				continue;
			}
			int radius = 8 + (int) (age / 7L);
			g.setColor(new Color(255, 135, 30, Math.max(0, 220 - (int) age / 2)));
			g.setStroke(new java.awt.BasicStroke(3f));
			g.drawOval((int) blast[0] - radius, (int) blast[1] - radius, radius * 2, radius * 2);
		}
		java.util.Iterator<long[]> arcs = this.cardLightningArcs.iterator();
		while (arcs.hasNext()) {
			long[] arc = arcs.next();
			long age = now - arc[4];
			if (age > 180L) {
				arcs.remove();
				continue;
			}
			g.setColor(new Color(255, 235, 65, Math.max(0, 255 - (int) age)));
			g.setStroke(new java.awt.BasicStroke(2.5f));
			int midX = (int) ((arc[0] + arc[2]) / 2L)
					+ (int) ((arc[1] + arc[3]) % 11L) - 5;
			int midY = (int) ((arc[1] + arc[3]) / 2L)
					+ (int) ((arc[0] + arc[2]) % 9L) - 4;
			g.drawLine((int) arc[0], (int) arc[1], midX, midY);
			g.drawLine(midX, midY, (int) arc[2], (int) arc[3]);
		}
		g.setColor(oldColor);
		g.setStroke(oldStroke);
	}

	/**
	 * Checks a player bullet against the boss's minions (GOG-75). A kill
	 * gives the same rewards as a normal enemy; a hit that a shield absorbs
	 * only plays the hit sound.
	 *
	 * @param bullet
	 *            Player bullet.
	 * @return True if the bullet hit a minion (and should be removed).
	 */
	private boolean hitBossMinion(final Bullet bullet) {
		for (EnemyShip minion : this.midBoss.getMinions()) {
			if (minion.isDestroyed() || !checkCollision(bullet, minion))
				continue;
			boolean shielded = minion.getShield() > 0;
			if (!minion.takeDamage(1)) {
				SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
				if (!shielded)
					triggerCardChainLightning(minion, bullet);
				return true;
			}
			minion.destroy();
			rewardKill(minion);
			triggerCardChainLightning(minion, bullet);
			return true;
		}
		return false;
	}

	/**
	 * Gives the rewards for an enemy the player killed outside the normal
	 * bullet hit: score, sparkles, points popup, coin and item chances,
	 * achievements (boss minions GOG-75, Mite chain kills GOG-86).
	 *
	 * @param enemy
	 *            Enemy that was just destroyed.
	 */
	private void rewardKill(final EnemyShip enemy) {
		this.score += this.items.scoreFor(enemy.getPointValue());
		this.shipsDestroyed++;
		spawnSparkles(enemy);
		this.screenShake.trigger();
		this.pointsEffect.spawn(
				enemy.getPositionX() + enemy.getWidth() / 2,
				enemy.getPositionY() + enemy.getHeight() / 2,
				enemy.getPointValue());
		queueScoreBoostPopup(enemy, false); // Item System (Team CS)
		maybeDropCoin(enemy);
		this.items.onEnemyDefeated(enemy, false);
		if (!StoryReplay.isActive())
			showUnlockedAchievement(Core.getAchievementManager()
					.recordEnemyDefeated());
	}

	/**
	 * Finds a Stinger bullet that a player bullet touches (GOG-86).
	 *
	 * @param playerBullet
	 *            Player bullet.
	 * @param recyclable
	 *            Bullets already being removed this frame.
	 * @return The Stinger bullet hit, or null.
	 */
	private Bullet findVulnerableBulletHit(final Bullet playerBullet,
	                                       final Set<Bullet> recyclable) {
		for (Bullet other : this.bullets)
			if (other.isVulnerable() && other.getSpeed() > 0
					&& !recyclable.contains(other)
					&& checkCollision(playerBullet, other))
				return other;
		return null;
	}

	/**
	 * A Comet reached the spot it locked onto and exploded (GOG-86). The
	 * player loses a life if the ship's centre is still within
	 * {@link EnemyType#COMET_BLAST_RADIUS}; a shield blocks it.
	 */
	private void handleCometBlasts() {
		if (this.enemyShipFormation == null)
			return;
		for (java.awt.Point blast : this.enemyShipFormation.takeDetonations()) {
			this.screenShake.trigger();
			if (this.levelFinished || this.ship.isDestroyed()
					|| this.lives <= 0)
				continue;
			double dx = this.ship.getPositionX() + this.ship.getWidth() / 2.0
					- blast.x;
			double dy = this.ship.getPositionY() + this.ship.getHeight() / 2.0
					- blast.y;
			if (Math.sqrt(dx * dx + dy * dy) > EnemyType.COMET_BLAST_RADIUS
					|| INVINCIBLE)
				continue;
			if (this.capstones.dashInvincible(System.currentTimeMillis()) // Blink Dash (GOG-91)
					|| this.armor.tryBlockHit(System.currentTimeMillis())) { // Armor skill nodes (GOG-89)
				this.logger.info("Comet blast blocked by Armor.");
				continue;
			}
			if (this.items.tryBlockHit() || shouldBlockEndlessHit()) { // Shield item / Endless defensive cards
				this.logger.info("Comet blast blocked by a shield.");
				continue;
			}
			this.ship.destroy();
			this.lives--;
			activateEndlessBarrierAfterCleanHit();
			this.armor.onLifeLost(this.lives, System.currentTimeMillis()); // GOG-89
			PlayerSounds.playHit(this.lives);
			this.tookDamage = true;
			GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives);
			this.logger.info("Caught in a Comet blast, " + this.lives
					+ " lives remaining.");
		}
	}

	/**
	 * A falling Orbit Fighter crashed into the player (GOG-85): the player
	 * loses a life for each one; a shield blocks it.
	 */
	private void handleFighterDrops() {
		if (this.enemyShipFormation == null || this.levelFinished
				|| this.ship.isDestroyed() || this.lives <= 0)
			return;
		int crashes = this.enemyShipFormation.takeDropHits(this.ship);
		for (int i = 0; i < crashes && this.lives > 0
				&& !this.ship.isDestroyed(); i++) {
			this.screenShake.trigger();
			if (INVINCIBLE)
				continue;
			if (this.capstones.dashInvincible(System.currentTimeMillis()) // Blink Dash (GOG-91)
					|| this.armor.tryBlockHit(System.currentTimeMillis())) { // Armor skill nodes (GOG-89)
				this.logger.info("Orbit Fighter crash blocked by Armor.");
				continue;
			}
			if (this.items.tryBlockHit() || shouldBlockEndlessHit()) { // Shield item / Endless defensive cards
				this.logger.info("Orbit Fighter crash blocked by a shield.");
				continue;
			}
			this.ship.destroy();
			this.lives--;
			activateEndlessBarrierAfterCleanHit();
			this.armor.onLifeLost(this.lives, System.currentTimeMillis()); // GOG-89
			PlayerSounds.playHit(this.lives);
			this.tookDamage = true;
			GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives);
			this.logger.info("Hit by a falling Orbit Fighter, " + this.lives
					+ " lives remaining.");
		}
	}

	/**
	 * Mites that died explode (GOG-86): 3 shrapnel bullets spray downward
	 * and every enemy within {@link EnemyType#MITE_BLAST_RADIUS} takes 1 hit.
	 * Enemies killed that way give normal rewards, and a Mite killed by a
	 * blast explodes too (chain reaction).
	 */
	private void handleMiteBooms() {
		if (this.enemyShipFormation == null)
			return;
		java.util.List<java.awt.Point> booms =
				this.enemyShipFormation.takeMiteBooms();
		while (!booms.isEmpty()) {
			for (java.awt.Point boom : booms) {
				for (int speedX : EnemyType.MITE_SHRAPNEL_SPEED_X) {
					Bullet shrapnel = BulletPool.getBullet(boom.x, boom.y,
							MITE_SHRAPNEL_SPEED);
					shrapnel.setSpeedX(speedX);
					this.bullets.add(shrapnel);
				}
				java.util.List<EnemyShip> hit = new java.util.ArrayList<EnemyShip>();
				for (EnemyShip enemy : this.enemyShipFormation) {
					if (enemy.isDestroyed())
						continue;
					double dx = enemy.getPositionX() + enemy.getWidth() / 2.0
							- boom.x;
					double dy = enemy.getPositionY() + enemy.getHeight() / 2.0
							- boom.y;
					if (Math.sqrt(dx * dx + dy * dy) <= EnemyType.MITE_BLAST_RADIUS)
						hit.add(enemy);
				}
				for (EnemyShip enemy : hit)
					if (!enemy.isDestroyed() && enemy.takeDamage(1)) {
						rewardKill(enemy);
						this.enemyShipFormation.destroy(enemy);
					}
			}
			booms = this.enemyShipFormation.takeMiteBooms();
		}
	}

	/**
	 * A Stinger bullet hit the player (GOG-86): the lives drop to 1 for
	 * {@link EnemyType#VULNERABLE_MILLIS}, then come back. A second Stinger
	 * hit during that time does nothing. It isn't damage, so the shield
	 * item doesn't block it.
	 */
	private void startVulnerable() {
		if (this.vulnerableActive || this.ship.isDestroyed()
				|| this.lives <= 0 || INVINCIBLE)
			return;
		this.vulnerableActive = true;
		this.livesBeforeVulnerable = this.lives;
		this.lives = 1;
		this.vulnerableUntil = System.currentTimeMillis()
				+ EnemyType.VULNERABLE_MILLIS;
		PlayerSounds.playHit(this.lives);
		this.logger.info("Hit by a Stinger bullet: 1 life left for 5 s.");
	}

	/**
	 * @return The player's real lives: while a Stinger holds them at 1, the
	 *         lives held back plus any gained meanwhile; otherwise the
	 *         current lives (GOG-86).
	 */
	private int realLives() {
		if (this.vulnerableActive && this.lives > 0)
			return this.livesBeforeVulnerable + this.lives - 1;
		return this.lives;
	}

	/** Gives the lives back once the 1-life period is over (GOG-86). */
	private void updateVulnerable() {
		if (this.vulnerableActive && !this.paused
				&& System.currentTimeMillis() >= this.vulnerableUntil)
			endVulnerable();
	}

	/**
	 * Ends the 1-life period: the lives held back come back, plus any life
	 * gained meanwhile. Losing the last life during it is a game over, so
	 * nothing comes back then.
	 */
	private void endVulnerable() {
		if (!this.vulnerableActive)
			return;
		this.vulnerableActive = false;
		if (this.lives > 0) {
			this.lives = this.livesBeforeVulnerable + this.lives - 1;
			this.logger.info("Lives back to " + this.lives + ".");
		}
		// vulnerableActive is false now, so realLives() == lives again.
	}

	/**
	 * @return Centers of all enemies that are still alive.
	 *         AUTHORED BY: VFX TEAM (Effection)
	 */
	private java.util.List<java.awt.Point> aliveEnemyCenters() {
		java.util.List<java.awt.Point> centers = new java.util.ArrayList<java.awt.Point>();
		for (EnemyShip e : this.enemyShipFormation)
			if (!e.isDestroyed())
				centers.add(new java.awt.Point(e.getPositionX() + e.getWidth() / 2,
						e.getPositionY() + e.getHeight() / 2));
		return centers;
	}

	/**
	 * Rolls the coin-drop chance for a just-destroyed regular enemy and, if
	 * it succeeds, drops a coin at its position. A coin does not drop on
	 * every kill on purpose: see {@link CoinDropManager} for why.
	 *
	 * @param destroyedEnemy
	 *            Enemy ship that was just destroyed.
	 */
	private void maybeDropCoin(final EnemyShip destroyedEnemy) {
		if (this.coinDropManager.rollForDrop())
			dropCoin(destroyedEnemy, COIN_VALUE);
	}

	/**
	 * Drops a coin worth the given value from the center of a destroyed
	 * enemy. Used directly for the special ship, which always pays out.
	 *
	 * @param destroyedEnemy
	 *            Enemy ship that was just destroyed.
	 * @param value
	 *            Coins awarded when the coin is collected.
	 */
	private void dropCoin(final EnemyShip destroyedEnemy, final int value) {
		if (StoryReplay.isActive()) return; // No spendable coin drops in replay.
		this.coins.add(CoinPool.getCoin(
				destroyedEnemy.getPositionX() + destroyedEnemy.getWidth() / 2,
				destroyedEnemy.getPositionY() + destroyedEnemy.getHeight() / 2,
				value));
	}

	/** GOG-193: the same fixed floor as normal item drops, not the current free-roam row. */
	private int currencyFloorY() {
		return this.height - SHIP_ROW_FROM_BOTTOM + this.ship.getHeight();
	}

	/**
	 * Moves falling coins, collects contact or Magnet pickups and recycles expired coins.
	 */
	private void updateCoins() {
		Set<Coin> recyclable = new HashSet<Coin>();
		boolean magnet = this.items.hasMagnet();
		int floorY = currencyFloorY();
		for (Coin coin : this.coins) {
			coin.update();
			boolean reachedFloor = magnet && coin.getPositionY() + coin.getHeight() >= floorY
					&& coin.getPositionY() <= this.height;
			if (this.lives > 0 && !this.ship.isDestroyed()
					&& (checkCollision(coin, this.ship) || reachedFloor)) {
				CurrencyManager.getInstance().addCoins(coin.getValue());
				this.coinsCollectedThisLevel += coin.getValue();
				this.coinsCollected += coin.getValue();
				recyclable.add(coin);
				this.logger.info("Coin collected, balance: "
						+ CurrencyManager.getInstance().getCoins());
			} else if (coin.getPositionY() > this.height) {
				recyclable.add(coin);
			}
		}
		this.coins.removeAll(recyclable);
		CoinPool.recycle(recyclable);
	}

	/**
	 * Undoes this attempt's coin income when the level is restarted, the
	 * same way score and pending diamonds go back to their starting values,
	 * and returns coins still falling to the pool instead of dropping them.
	 * Never takes more than the current balance, so it can't go negative.
	 */
	private void refundCoinsCollectedThisLevel() {
		CurrencyManager wallet = CurrencyManager.getInstance();
		int refund = Math.min(this.coinsCollectedThisLevel, wallet.getCoins());
		if (refund > 0) {
			// GOG-176: reclaim, not trySpend, so the coins are taken back
			// even if the coin save fails right now.
			wallet.reclaim(refund);
			this.logger.info("Level restarted, took back " + refund
					+ " coins, balance: " + wallet.getCoins());
		}
		// The restarted level's coins no longer count toward the run total.
		this.coinsCollected = Math.max(0,
				this.coinsCollected - this.coinsCollectedThisLevel);
		this.coinsCollectedThisLevel = 0;
		CoinPool.recycle(this.coins);
		this.coins.clear();
	}

	/**
	 * Collects every coin still on screen at once, used when the level is
	 * cleared so drops from the last enemies aren't lost.
	 */
	private void collectRemainingCoins() {
		if (this.coins.isEmpty())
			return;
		int total = 0;
		for (Coin coin : this.coins)
			total += coin.getValue();
		CurrencyManager.getInstance().addCoins(total);
		this.coinsCollectedThisLevel += total;
		this.coinsCollected += total;
		this.logger.info("Level cleared, collected " + total
				+ " remaining coins, balance: "
				+ CurrencyManager.getInstance().getCoins());
		CoinPool.recycle(this.coins);
		this.coins.clear();
	}

	/**
	 * Top-centre indicator: the wave in endless (GOG-139), the stage's
	 * place in the run in a challenge (GOG-156), else the story level.
	 */
	private void drawLevelIndicator() {
		if (EndlessMode.isEnabled())
			drawManager.drawWave(this, this.level);
		else if (DailyChallenge.isRunning()
				&& DailyChallenge.getStageNumber() > 0)
			drawManager.drawChallengeStage(this,
					DailyChallenge.getStageNumber(),
					DailyChallenge.getStageTotal(),
					DailyChallenge.isBossStage());
		else
			drawManager.drawLevel(this, this.level);
	}

	/**
	 * Uses an item slot when its number key is pressed (Team CS). Key 1 is
	 * the first slot; holding a key uses the slot only once.
	 */
	private void useItemSlots() {
		int slots = Math.min(this.itemSlotKeysHeld.length,
				this.items.api().getView().slots.size());
		for (int slot = 0; slot < slots; slot++) {
			boolean down = inputManager.isKeyDown(KeyEvent.VK_1 + slot);
			if (down && !this.itemSlotKeysHeld[slot])
				this.items.useSlot(slot);
			this.itemSlotKeysHeld[slot] = down;
		}
	}

	/**
	 * While a score boost is on, the normal points popup shows the base
	 * points and a second popup with the extra points follows a moment
	 * later, a little lower (Team CS). The score itself already includes
	 * the extra points.
	 *
	 * @param enemy
	 *            Enemy that was just destroyed.
	 * @param bonusShip
	 *            Whether it is the bonus ship (uses its own popup style).
	 */
	private void queueScoreBoostPopup(final EnemyShip enemy,
	                                  final boolean bonusShip) {
		int extra = this.items.scoreBonus(enemy.getPointValue());
		if (extra <= 0)
			return;
		this.scoreBoostPopups.add(new long[] {
				System.currentTimeMillis() + SCORE_BOOST_POPUP_DELAY,
				enemy.getPositionX() + enemy.getWidth() / 2,
				enemy.getPositionY() + enemy.getHeight() / 2
						+ SCORE_BOOST_POPUP_OFFSET_Y, extra,
				bonusShip ? 1 : 0 });
	}

	/** Shows the queued score boost popups whose time has come (Team CS). */
	private void showScoreBoostPopups() {
		long now = System.currentTimeMillis();
		Iterator<long[]> iterator = this.scoreBoostPopups.iterator();
		while (iterator.hasNext()) {
			long[] popup = iterator.next();
			if (popup[0] > now)
				continue;
			if (popup[4] == 1)
				this.pointsEffect.spawnBonus((int) popup[1], (int) popup[2],
						(int) popup[3]);
			else
				this.pointsEffect.spawn((int) popup[1], (int) popup[2],
						(int) popup[3]);
			iterator.remove();
		}
	}

	/**
	 * Takes this frame's item events (Team CS) so they don't pile up. The
	 * item system logs them itself; sound and effects can hook in here.
	 */
	private void handleItemEvents() {
		for (ItemEvent event : this.items.drainEvents()) {
			if (event.type == EventType.ITEM_COLLECTED
					|| event.type == EventType.ITEM_USED)
				ItemSounds.play(event.itemId);
			if (event.type == EventType.ITEM_COLLECTED) // Pickup Rush (GOG-89)
				this.skillShots.onItemCollected(System.currentTimeMillis());
		}
	}

	/**
	 * Displays a popup when an enemy defeat unlocks an achievement.
	 *
	 * @param achievement Newly unlocked achievement, if any.
	 */
	private void showUnlockedAchievement(final Achievement achievement) {
		if (achievement != null)
			this.achievementPopupQueue.add(achievement);
	}

	/** Queues every achievement unlocked by one completed level. */
	private void showUnlockedAchievements(
			final List<Achievement> unlockedAchievements) {
		this.achievementPopupQueue.addAll(unlockedAchievements);
	}

	/** Advances the unlock-popup queue without interrupting gameplay. */
	private void updateAchievementPopup() {
		if (this.unlockedAchievement == null) {
			startNextAchievementPopup();
			return;
		}

		if (System.currentTimeMillis() - this.achievementPopupStartedAt
				>= ACHIEVEMENT_POPUP_INTERVAL) {
			this.unlockedAchievement = null;
			startNextAchievementPopup();
		}
	}

	/** Starts the next queued unlock notification, if there is one. */
	private void startNextAchievementPopup() {
		if (!this.achievementPopupQueue.isEmpty()) {
			this.unlockedAchievement = this.achievementPopupQueue.remove();
			this.achievementPopupStartedAt = System.currentTimeMillis();
		}
	}

	/**
	 * Checks if two entities are colliding.
	 *
	 * @param a
	 *            First entity, the bullet.
	 * @param b
	 *            Second entity, the ship.
	 * @return Result of the collision test.
	 */
	private boolean checkCollision(final Entity a, final Entity b) {
		// Calculate center point of the entities in both axis.
		int centerAX = a.getPositionX() + a.getWidth() / 2;
		int centerAY = a.getPositionY() + a.getHeight() / 2;
		int centerBX = b.getPositionX() + b.getWidth() / 2;
		int centerBY = b.getPositionY() + b.getHeight() / 2;
		// Calculate maximum distance without collision.
		int maxDistanceX = a.getWidth() / 2 + b.getWidth() / 2;
		int maxDistanceY = a.getHeight() / 2 + b.getHeight() / 2;
		// Calculates distance.
		int distanceX = Math.abs(centerAX - centerBX);
		int distanceY = Math.abs(centerAY - centerBY);

		return distanceX < maxDistanceX && distanceY < maxDistanceY;
	}

	/** A replay must never advance on death, quit, or an interrupted screen. */
	public boolean didClearLevel() {
		return !this.isRunning && this.levelFinished && !this.gameOverActive && this.lives > 0;
	}

	/**
	 * Returns a GameState object representing the status of the game.
	 *
	 * @return Current game state.
	 */
	public final GameState getGameState() {
		return new GameState(this.level, this.score, realLives(),
				this.bulletsShot, this.shipsDestroyed, this.pendingDiamonds,
				this.levelsCompletedRun, this.coinsCollected);
	}

	/** A restarted level must not inherit the defeated attempt's animation. */
	private void resetGameOverState() {
		this.gameOverActive = false;
		this.showGameOverText = false;
		this.shrinkingEnemies = null;
		this.gameOverRowCooldown = null;
		this.gameOverRowInterval = 0;
		this.gameOverLastEnemyGone = 0;
		this.gameOverBannerStart = 0;
	}
}
