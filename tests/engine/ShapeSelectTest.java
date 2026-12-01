package engine;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Map;

import entity.Ship.ShipType;
import shop.ShapeSkin;

/** A locked ship can't wear any look; an owned ship can (PR 8 review). */
public final class ShapeSelectTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static void own(PurchaseManager shop, String id) throws Exception {
        Field owned = PurchaseManager.class.getDeclaredField("owned");
        owned.setAccessible(true);
        ((Map<String, Integer>) owned.get(shop)).put(id, 1);
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("shape-select-test").toFile();
        System.setProperty("game.saveDirectory", dir.getAbsolutePath());
        PurchaseManager shop = PurchaseManager.getInstance();

        // Fast Move is not bought, but its Jet look is.
        own(shop, "shape_fast_move_jet");
        check(!shop.isShipUnlocked(ShipType.FAST_MOVE), "Fast Move locked");
        check(shop.isShapeUnlocked(ShapeSkin.FAST_MOVE_JET), "Jet owned");
        check(!shop.selectShape(ShipType.FAST_MOVE, null),
                "locked ship: original look rejected");
        check(!shop.selectShape(ShipType.FAST_MOVE, ShapeSkin.FAST_MOVE_JET),
                "locked ship: owned look rejected");
        check(shop.getSelectedShape(ShipType.FAST_MOVE) == null, "nothing changed");

        // Once the ship is bought, both work.
        own(shop, "ship_fast_move");
        check(shop.isShipUnlocked(ShipType.FAST_MOVE), "Fast Move bought");
        check(shop.selectShape(ShipType.FAST_MOVE, ShapeSkin.FAST_MOVE_JET),
                "owned ship: owned look accepted");
        check(shop.getSelectedShape(ShipType.FAST_MOVE) == ShapeSkin.FAST_MOVE_JET,
                "Jet worn");
        check(shop.selectShape(ShipType.FAST_MOVE, null),
                "owned ship: original look accepted");
        check(shop.getSelectedShape(ShipType.FAST_MOVE) == null, "original worn");

        // Unchanged rules: a locked look, or another ship's look, is rejected.
        check(!shop.selectShape(ShipType.FAST_MOVE, ShapeSkin.FAST_MOVE_STEALTH),
                "locked look rejected");
        check(!shop.selectShape(ShipType.STANDARD, ShapeSkin.FAST_MOVE_JET),
                "another ship's look rejected");
        check(shop.selectShape(ShipType.STANDARD, null), "Standard (free) original");
        System.out.println("ShapeSelectTest: " + checks + " checks passed");
    }
}