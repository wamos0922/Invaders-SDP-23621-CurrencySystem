package endless;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import entity.Bullet;
import entity.BulletPool;
import entity.EnemyShipFormation;
import entity.EnemyShip;
import engine.DrawManager.SpriteType;
import engine.soundEngine.Sound;

/** Regression checks for Endless offensive cards and their sound mappings. */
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
        testOffensiveCardSoundMappings();
        testChainTriggerGuard();
        testFormationAdjacency();
        testRpgBlastArea();
        testHomingMissile();
        testArtwork();
        System.out.println("EndlessOffensiveCardsPr3BTest: " + checks
                + " checks passed");
    }


    private static void testOffensiveCardSoundMappings() {
        checkSound(Sound.CHAIN_LIGHTNING_LINK_1,
                "sounds/endless_cards/offensive/chain_lightning/link_1.wav");
        checkSound(Sound.CHAIN_LIGHTNING_LINK_2,
                "sounds/endless_cards/offensive/chain_lightning/link_2.wav");
        checkSound(Sound.CHAIN_LIGHTNING_LINK_3,
                "sounds/endless_cards/offensive/chain_lightning/link_3.wav");
        checkSound(Sound.CHAIN_LIGHTNING_LINK_4,
                "sounds/endless_cards/offensive/chain_lightning/link_4.wav");
        checkSound(Sound.EXPLOSIVE_RPG_LAUNCH,
                "sounds/endless_cards/offensive/explosive_rpg/launch.wav");
        checkSound(Sound.EXPLOSIVE_RPG_TARGET_LOCK,
                "sounds/endless_cards/offensive/explosive_rpg/target_lock.wav");
        checkSound(Sound.EXPLOSIVE_RPG_EXPLOSION,
                "sounds/endless_cards/offensive/explosive_rpg/explosion.wav");
        checkSound(Sound.PIERCING_BULLET_HIT,
                "sounds/endless_cards/offensive/piercing_bullet/pierce.wav");
    }

    private static void checkSound(final Sound sound, final String expectedPath) {
        check(sound.getPath().equals(expectedPath),
                sound.name() + " maps to its replaceable audio asset");
        check(sound.getCategory() == Sound.Category.SFX,
                sound.name() + " is categorized as a sound effect");
    }

    private static void testCardLevels() {
        int[] rpg = { 1, 2, 4 };
        int[] chain = { 2, 3, 5 };
        for (int level = 1; level <= 3; level++) {
            check(OffensiveCardMechanics.rpgProjectileCount(level) == rpg[level - 1],
                    "RPG level " + level + " projectile count");
            check(OffensiveCardMechanics.chainTargetCount(level) == chain[level - 1],
                    "Chain Lightning level " + level + " total target count includes the original hit");
            check(OffensiveCardMechanics.chainAdditionalTargetCount(level)
                            == chain[level - 1] - 1,
                    "Chain Lightning level " + level + " adds only the remaining targets");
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
        check(bullet.isPiercingCard(), "Piercing Bullet card flag is readable");
        check(bullet.getColor().equals(new Color(190, 90, 255)),
                "Piercing Bullet projectile is luminous purple");
        bullet.setChainEligible(true);
        bullet.setChainTriggered(true);
        bullet.setPierce(Integer.MAX_VALUE);
        Set<Bullet> retired = new HashSet<Bullet>();
        retired.add(bullet);
        BulletPool.recycle(retired);

        Bullet reused = BulletPool.getBullet(120, 320, -6);
        check(reused == bullet, "pool reuses the retired projectile");
        check(!reused.isRpg() && !reused.isPiercingCard()
                && !reused.isChainEligible() && !reused.isChainTriggered(),
                "card flags reset on reuse");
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

    private static void testFormationAdjacency() {
        for (int column = -1; column <= 1; column++) {
            for (int row = -1; row <= 1; row++) {
                if (column == 0 && row == 0)
                    continue;
                check(EnemyShipFormation.isAdjacentFormationCell(
                        4, 3, 4 + column, 3 + row),
                        "all eight surrounding formation cells are adjacent");
            }
        }
        check(!EnemyShipFormation.isAdjacentFormationCell(4, 3, 4, 3),
                "the source cell is not its own neighbour");
        check(!EnemyShipFormation.isAdjacentFormationCell(4, 3, 6, 3),
                "a two-column jump is not adjacent");
        check(!EnemyShipFormation.isAdjacentFormationCell(4, 3, 4, 5),
                "a two-row jump is not adjacent");
    }

    private static void testRpgBlastArea() {
        check(OffensiveCardMechanics.chooseRandomAdjacent(null, new java.util.Random()) == null,
                "Chain Lightning stops when there are no adjacent cells");
        check(OffensiveCardMechanics.chooseRandomAdjacent(
                java.util.Collections.<entity.EnemyShip>emptyList(),
                new java.util.Random()) == null,
                "Chain Lightning does not jump when every adjacent cell is empty");
        check(OffensiveCardMechanics.rpgBlastOverlapsBounds(
                150, 90, 40, 30, 100, 100),
                "RPG blast damages a boss-sized hitbox without projectile overlap");
        check(!OffensiveCardMechanics.rpgBlastOverlapsBounds(
                161, 90, 40, 30, 100, 100),
                "RPG blast does not reach a boss beyond the area boundary");
        check(OffensiveCardMechanics.insideRpgBlast(100, 100, 100, 100),
                "RPG blast includes its impact centre");
        check(OffensiveCardMechanics.insideRpgBlast(160, 160, 100, 100),
                "RPG blast includes the outer 3x3 boundary");
        check(!OffensiveCardMechanics.insideRpgBlast(161, 100, 100, 100),
                "RPG blast excludes targets beyond the 3x3 area");
    }

    private static void testHomingMissile() {
        EnemyShip target = new EnemyShip(100, 100, SpriteType.EnemyShipA1);
        Bullet missile = new Bullet(100, 300, -2, 18, 28);
        missile.setRpg(true);
        missile.setRpgTarget(target);
        check(missile.isRpgTargetAlive(), "homing missile has a live target");
        for (int i = 0; i < 80; i++)
            missile.update();
        check(missile.getPositionY() < 300,
                "missile advances towards its target at a controlled speed");
        check(missile.getPositionX() >= 80 && missile.getPositionX() <= 120,
                "missile steering remains smooth instead of making a sharp turn");
        target.destroy();
        check(!missile.isRpgTargetAlive(),
                "missile detects when its locked target is destroyed");
        EnemyShip replacement = new EnemyShip(180, 100, SpriteType.EnemyShipB1);
        missile.setRpgTarget(replacement);
        check(missile.isRpgTargetAlive(),
                "missile can acquire a replacement target");
    }

    private static void testArtwork() {
        String[] ids = { EndlessCardManager.EXPLOSIVE_RPG,
                EndlessCardManager.CHAIN_LIGHTNING,
                EndlessCardManager.ENERGY_SHIELD,
                EndlessCardManager.FREEZE_ENEMY,
                EndlessCardManager.EVASIVE_THRUSTERS,
                EndlessCardManager.EMERGENCY_BARRIER,
                EndlessCardManager.DEFLECT_BARRIER };
        for (String id : ids)
            for (int level = 1; level <= 3; level++)
                check(EndlessCardVisuals.cardArt(id, level) != null,
                        id + " level " + level + " artwork loads");
    }
}
