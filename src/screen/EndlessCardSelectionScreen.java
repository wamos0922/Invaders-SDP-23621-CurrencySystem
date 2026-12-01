package screen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

import endless.EndlessCard;
import endless.EndlessCardManager;
import endless.EndlessCardVisuals;

/**
 * GOG-9 pick-one-of-three UI with category frames and live card information.
 */
public final class EndlessCardSelectionScreen extends Screen {
    private static final long CENTRAL_SPIN_MILLIS = 3000L;
    private static final long SPLIT_MILLIS = 650L;
    private static final int CARD_WIDTH = 154;
    private static final int CARD_HEIGHT = 207;
    private static final int TOP_ROW_Y = 62;
    private static final int BOTTOM_ROW_Y = 288;
    private static final int TOP_LEFT_X = 61;
    private static final int TOP_RIGHT_X = 233;
    private static final int BOTTOM_X = 147;

    private static final Color TEXT = new Color(255, 244, 220);
    private static final Color SELECTED = new Color(255, 224, 92);

    private final EndlessCardManager cardManager;
    private final List<EndlessCard> choices;
    private final long animationStartedAt;

    private int selectedIndex;
    private boolean waitingForInputRelease;
    private boolean previousMouseDown;
    private boolean previousConfirmDown;
    private boolean previousLeftDown;
    private boolean previousRightDown;
    private boolean previousOneDown;
    private boolean previousTwoDown;
    private boolean previousThreeDown;

    // Track mouse movement so a stationary pointer cannot override keyboard navigation.
    private int previousMouseX = Integer.MIN_VALUE;
    private int previousMouseY = Integer.MIN_VALUE;

    public EndlessCardSelectionScreen(final int width, final int height,
            final int fps, final EndlessCardManager manager,
            final List<EndlessCard> cardChoices) {
        super(width, height, fps);
        if (manager == null || cardChoices == null || cardChoices.isEmpty())
            throw new IllegalArgumentException("manager and cardChoices are required");
        this.cardManager = manager;
        this.choices = cardChoices;
        this.selectedIndex = 0;
        this.animationStartedAt = System.currentTimeMillis();
        this.waitingForInputRelease = true;
        this.previousMouseDown = inputManager.isLeftMousePressed();
        this.previousConfirmDown = isConfirmDown();
        this.previousLeftDown = isLeftDown();
        this.previousRightDown = isRightDown();
        this.previousOneDown = inputManager.isKeyDown(KeyEvent.VK_1);
        this.previousTwoDown = inputManager.isKeyDown(KeyEvent.VK_2);
        this.previousThreeDown = inputManager.isKeyDown(KeyEvent.VK_3);
        this.previousMouseX = inputManager.getMouseX();
        this.previousMouseY = inputManager.getMouseY();
    }

    @Override
    public final int run() {
        super.run();
        return this.returnCode;
    }

    @Override
    protected final void update() {
        super.update();
        draw();

        boolean mouseDown = inputManager.isLeftMousePressed();
        boolean confirmDown = isConfirmDown();
        boolean leftDown = isLeftDown();
        boolean rightDown = isRightDown();
        boolean oneDown = inputManager.isKeyDown(KeyEvent.VK_1);
        boolean twoDown = inputManager.isKeyDown(KeyEvent.VK_2);
        boolean threeDown = inputManager.isKeyDown(KeyEvent.VK_3);

        if (waitingForInputRelease) {
            if (!mouseDown && !confirmDown && !leftDown && !rightDown
                    && !oneDown && !twoDown && !threeDown)
                waitingForInputRelease = false;
            rememberInput(mouseDown, confirmDown, leftDown, rightDown,
                    oneDown, twoDown, threeDown);
            return;
        }

        if (!isSelectionReady()) {
            rememberInput(mouseDown, confirmDown, leftDown, rightDown,
                    oneDown, twoDown, threeDown);
            return;
        }

        int mouseX = inputManager.getMouseX();
        int mouseY = inputManager.getMouseY();
        boolean mouseMoved = mouseX != previousMouseX
                || mouseY != previousMouseY;

        if (mouseMoved) {
            int hovered = cardAt(mouseX, mouseY);
            if (hovered >= 0)
                selectedIndex = hovered;
        }

        previousMouseX = mouseX;
        previousMouseY = mouseY;

        if (oneDown && !previousOneDown) {
            chooseIndex(0);
        } else if (twoDown && !previousTwoDown) {
            chooseIndex(1);
        } else if (threeDown && !previousThreeDown) {
            chooseIndex(2);
        } else if (leftDown && !previousLeftDown) {
            selectedIndex = Math.max(0, selectedIndex - 1);
        } else if (rightDown && !previousRightDown) {
            selectedIndex = Math.min(choices.size() - 1, selectedIndex + 1);
        } else if (confirmDown && !previousConfirmDown) {
            chooseIndex(selectedIndex);
        } else if (mouseDown && !previousMouseDown) {
            int clicked = cardAt(mouseX, mouseY);
            if (clicked >= 0)
                chooseIndex(clicked);
        }

        rememberInput(mouseDown, confirmDown, leftDown, rightDown,
                oneDown, twoDown, threeDown);
    }

    private boolean isConfirmDown() {
        return inputManager.isKeyDown(KeyEvent.VK_SPACE)
                || inputManager.isKeyDown(KeyEvent.VK_ENTER);
    }

    private boolean isLeftDown() {
        return inputManager.isKeyDown(KeyEvent.VK_LEFT)
                || inputManager.isKeyDown(KeyEvent.VK_A);
    }

    private boolean isRightDown() {
        return inputManager.isKeyDown(KeyEvent.VK_RIGHT)
                || inputManager.isKeyDown(KeyEvent.VK_D);
    }

    private void rememberInput(final boolean mouseDown,
            final boolean confirmDown, final boolean leftDown,
            final boolean rightDown, final boolean oneDown,
            final boolean twoDown, final boolean threeDown) {
        previousMouseDown = mouseDown;
        previousConfirmDown = confirmDown;
        previousLeftDown = leftDown;
        previousRightDown = rightDown;
        previousOneDown = oneDown;
        previousTwoDown = twoDown;
        previousThreeDown = threeDown;
    }

    private long elapsed() {
        return System.currentTimeMillis() - animationStartedAt;
    }

    private boolean isSelectionReady() {
        return elapsed() >= CENTRAL_SPIN_MILLIS + SPLIT_MILLIS;
    }

    private void chooseIndex(final int index) {
        if (index < 0 || index >= choices.size() || !isSelectionReady())
            return;
        if (cardManager.selectCard(choices.get(index).getId()))
            this.isRunning = false;
    }

    private int cardAt(final int mouseX, final int mouseY) {
        if (!isSelectionReady())
            return -1;
        int[][] bounds = {
            { TOP_LEFT_X, TOP_ROW_Y },
            { TOP_RIGHT_X, TOP_ROW_Y },
            { BOTTOM_X, BOTTOM_ROW_Y }
        };
        for (int i = 0; i < choices.size(); i++) {
            int x = bounds[i][0];
            int y = bounds[i][1];
            if (mouseX >= x && mouseX < x + CARD_WIDTH
                    && mouseY >= y && mouseY < y + CARD_HEIGHT)
                return i;
        }
        return -1;
    }

    private void draw() {
        drawManager.initDrawing(this);
        Graphics2D g = drawManager.getWorldGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        long time = elapsed();
        if (time < CENTRAL_SPIN_MILLIS) {
            drawCentralSpin(g, time);
        } else {
            drawManager.drawCenteredRegularString(this, "Choose One", 34, TEXT);
            drawManager.drawCenteredRegularString(this,
                    "Select one card to continue", 50, TEXT);
            drawSeparatedCards(g, time - CENTRAL_SPIN_MILLIS);
        }

        if (isSelectionReady())
            drawManager.drawKeyHints(this,
                    "click a card | 1-3 select | arrows move | space confirm");
        drawManager.completeDrawing(this);
    }

    /** One small card spins on its vertical axis and grows for three seconds. */
    private void drawCentralSpin(final Graphics2D g, final long time) {
        double p = Math.max(0.0, Math.min(1.0,
                time / (double) CENTRAL_SPIN_MILLIS));
        double eased = p * p * (3.0 - 2.0 * p);
        int w = (int) Math.round(25 + (CARD_WIDTH - 25) * eased);
        int h = (int) Math.round(34 + (CARD_HEIGHT - 34) * eased);
        double angle = time / (double) CENTRAL_SPIN_MILLIS
                * Math.PI * 2.0 * 5.5;
        BufferedImage frame = EndlessCardVisuals.pickupFrame();
        EndlessCardVisuals.drawFlip(g, frame, width / 2.0, height / 2.0,
                w, h, angle, p < 0.25);
        if (p > 0.72) {
            drawPlaceholder(g, null, width / 2 - w / 2,
                    height / 2 - h / 2, w, h, false);
        }
    }

    /** The centre card separates into two upper choices and one lower choice. */
    private void drawSeparatedCards(final Graphics2D g, final long splitTime) {
        double p = Math.max(0.0, Math.min(1.0,
                splitTime / (double) SPLIT_MILLIS));
        double eased = 1.0 - Math.pow(1.0 - p, 3.0);
        int[][] target = {
            { TOP_LEFT_X, TOP_ROW_Y },
            { TOP_RIGHT_X, TOP_ROW_Y },
            { BOTTOM_X, BOTTOM_ROW_Y }
        };
        double[][] origins = {
            { width / 2.0 - CARD_WIDTH / 2.0, height / 2.0 - CARD_HEIGHT / 2.0 },
            { width / 2.0 - CARD_WIDTH / 2.0, height / 2.0 - CARD_HEIGHT / 2.0 },
            { width / 2.0 - CARD_WIDTH / 2.0, height / 2.0 - CARD_HEIGHT / 2.0 }
        };

        for (int i = 0; i < choices.size(); i++) {
            double x = origins[i][0]
                    + (target[i][0] - origins[i][0]) * eased;
            double y = origins[i][1]
                    + (target[i][1] - origins[i][1]) * eased;
            double angle = (1.0 - eased) * Math.PI * 2.0 * (i % 2 == 0 ? 1 : -1);
            EndlessCard card = choices.get(i);
            int nextLevel = cardManager.getLevel(card.getId()) + 1;
            BufferedImage art = EndlessCardVisuals.cardArt(
                    card.getId(), nextLevel);
            boolean selected = i == selectedIndex && isSelectionReady();
            if (art != null) {
                EndlessCardVisuals.drawFlip(g, art,
                        x + CARD_WIDTH / 2.0, y + CARD_HEIGHT / 2.0,
                        CARD_WIDTH, CARD_HEIGHT, angle, false);
                if (selected) {
                    Color oldColor = g.getColor();
                    Stroke oldStroke = g.getStroke();
                    g.setColor(SELECTED);
                    g.setStroke(new BasicStroke(3f));
                    g.drawRect((int) Math.round(x) + 2,
                            (int) Math.round(y) + 2,
                            CARD_WIDTH - 4, CARD_HEIGHT - 4);
                    g.setColor(oldColor);
                    g.setStroke(oldStroke);
                }
            } else {
                BufferedImage frame = EndlessCardVisuals.frame(
                        card.getCategory());
                EndlessCardVisuals.drawFlip(g, frame,
                        x + CARD_WIDTH / 2.0, y + CARD_HEIGHT / 2.0,
                        CARD_WIDTH, CARD_HEIGHT, angle, false);
                drawPlaceholder(g, card, (int) Math.round(x),
                        (int) Math.round(y), CARD_WIDTH, CARD_HEIGHT, selected);
            }
        }
    }

    private void drawPlaceholder(final Graphics2D g, final EndlessCard card,
            final int x, final int y, final int w, final int h,
            final boolean selected) {
        // Match the blank image window and text panels in the new pixel-art frame.
        if (selected) {
            g.setColor(SELECTED);
            g.setStroke(new BasicStroke(3f));
            g.drawRect(x + 2, y + 2, w - 4, h - 4);
        }
        // A small pixel-art landscape icon stands in for the future card art.
        int iconCenterX = x + w / 2;
        int iconTop = y + (int) (h * 0.245);
        g.setColor(new Color(255, 228, 105));
        g.fillRect(iconCenterX + 7, iconTop + 2, 4, 4);
        g.setColor(new Color(255, 240, 170));
        g.drawRect(iconCenterX - 13, iconTop, 26, 18);
        g.drawLine(iconCenterX - 10, iconTop + 14,
                iconCenterX - 3, iconTop + 7);
        g.drawLine(iconCenterX - 3, iconTop + 7,
                iconCenterX + 2, iconTop + 12);
        g.drawLine(iconCenterX + 2, iconTop + 12,
                iconCenterX + 8, iconTop + 5);
        g.drawLine(iconCenterX + 8, iconTop + 5,
                iconCenterX + 11, iconTop + 14);

        if (card == null) {
            // The central reveal is intentionally generic until the choices split.
            g.setColor(new Color(255, 242, 200));
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(8, w / 16)));
            drawCentered(g, "CARD", x + w / 2, y + (int) (h * 0.505));
            return;
        }

        int textWidth = Math.max(1, w - 20);
        int nameFontSize = Math.max(8, Math.min(11, w / 14));
        g.setColor(new Color(255, 242, 200));
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, nameFontSize));
        drawWrappedCentered(g, card.getName(), x + w / 2,
                y + (int) (h * 0.505), textWidth, 2);

        int nextLevel = cardManager.getLevel(card.getId()) + 1;
        g.setColor(new Color(255, 224, 92));
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.max(7, w / 19)));
        drawCentered(g, "LEVEL " + nextLevel, x + w / 2,
                y + (int) (h * 0.585));

        g.setColor(new Color(245, 230, 220));
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, Math.max(6, w / 22)));
        drawWrappedCentered(g, card.getDescription(), x + w / 2,
                y + (int) (h * 0.665), textWidth, 4);
    }

    /**
     * Draws centered, word-wrapped text without allowing it to spill outside
     * the card's text panel. Long descriptions are clipped by the line limit.
     */
    private static void drawWrappedCentered(final Graphics2D g,
            final String text, final int centerX, final int firstBaselineY,
            final int maxWidth, final int maxLines) {
        if (text == null || text.trim().isEmpty() || maxLines <= 0)
            return;

        FontMetrics metrics = g.getFontMetrics();
        String[] words = text.trim().split("\\s+");
        StringBuilder line = new StringBuilder();
        int lineNumber = 0;
        int lineHeight = metrics.getHeight();

        for (int i = 0; i < words.length; i++) {
            String candidate = line.length() == 0
                    ? words[i] : line.toString() + " " + words[i];

            if (metrics.stringWidth(candidate) <= maxWidth) {
                line.setLength(0);
                line.append(candidate);
                continue;
            }

            if (line.length() > 0) {
                drawCentered(g, line.toString(), centerX,
                        firstBaselineY + lineNumber * lineHeight);
                lineNumber++;
                line.setLength(0);
            }

            // Break an unusually long individual word rather than drawing
            // beyond the card frame.
            String word = words[i];
            while (metrics.stringWidth(word) > maxWidth && word.length() > 1) {
                int splitAt = word.length() - 1;
                while (splitAt > 1
                        && metrics.stringWidth(word.substring(0, splitAt)) > maxWidth)
                    splitAt--;
                if (lineNumber >= maxLines)
                    return;
                drawCentered(g, word.substring(0, splitAt), centerX,
                        firstBaselineY + lineNumber * lineHeight);
                lineNumber++;
                word = word.substring(splitAt);
            }
            line.append(word);

            if (lineNumber >= maxLines && i < words.length - 1)
                return;
        }

        if (line.length() > 0 && lineNumber < maxLines)
            drawCentered(g, line.toString(), centerX,
                    firstBaselineY + lineNumber * lineHeight);
    }

    private static void drawCentered(final Graphics2D g, final String text,
            final int centerX, final int baselineY) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, baselineY);
    }
}
