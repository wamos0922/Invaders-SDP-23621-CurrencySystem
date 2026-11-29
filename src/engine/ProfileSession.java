package engine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Selects the active player before any persisted game managers are used.
 * A profile may be left from the title menu and another loaded in the same window.
 */
public final class ProfileSession {
    private static StorySaveManager.Slot active;
    private static Path saveDirectory;
    private static String priorSaveDirectory;

    private ProfileSession() { }

    public static synchronized void activate(StorySaveManager.Slot slot) throws IOException {
        if (slot == null) throw new IllegalArgumentException("Missing profile");
        if (active != null) throw new IllegalStateException("A profile is already active");
        if (!slot.id.matches("[a-fA-F0-9-]{36}")) {
            throw new IOException("Invalid profile identifier");
        }
        Path root = Paths.get("saves", "profiles").toAbsolutePath().normalize();
        Path folder = root.resolve(slot.id).normalize();
        if (!folder.startsWith(root)) throw new IOException("Invalid profile path");
        Files.createDirectories(folder);

        // All player-owned persistence uses this directory. Never import shared
        // legacy purchases automatically: their original owner is unknown.
        priorSaveDirectory = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", folder.toString());
        saveDirectory = folder;
        active = slot;
    }

    public static synchronized StorySaveManager.Slot getActive() {
        return active;
    }

    public static synchronized Path getSaveDirectory() {
        return saveDirectory;
    }

    public static synchronized void updateCheckpoint(StorySaveManager.Slot updated) {
        if (active == null || updated == null || !active.id.equals(updated.id)) {
            throw new IllegalArgumentException("Checkpoint does not match the active profile");
        }
        active = updated;
    }

    /** Called only at the main menu, when no gameplay screen is running. */
    public static synchronized void leaveForSelection() {
        if (active == null) return;
        // The managers save changes as they happen. Drop their cached instances
        // before another profile directory becomes active; never reset balances on disk.
        Core.clearProfileCache();
        CurrencyManager.clearProfileCache();
        DiamondManager.clearProfileCache();
        StaminaManager.clearProfileCache();
        PurchaseManager.clearProfileCache();
        ItemLoadout.clearProfileCache();
        LevelRewards.clearProfileCache();
        ChallengeRewards.clearProfileCache();
        ShardSpace.clearProfileCache();
        skilltree.ShardWallet.clearProfileCache();
        skilltree.SkillTreeProgress.clearProfileCache();
        item.ItemSystem.clearProfileCache();
        resetForShutdown();
    }

    /** Restore the pre-profile save directory on shutdown. */
    public static synchronized void resetForShutdown() {
        if (active == null) return;
        if (priorSaveDirectory == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", priorSaveDirectory);
        active = null;
        saveDirectory = null;
        priorSaveDirectory = null;
    }
}
