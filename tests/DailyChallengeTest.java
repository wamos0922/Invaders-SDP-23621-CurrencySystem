import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Random;
import java.util.List;
import java.util.Set;

import engine.DailyChallenge;

/** Standalone checks for the daily challenge (GOG-102). */
public final class DailyChallengeTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static String key(List<DailyChallenge.Stage> stages) {
        StringBuilder sb = new StringBuilder();
        for (DailyChallenge.Stage s : stages) sb.append(s.getLevel()).append(',');
        return sb.toString();
    }

    public static void main(String[] args) {
        LocalDate start = LocalDate.of(2026, 11, 1);
        Set<String> different = new HashSet<String>();
        Set<Integer> waveActs = new HashSet<Integer>();
        Set<Integer> bossActs = new HashSet<Integer>();
        int[] waveActCount = new int[5];
        int sameAsYesterday = 0;
        int previousAct = -1;

        for (int day = 0; day < 365; day++) {
            LocalDate date = start.plusDays(day);
            List<DailyChallenge.Stage> stages = DailyChallenge.stagesFor(date);

            // Same date always gives the same challenge.
            check(key(stages).equals(key(DailyChallenge.stagesFor(date))),
                    "not repeatable on " + date);
            different.add(key(stages));

            // Shape: one level-4 wave, then the boss stage(s).
            check(stages.size() >= 2, "too few stages on " + date);
            DailyChallenge.Stage wave = stages.get(0);
            check(!wave.isBoss(), "first stage is a boss on " + date);
            check(wave.getLevel() % 10 == 4, "wave is not a level 4 on " + date);
            check(wave.getLevel() == (wave.getAct() - 1) * 10 + 4, "wave level/act mismatch");
            waveActs.add(wave.getAct());
            waveActCount[wave.getAct()]++;
            if (wave.getAct() == previousAct) sameAsYesterday++;
            previousAct = wave.getAct();

            Set<Integer> actsThisDay = new HashSet<Integer>();
            for (int i = 1; i < stages.size(); i++) {
                DailyChallenge.Stage boss = stages.get(i);
                check(boss.isBoss(), "later stage is not a boss on " + date);
                check(boss.getLevel() == boss.getAct() * 10, "boss is not a boss level");
                check(boss.getLevel() >= 10 && boss.getLevel() <= 30,
                        "boss level out of range, or the Act 4 AI Commander (GOG-47)");
                check(actsThisDay.add(boss.getAct()), "two bosses from one act on " + date);
                bossActs.add(boss.getAct());
            }
        }
        check(different.size() > 4, "challenge barely changes between days");
        // Over a year each act should lead roughly a quarter of the days,
        // and the same act should not keep repeating day after day.
        for (int act = 1; act <= 4; act++)
            check(waveActCount[act] > 60, "act " + act + " too rare: " + waveActCount[act]);
        check(sameAsYesterday < 140, "same act repeats too often: " + sameAsYesterday);
        check(waveActs.size() == 4, "not every act appears as a wave: " + waveActs);
        check(bossActs.size() == 3, "not every act 1-3 appears as a boss: " + bossActs);

        // Reset countdown.
        check(DailyChallenge.timeUntilReset(LocalDateTime.of(2026, 11, 25, 22, 0))
                .equals(Duration.ofHours(2)), "countdown wrong at 22:00");
        check(DailyChallenge.timeUntilReset(LocalDateTime.of(2026, 11, 25, 0, 0))
                .equals(Duration.ofHours(24)), "countdown wrong at midnight");
        check(DailyChallenge.formatCountdown(Duration.ofSeconds(3725)).equals("01:02:05"),
                "format wrong");

        // Reward hook: none set, then set, then already claimed.
        DailyChallenge.setRewardHandler(null);
        check(DailyChallenge.payReward(start).contains("coming soon"), "no-handler text");
        DailyChallenge.setRewardHandler(d -> "+10 Common shards");
        check(DailyChallenge.payReward(start).equals("+10 Common shards"), "handler not used");
        DailyChallenge.setRewardHandler(d -> null);
        check(DailyChallenge.payReward(start).contains("already claimed"), "claimed text");
        DailyChallenge.setRewardHandler(null);

        randomBossesEachAttempt();

        // HUD stage (GOG-156): set per stage, cleared when the run ends.
        DailyChallenge.setRunning(true);
        DailyChallenge.setStage(2, 6, false);
        check(DailyChallenge.getStageNumber() == 2 && DailyChallenge.getStageTotal() == 6
                && !DailyChallenge.isBossStage(), "HUD stage 2 of 6");
        DailyChallenge.setStage(6, 6, true);
        check(DailyChallenge.isBossStage(), "HUD final boss stage");
        DailyChallenge.setRunning(false);
        check(DailyChallenge.getStageNumber() == 0 && DailyChallenge.getStageTotal() == 0
                && !DailyChallenge.isBossStage(), "HUD stage cleared after the run");
        System.out.println("DailyChallengeTest: " + checks + " checks passed");
    }

    /** Each attempt picks random, different Act 1-3 bosses (GOG-47). */
    private static void randomBossesEachAttempt() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        List<DailyChallenge.Stage> daily = DailyChallenge.stagesFor(day);
        List<DailyChallenge.Stage> weekly = engine.WeeklyChallenge.stagesFor(day);
        for (DailyChallenge.Stage s : weekly)
            if (s.isBoss())
                check(s.describe().endsWith("??? boss"), "menu hides the boss: " + s.describe());
        Set<Integer> dailyBosses = new HashSet<Integer>();
        Set<String> weeklyPairs = new HashSet<String>();
        Random random = new Random(47);
        for (int attempt = 0; attempt < 300; attempt++) {
            List<DailyChallenge.Stage> d = DailyChallenge.withRandomBosses(daily, random);
            check(d.size() == daily.size(), "same number of stages");
            check(d.get(0) == daily.get(0), "the wave stage is unchanged");
            DailyChallenge.Stage boss = d.get(1);
            check(boss.isBoss() && boss.getAct() >= 1 && boss.getAct() <= 3
                    && boss.getLevel() == boss.getAct() * 10,
                    "daily boss is an Act 1-3 boss level: " + boss.getLevel());
            dailyBosses.add(boss.getAct());

            List<DailyChallenge.Stage> w = DailyChallenge.withRandomBosses(weekly, random);
            for (int i = 0; i < 4; i++)
                check(w.get(i) == weekly.get(i), "weekly wave " + (i + 1) + " unchanged");
            int a = w.get(4).getAct(), b = w.get(5).getAct();
            check(a != b, "weekly bosses are different");
            check(a <= 3 && b <= 3, "no Act 4 boss in the weekly");
            weeklyPairs.add(a + "-" + b);
        }
        check(dailyBosses.size() == 3, "all 3 bosses can be the daily boss: " + dailyBosses);
        check(weeklyPairs.size() == 6, "every weekly boss pair happens: " + weeklyPairs);
    }
}
