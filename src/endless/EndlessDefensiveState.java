package endless;

/** Per-level runtime state for the Energy Shield and temporary barriers. */
public final class EndlessDefensiveState {
    private int shieldHitsRemaining;
    private long barrierUntil;
    private boolean deflectBarrier;

    /** Refreshes Energy Shield and clears temporary barriers for a new level. */
    public void beginLevel(final int shieldHits) {
        shieldHitsRemaining = Math.max(0, shieldHits);
        barrierUntil = 0L;
        deflectBarrier = false;
    }

    /**
     * Returns true when an incoming hit is absorbed or deflected. A shield
     * charge is consumed only when no temporary barrier is already active.
     */
    public boolean blocksHit(final long now) {
        if (DefensiveCardMechanics.isBarrierActive(now, barrierUntil))
            return true;
        if (shieldHitsRemaining > 0) {
            shieldHitsRemaining--;
            return true;
        }
        return false;
    }

    /** Starts the selected barrier after a clean hit has already cost HP. */
    public void activateBarrier(final long now, final long durationMillis,
                                final boolean deflect) {
        if (durationMillis > 0L) {
            barrierUntil = now + durationMillis;
            deflectBarrier = deflect;
        }
    }

    /** True only while the selected Deflect Barrier is active. */
    public boolean isDeflectBarrierActive(final long now) {
        return deflectBarrier && DefensiveCardMechanics.isBarrierActive(now, barrierUntil);
    }

    /** True only while the selected Emergency Barrier is active. */
    public boolean isEmergencyBarrierActive(final long now) {
        return !deflectBarrier && DefensiveCardMechanics.isBarrierActive(now, barrierUntil);
    }

    public int getShieldHitsRemaining() {
        return shieldHitsRemaining;
    }

    /**
     * Preserves the remaining barrier duration across a game pause.
     * An already-expired barrier is never reactivated by a later pause.
     */
    public void resumeAfterPause(final long pauseStartedAt,
                                 final long resumedAt) {
        if (barrierUntil > pauseStartedAt && resumedAt > pauseStartedAt) {
            barrierUntil += resumedAt - pauseStartedAt;
        }
    }

    public long getBarrierUntil() {
        return barrierUntil;
    }

    public boolean isDeflectBarrier() {
        return deflectBarrier;
    }
}
