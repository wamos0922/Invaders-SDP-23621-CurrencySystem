package screen;

import java.util.ArrayList;
import java.util.List;

import engine.Score;

/** Standalone checks for the Play tab: menu entries and card status lines. */
public final class PlayScreenTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        // Title menu: one Play entry instead of Story, Endless and Challenges.
        check(MenuItem.first() == MenuItem.PLAY, "Play is the first title entry");
        check(MenuItem.PLAY.getCode() == PlayScreen.CODE, "Play opens the Play tab");
        for (MenuItem item : MenuItem.values())
            check(!item.getTitle().equals("Story") && !item.getTitle().equals("Endless game")
                    && !item.getTitle().equals("Challenges"), "old entry still in the title menu: " + item);

        // Each card opens the right screen.
        check(PlayScreen.Mode.STORY.getCode() == StoryOptionsPanel.CODE, "story code");
        check(PlayScreen.Mode.ENDLESS.getCode() == 8, "endless keeps the old code 8");
        check(PlayScreen.Mode.CHALLENGES.getCode() == ChallengeMenuScreen.CODE, "challenges code");
        check(PlayScreen.Mode.SHARD_SPACE.getCode() == PlayScreen.SHARD_SPACE, "shard space code");
        check(PlayScreen.Mode.values().length == 4, "four cards");

        // Codes don't clash with other screens.
        int[] others = { 0, 1, 2, 3, 4, 5, 6, 7, 8, ChallengeMenuScreen.CODE,
                ChallengeMenuScreen.PLAY_DAILY, ChallengeMenuScreen.PLAY_WEEKLY, ShardSpaceScreen.PLAY };
        for (int code : others)
            check(code != PlayScreen.CODE && code != PlayScreen.SHARD_SPACE || code == 8,
                    "code clash " + code);

        // Status lines.
        check(PlayScreen.storyStatus(false, false, 1).equals("NO STORY STARTED"), "story not started");
        check(PlayScreen.storyStatus(true, false, 14).equals("CONTINUE: LEVEL 14"), "story checkpoint");
        check(PlayScreen.storyStatus(true, true, 40).equals("STORY COMPLETE"), "story complete");
        check(PlayScreen.bestScoreStatus(null).equals("NO HIGH SCORE YET"), "no scores");
        List<Score> scores = new ArrayList<Score>();
        scores.add(new Score("AAA", 1200));
        scores.add(new Score("BBB", 4250));
        check(PlayScreen.bestScoreStatus(scores).equals("BEST SCORE: 4250"), "best score");
        check(PlayScreen.challengeStatus(false, true).equals("DAILY READY - WEEKLY CLAIMED"), "challenge status");
        check(PlayScreen.shardStatus(3, 2).equals("PLAYS 3/5 - 2/5 MODES OPEN"), "shard status");

        System.out.println("PlayScreenTest: " + checks + " checks passed");
    }
}
