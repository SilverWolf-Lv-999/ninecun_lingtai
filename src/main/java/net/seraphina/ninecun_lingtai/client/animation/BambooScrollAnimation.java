package net.seraphina.ninecun_lingtai.client.animation;

public final class BambooScrollAnimation {
    private final long startedAt;
    private final double openDuration;
    private final double cameraDuration;
    private long closingAt = -1L;
    private float closingOpen;
    private float closingCamera;

    public BambooScrollAnimation(long startedAt, double openDuration, double cameraDuration) {
        this.startedAt = startedAt;
        this.openDuration = openDuration;
        this.cameraDuration = cameraDuration;
    }

    public Frame sample(long now) {
        double elapsed = Math.max(0L, now - (this.closingAt < 0L ? this.startedAt : this.closingAt));
        if (this.closingAt < 0L) {
            float camera = this.cameraDuration == 0.0D ? 1.0F : clamp(elapsed / this.cameraDuration);
            return new Frame(camera, clamp((elapsed - this.cameraDuration) / this.openDuration), false, false);
        }
        double foldDuration = this.openDuration * 0.7D;
        float open = clamp(this.closingOpen - elapsed / foldDuration);
        float camera = this.cameraDuration == 0.0D ? 1.0F
                : clamp(this.closingCamera - Math.max(0.0D, elapsed - this.closingOpen * foldDuration) / this.cameraDuration);
        return new Frame(camera, open, true, open == 0.0F && (this.cameraDuration == 0.0D || camera == 0.0F));
    }

    public void close(long now) {
        if (this.closingAt >= 0L) {
            return;
        }
        Frame frame = this.sample(now);
        this.closingOpen = frame.open();
        this.closingCamera = frame.camera();
        this.closingAt = now;
    }

    private static float clamp(double value) {
        return (float) Math.max(0.0D, Math.min(1.0D, value));
    }

    public record Frame(float camera, float open, boolean closing, boolean finished) {
    }
}
