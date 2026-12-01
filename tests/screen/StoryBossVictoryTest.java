package screen;

/** Headless timeline checks for the two new boss exits. */
public final class StoryBossVictoryTest {
    private static int checks;
    private static void check(boolean ok,String msg) { checks++; if(!ok)throw new AssertionError(msg); }
    public static void main(String[] args) {
        StoryBossVictory queen=new StoryBossVictory(20,448,520,180,110,220,475,1000);
        check(queen.player(0).y==475,"hold during explosion");
        check(queen.player(1200).y<475,"accelerate forward");
        check(queen.player(3100).y<0,"leave screen before fade");
        check(queen.fade(3100)==0 && queen.fade(3700)==255,"queen fade");
        check(!queen.isFinished(4699)&&queen.isFinished(4700),"wait for whole exit");
        queen.resumeAfterPause(500);
        check(!queen.isFinished(4700)&&queen.isFinished(5200),"pause freezes timeline");
        StoryBossVictory fleet=new StoryBossVictory(30,448,520,180,110,200,475,1000);
        for(int i=0;i<10;i++) {
            check(i<5?fleet.enemy(i,900).x<0:fleet.enemy(i,900).x>448,"offscreen approach");
            check(i<5?fleet.enemy(i,2350).x<224:fleet.enemy(i,2350).x>224,"surround both sides");
            check(fleet.enemy(i,2350).y>=8 && fleet.enemy(i,2350).y<=512,
                    "formation fully visible at bottom-edge start");
            check(fleet.enemy(i,4100).y>fleet.player(4100).y,"pursuers behind ship");
            check(fleet.enemy(i,2600).distance(fleet.enemy(i,2599))<1,"continuous formation handoff");
        }
        check(fleet.enemy(0,2350).y != fleet.enemy(5,2350).y, "staggered flanks");
        check(fleet.player(2350).y <= 415, "leave space for the fleet");
        check(fleet.player(4100).x==180&&fleet.player(4100).y==110,"pass destroyed boss center");
        check(fleet.player(5050).y<0,"player escapes");
        check(fleet.fade(5400)==0&&fleet.fade(6100)==255,"chase fade");
        check(!fleet.isFinished(7099)&&fleet.isFinished(7100),"no early story progression");
        System.out.println("StoryBossVictoryTest: "+checks+" checks passed");
    }
}
