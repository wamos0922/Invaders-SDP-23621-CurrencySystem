import endless.EndlessCardSelection;
import engine.EndlessMode;

/** Standalone checks for the wave-50 progression cap in endless (GOG-135). */
public final class EndlessProgressionCapTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int cap = EndlessMode.PROGRESSION_WAVES;
        check(cap == 50, "progression cap changed: " + cap);

        // Waves 1..50 still give progression rewards, nothing outside that.
        check(!EndlessMode.isProgressionWave(0), "wave 0");
        check(!EndlessMode.isProgressionWave(-3), "negative wave");
        check(EndlessMode.isProgressionWave(1), "wave 1");
        check(EndlessMode.isProgressionWave(cap), "the cap wave itself still counts");
        check(!EndlessMode.isProgressionWave(cap + 1), "wave after the cap");
        check(!EndlessMode.isProgressionWave(200), "far past the cap");

        // Card drops: every 5th wave up to the cap, none after it.
        EndlessCardSelection.reset();
        check(EndlessCardSelection.hasEligibleCards(), "a fresh run should have cards to offer");
        int drops = 0;
        for (int wave = 1; wave <= 100; wave++) {
            boolean drop = EndlessCardSelection.isSelectionWave(wave);
            if (drop) drops++;
            if (wave > cap)
                check(!drop, "card drop after the cap on wave " + wave);
            else
                check(drop == (wave % 5 == 0), "wrong card drop on wave " + wave);
            // Milestones themselves are unchanged (cards still on 5, 10, ...).
            check(EndlessCardSelection.isMilestoneWave(wave) == (wave % 5 == 0), "milestone changed on wave " + wave);
        }
        check(drops == cap / 5, "expected " + (cap / 5) + " card drops in 100 waves, got " + drops);

        System.out.println("EndlessProgressionCapTest: " + checks + " checks passed");
    }
}
