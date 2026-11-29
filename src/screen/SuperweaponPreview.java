package screen;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import engine.Core;
import engine.Frame;
import engine.StoryBackgrounds;
import entity.Ship;
import entity.SuperweaponFight;
import entity.SuperweaponFight.Attack;
import entity.SuperweaponFight.Kind;
import story.StoryMusic;

/**
 * GOG-105 temporary branch: end-to-end cinematic preview.
 * This version plays:
 * 1) AI Commander -> Superweapon assembly transition,
 * 2) the playable Superweapon fight,
 * 3) the Superweapon destruction ending.
 */
public final class SuperweaponPreview extends Screen {
    private static final int WIDTH = 448, HEIGHT = 520, FPS = 60;
    private static final Kind[] TEST_BULLETS = { Kind.NORMAL, Kind.FREEZE, Kind.FAST,
            Kind.SPLIT, Kind.VULNERABLE, Kind.ACCELERATED };

    private final boolean invincible = !"false".equalsIgnoreCase(
            System.getProperty("superweapon.invincible", "true"));
    private final Set<Integer> held = new HashSet<>();
    private BufferedImage background;
    private SuperweaponSequence sequence;
    private Ship ship;
    private int bulletIndex;

    public SuperweaponPreview(final int width, final int height, final int fps) {
        super(width, height, fps);
    }

    public static void main(final String[] args) {
        Frame frame = new Frame(WIDTH, HEIGHT, Core.SCALE);
        frame.setTitle("GoG - Superweapon cinematic preview");
        try {
            Core.getDrawManager().setFrame(frame);
            frame.setScreen(
                    new SuperweaponPreview(frame.getWidth(), frame.getHeight(), FPS));
        } finally {
            StoryMusic.stop();
            frame.dispose();
        }
    }

    @Override
    public void initialize() {
        background = StoryBackgrounds.forLevel(40);
        reset();
        System.out.println("Superweapon cinematic preview:");
        System.out.println("A/D move, Space shoot, Space/Enter/click continues disassembly, R restart, Esc exit");
        System.out.println("During the fight: F2 skip shield | F9 defeat boss | T toggle auto | Q cycle projectile");
        System.out.println("1 single laser, 2 all lasers, 3 mega laser, 4 bomb, 5 escorts,");
        System.out.println("6 homing, 7 left->right lasers, 8 right->left lasers,");
        System.out.println("9 converging combo, 0 reflection, E EMP shockwave");
    }

    private void reset() {
        StoryMusic.stop();
        sequence = new SuperweaponSequence(width, height, invincible,
                System.nanoTime());
        ship = new Ship(sequence.getFight().getPlayerX(),
                sequence.getFight().getPlayerY());
        bulletIndex = 0;
    }

    private boolean pressed(final int key) {
        if (inputManager.isKeyDown(key))
            return held.add(key);
        held.remove(key);
        return false;
    }

    @Override
    protected void update() {
        if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
            StoryMusic.stop();
            isRunning = false;
            return;
        }
        if (pressed(KeyEvent.VK_R))
            reset();

        boolean confirm = inputManager.isKeyDown(KeyEvent.VK_SPACE)
                || inputManager.isKeyDown(KeyEvent.VK_ENTER) || inputManager.isLeftMousePressed();
        if (sequence.getPhase() == SuperweaponSequence.Phase.OUTRO && pressed(KeyEvent.VK_ENTER))
            sequence.skipOutro();
        else if (sequence.getPhase() != SuperweaponSequence.Phase.OUTRO)
            pressed(KeyEvent.VK_ENTER); // consume held confirmation before any later skip

        SuperweaponSequence.Phase previousPhase = sequence.getPhase();
        boolean wasLost = sequence.getFight().isLost();
        if (sequence.isFightActive()) {
            int direction = handleFightDebugAndControls();
            sequence.tick(direction, inputManager.isKeyDown(KeyEvent.VK_SPACE));
        } else {
            sequence.tick(0, false, confirm);
        }

        if (previousPhase == SuperweaponSequence.Phase.WAITING
                && sequence.getPhase() == SuperweaponSequence.Phase.ASSEMBLY) {
            StoryMusic.playForSuperweapon();
        }
        if ((!wasLost && sequence.getFight().isLost())
                || (previousPhase == SuperweaponSequence.Phase.FIGHT
                && sequence.getPhase() == SuperweaponSequence.Phase.OUTRO)) {
            StoryMusic.stop();
        }
        updateShipVisual();
        draw();
    }

    private int handleFightDebugAndControls() {
        SuperweaponFight fight = sequence.getFight();
        if (pressed(KeyEvent.VK_F2))
            fight.skipShield();
        if (pressed(KeyEvent.VK_F9))
            fight.defeatForDeveloper();
        if (pressed(KeyEvent.VK_T)) {
            fight.setAutomatic(!fight.isAutomatic());
            System.out.println("Automatic attacks: " + fight.isAutomatic());
        }
        if (pressed(KeyEvent.VK_Q)) {
            Kind k = TEST_BULLETS[bulletIndex % TEST_BULLETS.length];
            if (fight.fireTestBullet(k)) {
                bulletIndex++;
                System.out.println("Bullet: " + k);
            }
        }
        int[] keys = { KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3,
                KeyEvent.VK_4, KeyEvent.VK_5, KeyEvent.VK_6, KeyEvent.VK_7,
                KeyEvent.VK_8, KeyEvent.VK_9, KeyEvent.VK_0 };
        Attack[] attacks = Attack.values();
        for (int i = 0; i < keys.length; i++)
            if (pressed(keys[i])) {
                boolean ok = fight.trigger(attacks[i]);
                System.out.println(attacks[i]
                        + (ok ? " triggered"
                        : " unavailable (phase/cooldown/active attack)"));
            }
        if (pressed(KeyEvent.VK_E)) {
            boolean ok = fight.trigger(Attack.SLOW_WAVE);
            System.out.println("EMP shockwave"
                    + (ok ? " triggered" : " unavailable (active attack)"));
        }
        boolean left = inputManager.isKeyDown(KeyEvent.VK_LEFT)
                || inputManager.isKeyDown(KeyEvent.VK_A);
        boolean right = inputManager.isKeyDown(KeyEvent.VK_RIGHT)
                || inputManager.isKeyDown(KeyEvent.VK_D);
        return (right ? 1 : 0) - (left ? 1 : 0);
    }

    private void updateShipVisual() {
        SuperweaponFight fight = sequence.getFight();
        ship.setPositionX(fight.getPlayerX());
        ship.setPositionY(fight.getPlayerY());
        ship.setSkinColor(fight.isFrozen() ? new Color(74, 185, 232)
                : fight.isSlowed() ? new Color(255, 172, 65) : Color.GREEN);
        ship.update();
    }

    private void draw() {
        drawManager.initDrawing(this);
        if (background != null)
            drawManager.drawBackground(this, background);
        Graphics2D g = drawManager.getWorldGraphics();
        sequence.draw(g, drawManager.getPixelFont(12f, false));
        drawShip(g);
        drawHintOverlay(g);
        drawManager.completeDrawing(this);
    }

    private void drawShip(final Graphics2D g) {
        SuperweaponFight fight = sequence.getFight();
        boolean blink = !fight.isRecovering() || (fight.getFrame() / 6) % 2 == 0;
        if (!fight.isLost() && blink)
            drawManager.drawEntity(ship, ship.getPositionX(), ship.getPositionY());
    }

    private void drawHintOverlay(final Graphics2D g) {
        Graphics2D hud = (Graphics2D) g.create();
        try {
            hud.setColor(new Color(155, 145, 164));
            hud.setFont(new java.awt.Font(java.awt.Font.MONOSPACED,
                    java.awt.Font.PLAIN, 10));
            switch (sequence.getPhase()) {
                case INTRO, WAITING, ASSEMBLY -> { }
                case FIGHT -> hud.drawString(
                        sequence.getFight().isAutomatic() ? "AUTO ON" : "AUTO OFF",
                        width - 65, 54);
                case OUTRO -> hud.drawString("ENTER SKIPS DESTRUCTION",
                        width - 150, 54);
                case FINISHED -> hud.drawString("R TO RESTART", width - 78, 54);
            }
        } finally {
            hud.dispose();
        }
    }
}
