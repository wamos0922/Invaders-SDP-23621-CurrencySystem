package engine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** GOG-101: exercise the real checkpoint files, without touching existing profiles. */
public final class StoryCheckpointTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static StorySaveManager.Slot reload(StorySaveManager.Slot slot) throws Exception {
        return StorySaveManager.list().stream().filter(s -> s.id.equals(slot.id)).findFirst().orElseThrow();
    }
    private static Path file(StorySaveManager.Slot slot) {
        return Paths.get("saves", "story", slot.id + ".properties");
    }
    private static GameState state(int level) {
        return new GameState(level, 1234, 2, 17, 9, 0, level - 1, 31);
    }
    public static void main(String[] args) throws Exception {
        StorySaveManager.Slot a = StorySaveManager.create("GOG101 test A");
        StorySaveManager.Slot b = null;
        try {
            b = StorySaveManager.create("GOG101 test B");
            check(!a.started && !a.introComplete && a.pendingCutscene == 0, "fresh slot locked");
            a = StorySaveManager.resetStory(a, state(1));
            check(!reload(a).introComplete, "unfinished intro still required");
            a = StorySaveManager.completeIntro(a, "Pilot");
            a = reload(a);
            check(a.started && a.introComplete && a.level == 1, "continue Level 1 without tutorial");
            check(a.name.equals("GOG101 test A") && a.storyName.equals("Pilot"), "profile and pilot distinct");
            check(!reload(b).introComplete, "other profile untouched");
            check(!StoryRun.canEnter(true, a, () -> false), "no pending panels: energy required");
            check(!StoryRun.canEnter(true, null, () -> false), "missing profile: energy required");
            check(StoryRun.canEnter(false, a, () -> true), "ordinary run with energy allowed");
            int nextPanel = 9;
            for (int level = 1; level <= 40; level++) {
                int[] panels = StoryMode.cutscenePanelsAfter(level);
                boolean milestone = panels != null;
                check(StorySaveManager.hasCutsceneAfter(level) == milestone, "milestone " + level);
                if (milestone) {
                    check(panels[0] == nextPanel && panels[1] >= panels[0], "contiguous panel range");
                    nextPanel = panels[1] + 1;
                }
                a = reload(StorySaveManager.checkpointAfterClear(a, state(level+1), level));
                check(a.level == level+1 && a.pendingCutscene == (milestone ? level : 0), "saved transition " + level);
                check(!a.completed && a.introComplete, "ending not marked prematurely");
                check(a.score == 1234 && a.lives == 2 && a.bullets == 17 && a.kills == 9
                        && a.coins == 31 && a.cleared == level, "state preserved");
                check(StorySaveManager.canReplay(a, level), "cleared level replayable");
                if (level < 40) check(!StorySaveManager.canReplay(a, level+1), "future level locked");
                if (milestone) {
                    check(StoryRun.canEnter(true, a, () -> false), "pending panels allowed at zero energy");
                    check(!StoryRun.canEnter(false, a, () -> false), "other modes still require energy");
                    check(StoryRun.tryStart(a.toGameState(), () -> false) == null, "gameplay still charges energy");
                    a = reload(StorySaveManager.checkpoint(a, a.toGameState(), false));
                    check(a.pendingCutscene == level, "same-level migration keeps pending panels");
                    a = reload(StorySaveManager.completeCutscene(a));
                    check(a.pendingCutscene == 0 && a.completed == (level == 40), "playback marks completion");
                    check(a.storyName.equals("Pilot"), "pilot name survives cutscene");
                    check(!StoryRun.canEnter(true, a, () -> false), "completed panels no longer exempt energy");
                }
            }
            check(nextPanel == 34, "all post-intro panels covered through the ending");
            check(a.completed && a.level == 41, "final ending complete");
            a = reload(StorySaveManager.resetStory(a, state(1)));
            check(!a.completed && !a.introComplete && a.pendingCutscene == 0 && a.level == 1,
                    "New Game resets only story flags");
            check(a.id.equals(reload(a).id) && a.name.equals("GOG101 test A"), "identity preserved");
            check(!reload(b).started, "other profile unaffected by all transitions");
            // Simulate a pre-GOG-101 save: old progressed slots must still load normally.
            b = StorySaveManager.checkpoint(b, state(21), false);
            Properties legacy = new Properties();
            try (var in = Files.newInputStream(file(b))) { legacy.load(in); }
            legacy.remove("introComplete"); legacy.remove("pendingCutscene"); legacy.remove("storyName");
            try (var out = Files.newOutputStream(file(b))) { legacy.store(out, "legacy test"); }
            b = reload(b);
            check(b.level == 21 && b.introComplete && b.pendingCutscene == 0 && b.storyName.equals(b.name),
                    "legacy save migration");
        } finally {
            Files.deleteIfExists(file(a));
            if (b != null) Files.deleteIfExists(file(b));
        }
        System.out.println("StoryCheckpointTest: " + checks + " checks passed");
    }
}
