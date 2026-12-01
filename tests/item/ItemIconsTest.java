package item;

import java.awt.image.BufferedImage;

import item.ItemAPI.ActivationMode;
import item.ItemAPI.ItemInfo;

/** Every power-up that drops during a run has a 12 x 12 icon. */
public final class ItemIconsTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int drops = 0;
        for (ItemInfo item : new ItemDefinitions(ItemBalance.defaults()).all()) {
            // Equipped items (magnet, ...) never drop: they have shop icons instead.
            if (item.activationMode == ActivationMode.EQUIPPED) continue;
            drops++;
            BufferedImage icon = ItemIcons.of(item.iconKey);
            check(icon != null, "icon missing for " + item.itemId);
            check(icon.getWidth() == ItemIcons.SIZE && icon.getHeight() == ItemIcons.SIZE,
                    "icon size of " + item.itemId);
            check(ItemIcons.of(item.iconKey) == icon, "icon loaded once " + item.itemId);
        }
        check(drops == 7, "seven power-ups drop, found " + drops);
        check(ItemIcons.of("no_such_item") == null, "missing icon is null");
        check(ItemIcons.of(null) == null, "null id is null");
        System.out.println("ItemIconsTest: " + checks + " checks passed");
    }
}
