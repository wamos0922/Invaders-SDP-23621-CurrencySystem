package item;

import engine.DailyChallenge;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-189: Daily and Weekly Challenges built their item run before the
 * first stage set the selected ship's skill tree bonuses (Lucky Find,
 * Long Fuse, Cooled Barrel), so a challenge used the bonuses left over
 * from the previous run or ship.
 *
 * Each stage here does what GameScreen.initialize() does: set the ship's
 * bonuses with ItemSystem.setRunBonuses, then ItemSystem.forLevel. Both
 * challenge kinds start through DailyChallenge.startFreshItemRun.
 */
final class ChallengeSkillBonusRegressionTest {
    /** Bonuses of a ship with the item skills unlocked. */
    private static final double DROP = 0.10;
    private static final long GROUND = 4000;
    private static final int STACKS = 2;

    @TempDir Path temp;
    private String oldSave, oldBalance;

    @BeforeEach void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        oldBalance = System.getProperty(ItemBalance.PATH_PROPERTY);
        System.setProperty("game.saveDirectory", temp.toString());
        Path balance = Files.writeString(temp.resolve("balance.properties"), "");
        System.setProperty(ItemBalance.PATH_PROPERTY, balance.toString());
        ItemSystem.clearProfileCache(); // like launching the game
    }

    @AfterEach void tearDown() {
        ItemSystem.clearProfileCache();
        restore("game.saveDirectory", oldSave);
        restore(ItemBalance.PATH_PROPERTY, oldBalance);
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    /** What GameScreen.initialize() does for a level with the given ship bonuses. */
    private static ItemSystem stage(int level, double drop, long ground, int stacks) {
        ItemSystem.setRunBonuses(drop, ground, stacks);
        return ItemSystem.forLevel(level);
    }

    private static ItemSystem skilledStage(int level) {
        return stage(level, DROP, GROUND, STACKS);
    }

    private static ItemSystem plainStage(int level) {
        return stage(level, 0, 0, 0);
    }

    private static ItemBalance balanceOf(ItemSystem items) throws Exception {
        Field field = ItemSystem.class.getDeclaredField("balance");
        field.setAccessible(true);
        return (ItemBalance) field.get(items);
    }

    private static void assertSkilled(ItemSystem items, String message) throws Exception {
        ItemBalance expected = ItemBalance.load().withBonuses(DROP, GROUND, STACKS);
        ItemBalance actual = balanceOf(items);
        assertEquals(expected.regularDropProbability, actual.regularDropProbability, 1e-9,
                message + ": Lucky Find drop chance");
        assertEquals(expected.groundLifetimeMillis, actual.groundLifetimeMillis,
                message + ": Long Fuse ground time");
        assertEquals(expected.rapidFireMaxStacks, actual.rapidFireMaxStacks,
                message + ": Cooled Barrel Rapid Fire stacks");
    }

    private static void assertPlain(ItemSystem items, String message) throws Exception {
        ItemBalance expected = ItemBalance.load();
        ItemBalance actual = balanceOf(items);
        assertEquals(expected.regularDropProbability, actual.regularDropProbability, 1e-9,
                message + ": Lucky Find drop chance");
        assertEquals(expected.groundLifetimeMillis, actual.groundLifetimeMillis,
                message + ": Long Fuse ground time");
        assertEquals(expected.rapidFireMaxStacks, actual.rapidFireMaxStacks,
                message + ": Cooled Barrel Rapid Fire stacks");
    }

    @Test void skilledShipBonusesDoNotLeakIntoAPlainShipChallenge() throws Exception {
        skilledStage(7); // previous run with the skilled ship
        DailyChallenge.startFreshItemRun(List.of());
        assertPlain(plainStage(14), "The plain ship's challenge has no skill bonuses");
    }

    @Test void challengeUsesTheSelectedShipsBonuses() throws Exception {
        plainStage(7); // previous run with a ship without the skills
        DailyChallenge.startFreshItemRun(List.of());
        assertSkilled(skilledStage(14), "The skilled ship's challenge gets its bonuses");
    }

    @Test void challengeRightAfterLaunchGetsTheBonuses() throws Exception {
        DailyChallenge.startFreshItemRun(List.of()); // no run since launching
        assertSkilled(skilledStage(14), "Bonuses apply even for the first run after launch");
    }

    @Test void laterStagesKeepTheChallengeRunAndItsBonuses() throws Exception {
        DailyChallenge.startFreshItemRun(List.of());
        ItemSystem first = skilledStage(14);
        ItemSystem second = skilledStage(30);
        assertSame(first, second, "Items still carry over between stages");
        assertSkilled(second, "Stage 2 keeps the bonuses");
    }

    @Test void nextChallengeWithAnotherShipStartsClean() throws Exception {
        DailyChallenge.startFreshItemRun(List.of());
        ItemSystem skilled = skilledStage(14);
        DailyChallenge.startFreshItemRun(List.of()); // e.g. the Weekly after the Daily
        ItemSystem plain = plainStage(14);
        assertNotSame(skilled, plain, "A new challenge gets a new item run");
        assertPlain(plain, "The second challenge doesn't keep the first ship's bonuses");
    }

    @Test void challengeStillDropsThePreviousRunsItems() {
        ItemSystem previous = plainStage(7);
        DailyChallenge.startFreshItemRun(List.of());
        assertNotSame(previous, plainStage(14), "The challenge doesn't reuse the previous run");
    }
}
