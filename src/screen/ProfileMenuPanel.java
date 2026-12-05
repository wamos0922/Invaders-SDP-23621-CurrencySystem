package screen;

import engine.StorySaveManager;
import engine.soundEngine.MenuSounds;
import story.StoryFont;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Startup profile selector (New Game / Load File / Exit). */
public final class ProfileMenuPanel extends JPanel {

    public static final class Choice {
        public final boolean newGame;
        public final StorySaveManager.Slot slot;
        private Choice(boolean create, StorySaveManager.Slot save) {
            this.newGame = create;
            this.slot = save;
        }
        public static Choice newGame() { return new Choice(true, null); }
        public static Choice load(StorySaveManager.Slot slot) { return new Choice(false, slot); }
    }

    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;
    private static final int ROW_HEIGHT = 37;
    private static final int VISIBLE_SAVES = 7;
    private static final Color GREEN = Color.GREEN;
    private static final Color WHITE = Color.WHITE;
    private static final Color GRAY = new Color(145, 150, 155);

    private static final Font TITLE_FONT = StoryFont.bold(24);
    private static final Font NORMAL_FONT = StoryFont.regular(14);
    private static final Font SELECTED_FONT = StoryFont.regular(17);
    private static final Font SMALL_FONT = StoryFont.regular(10);

    private final Consumer<Choice> onSelected;
    private final Starfield starfield;
    private final Timer timer;
    private final List<String> options = new ArrayList<>();
    private final List<StorySaveManager.Slot> saves = new ArrayList<>();

    private boolean showingSaves;
    private boolean deletingProfiles;
    private boolean finished;
    private boolean enterPressedHere, spacePressedHere;
    private int pressedRow = -1;
    private int selected;
    private int scrollOffset;

    // GOG-194: modal state belongs to this panel, not a second Swing window.
    private static final int CONFIRM_CANCEL = 0;
    private static final int CONFIRM_DELETE = 1;
    private static final Rectangle CANCEL_BUTTON = new Rectangle(66, 307, 144, 38);
    private static final Rectangle DELETE_BUTTON = new Rectangle(238, 307, 144, 38);
    private StorySaveManager.Slot pendingDelete;
    private int confirmSelection = CONFIRM_CANCEL;

    public ProfileMenuPanel(Consumer<Choice> callback) {
        this.onSelected = callback;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setDoubleBuffered(true);
        starfield = new Starfield(WIDTH, HEIGHT);
        setupKeyboard();
        setupMouse();
        showHome();
        timer = new Timer(33, e -> {
            if (!finished) {
                starfield.update();
                repaint();
            }
        });
        timer.start();
        SwingUtilities.invokeLater(this::requestFocusInWindow);
    }

    private void showHome() {
        showingSaves = false;
        deletingProfiles = false;
        saves.clear();
        options.clear();
        options.add("New Game");
        options.add("Load File");
        options.add("Delete Profile");
        options.add("Exit");
        selected = 0;
        scrollOffset = 0;
        repaint();
    }

    private void showSaves(boolean deleting) {
        List<StorySaveManager.Slot> loaded;
        try {
            loaded = StorySaveManager.list();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not load saves:\n" + ex.getMessage(),
                    "Load Error", JOptionPane.ERROR_MESSAGE);
            showHome(); // Do not retain stale choices after a failed refresh.
            return;
        }
        saves.clear();
        saves.addAll(loaded);
        showingSaves = true;
        deletingProfiles = deleting;
        options.clear();
        for (StorySaveManager.Slot slot : saves) options.add(slot.name);
        options.add("Back");
        selected = 0;
        scrollOffset = 0;
        repaint();
    }

    private void setupKeyboard() {
        bind("UP", "up", () -> move(-1));
        bind("W", "upW", () -> move(-1));
        bind("DOWN", "down", () -> move(1));
        bind("S", "downS", () -> move(1));
        bind("LEFT", "confirmLeft", () -> { if (pendingDelete != null) selectConfirmation(CONFIRM_CANCEL); });
        bind("A", "confirmA", () -> { if (pendingDelete != null) selectConfirmation(CONFIRM_CANCEL); });
        bind("RIGHT", "confirmRight", () -> { if (pendingDelete != null) selectConfirmation(CONFIRM_DELETE); });
        bind("D", "confirmD", () -> { if (pendingDelete != null) selectConfirmation(CONFIRM_DELETE); });
        bind("pressed ENTER", "enterPress", () -> enterPressedHere = true);
        bind("released ENTER", "enter", () -> {
            if (enterPressedHere) { enterPressedHere = false; confirm(); }
        });
        bind("pressed SPACE", "spacePress", () -> spacePressedHere = true);
        bind("released SPACE", "space", () -> {
            if (spacePressedHere) { spacePressedHere = false; confirm(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                enterPressedHere = false;
                spacePressedHere = false;
            }
        });
        bind("ESCAPE", "back", this::back);
    }

    private void bind(String key, String id, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), id);
        getActionMap().put(id, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!finished) action.run();
            }
        });
    }

    private void move(int by) {
        if (finished || options.isEmpty()) return;
        if (pendingDelete != null) {
            selectConfirmation(Math.floorMod(confirmSelection + by, 2));
            return;
        }
        selected = Math.floorMod(selected + by, options.size());
        if (showingSaves) {
            if (selected < scrollOffset) scrollOffset = selected;
            if (selected >= scrollOffset + VISIBLE_SAVES)
                scrollOffset = selected - VISIBLE_SAVES + 1;
        }
        MenuSounds.playMove();
        repaint();
    }

    private void confirm() {
        if (finished || options.isEmpty()) return;
        if (pendingDelete != null) {
            resolveDeletion();
            return;
        }
        if (!showingSaves) {
            if (selected == 0) finish(Choice.newGame());
            else if (selected == 1) showSaves(false);
            else if (selected == 2) showSaves(true);
            else finish(null);
            return;
        }
        if (selected == options.size() - 1) {
            showHome();
        } else if (selected >= 0 && selected < saves.size()) {
            StorySaveManager.Slot slot = saves.get(selected);
            if (deletingProfiles) confirmDeletion(slot);
            else finish(Choice.load(slot));
        }
    }

    /** GOG-194: open the confirmation inside the game; Cancel is always the default. */
    private void confirmDeletion(StorySaveManager.Slot slot) {
        pendingDelete = slot;
        confirmSelection = CONFIRM_CANCEL;
        clearConfirmationInput();
        repaint();
    }

    private void clearConfirmationInput() {
        // Prevent the key or mouse press that opened the overlay from confirming it.
        enterPressedHere = false;
        spacePressedHere = false;
        pressedRow = -1;
    }

    private void closeDeletion() {
        pendingDelete = null;
        confirmSelection = CONFIRM_CANCEL;
        clearConfirmationInput();
        repaint();
    }

    private void selectConfirmation(int index) {
        if (index < CONFIRM_CANCEL || index > CONFIRM_DELETE || index == confirmSelection) return;
        confirmSelection = index;
        MenuSounds.playMove();
        repaint();
    }

    private void resolveDeletion() {
        StorySaveManager.Slot slot = pendingDelete;
        boolean confirmed = confirmSelection == CONFIRM_DELETE;
        closeDeletion();
        if (!confirmed || slot == null) return;
        try {
            StorySaveManager.delete(slot);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not finish deleting profile:\n" + ex.getMessage(),
                    "Delete Error", JOptionPane.ERROR_MESSAGE);
        }
        showSaves(true); // Refresh even if cleanup reported an error.
        requestFocusInWindow();
    }

    private void back() {
        if (pendingDelete != null) closeDeletion();
        else if (showingSaves) showHome();
        else finish(null);
    }

    private void finish(Choice choice) {
        if (finished) return;
        finished = true;
        timer.stop();
        if (onSelected != null) onSelected.accept(choice);
    }

    private void setupMouse() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                selectMouse(mouseRow(e));
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    pressedRow = mouseRow(e);
                    selectMouse(pressedRow);
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                int row = mouseRow(e);
                int pressed = pressedRow;
                pressedRow = -1;
                if (row >= 0 && row == pressed) {
                    selectMouse(row);
                    confirm();
                }
            }
        });
        addMouseWheelListener(e -> {
            if (showingSaves && !finished && pendingDelete == null) {
                int wheel = e.getWheelRotation();
                if (wheel != 0) move(wheel > 0 ? 1 : -1);
            }
        });
    }

    private int mouseRow(MouseEvent e) {
        if (finished || getWidth() <= 0 || getHeight() <= 0) return -1;
        int x = (int) (e.getX() * WIDTH / (double) getWidth());
        int y = (int) (e.getY() * HEIGHT / (double) getHeight());
        // The underlying profile rows are not interactive while the overlay is open.
        if (pendingDelete != null) {
            if (CANCEL_BUTTON.contains(x, y)) return CONFIRM_CANCEL;
            if (DELETE_BUTTON.contains(x, y)) return CONFIRM_DELETE;
            return -1;
        }
        if (x < 45 || x > WIDTH - 45) return -1;
        int firstY = showingSaves ? 188 : 265;
        int visible = showingSaves ? Math.min(VISIBLE_SAVES,
                options.size() - scrollOffset) : options.size();
        for (int row = 0; row < visible; row++) {
            int baseline = firstY + row * ROW_HEIGHT;
            if (y >= baseline - 25 && y < baseline + 12)
                return showingSaves ? scrollOffset + row : row;
        }
        return -1;
    }

    private void selectMouse(int index) {
        if (finished) return;
        if (pendingDelete != null) {
            selectConfirmation(index);
            return;
        }
        if (index < 0 || index >= options.size() || selected == index) return;
        selected = index;
        MenuSounds.playMove();
        repaint();
    }

    @Override protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D) original.create();
        g.scale(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        drawStarfield(g);
        drawHeading(g);
        if (showingSaves) drawSaves(g);
        else drawHome(g);
        g.setColor(GRAY);
        g.setFont(SMALL_FONT);
        center(g, "ARROWS / W S  |  ENTER  |  ESC BACK", HEIGHT - 24);
        if (pendingDelete != null) drawDeleteConfirmation(g);
        g.dispose();
    }

    private void drawDeleteConfirmation(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 195));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(new Color(12, 17, 27));
        g.fillRect(36, 153, 376, 234);
        g.setColor(new Color(185, 65, 65));
        g.drawRect(36, 153, 375, 233);
        g.drawLine(53, 200, 395, 200);
        g.setFont(TITLE_FONT);
        g.setColor(new Color(255, 85, 85));
        center(g, "DELETE PROFILE?", 186);
        g.setFont(NORMAL_FONT);
        g.setColor(WHITE);
        center(g, "Permanently delete", 224);
        String name = pendingDelete.name;
        FontMetrics metrics = g.getFontMetrics();
        if (metrics.stringWidth(name) > 328) {
            while (!name.isEmpty() && metrics.stringWidth(name + "...") > 328)
                name = name.substring(0, name.length() - 1);
            name += "...";
        }
        center(g, name, 246);
        g.setFont(SMALL_FONT);
        g.setColor(GRAY);
        center(g, "Progress, currency, equipment and settings", 271);
        center(g, "will be permanently lost.", 286);
        drawConfirmationButton(g, CANCEL_BUTTON, "CANCEL", CONFIRM_CANCEL, GREEN);
        drawConfirmationButton(g, DELETE_BUTTON, "DELETE", CONFIRM_DELETE, new Color(255, 85, 85));
        g.setFont(SMALL_FONT);
        g.setColor(GRAY);
        center(g, "ARROWS / WASD | ENTER / SPACE | ESC CANCEL", 369);
    }

    private void drawConfirmationButton(Graphics2D g, Rectangle bounds,
                                        String label, int index, Color accent) {
        boolean highlighted = confirmSelection == index;
        g.setColor(highlighted ? new Color(37, 42, 51) : new Color(18, 24, 35));
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        g.setColor(highlighted ? accent : GRAY);
        g.drawRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1);
        g.setFont(highlighted ? SELECTED_FONT : NORMAL_FONT);
        String text = highlighted ? "> " + label + " <" : label;
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, bounds.x + (bounds.width - metrics.stringWidth(text)) / 2,
                bounds.y + (bounds.height - metrics.getHeight()) / 2 + metrics.getAscent());
    }

    private void drawStarfield(Graphics2D g) {
        BufferedImage nebula = starfield.getNebula();
        g.drawImage(nebula, 0, 0, WIDTH, HEIGHT, null);
        for (Planet planet : starfield.getPlanets()) {
            g.drawImage(planet.getFrame(), planet.getX(), planet.getY(), null);
        }
        int unit = starfield.getStarPixel();
        for (int i = 0; i < starfield.getCount(); i++) {
            int x = starfield.getX(i), y = starfield.getY(i);
            g.setColor(starfield.getColor(i));
            g.fillRect(x, y, unit, unit);
            for (int j = 1; j <= starfield.getArm(i); j++) {
                if (j > 2 && j % 2 == 1) continue;
                g.fillRect(x + j * unit, y, unit, unit);
                g.fillRect(x - j * unit, y, unit, unit);
                g.fillRect(x, y + j * unit, unit, unit);
                g.fillRect(x, y - j * unit, unit, unit);
            }
        }
    }

    private void drawHeading(Graphics2D g) {
        g.setColor(deletingProfiles ? Color.RED : GREEN);
        g.setFont(TITLE_FONT);
        center(g, deletingProfiles ? "DELETE PROFILE" : "SELECT PROFILE", 90);
        g.setColor(GRAY);
        g.setFont(NORMAL_FONT);
        center(g, deletingProfiles ? "CHOOSE A PROFILE TO DELETE"
                : showingSaves ? "LOAD FILE" : "SELECT AN OPTION", 125);
        g.setColor(new Color(65, 125, 75));
        g.drawLine(65, 145, WIDTH - 65, 145);
    }

    private void drawHome(Graphics2D g) {
        for (int i = 0; i < options.size(); i++) {
            row(g, options.get(i), 265 + i * ROW_HEIGHT, i == selected);
        }
    }

    private void drawSaves(Graphics2D g) {
        if (saves.isEmpty()) {
            g.setFont(NORMAL_FONT);
            g.setColor(WHITE);
            center(g, "NO SAVED GAMES", 170);
        }
        int visible = Math.min(VISIBLE_SAVES, options.size() - scrollOffset);
        for (int i = 0; i < visible; i++) {
            int index = scrollOffset + i;
            String name = options.get(index);
            if (index < saves.size()) {
                StorySaveManager.Slot slot = saves.get(index);
                name += slot.completed ? " - COMPLETE" : " - LV " + slot.level;
            }
            row(g, name, 188 + i * ROW_HEIGHT, index == selected);
        }
        g.setColor(GRAY);
        g.setFont(SMALL_FONT);
        if (scrollOffset > 0) center(g, "^ MORE ABOVE ^", 163);
        if (scrollOffset + VISIBLE_SAVES < options.size())
            center(g, "v MORE BELOW v", 470);
    }

    private void row(Graphics2D g, String text, int y, boolean highlighted) {
        g.setFont(highlighted ? SELECTED_FONT : NORMAL_FONT);
        g.setColor(highlighted ? GREEN : WHITE);
        String label = highlighted ? "> " + text + " <" : text;
        FontMetrics fm = g.getFontMetrics();
        while (label.length() > 4 && fm.stringWidth(label) > WIDTH - 30)
            label = label.substring(0, label.length() - 4) + "...";
        center(g, label, y);
    }

    private void center(Graphics2D g, String text, int baseline) {
        FontMetrics m = g.getFontMetrics();
        g.drawString(text, (WIDTH - m.stringWidth(text)) / 2, baseline);
    }

    @Override public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }
}
