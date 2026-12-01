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
        g.dispose();
        System.out.println("CombatHealthHudTest: " + checks + " checks passed");
    }
    private static boolean outsideClear(BufferedImage img, int x, int y, int w, int h) {
        for (int py = 0; py < img.getHeight(); py++) for (int px = 0; px < img.getWidth(); px++)
            if ((px < x || px >= x+w || py < y || py >= y+h) && img.getRGB(px, py) != 0) return false;
        return true;
    }
}
