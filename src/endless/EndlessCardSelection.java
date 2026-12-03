package endless;

import java.util.List;

import engine.EndlessMode;
import engine.Frame;
import engine.GameState;
import screen.EndlessCardSelectionScreen;

/**
 * Installs the GOG-9 pick-one-of-three screen between Endless waves.
 *
 * Gameplay systems should query card ownership through this class rather than
 * depending on the mutable card manager.
 */
public final class EndlessCardSelection {
    public static final int WAVES_PER_SELECTION = 5;

    private static final EndlessCardManager CARD_MANAGER =
            new EndlessCardManager();

    private static Frame frame;
    private static int screenWidth;
    private static int screenHeight;
    private static int fps;
    private static int pickupCollectedWave = -1;
    private static SelectionOpener selectionOpener;

    /**
     * Small seam around the screen transition. Production uses Frame; tests
     * use a recording opener to exercise the actual level-cleared listener
     * without creating a Swing window.
     */
    interface SelectionOpener {
        void open(int width, int height, int framesPerSecond,
                EndlessCardManager manager, List<EndlessCard> choices);
    }

    private static final EndlessMode.LevelClearedListener LISTENER =
            new EndlessMode.LevelClearedListener() {
                @Override
                public GameState onLevelCleared(final GameState state,
                        final int clearedWave) {
                    if (!isSelectionWave(clearedWave)
                            || !consumePickupCollected(clearedWave))
                        return state;

                    List<EndlessCard> choices = CARD_MANAGER.generateChoices();
                    if (choices.isEmpty())
                        return state;

                    if (selectionOpener != null) {
                        selectionOpener.open(screenWidth, screenHeight, fps,
                                CARD_MANAGER, choices);
                    }
                    return state;
                }
            };

    private EndlessCardSelection() {
    }

    /**
     * Installs card selection for a new Endless run. The former five-wave
     * diamond checkpoint popup is intentionally not installed: GOG-141 now
     * banks pending diamonds and shows the reward summary when the run ends.
     */
    public static void install(final Frame gameFrame, final int width,
            final int height, final int framesPerSecond) {
        if (gameFrame == null)
            throw new IllegalArgumentException("gameFrame");

        frame = gameFrame;
        screenWidth = width;
        screenHeight = height;
        fps = framesPerSecond;
        selectionOpener = new SelectionOpener() {
            @Override
            public void open(final int screenWidth, final int screenHeight,
                    final int screenFps, final EndlessCardManager manager,
                    final List<EndlessCard> choices) {
                frame.setScreen(new EndlessCardSelectionScreen(
                        screenWidth, screenHeight, screenFps, manager, choices));
            }
        };
        installListenerForNewRun();
    }

    /**
     * Test-only installation path. It exercises the same listener and
     * selection flow without requiring a visible Swing Frame.
     */
    static void installForTesting(final int width, final int height,
            final int framesPerSecond, final SelectionOpener opener) {
        if (opener == null)
            throw new IllegalArgumentException("opener is required");

        frame = null;
        screenWidth = width;
        screenHeight = height;
        fps = framesPerSecond;
        selectionOpener = opener;
        installListenerForNewRun();
    }

    private static void installListenerForNewRun() {
        CARD_MANAGER.reset();
        pickupCollectedWave = -1;
        EndlessMode.removeLevelClearedListener(LISTENER);
        EndlessMode.addLevelClearedListener(LISTENER);
    }

    /** True for each fifth cleared wave, whether or not cards remain. */
    public static boolean isMilestoneWave(final int clearedWave) {
        return clearedWave > 0 && clearedWave % WAVES_PER_SELECTION == 0;
    }

    /**
     * True when this wave should produce a collectible card drop. Once every
     * available card is at its maximum level (including barrier lockout), no
     * more drops are spawned and the player is not left with an empty pickup.
     * No card drops after {@link EndlessMode#PROGRESSION_WAVES} (GOG-135).
     */
    public static boolean isSelectionWave(final int clearedWave) {
        return isMilestoneWave(clearedWave)
                && EndlessMode.isProgressionWave(clearedWave)
                && hasEligibleCards();
    }

    /** Whether at least one card can still be offered in this run. */
    public static boolean hasEligibleCards() {
        return !CARD_MANAGER.getEligibleCards().isEmpty();
    }

    /** Current level of a card: 0 if not acquired, otherwise 1-3. */
    public static int getCardLevel(final String cardId) {
        return CARD_MANAGER.getLevel(cardId);
    }

    /** Whether the player owns the specified card in this Endless run. */
    public static boolean ownsCard(final String cardId) {
        return CARD_MANAGER.ownsCard(cardId);
    }

    /** Whether either mutually exclusive barrier card has been acquired. */
    public static boolean hasBarrier() {
        return CARD_MANAGER.hasBarrier();
    }

    /** Called by GameScreen only after the player ship touches the card drop. */
    public static void markPickupCollected(final int clearedWave) {
        if (isSelectionWave(clearedWave))
            pickupCollectedWave = clearedWave;
    }

    /** Consumes the matching pickup so a skipped level cannot show the UI. */
    public static boolean consumePickupCollected(final int clearedWave) {
        if (pickupCollectedWave != clearedWave)
            return false;
        pickupCollectedWave = -1;
        return true;
    }

    /** Package-private access for regression tests; gameplay uses read-only queries. */
    static EndlessCardManager managerForTesting() {
        return CARD_MANAGER;
    }

    /** Clears all card ownership and pending pickup state at run end. */
    public static void reset() {
        CARD_MANAGER.reset();
        pickupCollectedWave = -1;
    }
}
