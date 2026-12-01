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
    private static final Color MUTED = new Color(166, 185, 201);
    private static final Color WHITE = new Color(235, 243, 248);
    private static final Color GOLD = new Color(255, 211, 126);
    private static final Color CYAN = new Color(137, 230, 255);
    private static final Color GREEN = new Color(137, 251, 172);

    /** Immutable snapshot: the view never awards currency or writes a save. */
    record Results(int level, int coins, int diamonds, int bonusCoins, int bonusDiamonds,
                   int coinBalance, int diamondBalance, int nextLevel,
                   boolean completed, boolean pendingPanels) {
        boolean finalLevel() { return level == StoryMode.TOTAL_LEVELS; }
        boolean boss() { return StoryMode.isBossLevel(level) && !finalLevel(); }
        long totalCoins() { return (long) coins + bonusCoins; }
        long totalDiamonds() { return (long) diamonds + bonusDiamonds; }
        boolean hasBonus() { return bonusCoins > 0 || bonusDiamonds > 0; }
        String title() { return finalLevel() ? "STORY COMPLETE" : boss() ? "BOSS DEFEATED" : "LEVEL CLEARED"; }
        String checkpoint() { return completed ? "STORY COMPLETION SAVED" : "CHECKPOINT SAVED"; }
        String destination() { return completed ? "ALL MISSIONS COMPLETE" : "NEXT MISSION: LEVEL " + nextLevel; }
        String primary() { return finalLevel() ? "VIEW FINAL RESULTS" : pendingPanels ? "CONTINUE STORY" : "CONTINUE"; }
        String secondary() { return finalLevel() ? "RETURN TO MENU" : "SAVE & EXIT"; }
        String note() { return pendingPanels ? "STORY PANELS FOLLOW, EVEN ON EXIT" : "PROGRESS IS AUTOMATICALLY SAVED"; }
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
        super(width, height, fps);
        results = new Results(clearedLevel, Math.max(0, coinsEarned), Math.max(0, diamondsEarned),
                bonus == null ? 0 : bonus.getCoins(), bonus == null ? 0 : bonus.getDiamonds(),
                CurrencyManager.getInstance().getCoins(), DiamondManager.getInstance().getDiamonds(),
                checkpoint.level, checkpoint.completed, checkpoint.pendingCutscene != 0);
        background = StoryBackgrounds.forLevel(clearedLevel);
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
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color accent = r.accent();
            g.setPaint(new GradientPaint(0, 0, new Color(21, 35, 49), 0, H, new Color(6, 10, 18)));
            g.fillRect(0, 0, W, H);
            if (background != null) {
                g.drawImage(background, 0, 0, W, H, null);
                g.setColor(new Color(5, 9, 16, 214)); g.fillRect(0, 0, W, H);
            }
            for (int i = 0; i < 42; i++) {
                int x = (i * 97 + 13) % W, y = (int) ((i * 53L + Math.max(0, elapsed) / 55) % H);
                g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 35 + i % 4 * 12));
                g.fillRect(x, y, 1 + i % 2, 1 + i % 2);
            }
            g.setColor(new Color(51, 76, 91)); g.drawRect(17, 15, 414, 490);
            int act = StoryMode.getChapter(r.level());
            String eyebrow = r.finalLevel() ? "FINAL MISSION / EARTH" : "STORY MODE  /  ACT " + act;
            text(g, font, eyebrow, 224, 39, 12, MUTED, 370);
            int slide = (int) (12 * (1 - fraction(elapsed, 0, 260)));
            text(g, font, r.title(), 224, 81 - slide, 29, r.finalLevel() ? GOLD : accent, 380);
            String sub = r.finalLevel() ? "HUMANITY IS FREE  /  LEVEL 40" : "LEVEL " + r.level() + " / " + StoryMode.TOTAL_LEVELS;
            text(g, font, sub, 224, 108, 13, WHITE, 370);
            card(g, 34, 129, 380, 143, new Color(15, 26, 39), new Color(61, 86, 103));
            text(g, font, "MISSION REWARDS", 224, 151, 12, MUTED, 340);
            g.setColor(new Color(58, 77, 89)); g.drawLine(224, 163, 224, 223);
            coin(g, 89, 183); diamond(g, 279, 183);
            text(g, font, "+" + shownAmount(r.totalCoins(), elapsed), 151, 193, 25, GOLD, 103);
            text(g, font, "+" + shownAmount(r.totalDiamonds(), elapsed), 341, 193, 25, CYAN, 103);
            text(g, font, r.hasBonus() ? "TOTAL COINS" : "COINS COLLECTED", 129, 218, 11, WHITE, 177);
            text(g, font, r.hasBonus() ? "TOTAL DIAMONDS" : "DIAMONDS EARNED", 319, 218, 11, WHITE, 177);
            String bonus = r.hasBonus() ? "INCLUDES FIRST CLEAR: +" + r.bonusCoins() + " COINS / +" + r.bonusDiamonds() + " DIAMONDS"
                    : r.finalLevel() ? "NO NEW FIRST-CLEAR BONUS" : "REWARDS BANKED";
            text(g, font, bonus, 224, 239, 10, r.hasBonus() ? GOLD : GREEN, 350);
            text(g, font, "WALLET: " + r.coinBalance() + " COINS / " + r.diamondBalance() + " DIAMONDS", 224, 258, 11, MUTED, 350);
            card(g, 34, 286, 380, 78, new Color(12, 31, 27), new Color(47, 102, 75));
            text(g, font, r.checkpoint(), 224, 308, 14, GREEN, 350);
            text(g, font, r.destination(), 224, 328, 12, WHITE, 350);
            text(g, font, r.level() + " / " + StoryMode.TOTAL_LEVELS + " CLEARED", 224, 345, 10, MUTED, 350);
            g.setColor(new Color(40, 66, 55)); g.fillRect(54, 352, 340, 5);
            g.setColor(GREEN); g.fillRect(54, 352, progressWidth(r.level(), elapsed), 5);
            button(g, font, CONTINUE, r.primary(), !exitSelected, accent);
            button(g, font, EXIT, r.secondary(), exitSelected, accent);
            text(g, font, r.note(), 224, 487, 10, MUTED, 370);
            text(g, font, "W/S OR ARROWS  |  ENTER/SPACE  |  ESC", 224, 500, 10, MUTED, 370);
        } finally { g.dispose(); }
    }

    private static void card(Graphics2D g, int x, int y, int w, int h, Color fill, Color edge) {
        g.setColor(fill); g.fillRoundRect(x, y, w, h, 8, 8);
        g.setColor(edge); g.drawRoundRect(x, y, w - 1, h - 1, 8, 8);
    }
    private static void button(Graphics2D g, Font f, Rectangle b, String label, boolean selected, Color accent) {
        card(g, b.x, b.y, b.width, b.height, selected ? new Color(31, 51, 52) : new Color(17, 26, 38),
                selected ? accent : new Color(73, 89, 103));
        if (selected) { g.setColor(accent); g.fillRect(b.x + 3, b.y + 5, 3, b.height - 10); }
        text(g, f, (selected ? "> " : "") + label, 224, b.y + b.height / 2 + 6, 16,
                selected ? accent : WHITE, b.width - 22);
    }
    private static void text(Graphics2D g, Font base, String s, int x, int baseline, int size, Color c, int maxWidth) {
        Font f = base.deriveFont(size >= 16 ? Font.BOLD : Font.PLAIN, (float) size);
        g.setFont(f); int sw = g.getFontMetrics().stringWidth(s);
        if (sw > maxWidth) g.setFont(f.deriveFont(size * maxWidth / (float) sw));
        g.setColor(c); g.drawString(s, x - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }
    private static void coin(Graphics2D g, int x, int y) {
        g.setColor(GOLD); g.fillOval(x - 11, y - 11, 22, 22);
        g.setColor(new Color(157, 107, 38)); g.drawOval(x - 8, y - 8, 16, 16); g.fillRect(x - 1, y - 6, 3, 12);
    }
    private static void diamond(Graphics2D g, int x, int y) {
        int[] xs = {x-13, x-7, x+7, x+13, x}, ys = {y-3,y-10,y-10,y-3,y+12};
        g.setColor(CYAN); g.fillPolygon(xs, ys, 5);
        g.setColor(WHITE); g.drawLine(x-13,y-3,x+13,y-3); g.drawLine(x-7,y-10,x,y+12); g.drawLine(x+7,y-10,x,y+12);
    }
}
