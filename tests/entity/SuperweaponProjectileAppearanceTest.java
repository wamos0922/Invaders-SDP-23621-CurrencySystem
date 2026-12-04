package entity;

import engine.DrawManager;
import engine.DrawManager.SpriteType;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-169: preserve native projectile appearance across the Superweapon transition. */
final class SuperweaponProjectileAppearanceTest {
    private static final int WIDTH = 640, HEIGHT = 720, X = 100, Y = 560;
    // Deliberately differs from the standalone Superweapon's hardcoded mask.
    private static final boolean[][] MASK = {
        {true,false,false,false,false},
        {true,true,true,true,true},
        {true,false,false,false,false}
    };
    private Field sprites;
    private Object previousSprites;

    @BeforeEach
    void installSpriteFixture() throws Exception {
        sprites = DrawManager.class.getDeclaredField("spriteMap");
        sprites.setAccessible(true);
        previousSprites = sprites.get(null);
        Map<SpriteType, boolean[][]> fixture = new EnumMap<>(SpriteType.class);
        fixture.put(SpriteType.Bullet, MASK);
        sprites.set(null, fixture);
    }

    @AfterEach
    void restoreSprites() throws Exception {
        if (sprites != null) sprites.set(null, previousSprites);
    }

    @Test
    void standardProjectileUsesNativeSprite() throws Exception {
        SuperweaponFight fight = fight(false);
        importProjectile(fight, new Bullet(X, Y, -6));
        assertSprite(render(fight), 6, 10, Color.WHITE, false);
    }

    @Test
    void customSizePreservesNativeSpriteAndTint() throws Exception {
        SuperweaponFight fight = fight(false);
        Bullet bullet = tintedBullet(18, 30);
        importProjectile(fight, bullet);
        assertSprite(render(fight), 18, 30, bullet.getColor(), false);
    }

    @Test
    void recycledBulletCannotChangeImportedAppearance() throws Exception {
        SuperweaponFight fight = fight(false);
        Bullet bullet = tintedBullet(6, 10);
        Color expected = bullet.getColor();
        importProjectile(fight, bullet);
        bullet.resetCardFlags();
        bullet.setPositionX(20);
        assertSprite(render(fight), 6, 10, expected, false);
    }

    @Test
    void enabledCometTrailKeepsNativeSpriteVisible() throws Exception {
        SuperweaponFight fight = fight(true);
        Bullet bullet = tintedBullet(6, 10);
        importProjectile(fight, bullet);
        BufferedImage actual = render(fight);
        assertSprite(actual, 6, 10, bullet.getColor(), true);
        // The shared trail's glow covers this pixel, independent of random sparks.
        assertNotEquals(0, actual.getRGB(X - 2, Y - 2), "Comet Trail should be visible");
    }

    @Test
    void disabledCometTrailDoesNotDrawGlow() throws Exception {
        SuperweaponFight fight = fight(false);
        importProjectile(fight, new Bullet(X, Y, -6));
        assertEquals(0, render(fight).getRGB(X - 2, Y - 2), "Disabled trail drew a glow");
    }

    @Test
    void standalonePreviewStillDrawsDefaultProjectileWithoutSpriteMap() throws Exception {
        sprites.set(null, null);
        SuperweaponFight fight = fight(false);
        fight.addPlayerProjectile(X + 3, Y + 5, 0, -6, 6, 10);
        assertEquals(Color.WHITE.getRGB(), render(fight).getRGB(X + 3, Y),
                "Standalone projectile must retain its fallback sprite");
    }

    private static SuperweaponFight fight(boolean trail) {
        SuperweaponFight fight = new SuperweaponFight(WIDTH, HEIGHT, false, 169L);
        fight.setCometTrailEnabled(trail);
        return fight;
    }

    private static Bullet tintedBullet(int w, int h) {
        Bullet bullet = new Bullet(X, Y, -6, w, h);
        // Synthetic nonwhite tint to exercise appearance transfer, not a purchased skin.
        bullet.setVulnerable(true);
        return bullet;
    }

    private static void importProjectile(SuperweaponFight fight, Bullet bullet) throws Exception {
        // Compile and run against both revisions: the old path discards sprite/tint.
        Method method;
        try {
            method = SuperweaponFight.class.getMethod("addPlayerProjectile", Bullet.class);
        } catch (NoSuchMethodException beforeFix) {
            fight.addPlayerProjectile(bullet.getPositionX() + bullet.getWidth() / 2.0,
                    bullet.getPositionY() + bullet.getHeight() / 2.0,
                    bullet.getSpeedX(), bullet.getSpeed(), bullet.getWidth(), bullet.getHeight());
            return;
        }
        method.invoke(fight, bullet);
    }

    private static BufferedImage render(SuperweaponFight fight) {
        BufferedImage actual = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = actual.createGraphics();
        try { fight.draw(g); } finally { g.dispose(); }
        return actual;
    }

    private static void assertSprite(BufferedImage actual, int w, int h, Color color, boolean trail) {
        int cellW = w / 3, cellH = h / 5;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int pixel = actual.getRGB(X + x, Y + y);
                if (MASK[x / cellW][y / cellH]) {
                    assertEquals(color.getRGB(), pixel, "Native sprite/tint lost at " + x + "," + y);
                } else if (!trail) {
                    assertEquals(0, pixel, "Unexpected pixel outside native sprite at " + x + "," + y);
                }
            }
        }
    }
}
