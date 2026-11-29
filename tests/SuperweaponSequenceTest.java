import screen.SuperweaponSequence;
import screen.SuperweaponSequence.Phase;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

/** Regression tests for the actual player-confirmed Level 40 cinematic. */
public final class SuperweaponSequenceTest {
    private static int checks;
    private static void check(boolean ok, String msg){ checks++; if(!ok) throw new AssertionError(msg); }
    private static void advance(SuperweaponSequence s,int frames,boolean confirm){
        for(int i=0;i<frames;i++)s.tick(0,false,confirm);
    }
    private static int[] render(SuperweaponSequence s){
        BufferedImage im=new BufferedImage(448,520,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();
        try{s.drawWorld(g);}finally{g.dispose();}
        return im.getRGB(0,0,448,520,null,0,448);
    }
    public static void main(String[] args) {
        SuperweaponSequence s = new SuperweaponSequence(448,520,true,105L,2,101,152,100);
        check(s.getPhase()==Phase.INTRO,"starts in intro");
        check(s.getFight().getRealLives()==2 && s.getFight().getPlayerX()==101,"retains story lives and position");
        advance(s,SuperweaponSequence.DISASSEMBLY_LENGTH-1,true);
        check(s.getPhase()==Phase.INTRO,"still disassembling before boundary");
        s.tick(0,true,true);
        check(s.isWaitingForConfirmation(),"disassembly enters waiting, not fight");
        int waitingFrame=s.getFrame();int[] wreck=render(s);
        check(Arrays.stream(wreck).anyMatch(pixel->(pixel>>>24)!=0),"wreck is actually visible");
        advance(s,600,true);
        check(s.isWaitingForConfirmation()&&s.getFrame()==waitingFrame,"held Space cannot bypass wait");
        check(Arrays.equals(wreck,render(s)),"waiting wreck stays frozen");
        check(s.getFight().getFrame()==0,"combat clock not running");
        s.tick(0,false,false);
        advance(s,300,false);
        check(s.isWaitingForConfirmation(),"release alone never resumes");
        s.requireConfirmationRelease();
        s.tick(0,false,true);
        check(s.isWaitingForConfirmation(),"pause menu confirmation cannot resume cinematic");
        s.tick(0,false,false);
        s.tick(0,false,true);
        check(s.getPhase()==Phase.ASSEMBLY&&s.getPhaseFrame()==0,"fresh confirmation starts assembly");
        advance(s,SuperweaponSequence.ASSEMBLY_LENGTH-1,true);
        check(s.getPhase()==Phase.ASSEMBLY&&s.getFight().getFrame()==0,"no combat during assembly");
        s.tick(0,true,true);
        check(s.isFightActive()&&s.getFight().getFrame()==0,"fight begins after assembly");
        s.getFight().skipShield();
        for(int i=0;i<36;i++)check(s.getFight().hitBoss(224,200),"hull hit "+i);
        s.tick(0,false);
        check(s.getPhase()==Phase.OUTRO&&!s.isFinished(),"outro begins after win");
        advance(s,229,false);
        check(!s.isFinished(),"no completion before destruction finishes");
        s.tick(0,false);
        check(s.isFinished(),"sequence finishes after destruction");
        s=new SuperweaponSequence(448,520,true,7L);
        s.skipIntro();
        check(s.isFightActive(),"debug skip intro works");
        s.getFight().defeatForDeveloper();s.tick(0,false);
        check(s.getPhase()==Phase.OUTRO,"debug defeat enters outro");
        s.skipOutro();
        check(s.isFinished(),"debug skip outro works");
        System.out.println("SuperweaponSequenceTest passed: "+checks+" checks");
    }
}
