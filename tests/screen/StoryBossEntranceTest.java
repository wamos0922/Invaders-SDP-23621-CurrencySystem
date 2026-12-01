package screen;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/** Headless checks for the presentation-only boss entrance timeline. */
public final class StoryBossEntranceTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        String warning = "WARNING: BOSS INCOMING";
        String finale = warning + "\nDON'T DRAG THIS FIGHT";
        check(StoryBossEntrance.isActive(true, 20, warning), "Queen warning");
        check(StoryBossEntrance.isActive(true, 40, finale), "Commander warning");
        for (int level : new int[] {1, 10, 30, 41})
            check(!StoryBossEntrance.isActive(true, level, warning), "other Story level " + level);
        check(!StoryBossEntrance.isActive(false, 20, warning), "other modes unchanged");
        check(!StoryBossEntrance.isActive(false, 40, finale), "other mode Commander unchanged");
        check(!StoryBossEntrance.isActive(true, 20, null), "no animation outside warning");
        check(!StoryBossEntrance.isActive(true, 40, "ATTACK WARNING"), "no attack warning animation");
        check(StoryBossEntrance.offsetY(20, 0, 100, 32) == -132, "Queen starts off-screen");
        check(StoryBossEntrance.offsetY(20, 1000, 100, 32) == -33, "same ease-out as Levels 10 and 30");
        check(StoryBossEntrance.offsetY(20, 2000, 100, 32) == 0, "Queen reaches battle row");
        check(StoryBossEntrance.offsetY(40, 0, 84, 80) == -164, "Commander starts off-screen");
        check(StoryBossEntrance.offsetY(40, 300, 84, 80) == -164, "initial anticipation beat");
        check(StoryBossEntrance.offsetY(40, 1000, 84, 80) > -164, "Commander descends");
        check(StoryBossEntrance.offsetY(40, 2450, 84, 80) == 0, "Commander settles before warning ends");
        check(StoryBossEntrance.offsetY(40, 3000, 84, 80) == 0, "no jump when combat starts");
        for (int level : new int[] {20, 40}) {
            int last = Integer.MIN_VALUE;
            for (int t = -100; t <= 3500; t += 25) {
                int offset = StoryBossEntrance.offsetY(level, t, 84, 80);
                check(offset >= last && offset <= 0, "monotonic descent and no overshoot");
                last = offset;
            }
        }
        check(StoryBossEntrance.shakeX(40, 2449) == 0, "no early shake");
        check(StoryBossEntrance.shakeX(40, 2450) == 4, "arrival shake");
        check(StoryBossEntrance.shakeY(40, 2450) == -3, "arrival vertical shake");
        check(StoryBossEntrance.shakeX(40, 2900) == 0, "shake ends before combat");
        check(StoryBossEntrance.shakeX(20, 2450) == 0, "Queen no extra shake");

        BufferedImage img = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(Color.BLUE);
            g.fillRect(0, 0, 448, 520);
            g.translate(2, 3); // existing world shake
            g.setClip(new Rectangle(0, 0, 440, 510));
            AffineTransform before = g.getTransform();
            Rectangle clip = g.getClipBounds();
            Runnable body = () -> { g.setColor(Color.WHITE); g.fillRect(200, 100, 48, 32); };
            StoryBossEntrance.draw(g, 20, 1000, 448, 520, 200, 100, 48, 32, body);
            check(img.getRGB(225, 75) == Color.BLUE.getRGB(), "HUD clipping");
            check(img.getRGB(225, 90) == Color.WHITE.getRGB(), "actual sprite translated into field");
            check(img.getRGB(225, 116) == Color.BLUE.getRGB(), "sprite not drawn twice at original row");
            check(before.equals(g.getTransform()), "world transform restored");
            check(clip.equals(g.getClipBounds()), "clip restored");
            check(g.getColor().equals(Color.BLUE), "paint restored");
            StoryBossEntrance.draw(g, 40, 2450, 448, 520, 152, 84, 144, 80,
                    () -> { g.setColor(Color.RED); g.fillRect(152, 84, 144, 80); });
            check(img.getRGB(225, 110) == Color.RED.getRGB(), "Commander uses normal destination");
            check(before.equals(g.getTransform()) && clip.equals(g.getClipBounds()), "Commander state restored");
        } finally { g.dispose(); }
        System.out.println("StoryBossEntranceTest: " + checks + " checks passed");
    }
}
