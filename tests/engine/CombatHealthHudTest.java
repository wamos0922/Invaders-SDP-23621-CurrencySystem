package engine;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import entity.Boss;
import engine.CombatHealthHud.Change;
import engine.CombatHealthHud.Pulse;

/** GOG-98: visual-only feedback, accurate fills and reserved HUD bounds. */
public final class CombatHealthHudTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        Pulse p = new Pulse();
        check(p.observe(15, 1, 0) == Change.NONE, "initial state is silent");
        check(p.observe(12, 1, 100) == Change.DAMAGE, "damage event");
        check(p.trail(100) == 15 && p.trail(520) == 12, "damage trail decays");
        check(p.observe(12, 1, 110) == Change.NONE, "no repeated event");
        check(p.observe(14, 1, 200) == Change.HEAL, "healing event");
        check(p.observe(7, 2, 300) == Change.PHASE, "phase beats damage cue");
        check(p.observe(7, 2, 301) == Change.NONE, "phase once only");
        check(p.intensity(300) == 1 && p.intensity(720) == 0, "flash decays");
        p.reset();
        check(p.observe(15, 1, 0) == Change.NONE, "restart silent");
        for (int width : new int[]{80, 160, 200}) {
            for (int hp = 0; hp <= 36; hp++) {
                int fill = CombatHealthHud.filledWidth(hp, 36, width);
                check(fill >= 0 && fill <= width, "fill within bounds");
                if (hp > 0) check(fill >= CombatHealthHud.filledWidth(hp - 1, 36, width), "monotonic fill");
            }
        }
        check(CombatHealthHud.filledWidth(.5, 36, 200) == 3, "fractional HP remains visible");
        check(CombatHealthHud.filledWidth(100, 36, 200) == 200, "clamped maximum");
        check(CombatHealthHud.filledWidth(1, 0, 200) == 0, "invalid maximum");
        Font font = new Font(Font.MONOSPACED, Font.PLAIN, 12);
        for (int width : new int[]{320, 448, 896}) {
            for (int lives : new int[]{0, 1, 2, 3, 4, 5, 6, 20}) {
                BufferedImage img = new BufferedImage(width, 100, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = img.createGraphics();
                CombatHealthHud.drawLives(g, font, width, lives, lives, "", new Pulse(), 0);
                g.dispose();
                check(img.getRGB(5, 3) != 0, "life panel rendered");
                check(outsideClear(img, 5, 3, Math.min(140, width / 3 - 6), 34), "life HUD inside left zone");
            }
            BufferedImage img = new BufferedImage(width, 100, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            Pulse s = new Pulse(), h = new Pulse();
            check(CombatHealthHud.drawSuperweapon(g, font, width, 22, 22, 36, 36, false, false, s, h, 0) == Change.NONE, "initial superweapon");
            check(CombatHealthHud.drawSuperweapon(g, font, width, .5, 22, 35.5, 36, false, false, s, h, 100) == Change.DAMAGE, "fractional shield and hull damage");
            check(CombatHealthHud.drawSuperweapon(g, font, width, 0, 22, 35.5, 36, true, true, s, h, 200) == Change.PHASE, "shield phase transition");
            check(CombatHealthHud.drawSuperweapon(g, font, width, 0, 22, 35.5, 36, true, true, s, h, 201) == Change.NONE, "no repeated phase");
            g.dispose();
            int w = Math.min(420, width - 12);
            check(outsideClear(img, (width-w)/2, 61, w, 22), "superweapon HUD stays above sprite y=84");
        }
        // Inspect the actual shared meter, not merely its bounds.
        BufferedImage layered = new BufferedImage(448, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D lg = layered.createGraphics();
        Pulse ls = new Pulse(), lh = new Pulse();
        CombatHealthHud.drawSuperweapon(lg, font, 448, 11, 22, 36, 36, false, false, ls, lh, 0);
        Color white = new Color(layered.getRGB(50, 76), true);
        Color red = new Color(layered.getRGB(350, 76), true);
        check(white.getRed() > 200 && white.getGreen() > 200, "white shield covers hull on left");
        check(red.getRed() > 200 && red.getGreen() < 100, "red hull visible beyond shield");
        CombatHealthHud.drawSuperweapon(lg, font, 448, 0, 22, 36, 36, true, false, ls, lh, 100);
        CombatHealthHud.drawSuperweapon(lg, font, 448, 0, 22, 18, 36, true, false, ls, lh, 600);
        CombatHealthHud.drawSuperweapon(lg, font, 448, 0, 22, 18, 36, true, false, ls, lh, 1100);
        check(new Color(layered.getRGB(50, 76)).getGreen() < 100, "broken shield exposes red hull");
        check(new Color(layered.getRGB(350, 76)).getRed() < 100, "hull depletion exposes empty track");
        lg.dispose();
        Boss generic = (Boss) Proxy.newProxyInstance(Boss.class.getClassLoader(), new Class<?>[]{Boss.class},
                (obj, method, arguments) -> switch (method.getName()) {
                    case "getHp" -> 5; case "getMaxHp" -> 10; case "isDestroyed" -> false;
                    default -> throw new AssertionError("unexpected boss query: " + method.getName());
                });
        BufferedImage img = new BufferedImage(448, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Color original = Color.MAGENTA; g.setColor(original);
        check(CombatHealthHud.drawBoss(g, font, 448, 61, generic, new Pulse(), 0) == Change.NONE, "generic boss supported");
        check(g.getColor().equals(original), "graphics state preserved");
        check(outsideClear(img, 53, 61, 342, 22), "boss bar stays in HUD row");
        check(CombatHealthHud.drawBoss(g, font, 448, 61, null, new Pulse(), 0) == Change.NONE, "no boss safe");
        // Reuse the real renderer and pulse across different boss instances.
        // No manual reset: the first frame of every encounter must be silent.
        int[] hpA = {15}, hpB = {20};
        boolean[] destroyed = {false};
        Boss a = testBoss(hpA, 15, destroyed), b = testBoss(hpB, 20, new boolean[]{false});
        Pulse reused = new Pulse();
        check(CombatHealthHud.drawBoss(g, font, 448, 61, a, reused, 1000) == Change.NONE, "first boss silent");
        hpA[0] = 4;
        check(CombatHealthHud.drawBoss(g, font, 448, 61, a, reused, 1010) == Change.DAMAGE, "same encounter damage");
        check(reused.trail(1010) == 15, "old encounter damage trail");
        check(CombatHealthHud.drawBoss(g, font, 448, 61, b, reused, 1020) == Change.NONE, "new boss must not heal");
        check(reused.intensity(1020) == 0 && reused.trail(1020) == 20, "new boss has no stale animation");
        hpB[0] = 10;
        check(CombatHealthHud.drawBoss(g, font, 448, 61, b, reused, 1030) == Change.DAMAGE, "new boss tracks damage");
        hpB[0] = 12;
        check(CombatHealthHud.drawBoss(g, font, 448, 61, b, reused, 1040) == Change.HEAL, "real healing still reported");
        check(CombatHealthHud.drawBoss(g, font, 448, 61, null, reused, 1050) == Change.NONE, "empty wave silent");
        check(CombatHealthHud.drawBoss(g, font, 448, 61, a, reused, 1060) == Change.NONE, "boss after empty wave silent");
        destroyed[0] = true;
        check(CombatHealthHud.drawBoss(g, font, 448, 61, a, reused, 1070) == Change.NONE, "destroyed boss silent");
        destroyed[0] = false; hpA[0] = 15;
        check(CombatHealthHud.drawBoss(g, font, 448, 61, a, reused, 1080) == Change.NONE, "reused boss after destruction silent");
        g.dispose();
        System.out.println("CombatHealthHudTest: " + checks + " checks passed");
    }
    private static Boss testBoss(int[] hp, int max, boolean[] destroyed) {
        return (Boss) Proxy.newProxyInstance(Boss.class.getClassLoader(), new Class<?>[]{Boss.class},
                (obj, method, arguments) -> switch (method.getName()) {
                    case "getHp" -> hp[0]; case "getMaxHp" -> max; case "isDestroyed" -> destroyed[0];
                    default -> throw new AssertionError("unexpected boss query: " + method.getName());
                });
    }
    private static boolean outsideClear(BufferedImage img, int x, int y, int w, int h) {
        for (int py = 0; py < img.getHeight(); py++) for (int px = 0; px < img.getWidth(); px++)
            if ((px < x || px >= x+w || py < y || py >= y+h) && img.getRGB(px, py) != 0) return false;
        return true;
    }
}
