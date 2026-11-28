import screen.SuperweaponSequence;

public final class SuperweaponSequenceTest {
    private static int checks;
    private static void check(boolean ok, String msg){ checks++; if(!ok) throw new AssertionError(msg); }

    public static void main(String[] args) {
        SuperweaponSequence s = new SuperweaponSequence(448, 520, true, 105L);
        check(s.getPhase() == SuperweaponSequence.Phase.INTRO, "starts in intro");
        for (int i = 0; i < 189; i++) s.tick(0, false);
        check(s.getPhase() == SuperweaponSequence.Phase.INTRO, "still intro before end");
        s.tick(0, false);
        check(s.getPhase() == SuperweaponSequence.Phase.FIGHT, "enters fight after intro");
        check(s.isFightActive(), "fight active");
        s.getFight().skipShield();
        for (int i = 0; i < 36; i++) check(s.getFight().hitBoss(224, 200), "hull hit " + i);
        s.tick(0, false);
        check(s.getPhase() == SuperweaponSequence.Phase.OUTRO, "outro begins after win");
        for (int i = 0; i < 230; i++) s.tick(0, false);
        check(s.isFinished(), "sequence finishes");

        s = new SuperweaponSequence(448, 520, true, 7L);
        s.skipIntro();
        check(s.getPhase() == SuperweaponSequence.Phase.FIGHT, "skip intro works");
        s.getFight().skipShield();
        for (int i = 0; i < 36; i++) s.getFight().hitBoss(224, 200);
        s.tick(0, false);
        check(s.getPhase() == SuperweaponSequence.Phase.OUTRO, "outro reachable");
        s.skipOutro();
        check(s.isFinished(), "skip outro works");

        System.out.println("SuperweaponSequenceTest passed: " + checks + " checks");
    }
}
