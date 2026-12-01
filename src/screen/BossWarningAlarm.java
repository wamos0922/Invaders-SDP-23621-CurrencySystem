package screen;

/** Starts the alarm on warning entry and stops it on warning exit. */
final class BossWarningAlarm {
    private final Runnable play;
    private final Runnable stop;
    private boolean active;

    BossWarningAlarm(Runnable play, Runnable stop) {
        this.play = play;
        this.stop = stop;
    }

    void setActive(boolean visible) {
        if (active == visible) return;
        active = visible;
        if (visible) play.run();
        else stop.run();
    }
}
