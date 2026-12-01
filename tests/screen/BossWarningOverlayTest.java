package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Headless checks of warning routing and rendering; no game window needed. */
public final class BossWarningOverlayTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static BufferedImage render(int level, long elapsed, int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, w, h);
        Font original = new Font(Font.MONOSPACED, Font.PLAIN, 16);
        g.setFont(original);
        BossWarningOverlay.draw(g, original, w, h, level, elapsed);
        check(g.getColor().equals(Color.BLUE) && g.getFont().equals(original), "graphics state unchanged");
        g.dispose();
        return image;
    }
    public static void main(String[] args) {
        String incoming = "WARNING: BOSS INCOMING";
        for (int level : new int[] {10,20,30,40}) {
            String warning = level == 40 ? incoming + "\nDON'T DRAG THIS FIGHT" : incoming;
            check(BossWarningOverlay.isIncoming(true, level, warning), "story warning " + level);
            check(!BossWarningOverlay.isIncoming(false, level, warning), "other mode unchanged");
            check(!BossWarningOverlay.isIncoming(true, level, null), "no warning");
            check(!BossWarningOverlay.isIncoming(true, level, "DESTROY THE REPAIR DRONES"), "preserve hints");
            check(BossWarningOverlay.bossName(level) != null, "named boss");
            BufferedImage image = render(level, 750, 448, 520);
            check(image.getRGB(224,260) != Color.BLUE.getRGB(), "warning rendered");
            check(image.getRGB(224,20) == Color.BLUE.getRGB(), "HUD untouched");
            check(image.getRGB(224,510) == Color.BLUE.getRGB(), "bottom untouched");
        }
        check(!BossWarningOverlay.isIncoming(true, 9, incoming), "normal wave unchanged");
        check(!BossWarningOverlay.isIncoming(true, 40, incoming), "exact final warning only");
        check(render(10,500,448,520).getRGB(224,190) == Color.BLUE.getRGB(), "normal no full-field dim");
        check(render(40,500,448,520).getRGB(224,190) != Color.BLUE.getRGB(), "final cinematic dim");
        render(40,-1,320,240);
        render(40,9999,320,240);
        check(render(1,0,448,520).getRGB(224,260) == Color.BLUE.getRGB(), "unknown level draws nothing");
        System.out.println("BossWarningOverlayTest: " + checks + " checks passed");
    }
}
