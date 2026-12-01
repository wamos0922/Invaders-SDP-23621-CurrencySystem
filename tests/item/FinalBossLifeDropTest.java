package item;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import entity.SuperweaponFight;
import entity.SuperweaponFight.Attack;
import item.ItemAPI.*;

/** Deterministic drop boundaries, existing life pickup path and hit acceptance. */
public final class FinalBossLifeDropTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    private static void testDrop(double roll, boolean superweapon, boolean expected) {
        Random random = new Random(1) {
            @Override public double nextDouble() { return roll; }
        };
        ItemManager manager = new ItemManager(1, random);
        ItemAPI api = new ItemAPI(manager);
        DropRule regular = new DropRule(0, Map.of("life", 1.0));
        LevelRules rules = new LevelRules("final-boss-test", 0, 448, 42, 500,
                100, 12, 12, 10000,
                Map.of(DropSource.REGULAR_ENEMY, regular, DropSource.SPECIAL_ENEMY, regular));
        AtomicInteger lives = new AtomicInteger(1);
        manager.beginLevel(rules, new LifePort() {
            public boolean canAddLife() { return true; }
            public boolean tryAddLife() { lives.incrementAndGet(); return true; }
        });
        api.drainEvents();
        manager.onFinalBossHit(superweapon, 224, 100);
        check(api.getView().drops.size() == (expected ? 1 : 0), "drop threshold");
        check(lives.get() == 1, "no instant heal");
        if (expected) {
            DropView drop = api.getView().drops.get(0);
            check(drop.item.effectKind == EffectKind.LIFE, "existing life item only");
            check(api.drainEvents().stream().anyMatch(e -> e.type == EventType.ITEM_SPAWNED), "spawn event");
            manager.update(0, new PlayerSnapshot(drop.bounds, true, true));
            check(lives.get() == 2 && api.getView().drops.isEmpty(), "normal contact grants one life");
        }
    }

    public static void main(String[] args) {
        testDrop(0.099, false, true);
        testDrop(0.10, false, false);
        testDrop(0.099, true, true);
        testDrop(0.10, true, false);
        testDrop(0.149, true, false);
        testDrop(0.15, true, false);
        SuperweaponFight fight = new SuperweaponFight(448, 520, true, 98L);
        fight.setAutomatic(false);
        fight.setAutomaticPickups(false);
        AtomicInteger hits = new AtomicInteger();
        fight.setPlayerBossHitListener((x, y) -> hits.incrementAndGet());
        check(fight.trigger(Attack.REFLECT_SHIELD), "reflection starts");
        check(!fight.hitBoss(224, 200) && hits.get() == 0, "blocked hit no roll");
        for (int i = 0; i < SuperweaponFight.REFLECT_DURATION; i++) fight.tick(0, false);
        check(fight.hitBoss(224, 200) && hits.get() == 1, "shield damage rolls once");
        fight.skipShield();
        check(fight.hitBoss(224, 200) && hits.get() == 2, "hull damage rolls once");
        fight.defeatForDeveloper();
        check(fight.isWon() && hits.get() == 2, "finishing blow no roll");
        System.out.println("FinalBossLifeDropTest: " + checks + " checks passed");
    }
}
