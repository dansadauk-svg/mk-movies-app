package ng.com.mkmovies.app;

/** Only ask once per available version per day. A newer release can prompt immediately. */
final class UpdatePolicy {
    static final long ONE_DAY = 24L * 60 * 60 * 1000;

    static boolean offer(int installed, int available, int lastOffered, long lastTime, long now) {
        if (available <= installed) return false;
        return available != lastOffered || lastTime <= 0 || now < lastTime || now - lastTime >= ONE_DAY;
    }

    private UpdatePolicy() {}
}
