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
        hudShowsWaveAndBoss();
        deckShowsEveryBossBeforeRepeating();
        healthGrowsEachCycleUpToStory();
        storyBossesAreUnchanged();
        warshipNerf();
        queenNerf();
        dreadnoughtNerf();
        dreadnoughtVolleysLeaveWiderGaps();
        endlessScreensSpawnBosses();
        rammingABossCostsALife();
        EndlessMode.setEnabled(false);
        System.out.println("PASS: " + checks + " checks");
    }

    /** Endless HUD (GOG-139): "WAVE 12", or "WAVE 20 · BOSS", fitting the top bar. */
    private static void hudShowsWaveAndBoss() throws Exception {
        check(EndlessBosses.hudValue(1).equals("1"), "Wave 1 shows 1");
        check(EndlessBosses.hudValue(12).equals("12"), "Wave 12 shows 12");
        check(EndlessBosses.hudValue(20).equals("20 \u00b7 BOSS"), "Wave 20 shows the boss");
        check(EndlessBosses.hudValue(10).endsWith("BOSS")
                && !EndlessBosses.hudValue(19).contains("BOSS"),
                "Only boss waves say BOSS");
        // The text sits top-centre between the lives panel (x 5 to 145)
        // and the score: it must stay clear of the panel on a 448 px screen.
        java.awt.Font font = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT,
                new java.io.File("res/silkscreen/Silkscreen-Regular.ttf")).deriveFont(14f);
        java.awt.FontMetrics metrics = new java.awt.image.BufferedImage(1, 1,
                java.awt.image.BufferedImage.TYPE_INT_ARGB).createGraphics().getFontMetrics(font);
        for (int wave = 1; wave < 200; wave++) {
            int width = metrics.stringWidth("WAVE") + 6
                    + metrics.stringWidth(EndlessBosses.hudValue(wave));
            check((WIDTH - width) / 2 > 145,
                    "Wave " + wave + " HUD text (" + width + " px) clears the lives panel");
        }
    }

    private static void bossWavesAndCycles() {
        for (int wave = 1; wave <= 200; wave++)
            check(EndlessBosses.isBossWave(wave) == (wave % 10 == 0),
                    "Wave " + wave + " boss wave only every 10");
        check(EndlessBosses.cycle(10) == 1 && EndlessBosses.cycle(30) == 1,
                "Waves 10-30 are cycle 1");
        check(EndlessBosses.cycle(40) == 2 && EndlessBosses.cycle(60) == 2,
                "Waves 40-60 are cycle 2");
        check(EndlessBosses.cycle(70) == 3, "Wave 70 starts cycle 3");
    }

    /** Every 3 boss waves use all 3 bosses; never the same boss twice in a row. */
    private static void deckShowsEveryBossBeforeRepeating() {
        Set<Kind> firstBosses = EnumSet.noneOf(Kind.class);
        for (long seed = 0; seed < 300; seed++) {
            EndlessBosses.newRun(new Random(seed));
            Kind previous = null;
            for (int deck = 0; deck < 10; deck++) {
                Set<Kind> seen = EnumSet.noneOf(Kind.class);
                for (int i = 1; i <= 3; i++) {
                    int wave = (deck * 3 + i) * 10;
                    Kind boss = EndlessBosses.bossFor(wave);
                    check(boss == EndlessBosses.bossFor(wave),
                            "Same wave gives the same boss");
                    check(boss != previous, "No boss twice in a row (wave "
                            + wave + ", seed " + seed + ")");
                    seen.add(boss);
                    previous = boss;
                }
                check(seen.size() == 3, "Deck " + (deck + 1)
                        + " has all 3 bosses (seed " + seed + ")");
            }
            firstBosses.add(EndlessBosses.bossFor(10));
        }
        check(firstBosses.size() == 3, "Any of the 3 bosses can be the first boss");
        check(Kind.values().length == 3, "Only the Act 1-3 bosses are in the deck");

        // Tester switch forces one boss; a wrong name is ignored, and the
        // AI Commander (story only) can't be forced into endless either.
        System.setProperty(EndlessBosses.FORCE_BOSS_SWITCH, "ring_dreadnought");
        check(EndlessBosses.bossFor(10) == Kind.RING_DREADNOUGHT
                && EndlessBosses.bossFor(20) == Kind.RING_DREADNOUGHT,
                "Switch forces the Ring Dreadnought");
        for (String name : new String[] {"nobody", "AI_COMMANDER"}) {
            System.setProperty(EndlessBosses.FORCE_BOSS_SWITCH, name);
            EndlessBosses.newRun(new Random(3));
            Set<Kind> deck = EnumSet.noneOf(Kind.class);
            for (int wave = 10; wave <= 30; wave += 10)
                deck.add(EndlessBosses.bossFor(wave));
            check(deck.size() == 3, name + ": normal deck");
        }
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

    private static GameScreen screen(int level) {
        GameScreen screen = new GameScreen(new GameState(level, 0, 3, 0, 0, 0),
                EndlessMode.getSettings(level), false, WIDTH, HEIGHT, 60);
        screen.initialize();
        return screen;
    }

    private static void endlessScreensSpawnBosses() throws Exception {
        EndlessMode.setEnabled(true);
        EndlessBosses.newRun(new Random(5));
        for (int wave = 10; wave <= 60; wave += 10) {
            GameScreen screen = screen(wave);
            Boss boss = (Boss) get(screen, "midBoss");
            check(boss != null && get(screen, "enemyShipFormation") == null,
                    "Wave " + wave + " is a boss with no formation");
            Kind kind = EndlessBosses.bossFor(wave);
            Class<?> expected = kind == Kind.AI_WARSHIP ? AIWarship.class
                    : kind == Kind.TEMPEST_QUEEN ? TempestQueen.class
                    : RingDreadnought.class;
            check(!(boss instanceof AICommander),
                    "Wave " + wave + " is never the AI Commander");
            check(expected.isInstance(boss), "Wave " + wave + " spawns " + kind);
            int extra = wave > 30 ? 2 : 0;
            int nerfed = kind == Kind.RING_DREADNOUGHT ? 12 : 9;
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
