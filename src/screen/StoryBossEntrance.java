package screen;

import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;

/** GOG-101: presentation-only entrances for the two previously hidden Story bosses. */
final class StoryBossEntrance {
    private static final int QUEEN_MS = 2000;
    private static final int COMMANDER_MS = 3000;
    private static final int DESCENT_START = 300;
    private static final int ARRIVAL = 2450;
    private static final int IMPACT_MS = 450;
    private static final int FIELD_TOP = 80;

    private StoryBossEntrance() { }

    static boolean isActive(boolean story, int level, String warning) {
        return (level == 20 || level == 40)
                && BossWarningOverlay.isIncoming(story, level, warning);
    }

    /** Queen uses the same quadratic ease-out as the Warship and Dreadnought. */
    static int offsetY(int level, long elapsed, int targetY, int bossHeight) {
        double p;
        if (level == 20) {
            p = clamp(elapsed / (double) QUEEN_MS);
            p = 1.0 - (1.0 - p) * (1.0 - p);
        } else if (level == 40) {
            p = clamp((elapsed - DESCENT_START) / (double) (ARRIVAL - DESCENT_START));
            // The larger Commander builds momentum, then brakes to a halt.
            p = p * p * (3.0 - 2.0 * p);
        } else {
            return 0;
        }
        return (int) Math.round((-bossHeight - targetY) * (1.0 - p));
    }

    /** Short, decaying world shake at the Commander's arrival; HUD stays still. */
    static int shakeX(int level, long elapsed) {
        return shake(level, elapsed, 0, 4);
    }

    static int shakeY(int level, long elapsed) {
        return shake(level, elapsed, 1, 3);
    }

    private static int shake(int level, long elapsed, int phase, int amplitude) {
        long t = elapsed - ARRIVAL;
        if (level != 40 || t < 0 || t >= IMPACT_MS) return 0;
        double envelope = 1.0 - t / (double) IMPACT_MS;
        return (int) Math.round(amplitude * envelope * (((t / 45 + phase) % 2 == 0) ? 1 : -1));
    }

    private static double clamp(double p) {
        return Math.max(0.0, Math.min(1.0, p));
    }

    /** Draw the real boss art at a temporary visual offset, never move its hitbox. */
    static void draw(Graphics2D g, int level, long elapsed, int screenWidth, int screenHeight,
                     int bossX, int bossY, int bossWidth, int bossHeight, Runnable drawBody) {
        int offset = offsetY(level, elapsed, bossY, bossHeight);
        AffineTransform transform = g.getTransform();
        Shape clip = g.getClip();
        Composite composite = g.getComposite();
        Paint paint = g.getPaint();
        try {
            // Incoming art cannot paint over the score, lives or boss health bar.
            g.clipRect(0, FIELD_TOP, screenWidth, Math.max(0, screenHeight - FIELD_TOP));
            if (level == 40) {
                Graphics2D fx = (Graphics2D) g.create();
                try {
                    commanderField(fx, elapsed, bossX, bossY, bossWidth, bossHeight, offset);
                } finally {
                    fx.dispose();
                }
            }
            g.translate(0, offset);
            drawBody.run();
        } finally {
            // drawBody uses the same back buffer as the rest of GameScreen.
            g.setTransform(transform);
            g.setClip(clip);
            g.setComposite(composite);
            g.setPaint(paint);
        }
    }

    /** Pixel streaks and a restrained red energy pulse; purely decorative. */
    private static void commanderField(Graphics2D g, long elapsed, int x, int y,
                                       int w, int h, int offset) {
        long t = Math.max(0, Math.min(COMMANDER_MS, elapsed));
        int cx = x + w / 2;
        int bodyBottom = y + offset + h;
        if (t < ARRIVAL) {
            int strength = (int) (35 + 35 * clamp(t / 700.0));
            int beamBottom = Math.max(FIELD_TOP, Math.min(y + h, bodyBottom + 20));
            // The signal builds as the ship approaches from above the HUD.
            g.setColor(new Color(155, 20, 38, strength));
            g.fillRect(cx - w / 2 - 10, FIELD_TOP, 3, beamBottom - FIELD_TOP);
            g.fillRect(cx + w / 2 + 7, FIELD_TOP, 3, beamBottom - FIELD_TOP);
            g.setColor(new Color(255, 65, 80, strength));
            for (int i = 0; i < 10; i++) {
                int px = x + (i * 37 % Math.max(1, w));
                int py = bodyBottom - 16 - (int) ((t / 13 + i * 19) % 45);
                g.fillRect(px, py, 2, 6 + i % 3 * 3);
            }
        } else if (t < ARRIVAL + IMPACT_MS) {
            double p = (t - ARRIVAL) / (double) IMPACT_MS;
            int radius = (int) (w / 2.0 + 16 + 38 * p);
            int alpha = (int) (125 * (1.0 - p));
            int py = y + h / 2;
            g.setColor(new Color(255, 70, 85, alpha));
            // Expanding square-corner brackets, not an attack or projectile.
            int left = cx - radius, right = cx + radius;
            int top = py - h / 2 - 7, bottom = py + h / 2 + 7;
            for (int xx : new int[] {left, right}) {
                int direction = xx == left ? 1 : -1;
                g.fillRect(xx, top, 2, 12);
                g.fillRect(xx, bottom - 10, 2, 12);
                g.fillRect(xx + (direction < 0 ? -10 : 0), top, 12, 2);
                g.fillRect(xx + (direction < 0 ? -10 : 0), bottom, 12, 2);
            }
        }
    }
}
