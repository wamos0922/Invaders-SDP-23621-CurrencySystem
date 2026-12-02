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
    private static final long CAROUSEL_REVEAL_MILLIS = 700L;
    private static final long CAROUSEL_SLIDE_MILLIS = 1000L;
    private static final double CARD_ASPECT = 880.0 / 1200.0;

    private static final Color TEXT = new Color(255, 244, 220);
    private static final Color SELECTED = new Color(255, 224, 92);

    private final EndlessCardManager cardManager;
    private final List<EndlessCard> choices;
    private final long animationStartedAt;

    private int selectedIndex;
    private int previousSelectedIndex;
    private long selectionChangedAt;
    private boolean waitingForInputRelease;
    private boolean previousMouseDown;
    private boolean previousConfirmDown;
    private boolean previousLeftDown;
    private boolean previousRightDown;
    private boolean previousOneDown;
    private boolean previousTwoDown;
    private boolean previousThreeDown;

    public EndlessCardSelectionScreen(final int width, final int height,
            final int fps, final EndlessCardManager manager,
            final List<EndlessCard> cardChoices) {
        super(width, height, fps);
        if (manager == null || cardChoices == null || cardChoices.isEmpty())
            throw new IllegalArgumentException("manager and cardChoices are required");
        this.cardManager = manager;
        this.choices = cardChoices;
        this.selectedIndex = Math.min(1, cardChoices.size() - 1);
        this.previousSelectedIndex = this.selectedIndex;
        this.selectionChangedAt = System.currentTimeMillis();
        this.animationStartedAt = System.currentTimeMillis();
        this.waitingForInputRelease = true;
        this.previousMouseDown = inputManager.isLeftMousePressed();
        this.previousConfirmDown = isConfirmDown();
        this.previousLeftDown = isLeftDown();
        this.previousRightDown = isRightDown();
        this.previousOneDown = inputManager.isKeyDown(KeyEvent.VK_1);
        this.previousTwoDown = inputManager.isKeyDown(KeyEvent.VK_2);
        this.previousThreeDown = inputManager.isKeyDown(KeyEvent.VK_3);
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
        // Hovering previews does not commit a choice; side clicks slide
        // to that card, while clicking the centred card confirms it.
        if (oneDown && !previousOneDown) {
            chooseIndex(0);
        } else if (twoDown && !previousTwoDown) {
            chooseIndex(1);
        } else if (threeDown && !previousThreeDown) {
            chooseIndex(2);
        } else if (leftDown && !previousLeftDown) {
            setSelectedIndex((selectedIndex + choices.size() - 1) % choices.size());
        } else if (rightDown && !previousRightDown) {
            setSelectedIndex((selectedIndex + 1) % choices.size());
        } else if (confirmDown && !previousConfirmDown) {
            chooseIndex(selectedIndex);
        } else if (mouseDown && !previousMouseDown) {
            int clicked = cardAt(mouseX, mouseY);
            if (clicked == selectedIndex) {
                chooseIndex(clicked);
            } else if (clicked >= 0) {
                setSelectedIndex(clicked);
            }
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

    private void setSelectedIndex(final int index) {
        if (index == selectedIndex || index < 0 || index >= choices.size())
            return;
        previousSelectedIndex = selectedIndex;
        selectedIndex = index;
        selectionChangedAt = System.currentTimeMillis();
    }

    private long elapsed() {
        return System.currentTimeMillis() - animationStartedAt;
    }

    private boolean isSelectionReady() {
        return elapsed() >= CENTRAL_SPIN_MILLIS + CAROUSEL_REVEAL_MILLIS
                && System.currentTimeMillis() - selectionChangedAt >= CAROUSEL_SLIDE_MILLIS;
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
        int centerX = width / 2;
        int centerY = carouselCenterY();
        int cardWidth = carouselCardWidth();
        int cardHeight = (int) Math.round(cardWidth / CARD_ASPECT);
        int left = centerX - cardWidth / 2;
        int right = centerX + cardWidth / 2;
        int top = centerY - cardHeight / 2;
        int bottom = centerY + cardHeight / 2;
        if (mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom)
            return selectedIndex;
        if (mouseX < left && mouseX >= 0 && mouseY >= top - 24 && mouseY <= bottom + 24)
            return (selectedIndex + choices.size() - 1) % choices.size();
        if (mouseX > right && mouseX < width && mouseY >= top - 24 && mouseY <= bottom + 24)
            return (selectedIndex + 1) % choices.size();
        return -1;
    }

    private int carouselCardWidth() {
        int availableHeight = Math.max(180, (int) (height * 0.80));
        return Math.max(110, Math.min((int) (width * 0.62),
                (int) (availableHeight * CARD_ASPECT)));
    }

    private int carouselCenterY() {
        return height / 2 + 4;
    }

    private void draw() {
        drawManager.initDrawing(this);
        Graphics2D g = drawManager.getWorldGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        long time = elapsed();
        if (time < CENTRAL_SPIN_MILLIS) {
            drawCentralSpin(g, time);
        } else {
            drawManager.drawCenteredRegularString(this, "CHOOSE ONE", 34, TEXT);
            drawManager.drawCenteredRegularString(this,
                    "SLIDE LEFT OR RIGHT TO EXPLORE", 50, TEXT);
            drawCarousel(g, time - CENTRAL_SPIN_MILLIS);
        }

        if (isSelectionReady())
            drawManager.drawKeyHints(this,
                    "click side cards or arrows | LEFT / RIGHT move | ENTER select");
        drawManager.completeDrawing(this);
    }

    /** One small card spins on its vertical axis and grows for three seconds. */
    private void drawCentralSpin(final Graphics2D g, final long time) {
        double p = Math.max(0.0, Math.min(1.0,
                time / (double) CENTRAL_SPIN_MILLIS));
        double eased = p * p * (3.0 - 2.0 * p);
        int cardWidth = carouselCardWidth();
        int cardHeight = (int) Math.round(cardWidth / CARD_ASPECT);
        int w = (int) Math.round(25 + (cardWidth - 25) * eased);
        int h = (int) Math.round(34 + (cardHeight - 34) * eased);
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

    /** Draws one large centred card with two partially visible side previews. */
    private void drawCarousel(final Graphics2D g, final long revealTime) {
        double reveal = Math.max(0.0, Math.min(1.0,
                revealTime / (double) CAROUSEL_REVEAL_MILLIS));
        double revealEase = 1.0 - Math.pow(1.0 - reveal, 3.0);
        double slide = Math.max(0.0, Math.min(1.0,
                (System.currentTimeMillis() - selectionChangedAt) / (double) CAROUSEL_SLIDE_MILLIS));
        slide = slide * slide * (3.0 - 2.0 * slide);

        int cardWidth = carouselCardWidth();
        int cardHeight = (int) Math.round(cardWidth / CARD_ASPECT);
        int centerX = width / 2;
        int centerY = carouselCenterY();
        int sideWidth = Math.max(72, (int) (cardWidth * 0.61));
        int sideHeight = (int) Math.round(sideWidth / CARD_ASPECT);
        int sideOffset = (int) (cardWidth * 0.72);

        // Draw side cards first and the card nearest the centre last.
        // This keeps the selected card above the previews throughout the slide.
        for (int pass = 0; pass < 2; pass++) {
            for (int index = 0; index < choices.size(); index++) {
                double oldOffset = carouselOffset(index, previousSelectedIndex);
                double newOffset = carouselOffset(index, selectedIndex);
                double offset = oldOffset + (newOffset - oldOffset) * slide;
                double prominence = Math.max(0.0, 1.0 - Math.abs(offset));
                boolean centreLayer = Math.abs(offset) < 0.48;
                if ((pass == 0 && centreLayer) || (pass == 1 && !centreLayer))
                    continue;

                EndlessCard card = choices.get(index);
                double centreScale = 0.88 + 0.12 * revealEase;
                // Interpolate size continuously: never snap between side and centre sizes.
                double sideScale = 0.92 + 0.08 * prominence;
                double sideW = sideWidth * sideScale;
                double centreW = cardWidth * centreScale;
                int w = (int) Math.round(sideW + (centreW - sideW) * prominence);
                int h = (int) Math.round(w / CARD_ASPECT);
                double x = centerX + offset * sideOffset * revealEase;
                double y = centerY + (1.0 - prominence) * 12.0 * revealEase;
                float alpha = (float) (0.58 + 0.42 * prominence);

                Graphics2D layer = (Graphics2D) g.create();
                try {
                    layer.setComposite(java.awt.AlphaComposite.getInstance(
                            java.awt.AlphaComposite.SRC_OVER, alpha));
                    BufferedImage art = EndlessCardVisuals.cardArt(card.getId(),
                            cardManager.getLevel(card.getId()) + 1);
                    if (art != null) {
                        EndlessCardVisuals.drawFlip(layer, art, x, y, w, h,
                                -0.10 * offset, false);
                    } else {
                        BufferedImage frame = EndlessCardVisuals.frame(card.getCategory());
                        EndlessCardVisuals.drawFlip(layer, frame, x, y, w, h,
                                -0.10 * offset, false);
                        drawPlaceholder(layer, card, (int) (x - w / 2),
                                (int) (y - h / 2), w, h, prominence > 0.85);
                    }
                    if (prominence > 0.85) {
                        Color oldColor = layer.getColor();
                        Stroke oldStroke = layer.getStroke();
                        layer.setColor(SELECTED);
                        layer.setStroke(new BasicStroke(3f));
                        layer.drawRect((int) x - w / 2 + 2,
                                (int) y - h / 2 + 2, w - 4, h - 4);
                        layer.setColor(oldColor);
                        layer.setStroke(oldStroke);
                    }
                } finally {
                    layer.dispose();
                }
            }
        }

        drawArrow(g, Math.max(24, centerX - sideOffset - sideWidth / 2 - 10),
                centerY, false);
        drawArrow(g, Math.min(width - 24, centerX + sideOffset + sideWidth / 2 + 10),
                centerY, true);
    }

    private double carouselOffset(final int index, final int anchor) {
        int offset = (index - anchor + choices.size()) % choices.size();
        if (offset > choices.size() / 2)
            offset -= choices.size();
        return offset;
    }

    private void drawArrow(final Graphics2D g, final int x,
            final int y, final boolean right) {
        int radius = Math.max(15, Math.min(23, width / 28));
        g.setColor(new Color(220, 255, 112));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
        g.setColor(new Color(22, 35, 24));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int direction = right ? 1 : -1;
        int cx = x - direction * 4;
        g.drawLine(cx, y, cx + direction * 10, y);
        g.drawLine(cx + direction * 10, y, cx + direction * 4, y - 6);
        g.drawLine(cx + direction * 10, y, cx + direction * 4, y + 6);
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
