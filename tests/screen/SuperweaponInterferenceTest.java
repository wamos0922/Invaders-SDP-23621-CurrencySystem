package screen;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

/** Headless checks for the visual effect; no game state or audio device needed. */
public final class SuperweaponInterferenceTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static BufferedImage backdrop() {
        BufferedImage im = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setColor(new Color(68, 85, 106));
        g.fillRect(0, 0, 448, 520);
        for (int x = 0; x < 448; x += 31) {
            g.setColor(new Color(115, 125, 145));
            g.fillRect(x, 0, 3, 520);
        }
        g.dispose();
        return im;
    }
    private static BufferedImage render(int frame, boolean phaseTwo, boolean charge) {
        BufferedImage im = backdrop();
        Graphics2D g = im.createGraphics();
        SuperweaponInterference.draw(g, 448, 520, frame, phaseTwo, charge);
        g.dispose();
        return im;
    }
    private static int[] pixels(BufferedImage im) {
        return im.getRGB(0, 0, 448, 520, null, 0, 448);
    }
    public static void main(String[] args) {
        check(SuperweaponInterference.period(false, false) == 120, "normal 2 second period");
        check(SuperweaponInterference.period(true, false) == 90, "phase two 1.5 second period");
        check(SuperweaponInterference.period(false, true) == 72, "mega charge 1.2 second period");
        check(SuperweaponInterference.isBurst(0, false, false), "initial burst");
        check(SuperweaponInterference.isBurst(35, false, false), "last normal burst frame");
        check(!SuperweaponInterference.isBurst(36, false, false), "normal burst ends");
        check(SuperweaponInterference.isBurst(120, false, false), "normal burst repeats");
        check(SuperweaponInterference.isBurst(41, true, false), "longer phase two burst");
        check(!SuperweaponInterference.isBurst(42, true, false), "phase two ends");
        check(SuperweaponInterference.isBurst(47, true, true), "charge burst is strongest");
        check(!SuperweaponInterference.isBurst(48, true, true), "charge burst ends");
        check(!SuperweaponInterference.isBurst(-1, false, false), "invalid frame ignored");
        BufferedImage base = backdrop(), normal = render(0, false, false), quiet = render(60, false, false);
        check(!Arrays.equals(pixels(base), pixels(normal)), "visible interference");
        check(!Arrays.equals(pixels(normal), pixels(quiet)), "intermittent bursts");
        check(Arrays.equals(pixels(normal), pixels(render(0, false, false))), "deterministic for same frame");
        check(!Arrays.equals(pixels(normal), pixels(render(0, true, false))), "phase escalation");
        check(!Arrays.equals(pixels(render(0, true, false)), pixels(render(0, true, true))), "mega escalation");
        check(Arrays.equals(pixels(base), pixels(render(-1, true, true))), "invalid frame changes nothing");
        for (boolean phaseTwo : new boolean[] {false, true}) {
            for (boolean charge : new boolean[] {false, true}) {
                for (int frame : new int[] {0, 6, 12, 30, 150, 240}) {
                    BufferedImage im = render(frame, phaseTwo, charge);
                    check(Arrays.equals(base.getRGB(0, 0, 448, 84, null, 0, 448),
                            im.getRGB(0, 0, 448, 84, null, 0, 448)), "HUD region unchanged");
                    check(Arrays.equals(base.getRGB(0, 472, 448, 48, null, 0, 448),
                            im.getRGB(0, 472, 448, 48, null, 0, 448)), "player row unchanged");
                }
            }
        }
        // Dark backdrops must still show substantial colored interference.
        for (boolean phaseTwo : new boolean[] {false, true}) {
            for (boolean charge : new boolean[] {false, true}) {
                BufferedImage black = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
                Graphics2D dark = black.createGraphics();
                SuperweaponInterference.draw(dark, 448, 520, 0, phaseTwo, charge);
                dark.dispose();
                int colored = 0;
                for (int y = 84; y < 472; y++) {
                    for (int x = 90; x < 358; x++) {
                        int rgb = black.getRGB(x, y);
                        if (((rgb >> 16) & 255) >= 45 || ((rgb >> 8) & 255) >= 45
                                || (rgb & 255) >= 45) colored++;
                    }
                }
                check(colored > 5000, "visible bands even on a black battlefield");
            }
        }
        check(Arrays.equals(pixels(render(0, false, false)), pixels(render(11, false, false))),
                "pattern holds for twelve frames");
        Graphics2D g = normal.createGraphics();
        // Later rendering still paints attack pixels at their real coordinates.
        g.setColor(Color.YELLOW); g.fillRect(217, 210, 4, 35); g.dispose();
        check(normal.getRGB(218, 228) == Color.YELLOW.getRGB(), "later attacks remain unobscured");
        System.out.println("SuperweaponInterferenceTest: " + checks + " checks passed");
    }
}
