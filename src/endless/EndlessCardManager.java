package endless;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Owns card definitions and the temporary card levels for one Endless run.
 * It contains no UI or gameplay-effect code. Create a new manager for a new run,
 * or call reset() when the current run ends.
 */
public final class EndlessCardManager {
    public static final int MAX_LEVEL = 3;
    public static final int CHOICE_COUNT = 3;

    public static final String RAPID_FIRE = "rapid_fire";
    public static final String PIERCING_BULLET = "piercing_bullet";
    public static final String MULTIPLE_SHOT = "multiple_shot";
    public static final String EXPLOSIVE_RPG = "explosive_rpg";
    public static final String CHAIN_LIGHTNING = "chain_lightning";
    public static final String ENERGY_SHIELD = "energy_shield";
    public static final String FREEZE_ENEMY = "freeze_enemy";
    public static final String EVASIVE_THRUSTERS = "evasive_thrusters";
    public static final String EMERGENCY_BARRIER = "emergency_barrier";
    public static final String DEFLECT_BARRIER = "deflect_barrier";

    private static final String BARRIER_A = EMERGENCY_BARRIER;
    private static final String BARRIER_B = DEFLECT_BARRIER;
    private static final List<EndlessCard> CATALOG = createCatalog();
    private static final Map<String, EndlessCard> CARDS_BY_ID = indexCatalog(CATALOG);

    private final Random random;
    private final Map<String, Integer> levels = new LinkedHashMap<String, Integer>();
    private List<String> pendingChoices = Collections.emptyList();

    /** Starts a fresh run using an independently seeded random generator. */
    public EndlessCardManager() { this(new Random()); }

    /** Constructor with an injectable generator for deterministic tests. */
    public EndlessCardManager(Random random) {
        if (random == null) throw new IllegalArgumentException("random");
        this.random = random;
    }

    /** Immutable definitions in stable catalog order. */
    public static List<EndlessCard> getAllCards() { return CATALOG; }

    /** Returns a definition by ID, or null when the ID is unknown. */
    public static EndlessCard getCard(String cardId) { return CARDS_BY_ID.get(cardId); }

    /** Current level: 0 means not yet acquired; otherwise 1-3. */
    public int getLevel(String cardId) {
        requireKnownCard(cardId);
        Integer level = levels.get(cardId);
        return level == null ? 0 : level.intValue();
    }

    public boolean ownsCard(String cardId) { return getLevel(cardId) > 0; }

    /** True once either barrier has been acquired during this run. */
    public boolean hasBarrier() {
        return levels.containsKey(BARRIER_A) || levels.containsKey(BARRIER_B);
    }

    /** Returns whether the specified card can currently be offered. */
    public boolean isEligible(String cardId) {
        EndlessCard card = CARDS_BY_ID.get(cardId);
        if (card == null) return false;
        if (getLevel(cardId) >= MAX_LEVEL) return false;
        if (isBarrier(cardId)) {
            String otherBarrier = BARRIER_A.equals(cardId) ? BARRIER_B : BARRIER_A;
            if (levels.containsKey(otherBarrier)) return false;
        }
        return true;
    }

    /** Immutable snapshot of all cards that can currently be offered. */
    public List<EndlessCard> getEligibleCards() {
        List<EndlessCard> eligible = new ArrayList<EndlessCard>();
        for (EndlessCard card : CATALOG) {
            if (isEligible(card.getId())) eligible.add(card);
        }
        return Collections.unmodifiableList(eligible);
    }

    /**
     * Randomly selects up to three distinct eligible cards and records them as
     * the current offer. If fewer than three cards remain eligible, all of them
     * are returned; an empty list means no card can be selected.
     */
    public List<EndlessCard> generateChoices() {
        List<EndlessCard> pool = new ArrayList<EndlessCard>(getEligibleCards());
        int count = Math.min(CHOICE_COUNT, pool.size());
        for (int i = 0; i < count; i++) {
            int selected = i + random.nextInt(pool.size() - i);
            Collections.swap(pool, i, selected);
        }
        List<EndlessCard> choices = new ArrayList<EndlessCard>(pool.subList(0, count));
        List<String> ids = new ArrayList<String>();
        for (EndlessCard card : choices) ids.add(card.getId());
        pendingChoices = Collections.unmodifiableList(ids);
        return Collections.unmodifiableList(choices);
    }

    /**
     * Acquires or upgrades one of the cards in the most recently generated
     * offer. A successful selection consumes that offer. Invalid or repeated
     * selections return false without changing state.
     */
    public boolean selectCard(String cardId) {
        if (cardId == null || !pendingChoices.contains(cardId) || !isEligible(cardId))
            return false;
        int currentLevel = getLevel(cardId);
        if (currentLevel >= MAX_LEVEL) return false;
        levels.put(cardId, Integer.valueOf(currentLevel + 1));
        pendingChoices = Collections.emptyList();
        return true;
    }

    /** Clears all card ownership, levels, barrier lockout and pending choices. */
    public void reset() {
        levels.clear();
        pendingChoices = Collections.emptyList();
    }

    private static boolean isBarrier(String cardId) {
        return BARRIER_A.equals(cardId) || BARRIER_B.equals(cardId);
    }

    private static void requireKnownCard(String cardId) {
        if (!CARDS_BY_ID.containsKey(cardId))
            throw new IllegalArgumentException("unknown card: " + cardId);
    }

    private static List<EndlessCard> createCatalog() {
        List<EndlessCard> cards = new ArrayList<EndlessCard>();
        EndlessCard.Category off = EndlessCard.Category.OFFENSIVE;
        EndlessCard.Category def = EndlessCard.Category.DEFENSIVE;
        cards.add(new EndlessCard(RAPID_FIRE, "Rapid Fire", off,
            "Increases normal bullet firing speed. Applies to normal and Multiple Shot bullets, but not Piercing Bullet or Explosive RPG.", 15, 40, 100));
        cards.add(new EndlessCard(PIERCING_BULLET, "Piercing Bullet", off,
            "Adds a separate piercing-bullet attack every 2 seconds. It does not replace normal bullets or receive normal-bullet upgrades.", 1, 2, 4));
        cards.add(new EndlessCard(MULTIPLE_SHOT, "Multiple Shot", off,
            "Fires a spread of bullets. Only the middle bullet receives normal-bullet effects such as Piercing Bullet and Chain Lightning.", 3, 5, 7));
        cards.add(new EndlessCard(EXPLOSIVE_RPG, "Explosive Bullet RPG", off,
            "Fires separate RPG projectiles every 5 seconds at randomly selected enemies. Each explodes on impact and damages a 3x3 area.", 1, 2, 4));
        cards.add(new EndlessCard(CHAIN_LIGHTNING, "Chain Lightning", off,
            "When a normal bullet hits an enemy, lightning jumps randomly through immediately adjacent formation cells. Levels target 2, 3, or 5 enemies total, including the first hit. Applies only to the middle Multiple Shot bullet.", 2, 3, 5));
        cards.add(new EndlessCard(ENERGY_SHIELD, "Energy Shield", def,
            "At the beginning of each level, absorbs a limited number of hits. A shield-absorbed hit is not a clean hit for barrier cards.", 1, 3, 5));
        cards.add(new EndlessCard(FREEZE_ENEMY, "Freeze Enemy", def,
            "At the beginning of each level, slows all enemies for the entire level.", 50, 70, 100));
        cards.add(new EndlessCard(EVASIVE_THRUSTERS, "Evasive Thrusters", def,
            "Increases player ship movement speed.", 20, 35, 60));
        cards.add(new EndlessCard(EMERGENCY_BARRIER, "Emergency Barrier", def,
            "After a clean hit that costs 1 HP, activates a temporary barrier. The triggering hit still reduces HP and shield-absorbed hits do not trigger it. Mutually exclusive with Deflect Barrier.", 3, 6, 10));
        cards.add(new EndlessCard(DEFLECT_BARRIER, "Deflect Barrier", def,
            "After a clean hit that costs 1 HP, activates a temporary barrier that deflects subsequent hits. The triggering hit still reduces HP and shield-absorbed hits do not trigger it. Mutually exclusive with Emergency Barrier.", 3, 6, 10));
        return Collections.unmodifiableList(cards);
    }

    private static Map<String, EndlessCard> indexCatalog(List<EndlessCard> cards) {
        Map<String, EndlessCard> index = new LinkedHashMap<String, EndlessCard>();
        for (EndlessCard card : cards) {
            if (index.put(card.getId(), card) != null)
                throw new IllegalStateException("duplicate card ID: " + card.getId());
        }
        return Collections.unmodifiableMap(index);
    }
}
