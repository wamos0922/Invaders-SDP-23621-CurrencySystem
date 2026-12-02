package engine;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** GOG-37: Independent, persistent Story Mode checkpoints. */
public final class StorySaveManager {
    private static final Path DIR = Paths.get("saves", "story");

    public static final class Slot {
        public final String id, name, storyName;
        public final int level, score, lives, bullets, kills, diamonds, cleared, coins;
        public final boolean completed, started, introComplete;
        /** Last cleared milestone whose panels have not finished; 0 means none. */
        public final int pendingCutscene;
        public final long updated;

        private Slot(String id, String name, int level, int score, int lives,
                     int bullets, int kills, int diamonds, int cleared, int coins,
                     boolean completed, boolean started, long updated,
                     boolean introComplete, String storyName, int pendingCutscene) {
            this.id = id; this.name = name; this.level = level; this.score = score;
            this.lives = lives; this.bullets = bullets; this.kills = kills;
            this.diamonds = diamonds; this.cleared = cleared; this.coins = coins;
            this.completed = completed; this.started = started; this.updated = updated;
            this.introComplete = introComplete; this.storyName = storyName;
            this.pendingCutscene = pendingCutscene;
        }
        public GameState toGameState() {
            return new GameState(level, score, Math.max(1, lives), bullets, kills,
                    diamonds, cleared, coins);
        }
    }

    private StorySaveManager() {}

    public static Slot create(String name) throws IOException {
        String clean = name == null || name.trim().isEmpty() ? "Protagonist" : name.trim();
        Slot slot = new Slot(UUID.randomUUID().toString(), clean, 1, 0, 3,
                0, 0, 0, 0, 0, false, false, System.currentTimeMillis(), false, clean, 0);
        write(slot);
        return slot;
    }

    public static Slot checkpoint(Slot previous, GameState state, boolean completed)
            throws IOException {
        int level = Math.min(StoryMode.TOTAL_LEVELS + 1, Math.max(1, state.getLevel()));
        // Legacy repair and diamond migration must not erase pending panels.
        int pending = !completed && level == previous.level ? previous.pendingCutscene : 0;
        return saveState(previous, state, completed, previous.introComplete || level > 1,
                previous.storyName, pending);
    }

    /** A New Game resets story progress, not profile identity or the reward ledger. */
    public static Slot resetStory(Slot previous, GameState fresh) throws IOException {
        return saveState(previous, fresh, false, false, previous.name, 0);
    }

    /** Persist the completed tutorial even if the player has not cleared Level 1. */
    public static Slot completeIntro(Slot previous, String chosenName) throws IOException {
        if (previous.level != 1) throw new IllegalArgumentException("Not the prologue checkpoint");
        String name = chosenName == null || chosenName.trim().isEmpty()
                ? previous.name : chosenName.trim();
        return saveState(previous, previous.toGameState(), false, true, name, 0);
    }

    /** Delegate to the same mapping used by StoryMode playback. */
    public static boolean hasCutsceneAfter(int level) {
        return StoryMode.hasCutsceneAfter(level);
    }

    /** Save the next level before its cutscene; never mark the ending complete yet. */
    public static Slot checkpointAfterClear(Slot previous, GameState next, int clearedLevel)
            throws IOException {
        if (clearedLevel < 1 || clearedLevel > StoryMode.TOTAL_LEVELS
                || next.getLevel() != clearedLevel + 1)
            throw new IllegalArgumentException("Invalid Story clear checkpoint");
        return saveState(previous, next, false, true, previous.storyName,
                hasCutsceneAfter(clearedLevel) ? clearedLevel : 0);
    }

    /** Only call after playback (or intentional Skip) finishes successfully. */
    public static Slot completeCutscene(Slot previous) throws IOException {
        if (previous.pendingCutscene == 0) return previous;
        return saveState(previous, previous.toGameState(),
                previous.pendingCutscene == StoryMode.TOTAL_LEVELS,
                previous.introComplete, previous.storyName, 0);
    }

    private static Slot saveState(Slot previous, GameState state, boolean completed,
                                  boolean introComplete, String storyName, int pending)
            throws IOException {
        int level = Math.min(StoryMode.TOTAL_LEVELS + 1, Math.max(1, state.getLevel()));
        Slot slot = new Slot(previous.id, previous.name, level, state.getScore(),
                Math.max(1, state.getLivesRemaining()), state.getBulletsShot(),
                state.getShipsDestroyed(), state.getPendingDiamonds(),
                state.getLevelsCompletedRun(), state.getCoinsCollected(),
                completed, true, System.currentTimeMillis(), introComplete, storyName, pending);
        write(slot);
        return slot;
    }

    /** Replay never changes the saved checkpoint and may only target cleared levels. */
    public static boolean canReplay(Slot slot, int level) {
        return slot != null && level >= 1 && level <= StoryMode.TOTAL_LEVELS
                && (slot.completed || level < slot.level);
    }

    public static List<Slot> list() throws IOException {
        Files.createDirectories(DIR);
        List<Slot> slots = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(DIR, "*.properties")) {
            for (Path path : files) {
                try { slots.add(read(path)); }
                catch (Exception e) {
                    // Skip malformed save; never crash the menu, but leave a trace.
                    java.util.logging.Logger.getLogger(StorySaveManager.class.getName())
                            .warning("Skipped unreadable story save " + path + ": " + e);
                }
            }
        }
        slots.sort(Comparator.comparingLong((Slot s) -> s.updated).reversed());
        return slots;
    }

    private static Slot read(Path path) throws IOException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) { p.load(in); }
        String id = p.getProperty("id", "");
        if (!id.matches("[a-fA-F0-9-]{36}") || !path.getFileName().toString().equals(id + ".properties"))
            throw new IOException("Invalid save identifier");
        int level = number(p, "level", 1);
        if (level < 1 || level > StoryMode.TOTAL_LEVELS + 1)
            throw new IOException("Invalid level");
        boolean completed = Boolean.parseBoolean(p.getProperty("completed","false"));
        // Older files have no started flag; a progressed checkpoint is unambiguous.
        boolean started = completed || level > 1 || number(p,"cleared",0) > 0
                || Boolean.parseBoolean(p.getProperty("started","false"));
        // Old progressed saves have finished the introduction. Old Level 1 saves
        // cannot distinguish tutorial completion, so keep their previous behavior.
        boolean introComplete = completed || level > 1
                || Boolean.parseBoolean(p.getProperty("introComplete", "false"));
        int pending = number(p, "pendingCutscene", 0);
        if (completed || pending != level - 1 || !hasCutsceneAfter(pending)) pending = 0;
        String name = p.getProperty("name", "Protagonist");
        return new Slot(id, name, level,
                number(p,"score",0), number(p,"lives",3), number(p,"bullets",0),
                number(p,"kills",0), number(p,"diamonds",0), number(p,"cleared",0),
                number(p,"coins",0), completed, started,
                Long.parseLong(p.getProperty("updated","0")), introComplete,
                p.getProperty("storyName", name), pending);
    }

    private static int number(Properties p, String key, int fallback) {
        return Integer.parseInt(p.getProperty(key, Integer.toString(fallback)));
    }

    private static void write(Slot s) throws IOException {
        Files.createDirectories(DIR);
        Properties p = new Properties();
        p.setProperty("id",s.id); p.setProperty("name",s.name);
        p.setProperty("level",Integer.toString(s.level));
        p.setProperty("score",Integer.toString(s.score));
        p.setProperty("lives",Integer.toString(s.lives));
        p.setProperty("bullets",Integer.toString(s.bullets));
        p.setProperty("kills",Integer.toString(s.kills));
        p.setProperty("diamonds",Integer.toString(s.diamonds));
        p.setProperty("cleared",Integer.toString(s.cleared));
        p.setProperty("coins",Integer.toString(s.coins));
        p.setProperty("completed",Boolean.toString(s.completed));
        p.setProperty("started",Boolean.toString(s.started));
        p.setProperty("updated",Long.toString(s.updated));
        p.setProperty("introComplete",Boolean.toString(s.introComplete));
        p.setProperty("storyName",s.storyName);
        p.setProperty("pendingCutscene",Integer.toString(s.pendingCutscene));
        Path target = DIR.resolve(s.id + ".properties");
        Path tmp = Files.createTempFile(DIR, "checkpoint-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(tmp)) {
                p.store(out, "Space Invaders Story Mode save " + Instant.ofEpochMilli(s.updated));
            }
            try { Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(tmp); }
    }
}
