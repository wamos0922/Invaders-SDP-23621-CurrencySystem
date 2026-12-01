package screen;

import java.awt.Rectangle;

/** Standalone checks for the Customize page layout and grid cursor. */
public final class CustomizeLayoutTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int width = 448;
        // Grid cursor: left/right wrap over all tiles, up/down move a row.
        check(ShipSelectScreen.moveInGrid(0, 8, 1, 0) == 1, "right");
        check(ShipSelectScreen.moveInGrid(0, 8, -1, 0) == 7, "left wraps");
        check(ShipSelectScreen.moveInGrid(7, 8, 1, 0) == 0, "right wraps");
        check(ShipSelectScreen.moveInGrid(1, 8, 0, 1) == 5, "down a row");
        check(ShipSelectScreen.moveInGrid(5, 8, 0, -1) == 1, "up a row");
        check(ShipSelectScreen.moveInGrid(2, 8, 0, -1) == -1, "up leaves the grid");
        check(ShipSelectScreen.moveInGrid(5, 8, 0, 1) == 5, "no row below");
        check(ShipSelectScreen.moveInGrid(2, 4, 0, 1) == 2, "one row only");
        check(ShipSelectScreen.moveInGrid(0, 0, 1, 0) == 0, "empty grid");

        // Four tabs side by side inside the margins, in order.
        ShipSelectScreen.Section[] tabs = ShipSelectScreen.Section.values();
        check(tabs.length == 4, "look, skin, effect, items");
        check(tabs[3] == ShipSelectScreen.Section.ITEMS, "items last");
        Rectangle first = ShipSelectScreen.tabArea(width, tabs[0]);
        Rectangle last = ShipSelectScreen.tabArea(width, tabs[3]);
        check(first.x == ShipSelectScreen.MARGIN, "first tab at the margin");
        check(last.x + last.width <= width - ShipSelectScreen.MARGIN, "last tab inside");
        for (int i = 1; i < tabs.length; i++)
            check(!ShipSelectScreen.tabArea(width, tabs[i - 1])
                    .intersects(ShipSelectScreen.tabArea(width, tabs[i])), "tabs apart " + i);

        // Eight tiles (the skins): two rows of four, apart, above the status line.
        for (int i = 0; i < 8; i++) {
            Rectangle tile = ShipSelectScreen.tileArea(width, i);
            check(tile.x >= ShipSelectScreen.MARGIN
                    && tile.x + tile.width <= width - ShipSelectScreen.MARGIN, "tile inside " + i);
            check(tile.y + tile.height < ShipSelectScreen.STATUS_Y - 10, "tile above status " + i);
            if (i > 0)
                check(!tile.intersects(ShipSelectScreen.tileArea(width, i - 1)), "tiles apart " + i);
        }
        check(ShipSelectScreen.tileArea(width, 4).y > ShipSelectScreen.tileArea(width, 3).y,
                "fifth tile on the second row");
        check(ShipSelectScreen.TABS_TOP > ShipSelectScreen.CARD_TOP + ShipSelectScreen.CARD_HEIGHT,
                "tabs under the cards");
        check(ShipSelectScreen.BAR_TOP > ShipSelectScreen.TABS_TOP + ShipSelectScreen.TAB_HEIGHT,
                "skill tree bar under the tabs");

        // Items tab: one clickable tile per slot, 3 Endless + 1 Story, on one row.
        check(ShipSelectScreen.loadoutTileCount() == 4, "four loadout tiles");
        check(ShipSelectScreen.tileArea(width, ShipSelectScreen.loadoutTileCount() - 1).y
                == ShipSelectScreen.GRID_TOP, "loadout tiles on one row");

        // The hangar picture is in res.
        check(MenuBackground.art(ShipSelectScreen.BACKGROUND) != null, "hangar missing");
        System.out.println("CustomizeLayoutTest: " + checks + " checks passed");
    }
}
