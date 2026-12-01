package story;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/** GOG-101: verify every panel, not just the first sample dialogue. */
public class StoryDataTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        for (int panel = 1; panel <= 33; panel++) {
            List<Dialogue> dialogues = StoryData.loadPanel(panel);
            check(!dialogues.isEmpty(), "missing dialogue for panel " + panel);
            check(Files.isRegularFile(Paths.get("res/panel/panel" + panel + ".png")),
                    "missing image for panel " + panel);
            for (Dialogue line : dialogues) {
                check(line.getSpeaker() != null && line.getText() != null && !line.getText().trim().isEmpty(),
                        "invalid dialogue in panel " + panel);
            }
        }
        check(StoryData.loadPanel(32).size() >= 3, "panel 32.5 transition dialogue exists");
        check(Files.isRegularFile(Paths.get("res/panel/panel32.5.png")), "Blorp goodbye image exists");
        System.out.println("StoryDataTest: " + checks + " checks passed");
    }
}
