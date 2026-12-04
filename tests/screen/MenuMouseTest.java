package screen;

import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.lang.reflect.Method;

import javax.swing.JPanel;

import engine.InputManager;

/**
 * Mouse support in the Play, Challenges, Shard Space, Achievements and
 * High scores menus: the click and hover areas line up with what is drawn,
 * and KeyPresses reports one click per press and movement for hover.
 */
public final class MenuMouseTest {
    private static int checks;
    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    /** Rows must be inside the screen, in order and not overlapping. */
    private static void checkRows(Rectangle[] rows, String name) {
        for (int i = 0; i < rows.length; i++) {
            Rectangle r = rows[i];
            check(r.x >= 0 && r.x + r.width <= WIDTH && r.y >= 0
                    && r.y + r.height <= HEIGHT, name + " row " + i + " on screen");
            if (i > 0)
                check(!r.intersects(rows[i - 1]) && r.y > rows[i - 1].y,
                        name + " rows " + (i - 1) + "/" + i + " apart");
            int cx = (int) r.getCenterX(), cy = (int) r.getCenterY();
            check(KeyPresses.indexAt(rows, cx, cy) == i, name + " centre of row " + i);
        }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("game.scale", "1");

        // indexAt: first area containing the point, -1 for none.
        Rectangle[] two = { new Rectangle(0, 0, 10, 10), null, new Rectangle(20, 0, 10, 10) };
        check(KeyPresses.indexAt(two, 5, 5) == 0, "first area");
        check(KeyPresses.indexAt(two, 25, 5) == 2, "null skipped");
        check(KeyPresses.indexAt(two, 15, 5) == -1, "miss");

        // Play tab: 4 cards, one per mode, in menu order.
        Rectangle[] cards = PlayScreen.cardAreas(WIDTH);
        check(cards.length == PlayScreen.Mode.values().length, "one card per mode");
        checkRows(cards, "play");
        check(KeyPresses.indexAt(cards, WIDTH / 2, 20) == -1, "title is not a card");

        // Challenges: daily, weekly, back.
        Rectangle[] options = ChallengeMenuScreen.optionAreas(WIDTH, HEIGHT);
        check(options.length == 3, "daily, weekly, back");
        checkRows(options, "challenges");
        check(options[0].y < HEIGHT / 5 && options[0].y + options[0].height > HEIGHT / 5,
                "daily row around its text");

        // Shard Space: one row per mode plus Back.
        Rectangle[] shard = ShardSpaceScreen.rowAreas(WIDTH, HEIGHT);
        check(shard.length == engine.ShardSpace.Mode.values().length + 1, "modes + back");
        checkRows(shard, "shard space");

        // Achievements: up to 6 cards, page switcher halves.
        Rectangle[] achievements = AchievementsScreen.rowAreas(WIDTH, 6);
        checkRows(achievements, "achievements");
        check(achievements[5].y + achievements[5].height < AchievementsScreen.MORE_BELOW_Y - 10,
                "cards above the more-below line");
        check(AchievementsScreen.pageStepAt(WIDTH, WIDTH / 2 - 60, 90) == -1, "left half: previous");
        check(AchievementsScreen.pageStepAt(WIDTH, WIDTH / 2 + 60, 90) == 1, "right half: next");
        check(AchievementsScreen.pageStepAt(WIDTH, WIDTH / 2, 200) == 0, "elsewhere: nothing");
        int y = AchievementsScreen.MORE_BELOW_Y - 6;
        check(AchievementsScreen.moreBelowAt(WIDTH, 300, WIDTH / 2, y), "more below: on the text");
        check(!AchievementsScreen.moreBelowAt(WIDTH, 300, 10, y), "more below: not the left edge");
        check(!AchievementsScreen.moreBelowAt(WIDTH, 300, WIDTH - 10, y), "more below: not the right edge");
        check(!AchievementsScreen.moreBelowAt(WIDTH, 300, WIDTH / 2, y - 40), "more below: not above");

        // KeyPresses: hover and one click per press, nothing carried over.
        Method get = InputManager.class.getDeclaredMethod("getInstance");
        get.setAccessible(true);
        InputManager input = (InputManager) get.invoke(null);
        JPanel source = new JPanel();
        input.mousePressed(mouse(source, MouseEvent.MOUSE_PRESSED, 10, 10));
        KeyPresses presses = new KeyPresses(input);
        presses.startFrame();
        check(!presses.clicked(), "a click held from the last screen is ignored");
        check(!presses.moved(), "no hover on the first frame");
        presses.endFrame();
        input.mouseReleased(mouse(source, MouseEvent.MOUSE_RELEASED, 10, 10));

        presses.startFrame();
        check(!presses.clicked() && !presses.moved(), "still mouse: nothing");
        presses.endFrame();

        input.mouseMoved(mouse(source, MouseEvent.MOUSE_MOVED, 50, 60));
        presses.startFrame();
        check(presses.moved(), "moving the mouse is seen");
        check(presses.mouseX() == 50 && presses.mouseY() == 60, "position");
        presses.endFrame();

        input.mousePressed(mouse(source, MouseEvent.MOUSE_PRESSED, 50, 60));
        presses.startFrame();
        check(presses.clicked(), "press = one click");
        check(!presses.moved(), "pressing in place is not a move");
        presses.endFrame();
        presses.startFrame();
        check(!presses.clicked(), "holding is not a second click");
        presses.endFrame();
        input.mouseReleased(mouse(source, MouseEvent.MOUSE_RELEASED, 50, 60));

        // Right and middle buttons do nothing.
        for (int button : new int[] { MouseEvent.BUTTON3, MouseEvent.BUTTON2 }) {
            input.mousePressed(mouse(source, MouseEvent.MOUSE_PRESSED, 50, 60, button));
            presses.startFrame();
            check(!presses.clicked(), "button " + button + " is not a click");
            presses.endFrame();
            input.mouseReleased(mouse(source, MouseEvent.MOUSE_RELEASED, 50, 60, button));
        }

        System.out.println("MenuMouseTest: " + checks + " checks passed");
    }

    private static MouseEvent mouse(JPanel source, int id, int x, int y) {
        return mouse(source, id, x, y, MouseEvent.BUTTON1);
    }

    private static MouseEvent mouse(JPanel source, int id, int x, int y, int button) {
        return new MouseEvent(source, id, System.currentTimeMillis(), 0, x, y, 1,
                false, button);
    }
}
