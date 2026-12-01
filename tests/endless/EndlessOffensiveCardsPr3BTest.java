package endless;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import entity.Bullet;
import entity.BulletPool;

/** Regression checks for the RPG and Chain Lightning offensive cards. */
public final class EndlessOffensiveCardsPr3BTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition)
            throw new AssertionError(message);
    }

    public static void main(final String[] args) {
        testCardLevels();
        testProjectileFlagsAndPoolReset();
        testChainTriggerGuard();
        testRpgBlastArea();
        testArtwork();
        System.out.println("EndlessOffensiveCardsPr3BTest: " + checks
                + " checks passed");
    }

    private static void testCardLevels() {
        int[] rpg = { 1, 2, 4 };
        int[] chain = { 2, 3, 5 };
        for (int level = 1; level <= 3; level++) {
            check(OffensiveCardMechanics.rpgProjectileCount(level) == rpg[level - 1],
                    "RPG level " + level + " projectile count");
            check(OffensiveCardMechanics.chainTargetCount(level) == chain[level - 1],
                    "Chain Lightning level " + level + " chain count");
        }
    }

    private static void testProjectileFlagsAndPoolReset() {
        Bullet bullet = BulletPool.getBullet(100, 300, -6);
        bullet.setRpg(true);
        check(bullet.isRpg(), "RPG flag is set");
        check(bullet.getColor().equals(new Color(255, 135, 35)),
                "RPG projectile is orange");
        bullet.setRpg(false);
        bullet.setPiercingCard(true);
        check(bullet.getColor().equals(new Color(255, 55, 55)),
                "Piercing Bullet projectile is red");
        bullet.setChainEligible(true);
        bullet.setChainTriggered(true);
        bullet.setPierce(Integer.MAX_VALUE);
        Set<Bullet> retired = new HashSet<Bullet>();
        retired.add(bullet);
        BulletPool.recycle(retired);

        Bullet reused = BulletPool.getBullet(120, 320, -6);
        check(reused == bullet, "pool reuses the retired projectile");
        check(!reused.isRpg() && !reused.isChainEligible()
                && !reused.isChainTriggered(), "card flags reset on reuse");
        check(reused.getPierce() == 0, "pierce count resets on reuse");
        check(reused.getColor().equals(Color.WHITE),
                "recycled projectile returns to the normal colour");
        retired.clear();
        retired.add(reused);
        BulletPool.recycle(retired);
    }

    private static void testChainTriggerGuard() {
        Bullet outer = BulletPool.getBullet(40, 300, -6);
        check(!OffensiveCardMechanics.beginChain(outer),
                "Multiple Shot outer bullets cannot start Chain Lightning");
        outer.setChainEligible(true);
        check(OffensiveCardMechanics.beginChain(outer),
                "the eligible centre bullet starts one chain");
        check(!OffensiveCardMechanics.beginChain(outer),
                "the same bullet cannot recursively start another chain");
        Set<Bullet> retired = new HashSet<Bullet>();
        retired.add(outer);
        BulletPool.recycle(retired);
    }

    private static void testRpgBlastArea() {
        check(OffensiveCardMechanics.insideRpgBlast(100, 100, 100, 100),
                "RPG blast includes its impact centre");
        check(OffensiveCardMechanics.insideRpgBlast(160, 160, 100, 100),
                "RPG blast includes the outer 3x3 boundary");
        check(!OffensiveCardMechanics.insideRpgBlast(161, 100, 100, 100),
                "RPG blast excludes targets beyond the 3x3 area");
    }

    private static void testArtwork() {
        String[] ids = { EndlessCardManager.EXPLOSIVE_RPG,
                EndlessCardManager.CHAIN_LIGHTNING };
        for (String id : ids)
            for (int level = 1; level <= 3; level++)
                check(EndlessCardVisuals.cardArt(id, level) != null,
                        id + " level " + level + " artwork loads");
    }
}
