package story;

import engine.ProfileSession;
import engine.StorySaveManager;
import engine.soundEngine.MenuSounds;
import screen.Planet;
import screen.Starfield;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Name entry at profile creation.
 * When StoryMode invokes this class after a profile was selected, it
 * immediately reuses the chosen name instead of asking for it again.
 */
public final class NameEntryPanel extends JPanel {
    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;
    private static final int MAX_NAME_LENGTH = 20;
    private static final Color GREEN = Color.GREEN;
    private static final Color WHITE = Color.WHITE;
    private static final Color GRAY = Color.GRAY;
    private static final Font TITLE_FONT = StoryFont.bold(24);
    private static final Font HEADING_FONT = StoryFont.regular(16);
    private static final Font INPUT_FONT = StoryFont.regular(18);
    private static final Font MENU_FONT = StoryFont.regular(16);
    private static final Font HINT_FONT = StoryFont.regular(10);

    private final JTextField nameField;
    private final Consumer<String> onConfirmed;
    private final Starfield starfield;
    private final Timer timer;
    private boolean continueSelected;
    private boolean finished;
    private boolean enterPressedHere, spacePressedHere, mousePressedHere;
    private final boolean live;

    public NameEntryPanel(Consumer<String> callback) {
        this(callback, true);
    }

    // Disable animation/audio and automatic profile reuse for isolated UI tests.
    NameEntryPanel(Consumer<String> callback, boolean live) {
        this.onConfirmed = callback;
        this.live = live;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setLayout(null);
        setFocusable(true);
        setDoubleBuffered(true);
        starfield = live ? new Starfield(WIDTH, HEIGHT) : null;
        setFocusTraversalKeysEnabled(false);

        nameField = new JTextField();
        nameField.setFont(INPUT_FONT);
        nameField.setForeground(WHITE);
        nameField.setBackground(new Color(8, 8, 17));
        nameField.setCaretColor(GREEN);
        nameField.setSelectionColor(new Color(35, 105, 45));
        nameField.setHorizontalAlignment(JTextField.CENTER);
        nameField.setOpaque(true);
        nameField.setBorder(BorderFactory.createLineBorder(GREEN, 2));
        ((AbstractDocument) nameField.getDocument()).setDocumentFilter(
                new NameLimitFilter());
        nameField.setFocusTraversalKeysEnabled(false);
        nameField.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                continueSelected = false;
                repaint();
            }
            @Override public void focusLost(FocusEvent e) { clearConfirmation(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                continueSelected = true;
                repaint();
            }
            @Override public void focusLost(FocusEvent e) { clearConfirmation(); }
        });
        add(nameField);
        setupKeyboard();
        setupMouse();

        timer = new Timer(33, e -> {
            if (!finished && starfield != null) {
                starfield.update();
                repaint();
            }
        });
        if (!live) return;
        timer.start();

        StorySaveManager.Slot active = ProfileSession.getActive();
        if (active != null) {
            // StoryMode's existing name-entry stage becomes a no-op.
            SwingUtilities.invokeLater(() -> finish(active.name));
        } else {
            SwingUtilities.invokeLater(nameField::requestFocusInWindow);
        }
    }

    @Override public void doLayout() {
        super.doLayout();
        double sx = getWidth() / (double) WIDTH;
        double sy = getHeight() / (double) HEIGHT;
        nameField.setBounds((int) (74 * sx), (int) (269 * sy),
                (int) (300 * sx), (int) (48 * sy));
    }

    private void setupKeyboard() {
        // Navigation must never consume ordinary characters in the text field.
        bind(this, WHEN_IN_FOCUSED_WINDOW, "ESCAPE", "cancel", () -> {
            if (ProfileSession.getActive() == null) finish(null);
            else selectName();
        });
        for (JComponent target : new JComponent[]{this, nameField}) {
            bind(target, WHEN_FOCUSED, "DOWN", "selectContinue", this::selectContinue);
            bind(target, WHEN_FOCUSED, "UP", "selectName", this::selectName);
            bind(target, WHEN_FOCUSED, "TAB", "toggleFocus", this::toggleSelection);
            bind(target, WHEN_FOCUSED, "shift TAB", "toggleFocusBack", this::toggleSelection);
            bind(target, WHEN_FOCUSED, "pressed ENTER", "enterPress", () -> enterPressedHere = true);
            bind(target, WHEN_FOCUSED, "released ENTER", "enterRelease", () -> {
                if (enterPressedHere) { enterPressedHere = false; confirmName(); }
            });
        }
        // Space remains a regular typed character in the JTextField.
        bind(this, WHEN_FOCUSED, "pressed SPACE", "spacePress", () -> spacePressedHere = true);
        bind(this, WHEN_FOCUSED, "released SPACE", "spaceRelease", () -> {
            if (spacePressedHere && continueSelected) confirmName();
            spacePressedHere = false;
        });
    }

    private void bind(JComponent target, int condition, String key, String id, Runnable action) {
        target.getInputMap(condition).put(KeyStroke.getKeyStroke(key), id);
        target.getActionMap().put(id, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!finished) action.run();
            }
        });
    }

    private void clearConfirmation() {
        enterPressedHere = false;
        spacePressedHere = false;
    }

    private void toggleSelection() {
        if (continueSelected) selectName();
        else selectContinue();
    }

    private void selectContinue() {
        clearConfirmation();
        if (!continueSelected && live) MenuSounds.playMove();
        continueSelected = true;
        requestFocusInWindow();
        repaint();
    }

    private void selectName() {
        clearConfirmation();
        if (continueSelected && live) MenuSounds.playMove();
        continueSelected = false;
        nameField.requestFocusInWindow();
        repaint();
    }

    private boolean overContinue(MouseEvent e) {
        int x = (int) (e.getX() * WIDTH / (double) Math.max(1, getWidth()));
        int y = (int) (e.getY() * HEIGHT / (double) Math.max(1, getHeight()));
        return x >= 90 && x <= WIDTH - 90 && y >= 355 && y <= 410;
    }

    private void setupMouse() {
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                mousePressedHere = !finished && SwingUtilities.isLeftMouseButton(e) && overContinue(e);
                if (mousePressedHere) selectContinue();
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    boolean confirm = mousePressedHere && overContinue(e);
                    mousePressedHere = false;
                    if (confirm) confirmName();
                }
            }
        });
    }

    private void confirmName() {
        if (finished) return;
        String name = nameField.getText().trim();
        if (name.isEmpty()) name = "Protagonist";
        finish(name);
    }

    private void finish(String name) {
        if (finished) return;
        finished = true;
        timer.stop();
        if (onConfirmed != null) onConfirmed.accept(name);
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
        drawBackground(g);
        g.setColor(GREEN);
        g.setFont(TITLE_FONT);
        center(g, "NEW PROFILE", 90);
        g.setFont(HEADING_FONT);
        g.setColor(GRAY);
        center(g, "PILOT NAME", 126);
        g.setColor(new Color(65, 125, 75));
        g.drawLine(65, 145, WIDTH - 65, 145);
        g.setColor(WHITE);
        g.setFont(HEADING_FONT);
        center(g, "YOUR IDENTITY", 210);
        g.setFont(HINT_FONT);
        g.setColor(GRAY);
        center(g, "WHAT SHOULD WE CALL YOU, PILOT?", 239);
        center(g, "BLANK = PROTAGONIST", 339);
        g.setFont(MENU_FONT);
        g.setColor(continueSelected ? GREEN : WHITE);
        center(g, continueSelected ? "> CONTINUE <" : "CONTINUE", 388);
        g.setColor(GRAY);
        g.setFont(HINT_FONT);
        center(g, "TYPE NAME  |  ARROWS / TAB MOVE", HEIGHT - 45);
        center(g, "ENTER / SPACE SELECT  |  ESC CANCEL", HEIGHT - 27);
        g.dispose();
    }

    private void drawBackground(Graphics2D g) {
        if (starfield == null) return;
        BufferedImage nebula = starfield.getNebula();
        g.drawImage(nebula, 0, 0, WIDTH, HEIGHT, null);
        for (Planet p : starfield.getPlanets())
            g.drawImage(p.getFrame(), p.getX(), p.getY(), null);
        int unit = starfield.getStarPixel();
        for (int i = 0; i < starfield.getCount(); i++) {
            int x = starfield.getX(i), y = starfield.getY(i);
            g.setColor(starfield.getColor(i));
            g.fillRect(x, y, unit, unit);
            for (int d = 1; d <= starfield.getArm(i); d++) {
                if (d > 2 && d % 2 == 1) continue;
                g.fillRect(x + d * unit, y, unit, unit);
                g.fillRect(x - d * unit, y, unit, unit);
                g.fillRect(x, y + d * unit, unit, unit);
                g.fillRect(x, y - d * unit, unit, unit);
            }
        }
    }

    private void center(Graphics2D g, String text, int baseline) {
        FontMetrics m = g.getFontMetrics();
        g.drawString(text, (WIDTH - m.stringWidth(text)) / 2, baseline);
    }

    private static final class NameLimitFilter extends DocumentFilter {
        @Override public void insertString(FilterBypass fb, int offset, String text,
                                           AttributeSet attrs) throws BadLocationException {
            if (text == null) return;
            if (fb.getDocument().getLength() + text.length() <= MAX_NAME_LENGTH)
                super.insertString(fb, offset, text, attrs);
        }
        @Override public void replace(FilterBypass fb, int offset, int length, String text,
                                      AttributeSet attrs) throws BadLocationException {
            if (text == null) return;
            if (fb.getDocument().getLength() - length + text.length() <= MAX_NAME_LENGTH)
                super.replace(fb, offset, length, text, attrs);
        }
    }

    @Override public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }
}
