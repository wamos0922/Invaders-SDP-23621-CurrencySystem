package engine;

/** Standalone regression checks for temporary replay progression and reward scope. */
public final class StoryReplayTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static GameState result(int level, int lives) {
        return new GameState(level, 1234, lives, 45, 12, 9, 3, 17);
    }

    public static void main(String[] args) {
        check(StoryReplay.lastUnlocked(1, false) == 0, "new profile has no replay levels");
        check(StoryReplay.lastUnlocked(17, false) == 16, "preserve locked checkpoint");
        check(StoryReplay.lastUnlocked(41, true) == 40, "completed profile has all missions");
        check(StoryReplay.lastUnlocked(41, false) == 40, "unfinished ending has cleared level 40");
        for (int level = 1; level < 40; level++) {
            GameState original = result(level, 2);
            GameState next = StoryReplay.next(original, 40);
            check(next != null && next.getLevel() == level + 1, "advance after clear " + level);
            check(next.getLivesRemaining() == 2 && next.getScore() == 1234, "carry combat state");
            check(next.getBulletsShot() == 45 && next.getShipsDestroyed() == 12
                    && next.getLevelsCompletedRun() == 3, "carry temporary statistics");
            check(next.getPendingDiamonds() == 0 && next.getCoinsCollected() == 0, "discard earnings");
            check(original.getLevel() == level && original.getPendingDiamonds() == 9
                    && original.getCoinsCollected() == 17, "input untouched");
        }
        check(StoryReplay.next(result(16, 2), 16) == null, "stop before locked mission");
        check(StoryReplay.next(result(40, 2), 40) == null, "no level 41");
        check(StoryReplay.next(result(40, 2), 99) == null, "never exceed story bounds");
        check(StoryReplay.next(result(10, 0), 40) == null, "death cannot advance");
        check(StoryReplay.next(result(0, 2), 40) == null, "invalid mission cannot advance");
        check(!StoryReplay.isActive(), "normal rewards initially enabled");
        StoryReplay.run(() -> check(StoryReplay.isActive(), "replay scope active"));
        check(!StoryReplay.isActive(), "normal rewards restored after exit");
        try {
            StoryReplay.run(() -> { throw new IllegalStateException("test failure"); });
            throw new AssertionError("expected exception");
        } catch (IllegalStateException expected) {
            check(!StoryReplay.isActive(), "normal rewards restored after failure");
        }
        System.out.println("StoryReplayTest: " + checks + " checks passed");
    }
}
