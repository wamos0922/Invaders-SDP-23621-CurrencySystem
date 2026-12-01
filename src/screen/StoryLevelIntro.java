package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** GOG-101: A short, non-blocking visual introduction for normal Story levels. */
public final class StoryLevelIntro {
    public static final int COUNTDOWN_MS = 3000;
    static final int FADE_MS = 350;
    static final int GO_MS = 400;

    private StoryLevelIntro() { }

    static boolean isEnabled(boolean story, boolean boss) {
        return story && !boss;
    }

    static boolean combatReady(long elapsed) {
        return elapsed >= COUNTDOWN_MS;
    }

    static boolean isVisible(long elapsed) {
        return elapsed < COUNTDOWN_MS + GO_MS;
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
        if (!isVisible(elapsed)) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int fade = fadeAlpha(elapsed);
            if (fade > 0) {
                g.setColor(new Color(0, 0, 0, fade));
                g.fillRect(0, 0, width, height);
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

    private static void centered(Graphics2D g, String text, int width, int baseline) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (width - metrics.stringWidth(text)) / 2, baseline);
    }
}
