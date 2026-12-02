import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

import engine.Core;
import engine.EndlessBosses;
import screen.BossWarningOverlay;

/**
 * Standalone checks for the endless wave banner and boss warning
 * (GOG-138): the boss panel shows the endless boss by name, during the
 * first part of a boss wave's countdown only.
 */
public final class EndlessWaveBannerTest {
    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        warningTiming();
        bossNamesMatchStory();
        panelDraws();
        System.out.println("PASS: " + checks + " checks");
    }

    /** Only endless boss waves, during the first 2 s of the countdown. */
    private static void warningTiming() {
        check(BossWarningOverlay.isEndlessWarning(true, true, 0), "Shows at the start");
        check(BossWarningOverlay.isEndlessWarning(true, true, 1999), "Shows for 2 s");
        check(!BossWarningOverlay.isEndlessWarning(true, true, 2000),
                "Gone after 2 s, then 3-2-1-GO");
        check(!BossWarningOverlay.isEndlessWarning(true, false, 500),
                "Not on a normal wave");
        check(!BossWarningOverlay.isEndlessWarning(false, true, 500),
                "Not outside endless");
        check(!BossWarningOverlay.isEndlessWarning(true, true, -1),
                "Not before the countdown starts");
        check(BossWarningOverlay.ENDLESS_SHAKE_MILLIS > 0
                && BossWarningOverlay.ENDLESS_SHAKE_MILLIS < 1000, "Short shake");
    }

    /** The warning names the boss that spawns, like story mode does. */
    private static void bossNamesMatchStory() {
        String[] storyNames = {BossWarningOverlay.bossName(10),
                BossWarningOverlay.bossName(20), BossWarningOverlay.bossName(30)};
        for (EndlessBosses.Kind kind : EndlessBosses.Kind.values()) {
            System.setProperty(EndlessBosses.FORCE_BOSS_SWITCH, kind.name());
            String name = EndlessBosses.bossName(10);
            check(name.equals(storyNames[kind.ordinal()]),
                    kind + " is called " + name + " like in story");
        }
        System.clearProperty(EndlessBosses.FORCE_BOSS_SWITCH);
        EndlessBosses.newRun(new Random(138));
        for (int wave = 10; wave <= 90; wave += 10)
            check(EndlessBosses.bossName(wave)
                    .equals(EndlessBosses.bossFor(wave).name().replace('_', ' ')),
                    "Wave " + wave + " names the boss it spawns");
    }

    /** The panel draws its red frame; a missing name draws nothing. */
    private static void panelDraws() throws Exception {
        Font font = Font.createFont(Font.TRUETYPE_FONT,
                new File("res/silkscreen/Silkscreen-Regular.ttf")).deriveFont(16f);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        BossWarningOverlay.drawBoss(g, font, WIDTH, HEIGHT, "RING DREADNOUGHT", 500);
        g.dispose();
        check(countRed(image) > 100, "Panel drawn with its red frame");

        BufferedImage empty = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        g = empty.createGraphics();
        BossWarningOverlay.drawBoss(g, font, WIDTH, HEIGHT, null, 500);
        g.dispose();
        check(countRed(empty) == 0, "No name, no panel");

        // Story's level-based warning still works the same way.
        BufferedImage story = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        g = story.createGraphics();
        BossWarningOverlay.draw(g, font, WIDTH, HEIGHT, 30, 500);
        g.dispose();
        check(countRed(story) > 100, "Story warning still drawn");
    }

    private static int countRed(BufferedImage image) {
        int red = 0;
        for (int x = 0; x < image.getWidth(); x++)
            for (int y = 0; y < image.getHeight(); y++) {
                Color c = new Color(image.getRGB(x, y), true);
                if (c.getAlpha() > 200 && c.getRed() > 200 && c.getGreen() < 120
                        && c.getBlue() < 120)
                    red++;
            }
        return red;
    }
}
