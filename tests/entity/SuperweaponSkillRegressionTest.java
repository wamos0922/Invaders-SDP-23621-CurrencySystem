package entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import skilltree.SkillEffects;
import skilltree.SkillShots;
import skilltree.SkillTreeCatalog;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-172: run unchanged on RED and GREEN revisions. No real profile is modified. */
final class SuperweaponSkillRegressionTest {
    private static final int WIDTH=448, HEIGHT=720;

    private static SuperweaponFight fight() {
        SuperweaponFight f=new SuperweaponFight(WIDTH,HEIGHT,false,172L);
        f.setAutomatic(false);
        f.setAutomaticPickups(false);
        f.setEnemiesFrozen(true);
        return f;
    }

    private static SkillShots skills(String... ids) throws Exception {
        SkillEffects effects=SkillEffects.none();
        // In-memory fixture: don't buy skills or write the active player's save.
        Field field=SkillEffects.class.getDeclaredField("owned");
        field.setAccessible(true);
        @SuppressWarnings("unchecked") Set<String> owned=(Set<String>)field.get(effects);
        owned.addAll(List.of(ids));
        return new SkillShots(effects);
    }

    private static void configure(SuperweaponFight f,SkillShots shots,boolean shockwave,
                                  boolean nearMiss,Runnable onPickup) throws Exception {
        Method method;
        try {
            method=SuperweaponFight.class.getMethod("configureCombatSkills",SkillShots.class,
                    boolean.class,boolean.class,Runnable.class,java.util.function.IntUnaryOperator.class);
        } catch(NoSuchMethodException red) { return; }
        method.invoke(f,shots,shockwave,nearMiss,onPickup,(java.util.function.IntUnaryOperator) points->points);
    }

    private static int bonus(SuperweaponFight f) throws Exception {
        Method method;
        try { method=SuperweaponFight.class.getMethod("getSkillBonusScore"); }
        catch(NoSuchMethodException red) { return 0; }
        return (Integer)method.invoke(f);
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> list(SuperweaponFight f,String name) throws Exception {
        Field field=SuperweaponFight.class.getDeclaredField(name);
        field.setAccessible(true);
        return (List<T>)field.get(f);
    }
    private static void drone(SuperweaponFight f,int x,int y) throws Exception {
        SuperweaponSkillRegressionTest.<SuperweaponFight.Drone>list(f,"drones").add(
                new SuperweaponFight.Drone(x,y,y,0,SuperweaponFight.Kind.NORMAL,Integer.MAX_VALUE));
    }
    private static Bullet bullet(int x,int y,int pierce,long volley) {
        Bullet b=new Bullet(x-3,y-5,-6);
        b.setPierce(pierce);b.setVolley(volley);
        return b;
    }
    private static void advance(SuperweaponFight f,int frames) {
        for(int i=0;i<frames;i++)f.tick(0,false);
    }
    private static void hits(SuperweaponFight f,int count) {
        for(int i=0;i<count;i++) assertTrue(f.hitBoss(224,100));
    }

    @Test void heavyImpactDoublesEveryFifthAcceptedHit() throws Exception {
        SuperweaponFight f=fight();
        configure(f,skills(SkillTreeCatalog.HEAVY_IMPACT),false,false,()->{});
        hits(f,4);assertEquals(18,f.getShield());
        hits(f,1);assertEquals(16,f.getShield());
        assertEquals(6,f.getAcceptedHits());
        hits(f,5);assertEquals(10,f.getShield());
    }
    @Test void heavyImpactContinuesCommanderCounter() throws Exception {
        SkillShots shots=skills(SkillTreeCatalog.HEAVY_IMPACT);
        for(int i=0;i<4;i++)assertFalse(shots.heavyImpact());
        SuperweaponFight f=fight();configure(f,shots,false,false,()->{});
        hits(f,1);assertEquals(20,f.getShield());
    }
    @Test void heavyImpactDoesNotGiveSecondLifeDropRoll() throws Exception {
        SuperweaponFight f=fight();
        configure(f,skills(SkillTreeCatalog.HEAVY_IMPACT),false,false,()->{});
        AtomicInteger rolls=new AtomicInteger();f.setPlayerBossHitListener((x,y)->rolls.incrementAndGet());
        hits(f,5);assertEquals(16,f.getShield());assertEquals(5,rolls.get());
    }
    @Test void baselineDamageIsUnchangedWithoutSkill() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(),false,false,()->{});
        hits(f,5);assertEquals(17,f.getShield());assertEquals(5,f.getAcceptedHits());
    }
    @Test void heavyImpactDoesNotCountAllyHits() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(SkillTreeCatalog.HEAVY_IMPACT),false,false,()->{});
        Method hit=SuperweaponFight.class.getDeclaredMethod("hitBoss",double.class,double.class,
                double.class,boolean.class,boolean.class);hit.setAccessible(true);
        for(int i=0;i<4;i++)assertEquals(true,hit.invoke(f,224.0,100.0,0.5,false,true));
        hits(f,4);assertEquals(16,f.getShield());
        hits(f,1);assertEquals(14,f.getShield());
    }
    @Test void reflectedHitDoesNotAdvanceHeavyImpact() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(SkillTreeCatalog.HEAVY_IMPACT),false,false,()->{});
        hits(f,4);
        Field reflection=SuperweaponFight.class.getDeclaredField("reflectiveUntil");reflection.setAccessible(true);
        reflection.setInt(f,180);assertFalse(f.hitBoss(224,100));assertEquals(18,f.getShield());
        reflection.setInt(f,0);hits(f,1);assertEquals(16,f.getShield());
    }
    @Test void nativePierceSurvivesBulletRecyclingAndKillsSecondDrone() throws Exception {
        SuperweaponFight f=fight();drone(f,100,440);drone(f,100,390);
        Bullet b=bullet(100,465,1,7);f.addPlayerProjectile(b);
        b.setPierce(0);b.setVolley(0);
        advance(f,20);assertEquals(2,f.getDefeatedDrones());
    }
    @Test void ordinaryShotStillStopsAtFirstDrone() throws Exception {
        SuperweaponFight f=fight();drone(f,100,440);drone(f,100,390);
        f.addPlayerProjectile(bullet(100,465,0,7));advance(f,20);
        assertEquals(1,f.getDefeatedDrones());
    }
    @Test void ordinaryPiercingDoesNotBypassMainShield() throws Exception {
        SuperweaponFight f=fight();
        int x=WIDTH/2;
        // Select an actual occupied pixel column rather than assume the mask's centre is solid.
        outer: for(int y=f.getBossBottom()-1;y>=Superweapon.TOP_Y;y--)
            for(int candidate=20;candidate<WIDTH-20;candidate++)
                if(Superweapon.containsPixel(WIDTH,Superweapon.TOP_Y,candidate,y)){
                    x=candidate;break outer;
                }
        f.addPlayerProjectile(bullet(x,400,1,1));
        advance(f,100);assertEquals(21,f.getShield());assertEquals(36,f.getHull());
    }
    @Test void crossfirePreservesVolleyAndAddsBonusForTwoKills() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(SkillTreeCatalog.CROSSFIRE),false,false,()->{});
        drone(f,100,440);drone(f,300,440);
        f.addPlayerProjectile(bullet(100,465,0,99));f.addPlayerProjectile(bullet(300,465,0,99));
        advance(f,10);assertEquals(2,f.getDefeatedDrones());assertEquals(100,bonus(f));
    }
    @Test void differentVolleysDoNotGiveCrossfire() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(SkillTreeCatalog.CROSSFIRE),false,false,()->{});
        drone(f,100,440);drone(f,300,440);
        f.addPlayerProjectile(bullet(100,465,0,1));f.addPlayerProjectile(bullet(300,465,0,2));
        advance(f,10);assertEquals(2,f.getDefeatedDrones());assertEquals(0,bonus(f));
    }
    @Test void shockwaveOnlyHitsAdjacentSameRowAndDoesNotChain() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(),true,false,()->{});
        drone(f,100,440);drone(f,135,440);drone(f,170,440);drone(f,100,400);
        AtomicInteger events=new AtomicInteger();f.setDroneDestroyedListener(d->events.incrementAndGet());
        f.addPlayerProjectile(bullet(100,465,0,1));advance(f,10);
        assertEquals(2,f.getDefeatedDrones());assertEquals(2,events.get());assertEquals(2,f.getDrones().size());
    }
    @Test void nearMissAwardsScoreOnlyOnce() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(),false,true,()->{});
        double x=f.getPlayerX()+SuperweaponFight.PLAYER_WIDTH+8;
        SuperweaponSkillRegressionTest.<SuperweaponFight.Shot>list(f,"hostile").add(
                new SuperweaponFight.Shot(x,f.getPlayerY()-7,0,4,SuperweaponFight.Kind.NORMAL));
        advance(f,12);assertEquals(SkillShots.NEAR_MISS_SCORE,bonus(f));assertEquals(3,f.getRealLives());
    }
    @Test void nearMissDoesNotAwardForActualCollision() throws Exception {
        SuperweaponFight f=fight();configure(f,skills(),false,true,()->{});
        SuperweaponSkillRegressionTest.<SuperweaponFight.Shot>list(f,"hostile").add(
                new SuperweaponFight.Shot(f.getPlayerX()+13,f.getPlayerY()-7,0,4,SuperweaponFight.Kind.NORMAL));
        advance(f,12);assertEquals(0,bonus(f));assertEquals(2,f.getRealLives());
    }
    @Test void exclusivePickupTriggersExistingPickupRush() throws Exception {
        SuperweaponFight f=fight();SkillShots shots=skills(SkillTreeCatalog.PICKUP_RUSH);
        configure(f,shots,false,false,()->shots.onItemCollected(1000L));
        assertTrue(f.dropForDeveloper(SuperweaponFight.PowerUp.SPEED,f.getPlayerX()+13));
        for(int i=0;i<600 && f.getPickup()!=null;i++)f.tick(0,false);
        assertNull(f.getPickup());assertTrue(f.isPowerActive(SuperweaponFight.PowerUp.SPEED));
        assertEquals(1.2,shots.fireRateFactor(1000L),1e-9);
        assertEquals(1.0,shots.fireRateFactor(4000L),1e-9);
    }
}
