package screen;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/** GOG-101: visual-only signal corruption behind the Story Superweapon fight. */
final class SuperweaponInterference {
    private SuperweaponInterference() { }

    // All timings use the fight clock (60 fps), not wall-clock time or combat RNG.
    static int period(boolean phaseTwo, boolean megaCharge) {
        return megaCharge ? 72 : phaseTwo ? 90 : 120;
    }

    static int burstFrames(boolean phaseTwo, boolean megaCharge) {
        return megaCharge ? 48 : phaseTwo ? 42 : 36;
    }

    static boolean isBurst(int frame, boolean phaseTwo, boolean megaCharge) {
        return frame >= 0 && frame % period(phaseTwo, megaCharge)
                < burstFrames(phaseTwo, megaCharge);
    }

    /** Called after the background and before drawing the boss and every attack. */
    static void draw(Graphics2D target, int width, int height, int frame,
                     boolean phaseTwo, boolean megaCharge) {
        final int top = 84, bottom = height - 48;
        if (frame < 0 || width < 80 || bottom <= top + 8) return;
        Graphics2D g = (Graphics2D) target.create();
        try {
            g.clipRect(0, top, width, bottom - top);
            int strength = megaCharge ? 2 : phaseTwo ? 1 : 0;
            // Visible even on a nearly black space background.
            g.setColor(new Color(0, 0, 0, 48 + strength * 12));
            for (int y = top; y < bottom; y += 3) g.fillRect(0, y, width, 1);
            int rail = 6 + strength * 3;
            g.setColor(new Color(190, 15, 45, 90 + strength * 25));
            g.fillRect(0, top, rail, bottom - top);
            g.fillRect(width - rail, top, rail, bottom - top);
            g.setColor(new Color(225, 35, 65, 125 + strength * 20));
            g.fillRect(rail, top, 2, bottom - top);
            g.fillRect(width - rail - 2, top, 2, bottom - top);
            if (!isBurst(frame, phaseTwo, megaCharge)) return;

            // Hold each corruption pattern for 12 frames; no full-screen flash.
            int sample = frame / 12;
            Random rng = new Random(0x105101L + 7919L * sample);
            int count = 6 + strength * 2;
            int maxShift = 24 + strength * 10;
            int minShift = 12 + strength * 4;
            for (int i = 0; i < count; i++) {
                int h = Math.min(bottom - top, 7 + rng.nextInt(10 + strength * 3));
                int y = top + rng.nextInt(bottom - top - h + 1);
                int dx = minShift + rng.nextInt(maxShift - minShift + 1);
                if (rng.nextBoolean()) dx = -dx;
                int sourceX = dx < 0 ? -dx : 0;
                g.copyArea(sourceX, y, width - Math.abs(dx), h, dx, 0);
                // Broad tinted bands stay visible even if the backdrop is dark.
                boolean red = (i & 1) == 0;
                g.setColor(red ? new Color(155, 12, 40, 95 + strength * 22)
                        : new Color(15, 115, 135, 85 + strength * 22));
                g.fillRect(0, y, width, h);
                g.setColor(new Color(255, 45, 80, 155 + strength * 25));
                g.fillRect(0, y, width, 2);
                g.setColor(new Color(40, 220, 245, 140 + strength * 25));
                g.fillRect(0, y + h - 2, width, 2);
            }
            // Larger broken pixel blocks, weighted toward the outer field.
            int edge = Math.min(88, width / 3);
            for (int i = 0; i < 22 + strength * 9; i++) {
                int w = 6 + rng.nextInt(Math.min(34, edge - 6));
                int x = rng.nextInt(edge - w + 1);
                if (rng.nextBoolean()) x = width - w - x;
                int h = Math.min(bottom - top, 3 + rng.nextInt(6 + strength * 2));
                int y = top + rng.nextInt(bottom - top - h + 1);
                g.setColor(i % 3 == 0 ? new Color(45, 215, 235, 150 + strength * 25)
                        : new Color(235, 35, 65, 160 + strength * 25));
                g.fillRect(x, y, w, h);
            }
        } finally {
            g.dispose();
        }
    }
}
