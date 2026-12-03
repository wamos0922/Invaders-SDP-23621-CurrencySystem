package endless;

/** Pure level-value and timing rules for the GOG-120 defensive cards. */
public final class DefensiveCardMechanics {
    private DefensiveCardMechanics() { }

    public static int shieldHits(final int level) {
        return value(EndlessCardManager.ENERGY_SHIELD, level);
    }

    public static int freezePercent(final int level) {
        return value(EndlessCardManager.FREEZE_ENEMY, level);
    }

    public static int thrusterBonusPercent(final int level) {
        return value(EndlessCardManager.EVASIVE_THRUSTERS, level);
    }

    public static long barrierDurationMillis(final int level) {
        return value(EndlessCardManager.EMERGENCY_BARRIER, level) * 1000L;
    }

    public static double enemyMovementFactor(final int freezePercent) {
        int bounded = Math.max(0, Math.min(100, freezePercent));
        return (100 - bounded) / 100.0;
    }

    public static boolean isBarrierActive(final long now, final long until) {
        return until > now;
    }

    private static int value(final String cardId, final int level) {
        if (level < 1 || level > EndlessCardManager.MAX_LEVEL)
            return 0;
        return EndlessCardManager.getCard(cardId).getLevelValue(level);
    }
}
