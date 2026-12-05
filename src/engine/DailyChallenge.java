package engine;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import item.ItemSystem;

/**
 * Daily challenge (GOG-102, design in GOG-45): a short run that changes
 * every day at local midnight.
 *
 * <ol>
 * <li>A level-4 wave from a random story act.</li>
 * <li>A boss from a random story act 1 to 3 (BOSS_STAGES of them, each
 * from a different act). The Act 4 AI Commander is the final boss and
 * stays in story mode (GOG-47, like endless in GOG-152).</li>
 * </ol>
 *
 * The picks are seeded by the date, so everyone gets the same challenge on
 * the same day. Waves are played as their story level numbers, so the
 * normal story enemies, bosses and backgrounds are used. Story saves,
 * stamina and story rewards are not touched.
 *
 * Shard rewards and the once-per-day rule belong to GOG-46 (Ikhwan): they
 * plug in through {@link #setRewardHandler(RewardHandler)}. The bosses are
 * nerfed while a challenge runs (GOG-47, {@code entity.BossNerf}).
 */
public final class DailyChallenge {

	/** Number of story acts the waves can come from. */
	public static final int ACTS = StoryMode.TOTAL_LEVELS
			/ StoryMode.LEVELS_PER_CHAPTER;
	/** Menu text of a boss stage: the boss is a surprise (GOG-47). */
	public static final String BOSS_LABEL = "??? boss";
	/** Acts whose boss can be a challenge boss: 1 to 3, not Act 4. */
	public static final int BOSS_ACTS = ACTS - 1;
	/** Which level of an act the first wave uses. */
	static final int WAVE_LEVEL_IN_ACT = 4;
	/**
	 * Boss stages at the end of the run, each from a different act. The
	 * GOG-45 design has 1; GOG-32 mentions a mid and a final boss, so this
	 * can become 2 without other changes.
	 */
	static final int BOSS_STAGES = 1;
	/** Mixed into the date so the daily and weekly picks differ. */
	private static final long SEED_SALT = 0x6F67L;

	/**
	 * True while a challenge run (daily or weekly) is being played, so
	 * GameScreen skips story-only achievements and the bonus meteor.
	 */
	private static boolean running;
	/** Stage being played and run length, for the HUD (GOG-156). */
	private static int stageNumber;
	private static int stageTotal;
	private static boolean stageBoss;
	/** Pays the reward for a cleared challenge (GOG-46). */
	private static RewardHandler rewardHandler;

	/** One stage of the challenge. */
	public static final class Stage {
		/** Story level number this stage is played as. */
		private final int level;
		/** Story act the stage comes from, 1 to ACTS. */
		private final int act;
		/** True for a boss stage. */
		private final boolean boss;
		/** Place in the run, 1-based, and run length (GOG-156). */
		private int number;
		private int total;

		Stage(final int level, final int act, final boolean boss) {
			this.level = level;
			this.act = act;
			this.boss = boss;
		}

		/** @return Story level number this stage is played as. */
		public int getLevel() {
			return this.level;
		}

		/** @return Story act the stage comes from, 1 to ACTS. */
		public int getAct() {
			return this.act;
		}

		/** @return True for a boss stage. */
		public boolean isBoss() {
			return this.boss;
		}

		/**
		 * Menu label by the stage's place in the run, not by the story
		 * level it is built from (GOG-156): "Wave 1", "Wave 5: ??? boss",
		 * "Final wave: ??? boss". A boss stage shows
		 * {@link DailyChallenge#BOSS_LABEL}: its boss is a surprise, picked
		 * each attempt.
		 *
		 * @return Short description for menus.
		 */
		public String describe() {
			String wave = this.number == this.total ? "Final wave"
					: "Wave " + this.number;
			return this.boss ? wave + ": " + BOSS_LABEL : wave;
		}

		/** @return Story level as act and level, e.g. "Act 2 level 4". */
		public String storyLevel() {
			return "Act " + this.act + " level " + (this.level
					- (this.act - 1) * StoryMode.LEVELS_PER_CHAPTER);
		}
	}

	/**
	 * Pays the reward when a daily challenge is cleared. Ikhwan's GOG-46
	 * code implements this: shards into the wallet, once per day.
	 */
	public interface RewardHandler {
		/**
		 * @param date
		 *            Day of the challenge that was cleared.
		 * @return Text for the results screen describing what was paid,
		 *         e.g. "+10 Common shards", or null if nothing was paid
		 *         (already claimed today).
		 */
		String onDailyCleared(LocalDate date);
	}

	/** Not used. Static class. */
	private DailyChallenge() {
	}

	/**
	 * The stages for one day. Same date, same stages, on every computer.
	 *
	 * @param date
	 *            The day.
	 * @return Stages in play order: the act wave, then the boss stage(s).
	 */
	public static List<Stage> stagesFor(final LocalDate date) {
		Random random = new Random(mix(date.toEpochDay() + SEED_SALT));
		List<Stage> stages = new ArrayList<Stage>();

		int waveAct = 1 + random.nextInt(ACTS);
		stages.add(new Stage(levelOf(waveAct, WAVE_LEVEL_IN_ACT), waveAct,
				false));

		List<Integer> bossActs = new ArrayList<Integer>();
		for (int act = 1; act <= BOSS_ACTS; act++)
			bossActs.add(act);
		Collections.shuffle(bossActs, random);
		for (int i = 0; i < Math.min(BOSS_STAGES, BOSS_ACTS); i++) {
			int act = bossActs.get(i);
			stages.add(new Stage(levelOf(act, StoryMode.LEVELS_PER_CHAPTER),
					act, true));
		}
		return numbered(stages);
	}

	/**
	 * Picks the bosses of one attempt (GOG-47): every boss stage gets a
	 * random Act 1-3 boss, a different one for each boss stage, and is
	 * played as that act's boss level, so the background and music match
	 * the boss. A new attempt picks again. Wave stages stay as they are.
	 *
	 * @param stages
	 *            The day's or week's stages.
	 * @param random
	 *            Picks the bosses.
	 * @return The stages to play, in the same order.
	 */
	public static List<Stage> withRandomBosses(final List<Stage> stages,
			final Random random) {
		List<Integer> bossActs = new ArrayList<Integer>();
		for (int act = 1; act <= BOSS_ACTS; act++)
			bossActs.add(act);
		Collections.shuffle(bossActs, random);
		List<Stage> picked = new ArrayList<Stage>();
		int next = 0;
		for (Stage stage : stages) {
			if (!stage.isBoss()) {
				picked.add(stage);
				continue;
			}
			int act = bossActs.get(next++ % bossActs.size());
			picked.add(new Stage(levelOf(act, StoryMode.LEVELS_PER_CHAPTER),
					act, true));
		}
		return numbered(picked);
	}

	/** @return Today's stages, by the computer's local date. */
	public static List<Stage> stagesForToday() {
		return stagesFor(LocalDate.now());
	}

	/**
	 * @param now
	 *            The current local time.
	 * @return Time left until the challenge changes at the next midnight.
	 */
	public static Duration timeUntilReset(final LocalDateTime now) {
		LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
		return Duration.between(now, midnight);
	}

	/**
	 * @param duration
	 *            A duration.
	 * @return The duration as HH:MM:SS.
	 */
	public static String formatCountdown(final Duration duration) {
		long seconds = Math.max(0, duration.getSeconds());
		String clock = String.format("%02d:%02d:%02d",
				(seconds / 3600) % 24, (seconds / 60) % 60, seconds % 60);
		long days = seconds / 86400;
		// Exactly 24h (daily at midnight) still reads 24:00:00.
		if (days == 0 || seconds == 86400)
			return seconds == 86400 ? "24:00:00" : clock;
		return days + "d " + clock;
	}

	/**
	 * Gives every stage its place in the run, for {@link Stage#describe()}
	 * (GOG-156).
	 *
	 * @param stages
	 *            Stages in play order.
	 * @return The same list.
	 */
	static List<Stage> numbered(final List<Stage> stages) {
		for (int i = 0; i < stages.size(); i++) {
			stages.get(i).number = i + 1;
			stages.get(i).total = stages.size();
		}
		return stages;
	}

	/**
	 * Tells the HUD which stage of the run is played (GOG-156). Core calls
	 * this before each stage; {@link #setRunning(boolean)} with false
	 * clears it.
	 *
	 * @param number
	 *            Stage number, 1-based.
	 * @param total
	 *            Number of stages in the run.
	 * @param boss
	 *            True for a boss stage.
	 */
	public static void setStage(final int number, final int total,
			final boolean boss) {
		stageNumber = number;
		stageTotal = total;
		stageBoss = boss;
	}

	/** @return Stage being played, 1-based, or 0 outside a challenge. */
	public static int getStageNumber() {
		return stageNumber;
	}

	/** @return Number of stages in the run being played, or 0. */
	public static int getStageTotal() {
		return stageTotal;
	}

	/** @return True when the stage being played is a boss stage. */
	public static boolean isBossStage() {
		return stageBoss;
	}

	/** @return True while a challenge run (daily or weekly) is played. */
	public static boolean isRunning() {
		return running;
	}

	/**
	 * Marks a challenge run (daily or weekly) as started or finished. Core calls this
	 * around the run, so GameScreen can skip story-only achievements.
	 *
	 * @param value
	 *            True when the run starts, false when it ends.
	 */
	public static void setRunning(final boolean value) {
		running = value;
		if (!value)
			setStage(0, 0, false);
	}

	/**
	 * Sets the code that pays the reward for a cleared challenge (GOG-46).
	 *
	 * @param handler
	 *            Reward code, or null for none.
	 */
	public static void setRewardHandler(final RewardHandler handler) {
		rewardHandler = handler;
	}

	/**
	 * Starts a fresh item run for a challenge (GOG-110). Without this a
	 * challenge reuses the previous run's items, because
	 * {@link ItemSystem#forLevel} only starts a new run at level 1 and
	 * challenge stages start higher. Items still carry over between the
	 * stages of the same challenge.
	 *
	 * GOG-189: this only drops the previous run. The new run is built by
	 * the first stage's GameScreen, right after it sets the selected ship's
	 * skill tree bonuses, like Story and Shard Space. Building it here used
	 * the bonuses left over from the previous run or ship instead.
	 *
	 * @param equipment
	 *            Item ids equipped for the challenge.
	 */
	public static void startFreshItemRun(final List<String> equipment) {
		ItemSystem.setRunEquipment(equipment);
	}

	/**
	 * Pays the reward for clearing the challenge, if reward code is set up.
	 *
	 * @param date
	 *            Day of the challenge that was cleared.
	 * @return Text for the results screen.
	 */
	public static String payReward(final LocalDate date) {
		if (rewardHandler == null)
			return "Shard rewards: coming soon";
		String paid = rewardHandler.onDailyCleared(date);
		return paid == null ? "Reward already claimed today" : paid;
	}

	/**
	 * Scrambles a seed (SplitMix64). Without this, neighbouring days give
	 * java.util.Random almost the same first numbers, so the same act
	 * came up several days in a row.
	 *
	 * @param seed
	 *            Raw seed, e.g. the day number.
	 * @return Well-mixed seed.
	 */
	static long mix(final long seed) {
		long z = seed + 0x9E3779B97F4A7C15L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	/**
	 * @param act
	 *            Story act, 1 to ACTS.
	 * @param levelInAct
	 *            Level inside the act, 1 to LEVELS_PER_CHAPTER.
	 * @return The story level number.
	 */
	static int levelOf(final int act, final int levelInAct) {
		return (act - 1) * StoryMode.LEVELS_PER_CHAPTER + levelInAct;
	}
}
