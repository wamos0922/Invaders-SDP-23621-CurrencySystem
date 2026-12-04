package screen;

import engine.Frame;
import engine.StoryMode;
import engine.StorySaveManager;
import engine.soundEngine.MenuSounds;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import story.StoryFont;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/** GOG-111: menu for the active Story Mode profile. */
@SuppressWarnings("serial")
public final class StoryOptionsPanel extends JPanel {
    public static final int CODE = 111;
    public static final class Choice {
        public static final Choice CONTINUE = new Choice(0), NEW_GAME = new Choice(0), BACK = new Choice(0);
        public final int replayLevel;
        private Choice(int replayLevel) { this.replayLevel = replayLevel; }
        private static Choice replay(int level) { return new Choice(level); }
    }
    enum Page { HOME, NEW_GAME_CONFIRM, LEVELS }
    private static final int WIDTH = 448, HEIGHT = 520;
    private static final Color GREEN = Color.GREEN;
    private static final Color MUTED = new Color(150, 155, 170);
    private static final Color LOCKED = new Color(100, 105, 120);
    private static final String[] HOME = {"Continue", "New Game", "Level"};
    private final int checkpoint;
    private final boolean completed, hasProfile, started, live;
    private final Consumer<Choice> done;
    private final Starfield stars;
    private final Timer timer;
    private Page page = Page.HOME;
    private int selected;
    private boolean finished, mousePressedHere, enterPressedHere, spacePressedHere;

    private StoryOptionsPanel(StorySaveManager.Slot slot, Consumer<Choice> done) {
        this(slot != null, slot == null ? 1 : slot.level,
                slot != null && slot.completed, slot != null && slot.started, done, true);
    }

    // No audio, timer or asset loading in headless regression tests.
    StoryOptionsPanel(boolean hasProfile, int checkpoint, boolean completed, boolean started,
                      Consumer<Choice> done, boolean live) {
        this.hasProfile = hasProfile;
        this.checkpoint = checkpoint;
        this.completed = completed;
        this.started = started;
        this.done = done;
        this.live = live;
        selected = canContinue() ? 0 : hasProfile ? 1 : 2;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setDoubleBuffered(true);
        stars = live ? new Starfield(WIDTH, HEIGHT) : null;
        timer = new Timer(33, e -> {
            if (!finished && stars != null) { stars.update(); repaint(); }
        });
        bind("UP", "up", () -> move(-1));
        bind("W", "upW", () -> move(-1));
        bind("DOWN", "down", () -> move(1));
        bind("LEFT", "left", () -> moveLevel(-1, 0));
        bind("RIGHT", "right", () -> moveLevel(1, 0));
        bind("S", "downS", () -> move(1));
        bind("pressed ENTER", "enterPress", () -> enterPressedHere = true);
        bind("released ENTER", "enter", () -> {
            if (enterPressedHere) { enterPressedHere = false; confirm(); }
        });
        bind("pressed SPACE", "spacePress", () -> spacePressedHere = true);
        bind("released SPACE", "space", () -> {
            if (spacePressedHere) { spacePressedHere = false; confirm(); }
        });
        bind("ESCAPE", "back", this::back);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { mouse(e, false); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) mousePressedHere = true;
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && mousePressedHere) {
                    mousePressedHere = false;
                    mouse(e, true);
                }
            }
        });
    }

    /** Opens the submenu in the existing window, from Core's game thread. */
    public static Choice showIn(Frame frame, StorySaveManager.Slot slot) {
        if (SwingUtilities.isEventDispatchThread())
            throw new IllegalStateException("Story menu must run on the game thread");
        CountDownLatch closed = new CountDownLatch(1);
        AtomicReference<Choice> result = new AtomicReference<>(Choice.BACK);
        SwingUtilities.invokeLater(() -> {
            Container content = frame.getContentPane();
            LayoutManager layout = content.getLayout();
            StoryOptionsPanel panel = new StoryOptionsPanel(slot, choice -> {
                result.set(choice);
                try {
                    content.removeAll();
                    content.setLayout(layout);
                    content.revalidate();
                    content.repaint();
                    frame.requestFocusInWindow();
                } finally { closed.countDown(); }
            });
            content.removeAll();
            content.setLayout(new BorderLayout());
            content.add(panel, BorderLayout.CENTER);
            content.revalidate();
            content.repaint();
            panel.requestFocusInWindow();
            panel.timer.start();
            SoundManager.getInstance().playBgm(Sound.BGM_TITLE);
        });
        boolean interrupted = false;
        for (;;) {
            try { closed.await(); break; }
            catch (InterruptedException ex) { interrupted = true; }
        }
        if (interrupted) Thread.currentThread().interrupt();
        return result.get();
    }

    private void bind(String key, String name, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), name);
        getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!finished) action.run();
            }
        });
    }

    boolean canContinue() { return hasProfile && started && !completed && checkpoint >= 1
            && checkpoint <= StoryMode.TOTAL_LEVELS + 1; }
    int clearedLevels() { return !hasProfile ? 0 : completed ? StoryMode.TOTAL_LEVELS
            : Math.min(StoryMode.TOTAL_LEVELS, Math.max(0, checkpoint - 1)); }
    Page getPage() { return page; }
    int getSelected() { return selected; }

    private boolean enabled(int index) {
        return page != Page.HOME || index == 2 || (index == 0 ? canContinue() : hasProfile);
    }
    private void changeSelection(int index) {
        if (index != selected) {
            selected = index;
            if (live) MenuSounds.playMove();
            repaint();
        }
    }
    private void move(int delta) {
        if (page == Page.LEVELS) { moveLevel(0, delta); return; }
        int count = page == Page.HOME ? HOME.length : 2;
        int next = selected;
        for (int i = 0; i < count; i++) {
            next = Math.floorMod(next + delta, count);
            if (enabled(next)) { changeSelection(next); return; }
        }
    }
    private void moveLevel(int dx, int dy) {
        if (page != Page.LEVELS || selected < 0) return;
        int col = selected % 8 + dx, row = selected / 8 + dy;
        if (col < 0 || col >= 8 || row < 0) return;
        int next = row * 8 + col;
        if (next < clearedLevels()) changeSelection(next);
    }
    private void confirm() {
        if (finished) return;
        if (page == Page.LEVELS) {
            if (selected >= 0 && selected < clearedLevels()) finish(Choice.replay(selected + 1));
            return;
        }
        if (!enabled(selected)) return;
        if (page == Page.NEW_GAME_CONFIRM) {
            if (selected == 1) finish(Choice.NEW_GAME);
            else back();
            return;
        }
        switch (selected) {
            case 0: finish(Choice.CONTINUE); break;
            case 1: page = Page.NEW_GAME_CONFIRM; selected = 0; repaint(); break;
            case 2: page = Page.LEVELS; selected = clearedLevels() > 0 ? 0 : -1; repaint(); break;
            default: break;
        }
    }
    private void back() {
        if (page == Page.HOME) { finish(Choice.BACK); return; }
        int previous = page == Page.LEVELS ? 2 : 1;
        page = Page.HOME;
        selected = previous;
        repaint();
    }
    private void finish(Choice choice) {
        if (finished) return;
        finished = true;
        timer.stop();
        if (live && choice != Choice.BACK) SoundManager.getInstance().stopBgm();
        done.accept(choice);
    }

    private void mouse(MouseEvent e, boolean click) {
        if (finished || getWidth() <= 0 || getHeight() <= 0) return;
        int x = e.getX() * WIDTH / getWidth();
        int y = e.getY() * HEIGHT / getHeight();
        if (x >= 55 && x <= WIDTH - 55 && y >= 452 && y <= 490) {
            if (click) back(); return;
        }
        if (page == Page.LEVELS) {
            int col = (x - 39) / 47, row = (y - 175) / 42;
            if (x < 39 || y < 175 || col >= 8 || row >= 5
                    || (x - 39) % 47 >= 40 || (y - 175) % 42 >= 32) return;
            int index = row * 8 + col;
            if (index < clearedLevels()) {
                changeSelection(index);
                if (click) confirm();
            }
            return;
        }
        if (x < 55 || x > WIDTH - 55) return;
        int count = page == Page.HOME ? HOME.length : 2;
        int first = page == Page.HOME ? 215 : 282;
        for (int i = 0; i < count; i++) {
            int baseline = first + i * 52;
            if (y >= baseline - 25 && y < baseline + 13 && enabled(i)) {
                changeSelection(i);
                if (click) confirm();
                return;
            }
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.scale(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            drawBackground(g);
            centered(g, page == Page.LEVELS ? "LEVEL" : "STORY MODE", 90, 24, GREEN);
            g.setColor(new Color(65, 125, 75));
            g.drawLine(65, 125, WIDTH - 65, 125);
            if (page == Page.HOME) {
                centered(g, "SELECT AN OPTION", 147, 12, MUTED);
                for (int i = 0; i < HOME.length; i++) row(g, HOME[i], 215 + i * 52, i);
                String progress = !hasProfile ? "NO ACTIVE PROFILE" : completed ? "STORY COMPLETE"
                        : !started ? "NO STORY STARTED"
                        : checkpoint > StoryMode.TOTAL_LEVELS ? "RESUME SAVED ENDING"
                        : "SAVED CHECKPOINT: LEVEL " + checkpoint;
                centered(g, progress, 394, 11, MUTED);
            } else if (page == Page.NEW_GAME_CONFIRM) {
                centered(g, "START A NEW GAME?", 180, 16, Color.WHITE);
                centered(g, "Story progress and run stats will reset.", 211, 10, MUTED);
                centered(g, "Your profile, currency and items stay.", 231, 10, MUTED);
                row(g, "Cancel", 282, 0);
                row(g, "Start New Game", 334, 1);
            } else {
                centered(g, "SELECT A CLEARED LEVEL", 147, 13, MUTED);
                drawLevels(g);
                centered(g, clearedLevels() == 0 ? "Clear a level to unlock replay."
                        : "Replay cleared levels / no rewards or save changes.", 430, 10, MUTED);
            }
            centered(g, "< Back", 477, 14, GREEN);
            centered(g, page == Page.LEVELS ? "ARROWS MOVE   ENTER / SPACE PLAY   ESC BACK"
                    : "W/S OR ARROWS    SPACE SELECT    ESC BACK", 501, 9, MUTED);
        } finally { g.dispose(); }
    }
    private void drawLevels(Graphics2D g) {
        int cleared = clearedLevels();
        for (int level = 1; level <= StoryMode.TOTAL_LEVELS; level++) {
            int x = 39 + ((level - 1) % 8) * 47, y = 175 + ((level - 1) / 8) * 42;
            boolean focused = level - 1 == selected && level <= cleared;
            Color color = level <= cleared ? GREEN : LOCKED;
            g.setColor(focused ? new Color(30, 95, 48) : new Color(8, 12, 22, 220));
            g.fillRect(x, y, 40, 32);
            g.setColor(color);
            g.drawRect(x, y, 40, 32);
            if (focused) { g.setColor(Color.WHITE); g.drawRect(x - 2, y - 2, 44, 36); }
            Font f = StoryFont.regular(12); g.setFont(f);
            String number = String.valueOf(level);
            g.drawString(number, x + (40 - g.getFontMetrics().stringWidth(number)) / 2, y + 20);
        }
        centered(g, "GREEN: PLAYABLE    GRAY: LOCKED", 400, 10, MUTED);
    }
    private void row(Graphics2D g, String label, int y, int i) {
        boolean focus = selected == i;
        centered(g, focus ? "> " + label + " <" : label, y,
                focus ? 17 : 14, !enabled(i) ? LOCKED : focus ? GREEN : Color.WHITE);
    }
    private void centered(Graphics2D g, String text, int y, int size, Color color) {
        g.setFont(size == 24 ? StoryFont.bold(size) : StoryFont.regular(size));
        g.setColor(color);
        g.drawString(text, (WIDTH - g.getFontMetrics().stringWidth(text)) / 2, y);
    }
    private void drawBackground(Graphics2D g) {
        if (stars == null) return;
        g.drawImage(stars.getNebula(), 0, 0, WIDTH, HEIGHT, null);
        for (Planet p : stars.getPlanets()) g.drawImage(p.getFrame(), p.getX(), p.getY(), null);
        int unit = stars.getStarPixel();
        for (int i = 0; i < stars.getCount(); i++) {
            int x = stars.getX(i), y = stars.getY(i), arm = stars.getArm(i);
            g.setColor(stars.getColor(i));
            g.fillRect(x - arm * unit, y, (2 * arm + 1) * unit, unit);
            g.fillRect(x, y - arm * unit, unit, (2 * arm + 1) * unit);
        }
        // Keep text readable over the decorative planets.
        g.setColor(new Color(0, 0, 0, 110));
        g.fillRect(0, 65, WIDTH, 450);
    }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }
}
