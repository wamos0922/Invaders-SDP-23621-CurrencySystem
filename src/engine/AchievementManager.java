package engine;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import engine.Achievement.Requirement;

import engine.DrawManager.SpriteType;

/** Manages achievement progress and persistence. */
public class AchievementManager {

	/** Most achievements a single page of the achievements screen shows. */
	public static final int ACHIEVEMENTS_PER_PAGE = 6;

	/** Number of player kills required for First Flight. */
	private static final int THREE_KILLS_TARGET = 3;
	/** Number of lifetime kills required for Bronze Hunter. */
	private static final int BRONZE_HUNTER_KILLS_TARGET = 100;
	/** Number of lifetime kills required for Silver Hunter. */
	private static final int SILVER_HUNTER_KILLS_TARGET = 500;
	/** Number of lifetime kills required for Gold Hunter. */
	private static final int GOLD_HUNTER_KILLS_TARGET = 1000;
	/** Flawless levels required for Bronze Survivor. */
	private static final int BRONZE_SURVIVOR_TARGET = 1;
	/** Flawless levels required for Silver Survivor. */
	private static final int SILVER_SURVIVOR_TARGET = 4;
	/** Flawless levels required for Gold Survivor. */
	private static final int GOLD_SURVIVOR_TARGET = 10;
	/** Accuracy thresholds for the tiered accuracy achievements. */
	private static final int ACCURACY_60_TARGET = 60;
	private static final int ACCURACY_90_TARGET = 90;
	private static final int ACCURACY_100_TARGET = 100;
	/** Levels that must be cleared in the run for accuracy achievements. */
	private static final int ACCURACY_LEVELS_TARGET = 3;
    /** thresholds for the tiered currency achievements. */
    private static final int RUNCOIN_10_TARGET = 10;
    private static final int RUNCOIN_25_TARGET = 25;
    private static final int RUNCOIN_50_TARGET = 50;
	/** The id we use for the weakest ship. */
	public static final String STARTER_SHIP_ID = "starter";
	/** Level that must be cleared to unlock Endless Mode. */
	private static final int ENDLESS_UNLOCK_LEVEL = 10;
	/** Identifier of the Infinity Void achievement. */
	private static final String INFINITY_VOID_ID = "infinity_void";
	/** Keep track of item used by player*/
	private static final int[] ITEM_USES_TARGETS = {100, 250, 500};

	public static final String LEVEL10_ALL_SHIPS_ID = "level10_all_ships";
	/** Empty until the ship team supplies the complete required roster. */
	private Set<String> requiredLevel10Ships = Collections.emptySet();
	private boolean level10RosterConfigured;
	private Achievement level10AllShips;

	/** Persistent player profile. */
	private PlayerProfile playerProfile;
	/** Normal achievements, shown on page 1 of the achievements screen. */
	private List<Achievement> normalAchievements;
	/** Tier achievements, shown on page 2 of the achievements screen. */
	private List<Achievement> tierAchievements;
	/** Story and boss achievements, shown on page 3 (GOG-148). */
	private List<Achievement> storyAchievements;
	/** Endless achievements, shown on page 4 (GOG-143). */
	private List<Achievement> endlessAchievements;

	/** Waves for Bronze, Silver and Gold Voyager. */
	static final int[] VOYAGER_WAVES = {10, 25, 50};
	/** Achievement ids of Bronze, Silver and Gold Voyager. */
	static final String[] VOYAGER_IDS =
			{"endless_wave10", "endless_wave25", "endless_wave50"};
	/** Achievement id of Deep Space Slayer. */
	public static final String ENDLESS_BOSS_ID = "endless_boss";
	/** Achievement id of Boss Rush. */
	public static final String BOSS_RUSH_ID = "endless_boss_rush";
	/** Endless bosses in one run for Boss Rush. */
	static final int BOSS_RUSH_TARGET = 5;
	/** Achievement id of Clean Sweep. */
	public static final String CLEAN_SWEEP_ID = "endless_clean_sweep";
	/** Achievement id of Sector Explorer. */
	public static final String SECTOR_EXPLORER_ID = "endless_sectors";
	/** Last wave of the fourth sector: clearing it flies into the fifth. */
	static final int SECTOR_EXPLORER_WAVE = 40;
	/** Achievement id of Last Stand. */
	public static final String LAST_STAND_ID = "endless_last_stand";
	/** Achievement id of Endless Veteran. */
	public static final String VETERAN_ID = "endless_veteran";
	/** Endless runs for Endless Veteran. */
	static final int VETERAN_RUNS = 10;
	/** Achievement id of Marathon. */
	public static final String MARATHON_ID = "endless_marathon";
	/** Play time in one run for Marathon, in milliseconds (15 minutes). */
	public static final long MARATHON_MILLIS = 15 * 60 * 1000L;
	/** Endless bosses beaten in the current run. */
	private int runBossesBeaten;
	/** Play time of the current run, pauses excluded, in milliseconds. */
	private long runPlayMillis;
	/** Achievements unlocked when the last endless run ended, for the summary screen. */
	private final List<Achievement> runEndedUnlocks = new ArrayList<Achievement>();
	/** Counts finished endless runs for whichever profile is loaded. */
	private static final EndlessMode.RunEndedListener RUN_ENDED =
			summary -> Core.getAchievementManager().recordEndlessRunEnded();

	/** Levels in one story act. */
	private static final int LEVELS_PER_ACT = 10;
	/** Story levels for Halfway There. */
	private static final int HALFWAY_LEVELS_TARGET = 20;
	/** Story boss levels, in order: 10, 20, 30, 40. */
	private static final String[] STORY_BOSS_IDS =
			{"ai_warship", "tempest_queen", "ring_dreadnought", "ai_commander"};
	/** Longest boss fight, in milliseconds, that still counts as Speed Kill. */
	public static final long SPEED_KILL_MILLIS = 60000;
	/** Achievement id of Flight School. */
	public static final String FLIGHT_SCHOOL_ID = "flight_school";
	/** Achievement id of Halfway There. */
	public static final String HALFWAY_ID = "story_halfway";
	/** Achievement id of Boss Hunter. */
	public static final String BOSS_HUNTER_ID = "boss_hunter";
	/** Achievement id of Untouchable. */
	public static final String UNTOUCHABLE_ID = "boss_untouchable";
	/** Achievement id of Speed Kill. */
	public static final String SPEED_KILL_ID = "boss_speed_kill";

	/** Creates the manager and loads the saved player profile. */
	public AchievementManager() {
		try {
			this.playerProfile = Core.getFileManager().loadPlayerProfile();
		} catch (IOException | NumberFormatException e) {
			Core.getLogger().warning("Couldn't load player profile.");
			this.playerProfile = new PlayerProfile();
		}

		this.normalAchievements = new ArrayList<Achievement>();
		this.tierAchievements = new ArrayList<Achievement>();
		this.storyAchievements = new ArrayList<Achievement>();
		this.endlessAchievements = new ArrayList<Achievement>();

		// Page 1: normal achievements. Add new ones below.
		addFirstKillAchievement();
		addStarterShipWinAchievement();
		addInfinityVoidAchievement();
		addFirstBossKill();
		addFleetMasterAchievement();
		addTrueEndingAchievement();

		// Page 2: tier achievements. The tier team adds theirs below,
		// using addTierAchievement(...).
		addBronzeHunterAchievement();
		addSilverHunterAchievement();
		addGoldHunterAchievement();
		addBronzeSurvivorAchievement();
		addSilverSurvivorAchievement();
		addGoldSurvivorAchievement();
		addAccuracyAchievements();
        addRunCoinAchievements();
		addItemUseAchievements();

		// Page 3: story and boss achievements (GOG-148).
		addStoryAchievements();
		addBossAchievements();

		// Page 4: endless achievements (GOG-143).
		addEndlessAchievements();
		EndlessMode.addRunEndedListener(RUN_ENDED);

		// GOG-178: pay rewards a failed save left owed last time.
		if (payRewardsOwed())
			saveProfile();
	}

	/** Adds the 10 endless achievements. */
	private void addEndlessAchievements() {
		String[] tiers = {"Bronze", "Silver", "Gold"};
		Color[] colors = {new Color(205, 127, 50), new Color(192, 192, 192),
				new Color(255, 215, 0)};
		for (int i = 0; i < VOYAGER_IDS.length; i++)
			addEndlessAchievement(VOYAGER_IDS[i], tiers[i] + " Voyager",
					"Clear endless wave " + VOYAGER_WAVES[i] + ".",
					VOYAGER_WAVES[i], SpriteType.InfinityVoid, colors[i]);
		addEndlessAchievement(ENDLESS_BOSS_ID, "Deep Space Slayer",
				"Beat an endless boss.", 0, SpriteType.BossKill,
				Color.ORANGE);
		addEndlessAchievement(BOSS_RUSH_ID, "Boss Rush",
				"Beat " + BOSS_RUSH_TARGET + " endless bosses in one run.",
				BOSS_RUSH_TARGET, SpriteType.BossKill, new Color(255, 90, 60));
		addEndlessAchievement(CLEAN_SWEEP_ID, "Clean Sweep",
				"Clear an endless wave without a hit.", 0, SpriteType.Trophy,
				new Color(120, 255, 200));
		addEndlessAchievement(SECTOR_EXPLORER_ID, "Sector Explorer",
				"Fly into all 5 sectors (wave 41).", SECTOR_EXPLORER_WAVE,
				SpriteType.InfinityVoid, new Color(160, 32, 240));
		addEndlessAchievement(LAST_STAND_ID, "Last Stand",
				"Clear a wave with only 1 life left.", 0, SpriteType.Trophy,
				new Color(230, 60, 60));
		addEndlessAchievement(VETERAN_ID, "Endless Veteran",
				"Play " + VETERAN_RUNS + " endless runs.", VETERAN_RUNS,
				SpriteType.Trophy, new Color(90, 170, 255));
		addEndlessAchievement(MARATHON_ID, "Marathon",
				"Survive 15 minutes in one run.", 0, SpriteType.Trophy,
				new Color(255, 215, 0));
	}

	/** Adds one achievement to page 4. */
	private void addEndlessAchievement(final String id, final String name,
			final String description, final int target,
			final SpriteType icon, final Color color) {
		this.endlessAchievements.add(new Achievement(id, name, description,
				target, icon, this.playerProfile.isAchievementUnlocked(id),
				Requirement.ENDLESS, color));
	}

	/** Starts counting a new endless run (bosses and play time) (GOG-143). */
	public final void recordEndlessRunStarted() {
		this.runBossesBeaten = 0;
		this.runPlayMillis = 0;
	}

	/**
	 * Records a cleared endless wave and unlocks the endless achievements
	 * it completes (GOG-143).
	 *
	 * @param wave       Wave just cleared.
	 * @param tookDamage Whether the player was hit during the wave.
	 * @param livesLeft  Lives left after the wave.
	 * @param bossWave   Whether the wave was a boss wave.
	 * @param waveMillis Play time of the wave, pauses excluded.
	 * @return Every achievement unlocked by this wave (may be empty).
	 */
	public final List<Achievement> recordEndlessWaveCleared(final int wave,
			final boolean tookDamage, final int livesLeft,
			final boolean bossWave, final long waveMillis) {
		List<Achievement> unlocked = new ArrayList<Achievement>();
		this.runPlayMillis += Math.max(0, waveMillis);
		for (int i = 0; i < VOYAGER_IDS.length; i++)
			if (wave >= VOYAGER_WAVES[i])
				addIfUnlocked(unlocked, VOYAGER_IDS[i]);
		if (wave >= SECTOR_EXPLORER_WAVE)
			addIfUnlocked(unlocked, SECTOR_EXPLORER_ID);
		if (bossWave) {
			this.runBossesBeaten++;
			addIfUnlocked(unlocked, ENDLESS_BOSS_ID);
			if (this.runBossesBeaten >= BOSS_RUSH_TARGET)
				addIfUnlocked(unlocked, BOSS_RUSH_ID);
		}
		if (!tookDamage)
			addIfUnlocked(unlocked, CLEAN_SWEEP_ID);
		if (livesLeft == 1)
			addIfUnlocked(unlocked, LAST_STAND_ID);
		if (this.runPlayMillis >= MARATHON_MILLIS)
			addIfUnlocked(unlocked, MARATHON_ID);
		if (!unlocked.isEmpty())
			saveProfile();
		return unlocked;
	}

	/**
	 * Records the end of an endless run, for Endless Veteran (GOG-143).
	 * Called through {@link EndlessMode#fireRunEnded}. What it unlocks is
	 * kept for the run summary screen, which shows it (no game screen is
	 * open any more for a popup).
	 *
	 * @return Endless Veteran if it was just unlocked, otherwise null.
	 */
	public final Achievement recordEndlessRunEnded() {
		this.playerProfile.recordEndlessRunPlayed();
		List<Achievement> unlocked = new ArrayList<Achievement>();
		if (this.playerProfile.getEndlessRunsPlayed() >= VETERAN_RUNS)
			addIfUnlocked(unlocked, VETERAN_ID);
		saveProfile();
		this.runEndedUnlocks.addAll(unlocked);
		return unlocked.isEmpty() ? null : unlocked.get(0);
	}

	/**
	 * Hands over (and forgets) what the last endless run unlocked when it
	 * ended, so the run summary screen can show it once.
	 *
	 * @return Achievements unlocked at the end of the run (may be empty).
	 */
	public final List<Achievement> takeRunEndedUnlocks() {
		List<Achievement> result = new ArrayList<Achievement>(this.runEndedUnlocks);
		this.runEndedUnlocks.clear();
		return result;
	}

	/**
	 * @return Highest endless wave cleared so far, from the best-wave
	 *         record (GOG-142), which stores the wave reached.
	 */
	private static int bestEndlessWaveCleared() {
		return Math.max(0, EndlessBestWave.get() - 1);
	}

	/** @return Endless bosses beaten in the current run. */
	public final int getRunBossesBeaten() {
		return this.runBossesBeaten;
	}

	/** Adds Flight School, one achievement per act, and Halfway There. */
	private void addStoryAchievements() {
		addStoryAchievement(FLIGHT_SCHOOL_ID, "Flight School",
				"Finish the tutorial, no skipping.", 0,
				Requirement.ENEMY_KILLS, SpriteType.FirstFlight,
				new Color(120, 200, 255));
		addStoryAchievement(actId(1), "Earthbound No More",
				"Clear Act 1 (levels 1-10).", LEVELS_PER_ACT,
				Requirement.STORY_LEVELS, SpriteType.Trophy,
				new Color(90, 170, 255));
		addStoryAchievement(actId(2), "Eye of the Storm",
				"Clear Act 2 (levels 11-20).", LEVELS_PER_ACT,
				Requirement.STORY_LEVELS, SpriteType.Trophy,
				new Color(170, 120, 255));
		addStoryAchievement(actId(3), "Planet Two Liberated",
				"Clear Act 3 (levels 21-30).", LEVELS_PER_ACT,
				Requirement.STORY_LEVELS, SpriteType.Trophy,
				new Color(230, 110, 120));
		addStoryAchievement(HALFWAY_ID, "Halfway There",
				"Clear " + HALFWAY_LEVELS_TARGET + " story levels.",
				HALFWAY_LEVELS_TARGET, Requirement.STORY_LEVELS,
				SpriteType.Trophy, new Color(255, 215, 0));
	}

	/** Adds one achievement per story boss, Boss Hunter, Untouchable and Speed Kill. */
	private void addBossAchievements() {
		String[] names = {"Warship Down", "Calm After the Storm",
				"Ring Breaker", "Commander Fallen"};
		String[] bosses = {"the AI Warship", "the Tempest Queen",
				"the Ring Dreadnought", "the AI Commander"};
		for (int i = 0; i < STORY_BOSS_IDS.length; i++)
			addStoryAchievement(bossId(STORY_BOSS_IDS[i]), names[i],
					"Defeat " + bosses[i] + ".", 0, Requirement.STORY_BOSSES,
					SpriteType.BossKill, Color.ORANGE);
		addStoryAchievement(BOSS_HUNTER_ID, "Boss Hunter",
				"Defeat all " + STORY_BOSS_IDS.length + " story bosses.",
				STORY_BOSS_IDS.length, Requirement.STORY_BOSSES,
				SpriteType.BossKill, new Color(255, 215, 0));
		addStoryAchievement(UNTOUCHABLE_ID, "Untouchable",
				"Beat a story boss without a hit.", 0,
				Requirement.STORY_BOSSES, SpriteType.BossKill,
				new Color(120, 255, 200));
		addStoryAchievement(SPEED_KILL_ID, "Speed Kill",
				"Beat a story boss in " + SPEED_KILL_MILLIS / 1000
						+ " seconds.", 0, Requirement.STORY_BOSSES,
				SpriteType.BossKill, new Color(255, 90, 60));
	}

	/** Adds one achievement to page 3. */
	private void addStoryAchievement(final String id, final String name,
			final String description, final int target,
			final Requirement requirement, final SpriteType icon,
			final Color color) {
		this.storyAchievements.add(new Achievement(id, name, description,
				target, icon, this.playerProfile.isAchievementUnlocked(id),
				requirement, color));
	}

	/** @return Achievement id for clearing one act (1-3). */
	static String actId(final int act) {
		return "story_act" + act;
	}

	/** @return Achievement id for defeating one story boss. */
	static String bossId(final String boss) {
		return "boss_" + boss;
	}

	/**
	 * @return Story boss id for a boss level (10, 20, 30, 40), or null for
	 *         any other level.
	 */
	static String storyBossForLevel(final int level) {
		if (level < LEVELS_PER_ACT || level % LEVELS_PER_ACT != 0
				|| level / LEVELS_PER_ACT > STORY_BOSS_IDS.length)
			return null;
		return STORY_BOSS_IDS[level / LEVELS_PER_ACT - 1];
	}

	/** @return How many levels of one act (1-4) are cleared. */
	public final int getActLevelsCleared(final int act) {
		int count = 0;
		for (int level : this.playerProfile.getStoryLevelsCleared())
			if (level > (act - 1) * LEVELS_PER_ACT && level <= act * LEVELS_PER_ACT)
				count++;
		return count;
	}

	/**
	 * Records that the tutorial was finished (not skipped) (GOG-148).
	 *
	 * @return Flight School if it was just unlocked, otherwise null.
	 */
	public final Achievement recordTutorialCompleted() {
		return unlockById(FLIGHT_SCHOOL_ID);
	}

	/**
	 * Records a cleared story level and unlocks the story and boss
	 * achievements it completes (GOG-148). Call only for real story
	 * attempts, not endless or challenges.
	 *
	 * @param level         Story level just cleared, 1 to 40.
	 * @param tookDamage    Whether the player was hit during the level.
	 * @param bossFightMillis How long the boss fight took, or a negative
	 *                      value when the level has no boss.
	 * @return Every achievement unlocked by this level (may be empty).
	 */
	public final List<Achievement> recordStoryLevelCleared(final int level,
			final boolean tookDamage, final long bossFightMillis) {
		List<Achievement> unlocked = new ArrayList<Achievement>();
		boolean changed = this.playerProfile.recordStoryLevelCleared(level);
		for (int act = 1; act <= 3; act++)
			if (getActLevelsCleared(act) >= LEVELS_PER_ACT)
				addIfUnlocked(unlocked, actId(act));
		if (this.playerProfile.getStoryLevelsCleared().size()
				>= HALFWAY_LEVELS_TARGET)
			addIfUnlocked(unlocked, HALFWAY_ID);

		String boss = storyBossForLevel(level);
		if (boss != null) {
			changed |= this.playerProfile.recordStoryBossDefeated(boss);
			addIfUnlocked(unlocked, bossId(boss));
			if (this.playerProfile.getStoryBossesDefeated().size()
					>= STORY_BOSS_IDS.length)
				addIfUnlocked(unlocked, BOSS_HUNTER_ID);
			if (!tookDamage)
				addIfUnlocked(unlocked, UNTOUCHABLE_ID);
			if (bossFightMillis >= 0 && bossFightMillis <= SPEED_KILL_MILLIS)
				addIfUnlocked(unlocked, SPEED_KILL_ID);
		}
		if (changed || !unlocked.isEmpty())
			saveProfile();
		return unlocked;
	}

	/** Unlocks one achievement without saving, and lists it if it was locked. */
	private void addIfUnlocked(final List<Achievement> unlocked,
			final String id) {
		for (Achievement achievement : getAchievements())
			if (achievement.getId().equals(id) && !achievement.isUnlocked()) {
				unlock(achievement);
				unlocked.add(achievement);
			}
	}

	/** Adds the First Flight achievement. */
	private void addFirstKillAchievement() {
		addNormalAchievement(new Achievement("first_kill", "First Flight",
				"Welcome to Invaders.", THREE_KILLS_TARGET,
				SpriteType.FirstFlight, this.playerProfile
				.isAchievementUnlocked("first_kill")));
	}

	/** Adds the Humble Beginnings achievement. */
	private void addStarterShipWinAchievement() {
		addNormalAchievement(new Achievement("starter_ship_win",
				"Humble Beginnings", "Beat the game with the starter ship.", 0,
				SpriteType.Weakestship, this.playerProfile
				.isAchievementUnlocked("starter_ship_win"), Color.RED));
	}

	/**
	 * Adds the Infinity Void achievement. It has no kill requirement (0);
	 * recordLevelCompleted() unlocks it.
	 */
	private void addInfinityVoidAchievement() {
		addNormalAchievement(new Achievement(INFINITY_VOID_ID,
				"Infinity Void", "Clear level " + ENDLESS_UNLOCK_LEVEL
						+ " to unlock Endless Mode.", 0,
				SpriteType.InfinityVoid, this.playerProfile
						.isAchievementUnlocked(INFINITY_VOID_ID),
				new Color(160, 32, 240)));
	}
    /**
     * Adds the Buggin' the Boss achievement.
     */
    private void addFirstBossKill() {
        addNormalAchievement(new Achievement(
                "first_boss_kill",
                "Buggin' the Boss",
                "Defeat a boss for the first time.",
                0, SpriteType.BossKill,
                this.playerProfile.isAchievementUnlocked("first_boss_kill"),
                Color.ORANGE));
    }

	/** Adds the Fleet Master achievement.It has no kill requirement(0)
	 * */
	private void addFleetMasterAchievement(){
		this.level10AllShips = new Achievement(LEVEL10_ALL_SHIPS_ID,
				"Fleet Master", "Beat the game with every ship.", 0,
				SpriteType.FleetMaster,
				this.playerProfile.isAchievementUnlocked(LEVEL10_ALL_SHIPS_ID),
				Requirement.LEVEL10_ALL_SHIPS);
		addNormalAchievement(this.level10AllShips);
	}


	/**
	 * GOG-24: True Ending achievement.
	 *
	 * Awarded after the player completes Story Mode
	 * and finishes the final ending cutscene.
	 */
	private void addTrueEndingAchievement() {
		addNormalAchievement(new Achievement(
				"true_ending",
				"True Ending",
				"Complete all 40 Story Mode levels and witness the true ending.",
				0,
				SpriteType.Trophy,
				this.playerProfile.isAchievementUnlocked("true_ending"),
				Color.GREEN
		));
	}

	/**
	 * Unlocks and saves the True Ending achievement.
	 * Called by StoryMode after Panel 33.
	 */
	public final Achievement recordTrueEndingCompleted() {
		return unlockById("true_ending");
	}


	/** Adds the Bronze Hunter lifetime-kill tier achievement. */
	private void addBronzeHunterAchievement() {
		addTierAchievement(new Achievement("bronze_hunter", "Bronze Hunter",
				"Defeat " + BRONZE_HUNTER_KILLS_TARGET + " enemies.",
				BRONZE_HUNTER_KILLS_TARGET, SpriteType.Hunter,
				this.playerProfile.isAchievementUnlocked("bronze_hunter"),
				new Color(205, 127, 50)));
	}

	/** Adds the Silver Hunter lifetime-kill tier achievement. */
	private void addSilverHunterAchievement() {
		addTierAchievement(new Achievement("silver_hunter", "Silver Hunter",
				"Defeat " + SILVER_HUNTER_KILLS_TARGET + " enemies.",
				SILVER_HUNTER_KILLS_TARGET, SpriteType.Hunter,
				this.playerProfile.isAchievementUnlocked("silver_hunter"),
				new Color(192, 192, 192)));
	}

	/** Adds the Gold Hunter lifetime-kill tier achievement. */
	private void addGoldHunterAchievement() {
		addTierAchievement(new Achievement("gold_hunter", "Gold Hunter",
				"Defeat " + GOLD_HUNTER_KILLS_TARGET + " enemies.",
				GOLD_HUNTER_KILLS_TARGET, SpriteType.Hunter,
				this.playerProfile.isAchievementUnlocked("gold_hunter"),
				new Color(255, 215, 0)));
	}

	/** Adds the Bronze survival tier for the first flawless level. */
	private void addBronzeSurvivorAchievement() {
		addTierAchievement(new Achievement("bronze_survivor",
				"Bronze Survivor", "Clear 1 level without taking damage.",
				BRONZE_SURVIVOR_TARGET,
				SpriteType.Trophy,
				this.playerProfile.isAchievementUnlocked("bronze_survivor"),
				Requirement.FLAWLESS_LEVELS, new Color(205, 127, 50)));
	}

	/** Adds the Silver survival tier for four flawless levels. */
	private void addSilverSurvivorAchievement() {
		addTierAchievement(new Achievement("silver_survivor",
				"Silver Survivor", "Clear 4 levels without taking damage.",
				SILVER_SURVIVOR_TARGET,
				SpriteType.Trophy,
				this.playerProfile.isAchievementUnlocked("silver_survivor"),
				Requirement.FLAWLESS_LEVELS, new Color(192, 192, 192)));
	}

	/** Adds the Gold survival tier for ten flawless levels. */
	private void addGoldSurvivorAchievement() {
		addTierAchievement(new Achievement("gold_survivor", "Gold Survivor",
				"Clear 10 levels without taking damage.", GOLD_SURVIVOR_TARGET,
				SpriteType.Trophy,
				this.playerProfile.isAchievementUnlocked("gold_survivor"),
				Requirement.FLAWLESS_LEVELS, new Color(255, 215, 0)));
	}

	/** Adds the 60%, 90%, and 100% accuracy achievements. */
	private void addAccuracyAchievements() {
		addAccuracyAchievement("accuracy_60", "Bronze Sharpshooter",
				ACCURACY_60_TARGET, Color.GREEN);
		addAccuracyAchievement("accuracy_90", "Silver Sharpshooter",
				ACCURACY_90_TARGET, Color.YELLOW);
		addAccuracyAchievement("accuracy_100", "Gold Sharpshooter",
				ACCURACY_100_TARGET, Color.RED);
	}

    /** Adds the 10, 25, and 50 coins per run achievements. */
    private void addRunCoinAchievements() {
        addRunCoinAchievement("runcoin_10", "Bronze Looter",
                RUNCOIN_10_TARGET, new Color(205, 127, 50));
        addRunCoinAchievement("runcoin_25", "Silver Looter",
                RUNCOIN_25_TARGET, new Color(192, 192, 192));
        addRunCoinAchievement("runcoin_50", "Gold Looter",
                RUNCOIN_50_TARGET, new Color(255, 215, 0));
    }

	/** Adds one accuracy achievement to the tier page. */
	private void addAccuracyAchievement(final String id, final String name,
			final int target, final Color color) {
		addTierAchievement(new Achievement(id, name,
				"Finish with " + target + "% accuracy on "
						+ ACCURACY_LEVELS_TARGET + " levels.", target,
				SpriteType.Accuracytarget,
				this.playerProfile.isAchievementUnlocked(id),
				Requirement.ACCURACY, color));
	}

    /** Adds one coins in one run achievement to the tier page. */
    private void addRunCoinAchievement(final String id, final String name,
                                       final int target, final Color color) {
        addTierAchievement(new Achievement(id, name,
                "Obtain " + target + " coins in one run. ", target,
                SpriteType.Looter,
                this.playerProfile.isAchievementUnlocked(id),
                Requirement.RUNCOINS, color));
    }

	/** Adds the three item-use tier achievements. */
	private void addItemUseAchievements() {
		addTierAchievement(new Achievement(
				"item_use_bronze",
				"Bronze Item User",
				"Successfully use 100 items.",
				ITEM_USES_TARGETS[0],
				SpriteType.ItemCol,
				this.playerProfile.isAchievementUnlocked("item_use_bronze"),
				Requirement.ITEM_USES,
				new Color(205, 127, 50)));

		addTierAchievement(new Achievement(
				"item_use_silver",
				"Silver Item User",
				"Successfully use 250 items.",
				ITEM_USES_TARGETS[1],
				SpriteType.ItemCol,
				this.playerProfile.isAchievementUnlocked("item_use_silver"),
				Requirement.ITEM_USES,
				new Color(192, 192, 192)));

		addTierAchievement(new Achievement(
				"item_use_gold",
				"Gold Item User",
				"Successfully use 500 items.",
				ITEM_USES_TARGETS[2],
				SpriteType.ItemCol,
				this.playerProfile.isAchievementUnlocked("item_use_gold"),
				Requirement.ITEM_USES,
				new Color(255, 215, 0)));
	}



	/**
	 * Adds an achievement to page 1 (normal achievements).
	 *
	 * @param achievement Achievement to add.
	 */
	private void addNormalAchievement(final Achievement achievement) {
		addToPage(this.normalAchievements, achievement, "normal");
	}

	/**
	 * Adds an achievement to page 2 (tier achievements).
	 *
	 * @param achievement Achievement to add.
	 */
	@SuppressWarnings("unused")
	private void addTierAchievement(final Achievement achievement) {
		addToPage(this.tierAchievements, achievement, "tier");
	}

	/**
	 * Adds an achievement to a page, refusing it when the page is full.
	 *
	 * @param page        Page list to add to.
	 * @param achievement Achievement to add.
	 * @param pageName    Page name, used in the log message.
	 */
	private void addToPage(final List<Achievement> page,
						   final Achievement achievement, final String pageName) {
		page.add(achievement);
	}

	/**
	 * Records one confirmed enemy defeat and saves the resulting progress.
	 *
	 * @return Newly unlocked achievement, or null when nothing unlocks.
	 */
	public final Achievement recordEnemyDefeated() {
		this.playerProfile.recordEnemyDefeated();
		Achievement unlockedAchievement = null;

		for (Achievement achievement : getAchievements())
			if (achievement.getRequirement() == Requirement.ENEMY_KILLS
					&& !achievement.isUnlocked()
					&& achievement.getRequiredEnemyKills() > 0
					&& this.playerProfile.getTotalEnemiesKilled()
					>= achievement.getRequiredEnemyKills()) {
				unlock(achievement);
				unlockedAchievement = achievement;
			}

		saveProfile();
		return unlockedAchievement;
	}


	/** Records one successfully used item and checks item-use tiers. */

	/** Records one successfully used item and checks item-use tiers. */
	public final Achievement recordItemUsed() {
		this.playerProfile.recordItemUsed();
		Achievement unlockedAchievement = null;

		for (Achievement achievement : this.tierAchievements) {
			if (!achievement.getId().startsWith("item_use_")
					|| achievement.isUnlocked()
					|| this.playerProfile.getTotalItemsUsed()
					< achievement.getRequiredEnemyKills()) {
				continue;
			}

			unlock(achievement);
			unlockedAchievement = achievement;
		}

		saveProfile();
		return unlockedAchievement;
	}



	/**
	 * Records final run accuracy and unlocks every achieved accuracy tier.
	 *
	 * @param bulletsShot Number of shots fired in the run.
	 * @param shipsDestroyed Number of enemy ships destroyed in the run.
	 * @param levelsCompleted Number of levels cleared alive in the run.
	 * @return The highest newly unlocked accuracy achievement, or null.
	 */
	public final Achievement recordAccuracy(final int bulletsShot,
			final int shipsDestroyed, final int levelsCompleted) {
		if (bulletsShot <= 0 || shipsDestroyed < 0
				|| levelsCompleted < ACCURACY_LEVELS_TARGET)
			return null;

		float accuracy = 100.0f * shipsDestroyed / bulletsShot;
		Achievement highestUnlocked = null;
		for (Achievement achievement : this.tierAchievements) {
			if (achievement.getRequirement() != Requirement.ACCURACY
					|| achievement.isUnlocked()
					|| accuracy < achievement.getRequiredEnemyKills())
				continue;
			unlock(achievement);
			highestUnlocked = achievement;
		}
		if (highestUnlocked != null)
			saveProfile();
		return highestUnlocked;
	}

    /**
     * Records coins obtained in this run and unlocks every achieved accuracy tier.
     *
     * @param coinsCollected Number of coins collected in the run.
     * @return The highest newly unlocked accuracy achievement, or null.
     */
    public final Achievement recordRunCoins(final int coinsCollected) {
        Achievement highestUnlocked = null;
        for (Achievement achievement : this.tierAchievements) {
            if (achievement.getRequirement() != Requirement.RUNCOINS
                    || achievement.isUnlocked()
                    || coinsCollected < achievement.getRequiredEnemyKills())
                continue;
            unlock(achievement);
            highestUnlocked = achievement;
        }
        if (highestUnlocked != null)
            saveProfile();
        return highestUnlocked;
    }

	/**
	 * Records one level clear for the survival achievement tiers.
	 *
	 * @param tookDamage Whether the player was hit during the level.
	 * @return Newly unlocked survival achievements, in tier order.
	 */
	public final List<Achievement> recordFlawlessLevelCompleted(
			final boolean tookDamage) {
		List<Achievement> unlockedAchievements = new ArrayList<Achievement>();
		if (tookDamage)
			return unlockedAchievements;
		this.playerProfile.recordFlawlessLevelCleared();
		addUnlockedSurvivalAchievement(unlockedAchievements, "bronze_survivor",
				this.playerProfile.getFlawlessLevelsCleared()
						>= BRONZE_SURVIVOR_TARGET);
		addUnlockedSurvivalAchievement(unlockedAchievements, "silver_survivor",
				this.playerProfile.getFlawlessLevelsCleared()
						>= SILVER_SURVIVOR_TARGET);
		addUnlockedSurvivalAchievement(unlockedAchievements, "gold_survivor",
				this.playerProfile.getFlawlessLevelsCleared()
						>= GOLD_SURVIVOR_TARGET);
		saveProfile();
		return unlockedAchievements;
	}

	/** Adds a newly unlocked survival achievement to the result popup queue. */
	private void addUnlockedSurvivalAchievement(
			final List<Achievement> unlockedAchievements, final String id,
			final boolean conditionMet) {
		if (!conditionMet)
			return;
		Achievement achievement = unlockById(id);
		if (achievement != null)
			unlockedAchievements.add(achievement);
	}

	/**
	 * Configures the complete roster once per manager, including locked ships.
	 * Call during startup when the ship model catalogue is available.
	 * IDs must be stable save keys, not translated display names or sprites.
	 */
	public final void configureLevel10Ships(final Set<String> shipIds) {
		if (shipIds == null || shipIds.isEmpty())
			throw new IllegalArgumentException("Required ship roster is empty.");
		for (String id : shipIds)
			if (id == null || !id.matches("[A-Za-z0-9_.-]+"))
				throw new IllegalArgumentException("Invalid stable ship ID: " + id);
		if (this.level10RosterConfigured
				&& !this.requiredLevel10Ships.equals(shipIds))
			throw new IllegalStateException("Ship roster already configured.");
		this.requiredLevel10Ships = new HashSet<String>(shipIds);
		this.level10RosterConfigured = true;
	}

	/**
	 * Records a level result. Only a confirmed level 10 victory qualifies.
	 * Call once at level completion, using the model used in that level.
	 * @return Newly unlocked achievement, or null.
	 */
	public final Achievement recordLevelCompleted(final int level,
			final String shipId, final boolean victory) {
		if (!victory || level != Core.getNumLevels()
				|| !this.level10RosterConfigured
				|| !this.requiredLevel10Ships.contains(shipId))
			return null;
		boolean changed = this.playerProfile.recordLevel10Completed(shipId);
		Achievement newlyUnlocked = null;
		if (!this.level10AllShips.isUnlocked()
				&& this.playerProfile.getLevel10CompletedShips()
						.containsAll(this.requiredLevel10Ships)) {
			unlock(this.level10AllShips);
			newlyUnlocked = this.level10AllShips;
			changed = true;
		}
		if (changed)
			saveProfile();
		return newlyUnlocked;
	}

	/** @return Distinct required ships that have cleared level 10. */
	public final int getLevel10CompletedShipCount() {
		Set<String> completed = this.playerProfile.getLevel10CompletedShips();
		completed.retainAll(this.requiredLevel10Ships);
		return completed.size();
	}



	/** @return Requirement text suitable for the achievement screen. */
	public final String getRequirementText(final Achievement achievement) {
		if (this.storyAchievements.contains(achievement)
				|| this.endlessAchievements.contains(achievement))
			return achievement.getDescription();
		if (achievement.getId().startsWith("item_use_"))
			return achievement.getDescription();
		if (achievement.getRequirement() == Requirement.ACCURACY)
			return achievement.getDescription();
		if (achievement.getRequirement() == Requirement.LEVEL10_ALL_SHIPS
				|| achievement.getRequirement() == Requirement.FLAWLESS_LEVELS
                || achievement.getRequirement() == Requirement.RUNCOINS
                || achievement.getRequiredEnemyKills() <= 0)
			return achievement.getDescription();
		return "Unlock: defeat " + achievement.getRequiredEnemyKills()
				+ " enemies.";
	}

	/** @return Unlocked status or progress for the appropriate condition. */
	public final String getProgressText(final Achievement achievement) {
		if (achievement.isUnlocked())
			return "UNLOCKED";
		// GOG-148: story and boss progress.
		for (int act = 1; act <= 3; act++)
			if (achievement.getId().equals(actId(act)))
				return getActLevelsCleared(act) + "/" + LEVELS_PER_ACT;
		if (achievement.getId().equals(HALFWAY_ID))
			return Math.min(HALFWAY_LEVELS_TARGET,
					this.playerProfile.getStoryLevelsCleared().size()) + "/"
					+ HALFWAY_LEVELS_TARGET;
		if (achievement.getId().equals(BOSS_HUNTER_ID))
			return this.playerProfile.getStoryBossesDefeated().size() + "/"
					+ STORY_BOSS_IDS.length;
		if (this.storyAchievements.contains(achievement))
			return "LOCKED";
		// GOG-143: endless progress.
		for (int i = 0; i < VOYAGER_IDS.length; i++)
			if (achievement.getId().equals(VOYAGER_IDS[i]))
				return Math.min(VOYAGER_WAVES[i], bestEndlessWaveCleared())
						+ "/" + VOYAGER_WAVES[i];
		if (achievement.getId().equals(SECTOR_EXPLORER_ID))
			return Math.min(SECTOR_EXPLORER_WAVE, bestEndlessWaveCleared())
					+ "/" + SECTOR_EXPLORER_WAVE;
		if (achievement.getId().equals(VETERAN_ID))
			return Math.min(VETERAN_RUNS,
					this.playerProfile.getEndlessRunsPlayed()) + "/"
					+ VETERAN_RUNS;
		if (this.endlessAchievements.contains(achievement))
			return "LOCKED";
		if (achievement.getRequirement() == Requirement.LEVEL10_ALL_SHIPS) {
			if (!this.level10RosterConfigured)
				return "PENDING";
			return getLevel10CompletedShipCount() + "/"
					+ this.requiredLevel10Ships.size();
		}
		if (achievement.getRequirement() == Requirement.FLAWLESS_LEVELS)
			return this.playerProfile.getFlawlessLevelsCleared() + "/"
					+ achievement.getRequiredEnemyKills();
		if (achievement.getRequirement() == Requirement.ACCURACY)
			return achievement.getRequiredEnemyKills() + "%";
		if (achievement.getRequiredEnemyKills() <= 0 || achievement.getRequirement() == Requirement.RUNCOINS)
			return "LOCKED";
		if (achievement.getId().startsWith("item_use_"))
			return this.playerProfile.getTotalItemsUsed() + "/"
					+ achievement.getRequiredEnemyKills();
		return getTotalEnemiesKilled() + "/" + achievement.getRequiredEnemyKills();
	}

	/**
	 * Called when the player beats the game.
	 *
	 * @param shipId Ship used for this run.
	 * @return Newly unlocked achievement, or null.
	 */
	public final Achievement recordGameWon(final String shipId) {
		Achievement unlockedAchievement = null;
		for (Achievement achievement : getAchievements())
			if (!achievement.isUnlocked()
					&& achievement.getId().equals("starter_ship_win")
					&& STARTER_SHIP_ID.equals(shipId)) {
				unlock(achievement);
				unlockedAchievement = achievement;
			}
		if (unlockedAchievement != null)
			saveProfile();
		return unlockedAchievement;
	}

	/**
	 * Records that the player cleared a level.
	 *
	 * @param level Number of the level just cleared.
	 * @return Newly unlocked achievement, or null when nothing unlocks.
	 */
	public final Achievement recordLevelCompleted(final int level) {
		if (level >= ENDLESS_UNLOCK_LEVEL)
			return unlockById(INFINITY_VOID_ID);
		return null;
	}
    /**
     * Records the first boss defeat.
     *
     * @return Newly unlocked achievement, or null if already unlocked.
     */
    public final Achievement recordBossDefeated() {
        return unlockById("first_boss_kill");
    }

	/**
	 * Unlocks one achievement by identifier and saves the progress.
	 *
	 * @param id Identifier of the achievement to unlock.
	 * @return The achievement if it was just unlocked, otherwise null.
	 */
	private Achievement unlockById(final String id) {
		for (Achievement achievement : getAchievements())
			if (achievement.getId().equals(id) && !achievement.isUnlocked()) {
				unlock(achievement);
				saveProfile();
				return achievement;
			}
		return null;
	}

	/**
	 * Unlocks an achievement, records it in the profile and pays its coin
	 * and diamond reward (GOG-159). Does nothing if it is already unlocked,
	 * so a reward is never paid twice. The caller saves the profile.
	 *
	 * @param achievement Achievement to unlock.
	 */
	private void unlock(final Achievement achievement) {
		if (achievement.isUnlocked())
			return;
		achievement.unlock();
		this.playerProfile.unlockAchievement(achievement.getId());
		// GOG-178: owed until its coins and diamonds are saved; if paying
		// fails now, the next profile save or game start pays it.
		this.playerProfile.addRewardOwed(achievement.getId());
		payRewardsOwed();
	}

	/**
	 * Pays every achievement reward still owed (GOG-178). Safe to repeat:
	 * a reward already in the coin and diamond files is not paid again.
	 *
	 * @return True if a reward was paid and the profile should be saved.
	 */
	private boolean payRewardsOwed() {
		boolean paid = false;
		for (String id : this.playerProfile.getRewardsOwed())
			if (AchievementRewards.pay(id)) {
				this.playerProfile.removeRewardOwed(id);
				paid = true;
			}
		return paid;
	}

	/** Saves the player profile, retaining progress after restarting. */
	private void saveProfile() {
		payRewardsOwed(); // GOG-178: retry any reward a failed save kept.
		try {
			Core.getFileManager().savePlayerProfile(this.playerProfile);
		} catch (IOException e) {
			Core.getLogger().warning("Couldn't save player profile.");
		}
	}

	/** @return Read-only list of every achievement, normal then tier. */
	public final List<Achievement> getAchievements() {
		List<Achievement> all = new ArrayList<Achievement>(
				this.normalAchievements);
		all.addAll(this.tierAchievements);
		all.addAll(this.storyAchievements);
		all.addAll(this.endlessAchievements);
		return Collections.unmodifiableList(all);
	}

	/** @return Read-only list of endless achievements (page 4). */
	public final List<Achievement> getEndlessAchievements() {
		return Collections.unmodifiableList(this.endlessAchievements);
	}

	/** @return Read-only list of story and boss achievements (page 3). */
	public final List<Achievement> getStoryAchievements() {
		return Collections.unmodifiableList(this.storyAchievements);
	}

	/** @return Read-only list of normal achievements (page 1). */
	public final List<Achievement> getNormalAchievements() {
		return Collections.unmodifiableList(this.normalAchievements);
	}

	/** @return Read-only list of tier achievements (page 2). */
	public final List<Achievement> getTierAchievements() {
		return Collections.unmodifiableList(this.tierAchievements);
	}

	/** @return Total enemies defeated across all games. */
	public final int getTotalEnemiesKilled() {
		return this.playerProfile.getTotalEnemiesKilled();
	}

}