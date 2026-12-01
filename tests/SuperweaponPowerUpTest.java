import entity.Superweapon;
import entity.SuperweaponFight;
import entity.SuperweaponFight.PowerUp;
import entity.SuperweaponFight.Kind;
import entity.SuperweaponFight.Attack;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.lang.reflect.Field;
import java.util.List;

/** Deterministic pickup, player projectile and ally regression tests. */
public final class SuperweaponPowerUpTest {
    private static int checks;
    static void check(boolean ok,String msg){checks++;if(!ok)throw new AssertionError(msg);}
    static SuperweaponFight fight(){SuperweaponFight f=new SuperweaponFight(448,520,false,105);f.setAutomatic(false);return f;}
    static void advance(SuperweaponFight f,int n){for(int i=0;i<n;i++)f.tick(0,false);}
    static void collect(SuperweaponFight f,PowerUp type){
        check(f.dropForDeveloper(type,f.getPlayerX()+13),"drop "+type);
        int count=0;
        while(f.getPickup()!=null&&count++<250)f.tick(0,false);
        check(f.getPickup()==null&&f.isPowerActive(type),"catch "+type);
        if(type!=PowerUp.SUPPORT)check(f.getPowerFramesRemaining(type)==type.duration,"full duration "+type);
    }
    static void shotAtBoss(SuperweaponFight f){
        // Find an actual opaque centre pixel, rather than assuming a rectangle.
        for(int y=f.getBossBottom()-1;y>=Superweapon.TOP_Y;y--)if(Superweapon.containsPixel(448,Superweapon.TOP_Y,224,y)){
            f.addPlayerProjectile(224,y+1,0,-1,6,10);f.tick(0,false);return;
        }
        throw new AssertionError("no hull pixel");
    }
    static void hostile(SuperweaponFight f,Kind kind,double x,double y)throws Exception{
        check(f.fireTestBullet(kind),"create projectile "+kind);
        SuperweaponFight.Shot s=f.getHostileShots().get(f.getHostileShots().size()-1);
        s.x=x;s.y=y;s.vx=0;s.vy=1;
    }
    public static void main(String[] args)throws Exception{
        SuperweaponFight f=fight();collect(f,PowerUp.EXPLOSIVE);shotAtBoss(f);
        check(f.getShield()==20&&f.getHull()==36,"explosive projectile deals 2 HP");
        advance(f,f.getPowerFramesRemaining(PowerUp.EXPLOSIVE));shotAtBoss(f);
        check(f.getShield()==19,"ordinary damage after expiry");
        f=fight();collect(f,PowerUp.PENETRATION);
        check(f.trigger(Attack.REFLECT_SHIELD),"reflective barrier active");shotAtBoss(f);
        check(f.getShield()==22&&f.getHull()==35&&f.getReflectionCount()==0,"penetrates both shields");
        advance(f,f.getPowerFramesRemaining(PowerUp.PENETRATION));shotAtBoss(f);
        check(f.getShield()==21&&f.getHull()==35,"normal shield protection returns");
        f=fight();collect(f,PowerUp.SHIELD);
        for(Kind k:new Kind[]{Kind.NORMAL,Kind.FREEZE,Kind.VULNERABLE,Kind.FAST,Kind.ACCELERATED}){
            hostile(f,k,f.getPlayerX()+13,f.getPlayerY()-3);f.tick(0,false);
            check(f.getHostileShots().isEmpty()&&f.getRealLives()==3&&!f.isFrozen()&&!f.isVulnerable(),"shield blocks "+k);
        }
        check(f.trigger(Attack.MEGA_LASER),"laser starts");advance(f,130);
        check(f.getRealLives()==2&&f.isPowerActive(PowerUp.SHIELD),"laser bypasses shield");
        f=fight();collect(f,PowerUp.SPEED);int x=f.getPlayerX();for(int i=0;i<20;i++)f.tick(1,false);
        check(f.getPlayerX()-x==66,"speed 1.65x");advance(f,f.getPowerFramesRemaining(PowerUp.SPEED));x=f.getPlayerX();f.tick(-1,false);check(x-f.getPlayerX()==2,"speed expires");
        f=fight();collect(f,PowerUp.SUPPORT);check(f.getAllies().size()==3,"three allies");
        for(SuperweaponFight.Ally a:f.getAllies()){
            check(a.isArriving()&&a.getLives()==1,"each ally begins with one life");
            check(a.x==f.getPlayerX()+13&&a.y>f.getPlayerY()+16,"launch behind player");
        }
        Field friendly=SuperweaponFight.class.getDeclaredField("friendly");friendly.setAccessible(true);
        advance(f,36);
        SuperweaponFight.Ally a=f.getAllies().get(0);
        check(a.isArriving()&&a.x<224&&a.y<f.getPlayerY()+26,"moves out and rises during arrival");
        hostile(f,Kind.NORMAL,a.x,a.y-1);f.tick(0,false);
        check(a.getLives()==1&&f.getHostileShots().size()==1,"arriving ally is unhittable and does not block bullet");
        advance(f,34);
        check(((List<?>)friendly.get(f)).isEmpty()&&f.getShield()==22,"no allied fire before arrival completes");
        check(f.getAllies().stream().allMatch(SuperweaponFight.Ally::isArriving),"all remain protected for 72 frames");
        advance(f,1);
        check(f.getAllies().stream().noneMatch(SuperweaponFight.Ally::isArriving),"arrival ends together");
        for(int i=0;i<3;i++)check(f.getAllies().get(i).x==448*(i+1)/4.0&&f.getAllies().get(i).y==f.getPlayerY()-58,"formation slot "+i);
        advance(f,150);check(f.getShield()<22,"allies autonomously damage boss after arrival");
        hostile(f,Kind.NORMAL,a.x,a.y-1);f.tick(0,false);
        check(a.getLives()==0&&!f.getAllies().contains(a),"one hit destroys a deployed ally");
        check(f.getAllies().size()==2&&f.getRealLives()==3,"other allies and player survive");
        // Allied damage is exactly half a normal shot, in either boss phase.
        for(boolean hullPhase:new boolean[]{false,true}){
            SuperweaponFight half=fight();
            if(hullPhase)half.skipShield();
            collect(half,PowerUp.SUPPORT);
            int firstHit=half.getAcceptedHits();
            for(int i=0;i<250&&half.getAcceptedHits()==firstHit;i++)half.tick(0,false);
            check(half.getAcceptedHits()==firstHit+1,"first real allied hit arrives");
            check((hullPhase?half.getExactHull():half.getExactShield())==(hullPhase?35.5:21.5),"ally deals 0.5 HP");
            check((hullPhase?half.getHull():half.getShield())==(hullPhase?36:22),"legacy integer API rounds up");
            int normalHits=hullPhase?35:21;
            for(int i=0;i<normalHits;i++)check(half.hitBoss(224,200),"ordinary hit retains full damage");
            check((hullPhase?half.getExactHull():half.getExactShield())==0.5,"mixed damage leaves exactly half a HP");
            check(!half.isWon()&&(hullPhase||!half.isPhaseTwo()),"half HP remains alive");
            int nextHit=half.getAcceptedHits();
            for(int i=0;i<250&&half.getAcceptedHits()==nextHit;i++)half.tick(0,false);
            check(half.getAcceptedHits()==nextHit+1,"next allied hit arrives");
            check(hullPhase?half.isWon():half.isPhaseTwo(),"half damage can finish shield or hull");
            check(hullPhase?half.getExactHull()==0:half.getExactShield()==0,"no negative HP");
        }
        // A sustained beam destroys a deployed ally.
        f=fight();collect(f,PowerUp.SUPPORT);advance(f,72);f.setPlayerX(1);
        SuperweaponFight.Ally center=f.getAllies().get(1);
        check(f.trigger(Attack.MEGA_LASER),"laser starts with allies");advance(f,168);
        check(center.getLives()==0&&!f.getAllies().contains(center),"mega beam destroys center ally");
        // A bomb can destroy a deployed ally.
        f=fight();collect(f,PowerUp.SUPPORT);advance(f,72);a=f.getAllies().get(0);
        check(f.trigger(Attack.BOMB),"bomb starts with allies");
        SuperweaponFight.Bomb bomb=f.getBombs().get(0);bomb.x=a.x;bomb.y=a.y-16;
        advance(f,40);check(a.getLives()==0&&!f.getAllies().contains(a),"bomb destroys ally");
        // Beam and bomb protection also apply before arrival finishes.
        f=fight();check(f.trigger(Attack.MEGA_LASER),"beam charge before arrival");collect(f,PowerUp.SUPPORT);
        int untilBeam=120-f.getFrame()+12;check(untilBeam>0&&untilBeam<72,"beam reaches during arrival");advance(f,untilBeam);
        check(f.getAllies().stream().allMatch(ally->ally.isArriving()&&ally.getLives()==1),"arriving allies ignore mega beam");
        f=fight();collect(f,PowerUp.SUPPORT);advance(f,36);a=f.getAllies().get(0);
        check(f.trigger(Attack.BOMB),"bomb during arrival");bomb=f.getBombs().get(0);bomb.x=a.x;bomb.y=a.y-2;
        advance(f,1);check(a.getLives()==1&&a.isArriving(),"arriving ally ignores bomb");
        // Missed drops land, stay collectible, and expire without activating.
        f=fight();check(f.dropForDeveloper(PowerUp.SPEED,24),"missable drop");
        double floor=f.getPlayerY()+SuperweaponFight.PLAYER_HEIGHT-9;
        while(f.getPickup()!=null && f.getPickup().y<floor)f.tick(0,false);
        check(f.getPickup()!=null&&f.getPickup().y==floor,"pickup lands at floor");
        advance(f,SuperweaponFight.PICKUP_GROUND_FRAMES-1);
        check(f.getPickup()!=null&&f.getPickup().y==floor&&!f.isPowerActive(PowerUp.SPEED),"pickup waits eight seconds");
        advance(f,1);check(f.getPickup()==null&&!f.isPowerActive(PowerUp.SPEED),"missed drop expires without activating");
        for(PowerUp type:PowerUp.values()){
            f=fight();check(f.dropForDeveloper(type,24),"drop "+type);
            while(f.getPickup()!=null && f.getPickup().y<floor)f.tick(0,false);
            advance(f,120);f.setPlayerX(11);f.tick(0,false);
            check(f.getPickup()==null&&f.isPowerActive(type),"late floor pickup "+type);
            if(type!=PowerUp.SUPPORT)check(f.getPowerFramesRemaining(type)==type.duration,"full duration after landing");
        }
        f=fight();collect(f,PowerUp.PENETRATION);f.defeatForDeveloper();check(f.isWon()&&!f.isPowerActive(PowerUp.PENETRATION),"victory clears powers");
        f=new SuperweaponFight(448,520,true,105);advance(f,359);check(f.getPickup()==null,"no early drop");advance(f,1);check(f.getPickup()!=null,"automatic drop starts at 6 sec");
        BufferedImage im=new BufferedImage(448,520,BufferedImage.TYPE_INT_ARGB);Graphics2D g=im.createGraphics();f.draw(g);g.dispose();
        check(im.getRGB((int)f.getPickup().x,(int)f.getPickup().y)!=0,"pickup rendered");
        System.out.println("SuperweaponPowerUpTest passed: "+checks+" checks");
    }
}
