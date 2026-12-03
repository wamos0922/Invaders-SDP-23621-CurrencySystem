package screen;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import engine.Core;
import engine.CurrencyManager;
import engine.DiamondManager;
import engine.LevelRewards;
import engine.StoryBackgrounds;
import engine.StoryMode;
import engine.StorySaveManager;

/** GOG-100: presentation-only results of a successfully saved Story clear. */
public final class StoryLevelCompleteScreen extends Screen {
    private static final int INPUT_DELAY_MS = 500;
    private static final int W = 448, H = 520;
    private static final Rectangle CONTINUE = new Rectangle(34, 378, 380, 43);
    private static final Rectangle EXIT = new Rectangle(34, 433, 380, 39);
    private static final Color MUTED = new Color(170, 178, 190);
    private static final Color WHITE = Color.WHITE;
    private static final Color GOLD = new Color(255, 212, 76);
    private static final Color CYAN = new Color(74, 224, 255);
    private static final Color GREEN = new Color(80, 255, 105);

    /** Immutable snapshot: the view never awards currency or writes a save. */
    record Results(int level, int coins, int diamonds, int bonusCoins, int bonusDiamonds,
                   int coinBalance, int diamondBalance, int nextLevel,
                   boolean completed, boolean pendingPanels, boolean replay) {
        Results(int level, int coins, int diamonds, int bonusCoins, int bonusDiamonds,
                int coinBalance, int diamondBalance, int nextLevel,
                boolean completed, boolean pendingPanels) {
            this(level, coins, diamonds, bonusCoins, bonusDiamonds, coinBalance,
                    diamondBalance, nextLevel, completed, pendingPanels, false);
        }
        boolean finalLevel() { return level == StoryMode.TOTAL_LEVELS; }
        boolean boss() { return StoryMode.isBossLevel(level) && !finalLevel(); }
        boolean replayDone() { return replay && nextLevel == 0; }
        long totalCoins() { return (long) coins + bonusCoins; }
        long totalDiamonds() { return (long) diamonds + bonusDiamonds; }
        boolean hasBonus() { return bonusCoins > 0 || bonusDiamonds > 0; }
        String title() { return replayDone() ? "REPLAY COMPLETE" : finalLevel() ? "STORY COMPLETE" : boss() ? "BOSS DEFEATED" : "LEVEL CLEARED"; }
        String checkpoint() { return replay ? "CHECKPOINT UNCHANGED" : completed ? "STORY COMPLETION SAVED" : "CHECKPOINT SAVED"; }
        String destination() { return replayDone() ? "LAST UNLOCKED MISSION CLEARED" : completed ? "ALL MISSIONS COMPLETE" : "NEXT MISSION: LEVEL " + nextLevel; }
        String primary() { return replayDone() ? "RETURN TO STORY MENU" : finalLevel() ? "VIEW FINAL RESULTS" : pendingPanels ? "CONTINUE STORY" : "CONTINUE"; }
        String secondary() { return replay ? "EXIT REPLAY" : finalLevel() ? "RETURN TO MENU" : "SAVE & EXIT"; }
        String note() { return replay ? "NO REWARDS / SAVE UNCHANGED" : pendingPanels ? "STORY PANELS FOLLOW, EVEN ON EXIT" : "PROGRESS IS AUTOMATICALLY SAVED"; }
        Color accent() { return finalLevel() ? CYAN : boss() ? GOLD : GREEN; }
    }

    private final Results results;
    private final BufferedImage background;
    private long opened;
    private boolean selectedExit, didExit, controlsReleased;
    private boolean lastUp, lastDown, lastConfirm, lastEscape, lastMouse;

    public StoryLevelCompleteScreen(int width, int height, int fps, int clearedLevel,
                                    int diamondsEarned, int coinsEarned, LevelRewards.Reward bonus,
                                    StorySaveManager.Slot checkpoint) {
        this(width, height, fps, new Results(clearedLevel, Math.max(0, coinsEarned), Math.max(0, diamondsEarned),
                bonus == null ? 0 : bonus.getCoins(), bonus == null ? 0 : bonus.getDiamonds(),
                CurrencyManager.getInstance().getCoins(), DiamondManager.getInstance().getDiamonds(),
                checkpoint.level, checkpoint.completed, checkpoint.pendingCutscene != 0));
    }

    public static StoryLevelCompleteScreen forReplay(int width, int height, int fps,
                                                      int clearedLevel, int nextLevel) {
        return new StoryLevelCompleteScreen(width, height, fps,
                new Results(clearedLevel, 0, 0, 0, 0, 0, 0, nextLevel, false, false, true));
    }

    private StoryLevelCompleteScreen(int width, int height, int fps, Results results) {
        super(width, height, fps);
        this.results = results;
        background = StoryBackgrounds.forLevel(results.level());
        inputDelay = Core.getCooldown(INPUT_DELAY_MS);
    }

    @Override public int run() {
        opened = System.nanoTime();
        inputDelay.reset();
        return super.run();
    }
    public boolean didExit() { return didExit; }

    /** Match the exact painted button bounds, including scaled game canvases. */
    static int buttonAt(int width, int height, int x, int y) {
        if (width <= 0 || height <= 0) return -1;
        double px = x * (double) W / width, py = y * (double) H / height;
        return CONTINUE.contains(px, py) ? 0 : EXIT.contains(px, py) ? 1 : -1;
    }

    @Override protected void update() {
        super.update();
        draw();
        boolean up = inputManager.isKeyDown(KeyEvent.VK_UP) || inputManager.isKeyDown(KeyEvent.VK_W);
        boolean down = inputManager.isKeyDown(KeyEvent.VK_DOWN) || inputManager.isKeyDown(KeyEvent.VK_S);
        boolean confirm = inputManager.isKeyDown(KeyEvent.VK_SPACE) || inputManager.isKeyDown(KeyEvent.VK_ENTER);
        boolean escape = inputManager.isKeyDown(KeyEvent.VK_ESCAPE);
        boolean mouse = inputManager.isMousePressed();
        boolean pressedUp = up && !lastUp, pressedDown = down && !lastDown;
        boolean pressedConfirm = confirm && !lastConfirm, pressedEscape = escape && !lastEscape;
        boolean pressedMouse = mouse && !lastMouse;
        lastUp = up; lastDown = down; lastConfirm = confirm; lastEscape = escape; lastMouse = mouse;
        if (!controlsReleased) {
            controlsReleased = !up && !down && !confirm && !escape && !mouse;
            return;
        }
        if (!inputDelay.checkFinished()) return;
        int hit = buttonAt(width, height, inputManager.getMouseX(), inputManager.getMouseY());
        if (inputManager.isMouseMoved() && hit >= 0) selectedExit = hit == 1;
        if (pressedUp && !down) selectedExit = false;
        else if (pressedDown && !up) selectedExit = true;
        if (pressedEscape) choose(true);
        else if (pressedConfirm) choose(selectedExit);
        else if (pressedMouse && hit >= 0) choose(hit == 1);
    }

    private void choose(boolean exit) { selectedExit = exit; didExit = exit; isRunning = false; }
    private void draw() {
        drawManager.initDrawing(this);
        render(drawManager.getWorldGraphics(), width, height, drawManager.getPixelFont(14, false),
                background, results, selectedExit, (System.nanoTime() - opened) / 1_000_000);
        drawManager.completeDrawing(this);
    }

    static double fraction(long elapsed, int delay, int duration) {
        return Math.max(0, Math.min(1, (elapsed - delay) / (double) duration));
    }
    static long shownAmount(long amount, long elapsed) {
        return Math.round(amount * fraction(elapsed, 180, 420));
    }
    static int progressWidth(int level, long elapsed) {
        return (int) Math.round(340 * Math.max(0, Math.min(StoryMode.TOTAL_LEVELS, level))
                / (double) StoryMode.TOTAL_LEVELS * fraction(elapsed, 250, 450));
    }

    /** Render in logical coordinates; also used by the offscreen regression test. */
    static void render(Graphics2D target, int width, int height, Font font, BufferedImage background,
                       Results r, boolean exitSelected, long elapsed) {
        Graphics2D g = (Graphics2D) target.create();
        try {
            g.scale(width / (double) W, height / (double) H);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            Color accent = r.accent();
            g.setColor(new Color(5, 8, 14)); g.fillRect(0, 0, W, H);
            if (background != null) {
                g.drawImage(background, 0, 0, W, H, null);
                g.setColor(new Color(0, 0, 0, 152)); g.fillRect(0, 0, W, H);
            }
            for (int i = 0; i < 28; i++) {
                int x = (i * 97 + 13) % W, y = (int) ((i * 53L + Math.max(0, elapsed) / 75) % H);
                g.setColor(new Color(190, 216, 230, 35 + i % 3 * 20));
                g.fillRect(x, y, 1 + i % 2, 1 + i % 2);
            }
            // Arcade-style frame: corner brackets, not a full modern dashboard border.
            corners(g, 16, 15, 416, 490, accent);
            int act = StoryMode.getChapter(r.level());
            String eyebrow = r.replay() ? "STORY REPLAY  /  ACT " + act
                    : r.finalLevel() ? "FINAL MISSION / EARTH" : "STORY MODE  /  ACT " + act;
            text(g, font, eyebrow, 224, 36, 11, MUTED, 370);
            int slide = (int) (12 * (1 - fraction(elapsed, 0, 260)));
            text(g, font, r.title(), 224, 78 - slide, 28, r.finalLevel() ? GOLD : accent, 382);
            String sub = r.finalLevel() ? "HUMANITY IS FREE  /  LEVEL 40" : "LEVEL " + r.level() + " / " + StoryMode.TOTAL_LEVELS;
            text(g, font, sub, 224, 105, 13, WHITE, 370);
            // Small pixel chevrons and a thin divider echo the game's menu/HUD.
            g.setColor(accent);
            for (int i = 0; i < 3; i++) {
                g.fillRect(35 + i * 6, 115, 4, 3); g.fillRect(409 - i * 6, 115, 4, 3);
            }
            g.fillRect(59, 116, 330, 1);

            // One flat translucent results area, without rounded cards.
            g.setColor(new Color(0, 0, 0, 213)); g.fillRect(34, 128, 380, 239);
            g.setColor(new Color(70, 88, 102)); g.drawRect(34, 128, 379, 238);
            text(g, font, r.replay() ? "REPLAY - NO REWARDS" : "LEVEL CLEAR REWARD", 224, 151, 13, accent, 340);
            g.setColor(new Color(65, 77, 85)); g.drawLine(224, 163, 224, 223);
            coin(g, 84, 183); diamond(g, 274, 183);
            text(g, font, "+" + shownAmount(r.totalCoins(), elapsed), 151, 193, 26, GOLD, 103);
            text(g, font, "+" + shownAmount(r.totalDiamonds(), elapsed), 341, 193, 26, CYAN, 103);
            text(g, font, r.hasBonus() ? "TOTAL COINS" : "COINS COLLECTED", 129, 218, 11, WHITE, 177);
            text(g, font, r.hasBonus() ? "TOTAL DIAMONDS" : "DIAMONDS EARNED", 319, 218, 11, WHITE, 177);
            String bonus = r.replay() ? "NO NEW REWARDS" : r.hasBonus() ? "FIRST CLEAR: +" + r.bonusCoins() + " COINS / +" + r.bonusDiamonds() + " DIAMONDS"
                    : r.finalLevel() ? "NO NEW FIRST-CLEAR BONUS" : "REWARDS BANKED";
            text(g, font, bonus, 224, 239, 10, r.hasBonus() ? GOLD : GREEN, 350);
            text(g, font, r.replay() ? "WALLET UNCHANGED" : "TOTAL: " + r.coinBalance() + " COINS / " + r.diamondBalance() + " DIAMONDS", 224, 258, 11, MUTED, 350);
            g.setColor(new Color(65, 77, 85)); g.drawLine(48, 272, 399, 272);
            text(g, font, r.checkpoint(), 224, 296, 14, GREEN, 350);
            text(g, font, r.destination(), 224, 318, 12, WHITE, 350);
            text(g, font, r.level() + " / " + StoryMode.TOTAL_LEVELS + (r.replay() ? " REPLAY LEVEL" : " CLEARED"), 224, 340, 10, MUTED, 350);
            int filled = progressWidth(r.level(), elapsed);
            // Forty segments, with a slightly wider separator at each chapter boundary.
            for (int i = 0; i < StoryMode.TOTAL_LEVELS; i++) {
                int x = 54 + i * 340 / StoryMode.TOTAL_LEVELS;
                int end = 54 + (i + 1) * 340 / StoryMode.TOTAL_LEVELS;
                int w = end - x - ((i + 1) % 10 == 0 ? 3 : 1);
                g.setColor(new Color(37, 51, 53)); g.fillRect(x, 352, w, 5);
                int active = Math.max(0, Math.min(w, 54 + filled - x));
                g.setColor(GREEN); g.fillRect(x, 352, active, 5);
            }
            button(g, font, CONTINUE, r.primary(), !exitSelected);
            button(g, font, EXIT, r.secondary(), exitSelected);
            text(g, font, r.note(), 224, 487, 10, MUTED, 370);
            text(g, font, "W/S OR ARROWS  |  ENTER/SPACE  |  ESC", 224, 500, 10, MUTED, 370);
        } finally { g.dispose(); }
    }

    private static void corners(Graphics2D g, int x, int y, int w, int h, Color c) {
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 145));
        for (int dx : new int[]{x, x + w - 18}) {
            for (int dy : new int[]{y, y + h - 18}) {
                g.fillRect(dx, dy == y ? dy : dy + 16, 18, 2);
                g.fillRect(dx == x ? dx : dx + 16, dy, 2, 18);
            }
        }
    }
    private static void button(Graphics2D g, Font f, Rectangle b, String label, boolean selected) {
        g.setColor(selected ? new Color(5, 35, 14, 238) : new Color(0, 0, 0, 210));
        g.fillRect(b.x, b.y, b.width, b.height);
        g.setColor(selected ? GREEN : new Color(83, 90, 97));
        g.drawRect(b.x, b.y, b.width - 1, b.height - 1);
        if (selected) {
            g.fillRect(b.x + 1, b.y + 1, 3, b.height - 2);
            g.fillRect(b.x + b.width - 4, b.y + 1, 3, b.height - 2);
        }
        text(g, f, selected ? "> " + label + " <" : label, 224, b.y + b.height / 2 + 6, 16,
                selected ? GREEN : WHITE, b.width - 22);
    }
    private static void text(Graphics2D g, Font base, String s, int x, int baseline, int size, Color c, int maxWidth) {
        Font f = base.deriveFont(size >= 16 ? Font.BOLD : Font.PLAIN, (float) size);
        g.setFont(f); int sw = g.getFontMetrics().stringWidth(s);
        if (sw > maxWidth) g.setFont(f.deriveFont(size * maxWidth / (float) sw));
        g.setColor(c); g.drawString(s, x - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }
    private static void coin(Graphics2D g, int x, int y) {
        g.setColor(new Color(150, 99, 25));
        g.fillRect(x - 8, y - 12, 16, 24); g.fillRect(x - 12, y - 8, 24, 16);
        g.setColor(GOLD);
        g.fillRect(x - 7, y - 9, 14, 18); g.fillRect(x - 9, y - 6, 18, 12);
        g.setColor(new Color(176, 117, 24)); g.fillRect(x - 1, y - 6, 3, 12);
        g.setColor(new Color(255, 245, 167)); g.fillRect(x - 6, y - 8, 5, 2);
    }
    private static void diamond(Graphics2D g, int x, int y) {
        int[] xs = {x-12, x-6, x+6, x+12, x}, ys = {y-4,y-10,y-10,y-4,y+12};
        g.setColor(CYAN); g.fillPolygon(xs, ys, 5);
        g.setColor(new Color(23, 135, 184)); g.fillPolygon(new int[]{x,x+12,x},new int[]{y-4,y-4,y+12},3);
        g.setColor(WHITE); g.drawLine(x-12,y-4,x+12,y-4); g.drawLine(x-6,y-10,x,y+12);
    }
}
