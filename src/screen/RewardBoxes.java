package screen;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import engine.DrawManager;
import skilltree.ShardType;

/**
 * Shard rewards drawn as boxes: the shard picture, the amount under it
 * and the rarity name under the box, one box per rarity that pays
 * something. Used by the challenge menus, Shard Space and the results.
 */
public final class RewardBoxes {

	/** Size of a big box (results screens). */
	static final int BIG = 56;
	/** Size of a small box (menus). */
	static final int SMALL = 42;
	/** Gap between two boxes. */
	static final int GAP = 8;
	/** Space under a box for the rarity name. */
	static final int LABEL = 14;

	/** One box: a rarity and the text under its picture. */
	public static final class Box {
		/** Rarity of the shard. */
		private final ShardType type;
		/** Amount text, e.g. "x11", "10-14" or "20%". */
		private final String amount;

		/**
		 * @param type
		 *            Rarity of the shard.
		 * @param amount
		 *            Amount text.
		 */
		public Box(final ShardType type, final String amount) {
			this.type = type;
			this.amount = amount;
		}

		/** @return Rarity of the shard. */
		public ShardType getType() {
			return this.type;
		}

		/** @return Amount text. */
		public String getAmount() {
			return this.amount;
		}
	}

	/** Not used. Static class. */
	private RewardBoxes() {
	}

	/**
	 * @param amounts
	 *            Shards per rarity, in ShardType order.
	 * @return One "xN" box per rarity above 0.
	 */
	public static List<Box> of(final int[] amounts) {
		List<Box> boxes = new ArrayList<Box>();
		for (ShardType type : ShardType.values())
			if (amounts[type.ordinal()] > 0)
				boxes.add(new Box(type, "x" + amounts[type.ordinal()]));
		return boxes;
	}

	/**
	 * @param min
	 *            Least shards per rarity.
	 * @param max
	 *            Most shards per rarity.
	 * @return One box per rarity that pays: "xN", or "min-max" for a range.
	 */
	public static List<Box> ranges(final int[] min, final int[] max) {
		List<Box> boxes = new ArrayList<Box>();
		for (ShardType type : ShardType.values()) {
			int i = type.ordinal();
			if (max[i] <= 0)
				continue;
			boxes.add(new Box(type, min[i] == max[i] ? "x" + max[i]
					: min[i] + "-" + max[i]));
		}
		return boxes;
	}

	/**
	 * @param screenWidth
	 *            Width of the screen.
	 * @param count
	 *            Number of boxes.
	 * @param size
	 *            Box size.
	 * @return Left edge of the first box, so the row is centred.
	 */
	static int left(final int screenWidth, final int count, final int size) {
		int row = count * size + Math.max(0, count - 1) * GAP;
		return (screenWidth - row) / 2;
	}

	/**
	 * Draws a centred row of boxes.
	 *
	 * @param draw
	 *            The screen's draw manager.
	 * @param screen
	 *            Screen to draw on.
	 * @param boxes
	 *            Boxes to draw.
	 * @param top
	 *            Top of the boxes.
	 * @param small
	 *            True for menu size, false for results size.
	 * @param dim
	 *            True to grey them out (reward already claimed, mode locked).
	 * @return The y under the rarity names.
	 */
	public static int draw(final DrawManager draw, final Screen screen,
			final List<Box> boxes, final int top, final boolean small,
			final boolean dim) {
		int size = small ? SMALL : BIG;
		int icon = small ? 20 : 28;
		int x = left(screen.getWidth(), boxes.size(), size);
		for (Box box : boxes) {
			Color color = box.type.getColor();
			draw.fillBox(x, top, size, size, new Color(color.getRed(),
					color.getGreen(), color.getBlue(), 40));
			draw.drawBox(x, top, size - 1, size - 1, color);
			draw.drawImage(box.type.getImage(), x + (size - icon) / 2,
					top + 5, icon, icon);
			int textWidth = small ? draw.getSmallStringWidth(box.amount)
					: draw.getRegularStringWidth(box.amount);
			int textX = x + (size - textWidth) / 2;
			if (small)
				draw.drawSmallString(box.amount, textX, top + size - 6,
						Color.WHITE);
			else
				draw.drawRegularString(box.amount, textX, top + size - 7,
						Color.WHITE);
			String name = box.type.getDisplayName().toUpperCase();
			draw.drawSmallString(name, x + (size
					- draw.getSmallStringWidth(name)) / 2, top + size + 11,
					color);
			// Greyed out: a dark layer over the box and its name.
			if (dim)
				draw.fillBox(x - 1, top - 1, size + 2, size + LABEL + 2,
						new Color(5, 6, 13, 160));
			x += size + GAP;
		}
		return top + size + LABEL;
	}
}
