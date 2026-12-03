package story;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Profile creation keyboard, text and confirmation regressions. */
public final class NameEntryPanelTest {
    private static int checks;
    private static final List<String> results = new ArrayList<>();

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static NameEntryPanel panel() {
        results.clear();
        NameEntryPanel panel = new NameEntryPanel(results::add, false);
        panel.setSize(448, 520);
        panel.doLayout();
        return panel;
    }

    private static JTextField field(NameEntryPanel panel) {
        return (JTextField) panel.getComponent(0);
    }

    private static void key(JComponent target, int condition, String stroke) {
        Object id = target.getInputMap(condition).get(KeyStroke.getKeyStroke(stroke));
        check(id != null, "key binding: " + stroke);
        Action action = target.getActionMap().get(id);
        check(action != null, "key action: " + stroke);
        action.actionPerformed(new ActionEvent(target, ActionEvent.ACTION_PERFORMED, stroke));
    }

    private static void focused(JComponent target, String stroke) {
        key(target, JComponent.WHEN_FOCUSED, stroke);
    }

    private static void click(NameEntryPanel panel, int type, int x, int y) {
        panel.dispatchEvent(new MouseEvent(panel, type, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
    }

    private static void run() {
        NameEntryPanel p = panel();
        JTextField input = field(p);
        for (String stroke : new String[]{"S", "W", "shift S", "shift W", "SPACE"}) {
            check(p.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(stroke)) == null,
                    "no global shortcut stealing text: " + stroke);
        }
        for (char c : "Jason Wasim".toCharArray()) input.replaceSelection(String.valueOf(c));
        check(input.getText().equals("Jason Wasim"), "letters and spaces retained");
        check(results.isEmpty(), "typing must not submit");
        focused(input, "released ENTER");
        check(results.isEmpty(), "release from previous screen ignored");
        focused(input, "pressed ENTER");
        check(results.isEmpty(), "press alone does not submit");
        focused(input, "released ENTER");
        check(results.equals(List.of("Jason Wasim")), "Enter confirms from text field");
        focused(input, "pressed ENTER"); focused(input, "released ENTER");
        check(results.size() == 1, "confirmation callback only once");

        p = panel(); input = field(p); input.setText("Asyraf");
        focused(input, "DOWN");
        focused(p, "released SPACE");
        check(results.isEmpty(), "orphan Space release ignored");
        focused(p, "pressed SPACE"); focused(p, "released SPACE");
        check(results.equals(List.of("Asyraf")), "Space confirms selected Continue");

        p = panel(); input = field(p); input.setText("Wafi");
        focused(input, "TAB"); focused(p, "UP");
        input.replaceSelection(" S");
        focused(input, "pressed ENTER"); focused(input, "released ENTER");
        check(results.equals(List.of("Wafi S")), "return to name and continue editing");

        p = panel(); input = field(p); input.setText("12345678901234567890");
        input.setCaretPosition(input.getText().length()); input.replaceSelection("X");
        check(input.getText().length() == 20, "20-character limit preserved");
        focused(input, "DOWN"); focused(p, "pressed ENTER"); focused(p, "released ENTER");
        check(results.equals(List.of("12345678901234567890")), "Enter confirms selected Continue");

        p = panel();
        click(p, MouseEvent.MOUSE_RELEASED, 224, 388);
        check(results.isEmpty(), "mouse release from previous screen ignored");
        click(p, MouseEvent.MOUSE_PRESSED, 224, 388);
        click(p, MouseEvent.MOUSE_RELEASED, 20, 388);
        check(results.isEmpty(), "drag away does not confirm");
        click(p, MouseEvent.MOUSE_PRESSED, 224, 388);
        click(p, MouseEvent.MOUSE_RELEASED, 224, 388);
        check(results.equals(List.of("Protagonist")), "blank name default and mouse confirmation");

        p = panel(); field(p).setText("Cancel me");
        key(p, JComponent.WHEN_IN_FOCUSED_WINDOW, "ESCAPE");
        check(results.size() == 1 && results.get(0) == null, "Escape cancels profile creation");
        System.out.println("NameEntryPanelTest: " + checks + " checks passed");
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(NameEntryPanelTest::run);
    }
}
