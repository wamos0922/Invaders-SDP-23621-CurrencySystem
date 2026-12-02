package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;

/** GOG-101: pixel-HUD warning for the existing Story boss entrances. */
public final class BossWarningOverlay {
    private static final String INCOMING = "WARNING: BOSS INCOMING";
    private static final String FINAL_HINT = "DON'T DRAG THIS FIGHT";
    /**
     * Endless (GOG-138): on a boss wave the first part of the wave-start
     * countdown is this warning, as long as the story warning lasts.
     */
    public static final int ENDLESS_WARNING_MILLIS = 2000;
    /** Endless: the screen keeps shaking this long after the warning starts. */
    public static final int ENDLESS_SHAKE_MILLIS = 200;
    private BossWarningOverlay() { }

    /**
     * @param endless True in an endless run.
     * @param bossWave True if the wave is a boss wave.
     * @param countdownElapsed Time since the wave's countdown started.
     * @return True while the endless boss warning shows (GOG-138).
     */
    public static boolean isEndlessWarning(boolean endless, boolean bossWave,
                                           long countdownElapsed) {
        return endless && bossWave && countdownElapsed >= 0
                && countdownElapsed < ENDLESS_WARNING_MILLIS;
    }

    public static boolean isIncoming(boolean story, int level, String text) {
        if (!story || text == null || bossName(level) == null) return false;
        return level == 40 ? text.equals(INCOMING + "\n" + FINAL_HINT)
                : text.equals(INCOMING);
    }

    public static String bossName(int level) {
        switch (level) {
            case 10: return "AI WARSHIP";
            case 20: return "TEMPEST QUEEN";
            case 30: return "RING DREADNOUGHT";
            case 40: return "AI COMMANDER";
            default: return null;
        }
    }

    /** Uses the existing boss warning window; never delays combat. */
    public static void draw(Graphics2D target, Font pixelFont, int width, int height,
                            int level, long elapsedMillis) {
        String name = bossName(level);
        if (name == null) return;
        drawPanel(target, pixelFont, width, height, name, level == 40, elapsedMillis);
    }

    /**
     * The same warning panel for a boss given by name: endless picks its
     * bosses at random, so the level doesn't say which boss it is (GOG-138).
     */
    public static void drawBoss(Graphics2D target, Font pixelFont, int width, int height,
                                String name, long elapsedMillis) {
        if (name == null) return;
        drawPanel(target, pixelFont, width, height, name, false, elapsedMillis);
    }

    private static void drawPanel(Graphics2D target, Font pixelFont, int width, int height,
                                  String name, boolean finale, long elapsedMillis) {
        if (width < 140 || height < 180) return;
        int duration = finale ? 3000 : 2000;
        long elapsed = Math.max(0, Math.min(duration, elapsedMillis));
        int panelW = Math.min(width - 32, finale ? 408 : 368);
        int panelH = finale ? 148 : 104;
        int x = (width - panelW) / 2, y = (height - panelH) / 2;
        int cut = 12;
        // A gentle pulse instead of flashing the entire screen on and off.
        double pulse = (1.0 + Math.sin(elapsed * Math.PI / 650.0)) / 2.0;
        Color red = new Color(255, 55 + (int) (45 * pulse), 60);
        Graphics2D g = (Graphics2D) target.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            if (finale) {
                // Keep the HUD and player area clear; dim only the central field.
                g.setColor(new Color(15, 0, 4, 70));
                g.fillRect(0, 92, width, Math.max(0, height - 182));
                g.setColor(new Color(150, 18, 32, 140));
                g.fillRect(0, 92, 3, Math.max(0, height - 182));
                g.fillRect(width - 3, 92, 3, Math.max(0, height - 182));
            }
            Polygon panel = new Polygon(
                    new int[] {x+cut,x+panelW-cut,x+panelW,x+panelW,x+panelW-cut,x+cut,x,x},
                    new int[] {y,y,y+cut,y+panelH-cut,y+panelH,y+panelH,y+panelH-cut,y+cut}, 8);
            g.setColor(new Color(8, 7, 13, 224));
            g.fillPolygon(panel);
            g.setColor(red);
            g.drawPolygon(panel);
            // Scrolling hazard blocks, clipped to the edge rails.
            rail(g, x+cut, y+5, panelW-2*cut, elapsed, red);
            rail(g, x+cut, y+panelH-9, panelW-2*cut, elapsed, red);
            centered(g, pixelFont, "WARNING", width/2, y+27, 13, panelW-22, red);
            centered(g, pixelFont, finale ? "FINAL BOSS INCOMING" : "BOSS INCOMING",
                    width/2, y+53, finale ? 25 : 24, panelW-22, Color.WHITE);
            centered(g, pixelFont, name, width/2, y+76, 15, panelW-22, red);
            if (finale) {
                centered(g, pixelFont, "THREAT LEVEL: CRITICAL", width/2, y+96,
                        12, panelW-22, red);
                centered(g, pixelFont, FINAL_HINT, width/2, y+116,
                        12, panelW-22, Color.WHITE);
            }
            // Thin segmented signal bar fills with the original entrance timer.
            int barY = y + panelH - 19, barW = panelW - 48;
            int filled = (int) (12 * elapsed / duration);
            for (int i = 0; i < 12; i++) {
                int left = x+24+i*barW/12, right=x+24+(i+1)*barW/12;
                g.setColor(i < filled ? red : new Color(77, 29, 39));
                g.fillRect(left, barY, Math.max(1, right-left-2), 4);
            }
        } finally {
            g.dispose();
        }
    }

    private static void rail(Graphics2D g, int x, int y, int w, long elapsed, Color red) {
        Graphics2D strip = (Graphics2D) g.create(x, y, w, 4);
        try {
            strip.setColor(new Color(60, 17, 25));
            strip.fillRect(0, 0, w, 4);
            strip.setColor(red);
            int offset = (int) (elapsed / 45 % 16);
            for (int i = -16+offset; i < w; i += 16) strip.fillRect(i, 0, 8, 4);
        } finally { strip.dispose(); }
    }

    private static void centered(Graphics2D g, Font font, String text, int cx,
                                 int baseline, int size, int maxWidth, Color color) {
        Font f = font.deriveFont(Font.BOLD, (float) size);
        FontMetrics m = g.getFontMetrics(f);
        while (m.stringWidth(text) > maxWidth && size > 7) {
            f = font.deriveFont(Font.BOLD, (float) --size);
            m = g.getFontMetrics(f);
        }
        g.setFont(f);
        g.setColor(color);
        g.drawString(text, cx-m.stringWidth(text)/2, baseline);
    }
}
