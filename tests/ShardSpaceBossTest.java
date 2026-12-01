import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import engine.Core;
import engine.DrawManager;
import engine.GameState;
import engine.ShardSpace;
import engine.ShardSpace.Mode;
import engine.ShardSpaceBosses;
import engine.StoryMode;
import entity.AIWarship;
import entity.Bullet;
import entity.EnemyShip;
import entity.Entity;
import entity.ShardSpaceBoss;
import entity.ShardSpaceBoss.Unique;
import entity.Ship;
import screen.GameScreen;

/**
 * GOG-107: the Shard Space boss, the Shard Guardian. The ticket's tier table
 * (HP, volleys, faster movement, phase 2, Mythic drones), one unique attack
 * per tier (Shard Rain, Ricochet Shard, Prism Clones, Crystal Cage, Shatter
 * Warp), pause and freeze, pixel hitbox, drawing, and the Shard Space boss
 * stage in GameScreen. Standalone checks like the other tests; run with an
 * isolated build directory and res on the classpath.
 */
public final class ShardSpaceBossTest {
    private static int checks;
    /** Her clock reads this; tests move it themselves. */
    private static final long[] REAL = {System.currentTimeMillis()};

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Field findField(Class<?> type, String name) throws Exception {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object get(Object target, String name) throws Exception {
        return findField(target.getClass(), name).get(target);
    }

    private static void set(Object target, String name, long value) throws Exception {
        findField(target.getClass(), name).setLong(target, value);
    }

    private static Object call(ShardSpaceBoss boss, String name, Object... args) throws Exception {
        for (Method m : ShardSpaceBoss.class.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(boss, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    /** Moves her clock forward without real time passing, then updates her. */
    private static void advance(ShardSpaceBoss boss, long millis) throws Exception {
        set(boss, "pausedTotal", (Long) get(boss, "pausedTotal") - millis);
        set(boss, "lastRealUpdate", REAL[0]);
        boss.update();
    }

    private static long uniqueTime(ShardSpaceBoss boss) throws Exception {
        return (Long) call(boss, "uniqueTime");
    }

    /** Moves her clock to time t of the unique attack running. */
    private static void advanceTo(ShardSpaceBoss boss, long t) throws Exception {
        long d = t - uniqueTime(boss);
        if (d > 0) advance(boss, d);
    }

    private static ShardSpaceBoss started(Mode mode) throws Exception {
        ShardSpaceBoss boss = new ShardSpaceBoss(mode, 224 - ShardSpaceBoss.WIDTH / 2, 100);
        boss.moveBoss(448, 520, null);
        boss.setTarget(224, 482);
        boss.startFight();
        advance(boss, ShardSpaceBoss.INTRO_MILLIS + 1);
        return boss;
    }

    /** Runs her clock until her unique attack starts. */
    private static ShardSpaceBoss inUnique(Mode mode) throws Exception {
        ShardSpaceBoss boss = started(mode);
        advance(boss, ShardSpaceBoss.FIRST_UNIQUE_MILLIS);
        check(boss.getRunning() == boss.getUnique(), mode + " unique attack starts on time");
        return boss;
    }

    @SuppressWarnings("unchecked")
    private static List<Rectangle> rects(ShardSpaceBoss boss, String name, long t) throws Exception {
        return (List<Rectangle>) call(boss, name, t);
    }

    private static Entity shipAt(int centerX, int y) {
        return new Ship(centerX - 13, y);
    }

    private static Bullet playerBullet(int centerX, int y) {
        return new Bullet(centerX - Bullet.DEFAULT_WIDTH / 2, y, -6);
    }

    private static Set<Bullet> volleyNow(ShardSpaceBoss boss) throws Exception {
        set(boss, "nextVolleyAt", 0);
        Set<Bullet> bullets = new HashSet<Bullet>();
        boss.shoot(bullets, null);
        return bullets;
    }

    private static BufferedImage render(ShardSpaceBoss boss) throws Exception {
        BufferedImage img = new BufferedImage(448, 520, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Field bb = findField(DrawManager.class, "backBufferGraphics");
        Object old = bb.get(null);
        bb.set(null, g);
        try {
            if (boss.isVisible()) boss.drawBody(Core.getDrawManager());
            boss.drawWarnings(Core.getDrawManager());
            boss.drawOverlay(Core.getDrawManager());
        } finally {
            bb.set(null, old);
            g.dispose();
        }
        return img;
    }

    private static int lit(BufferedImage img, Rectangle area) {
        int n = 0;
        Rectangle r = area.intersection(new Rectangle(0, 0, img.getWidth(), img.getHeight()));
        for (int y = r.y; y < r.y + r.height; y++)
            for (int x = r.x; x < r.x + r.width; x++)
                if ((img.getRGB(x, y) & 0xFFFFFF) != 0) n++;
        return n;
    }

    private static void runGameLogic(Method update, GameScreen screen) throws Exception {
        try {
            update.invoke(screen);
        } catch (java.lang.reflect.InvocationTargetException e) {
            boolean fromDraw = false;
            for (StackTraceElement frame : e.getCause().getStackTrace())
                fromDraw |= frame.getMethodName().equals("draw")
                        && frame.getClassName().equals("screen.GameScreen");
            if (!fromDraw) throw e;
        }
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        findField(ShardSpaceBoss.class, "timeSource").set(null,
                (java.util.function.LongSupplier) () -> REAL[0]);
        int[] hp = {12, 16, 20, 25, 30};
        int[] volley = {1, 2, 3, 4, 6};

        // Ticket table: HP, volleys, phase 2, unique attack, colour per tier.
        for (Mode mode : Mode.values()) {
            int i = mode.ordinal();
            Object made = ShardSpaceBosses.create(mode, 448);
            check(made instanceof ShardSpaceBoss, mode + " hook returns the Shard Guardian");
            ShardSpaceBoss boss = (ShardSpaceBoss) made;
            check(boss.getMode() == mode && boss.getPositionX() == 224 - 40
                    && boss.getPositionY() == 100, mode + " spawns centred");
            check(boss.getWidth() == 80 && boss.getHeight() == 48, mode + " is 80 x 48");
            check(boss.getMaxHp() == hp[i] && boss.getHp() == hp[i], mode + " HP " + hp[i]);
            check(boss.volleySize() == volley[i], mode + " volley size");
            check(boss.hasPhase2() == (i >= 3), mode + " phase 2 only Legendary and Mythic");
            check(boss.getUnique() == Unique.values()[i], mode + " own unique attack");
            check(boss.getColor().equals(mode.getRarity().getColor()), mode + " rarity colour");
            if (i > 0)
                check(hp[i] > hp[i - 1], mode + " stronger than the tier below");
        }

        // Intro: hidden, harmless, two-line warning with the tier.
        ShardSpaceBoss intro = new ShardSpaceBoss(Mode.RARE, 184, 100);
        Set<Bullet> none = new HashSet<Bullet>();
        check(!intro.isVisible() && intro.getWarningText() == null && !intro.shoot(none, null),
                "Hidden and silent before the countdown ends");
        intro.startFight();
        check(intro.getWarningText().equals(ShardSpaceBoss.WARNING_TEXT + "\nRARE TIER"),
                "Warning names the tier");
        check(!intro.isHitBy(playerBullet(224, 124)) && intro.manageCollisionsBoss(null) == 0
                && intro.getHp() == 16, "Can't be hit during the warning");
        advance(intro, ShardSpaceBoss.INTRO_MILLIS + 1);
        check(intro.isVisible() && intro.getWarningText() == null, "Appears after the warning");

        // Volleys: spread size, aimed shot, rarity colour, all downwards.
        for (Mode mode : Mode.values()) {
            ShardSpaceBoss boss = started(mode);
            boss.setTarget(420, 482);
            Set<Bullet> shots = volleyNow(boss);
            check(shots.size() == volley[mode.ordinal()], mode + " fires its volley");
            boolean ok = true;
            for (Bullet b : shots)
                ok &= b.getSpeed() > 0 && b.getColor().equals(mode.getRarity().getColor());
            check(ok, mode + " bullets go down in the rarity colour");
            if (mode == Mode.COMMON)
                check(shots.iterator().next().getSpeedX() > 0
                        && shots.iterator().next().getSpeed() == 3, "Common: one slow aimed bullet");
            Set<Integer> sideways = new TreeSet<Integer>();
            for (Bullet b : shots) sideways.add(b.getSpeedX());
            if (mode == Mode.RARE) check(sideways.contains(-1) && sideways.contains(1), "Rare: 2-bullet spread");
            if (mode == Mode.MYTHIC) check(sideways.contains(-2) && sideways.contains(2), "Mythic: 5-bullet spread");
            check(volleyNow(boss).size() == volley[mode.ordinal()] && !boss.shoot(new HashSet<Bullet>(), null),
                    mode + " waits between volleys");
            int x = boss.getPositionX();
            boss.moveBoss(448, 520, null);
            int step = Math.abs(boss.getPositionX() - x);
            check(step == (mode.ordinal() >= 2 ? 2 : 1), mode + " move speed (Epic and up faster)");
        }

        // Common, Shard Rain: glints first, then crystals drop straight down.
        ShardSpaceBoss rain = inUnique(Mode.COMMON);
        List<Integer> glints = rain.getRainXs();
        check(glints.size() == ShardSpaceBoss.RAIN_DROPS, "Rain: 5 glints");
        boolean spaced = true;
        for (int a = 0; a < glints.size(); a++)
            for (int b = a + 1; b < glints.size(); b++)
                spaced &= Math.abs(glints.get(a) - glints.get(b)) >= ShardSpaceBoss.RAIN_SPACING;
        check(spaced, "Rain: glints spaced out");
        set(rain, "nextVolleyAt", Long.MAX_VALUE);
        Set<Bullet> drops = new HashSet<Bullet>();
        rain.shoot(drops, null);
        check(drops.isEmpty(), "Rain: nothing falls during the tell");
        check(lit(render(rain), new Rectangle(0, ShardSpaceBoss.RAIN_Y - 8, 448, 16)) > 0, "Rain: glints draw");
        advanceTo(rain, ShardSpaceBoss.RAIN_TELL);
        rain.shoot(drops, null);
        Set<Integer> dropXs = new TreeSet<Integer>();
        boolean straight = true;
        for (Bullet b : drops) {
            dropXs.add(b.getPositionX() + Bullet.DEFAULT_WIDTH / 2);
            straight &= b.getSpeedX() == 0 && b.getSpeed() == ShardSpaceBoss.RAIN_SPEED
                    && b.getPositionY() == ShardSpaceBoss.RAIN_Y;
        }
        check(drops.size() == 5 && straight && dropXs.equals(new TreeSet<Integer>(glints)),
                "Rain: one crystal straight down from each glint");
        drops.clear();
        rain.shoot(drops, null);
        check(drops.isEmpty(), "Rain: drops once");
        advanceTo(rain, (Long) call(rain, "uniqueLength", Unique.SHARD_RAIN));
        check(rain.getRunning() == null, "Rain ends");
        advance(rain, ShardSpaceBoss.UNIQUE_EVERY_MILLIS - 20);
        check(rain.getRunning() == null, "Rain: waits before the next one");
        advance(rain, 40);
        check(rain.getRunning() == Unique.SHARD_RAIN, "Rain comes back (only her own attack)");

        // Rare, Ricochet Shard: zig-zags down, bounces off the walls, hits once.
        ShardSpaceBoss ric = inUnique(Mode.RARE);
        long length = (Long) call(ric, "uniqueLength", Unique.RICOCHET_SHARD);
        Rectangle first = (Rectangle) call(ric, "ricochetBounds", 0L);
        check(first != null && Math.abs(first.getCenterX() - 224) <= 1 && first.y == 148,
                "Ricochet: starts under her");
        boolean inside = true, down = true;
        int bounces = 0, lastDir = 0, lastX = first.x, lastY = first.y;
        Rectangle atRow = null;
        long rowTime = -1;
        for (long t = 16; t < length; t += 16) {
            Rectangle r = (Rectangle) call(ric, "ricochetBounds", t);
            if (r == null) break;
            inside &= r.x >= 0 && r.x + r.width <= 448;
            down &= r.y >= lastY;
            int dir = Integer.signum(r.x - lastX);
            if (dir != 0 && lastDir != 0 && dir != lastDir) bounces++;
            if (dir != 0) lastDir = dir;
            lastX = r.x;
            lastY = r.y;
            if (atRow == null && r.y + r.height >= 476) {
                atRow = r;
                rowTime = t;
            }
        }
        check(inside && down && bounces >= 1, "Ricochet: falls and bounces off the side walls");
        check(atRow != null, "Ricochet: reaches the player's row");
        Entity inPath = shipAt((int) atRow.getCenterX(), 474);
        Entity aside = shipAt(atRow.getCenterX() < 224 ? 420 : 28, 474);
        advanceTo(ric, rowTime);
        check(ric.takePlayerHits(aside) == 0, "Ricochet: misses a ship out of its path");
        check(ric.takePlayerHits(inPath) == 1 && ric.takePlayerHits(inPath) == 0, "Ricochet: hits once");
        check(lit(render(ric), new Rectangle(atRow.x - 16, atRow.y - 16, 46, 46)) > 0, "Ricochet draws");
        advanceTo(ric, length);
        check(ric.getRunning() == null && call(ric, "ricochetBounds", length) == null, "Ricochet ends after landing");

        // Epic, Prism Clones: 3 copies, the decoys fire and shatter in one hit.
        ShardSpaceBoss clones = inUnique(Mode.EPIC);
        check(clones.getMinions().size() == 2, "Clones: 2 decoys");
        advanceTo(clones, ShardSpaceBoss.CLONES_SPLIT_MILLIS);
        Set<Integer> xs = new TreeSet<Integer>();
        xs.add(clones.getPositionX());
        for (EnemyShip d : clones.getMinions()) {
            xs.add(d.getPositionX());
            check(d.getPositionY() == clones.getPositionY() && d.getWidth() == 80 && d.getHeight() == 48,
                    "Clones: decoys look like her");
        }
        List<Integer> slots = new ArrayList<Integer>(xs);
        check(slots.size() == 3 && slots.get(1) - slots.get(0) == ShardSpaceBoss.CLONES_SPACING
                && slots.get(2) - slots.get(1) == ShardSpaceBoss.CLONES_SPACING, "Clones: 3 slots apart");
        check(slots.get(0) >= 0 && slots.get(2) + 80 <= 448, "Clones: on screen");
        int clonesX = clones.getPositionX();
        clones.moveBoss(448, 520, null);
        check(clones.getPositionX() == clonesX, "Clones: she holds still");
        check(volleyNow(clones).size() == 9, "Clones: every copy fires");
        EnemyShip decoy = clones.getMinions().get(0);
        check(decoy.takeDamage(1), "Clones: a decoy shatters in one hit");
        decoy.destroy();
        check(clones.getHp() == 20, "Clones: shooting a decoy doesn't hurt her");
        advance(clones, 16);
        advance(clones, 500);
        check(clones.getMinions().size() == 1, "Clones: shot decoy goes after shattering");
        check(clones.isHitBy(playerBullet(clones.getPositionX() + 40, clones.getPositionY() + 20))
                && clones.manageCollisionsBoss(null) > 0 && clones.getHp() == 19, "Clones: the real one takes damage");
        advanceTo(clones, 2 * ShardSpaceBoss.CLONES_GLINT_EVERY + 10);
        check((Boolean) call(clones, "isGlinting"), "Clones: her core glints");
        advanceTo(clones, 2 * ShardSpaceBoss.CLONES_GLINT_EVERY + 400);
        check(!(Boolean) call(clones, "isGlinting"), "Clones: glint is short");
        check(lit(render(clones), new Rectangle(0, 100, 448, 48)) > 1000, "Clones draw");
        advanceTo(clones, ShardSpaceBoss.CLONES_MILLIS);
        check(clones.getRunning() == null && clones.getMinions().isEmpty(), "Clones: decoys vanish at the end");

        // Legendary, Crystal Cage: walls from both sides, safe gap in the middle.
        ShardSpaceBoss cage = inUnique(Mode.LEGENDARY);
        Entity middle = shipAt(224, 474);
        Entity side = shipAt(40, 474);
        advanceTo(cage, 300);
        check(cage.takePlayerHits(shipAt(150, 474)) == 0, "Cage: the walls take time to close");
        advanceTo(cage, ShardSpaceBoss.CAGE_IN);
        List<Rectangle> walls = rects(cage, "cageWalls", (long) ShardSpaceBoss.CAGE_IN);
        check(walls.size() == 2 && walls.get(1).x - (walls.get(0).x + walls.get(0).width) == ShardSpaceBoss.CAGE_GAP
                && walls.get(0).x == 0 && walls.get(1).x + walls.get(1).width == 448, "Cage: 100 px gap in the middle");
        check(walls.get(0).y == ShardSpaceBoss.CAGE_TOP && walls.get(0).y + walls.get(0).height == cage.groundY(),
                "Cage: walls reach the ground");
        check(cage.takePlayerHits(middle) == 0, "Cage: the gap is safe");
        check(cage.takePlayerHits(side) == 1 && cage.takePlayerHits(side) == 0, "Cage: hits once");
        check(lit(render(cage), new Rectangle(0, 300, 100, 100)) > 0, "Cage draws");
        advanceTo(cage, ShardSpaceBoss.CAGE_IN + ShardSpaceBoss.CAGE_HOLD);
        check(rects(cage, "cageWalls", uniqueTime(cage)).isEmpty(), "Cage: harmless once it shatters");
        advanceTo(cage, ShardSpaceBoss.CAGE_IN + ShardSpaceBoss.CAGE_HOLD + ShardSpaceBoss.CAGE_SHATTER);
        check(cage.getRunning() == null, "Cage ends");

        // Mythic, Shatter Warp: tell, hidden while she streams down and up, reforms far away.
        ShardSpaceBoss warp = inUnique(Mode.MYTHIC);
        int fromCenter = warp.getPositionX() + 40;
        check(warp.isVisible() && !(Boolean) call(warp, "isWarping"), "Warp: she shows the tell first");
        check(lit(render(warp), new Rectangle(0, 150, 448, 300)) > 0, "Warp: the path draws");
        advanceTo(warp, ShardSpaceBoss.WARP_TELL + 10);
        check(!warp.isVisible() && !warp.isHitBy(playerBullet(fromCenter, 124))
                && warp.manageCollisionsBoss(null) == 0 && warp.getHp() == 30, "Warp: can't be hit while shattered");
        set(warp, "nextVolleyAt", 0);
        check(!warp.shoot(new HashSet<Bullet>(), null), "Warp: no volley while shattered");
        long mid = ShardSpaceBoss.WARP_TELL + ShardSpaceBoss.WARP_SHARD_MILLIS / 2;
        advanceTo(warp, mid);
        List<Rectangle> shards = rects(warp, "warpShards", mid);
        check(!shards.isEmpty(), "Warp: shards in flight");
        Rectangle lead = shards.get(0);
        check(lead.getCenterY() >= warp.groundY() - ShardSpaceBoss.WARP_DIP_FROM_GROUND - 2,
                "Warp: the stream dips to the player's row");
        Entity underStream = shipAt((int) lead.getCenterX(), 474);
        check(warp.takePlayerHits(underStream) == 1 && warp.takePlayerHits(underStream) == 0, "Warp: hits once");
        advanceTo(warp, (Long) call(warp, "uniqueLength", Unique.SHATTER_WARP));
        int toCenter = warp.getPositionX() + 40;
        check(warp.getRunning() == null && warp.isVisible() && toCenter == warp.getWarpTargetX(),
                "Warp: she reforms at the new spot");
        check(Math.abs(toCenter - fromCenter) >= ShardSpaceBoss.WARP_MIN_DISTANCE
                && warp.getPositionX() >= 0 && warp.getPositionX() + 80 <= 448, "Warp: moves far, stays on screen");

        // Phase 2: only Legendary and Mythic, at half HP.
        ShardSpaceBoss common = started(Mode.COMMON);
        for (int i = 0; i < 11; i++) common.manageCollisionsBoss(null);
        check(!common.isPhase2() && common.getHp() == 1, "Common: no phase 2");
        ShardSpaceBoss legend = started(Mode.LEGENDARY);
        long before = (Long) call(legend, "volleyEvery");
        for (int i = 0; i < 12; i++) legend.manageCollisionsBoss(null);
        check(!legend.isPhase2(), "Legendary: phase 1 above half HP");
        legend.manageCollisionsBoss(null);
        check(legend.isPhase2() && legend.getHp() == 12, "Legendary: phase 2 at half HP");
        check((Long) call(legend, "volleyEvery") < before && (Long) call(legend, "uniqueEvery")
                < ShardSpaceBoss.UNIQUE_EVERY_MILLIS, "Phase 2: attacks come more often");
        check(legend.getMinions().isEmpty(), "Legendary: no drones");

        // Mythic phase 2: 2 drones beside her, they fire and take 2 hits.
        ShardSpaceBoss mythic = started(Mode.MYTHIC);
        for (int i = 0; i < 15; i++) mythic.manageCollisionsBoss(null);
        check(mythic.isPhase2() && mythic.getMinions().size() == ShardSpaceBoss.DRONES, "Mythic: calls 2 drones");
        EnemyShip left = mythic.getMinions().get(0), right = mythic.getMinions().get(1);
        int c = mythic.getPositionX() + 40;
        check(left.getWidth() == ShardSpaceBoss.DRONE_WIDTH && left.getPositionX() + 12 == c - ShardSpaceBoss.DRONE_OFFSET_X
                && right.getPositionX() + 12 == c + ShardSpaceBoss.DRONE_OFFSET_X, "Drones beside her");
        for (int i = 0; i < 400; i++) mythic.moveBoss(448, 520, null);
        boolean onScreen = true;
        for (int i = 0; i < 400; i++) {
            mythic.moveBoss(448, 520, null);
            advance(mythic, 1);
            onScreen &= left.getPositionX() >= 0 && right.getPositionX() + right.getWidth() <= 448;
        }
        check(onScreen, "Drones stay on screen while she drifts");
        ShardSpaceBoss warper = started(Mode.MYTHIC);
        for (int i = 0; i < 15; i++) warper.manageCollisionsBoss(null);
        boolean dronesShown = true;
        for (int i = 0; i < 20; i++) {
            set(warper, "nextUniqueAt", 0);
            advance(warper, 1);
            check(warper.getRunning() == Unique.SHATTER_WARP, "Warp in phase 2");
            advanceTo(warper, ShardSpaceBoss.WARP_TELL + ShardSpaceBoss.WARP_SHARD_MILLIS
                    + (ShardSpaceBoss.WARP_SHARDS - 1) * ShardSpaceBoss.WARP_SHARD_GAP + 50);
            for (EnemyShip d : warper.getMinions())
                dronesShown &= d.getPositionX() >= 0 && d.getPositionX() + d.getWidth() <= 448;
            advanceTo(warper, (Long) call(warper, "uniqueLength", Unique.SHATTER_WARP));
        }
        check(dronesShown, "Drones stay on screen when she reforms");
        advance(mythic, 2000);
        set(mythic, "nextVolleyAt", Long.MAX_VALUE);
        set(mythic, "nextUniqueAt", Long.MAX_VALUE);
        Set<Bullet> droneShots = new HashSet<Bullet>();
        mythic.shoot(droneShots, null);
        check(droneShots.size() == 2, "Drones fire");
        check(!left.takeDamage(1) && left.takeDamage(1), "Drone takes 2 hits");
        left.destroy();
        advance(mythic, 16);
        advance(mythic, 500);
        check(mythic.getMinions().size() == 1, "Shot drone goes");

        // Destroy: kill bonus, drones die with her, explosion, inactive after.
        int last = 0;
        while (!mythic.isDestroyed()) last = mythic.manageCollisionsBoss(null);
        check(last == ShardSpaceBoss.POINTS_PER_HIT + 50 * 4 + ShardSpaceBoss.POINTS_DESTROYED * 5, "Kill bonus");
        check(right.isDestroyed() && mythic.isVisible(), "Drones die with her; she explodes");
        check(lit(render(mythic), new Rectangle(0, 40, 448, 200)) > 0, "Explosion draws");
        check(mythic.manageCollisionsBoss(null) == 0 && !mythic.isHitBy(playerBullet(c, 124))
                && !mythic.shoot(new HashSet<Bullet>(), null) && mythic.takePlayerHits(shipAt(224, 474)) == 0,
                "Inactive once destroyed");
        for (Mode mode : Mode.values()) {
            ShardSpaceBoss boss = started(mode);
            int hits = 0;
            while (!boss.isDestroyed() && hits < 100) {
                boss.manageCollisionsBoss(null);
                hits++;
            }
            check(hits == hp[mode.ordinal()], mode + " destroyed after getMaxHp() hits");
        }

        // Pause and freeze stop her clock.
        ShardSpaceBoss paused = started(Mode.LEGENDARY);
        advance(paused, ShardSpaceBoss.FIRST_UNIQUE_MILLIS - 100);
        REAL[0] += 5000;
        paused.resumeAfterPause(5000);
        paused.update();
        check(paused.getRunning() == null, "Pause doesn't count");
        REAL[0] += 3000; // frozen by an item: no updates for 3 s
        check(!paused.shoot(new HashSet<Bullet>(), null), "No shots while frozen");
        paused.update();
        check(paused.getRunning() == null, "Freeze doesn't count");
        advance(paused, 120);
        check(paused.getRunning() == Unique.CRYSTAL_CAGE, "Clock carries on after");

        // Pixel hitbox: through a see-through corner, not a hit; the core, a hit.
        ShardSpaceBoss mask = started(Mode.EPIC);
        int bx = mask.getPositionX(), by = mask.getPositionY();
        check(!mask.isHitBy(new Bullet(bx + 26, by, -6)), "Bullets fly through the gaps");
        check(mask.isHitBy(playerBullet(bx + 40, by + 20)), "The core is solid");

        // In game: the Shard Space boss stage uses her; story keeps its boss.
        try {
            for (Mode mode : Mode.values()) {
                ShardSpace.setActiveMode(mode);
                int level = mode.getAct() * 10;
                GameScreen screen = new GameScreen(new GameState(level, 0, 3, 0, 0, 0),
                        StoryMode.getSettings(level), false, 448, 520, 60);
                screen.initialize();
                Object boss = get(screen, "midBoss");
                check(boss instanceof ShardSpaceBoss && ((ShardSpaceBoss) boss).getMode() == mode,
                        mode + " Shard Space boss stage");
            }

            ShardSpace.setActiveMode(Mode.LEGENDARY);
            GameScreen game = new GameScreen(new GameState(40, 0, 3, 0, 0, 0),
                    StoryMode.getSettings(40), false, 448, 520, 60);
            game.initialize();
            ShardSpaceBoss inGame = (ShardSpaceBoss) get(game, "midBoss");
            Field inputDelay = findField(GameScreen.class, "inputDelay");
            engine.Cooldown countdown = (engine.Cooldown) inputDelay.get(game);
            findField(countdown.getClass(), "time").setLong(countdown, System.currentTimeMillis() - 7000);
            Method update = GameScreen.class.getDeclaredMethod("update");
            update.setAccessible(true);
            runGameLogic(update, game);
            check(inGame.isStarted() && inGame.getWarningText().endsWith("LEGENDARY TIER"),
                    "Warning shows after the countdown");
            advance(inGame, ShardSpaceBoss.INTRO_MILLIS + 1);

            @SuppressWarnings("unchecked")
            Set<Bullet> live = (Set<Bullet>) get(game, "bullets");
            Method collisions = GameScreen.class.getDeclaredMethod("manageCollisions");
            collisions.setAccessible(true);
            live.clear();
            Bullet gap = new Bullet(inGame.getPositionX() + 26, inGame.getPositionY(), -6);
            live.add(gap);
            collisions.invoke(game);
            check(live.contains(gap) && inGame.getHp() == 25, "Bullet flies through a gap in game");
            live.clear();
            Bullet core = playerBullet(inGame.getPositionX() + 40, inGame.getPositionY() + 20);
            live.add(core);
            collisions.invoke(game);
            check(!live.contains(core) && inGame.getHp() == 24, "Hit in game");

            // The cage costs a life in game when the ship is by a wall.
            advance(inGame, ShardSpaceBoss.FIRST_UNIQUE_MILLIS);
            check(inGame.getRunning() == Unique.CRYSTAL_CAGE, "Cage in game");
            advanceTo(inGame, ShardSpaceBoss.CAGE_IN);
            set(inGame, "nextVolleyAt", Long.MAX_VALUE);
            ((Entity) get(game, "ship")).setPositionX(20);
            live.clear();
            int lives = (Integer) get(game, "lives");
            runGameLogic(update, game);
            check((Integer) get(game, "lives") == lives - 1, "Cage costs a life in game");
        } finally {
            ShardSpace.setActiveMode(null);
        }
        GameScreen story = new GameScreen(new GameState(10, 0, 3, 0, 0, 0),
                StoryMode.getSettings(10), false, 448, 520, 60);
        story.initialize();
        check(get(story, "midBoss") instanceof AIWarship, "Story level 10 keeps the AI Warship");

        System.out.println("ShardSpaceBossTest: " + checks + " checks passed");
    }
}
