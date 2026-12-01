package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** GOG-101: A short, non-blocking visual introduction for all Story levels. */
public final class StoryLevelIntro {
    public static final int COUNTDOWN_MS = 3000;
    static final int FADE_MS = 350;
    static final int GO_MS = 400;

    private StoryLevelIntro() { }

    static boolean isEnabled(boolean story) {
        return story;
    }

    static boolean combatReady(long elapsed) {
        return elapsed >= COUNTDOWN_MS;
    }

    static boolean isVisible(long elapsed) {
        return elapsed < COUNTDOWN_MS + GO_MS;
    }

    /** Bosses hand off directly to their incoming warning, with no overlapping GO. */
    static boolean isVisible(long elapsed, boolean boss) {
        return boss ? !combatReady(elapsed) : isVisible(elapsed);
    }

    static String label(long elapsed) {
        if (!isVisible(elapsed)) return "";
        if (combatReady(elapsed)) return "GO!";
        return Integer.toString(3 - (int) (Math.max(0L, elapsed) / 1000L));
    }

    static int fadeAlpha(long elapsed) {
        return (int) (255 * Math.max(0L, FADE_MS - Math.max(0L, elapsed)) / FADE_MS);
    }

    static void draw(Graphics2D graphics, Font pixelFont, int width, int height,
                     int level, long elapsed) {
        String bossName = BossWarningOverlay.bossName(level);
        if (!isVisible(elapsed, bossName != null)) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int fade = fadeAlpha(elapsed);
            if (fade > 0) {
                g.setColor(new Color(0, 0, 0, fade));
                g.fillRect(0, 0, width, height);
            }
            if (bossName != null) {
                drawBoss(g, pixelFont, width, height, level, bossName, elapsed);
                return;
            }
            int center = height / 2;
            boolean go = combatReady(elapsed);
            if (!go) {
                // A subtle translucent band leaves the actual battlefield visible.
                g.setColor(new Color(0, 0, 0, 150));
                g.fillRect(0, center - 51, width, 102);
                g.setColor(new Color(100, 180, 150, 130));
                g.drawLine(width / 5, center - 51, width * 4 / 5, center - 51);
                g.drawLine(width / 5, center + 51, width * 4 / 5, center + 51);
                g.setFont(pixelFont.deriveFont(15f));
                g.setColor(new Color(215, 235, 229));
                centered(g, "LEVEL " + level, width, center - 26);
            }
            // Each number gives a short size pulse; GO appears over active gameplay.
            long phase = go ? elapsed - COUNTDOWN_MS : Math.max(0L, elapsed) % 1000L;
            float size = (go ? 36f : 44f) + 8f * (1f - Math.min(1f, phase / 180f));
            g.setFont(pixelFont.deriveFont(size));
            String text = label(elapsed);
            int baseline = center + (go ? 12 : 26);
            g.setColor(new Color(0, 0, 0, 210));
            centered(g, text, width, baseline + 2);
            g.setColor(go ? new Color(108, 255, 142) : Color.WHITE);
            centered(g, text, width, baseline);
        } finally {
            g.dispose();
        }
    }

    /** Compact red-alert countdown, followed by the existing entrance banner. */
    private static void drawBoss(Graphics2D g, Font font, int width, int height,
                                 int level, String name, long elapsed) {
        boolean finale = level == 40;
        int cx = width / 2, cy = height / 2;
        int w = Math.min(width - 24, finale ? 392 : 352);
        int h = finale ? 156 : 132;
        if (w < 80 || height < h + 16) return;
        int x = cx - w / 2, y = cy - h / 2;
        // Slow red pulse, not a rapid full-screen flash. Keep the HUD clear.
        long time = Math.max(0L, elapsed);
        float pulse = (float) ((1.0 + Math.sin(time * Math.PI / 700.0)) / 2.0);
        Color red = new Color(255, 54 + (int) (45 * pulse), 65);
        if (finale) {
            g.setColor(new Color(40, 0, 8, 70));
            g.fillRect(0, 92, width, Math.max(0, height - 182));
            g.setColor(new Color(190, 22, 39, 145));
            g.fillRect(0, 92, 3, Math.max(0, height - 182));
            g.fillRect(width - 3, 92, 3, Math.max(0, height - 182));
        }
        int cut = 12;
        java.awt.Polygon frame = new java.awt.Polygon(
                new int[] {x+cut,x+w-cut,x+w,x+w,x+w-cut,x+cut,x,x},
                new int[] {y,y,y+cut,y+h-cut,y+h,y+h,y+h-cut,y+cut}, 8);
        g.setColor(new Color(10, 4, 10, 222));
        g.fillPolygon(frame);
        g.setColor(red);
        g.drawPolygon(frame);
        // Pixel hazard rails use the same visual language as BossWarningOverlay.
        for (int i = x+cut; i+6 <= x+w-cut; i += 12) {
            g.fillRect(i, y+5, 6, 3);
            g.fillRect(i, y+h-8, 6, 3);
        }
        g.setFont(font.deriveFont(12f));
        centered(g, finale ? "LEVEL 40 / RED ALERT" : "LEVEL " + level + " / BOSS STAGE", width, y+23);
        g.setFont(font.deriveFont(finale ? 21f : 17f));
        g.setColor(Color.WHITE);
        centered(g, name, width, y+46);
        long phase = time % 1000L;
        g.setFont(font.deriveFont(44f + 8f * (1f-Math.min(1f, phase/180f))));
        g.setColor(red);
        centered(g, label(elapsed), width, y+96);
        g.setFont(font.deriveFont(11f));
        g.setColor(Color.WHITE);
        centered(g, finale ? "THREAT LEVEL: CRITICAL" : "PREPARE FOR COMBAT", width, y+114);
        if (finale) {
            g.setColor(red);
            g.setFont(font.deriveFont(10f));
            centered(g, "FINAL ENCOUNTER", width, y+135);
        }
    }

    private static void centered(Graphics2D g, String text, int width, int baseline) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (width - metrics.stringWidth(text)) / 2, baseline);
    }
}
