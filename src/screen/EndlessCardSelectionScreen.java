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
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import java.util.List;

import endless.EndlessCard;
import endless.EndlessCardManager;
import endless.EndlessCardVisuals;

/**
 * GOG-9 pick-one-of-three UI with a layered sliding carousel and per-level card art.
 */
public final class EndlessCardSelectionScreen extends Screen {
    private static final long CENTRAL_SPIN_MILLIS = 3000L;
    private static final long CAROUSEL_REVEAL_MILLIS = 700L;
    private static final long CAROUSEL_SLIDE_MILLIS = 1000L;
    private static final long SELECTION_CONFIRM_MILLIS = 480L;
    private static final double CARD_SIZE_FACTOR = 0.80;
    private static final String BACKGROUND_RESOURCE =
            "backgrounds/endless-card-selection.png";
    private static final double CARD_ASPECT = 880.0 / 1200.0;

    private static final Color TEXT = new Color(255, 244, 220);
    private static final Color SELECTED = new Color(255, 224, 92);

    private final EndlessCardManager cardManager;
    private final List<EndlessCard> choices;
    private final long animationStartedAt;
    private final BufferedImage selectionBackground;
    private boolean spinSoundStopped;
    private long selectionConfirmStartedAt;
    private int confirmingIndex = -1;

    private int selectedIndex;
    private long selectionChangedAt;
    private int previousSelectedIndex;
    private int slideDirection;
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
        this.selectionChangedAt = System.currentTimeMillis();
        this.previousSelectedIndex = this.selectedIndex;
        this.slideDirection = 1;
        this.animationStartedAt = System.currentTimeMillis();
        this.selectionBackground = loadSelectionBackground();
        // Replace gameplay music with the dedicated card-selection tension track.
        SoundManager.getInstance().playBgm(Sound.BGM_CARD_SELECTION);
        SoundManager.getInstance().loopSfx(Sound.CARD_SELECTION_SPIN);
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

        long now = System.currentTimeMillis();
        if (!spinSoundStopped && now - animationStartedAt >= CENTRAL_SPIN_MILLIS) {
            SoundManager.getInstance().stopSfx(Sound.CARD_SELECTION_SPIN);
            SoundManager.getInstance().playSfx(Sound.CARD_SELECTION_REVEAL);
            spinSoundStopped = true;
        }

        if (confirmingIndex >= 0) {
            if (now - selectionConfirmStartedAt >= SELECTION_CONFIRM_MILLIS) {
                int chosen = confirmingIndex;
                confirmingIndex = -1;
                if (cardManager.selectCard(choices.get(chosen).getId()))
                    this.isRunning = false;
            }
            return;
        }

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
        int oldIndex = selectedIndex;
        int count = choices.size();
        // Previous (left) choice enters from the left; next (right) choice
        // enters from the right.
        if (index == (oldIndex + count - 1) % count)
            slideDirection = 1;
        else if (index == (oldIndex + 1) % count)
            slideDirection = -1;
        else
            slideDirection = index < oldIndex ? 1 : -1;
        previousSelectedIndex = oldIndex;
        selectedIndex = index;
        selectionChangedAt = System.currentTimeMillis();
        SoundManager.getInstance().playSfx(Sound.CARD_SELECTION_SLIDE);
    }

    private double slideProgress(final long now) {
        double p = Math.max(0.0, Math.min(1.0,
                (now - selectionChangedAt) / (double) CAROUSEL_SLIDE_MILLIS));
        // Smooth start and stop without changing the cards' horizontal path.
        return p * p * (3.0 - 2.0 * p);
    }

    private long elapsed() {
        return System.currentTimeMillis() - animationStartedAt;
    }

    private boolean isSelectionReady() {
        return elapsed() >= CENTRAL_SPIN_MILLIS + CAROUSEL_REVEAL_MILLIS
                && System.currentTimeMillis() - selectionChangedAt >= CAROUSEL_SLIDE_MILLIS;
    }

    private void chooseIndex(final int index) {
        if (index < 0 || index >= choices.size() || !isSelectionReady()
                || confirmingIndex >= 0)
            return;
        confirmingIndex = index;
        selectionConfirmStartedAt = System.currentTimeMillis();
        SoundManager.getInstance().playSfx(Sound.CARD_SELECTION_CONFIRM);
    }

    private static BufferedImage loadSelectionBackground() {
        InputStream stream = null;
        try {
            stream = EndlessCardSelectionScreen.class.getClassLoader()
                    .getResourceAsStream(BACKGROUND_RESOURCE);
            if (stream == null)
                return null;
            return ImageIO.read(stream);
        } catch (IOException ex) {
            return null;
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException ignored) {
                    // A missing optional background must not prevent play.
                }
            }
        }
    }

    private int cardAt(final int mouseX, final int mouseY) {
        if (!isSelectionReady())
            return -1;
        long now = System.currentTimeMillis();
        double p = slideProgress(now);
        int centerX = width / 2;
        int centerY = carouselCenterY();
        int baseWidth = carouselCardWidth();
        int sideOffset = (int) Math.round(baseWidth * 0.78);
        int arrowRadius = Math.max(15, Math.min(23, width / 28));
        int leftArrowX = Math.max(24, centerX - sideOffset - baseWidth / 3);
        int rightArrowX = Math.min(width - 24, centerX + sideOffset + baseWidth / 3);
        if (square(mouseX - leftArrowX) + square(mouseY - centerY)
                <= square(arrowRadius + 5))
            return (selectedIndex + choices.size() - 1) % choices.size();
        if (square(mouseX - rightArrowX) + square(mouseY - centerY)
                <= square(arrowRadius + 5))
            return (selectedIndex + 1) % choices.size();

        int best = -1;
        int bestLayer = Integer.MIN_VALUE;
        for (int index = 0; index < choices.size(); index++) {
            CardPose pose = cardPose(index, p, baseWidth);
            int w = (int) Math.round(baseWidth * pose.scale);
            int h = (int) Math.round(w / CARD_ASPECT);
            int x = (int) Math.round(centerX + pose.x * sideOffset);
            if (mouseX >= x - w / 2 && mouseX <= x + w / 2
                    && mouseY >= centerY - h / 2 && mouseY <= centerY + h / 2
                    && pose.layer > bestLayer) {
                best = index;
                bestLayer = pose.layer;
            }
        }
        return best;
    }

    private static final class CardPose {
        final double x;
        final double scale;
        final int layer;
        final float alpha;

        CardPose(final double x, final double scale, final int layer,
                final float alpha) {
            this.x = x;
            this.scale = scale;
            this.layer = layer;
            this.alpha = alpha;
        }
    }

    /**
     * Three fixed horizontal slots. During a slide, the incoming card grows,
     * the outgoing card shrinks, and the third card crosses behind both at a
     * constant small size. It is deliberately not a 3D orbit.
     */
    private CardPose cardPose(final int index, final double p,
            final int baseWidth) {
        final double sideScale = 0.55;

        // Before the first slide, previousSelectedIndex is deliberately equal
        // to selectedIndex. There is no outgoing card yet, so place the two
        // remaining choices in separate left and right slots explicitly.
        if (previousSelectedIndex == selectedIndex) {
            if (index == selectedIndex)
                return new CardPose(0.0, 1.0, 3, 1.0f);

            // The right-arrow action selects the previous index and moves the
            // incoming card from the left. Therefore index-1 belongs on the
            // left initially; index+1 belongs on the right.
            int leftIndex = (selectedIndex + choices.size() - 1)
                    % choices.size();
            if (index == leftIndex)
                return new CardPose(-1.0, sideScale, 1, 0.78f);

            return new CardPose(1.0, sideScale, 1, 0.78f);
        }

        if (index == selectedIndex) {
            double x = -slideDirection * (1.0 - p);
            double scale = sideScale + (1.0 - sideScale) * p;
            return new CardPose(x, scale, 3, 1.0f);
        }
        if (index == previousSelectedIndex) {
            double x = slideDirection * p;
            double scale = 1.0 - (1.0 - sideScale) * p;
            return new CardPose(x, scale, 2, 0.96f);
        }
        double x = slideDirection * (1.0 - 2.0 * p);
        return new CardPose(x, sideScale, 1, 0.78f);
    }

    private static int square(final int value) {
        return value * value;
    }

    private int carouselCardWidth() {
        int availableHeight = Math.max(180, (int) (height * 0.80));
        int original = Math.max(110, Math.min((int) (width * 0.62),
                (int) (availableHeight * CARD_ASPECT)));
        return Math.max(88, (int) Math.round(original * CARD_SIZE_FACTOR));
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
        drawSelectionBackground(g);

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
                    "Click side card or arrows to move | Enter to select");
        drawManager.completeDrawing(this);
    }

    /** Draws the replaceable pixel-art backdrop behind the complete selection UI. */
    private void drawSelectionBackground(final Graphics2D g) {
        g.setColor(new Color(18, 8, 35));
        g.fillRect(0, 0, width, height);
        if (selectionBackground != null) {
            // Keep the complete 448x520 artwork visible instead of cropping
            // its pixel-art frame on widescreen game windows.
            double scale = Math.min(width / (double) selectionBackground.getWidth(),
                    height / (double) selectionBackground.getHeight());
            int drawWidth = (int) Math.round(selectionBackground.getWidth() * scale);
            int drawHeight = (int) Math.round(selectionBackground.getHeight() * scale);
            int drawX = (width - drawWidth) / 2;
            int drawY = (height - drawHeight) / 2;
            g.drawImage(selectionBackground, drawX, drawY,
                    drawWidth, drawHeight, null);
        }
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
        // Keep the same neutral card-frame visible throughout the spin.
        // The three actual card choices are revealed only after this animation.
        BufferedImage frame = EndlessCardVisuals.pickupFrame();
        drawSpinningCard(g, frame, width / 2, height / 2, w, h, angle,
                p < 0.25);
    }

    /** Spins the card artwork without mirroring its text on the reverse half. */
    private void drawSpinningCard(final Graphics2D target,
            final BufferedImage art, final int centerX, final int centerY,
            final int cardWidth, final int cardHeight, final double angle,
            final boolean blink) {
        if (art == null)
            return;
        Graphics2D layer = (Graphics2D) target.create();
        try {
            layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            double apparentWidth = Math.max(0.06, Math.abs(Math.cos(angle)));
            if (blink && (System.currentTimeMillis() / 145L) % 2L == 0L)
                layer.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, 0.38f));
            int visibleWidth = Math.max(2,
                    (int) Math.round(cardWidth * apparentWidth));
            layer.drawImage(art, centerX - visibleWidth / 2,
                    centerY - cardHeight / 2, visibleWidth, cardHeight, null);
        } finally {
            layer.dispose();
        }
    }

    /** Draws the three cards sliding simultaneously through left/centre/right. */
    private void drawCarousel(final Graphics2D g, final long revealTime) {
        double reveal = Math.max(0.0, Math.min(1.0,
                revealTime / (double) CAROUSEL_REVEAL_MILLIS));
        double revealEase = 1.0 - Math.pow(1.0 - reveal, 3.0);
        long now = System.currentTimeMillis();
        double p = slideProgress(now);
        int centerX = width / 2;
        int centerY = carouselCenterY();
        int baseWidth = carouselCardWidth();
        int sideOffset = (int) Math.round(baseWidth * 0.78);

        // Draw back-crossing card first, outgoing card second, incoming/centre
        // card last. This stable layer order prevents mid-transition popping.
        java.util.List<Integer> order = new java.util.ArrayList<Integer>();
        for (int i = 0; i < choices.size(); i++)
            order.add(Integer.valueOf(i));
        java.util.Collections.sort(order, (a, b) -> Integer.compare(
                cardPose(a.intValue(), p, baseWidth).layer,
                cardPose(b.intValue(), p, baseWidth).layer));

        for (Integer boxedIndex : order) {
            int index = boxedIndex.intValue();
            EndlessCard card = choices.get(index);
            CardPose pose = cardPose(index, p, baseWidth);
            double scale = 0.18 + (pose.scale - 0.18) * revealEase;
            int w = Math.max(24, (int) Math.round(baseWidth * scale));
            int h = (int) Math.round(w / CARD_ASPECT);
            int x = (int) Math.round(centerX + pose.x * sideOffset);
            float alpha = (float) (pose.alpha * (0.35 + 0.65 * revealEase));

            Graphics2D layer = (Graphics2D) g.create();
            try {
                layer.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, alpha));
                if (index == confirmingIndex) {
                    double confirmProgress = Math.min(1.0,
                            (now - selectionConfirmStartedAt)
                                    / (double) SELECTION_CONFIRM_MILLIS);
                    double pulse = Math.sin(confirmProgress * Math.PI);
                    double confirmScale = 1.0 + 0.13 * pulse;
                    layer.translate(x, centerY);
                    layer.scale(confirmScale, confirmScale);
                    layer.translate(-x, -centerY);
                    layer.setColor(new Color(255, 224, 92,
                            (int) (90 + 130 * pulse)));
                    layer.setStroke(new BasicStroke((float) (3.0 + 5.0 * pulse)));
                    layer.drawRoundRect(x - w / 2 - 5, centerY - h / 2 - 5,
                            w + 10, h + 10, 12, 12);
                }
                BufferedImage art = EndlessCardVisuals.cardArt(card.getId(),
                        cardManager.getLevel(card.getId()) + 1);
                if (art != null) {
                    // Draw normally: the old flip transform mirrored the card
                    // text/art at side positions and made the UI look reversed.
                    layer.drawImage(art, x - w / 2, centerY - h / 2, w, h, null);
                } else {
                    BufferedImage frame = EndlessCardVisuals.frame(card.getCategory());
                    layer.drawImage(frame, x - w / 2, centerY - h / 2, w, h, null);
                    drawPlaceholder(layer, card, x - w / 2,
                            centerY - h / 2, w, h, index == selectedIndex);
                }
                if (index == selectedIndex && revealEase > 0.98) {
                    Color oldColor = layer.getColor();
                    Stroke oldStroke = layer.getStroke();
                    layer.setColor(SELECTED);
                    layer.setStroke(new BasicStroke(3f));
                    layer.drawRect(x - w / 2 + 2, centerY - h / 2 + 2,
                            w - 4, h - 4);
                    layer.setColor(oldColor);
                    layer.setStroke(oldStroke);
                }
            } finally {
                layer.dispose();
            }
        }

        drawArrow(g, Math.max(24, centerX - sideOffset - baseWidth / 3),
                centerY, false);
        drawArrow(g, Math.min(width - 24, centerX + sideOffset + baseWidth / 3),
                centerY, true);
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
        // Real card artwork is used whenever available. Keep the fallback
        // limited to card name and details; never draw a generic icon or label.
        if (card == null)
            return;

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
