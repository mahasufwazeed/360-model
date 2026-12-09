package dev.orbit.panorama;

/* loaded from: classes.dex */
final class SteadyHold {
    private final float[] anchor = new float[9];
    private long last;
    private long start;

    SteadyHold() {
    }

    void clear() {
        this.last = 0L;
        this.start = 0L;
    }

    static double angle(float[] fArr, float[] fArr2) {
        double d = 0.0d;
        for (int i = 0; i < 9; i++) {
            d += fArr[i] * fArr2[i];
        }
        return Math.toDegrees(Math.acos(Math.max(-1.0d, Math.min(1.0d, (d - 1.0d) * 0.5d))));
    }

    void update(float[] fArr, long j, boolean z) {
        if (!z) {
            clear();
            return;
        }
        if (this.start == 0 || j - this.last > 200 || angle(this.anchor, fArr) > 0.8d) {
            System.arraycopy(fArr, 0, this.anchor, 0, 9);
            this.start = j;
        }
        this.last = j;
    }

    float progress(long j) {
        if (this.start != 0) {
            if (j - this.last <= 150) {
                return Math.min(1.0f, (this.last - this.start) / 650.0f);
            }
        }
        return 0.0f;
    }

    boolean ready(long j) {
        long j2 = this.start;
        if (j2 == 0) {
            return false;
        }
        long j3 = this.last;
        return j3 - j2 >= 650 && j - j3 <= 150;
    }
}
