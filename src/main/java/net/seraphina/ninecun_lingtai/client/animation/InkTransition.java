package net.seraphina.ninecun_lingtai.client.animation;

public final class InkTransition {
    private int phase;
    private long startedAt;
    private long duration;
    private boolean midpointPassed;

    public InkTransition(long now, double durationScale) {
        this.start(1, now, durationScale);
    }

    public void start(int phase, long now, double durationScale) {
        this.phase = phase;
        this.startedAt = now;
        this.duration = Math.max(1L, Math.round((phase == 1 ? 700L : phase == 2 ? 560L : 480L) * durationScale));
        this.midpointPassed = false;
    }

    public float progress(long now) {
        return Math.max(0.0F, Math.min(1.0F, (now - this.startedAt) / (float) this.duration));
    }

    public boolean crossMidpoint(long now) {
        if (this.phase != 2 || this.midpointPassed || this.progress(now) < 0.5F) {
            return false;
        }
        this.midpointPassed = true;
        return true;
    }

    public boolean finish(long now) {
        if (this.phase == 0 || this.progress(now) < 1.0F) {
            return false;
        }
        this.phase = 0;
        return true;
    }

    public int phase() {
        return this.phase;
    }
}
