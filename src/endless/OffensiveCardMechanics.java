package endless;

import entity.Bullet;
import entity.EnemyShip;
import java.util.List;
import java.util.Random;

/** Small, testable rules shared by the Endless offensive-card effects. */
public final class OffensiveCardMechanics {
    public static final int RPG_BLAST_RADIUS_X = 60;
    public static final int RPG_BLAST_RADIUS_Y = 60;

    private OffensiveCardMechanics() { }

    public static int rpgProjectileCount(final int level) {
        return EndlessCardManager.getCard(EndlessCardManager.EXPLOSIVE_RPG)
                .getLevelValue(level);
    }

    public static int chainTargetCount(final int level) {
        return EndlessCardManager.getCard(EndlessCardManager.CHAIN_LIGHTNING)
                .getLevelValue(level);
    }

    /** Number of extra enemies after the original bullet-hit enemy. */
    public static int chainAdditionalTargetCount(final int level) {
        return Math.max(0, chainTargetCount(level) - 1);
    }

    /**
     * Selects one live adjacent candidate at random. Returns null for an
     * absent/empty candidate list or an absent random generator.
     */
    public static EnemyShip chooseRandomAdjacent(final List<EnemyShip> candidates,
            final Random random) {
        if (candidates == null || candidates.isEmpty() || random == null)
            return null;
        List<EnemyShip> live = new java.util.ArrayList<EnemyShip>();
        for (EnemyShip enemy : candidates)
            if (enemy != null && !enemy.isDestroyed())
                live.add(enemy);
        if (live.isEmpty())
            return null;
        return live.get(random.nextInt(live.size()));
    }

    /** Claims a normal bullet's one permitted chain trigger. */
    public static boolean beginChain(final Bullet bullet) {
        if (bullet == null || !bullet.isChainEligible()
                || bullet.isChainTriggered())
            return false;
        bullet.setChainTriggered(true);
        return true;
    }

    /** True when the square RPG blast overlaps an entity's bounding rectangle. */
    public static boolean rpgBlastOverlapsBounds(final int entityX,
            final int entityY, final int entityWidth, final int entityHeight,
            final int centerX, final int centerY) {
        if (entityWidth <= 0 || entityHeight <= 0)
            return false;
        return entityX <= centerX + RPG_BLAST_RADIUS_X
                && entityX + entityWidth - 1 >= centerX - RPG_BLAST_RADIUS_X
                && entityY <= centerY + RPG_BLAST_RADIUS_Y
                && entityY + entityHeight - 1 >= centerY - RPG_BLAST_RADIUS_Y;
    }

    /** Tests the square 3-by-3 splash region centred on the RPG impact. */
    public static boolean insideRpgBlast(final int enemyX, final int enemyY,
            final int centerX, final int centerY) {
        return Math.abs(enemyX - centerX) <= RPG_BLAST_RADIUS_X
                && Math.abs(enemyY - centerY) <= RPG_BLAST_RADIUS_Y;
    }
}
