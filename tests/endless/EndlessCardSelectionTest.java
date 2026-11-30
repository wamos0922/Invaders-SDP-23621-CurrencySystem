package endless;

/** Regression checks for GOG-9 five-wave pickup and selection milestones. */
public final class EndlessCardSelectionTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition)
            throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(!EndlessCardSelection.isSelectionWave(-5), "negative wave");
        check(!EndlessCardSelection.isSelectionWave(0), "wave zero");
        for (int wave = 1; wave <= 100; wave++) {
            check(EndlessCardSelection.isSelectionWave(wave)
                    == (wave % 5 == 0), "milestone " + wave);
        }
        check(EndlessCardSelection.WAVES_PER_SELECTION == 5,
                "selection interval");

        EndlessCardSelection.reset();
        check(!EndlessCardSelection.consumePickupCollected(5),
                "no pickup should be pending");
        EndlessCardSelection.markPickupCollected(5);
        check(!EndlessCardSelection.consumePickupCollected(10),
                "a different wave must not consume the pickup");
        check(EndlessCardSelection.consumePickupCollected(5),
                "the matching wave should consume the pickup");
        check(!EndlessCardSelection.consumePickupCollected(5),
                "a pickup can only be consumed once");
        EndlessCardSelection.markPickupCollected(6);
        check(!EndlessCardSelection.consumePickupCollected(6),
                "non-milestone wave must not be marked");

        System.out.println("EndlessCardSelectionTest: " + checks
                + " checks passed");
    }
}
