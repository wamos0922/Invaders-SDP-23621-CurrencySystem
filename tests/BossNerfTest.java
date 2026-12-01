import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import engine.Core;
import engine.DailyChallenge;
import entity.AIWarship;
import entity.BossNerf;
import entity.Bullet;
import entity.RingDreadnought;
import entity.TempestQueen;

/**
 * Standalone checks for the challenge boss nerf (GOG-47): while a challenge
 * runs, the Act 1-3 bosses have half the health, attack half as often and
 * fire slower bullets; outside a challenge they are the story bosses.
 */
public final class BossNerfTest {
    private static final int WIDTH = 448;
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static int intField(Object target, String name) throws Exception {
        return field(target.getClass(), name).getInt(target);
    }

    private static void setLong(Object target, String name, long value) throws Exception {
        field(target.getClass(), name).setLong(target, value);
    }

    private static Object call(Object target, String name, Object... args) throws Exception {
        for (Method m : target.getClass().getDeclaredMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(target, args);
            }
        throw new NoSuchMethodException(name);
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        nerfNumbers();
        try {
            DailyChallenge.setRunning(false);
            storyBossesAreUnchanged();
            DailyChallenge.setRunning(true);
            warshipIsNerfed();
            queenIsNerfed();
            dreadnoughtIsNerfed();
        } finally {
            DailyChallenge.setRunning(false);
        }
        System.out.println("PASS: " + checks + " checks");
    }

    private static void nerfNumbers() {
        check(BossNerf.hp(15) == 8 && BossNerf.hp(20) == 10, "HP x 0.5, rounded up");
        check(BossNerf.attackMillis(1200) == 2400, "Time between attacks x 2");
        check(BossNerf.bulletSpeed(5) == 4 && BossNerf.bulletSpeed(4) == 3
                && BossNerf.bulletSpeed(3) == 2, "Bullet speed x 0.75, rounded");
        DailyChallenge.setRunning(true);
        check(BossNerf.active(), "Active in a challenge");
        DailyChallenge.setRunning(false);
        check(!BossNerf.active(), "Not active outside a challenge");
    }

    private static void storyBossesAreUnchanged() throws Exception {
        AIWarship warship = new AIWarship(WIDTH / 2 - 24, 100);
        check(warship.getMaxHp() == 15 && warship.getHp() == 15, "Story AI Warship 15 HP");
        check(intField(warship, "droneCount") == 4, "Story AI Warship 4 drones");
        check(intField(warship, "shotMillis") == AIWarship.SHOT_MILLIS
                && intField(warship, "bulletSpeed") == 5, "Story AI Warship attacks");
        TempestQueen queen = new TempestQueen(WIDTH / 2 - 24, 100);
        check(queen.getMaxHp() == 15 && queen.getHp() == 15, "Story Tempest Queen 15 HP");
        check(intField(queen, "shotMillis") == TempestQueen.SHOT_MILLIS
                && intField(queen, "bulletSpeed") == 5, "Story Tempest Queen attacks");
        check(intField(queen, "shieldClosedMillis") == 4000
                && intField(queen, "shieldOpenMillis") == 2000,
                "Story Tempest Queen shield up 4 s, down 2 s");
        RingDreadnought ring = new RingDreadnought(WIDTH / 2 - 24, 100);
        check(ring.getMaxHp() == 20 && ring.getHp() == 20, "Story Ring Dreadnought 20 HP");
        check(intField(ring, "fanMillis") == RingDreadnought.FAN_MILLIS
                && intField(ring, "fanSpeedY") == RingDreadnought.FAN_SPEED_Y,
                "Story Ring Dreadnought attacks");
    }

    private static void warshipIsNerfed() throws Exception {
        AIWarship boss = new AIWarship(WIDTH / 2 - 24, 100);
        check(boss.getMaxHp() == 8 && boss.getHp() == 8, "Challenge AI Warship 8 HP");
        check(intField(boss, "phase2Hp") == 4, "Phase 2 at 4 HP");
        check(intField(boss, "shotMillis") == 2400, "Aimed shots every 2.4 s");
        boss.startFight();
        setLong(boss, "introEndsAt", System.currentTimeMillis() - 1);
        setLong(boss, "nextShotAt", System.currentTimeMillis() - 1);
        boss.moveBoss(WIDTH, 520, null);
        boss.setTarget(WIDTH / 2, 600);
        Set<Bullet> bullets = new HashSet<Bullet>();
        check(boss.shoot(bullets, null) && bullets.size() == 2, "Still a double shot");
        for (Bullet b : bullets)
            check(b.getSpeed() <= 4, "Aimed bullets at speed 4 or less, got " + b.getSpeed());
        bullets.clear();
        check(!boss.shoot(bullets, null), "No shot again straight away");
        // Phase 2 at half the nerfed health calls only 2 healing drones.
        while (boss.getHp() > 4)
            boss.manageCollisionsBoss(null);
        check(boss.getMinions().size() == 2, "Phase 2 at 4 HP calls 2 drones (story 4)");
    }

    private static void queenIsNerfed() throws Exception {
        TempestQueen boss = new TempestQueen(WIDTH / 2 - 24, 100);
        check(boss.getMaxHp() == 8 && boss.getHp() == 8, "Challenge Tempest Queen 8 HP");
        check(intField(boss, "phase2Hp") == 4, "Phase 2 at 4 HP");
        check(intField(boss, "shotMillis") == 2000
                && intField(boss, "shotPhase2Millis") == 1000, "Shots every 2 s / 1 s");
        check(intField(boss, "mobShotMinMillis") == 3000
                && intField(boss, "mobShotMaxMillis") == 5000, "Mob shots every 3-5 s");
        check(intField(boss, "bulletSpeed") == 4, "Bullet speed 4");
        for (int i = 0; i < 50; i++) {
            int delay = (Integer) call(boss, "nextMobShotDelay");
            check(delay >= 3000 && delay <= 5000, "Mob shot delay in 3-5 s: " + delay);
        }
        check(intField(boss, "shieldClosedMillis") == 2000,
                "Shield up 2 s (story 4 s)");
        check(intField(boss, "shieldOpenMillis") == 4000
                && intField(boss, "shieldOpenPhase2Millis") == 3000,
                "Shield down 4 s / 3 s (story 2 s / 1.5 s)");
    }

    private static void dreadnoughtIsNerfed() throws Exception {
        RingDreadnought boss = new RingDreadnought(WIDTH / 2 - 24, 100);
        check(boss.getMaxHp() == 10 && boss.getHp() == 10, "Challenge Ring Dreadnought 10 HP");
        check(intField(boss, "phase2Hp") == 5, "Phase 2 at 5 HP");
        check(intField(boss, "fanMillis") == 4000
                && intField(boss, "fanPhase2Millis") == 2400, "Fans every 4 s / 2.4 s");
        check(intField(boss, "burstMillis") == 6000, "Bursts every 6 s");
        check(intField(boss, "shotgunMillis") == 8000, "Swoop every 8 s");
        Set<Bullet> bullets = new HashSet<Bullet>();
        call(boss, "fireFans", bullets);
        for (Bullet b : bullets)
            check(b.getSpeed() == 3, "Fan bullets at speed 3");
        bullets.clear();
        call(boss, "fireBurst", bullets);
        for (Bullet b : bullets)
            check(b.getSpeed() == 2, "Burst bullets at speed 2");
        bullets.clear();
        call(boss, "fireShotgun", bullets);
        for (Bullet b : bullets)
            check(b.getSpeed() == 4, "Shotgun pellets at speed 4");
    }
}
