package dev.orbit.panorama;

/* loaded from: classes.dex */
final class AimGuide {
    boolean aligned;
    double error;
    double right;
    double up;

    AimGuide() {
    }

    void update(float[] fArr, double d, double d2) {
        double radians = Math.toRadians(d);
        double radians2 = Math.toRadians(d2);
        double sin = Math.sin(radians) * Math.cos(radians2);
        double cos = Math.cos(radians) * Math.cos(radians2);
        double sin2 = Math.sin(radians2);
        double d3 = (fArr[0] * sin) + (fArr[3] * cos) + (fArr[6] * sin2);
        this.right = d3;
        double d4 = (fArr[1] * sin) + (fArr[4] * cos) + (fArr[7] * sin2);
        this.up = d4;
        double d5 = -((sin * fArr[2]) + (cos * fArr[5]) + (sin2 * fArr[8]));
        this.error = Math.toDegrees(Math.atan2(Math.hypot(d3, d4), d5));
        if (d5 < 0.0d && Math.hypot(this.right, this.up) < 0.05d) {
            this.right = 1.0d;
            this.up = 0.0d;
        }
        double d6 = Math.abs(d2) == 90.0d ? 5 : 3;
        double d7 = this.error;
        if (this.aligned) {
            d6 += 1.0d;
        }
        this.aligned = d7 < d6;
    }

    String direction() {
        return Math.abs(this.up) > Math.abs(this.right) ? this.up > 0.0d ? "Tilt up" : "Tilt down" : this.right > 0.0d ? "Turn right" : "Turn left";
    }
}
