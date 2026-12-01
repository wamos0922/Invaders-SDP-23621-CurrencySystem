package endless;

import entity.Bullet;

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

    /** Claims a normal bullet's one permitted chain trigger. */
    public static boolean beginChain(final Bullet bullet) {
        if (bullet == null || !bullet.isChainEligible()
                || bullet.isChainTriggered())
            return false;
        bullet.setChainTriggered(true);
        return true;
    }

    /** Tests the square 3-by-3 splash region centred on the RPG impact. */
    public static boolean insideRpgBlast(final int enemyX, final int enemyY,
            final int centerX, final int centerY) {
        return Math.abs(enemyX - centerX) <= RPG_BLAST_RADIUS_X
                && Math.abs(enemyY - centerY) <= RPG_BLAST_RADIUS_Y;
    }
}
