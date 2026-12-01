package screen;

import java.awt.image.BufferedImage;

/** Standalone checks for the menu pictures (res/backgrounds/menu). */
public final class MenuArtTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        BufferedImage hall = MenuBackground.art("trophy_hall.png");
        check(hall != null, "trophy hall missing");
        check(hall.getWidth() == 448 && hall.getHeight() == 520, "trophy hall is not 448 x 520");
        check(MenuBackground.art("trophy_hall.png") == hall, "loaded twice instead of cached");
        // A missing picture gives null (the screen then draws the starfield).
        check(MenuBackground.art("no_such_picture.png") == null, "missing picture should be null");
        check(MenuBackground.art("no_such_picture.png") == null, "missing picture tried again");
        System.out.println("MenuArtTest: " + checks + " checks passed");
    }
}
