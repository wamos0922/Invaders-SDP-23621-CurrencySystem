import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import engine.Core;
import engine.EndlessBosses;
import engine.EndlessBosses.Kind;
import engine.EndlessMode;
import engine.GameState;
import entity.AICommander;
import entity.AIWarship;
import entity.Boss;
import entity.Bullet;
import entity.EnemyShip;
import entity.RingDreadnought;
import entity.Ship;
import entity.TempestQueen;
import screen.GameScreen;

/** Standalone checks for the endless boss enemy system (GOG-125). */
public final class EndlessBossesTest {
    private static final int WIDTH = 448;
    private static final int HEIGHT = 520;
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Field field(Class<?> type, String name) throws Exception {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                // keep looking in the superclass
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object get(Object target, String name) throws Exception {
        return field(target.getClass(), name).get(target);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        field(target.getClass(), name).set(target, value);
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        bossWavesAndCycles();
        deckShowsEveryBossBeforeRepeating();
        healthGrowsEachCycleUpToStory();
        storyBossesAreUnchanged();
        warshipNerf();
        queenNerf();
        dreadnoughtNerf();
        commanderNerf();
        dreadnoughtVolleysLeaveWiderGaps();
        commanderFiresFewerSlowerBullets();
        commanderBarrageCanBeDodged();
        commanderShockwaveIsEasier();
        endlessScreensSpawnBosses();
        rammingABossCostsALife();
        EndlessMode.setEnabled(false);
        System.out.println("PASS: " + checks + " checks");
    }

    private static void bossWavesAndCycles() {
        for (int wave = 1; wave <= 200; wave++)
            check(EndlessBosses.isBossWave(wave) == (wave % 10 == 0),
                    "Wave " + wave + " boss wave only every 10");
        check(EndlessBosses.cycle(10) == 1 && EndlessBosses.cycle(40) == 1,
                "Waves 10-40 are cycle 1");
        check(EndlessBosses.cycle(50) == 2 && EndlessBosses.cycle(80) == 2,
                "Waves 50-80 are cycle 2");
        check(EndlessBosses.cycle(90) == 3, "Wave 90 starts cycle 3");
    }

    /** Every 4 boss waves use all 4 bosses; never the same boss twice in a row. */
    private static void deckShowsEveryBossBeforeRepeating() {
        Set<Kind> firstBosses = EnumSet.noneOf(Kind.class);
        for (long seed = 0; seed < 300; seed++) {
            EndlessBosses.newRun(new Random(seed));
            Kind previous = null;
            for (int deck = 0; deck < 10; deck++) {
                Set<Kind> seen = EnumSet.noneOf(Kind.class);
                for (int i = 1; i <= 4; i++) {
                    int wave = (deck * 4 + i) * 10;
                    Kind boss = EndlessBosses.bossFor(wave);
                    check(boss == EndlessBosses.bossFor(wave),
                            "Same wave gives the same boss");
                    check(boss != previous, "No boss twice in a row (wave "
                            + wave + ", seed " + seed + ")");
                    seen.add(boss);
                    previous = boss;
                }
                check(seen.size() == 4, "Deck " + (deck + 1)
                        + " has all 4 bosses (seed " + seed + ")");
            }
            firstBosses.add(EndlessBosses.bossFor(10));
        }
        check(firstBosses.size() == 4, "Any boss can be the first boss");

        // Tester switch forces one boss; a wrong name is ignored.
        System.setProperty(EndlessBosses.FORCE_BOSS_SWITCH, "ai_commander");
        check(EndlessBosses.bossFor(10) == Kind.AI_COMMANDER
                && EndlessBosses.bossFor(20) == Kind.AI_COMMANDER,
                "Switch forces the AI Commander");
        System.setProperty(EndlessBosses.FORCE_BOSS_SWITCH, "nobody");
        EndlessBosses.newRun(new Random(3));
        Set<Kind> deck = EnumSet.noneOf(Kind.class);
        for (int wave = 10; wave <= 40; wave += 10)
            deck.add(EndlessBosses.bossFor(wave));
        check(deck.size() == 4, "Wrong name: normal deck");
        System.clearProperty(EndlessBosses.FORCE_BOSS_SWITCH);
    }

    private static void healthGrowsEachCycleUpToStory() {
        check(EndlessBosses.hp(9, 15, 1) == 9, "Cycle 1 uses the nerfed health");
        check(EndlessBosses.hp(9, 15, 2) == 11, "Cycle 2 has 2 more health");
        check(EndlessBosses.hp(9, 15, 3) == 13, "Cycle 3 has 4 more health");
        check(EndlessBosses.hp(9, 15, 10) == 15, "Never more than story health");
    }

    private static void storyBossesAreUnchanged() {
        check(new AIWarship(0, 100).getMaxHp() == 15, "Story AI Warship 15 HP");
        check(new TempestQueen(0, 100).getMaxHp() == 15, "Story Tempest Queen 15 HP");
        check(new RingDreadnought(0, 100).getMaxHp() == 20, "Story Ring Dreadnought 20 HP");
        check(new AICommander(0, AICommander.SPAWN_Y).getMaxHp() == 30,
                "Story AI Commander 30 HP");
    }

    private static void warshipNerf() throws Exception {
        AIWarship boss = new AIWarship(WIDTH / 2 - 24, 100);
        boss.makeEndless(1);
        check(boss.getMaxHp() == 9 && boss.getHp() == 9, "Endless AI Warship 9 HP");
        check((Integer) get(boss, "healMillis") == 5000, "Drones heal every 5 s");
        boss.startFight();
        set(boss, "introEndsAt", now() - 1);
        boss.moveBoss(WIDTH, HEIGHT, null);
        while (boss.getHp() > 4)
            boss.manageCollisionsBoss(null);
        check(boss.getMinions().size() == 2, "Phase 2 at 4 HP calls 2 drones");
        AIWarship second = new AIWarship(WIDTH / 2 - 24, 100);
        second.makeEndless(2);
        check(second.getMaxHp() == 11, "Cycle 2 AI Warship 11 HP");
    }

    private static void queenNerf() throws Exception {
        TempestQueen boss = new TempestQueen(WIDTH / 2 - 24, 100);
        boss.makeEndless(1);
        check(boss.getMaxHp() == 9 && boss.getHp() == 9, "Endless Tempest Queen 9 HP");
        check((Integer) get(boss, "shieldOpenMillis") == 3000
                && (Integer) get(boss, "shieldOpenPhase2Millis") == 2000,
                "Shield open 3 s, 2 s in phase 2");
        boss.startFight();
        set(boss, "introEndsAt", now() - 1);
        set(boss, "phase2", true);
        set(boss, "shieldOpen", false);
        for (int i = 0; i < 30; i++)
            boss.manageCollisionsBoss(null);
        check(boss.getMinions().size() == 6, "At most 6 mobs at once");
        // A killed mob frees a spot for a new one.
        EnemyShip first = boss.getMinions().get(0);
        while (!first.takeDamage(1)) { }
        first.destroy();
        boss.manageCollisionsBoss(null);
        int alive = 0;
        for (EnemyShip mob : boss.getMinions())
            if (!mob.isDestroyed()) alive++;
        check(alive == 6, "A new mob replaces a killed one, still 6");
    }

    private static void dreadnoughtNerf() throws Exception {
        RingDreadnought boss = new RingDreadnought(WIDTH / 2 - 24, 100);
        boss.makeEndless(1);
        check(boss.getMaxHp() == 12 && boss.getHp() == 12, "Endless Ring Dreadnought 12 HP");
        check((Integer) get(boss, "fanPhase2Millis") == 1600, "Phase 2 fans every 1.6 s");
        check((Integer) get(boss, "shotgunMillis") == 6000, "Swoop every 6 s");
        check((Integer) get(boss, "phase2Hp") == 6, "Phase 2 at half health");
    }

    private static void commanderNerf() throws Exception {
        AICommander boss = new AICommander(0, AICommander.SPAWN_Y);
        boss.makeEndless(1);
        check(boss.getMaxHp() == 18 && boss.getHp() == 18, "Endless AI Commander 18 HP");
        check((Boolean) get(boss, "endless"), "Barrages keep a 15 s gap");
        check(AICommander.ENDLESS_BARRAGE_GAP_MILLIS == 15000, "Gap is 15 s");
        AICommander late = new AICommander(0, AICommander.SPAWN_Y);
        late.makeEndless(99);
        check(late.getMaxHp() == 30, "Late cycles stop at story health");
    }

    /** Player row on the 520 px screen (ship top) and ship width. */
    private static final int PLAYER_TOP = 490;
    private static final int SHIP_WIDTH = 26;

    private static Object call(Object target, String name, Object... args) throws Exception {
        for (Method m : target.getClass().getDeclaredMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(target, args);
            }
        throw new NoSuchMethodException(name);
    }

    /** Smallest empty space between two bullets when they reach the player row. */
    private static int smallestGap(Set<Bullet> volley) {
        List<Integer> xs = new ArrayList<Integer>();
        for (Bullet b : volley) {
            int x = b.getPositionX(), y = b.getPositionY();
            while (y + b.getHeight() < PLAYER_TOP) {
                y += b.getSpeed();
                x += b.getSpeedX();
            }
            xs.add(x);
        }
        Collections.sort(xs);
        int smallest = Integer.MAX_VALUE;
        for (int i = 1; i < xs.size(); i++)
            smallest = Math.min(smallest, xs.get(i) - xs.get(i - 1) - Bullet.DEFAULT_WIDTH);
        return smallest;
    }

    /** The smallest gap of one volley type over every boss position. */
    private static int worstGap(boolean endless, String volley) throws Exception {
        int worst = Integer.MAX_VALUE;
        for (int x = 0; x <= WIDTH - 48; x += 8)
            for (int y = 88; y <= 112; y += 4) {
                RingDreadnought boss = new RingDreadnought(x, y);
                if (endless)
                    boss.makeEndless(1);
                Set<Bullet> bullets = new HashSet<Bullet>();
                call(boss, volley, bullets);
                worst = Math.min(worst, smallestGap(bullets));
            }
        return worst;
    }

    /** Endless fans, bursts and shotguns have fewer bullets and wider gaps. */
    private static void dreadnoughtVolleysLeaveWiderGaps() throws Exception {
        RingDreadnought boss = new RingDreadnought(200, 100);
        boss.makeEndless(1);
        Set<Bullet> bullets = new HashSet<Bullet>();
        call(boss, "fireFans", bullets);
        check(bullets.size() == 4, "Endless fans: 2 bullets per wing");
        bullets.clear();
        call(boss, "fireBurst", bullets);
        check(bullets.size() == 3, "Endless burst: 3 bullets");
        bullets.clear();
        call(boss, "fireShotgun", bullets);
        check(bullets.size() == 3, "Endless shotgun: 3 pellets");

        int storyFan = worstGap(false, "fireFans");
        int endlessFan = worstGap(true, "fireFans");
        int storyBurst = worstGap(false, "fireBurst");
        int endlessBurst = worstGap(true, "fireBurst");
        System.out.println("Ring gaps at the player row: fans " + storyFan
                + " -> " + endlessFan + " px, bursts " + storyBurst + " -> "
                + endlessBurst + " px (ship " + SHIP_WIDTH + " px)");
        check(endlessFan >= 2 * storyFan, "Endless fan gaps at least twice as wide");
        check(endlessBurst >= 2 * storyBurst, "Endless burst gaps at least twice as wide");
        check(endlessFan >= 2 * SHIP_WIDTH && endlessBurst >= 2 * SHIP_WIDTH,
                "Endless gaps fit 2 ship widths");
    }

    /** Endless turret volleys of 2 at speed 3, eye streams of 2 at speed 4. */
    private static void commanderFiresFewerSlowerBullets() throws Exception {
        final long frozenNow = now();
        field(AICommander.class, "timeSource")
                .set(null, (java.util.function.LongSupplier) () -> frozenNow);
        AICommander boss = new AICommander(224 - AICommander.WIDTH / 2, AICommander.SPAWN_Y);
        boss.makeEndless(1);
        boss.moveBoss(WIDTH, 496, null);
        boss.startFight();
        advance(boss, frozenNow, AICommander.INTRO_MILLIS + AICommander.TURRET_FIRST_MILLIS + 2);
        boss.setTarget(440, 474);
        Set<Bullet> bullets = new HashSet<Bullet>();
        check(boss.shoot(bullets, null) && bullets.size() == 2, "Endless turret volley: 2 bullets");
        for (Bullet b : bullets)
            check(b.getSpeed() == 3, "Endless turret bullets fall at 3");
        bullets.clear();
        advance(boss, frozenNow, AICommander.TURRET_MILLIS + 1);
        check(!boss.shoot(bullets, null) && bullets.isEmpty(),
                "No volley yet at the story interval (1.1 s)");
        advance(boss, frozenNow, AICommander.ENDLESS_TURRET_MILLIS - AICommander.TURRET_MILLIS);
        check(boss.shoot(bullets, null) && bullets.size() == 2,
                "Next volley 1.8 s later");

        AICommander eye = new AICommander(224 - AICommander.WIDTH / 2, AICommander.SPAWN_Y);
        eye.makeEndless(1);
        eye.moveBoss(WIDTH, 496, null);
        eye.startFight();
        advance(eye, frozenNow, AICommander.INTRO_MILLIS + 1);
        while (eye.getHp() > eye.getMaxHp() / 2)
            eye.manageCollisionsBoss(null);
        eye.setTarget(60, 474);
        bullets.clear();
        int shots = 0;
        int stretches = 0;
        boolean wasShown = false;
        for (long t = 0; t < 12000; t += 16) {
            advance(eye, frozenNow, 16);
            eye.moveBoss(WIDTH, 496, null);
            int before = bullets.size();
            eye.shoot(bullets, null);
            shots += bullets.size() - before;
            boolean shown = eye.isVisible();
            if (shown && !wasShown) stretches++;
            wasShown = shown;
        }
        check(shots > 0 && shots <= 2 * stretches,
                "Endless eye stream: at most 2 bullets per shown stretch ("
                + shots + " in " + stretches + ")");
        for (Bullet b : bullets)
            check(b.getSpeed() == 4, "Endless stream bullets fall at 4");
    }

    /** A phase 2 endless AI Commander, right as her first barrage starts. */
    private static AICommander barrageStarting(long frozenNow) throws Exception {
        AICommander boss = new AICommander(224 - AICommander.WIDTH / 2, AICommander.SPAWN_Y);
        boss.makeEndless(1);
        boss.moveBoss(WIDTH, 496, null);
        boss.startFight();
        advance(boss, frozenNow, AICommander.INTRO_MILLIS + 1);
        while (boss.getHp() > boss.getMaxHp() / 2)
            boss.manageCollisionsBoss(null);
        check(String.valueOf(get(boss, "action")).equals("BARRAGE"),
                "Phase 2 starts with a barrage");
        return boss;
    }

    /** Endless phase 1 shockwave: twice the gap, slower glow and fall. */
    private static void commanderShockwaveIsEasier() throws Exception {
        AICommander story = new AICommander(0, AICommander.SPAWN_Y);
        AICommander boss = new AICommander(0, AICommander.SPAWN_Y);
        boss.makeEndless(1);
        check(story.haloGapWidth() == 56 && boss.haloGapWidth() == 112,
                "Endless shockwave gap 112 px (story 56)");
        check((Integer) call(story, "haloFall") == 1400
                && (Integer) call(boss, "haloFall") == 2400,
                "Endless shockwave falls in 2.4 s (story 1.4 s)");
        check((Integer) call(boss, "haloTell") == 900,
                "Endless shockwave glows 0.9 s before it drops");
    }

    /** Endless barrage: 4 slower missiles; only a ship under one is hit. */
    private static void commanderBarrageCanBeDodged() throws Exception {
        final long frozenNow = now();
        field(AICommander.class, "timeSource")
                .set(null, (java.util.function.LongSupplier) () -> frozenNow);
        int shipY = 496 - 30;
        Method target = AICommander.class.getDeclaredMethod("missileTargetX", int.class);
        target.setAccessible(true);

        // Under a missile: hit, but only when it lands 2.4 s after launch.
        AICommander boss = barrageStarting(frozenNow);
        int spot = (Integer) target.invoke(boss, 2);
        advance(boss, frozenNow, AICommander.BARRAGE_FIRE + 1);
        advance(boss, frozenNow, AICommander.BARRAGE_IMPACT - AICommander.BARRAGE_FIRE);
        check(boss.takePlayerHits(new Ship(spot - 13, shipY)) == 0,
                "No hit at the story impact time: missiles fall slower");
        advance(boss, frozenNow, AICommander.ENDLESS_EXTRA_FALL_MILLIS);
        check(boss.takePlayerHits(new Ship(spot - 13, shipY)) == 1,
                "A ship under a missile is hit when it lands");

        // Between two missiles: safe.
        AICommander lane = barrageStarting(frozenNow);
        int left = (Integer) target.invoke(lane, 2);
        int right = (Integer) target.invoke(lane, 3);
        int laneWidth = right - left - 2 * AICommander.ENDLESS_BLAST_HALF_WIDTH;
        System.out.println("Barrage escape lanes: " + laneWidth + " px (ship 26 px)");
        check(laneWidth >= 4 * 26, "Escape lanes fit 4 ship widths");
        advance(lane, frozenNow, AICommander.BARRAGE_FIRE + 1);
        advance(lane, frozenNow, AICommander.BARRAGE_IMPACT
                + AICommander.ENDLESS_EXTRA_FALL_MILLIS - AICommander.BARRAGE_FIRE);
        check(lane.takePlayerHits(new Ship((left + right) / 2 - 13, shipY)) == 0,
                "A ship between two missiles is safe");

        // A fighter shot down before launch fires no missile.
        AICommander open = barrageStarting(frozenNow);
        int first = (Integer) target.invoke(open, 0);
        List<?> escorts = (List<?>) get(open, "escorts");
        ((EnemyShip) get(escorts.get(0), "ship")).destroy();
        advance(open, frozenNow, AICommander.BARRAGE_FIRE + 1);
        advance(open, frozenNow, AICommander.BARRAGE_IMPACT
                + AICommander.ENDLESS_EXTRA_FALL_MILLIS - AICommander.BARRAGE_FIRE);
        check(open.takePlayerHits(new Ship(first - 13, shipY)) == 0,
                "No missile from a fighter shot down");
    }

    /** Moves an AI Commander's clock forward, like AICommanderTest. */
    private static void advance(AICommander boss, long frozenNow, long millis) throws Exception {
        Field paused = field(AICommander.class, "pausedTotal");
        paused.setLong(boss, paused.getLong(boss) - millis);
        field(AICommander.class, "lastRealUpdate").setLong(boss, frozenNow);
        boss.update();
    }

    private static GameScreen screen(int level) {
        GameScreen screen = new GameScreen(new GameState(level, 0, 3, 0, 0, 0),
                EndlessMode.getSettings(level), false, WIDTH, HEIGHT, 60);
        screen.initialize();
        return screen;
    }

    private static void endlessScreensSpawnBosses() throws Exception {
        EndlessMode.setEnabled(true);
        EndlessBosses.newRun(new Random(5));
        for (int wave = 10; wave <= 80; wave += 10) {
            GameScreen screen = screen(wave);
            Boss boss = (Boss) get(screen, "midBoss");
            check(boss != null && get(screen, "enemyShipFormation") == null,
                    "Wave " + wave + " is a boss with no formation");
            Kind kind = EndlessBosses.bossFor(wave);
            Class<?> expected = kind == Kind.AI_WARSHIP ? AIWarship.class
                    : kind == Kind.TEMPEST_QUEEN ? TempestQueen.class
                    : kind == Kind.RING_DREADNOUGHT ? RingDreadnought.class
                    : AICommander.class;
            check(expected.isInstance(boss), "Wave " + wave + " spawns " + kind);
            int extra = wave > 40 ? 2 : 0;
            int nerfed = kind == Kind.AI_WARSHIP || kind == Kind.TEMPEST_QUEEN ? 9
                    : kind == Kind.RING_DREADNOUGHT ? 12 : 18;
            check(boss.getMaxHp() == nerfed + extra,
                    "Wave " + wave + " " + kind + " has endless health");
        }
        GameScreen wave11 = screen(11);
        check(get(wave11, "midBoss") == null
                && get(wave11, "enemyShipFormation") != null,
                "Wave 11 is a normal formation");
        EndlessMode.setEnabled(false);
        GameScreen story10 = new GameScreen(new GameState(10, 0, 3, 0, 0, 0),
                engine.StoryMode.getSettings(10), false, WIDTH, HEIGHT, 60);
        story10.initialize();
        Boss storyBoss = (Boss) get(story10, "midBoss");
        check(storyBoss instanceof AIWarship && storyBoss.getMaxHp() == 15,
                "Story level 10 keeps the full AI Warship");
    }

    /** Free roam on a boss wave: no crash; touching the boss costs a life. */
    private static void rammingABossCostsALife() throws Exception {
        EndlessMode.setEnabled(true);
        EndlessBosses.newRun(new Random(1));
        int wave = 10;
        while (EndlessBosses.bossFor(wave) != Kind.AI_WARSHIP)
            wave += 10;
        GameScreen screen = screen(wave);
        AIWarship boss = (AIWarship) get(screen, "midBoss");
        Method crashes = GameScreen.class.getDeclaredMethod("manageFreeRoamCrashes");
        crashes.setAccessible(true);
        Ship ship = (Ship) get(screen, "ship");

        crashes.invoke(screen);
        check((Integer) get(screen, "lives") == 3,
                "No formation on a boss wave: no crash, no life lost");

        boss.startFight();
        set(boss, "introEndsAt", now() - 1);
        boss.moveBoss(WIDTH, HEIGHT, null);
        ship.setPositionX(boss.getPositionX());
        ship.setPositionY(boss.getPositionY());
        crashes.invoke(screen);
        check((Integer) get(screen, "lives") == 2, "Flying into the boss costs a life");
        check(boss.getHp() == boss.getMaxHp(), "The boss is not hurt by ramming");
        check(ship.getPositionY() > boss.getPositionY() + 100,
                "Ship goes back to its starting row");

        // A drone counts too, once the boss has called them.
        while (boss.getHp() > 4)
            boss.manageCollisionsBoss(null);
        for (int i = 0; i < 400; i++)
            boss.moveBoss(WIDTH, HEIGHT, null);
        List<EnemyShip> drones = boss.getMinions();
        EnemyShip drone = drones.get(0);
        // The ship's 1 s respawn after the first crash is over.
        set(get(ship, "destructionCooldown"), "time", now() - 60_000);
        ship.setPositionX(drone.getPositionX());
        ship.setPositionY(drone.getPositionY());
        crashes.invoke(screen);
        check((Integer) get(screen, "lives") == 1, "Flying into a drone costs a life");
        check(!drone.isDestroyed(), "The drone is not hurt by ramming");
        EndlessMode.setEnabled(false);
    }
}
