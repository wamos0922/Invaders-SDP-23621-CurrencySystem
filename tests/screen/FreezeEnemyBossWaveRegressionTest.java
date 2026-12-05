package screen;

/**
 * Regression test for Endless boss waves with Freeze Enemy owned (GOG-122).
 *
 * Boss waves do not initialise an EnemyShipFormation. Drawing the freeze
 * overlay must therefore safely skip the regular-formation loop.
 */
public final class FreezeEnemyBossWaveRegressionTest {
    private FreezeEnemyBossWaveRegressionTest() {
    }

    public static void main(final String[] args) {
        // A null formation represents a boss wave; Freeze Enemy can still be owned.
        // The renderer must safely skip regular enemies instead of throwing NPE.
        GameScreen.drawFreezeEnemyFormation(null, null, System.currentTimeMillis());
        System.out.println("FreezeEnemyBossWaveRegressionTest: boss-wave null formation passed");
    }
}
