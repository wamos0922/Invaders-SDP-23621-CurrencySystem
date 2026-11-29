package engine;

import java.awt.KeyboardFocusManager;
import java.awt.KeyEventDispatcher;
import java.awt.event.KeyEvent;

/** Launches the real game, with its actual menus, modes, profiles and saves. */
public final class DeveloperGame {
    private static boolean levelActive, skipHeld, skipPending;

    private DeveloperGame() { }

    // Keep the physical-key latch across screens, so holding F7 never skips
    // a second level even when the game's InputManager releases all keys.
    static synchronized boolean handleSkipKey(int eventId, int keyCode) {
        if (keyCode != KeyEvent.VK_F7) return false;
        if (eventId == KeyEvent.KEY_PRESSED) {
            if (!skipHeld && levelActive) skipPending = true;
            skipHeld = true;
        } else if (eventId == KeyEvent.KEY_RELEASED) {
            skipHeld = false;
        }
        return true;
    }

    public static synchronized void beginLevelSkipInput() {
        levelActive = true;
        skipPending = false;
    }

    public static synchronized void endLevelSkipInput() {
        levelActive = false;
        skipPending = false;
    }

    public static synchronized boolean consumeLevelSkip() {
        boolean requested = levelActive && skipPending;
        skipPending = false;
        return requested;
    }

    public static void main(String[] args) {
        // Set before Core/GameScreen initialization; no normal launcher changes.
        System.setProperty("game.testerMode", "true");
        System.setProperty("game.invincible", "true");
        System.setProperty("game.developer", "true");
        System.setProperty("superweapon.invincible", "true");
        for (String arg : args) {
            if (arg.startsWith("--level=")) {
                int level = Integer.parseInt(arg.substring("--level=".length()));
                if (level < 1 || level > 40) throw new IllegalArgumentException("Level must be 1-40");
                System.setProperty("game.startLevel", Integer.toString(level));
            }
        }
        System.out.println("Developer game: no stamina charge; no life loss from attacks.");
        System.out.println("Uses real saves and rewards: select a separate test profile.");
        System.out.println("F7: skip current Story level or Endless wave (release before next skip).");
        System.out.println("Level 40: F8 defeats Commander; F8 again in fight breaks shield; F9 defeats Superweapon.");
        KeyboardFocusManager keyboard = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        KeyEventDispatcher listener = event -> handleSkipKey(event.getID(), event.getKeyCode());
        keyboard.addKeyEventDispatcher(listener);
        try {
            Core.main(args);
        } finally {
            keyboard.removeKeyEventDispatcher(listener);
            endLevelSkipInput();
        }
    }
}
