package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Deterministic timing and rendering checks; no game window or player saves. */
public final class StoryLevelIntroTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(StoryLevelIntro.isEnabled(true), "all Story levels use quick intro");
        check(!StoryLevelIntro.isEnabled(false), "other modes unchanged");
        check(StoryLevelIntro.isVisible(2999, true), "boss countdown runs for three seconds");
        check(!StoryLevelIntro.isVisible(3000, true), "boss warning takes over at three seconds");
        check(StoryLevelIntro.isVisible(3000, false), "normal level still displays GO");
        check("3".equals(StoryLevelIntro.label(0)), "first second shows 3");
        check("3".equals(StoryLevelIntro.label(999)), "3 lasts a full second");
        check("2".equals(StoryLevelIntro.label(1000)), "second second shows 2");
        check("1".equals(StoryLevelIntro.label(2000)), "third second shows 1");
        check("1".equals(StoryLevelIntro.label(2999)), "1 lasts until combat");
        check(!StoryLevelIntro.combatReady(2999), "combat still blocked");
        check(StoryLevelIntro.combatReady(3000), "combat starts at 3 seconds");
        check("GO!".equals(StoryLevelIntro.label(3000)), "GO starts with combat");
        check("GO!".equals(StoryLevelIntro.label(3399)), "GO remains briefly visible");
        check(!StoryLevelIntro.isVisible(3400), "no overlay after GO");
        check(StoryLevelIntro.fadeAlpha(0) == 255, "fade begins black");
        check(StoryLevelIntro.fadeAlpha(175) > 0 && StoryLevelIntro.fadeAlpha(175) < 255, "partial fade");
        check(StoryLevelIntro.fadeAlpha(350) == 0, "fade ends during countdown");
        BufferedImage img = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Font font = new Font(Font.MONOSPACED, Font.BOLD, 16);
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 448, 520);
        StoryLevelIntro.draw(g, font, 448, 520, 4, 0);
        check(img.getRGB(0, 0) == Color.BLACK.getRGB(), "first frame fades battlefield");
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 448, 520);
        StoryLevelIntro.draw(g, font, 448, 520, 4, 3000);
        check(img.getRGB(0, 0) == Color.BLUE.getRGB(), "GO does not darken battlefield");
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 448, 520);
        StoryLevelIntro.draw(g, font, 448, 520, 4, 3400);
        check(img.getRGB(224, 260) == Color.BLUE.getRGB(), "finished intro leaves frame untouched");
        for (int boss : new int[] {10, 20, 30, 40}) {
            g.setColor(Color.BLUE);
            g.fillRect(0, 0, 448, 520);
            StoryLevelIntro.draw(g, font, 448, 520, boss, 1000);
            check(img.getRGB(224, 260) != Color.BLUE.getRGB(), "boss countdown renders");
            g.setColor(Color.BLUE);
            g.fillRect(0, 0, 448, 520);
            StoryLevelIntro.draw(g, font, 448, 520, boss, 3000);
            check(img.getRGB(224, 260) == Color.BLUE.getRGB(), "no GO over boss warning");
        }
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 448, 520);
        StoryLevelIntro.draw(g, font, 448, 520, 40, 1000);
        check(img.getRGB(1, 100) != Color.BLUE.getRGB(), "final boss adds red edge alert");
        check(img.getRGB(1, 10) == Color.BLUE.getRGB(), "final alert preserves HUD");
        g.dispose();
        System.out.println("StoryLevelIntroTest: " + checks + " checks passed");
    }
}
