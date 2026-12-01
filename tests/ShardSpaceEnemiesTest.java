import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import engine.Core;
import engine.DrawManager;
import engine.GameSettings;
import engine.GameState;
import engine.ShardSpace;
import engine.ShardSpace.Mode;
import engine.ShardSpaceEnemies;
import engine.StoryMode;
import entity.EnemyShip;
import entity.EnemyShipFormation;
import entity.EnemyType;
import screen.GameScreen;

/**
 * GOG-108: the Shard Space small enemies. Shard rows in every wave of every
 * mode, rarity tint, extra two-hit enemies per tier, the Geode split, the
 * sprites, and story waves unchanged. Standalone checks like the other
 * tests; run with an isolated build directory and res on the classpath.
 */
public final class ShardSpaceEnemiesTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Object get(Object target, String name) throws Exception {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static List<EnemyShip> alive(EnemyShipFormation formation) {
        List<EnemyShip> ships = new ArrayList<EnemyShip>();
        for (EnemyShip ship : formation)
            if (!ship.isDestroyed()) ships.add(ship);
        return ships;
    }

    /** @return Live ships by row, top row first. */
    private static List<List<EnemyShip>> rows(EnemyShipFormation formation) {
        Map<Integer, List<EnemyShip>> byY = new TreeMap<Integer, List<EnemyShip>>();
        for (EnemyShip ship : alive(formation)) {
            if (!byY.containsKey(ship.getPositionY())) byY.put(ship.getPositionY(), new ArrayList<EnemyShip>());
            byY.get(ship.getPositionY()).add(ship);
        }
        return new ArrayList<List<EnemyShip>>(byY.values());
    }

    private static int level(Mode mode, int levelInAct) {
        return (mode.getAct() - 1) * StoryMode.LEVELS_PER_CHAPTER + levelInAct;
    }

    private static int lit(EnemyType type, boolean frameB) throws Exception {
        BufferedImage img = new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Field bb = DrawManager.class.getDeclaredField("backBufferGraphics");
        bb.setAccessible(true);
        Object old = bb.get(null);
        bb.set(null, g);
        try {
            Core.getDrawManager().drawSprite(frameB ? type.getFrameB() : type.getFrameA(), 0, 0, Color.WHITE);
        } finally {
            bb.set(null, old);
            g.dispose();
        }
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++)
                if ((img.getRGB(x, y) & 0xFFFFFF) != 0) n++;
        return n;
    }

    public static void main(String[] args) throws Exception {
        Core.getLogger().setUseParentHandlers(false);
        Set<EnemyType> shard = new HashSet<EnemyType>();
        shard.add(EnemyType.SHARDLING);
        shard.add(EnemyType.PRISM);
        shard.add(EnemyType.GEODE);

        // Row layout.
        EnemyType[] common = ShardSpaceEnemies.rowTypes(5, Mode.COMMON);
        EnemyType[] epic = ShardSpaceEnemies.rowTypes(5, Mode.EPIC);
        check(common[0] == EnemyType.PRISM && common[2] == EnemyType.PRISM
                && common[3] == EnemyType.SHARDLING && common[4] == EnemyType.SHARDLING,
                "Prisms on top, Shardlings in front");
        check(epic[0] == EnemyType.GEODE && epic[1] == EnemyType.PRISM
                && epic[4] == EnemyType.SHARDLING, "Epic and up: Geodes on top");
        check(ShardSpaceEnemies.rowTypes(5, Mode.RARE)[0] == EnemyType.PRISM
                && ShardSpaceEnemies.rowTypes(5, Mode.MYTHIC)[0] == EnemyType.GEODE, "Geodes from Epic up only");
        check(ShardSpaceEnemies.rowTypes(1, Mode.MYTHIC)[0] == EnemyType.GEODE, "One-row wave");
        check(EnemyType.GEODE.hasAbility() && !EnemyType.SHARDLING.hasAbility()
                && !EnemyType.PRISM.hasAbility() && !EnemyType.SHARDLET.hasAbility(), "Only the Geode has an ability");

        // Every wave of every mode: shard rows, rarity tint, two-hit scaling, story settings untouched.
        for (Mode mode : Mode.values()) {
            int[] waves = mode == Mode.MYTHIC ? new int[] {7, 8, 9} : new int[] {3, 6, 9};
            for (int w : waves) {
                int level = level(mode, w);
                GameSettings story = StoryMode.getSettings(level);
                int h = story.getFormationHeight(), wide = story.getFormationWidth();
                EnemyType[] storyRows = new EnemyType[h];
                for (int r = 0; r < h; r++) storyRows[r] = story.getRowType(r);
                int storyTwoHit = story.getTwoHitEnemyCount();

                EnemyShipFormation formation = ShardSpaceEnemies.createFormation(story, mode);
                List<EnemyShip> ships = alive(formation);
                check(ships.size() == wide * h, mode + " L" + level + " keeps the wave size");
                boolean allShard = true, tinted = true;
                int twoHit = 0;
                for (EnemyShip s : ships) {
                    allShard &= shard.contains(s.getType());
                    tinted &= s.getBaseColor().equals(mode.getRarity().getColor());
                    if (s.getHealth() > 1) twoHit++;
                    else tinted &= s.getColor().equals(mode.getRarity().getColor());
                }
                check(allShard, mode + " L" + level + " only shard enemies");
                check(tinted, mode + " L" + level + " rarity colour");
                int expected = Math.min(storyTwoHit + 2 * mode.ordinal(), wide * h - 1);
                check(twoHit == expected, mode + " L" + level + " two-hit enemies: " + twoHit + " vs " + expected);
                List<List<EnemyShip>> rows = rows(formation);
                boolean topRow = true;
                for (EnemyShip s : rows.get(0))
                    topRow &= s.getType() == (mode.ordinal() >= 2 ? EnemyType.GEODE : EnemyType.PRISM);
                check(topRow, mode + " L" + level + " top row");
                boolean same = story.getTwoHitEnemyCount() == storyTwoHit;
                for (int r = 0; r < h; r++) same &= story.getRowType(r) == storyRows[r];
                check(same, mode + " L" + level + " story settings unchanged");
            }
        }

        // Geode split: 2 Shardlets in its place, same colour, shooters and count kept right.
        GameSettings base = new GameSettings(5, 4, 60, 2000);
        EnemyShipFormation f = ShardSpaceEnemies.createFormation(base, Mode.EPIC);
        List<List<EnemyShip>> byRow = rows(f);
        EnemyShip geode = null;
        for (EnemyShip s : byRow.get(0))
            if (s.getHealth() == 1 && geode == null) geode = s;
        check(geode != null && geode.getType() == EnemyType.GEODE, "A one-hit Geode on top");
        int before = alive(f).size();
        // Clear the Geode's column below it first, so it becomes the shooter.
        int gx = geode.getPositionX(), gy = geode.getPositionY();
        for (EnemyShip s : alive(f))
            if (s.getPositionX() == gx && s != geode) f.destroy(s);
        @SuppressWarnings("unchecked")
        List<EnemyShip> shooters = (List<EnemyShip>) get(f, "shooters");
        check(shooters.contains(geode), "Geode is the column's shooter");
        f.destroy(geode);
        List<EnemyShip> shardlets = new ArrayList<EnemyShip>();
        for (EnemyShip s : alive(f))
            if (s.getType() == EnemyType.SHARDLET) shardlets.add(s);
        // The formation's iterator has no set order, so sort the pair left to right.
        shardlets.sort((a, b) -> Integer.compare(a.getPositionX(), b.getPositionX()));
        check(geode.isDestroyed() && shardlets.size() == EnemyType.GEODE_SHARDLETS, "Geode splits into 2 Shardlets");
        boolean placed = true;
        for (EnemyShip s : shardlets)
            placed &= s.getWidth() == EnemyType.SHARDLET_WIDTH && s.getHeight() == EnemyType.SHARDLET_HEIGHT
                    && s.getPositionX() >= gx - EnemyType.SHARDLET_SPREAD
                    && s.getPositionX() + s.getWidth() <= gx + geode.getWidth() + EnemyType.SHARDLET_SPREAD
                    && s.getPositionY() == gy + (geode.getHeight() - EnemyType.SHARDLET_HEIGHT) / 2
                    && s.getColor().equals(Mode.EPIC.getRarity().getColor()) && s.getHealth() == 1;
        check(placed, "Shardlets sit where the Geode was, in its colour");
        check(shardlets.get(0).getPositionX() + shardlets.get(0).getWidth() <= shardlets.get(1).getPositionX(),
                "Shardlets side by side, not on top of each other");
        check(shooters.contains(shardlets.get(0)) || shooters.contains(shardlets.get(1)),
                "A Shardlet takes over as the column's shooter");
        check(alive(f).size() == before - 4 + 2, "Live count: Geode out, 2 Shardlets in");
        f.destroy(shardlets.get(0));
        check(alive(f).size() == before - 3, "Shardlets don't split");
        // Clear the wave; the other Geodes split too, so keep going until empty.
        int kills = 0;
        while (!alive(f).isEmpty() && kills < 100) {
            for (EnemyShip s : alive(f)) {
                while (s.getHealth() > 1) s.takeDamage(1); // two-hit enemies take their hits first
                f.destroy(s);
                kills++;
            }
        }
        check(alive(f).isEmpty() && f.isEmpty(), "Wave ends once every Shardlet is gone too");
        check(kills == before - 4 + 1 + 4 * 2, "Every other Geode split too: " + kills);
        f.removeDestroyed();

        // Sprites load in the right place in res/graphics.
        for (EnemyType t : new EnemyType[] {EnemyType.SHARDLING, EnemyType.PRISM, EnemyType.GEODE, EnemyType.SHARDLET})
            for (boolean b : new boolean[] {false, true})
                check(lit(t, b) > 40, t + (b ? " frame B" : " frame A") + " draws");

        // In game: Shard Space waves use them, story waves don't.
        try {
            ShardSpace.setActiveMode(Mode.EPIC);
            GameScreen shardWave = new GameScreen(new GameState(level(Mode.EPIC, 3), 0, 3, 0, 0, 0),
                    StoryMode.getSettings(level(Mode.EPIC, 3)), false, 448, 520, 60);
            shardWave.initialize();
            boolean inGame = true;
            for (EnemyShip s : (EnemyShipFormation) get(shardWave, "enemyShipFormation"))
                inGame &= shard.contains(s.getType());
            check(inGame, "Shard Space wave in game");
        } finally {
            ShardSpace.setActiveMode(null);
        }
        GameScreen storyWave = new GameScreen(new GameState(level(Mode.EPIC, 3), 0, 3, 0, 0, 0),
                StoryMode.getSettings(level(Mode.EPIC, 3)), false, 448, 520, 60);
        storyWave.initialize();
        boolean storyOnly = true;
        for (EnemyShip s : (EnemyShipFormation) get(storyWave, "enemyShipFormation"))
            storyOnly &= !shard.contains(s.getType()) && s.getType() != EnemyType.SHARDLET;
        check(storyOnly, "Story wave keeps its enemies");

        System.out.println("ShardSpaceEnemiesTest: " + checks + " checks passed");
    }
}
