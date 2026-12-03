package endless;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/** Shared card-frame loading and vertical-axis 3D flip rendering for GOG-9. */
public final class EndlessCardVisuals {
    private static BufferedImage offensiveFrame;
    private static BufferedImage defensiveFrame;
    private static BufferedImage revealFrame;
    private static final Map<String, BufferedImage> CARD_ART =
            new HashMap<String, BufferedImage>();

    private EndlessCardVisuals() {
    }

    public static BufferedImage frame(final EndlessCard.Category category) {
        if (category == EndlessCard.Category.DEFENSIVE) {
            if (defensiveFrame == null)
                defensiveFrame = load("res/cards/frames/defensive_card_frame.png");
            return defensiveFrame;
        }
        if (offensiveFrame == null)
            offensiveFrame = load("res/cards/frames/offensive_card_frame.png");
        return offensiveFrame;
    }

    /**
     * Neutral card back/frame shown during the level-clear spin animation,
     * before the three individual card choices are revealed.
     */
    public static BufferedImage pickupFrame() {
        if (revealFrame == null) {
            revealFrame = load("res/cards/frames/card-frame.png");
            // Keep the animation visible if an older installation has not yet
            // copied the new asset; the supplied frame is also the defensive frame.
            if (revealFrame == null)
                revealFrame = frame(EndlessCard.Category.DEFENSIVE);
            if (revealFrame == null)
                revealFrame = frame(EndlessCard.Category.OFFENSIVE);
        }
        return revealFrame;
    }

    /**
     * Loads the supplied per-level artwork for all offensive and defensive cards.
     */
    public static BufferedImage cardArt(final String cardId, final int level) {
        if (level < 1 || level > 3)
            return null;
        String prefix;
        if (EndlessCardManager.RAPID_FIRE.equals(cardId))
            prefix = "rapid_fire";
        else if (EndlessCardManager.MULTIPLE_SHOT.equals(cardId))
            prefix = "multiple_shot";
        else if (EndlessCardManager.PIERCING_BULLET.equals(cardId))
            prefix = "piercing_bullet";
        else if (EndlessCardManager.EXPLOSIVE_RPG.equals(cardId))
            prefix = "explosive_rpg";
        else if (EndlessCardManager.CHAIN_LIGHTNING.equals(cardId))
            prefix = "chain_lightning";
        else if (EndlessCardManager.ENERGY_SHIELD.equals(cardId))
            prefix = "energy_shield";
        else if (EndlessCardManager.FREEZE_ENEMY.equals(cardId))
            prefix = "freeze_enemy";
        else if (EndlessCardManager.EVASIVE_THRUSTERS.equals(cardId))
            prefix = "evasive_thrusters";
        else if (EndlessCardManager.EMERGENCY_BARRIER.equals(cardId))
            prefix = "emergency_barrier";
        else if (EndlessCardManager.DEFLECT_BARRIER.equals(cardId))
            prefix = "deflect_barrier";
        else
            return null;

        String key = prefix + "_" + level;
        if (!CARD_ART.containsKey(key)) {
            String directory = cardId.equals(EndlessCardManager.ENERGY_SHIELD)
                    || cardId.equals(EndlessCardManager.FREEZE_ENEMY)
                    || cardId.equals(EndlessCardManager.EVASIVE_THRUSTERS)
                    || cardId.equals(EndlessCardManager.EMERGENCY_BARRIER)
                    || cardId.equals(EndlessCardManager.DEFLECT_BARRIER)
                    ? "defensive" : "offensive";
            CARD_ART.put(key, load("res/cards/" + directory + "/" + key + ".png"));
        }
        return CARD_ART.get(key);
    }

    private static BufferedImage load(final String path) {
        try {
            return ImageIO.read(new File(path));
        } catch (IOException ex) {
            return null;
        }
    }

    /**
     * Draws a card rotating around its vertical centre line. The cosine of
     * the angle controls its apparent width; the reverse half-turn is mirrored
     * to simulate the back of the card rather than rotating it in the screen
     * plane.
     */
    public static void drawFlip(final Graphics2D target,
            final BufferedImage image, final double centerX,
            final double centerY, final int width, final int height,
            final double angle, final boolean blink) {
        Graphics2D g = (Graphics2D) target.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            double cosine = Math.cos(angle);
            double apparentWidth = Math.max(0.055, Math.abs(cosine));
            float alpha = blink && (System.currentTimeMillis() / 145L) % 2L == 0L
                    ? 0.38f : 1.0f;
            g.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, alpha));
            AffineTransform original = g.getTransform();
            g.translate(centerX, centerY);
            g.scale(apparentWidth, 1.0);
            if (cosine < 0)
                g.scale(-1.0, 1.0);
            if (image != null) {
                g.drawImage(image, -width / 2, -height / 2,
                        width, height, null);
            } else {
                g.setColor(new Color(15, 22, 48));
                g.fillRoundRect(-width / 2, -height / 2,
                        width, height, 4, 4);
                g.setColor(new Color(255, 220, 80));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(-width / 2, -height / 2,
                        width, height, 4, 4);
            }
            g.setTransform(original);
        } finally {
            g.dispose();
        }
    }
}
