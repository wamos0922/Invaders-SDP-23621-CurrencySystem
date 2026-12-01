package endless;

import java.util.List;

import engine.EndlessMode;
import engine.GameState;

/** Regression checks for GOG-9 milestone pickup and selection integration. */
public final class EndlessCardSelectionTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition)
            throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(!EndlessCardSelection.isMilestoneWave(-5), "negative wave");
        check(!EndlessCardSelection.isMilestoneWave(0), "wave zero");
        for (int wave = 1; wave <= 100; wave++) {
            check(EndlessCardSelection.isMilestoneWave(wave)
                    == (wave % 5 == 0), "milestone " + wave);
        }
        check(EndlessCardSelection.WAVES_PER_SELECTION == 5,
                "selection interval");

        final EndlessCardManager manager =
                EndlessCardSelection.managerForTesting();
        final int[] opened = { 0 };
        final List<?>[] offered = { null };

        EndlessCardSelection.installForTesting(448, 520, 60,
                new EndlessCardSelection.SelectionOpener() {
                    @Override
                    public void open(final int width, final int height,
                            final int framesPerSecond,
                            final EndlessCardManager openedManager,
                            final List<EndlessCard> choices) {
                        check(width == 448, "screen width passed to opener");
                        check(height == 520, "screen height passed to opener");
                        check(framesPerSecond == 60, "FPS passed to opener");
                        check(openedManager == manager,
                                "listener uses the active run manager");
                        opened[0]++;
                        offered[0] = choices;
                    }
                });

        check(EndlessCardSelection.hasEligibleCards(),
                "fresh run has eligible cards");
        check(EndlessCardSelection.isSelectionWave(5),
                "milestone with eligible cards can offer selection");
        check(!EndlessCardSelection.isSelectionWave(4),
                "non-milestone cannot offer selection");
        check(EndlessCardSelection.getCardLevel(
                EndlessCardManager.RAPID_FIRE) == 0,
                "new card starts unowned");
        check(!EndlessCardSelection.ownsCard(
                EndlessCardManager.RAPID_FIRE),
                "unowned card query");

        GameState state = new GameState(6, 0, 3, 0, 0, 0);
        check(!EndlessCardSelection.consumePickupCollected(5),
                "no pickup should be pending");
        EndlessCardSelection.markPickupCollected(5);
        check(!EndlessCardSelection.consumePickupCollected(10),
                "a different wave must not consume the pickup");

        GameState returned = EndlessMode.fireLevelCleared(state, 5);
        check(returned == state, "listener preserves game state");
        check(opened[0] == 1,
                "collecting a milestone pickup opens the selection flow");
        check(offered[0] != null && offered[0].size() == 3,
                "listener offers three eligible choices");
        check(!EndlessCardSelection.consumePickupCollected(5),
                "listener consumes the pickup exactly once");

        @SuppressWarnings("unchecked")
        List<EndlessCard> choices = (List<EndlessCard>) offered[0];
        String selectedId = choices.get(0).getId();
        check(manager.selectCard(selectedId),
                "a card from the displayed offer can be selected");
        check(EndlessCardSelection.getCardLevel(selectedId) == 1,
                "public query exposes the selected card's level");
        check(EndlessCardSelection.ownsCard(selectedId),
                "public query exposes card ownership");

        EndlessCardSelection.markPickupCollected(6);
        EndlessMode.fireLevelCleared(state, 6);
        check(opened[0] == 1,
                "a non-milestone pickup cannot open selection");

        // Exhaust every eligible card, including the barrier exclusion.
        int selections = 0;
        while (!manager.getEligibleCards().isEmpty()
                && selections < EndlessCardManager.MAX_LEVEL * 10) {
            List<EndlessCard> nextChoices = manager.generateChoices();
            check(!nextChoices.isEmpty(), "eligible pool creates an offer");
            check(manager.selectCard(nextChoices.get(0).getId()),
                    "an offered card can be upgraded");
            selections++;
        }
        check(manager.getEligibleCards().isEmpty(),
                "all eligible cards can reach their maximum level");
        check(!EndlessCardSelection.isSelectionWave(135),
                "no pickup is scheduled after all cards are maxed");
        EndlessCardSelection.markPickupCollected(135);
        EndlessMode.fireLevelCleared(state, 135);
        check(opened[0] == 1,
                "an exhausted card pool does not open an empty selection");

        EndlessCardSelection.reset();
        check(EndlessCardSelection.getCardLevel(selectedId) == 0,
                "run reset clears card levels");
        check(EndlessCardSelection.hasEligibleCards(),
                "run reset restores the card pool");

        System.out.println("EndlessCardSelectionTest: " + checks
                + " checks passed");
    }
}
