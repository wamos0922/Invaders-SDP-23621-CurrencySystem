package engine;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import entity.AICommander;
import entity.AIWarship;
import entity.Boss;
import entity.RingDreadnought;
import entity.ShardSpaceBoss;
import entity.TempestQueen;

/** GOG-98: presentation only; no combat state or health values are changed. */
public final class CombatHealthHud {
    private static final Color PANEL = new Color(9, 15, 25, 235);
    private static final Color EDGE = new Color(65, 83, 98);
    private static final Color EMPTY = new Color(36, 43, 54);
    private static final Color RED = new Color(235, 65, 76);
    private static final Color PHASE_TWO = new Color(255, 108, 63);
    private static final Color ICE = new Color(175, 222, 245);
    private static final Color GREEN = new Color(107, 233, 154);
    private static final Color LOCKED = new Color(120, 89, 161);
    private static final long EFFECT_MS = 420;
    private static final String[] HEART = {
        ".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."
    };

    public enum Change { NONE, DAMAGE, HEAL, PHASE }

    /** Owned by a single encounter; first observation and restart are silent. */
    public static final class Pulse {
        private double value, previous;
        private int phase, peak;
        private long changedAt;
        private boolean initialized;
        private Boss encounter;
        private Change change = Change.NONE;

        public void reset() {
            initialized = false; change = Change.NONE; peak = 0; encounter = null;
        }

        /** Identity, not boss type or HP, distinguishes successive encounters. */
        private void beginBoss(Boss boss) {
            if (encounter != boss) {
                reset();
                encounter = boss;
            }
        }

        public Change observe(double current, int currentPhase, long now) {
            if (!initialized || now < changedAt) {
                initialized = true; value = previous = current; phase = currentPhase;
                peak = (int) Math.ceil(current); changedAt = now; change = Change.NONE;
                return Change.NONE;
            }
            Change event = currentPhase != phase && phase > 0 && currentPhase > 0
                    ? Change.PHASE : current < value ? Change.DAMAGE
                    : current > value ? Change.HEAL : Change.NONE;
            if (event != Change.NONE) {
                previous = value; changedAt = now; change = event;
            }
            value = current; phase = currentPhase;
            peak = Math.max(peak, (int) Math.ceil(current));
            return event;
        }

        double intensity(long now) {
            return change == Change.NONE ? 0 : Math.max(0, Math.min(1,
                    1 - (now - changedAt) / (double) EFFECT_MS));
        }

        double trail(long now) {
            return change == Change.DAMAGE || change == Change.PHASE
                    ? value + Math.max(0, previous - value) * intensity(now) : value;
        }
    }

    private CombatHealthHud() { }

    public static int filledWidth(double hp, double max, int width) {
        if (hp <= 0 || max <= 0 || width <= 0) return 0;
        return (int) Math.ceil(width * Math.min(1, hp / max));
    }

    private static Graphics2D pixelGraphics(Graphics2D target, Font font) {
        Graphics2D g = (Graphics2D) target.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setFont(font.deriveFont(10f));
        return g;
    }

    private static void label(Graphics2D g, String text, int x, int y, int available, Color color) {
        if (available <= 0) return;
        Font original = g.getFont();
        int w = g.getFontMetrics().stringWidth(text);
        if (w > available) g.setFont(original.deriveFont(original.getSize2D() * available / w));
        g.setColor(color); g.drawString(text, x, y); g.setFont(original);
    }

    private static void right(Graphics2D g, String text, int x, int y, int available, Color color) {
        int w = Math.min(available, g.getFontMetrics().stringWidth(text));
        label(g, text, x - w, y, available, color);
    }

    private static void panel(Graphics2D g, int x, int y, int w, int h, Color border) {
        g.setColor(PANEL); g.fillRect(x, y, w, h);
        g.setColor(border); g.drawRect(x, y, w - 1, h - 1);
    }

    private static Color blend(Color from, Color to, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) (from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) (from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }

    private static void heart(Graphics2D g, int x, int y, Color color, boolean full) {
        g.setColor(color);
        for (int row = 0; row < HEART.length; row++)
            for (int col = 0; col < HEART[row].length(); col++)
                if (HEART[row].charAt(col) == '#') g.fillRect(x + col * 2, y + row * 2, 2, 2);
        if (full) {
            g.setColor(blend(color, Color.WHITE, .45));
            g.fillRect(x + 2, y + 2, 4, 2);
        }
    }

    /** Top-left only. Locked reserve hearts are dimmed during vulnerability. */
    public static void drawLives(Graphics2D target, Font font, int width, int active,
            int actual, String status, Pulse pulse, long now) {
        actual = Math.max(0, actual); active = Math.max(0, Math.min(active, actual));
        pulse.observe(actual, 0, now);
        Graphics2D g = pixelGraphics(target, font);
        try {
            int w = Math.min(140, width / 3 - 6);
            if (w < 44) return;
            int slots = Math.max(3, Math.min(5, pulse.peak));
            int fit = Math.min(slots, Math.max(1, (w - 30) / 17));
            Color border = active == 1 ? RED : EDGE;
            double flash = pulse.intensity(now);
            if (pulse.change == Change.HEAL) border = blend(border, GREEN, flash);
            if (pulse.change == Change.DAMAGE) border = blend(border, RED, flash);
            panel(g, 5, 3, w, 34, border);
            String title = !status.isEmpty() ? status : active == 1 ? "CRITICAL" : "LIVES";
            label(g, title, 12, 15, w - 12, !status.isEmpty() ? ICE : active <= 1 ? RED : Color.WHITE);
            for (int i = 0; i < fit; i++) {
                Color c = i < active ? RED : i < actual ? LOCKED : EMPTY;
                if (i < active && pulse.change == Change.HEAL) c = blend(c, GREEN, flash * .75);
                if (i >= actual && i < pulse.previous && pulse.change == Change.DAMAGE)
                    c = blend(c, Color.WHITE, flash * .8);
                heart(g, 12 + 17 * i, 21, c, i < active);
            }
            if (actual > fit) right(g, "+" + (actual - fit), 5 + w - 5, 32,
                    w - 12 - fit * 17, active < actual ? LOCKED : Color.WHITE);
        } finally { g.dispose(); }
    }

    private static void bar(Graphics2D g, int x, int y, int w, int h, double max,
            Pulse p, Color color, boolean protectedState, long now) {
        g.setColor(EMPTY); g.fillRect(x, y, w, h);
        g.setColor(EDGE); g.drawRect(x, y, w - 1, h - 1);
        int inner = Math.max(0, w - 2);
        int fill = filledWidth(p.value, max, inner);
        int trail = filledWidth(p.trail(now), max, inner);
        if (trail > fill) {
            g.setColor(blend(EMPTY, Color.WHITE, .65 * p.intensity(now)));
            g.fillRect(x + 1, y + 1, trail, h - 2);
        }
        if (p.change == Change.HEAL) color = blend(color, GREEN, p.intensity(now) * .85);
        if (p.change == Change.PHASE) color = blend(color, Color.WHITE, p.intensity(now) * .7);
        if (fill > 0) {
            g.setColor(color); g.fillRect(x + 1, y + 1, fill, h - 2);
            g.setColor(blend(color, Color.WHITE, .25)); g.fillRect(x + 1, y + 1, fill, 1);
            if (protectedState) {
                g.setColor(new Color(235, 250, 255, 110));
                for (int i = 0; i < fill; i += 5) g.drawLine(x + 1 + i, y + 1,
                        x + 1 + Math.min(fill - 1, i + 2), y + h - 2);
            }
        }
    }

    /** Reads actual boss phase/protection state, not a guessed HP threshold. */
    public static Change drawBoss(Graphics2D target, Font font, int width, int top,
            Boss boss, Pulse pulse, long now) {
        if (boss == null || boss.isDestroyed()) {
            pulse.reset();
            return Change.NONE;
        }
        pulse.beginBoss(boss);
        String name = "BOSS", status = "";
        int phase = 0;
        Color color = RED;
        boolean protectedState = false;
        if (boss instanceof AIWarship b) {
            name = "AI WARSHIP"; phase = b.isPhase2() ? 2 : 1; color = new Color(54, 161, 213);
            protectedState = b.isInvincible(); status = b.isIntro() ? "INCOMING" : protectedState ? "DRONES ACTIVE" : "";
        } else if (boss instanceof TempestQueen b) {
            name = "TEMPEST QUEEN"; phase = b.isPhase2() ? 2 : 1; color = new Color(55, 202, 201);
            protectedState = !b.isShieldOpen(); status = b.isIntro() ? "INCOMING" : protectedState ? "SHIELDED" : "EXPOSED";
        } else if (boss instanceof RingDreadnought b) {
            name = "RING DREADNOUGHT"; phase = b.isPhase2() ? 2 : 1; color = new Color(222, 178, 65);
            status = b.isIntro() ? "INCOMING" : b.isSwooping() ? "SWOOP" : "";
        } else if (boss instanceof AICommander b) {
            name = "AI COMMANDER"; phase = b.isPhase2() ? 2 : 1; color = new Color(164, 122, 233);
            status = b.isIntro() ? "INCOMING" : !b.isVisible() ? "CLOAKED" : "";
        } else if (boss instanceof ShardSpaceBoss b && b.hasPhase2()) {
            phase = b.isPhase2() ? 2 : 1;
        }
        if (phase == 2) color = PHASE_TWO;
        Change event = pulse.observe(boss.getHp(), phase, now);
        Graphics2D g = pixelGraphics(target, font);
        try {
            int w = Math.min(342, width - 16), x = (width - w) / 2;
            if (w < 60) return event;
            Color border = pulse.change == Change.PHASE ? blend(color, Color.WHITE, pulse.intensity(now)) : color;
            panel(g, x, top, w, 22, border);
            String phaseLabel = phase == 0 ? "" : "PHASE " + (phase == 1 ? "I" : "II");
            if (!status.isEmpty()) phaseLabel += (phaseLabel.isEmpty() ? "" : " / ") + status;
            label(g, name, x + 5, top + 9, w * 47 / 100, color);
            right(g, phaseLabel, x + w - 5, top + 9, w * 50 / 100 - 5, protectedState ? ICE : Color.WHITE);
            bar(g, x + 5, top + 12, w - 10, 7, boss.getMaxHp(), pulse, color, protectedState, now);
        } finally { g.dispose(); }
        return event;
    }

    /** One continuous, layered, unnumbered meter within y=61..82. */
    public static Change drawSuperweapon(Graphics2D target, Font font, int width,
            double shield, double maxShield, double hull, double maxHull, boolean phaseTwo,
            boolean reflecting, Pulse shieldPulse, Pulse hullPulse, long now) {
        Change shieldEvent = shieldPulse.observe(shield, 0, now);
        Change hullEvent = hullPulse.observe(hull, phaseTwo ? 2 : 1, now);
        Graphics2D g = pixelGraphics(target, font);
        try {
            int w = Math.min(420, width - 12), x = (width - w) / 2;
            if (w < 80) return hullEvent;
            Color border = hullPulse.change == Change.PHASE
                    ? blend(RED, Color.WHITE, hullPulse.intensity(now)) : RED;
            panel(g, x, 61, w, 22, border);
            int left = x + 5, meterWidth = w - 10;
            label(g, "SUPERWEAPON", left, 70, w / 2 - 5, RED);
            right(g, (phaseTwo ? "PHASE II / HULL" : "PHASE I / SHIELD")
                    + (reflecting ? " / REFLECT" : ""),
                    x + w - 5, 70, w / 2 - 5, phaseTwo ? RED : Color.WHITE);
            bar(g, left, 73, meterWidth, 7, maxHull, hullPulse, RED, reflecting, now);
            // Same scale width, independent health fractions: white covers red, never clears it.
            int inner = meterWidth - 2;
            int fill = filledWidth(shieldPulse.value, maxShield, inner);
            int trail = filledWidth(shieldPulse.trail(now), maxShield, inner);
            if (trail > fill) {
                g.setColor(new Color(255, 255, 255, (int) (110 * shieldPulse.intensity(now))));
                g.fillRect(left + 1 + fill, 74, trail - fill, 5);
            }
            if (fill > 0) {
                Color white = new Color(235, 245, 255);
                if (shieldPulse.change == Change.HEAL)
                    white = blend(white, GREEN, shieldPulse.intensity(now) * .85);
                g.setColor(white); g.fillRect(left + 1, 74, fill, 5);
                g.setColor(Color.WHITE); g.fillRect(left + 1, 74, fill, 1);
                if (reflecting) {
                    g.setColor(LOCKED);
                    for (int i = 0; i < fill; i += 5)
                        g.drawLine(left + 1 + i, 75, left + 1 + Math.min(fill - 1, i + 2), 78);
                }
            }
        } finally { g.dispose(); }
        return hullEvent == Change.PHASE ? hullEvent
                : shieldEvent == Change.HEAL || hullEvent == Change.HEAL ? Change.HEAL
                : hullEvent != Change.NONE ? hullEvent : shieldEvent;
    }
}
