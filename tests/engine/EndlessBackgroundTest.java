package engine;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;

import javax.imageio.ImageIO;

/** Standalone checks for endless mode's background (GOG-131). */
public final class EndlessBackgroundTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        check(EndlessBackground.PATH.equals("backgrounds/endless.png"), "image path changed: " + EndlessBackground.PATH);

        File dir = Files.createTempDirectory("endless-background-test").toFile();

        // Missing file or no file: no background, no crash.
        check(EndlessBackground.loadFrom(new File(dir, "missing.png")) == null, "missing file should give null");
        check(EndlessBackground.loadFrom(null) == null, "null file should give null");

        // A file that is not an image: no background, no crash.
        File broken = new File(dir, "broken.png");
        Files.write(broken.toPath(), "not an image".getBytes("UTF-8"));
        check(EndlessBackground.loadFrom(broken) == null, "broken file should give null");

        // A real image of any size loads as it is (it is stretched when drawn).
        File image = new File(dir, "endless.png");
        ImageIO.write(new BufferedImage(120, 90, BufferedImage.TYPE_INT_RGB), "png", image);
        BufferedImage loaded = EndlessBackground.loadFrom(image);
        check(loaded != null && loaded.getWidth() == 120 && loaded.getHeight() == 90, "image did not load");

        // get() never crashes and gives the same answer every time.
        check(EndlessBackground.get() == EndlessBackground.get(), "get() is not cached");

        System.out.println("EndlessBackgroundTest: " + checks + " checks passed");
    }
}
