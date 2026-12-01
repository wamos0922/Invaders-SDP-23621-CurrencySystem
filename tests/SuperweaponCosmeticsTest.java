import entity.SuperweaponFight;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicInteger;

/** Visual regression for the imported player projectile and drone death event. */
public final class SuperweaponCosmeticsTest {
    private static int checks;
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    private static BufferedImage render(SuperweaponFight f){
        BufferedImage image=new BufferedImage(448,520,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();f.draw(g);g.dispose();return image;
    }
    private static SuperweaponFight fight(){
        SuperweaponFight f=new SuperweaponFight(448,520,true,101L);
        f.setAutomatic(false);f.setAutomaticPickups(false);return f;
    }
    public static void main(String[] args){
        SuperweaponFight f=fight();
        f.addPlayerProjectile(224,400,0,-6,6,10);
        BufferedImage off=render(f);
        f.setCometTrailEnabled(true);
        BufferedImage on=render(f);
        check(off.getRGB(224,412)!=on.getRGB(224,412),"equipped trail renders behind player bullet");
        check(off.getRGB(224,400)==on.getRGB(224,400),"bullet core stays unchanged");
        f.setCometTrailEnabled(false);
        check(render(f).getRGB(224,412)==off.getRGB(224,412),"disabling trail removes it");
        check(f.getFrame()==0 && f.getShield()==22,"rendering does not advance combat");
        f=fight();f.skipShield();
        check(f.trigger(SuperweaponFight.Attack.DRONES),"deploy drones");
        f.setEnemiesFrozen(true);
        SuperweaponFight.Drone target=f.getDrones().get(0);
        AtomicInteger killed=new AtomicInteger();
        SuperweaponFight model=f;
        f.setDroneDestroyedListener(d->{
            check(d==target,"event reports destroyed drone");
            check(!model.getDrones().contains(d),"event follows removal");
            killed.incrementAndGet();
        });
        f.addPlayerProjectile(target.x,target.y+6,0,-6,6,10);
        f.tick(0,false);
        check(killed.get()==1 && f.getDefeatedDrones()==1,"one event per kill");
        f.tick(0,false);check(killed.get()==1,"no repeat event");
        System.out.println("SuperweaponCosmeticsTest: "+checks+" checks passed");
    }
}
