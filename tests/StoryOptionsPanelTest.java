package screen;

import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;

public final class StoryOptionsPanelTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static void press(StoryOptionsPanel p, String action) {
        if (action.equals("space") || action.equals("enter"))
            p.getActionMap().get(action + "Press").actionPerformed(new ActionEvent(p, 0, action));
        p.getActionMap().get(action).actionPerformed(new ActionEvent(p, 0, action));
    }
    private static StoryOptionsPanel menu(int level, boolean complete,
            AtomicReference<StoryOptionsPanel.Choice> result) {
        result.set(null);
        StoryOptionsPanel p = new StoryOptionsPanel(true, level, complete, complete || level > 1, result::set, false);
        p.setSize(672, 780);
        return p;
    }
    private static void click(StoryOptionsPanel p, int x, int y) {
        x = x * 672 / 448; y = y * 780 / 520;
        p.dispatchEvent(new MouseEvent(p, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
        p.dispatchEvent(new MouseEvent(p, MouseEvent.MOUSE_RELEASED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
    }
    private static void run() {
        AtomicReference<StoryOptionsPanel.Choice> result = new AtomicReference<>();
        StoryOptionsPanel p = menu(17, false, result);
        check(p.canContinue(), "active save can continue");
        check(p.clearedLevels() == 16, "checkpoint represents next level");
        check(p.getSelected() == 0, "Continue initially selected");
        press(p, "space");
        check(result.get() == StoryOptionsPanel.Choice.CONTINUE, "Continue returns to normal Story flow");
        press(p, "back");
        check(result.get() == StoryOptionsPanel.Choice.CONTINUE, "no duplicate callback after finish");
        p = menu(17, false, result);
        press(p, "down"); press(p, "enter");
        check(p.getPage() == StoryOptionsPanel.Page.NEW_GAME_CONFIRM, "New Game asks confirmation");
        check(p.getSelected() == 0, "Cancel default");
        check(result.get() == null, "no reset before confirmation");
        press(p, "space");
        check(p.getPage() == StoryOptionsPanel.Page.HOME && result.get() == null, "Cancel does not reset");
        press(p, "enter"); press(p, "down"); press(p, "enter");
        check(result.get() == StoryOptionsPanel.Choice.NEW_GAME, "confirmed New Game");
        p = menu(17, false, result);
        click(p, 224, 319);
        check(p.getPage() == StoryOptionsPanel.Page.LEVELS, "scaled mouse opens Level page");
        check(result.get() == null, "progress view does not start or reset a run");
        click(p, 224, 477);
        check(p.getPage() == StoryOptionsPanel.Page.HOME, "Back returns from Level page");
        press(p, "back");
        check(result.get() == StoryOptionsPanel.Choice.BACK, "Escape returns to title");
        p = menu(41, true, result);
        check(!p.canContinue() && p.getSelected() == 1, "completed save cannot continue");
        check(p.clearedLevels() == 40, "completed save shows all 40 cleared");
        click(p, 224, 215);
        check(result.get() == null && p.getPage() == StoryOptionsPanel.Page.HOME, "disabled Continue ignores mouse");
        press(p, "up");
        check(p.getSelected() == 2, "keyboard skips disabled Continue");
        p = menu(41, false, result);
        check(p.canContinue(), "legacy unfinished ending remains eligible for repair");
        p = menu(1, false, result);
        check(p.clearedLevels() == 0, "new save shows zero clears");
        check(!p.canContinue() && p.getSelected() == 1, "fresh profile locks Continue");
        click(p, 224, 215);
        check(result.get() == null, "fresh Continue click ignored");
        press(p, "up");
        check(p.getSelected() == 2, "fresh Continue skipped by keyboard");
        press(p, "enter");
        check(p.getSelected() == -1, "no playable levels");
        press(p, "space"); click(p, 59, 191);
        check(result.get() == null, "fresh profile cannot replay level one");
        press(p, "back");
        p = menu(17, false, result);
        click(p, 224, 319);
        press(p, "right"); press(p, "down");
        check(p.getSelected() == 9, "arrows choose level ten");
        press(p, "down");
        check(p.getSelected() == 9, "locked row cannot be selected");
        press(p, "enter");
        check(result.get().replayLevel == 10, "Enter launches selected level");
        p = menu(17, false, result); click(p, 224, 319);
        click(p, 59, 275);
        check(result.get() == null, "checkpoint level 17 is locked for replay");
        click(p, 59, 233);
        check(result.get().replayLevel == 9, "mouse selects unlocked level nine");
        p = menu(41, true, result); click(p, 224, 319);
        click(p, 388, 359);
        check(result.get().replayLevel == 40, "completed story can replay final level");
        p = new StoryOptionsPanel(true, 1, false, true, result::set, false);
        p.setSize(672, 780); result.set(null);
        check(p.canContinue(), "started level one can continue after relaunch");
        p = menu(2, false, result); click(p, 224, 319);
        press(p, "right"); press(p, "down");
        check(p.getSelected() == 0, "only cleared level one selectable");
        press(p, "space");
        check(result.get().replayLevel == 1, "Space starts replay");
        p = menu(1, false, result);
        p.dispatchEvent(new MouseEvent(p, MouseEvent.MOUSE_RELEASED, 0, 0, 336, 322, 1, false, MouseEvent.BUTTON1));
        check(result.get() == null, "mouse release from previous screen cannot activate Continue");
        p.getActionMap().get("space").actionPerformed(new ActionEvent(p, 0, "space"));
        p.getActionMap().get("enter").actionPerformed(new ActionEvent(p, 0, "enter"));
        check(result.get() == null, "key release from previous screen cannot activate Continue");
        System.out.println("StoryOptionsPanelTest passed: " + checks + " checks");
    }
    public static void main(String[] args) throws Exception { SwingUtilities.invokeAndWait(StoryOptionsPanelTest::run); }
}
