package screen;

import engine.ShardSpace;
import engine.ShardSpaceBackgrounds;

/**
 * Standalone checks for the menu backgrounds: the dark layer keeps the
 * picture visible, and every Shard Space mode has its own background for
 * its menu and results screen.
 */
public final class MenuBackgroundTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(MenuBackground.STARS_DIM > 0 && MenuBackground.STARS_DIM < 200, "stars stay visible");
        check(MenuBackground.IMAGE_DIM > 0 && MenuBackground.IMAGE_DIM < 200, "pictures stay visible");
        for (ShardSpace.Mode mode : ShardSpace.Mode.values()) {
            check(ShardSpaceBackgrounds.forMode(mode) != null, mode + " has no background image");
            check(ShardSpaceBackgrounds.forMode(mode).getWidth() > 0, mode + " image is empty");
            // Menus use the mode's own art when it exists...
            check(ShardSpaceBackgrounds.forMenu(mode) == ShardSpaceBackgrounds.forMode(mode),
                    mode + " menu doesn't use its own image");
            // ...and the act's story background is there to fall back on.
            check(engine.StoryBackgrounds.forLevel(ShardSpace.stagesFor(mode).get(0).getLevel()) != null,
                    mode + " has no story background to fall back on");
        }
        System.out.println("MenuBackgroundTest: " + checks + " checks passed");
    }
}
