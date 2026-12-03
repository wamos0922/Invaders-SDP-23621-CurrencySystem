package endless;

/** Geometry regression checks for the continuous 3D card carousel. */
public final class CircularCarouselMathTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(final String[] args) {
        double step = Math.PI * 2.0 / 3.0;
        double left = CircularCarouselMath.angle(0, 1, 3, 0.0);
        double center = CircularCarouselMath.angle(1, 1, 3, 0.0);
        double right = CircularCarouselMath.angle(2, 1, 3, 0.0);
        check(Math.abs(left + step) < 0.000001, "card 1 starts on the left");
        check(Math.abs(center) < 0.000001, "card 2 starts in the centre");
        check(Math.abs(right - step) < 0.000001, "card 3 starts on the right");
        check(CircularCarouselMath.depth(center) == 1.0, "centre card is in front");
        check(Math.abs(CircularCarouselMath.depth(left) + 0.5) < 0.000001,
                "side cards sit on the rear half of the orbit");

        double movedLeft = CircularCarouselMath.angle(0, 1, 3, step);
        double movedCenter = CircularCarouselMath.angle(1, 1, 3, step);
        double movedRight = CircularCarouselMath.angle(2, 1, 3, step);
        check(Math.abs(movedLeft) < 0.000001, "right input moves left card to centre");
        check(Math.abs(movedCenter - step) < 0.000001,
                "right input moves centre card to right");
        check(Math.abs(movedRight - 2.0 * step) < 0.000001,
                "right input sends right card behind to the left");
        double movedRightToCenter = CircularCarouselMath.angle(2, 1, 3, -step);
        double movedCenterToLeft = CircularCarouselMath.angle(1, 1, 3, -step);
        double movedLeftBehind = CircularCarouselMath.angle(0, 1, 3, -step);
        check(Math.abs(movedRightToCenter) < 0.000001,
                "left input moves right card to centre");
        check(Math.abs(movedCenterToLeft + step) < 0.000001,
                "left input moves centre card to left");
        check(Math.abs(movedLeftBehind + 2.0 * step) < 0.000001,
                "left input sends left card behind to the right");
        check(Math.abs(CircularCarouselMath.horizontalPosition(500, 200, Math.PI) - 500) < 0.000001,
                "rear card passes behind the carousel centre");
        check(CircularCarouselMath.scale(center) == 1.0,
                "centre card is full size");
        check(CircularCarouselMath.scale(left) < 0.7,
                "side cards remain small");
        check(CircularCarouselMath.smoothStep(0.0) == 0.0
                        && CircularCarouselMath.smoothStep(1.0) == 1.0,
                "animation easing has exact endpoints");
        double halfway = CircularCarouselMath.interpolate(0.0, step, 0.5);
        check(Math.abs(halfway - step / 2.0) < 0.000001,
                "orbit interpolation is continuous and symmetric");
        System.out.println("CircularCarouselMathTest: " + checks + " checks passed");
    }
}
