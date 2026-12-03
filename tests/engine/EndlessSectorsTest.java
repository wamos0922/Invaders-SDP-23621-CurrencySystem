package engine;

/**
 * GOG-137: endless sector backgrounds.
 *
 * Checks the wave to sector order (a new sector every 10 waves, looping
 * after the fifth), that every sector's files load with the right sizes,
 * that the scroll wraps and the animation loops, and that only the current
 * sector stays loaded.
 */
public final class EndlessSectorsTest {
    private static int checks;

    private static void check(final boolean ok, final String message) {
        checks++;
        if (!ok)
            throw new AssertionError(message);
    }

    public static void main(final String[] args) {
        // A new sector every 10 waves, back to the first after the fifth.
        check(EndlessSectors.sectorIndexForWave(1) == 0, "wave 1 is Outer Rim");
        check(EndlessSectors.sectorIndexForWave(10) == 0, "wave 10 is still Outer Rim");
        check(EndlessSectors.sectorIndexForWave(11) == 1, "wave 11 is Canyon");
        check(EndlessSectors.sectorIndexForWave(21) == 2, "wave 21 is Volcanic");
        check(EndlessSectors.sectorIndexForWave(31) == 3, "wave 31 is Ruined City");
        check(EndlessSectors.sectorIndexForWave(41) == 4, "wave 41 is Alien Hive");
        check(EndlessSectors.sectorIndexForWave(50) == 4, "wave 50 is still Alien Hive");
        check(EndlessSectors.sectorIndexForWave(51) == 0, "wave 51 loops back to Outer Rim");
        check(EndlessSectors.sectorIndexForWave(0) == 0, "wave 0 is treated as wave 1");

        // Every sector loads, with frames of the right size.
        for (int i = 0; i < EndlessSectors.SECTORS.length; i++) {
            String name = EndlessSectors.SECTORS[i];
            EndlessSectors sector = EndlessSectors.load(name);
            check(sector != null, name + " loads");
            check(!sector.getLayers().isEmpty(), name + " has layers");
            for (EndlessSectors.Layer layer : sector.getLayers()) {
                check(layer.image.getWidth() == EndlessSectors.TILE_WIDTH, name + " layer width");
                check(layer.image.getHeight() == EndlessSectors.TILE_HEIGHT * layer.frames, name + " layer frames");
                check(layer.speed > 0, name + " layer scrolls");
            }
        }
        check(EndlessSectors.load("2_canyon").getOverlay() != null, "Canyon has its hawks");
        check(EndlessSectors.load("1_outer_rim").getOverlay() == null, "Outer Rim has no overlay");
        check(EndlessSectors.load("missing") == null, "a missing sector gives null");

        // The scroll wraps every screen height and never goes out of range.
        check(EndlessSectors.scrollOffset(52, 0, 520) == 0, "starts at 0");
        check(EndlessSectors.scrollOffset(52, 1000, 520) == 52, "52 px after one second");
        check(EndlessSectors.scrollOffset(52, 10000, 520) == 0, "wraps after 520 px");
        for (long t = 0; t < 60000; t += 777) {
            int y = EndlessSectors.scrollOffset(86.6667, t, 520);
            check(y >= 0 && y < 520, "offset in range at " + t);
        }
        // Animations loop: frame 0 again after a full loop.
        check(EndlessSectors.frameIndex(144, 8, 0) == 0, "first frame");
        check(EndlessSectors.frameIndex(144, 8, 1000) == 8, "8 frames per second");
        check(EndlessSectors.frameIndex(144, 8, 18000) == 0, "loops after 18 s");
        check(EndlessSectors.frameIndex(1, 8, 5000) == 0, "a still layer stays on frame 0");

        // Only the current sector is kept, and it is reused within a sector.
        EndlessSectors a = EndlessSectors.forWave(3);
        check(a != null && a.getName().equals("1_outer_rim"), "wave 3 gives Outer Rim");
        check(EndlessSectors.forWave(7) == a, "same sector is reused");
        EndlessSectors b = EndlessSectors.forWave(25);
        check(b != null && b.getName().equals("3_volcanic"), "wave 25 gives Volcanic");
        check(EndlessSectors.forWave(3) != a, "an old sector is not kept");

        System.out.println("EndlessSectorsTest: " + checks + " checks passed");
    }
}
