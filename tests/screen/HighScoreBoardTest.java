package screen;

import java.util.ArrayList;
import java.util.List;

import engine.Score;

/** Standalone checks for the high score board rows. */
public final class HighScoreBoardTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(HighScoreScreen.ROWS == 10, "ten places on the board");
        // No scores (or none could be read): every place is empty.
        for (int i = 0; i < HighScoreScreen.ROWS; i++) {
            String[] empty = HighScoreScreen.row(i, null);
            check(empty[0].equals("- - -") && empty[1].equals("- - -"), "empty place " + i);
        }
        List<Score> scores = new ArrayList<Score>();
        scores.add(new Score("ACE", 4250));
        scores.add(new Score("BOB", 1200));
        check(HighScoreScreen.row(0, scores)[0].equals("ACE"), "first name");
        check(HighScoreScreen.row(0, scores)[1].equals("4250"), "first score");
        check(HighScoreScreen.row(1, scores)[1].equals("1200"), "second score");
        check(HighScoreScreen.row(2, scores)[0].equals("- - -"), "third place empty");
        System.out.println("HighScoreBoardTest: " + checks + " checks passed");
    }
}
