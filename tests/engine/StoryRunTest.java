package engine;

import java.util.function.BooleanSupplier;

/** Runs without a window, real wallet, clock or player save files. */
public final class StoryRunTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static final class Energy implements BooleanSupplier {
        int remaining, calls;
        Energy(int remaining) { this.remaining = remaining; }
        public boolean getAsBoolean() {
            calls++;
            if (remaining <= 0) return false;
            remaining--;
            return true;
        }
    }

    public static void main(String[] args) {
        GameState checkpoint = new GameState(5, 2000, 2, 18, 11, 4, 4, 15);
        Energy energy = new Energy(2);
        GameState first = StoryRun.tryStart(checkpoint, energy);
        check(first != null && first.getLivesRemaining() == 3, "paid attempt restores lives");
        check(energy.remaining == 1 && energy.calls == 1, "one charge at entry");
        check(first.getLevel() == 5 && first.getScore() == 2000, "checkpoint level and score unchanged");
        check(first.getBulletsShot() == 18 && first.getShipsDestroyed() == 11, "combat totals retained");
        check(first.getPendingDiamonds() == 4 && first.getLevelsCompletedRun() == 4
                && first.getCoinsCollected() == 15, "reward and progression totals retained");
        check(checkpoint.getLivesRemaining() == 2, "original checkpoint immutable");
        check(StoryRun.restartLives(true, 2, energy) == 3, "paid restart restores full lives");
        check(energy.remaining == 0 && energy.calls == 2, "restart spends exactly once");
        check(StoryRun.restartLives(true, 2, energy) == -1, "zero energy denies restart");
        check(StoryRun.tryStart(checkpoint, energy) == null, "zero energy denies entry");
        check(energy.remaining == 0, "no negative energy");
        int calls = energy.calls;
        check(StoryRun.restartLives(false, 2, energy) == 2, "other modes keep initial lives");
        check(energy.calls == calls, "other modes never invoke stamina charge");
        Energy restored = new Energy(1);
        check(StoryRun.tryStart(checkpoint, restored).getLivesRemaining() == 3,
                "retry after regeneration restores lives");
        check(restored.remaining == 0, "last energy can start a full attempt");
        System.out.println("StoryRunTest: " + checks + " checks passed");
    }
}
