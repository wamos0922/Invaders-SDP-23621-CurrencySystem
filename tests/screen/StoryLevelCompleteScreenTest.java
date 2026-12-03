package screen;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** GOG-100: pure results, exact mouse bounds, animation and offscreen rendering. */
public final class StoryLevelCompleteScreenTest {
    private static int checks;
    private static void check(boolean ok, String msg) {
        checks++;
        if (!ok) throw new AssertionError(msg);
    }
    public static void main(String[] args) {
        for (int level = 1; level <= 40; level++) {
            boolean ending = level == 40;
            boolean pending = engine.StoryMode.hasCutsceneAfter(level) && !ending;
            int bonusCoins = switch (level) {
                case 10 -> 20;
                case 20 -> 30;
                case 30 -> 40;
                case 40 -> 50;
                default -> 0;
            };
            var r = new StoryLevelCompleteScreen.Results(level, 12, 2, bonusCoins,
                    ending ? 3 : 0, 100, 24, level + 1, ending, pending);
            check(r.boss() == (level % 10 == 0 && !ending), "boss theme " + level);
            check(r.finalLevel() == ending, "final theme " + level);
            check(r.totalCoins() == (12 + bonusCoins), "coins including actual bonus");
            check(r.totalDiamonds() == (ending ? 5 : 2), "diamonds including actual bonus");
            check(!r.destination().contains("41"), "no Level 41 destination");
            check(r.primary().equals(ending ? "VIEW FINAL RESULTS" : pending ? "CONTINUE STORY" : "CONTINUE"), "primary action");
            check(r.hasBonus() == (bonusCoins > 0), "boss first-clear bonus");
            check(StoryLevelCompleteScreen.progressWidth(level, 800) == Math.round(340f * level / 40), "progress");
            BufferedImage img = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            try {
                for (long t : new long[]{0, 500, 900})
                    StoryLevelCompleteScreen.render(g, 448, 520, new Font(Font.MONOSPACED, Font.PLAIN, 14), null, r, false, t);
            } finally { g.dispose(); }
            check(img.getRGB(54, 354) != img.getRGB(34, 281), "rendered progress");
        }
        check(StoryLevelCompleteScreen.buttonAt(448,520,224,390)==0,"continue hit");
        check(StoryLevelCompleteScreen.buttonAt(448,520,224,450)==1,"exit hit");
        check(StoryLevelCompleteScreen.buttonAt(448,520,5,390)==-1,"outside horizontal bounds");
        check(StoryLevelCompleteScreen.buttonAt(448,520,224,425)==-1,"gap between buttons");
        check(StoryLevelCompleteScreen.buttonAt(896,1040,448,900)==1,"scaled hit");
        check(StoryLevelCompleteScreen.shownAmount(50,0)==0,"counter starts at zero");
        check(StoryLevelCompleteScreen.shownAmount(50,900)==50,"counter completes");
        check(StoryLevelCompleteScreen.shownAmount(0,900)==0,"zero reward");
        var alreadyClaimedBoss = new StoryLevelCompleteScreen.Results(20, 4, 5, 0, 0,
                100, 10, 21, false, true);
        check(!alreadyClaimedBoss.hasBonus() && alreadyClaimedBoss.totalCoins() == 4,
                "already claimed boss bonus not displayed as new");
        var replayedEnding = new StoryLevelCompleteScreen.Results(40, 4, 0, 0, 0, 100, 10, 41, true, false);
        check(!replayedEnding.hasBonus() && replayedEnding.totalCoins()==4 && replayedEnding.totalDiamonds()==0,
                "already claimed final bonus not displayed as earned again");
        var replay = new StoryLevelCompleteScreen.Results(12, 0, 0, 0, 0, 0, 0,
                13, false, false, true);
        check(replay.checkpoint().equals("CHECKPOINT UNCHANGED"), "replay never claims to save");
        check(replay.destination().endsWith("13"), "replay next mission");
        check(replay.primary().equals("CONTINUE") && replay.secondary().equals("EXIT REPLAY"), "replay controls");
        check(replay.totalCoins() == 0 && replay.totalDiamonds() == 0, "no replay rewards");
        for (int level : new int[]{16, 40}) {
            var end = new StoryLevelCompleteScreen.Results(level, 0, 0, 0, 0, 0, 0,
                    0, false, false, true);
            check(end.title().equals("REPLAY COMPLETE"), "replay ending title");
            check(end.primary().equals("RETURN TO STORY MENU"), "replay ending action");
            check(!end.destination().contains("41"), "no locked next mission");
            BufferedImage img = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            try {
                StoryLevelCompleteScreen.render(g, 448, 520, new Font(Font.MONOSPACED, Font.PLAIN, 14),
                        null, end, false, 900);
            } finally { g.dispose(); }
        }
        System.out.println("StoryLevelCompleteScreenTest: " + checks + " checks passed");
    }
}
