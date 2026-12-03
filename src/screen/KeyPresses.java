package screen;

import java.awt.Rectangle;

import engine.InputManager;

/**
 * Turns held keys and mouse button into single presses, so holding a key
 * acts once. Used by the skill tree, items and converter screens (GOG-51),
 * and for the mouse in the Play, Challenges, Shard Space, Achievements and
 * High scores menus. Keys and clicks still held from the previous screen
 * are ignored.
 *
 * @author GoG - Progression (GOG-70)
 */
final class KeyPresses {
	/** Where the key and mouse states come from. */
	private final InputManager input;
	/** Keys watched. */
	private final int[] keys;
	/** Key states last frame. Null until the first frame. */
	private boolean[] wasDown;
	/** Mouse state last frame. */
	private boolean mouseWasDown;
	/** True if the mouse button went down this frame. */
	private boolean clicked;
	/** Mouse position last frame. */
	private int lastX;
	private int lastY;
	/** True if the mouse moved this frame. */
	private boolean moved;

	/**
	 * @param input
	 *            Input manager of the game.
	 * @param keys
	 *            Key codes to watch (KeyEvent.VK_...).
	 */
	KeyPresses(final InputManager input, final int... keys) {
		this.input = input;
		this.keys = keys.clone();
	}

	/**
	 * Call once per frame, after reading presses for this frame.
	 * On the first call it only records what is already held.
	 */
	void endFrame() {
		if (this.wasDown == null)
			this.wasDown = new boolean[this.keys.length];
		for (int i = 0; i < this.keys.length; i++)
			this.wasDown[i] = this.input.isKeyDown(this.keys[i]);
		this.mouseWasDown = this.input.isLeftMousePressed();
		this.lastX = this.input.getMouseX();
		this.lastY = this.input.getMouseY();
	}

	/** Call once per frame, before reading presses. */
	void startFrame() {
		if (this.wasDown == null) {
			// First frame: what is held now came from the last screen.
			endFrame();
			this.clicked = false;
			this.moved = false;
			return;
		}
		// Left button only: a right or middle click does nothing.
		boolean down = this.input.isLeftMousePressed();
		this.clicked = down && !this.mouseWasDown;
		// Compared here, not with InputManager.isMouseMoved(), which other
		// screens reset when they read it.
		this.moved = this.input.getMouseX() != this.lastX
				|| this.input.getMouseY() != this.lastY;
	}

	/**
	 * @param key
	 *            Key code; must be one of the watched keys.
	 * @return True if the key went down this frame.
	 */
	boolean pressed(final int key) {
		for (int i = 0; i < this.keys.length; i++)
			if (this.keys[i] == key)
				return this.input.isKeyDown(key) && !this.wasDown[i];
		return false;
	}

	/** @return True if the left mouse button went down this frame. */
	boolean clicked() {
		return this.clicked;
	}

	/** @return True if the mouse moved this frame (for hover). */
	boolean moved() {
		return this.moved;
	}

	/**
	 * @param areas
	 *            Areas on screen, e.g. the rows of a menu (null entries are
	 *            skipped).
	 * @param x
	 *            Mouse x.
	 * @param y
	 *            Mouse y.
	 * @return Index of the first area that contains the point, or -1.
	 */
	static int indexAt(final Rectangle[] areas, final int x, final int y) {
		for (int i = 0; i < areas.length; i++)
			if (areas[i] != null && areas[i].contains(x, y))
				return i;
		return -1;
	}

	/** @return Mouse x on the screen. */
	int mouseX() {
		return this.input.getMouseX();
	}

	/** @return Mouse y on the screen. */
	int mouseY() {
		return this.input.getMouseY();
	}
}
