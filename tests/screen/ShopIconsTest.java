package screen;

import java.awt.image.BufferedImage;

import shop.ShopCatalog;
import shop.ShopCategory;
import shop.ShopItem;

/** Standalone checks: every shop item and effect has its pixel icon. */
public final class ShopIconsTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int icons = 0;
        for (ShopItem item : ShopCatalog.getAll()) {
            BufferedImage icon = ShopIcons.of(item);
            if (item.getCategory() == ShopCategory.UPGRADE || item.getCategory() == ShopCategory.EFFECT) {
                check(icon != null, item.getName() + " has no icon in res/icons");
                check(icon.getWidth() == 16 && icon.getHeight() == 16, item.getName() + " icon is not 16 x 16");
                icons++;
            } else {
                check(icon == null, item.getName() + " should show its ship, not an icon");
            }
        }
        check(icons == 8, "expected 4 items and 4 effects, got " + icons);
        check(ShopIcons.forRef("no_such_item") == null, "missing icon should be null");
        System.out.println("ShopIconsTest: " + checks + " checks passed");
    }
}
