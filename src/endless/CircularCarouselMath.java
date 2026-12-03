package endless;

/** Geometry helpers for a seamless, continuously rotating three-card orbit. */
public final class CircularCarouselMath {
    private CircularCarouselMath() { }

    public static double angle(final int index, final int initialSelectedIndex,
            final int cardCount, final double rotation) {
        if (cardCount < 1)
            throw new IllegalArgumentException("cardCount must be positive");
        double step = Math.PI * 2.0 / Math.max(2, cardCount);
        return (index - initialSelectedIndex) * step + rotation;
    }

    public static double depth(final double angle) {
        return Math.cos(angle);
    }

    public static double horizontalPosition(final double centerX,
            final double radius, final double angle) {
        return centerX + Math.sin(angle) * radius;
    }

    /** Full size at the front; constant small size through the rear half. */
    public static double scale(final double angle) {
        return 0.62 + 0.38 * Math.max(0.0, depth(angle));
    }

    public static double smoothStep(final double progress) {
        double p = Math.max(0.0, Math.min(1.0, progress));
        return p * p * (3.0 - 2.0 * p);
    }

    public static double interpolate(final double start, final double end,
            final double progress) {
        return start + (end - start) * smoothStep(progress);
    }
}
