import java.util.ArrayList;
import java.util.List;

import engine.EndlessMode;
import engine.EndlessRunSummary;

/** Standalone checks for the endless run-ended hook (GOG-142). */
public final class EndlessRunEndedHookTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        final List<String> heard = new ArrayList<String>();
        EndlessMode.RunEndedListener first = s -> heard.add("first:" + s.getLastWaveCleared());
        EndlessMode.RunEndedListener second = s -> heard.add("second:" + s.getBossesBeaten());

        // Nobody listening: firing is harmless.
        EndlessMode.fireRunEnded(new EndlessRunSummary(3, 3, 0, 20, 400, 6));
        check(heard.isEmpty(), "something heard a run with no listeners");

        // Listeners run once each, in the order added; duplicates and null are ignored.
        EndlessMode.addRunEndedListener(first);
        EndlessMode.addRunEndedListener(second);
        EndlessMode.addRunEndedListener(first);
        EndlessMode.addRunEndedListener(null);
        EndlessRunSummary run = new EndlessRunSummary(12, 12, 1, 150, 3200, 78);
        EndlessMode.fireRunEnded(run);
        check(heard.size() == 2, "expected 2 calls, got " + heard);
        check(heard.get(0).equals("first:12") && heard.get(1).equals("second:1"), "wrong order or values: " + heard);

        // Removed listeners are no longer called.
        EndlessMode.removeRunEndedListener(first);
        EndlessMode.fireRunEnded(run);
        check(heard.size() == 3 && heard.get(2).equals("second:1"), "removed listener still called: " + heard);
        EndlessMode.removeRunEndedListener(second);

        System.out.println("EndlessRunEndedHookTest: " + checks + " checks passed");
    }
}
