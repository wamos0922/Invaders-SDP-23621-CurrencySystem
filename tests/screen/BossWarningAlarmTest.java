package screen;

/** Headless warning audio lifecycle regression checks. */
public final class BossWarningAlarmTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        int[] calls = new int[2];
        BossWarningAlarm alarm = new BossWarningAlarm(() -> calls[0]++, () -> calls[1]++);
        alarm.setActive(false);
        check(calls[0] == 0 && calls[1] == 0, "silent before warning");
        alarm.setActive(true);
        check(calls[0] == 1 && calls[1] == 0, "play once on entry");
        for (int i = 0; i < 180; i++) alarm.setActive(true);
        check(calls[0] == 1, "never restart every frame");
        alarm.setActive(false);
        check(calls[1] == 1, "stop at warning end or pause");
        alarm.setActive(false);
        check(calls[1] == 1, "repeated cleanup is safe");
        alarm.setActive(true);
        check(calls[0] == 2, "resume or new boss warning plays again");
        alarm.setActive(false);
        check(calls[1] == 2, "stop on quit, restart, or mute");
        for (int level : new int[] {10, 20, 30, 40}) {
            String warning = "WARNING: BOSS INCOMING" + (level == 40 ? "\nDON'T DRAG THIS FIGHT" : "");
            check(BossWarningOverlay.isIncoming(true, level, warning), "Story boss " + level);
            check(!BossWarningOverlay.isIncoming(false, level, warning), "other modes excluded");
            check(!BossWarningOverlay.isIncoming(true, level, "DESTROY THE REPAIR DRONES"), "no alarm for attack hints");
        }
        System.out.println("BossWarningAlarmTest: " + checks + " checks passed");
    }
}
