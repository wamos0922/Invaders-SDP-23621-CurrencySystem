package endless;

/** Regression checks for the GOG-120 defensive-card level values and timing. */
public final class DefensiveCardMechanicsTest {
    private static int checks;

    private static void check(final boolean condition, final String message) {
        checks++;
        if (!condition)
            throw new AssertionError(message);
    }

    public static void main(final String[] args) {
        int[] shield = { 1, 3, 5 };
        int[] freeze = { 50, 70, 100 };
        int[] thrusters = { 20, 35, 60 };
        long[] barrier = { 3000L, 6000L, 10000L };
        for (int level = 1; level <= 3; level++) {
            check(DefensiveCardMechanics.shieldHits(level) == shield[level - 1],
                    "Energy Shield level " + level + " absorbs the required hits");
            check(DefensiveCardMechanics.freezePercent(level) == freeze[level - 1],
                    "Freeze Enemy level " + level + " has the required slow percentage");
            check(DefensiveCardMechanics.thrusterBonusPercent(level) == thrusters[level - 1],
                    "Evasive Thrusters level " + level + " has the required speed bonus");
            check(DefensiveCardMechanics.barrierDurationMillis(level) == barrier[level - 1],
                    "Barrier level " + level + " has the required duration");
        }
        check(DefensiveCardMechanics.enemyMovementFactor(50) == 0.5,
                "Level 1 freeze retains half enemy movement");
        check(Math.abs(DefensiveCardMechanics.enemyMovementFactor(70) - 0.3) < 0.000001,
                "Level 2 freeze retains thirty percent enemy movement");
        check(DefensiveCardMechanics.enemyMovementFactor(100) == 0.0,
                "Level 3 freeze stops enemy movement");
        check(DefensiveCardMechanics.isBarrierActive(1000L, 1001L),
                "Barrier is active before its expiry");
        check(!DefensiveCardMechanics.isBarrierActive(1001L, 1001L),
                "Barrier expires at its end time");
        check(DefensiveCardMechanics.shieldHits(0) == 0
                        && DefensiveCardMechanics.barrierDurationMillis(4) == 0,
                "Unowned and out-of-range card levels have no effect");

        EndlessDefensiveState state = new EndlessDefensiveState();
        state.beginLevel(3);
        check(state.blocksHit(100L) && state.getShieldHitsRemaining() == 2,
                "first shield charge absorbs one hit");
        check(state.getBarrierUntil() == 0L,
                "a shield-absorbed hit does not activate a barrier");
        check(state.blocksHit(200L) && state.blocksHit(300L)
                        && state.getShieldHitsRemaining() == 0,
                "remaining shield charges absorb exactly two more hits");
        check(!state.blocksHit(400L), "fourth hit passes after shield charges are spent");
        state.activateBarrier(500L, 3000L, true);
        check(state.blocksHit(501L) && state.blocksHit(3499L),
                "active barrier blocks later hits without consuming shield charges");
        check(state.isDeflectBarrierActive(501L) && !state.isEmergencyBarrierActive(501L),
                "Deflect Barrier is tracked distinctly for its visual and reflection effect");
        check(!state.blocksHit(3500L), "barrier stops blocking at its expiry");
        state.beginLevel(1);
        check(state.getShieldHitsRemaining() == 1 && state.getBarrierUntil() == 0L,
                "new level refreshes shield and clears temporary barrier");
        check(!state.isDeflectBarrierActive(6000L) && !state.isDeflectBarrier(),
                "new level clears the previous barrier type");
        state.activateBarrier(7000L, 6000L, false);
        check(state.isEmergencyBarrierActive(7001L)
                        && !state.isDeflectBarrierActive(7001L),
                "Emergency Barrier has its own active visual state");
        System.out.println("DefensiveCardMechanicsTest: " + checks + " checks passed");
    }
}
