package net.seraphina.ninecun_lingtai.common.cultivation;

import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility;
import net.seraphina.ninecun_lingtai.utility.QiGuidingLayoutUtility.Point;

public final class QiGuidingSession {
    public final long seed;
    public final int completedCycles;
    public final Point[] motes;
    public final Point[] circuit;
    public final int[] collected = new int[10];
    public int collectedCount;
    public int nextNode;
    public boolean holding;
    public Point cursor;
    private long collectedMask;
    private Point guidedCursor;

    public QiGuidingSession(long seed, int completedCycles) {
        this.seed = seed;
        this.completedCycles = completedCycles;
        this.motes = QiGuidingLayoutUtility.motes(seed);
        this.circuit = QiGuidingLayoutUtility.circuit(completedCycles);
    }

    public boolean move(float x, float y, boolean down) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || Math.abs(x) > 1.4F || Math.abs(y) > 1.1F) {
            this.holding = false;
            return false;
        }
        Point point = new Point(x, y);
        Point previous = this.holding && this.cursor != null ? this.cursor : point;
        this.cursor = point;
        this.holding = down;
        if (!down) {
            if (this.collectedCount < 10) {
                this.collectedCount = 0;
                this.collectedMask = 0L;
            }
            return false;
        }
        if (this.collectedCount < 10) {
            for (int n = 0; n < 10 && this.collectedCount < 10; n++) {
                int nearest = -1;
                double distance = Double.MAX_VALUE;
                for (int i = 0; i < this.motes.length; i++) {
                    if ((this.collectedMask & (1L << i)) == 0L
                            && QiGuidingLayoutUtility.segmentDistanceSquared(this.motes[i], previous, point) < 0.0016D
                            && this.motes[i].distanceSquared(previous) < distance) {
                        nearest = i;
                        distance = this.motes[i].distanceSquared(previous);
                    }
                }
                if (nearest < 0) {
                    break;
                }
                this.collected[this.collectedCount++] = nearest;
                this.collectedMask |= 1L << nearest;
            }
            return false;
        }
        if (this.nextNode >= this.circuit.length) {
            return false;
        }
        if (this.nextNode == 0) {
            if (point.distanceSquared(this.circuit[0]) < 0.0016D) {
                this.nextNode = 1;
                this.guidedCursor = point;
            }
            return false;
        }
        Point start = this.circuit[this.nextNode - 1];
        Point target = this.circuit[this.nextNode];
        if (QiGuidingLayoutUtility.segmentDistanceSquared(point, start, target) > 0.0025D
                || this.guidedCursor.distanceSquared(point) > 0.0225D) {
            return false;
        }
        this.guidedCursor = point;
        if (point.distanceSquared(target) < 0.000625D) {
            this.nextNode++;
        }
        return this.nextNode == this.circuit.length;
    }
}
