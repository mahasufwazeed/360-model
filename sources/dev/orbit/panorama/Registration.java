package dev.orbit.panorama;

import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
final class Registration {
    Registration() {
    }

    static final class Frame {
        final int h;
        final float[] initial;
        final ArrayList<Frame> neighbors = new ArrayList<>();
        final float[] pixels;
        float[] pose;
        final int w;

        Frame(int i, int i2, float[] fArr, float[] fArr2) {
            this.w = i;
            this.h = i2;
            this.pixels = fArr;
            this.initial = fArr2;
            this.pose = (float[]) fArr2.clone();
        }

        double sample(double d, double d2) {
            int i = (int) d;
            int i2 = (int) d2;
            int i3 = (i2 * this.w) + i;
            double d3 = d - i;
            double d4 = d2 - i2;
            double d5 = 1.0d - d3;
            float[] fArr = this.pixels;
            return ((1.0d - d4) * ((fArr[i3] * d5) + (fArr[i3 + 1] * d3))) + (d4 * ((d5 * fArr[i3 + this.w]) + (d3 * fArr[i3 + this.w + 1])));
        }
    }

    static float[] rotate(float[] fArr, int i, double d) {
        int i2 = (i + 1) % 3;
        int i3 = (i + 2) % 3;
        float[] fArr2 = (float[]) fArr.clone();
        double cos = Math.cos(d);
        double sin = Math.sin(d);
        for (int i4 = 0; i4 < 3; i4++) {
            int r6 = (i2 * 3) + i4;
            int r9 = (i3 * 3) + i4;
            fArr2[r6] = (float) ((fArr[r6] * cos) - (fArr[r9] * sin));
            fArr2[r9] = (float) ((fArr[r6] * sin) + (fArr[r9] * cos));
        }
        return fArr2;
    }

    private static double cost(Frame frame, float[] fArr, double d) {
        int i;
        int i2;
        double d2;
        double d3;
        int i3;
        double d4 = frame.w * d;
        Iterator<Frame> it = frame.neighbors.iterator();
        int i4 = 0;
        double d5 = 0.0d;
        while (it.hasNext()) {
            Frame next = it.next();
            float[] fArr2 = next.pose;
            double[] dArr = new double[9];
            int i5 = 0;
            while (true) {
                i = 3;
                if (i5 >= 3) {
                    break;
                }
                double d6 = d4;
                Iterator<Frame> it2 = it;
                for (int i6 = 0; i6 < 3; i6++) {
                    for (int i7 = 0; i7 < 3; i7++) {
                        int i8 = (i5 * 3) + i6;
                        int i9 = i7 * 3;
                        dArr[i8] = dArr[i8] + (fArr2[i9 + i5] * fArr[i9 + i6]);
                    }
                }
                i5++;
                it = it2;
                d4 = d6;
            }
            double d7 = next.w * d;
            for (int i10 = 3; i10 < frame.h - i; i10 += 7) {
                int i11 = i;
                while (i11 < frame.w - i) {
                    int i12 = (frame.w * i10) + i11;
                    Iterator<Frame> it3 = it;
                    if (Math.abs(frame.pixels[i12 + 2] - frame.pixels[i12 - 2]) + Math.abs(frame.pixels[(frame.w * 2) + i12] - frame.pixels[i12 - (frame.w * 2)]) < 12.0f) {
                        d3 = d4;
                        i3 = i4;
                        d2 = d5;
                        i2 = i11;
                    } else {
                        i2 = i11;
                        double d8 = ((i11 + 0.5d) - (frame.w * 0.5d)) / d4;
                        int i13 = i4;
                        d2 = d5;
                        double d9 = (((frame.h * 0.5d) - i10) - 0.5d) / d4;
                        double d10 = (dArr[8] - (dArr[6] * d8)) - (dArr[7] * d9);
                        if (d10 < 0.3d) {
                            d3 = d4;
                            i3 = i13;
                        } else {
                            d3 = d4;
                            double d11 = ((((((dArr[0] * d8) + (dArr[1] * d9)) - dArr[2]) * d7) / d10) + (next.w * 0.5d)) - 0.5d;
                            i3 = i13;
                            double d12 = ((next.h * 0.5d) - 0.5d) - (((((dArr[3] * d8) + (dArr[4] * d9)) - dArr[5]) * d7) / d10);
                            if (d11 >= 1.0d && d11 < next.w - 2 && d12 >= 1.0d && d12 < next.h - 2) {
                                d5 = d2 + Math.min(36.0d, Math.abs(frame.pixels[i12] - next.sample(d11, d12)));
                                i4 = i3 + 1;
                                i11 = i2 + 7;
                                it = it3;
                                d4 = d3;
                                i = 3;
                            }
                        }
                    }
                    d5 = d2;
                    i4 = i3;
                    i11 = i2 + 7;
                    it = it3;
                    d4 = d3;
                    i = 3;
                }
            }
        }
        if (i4 < 28) {
            return 1000.0d;
        }
        double d13 = 0.0d;
        for (int i14 = 0; i14 < 9; i14++) {
            d13 += Math.pow(fArr[i14] - frame.initial[i14], 2.0d);
        }
        return (d5 / i4) + (d13 * 35.0d);
    }

    static double align(Frame[] frameArr, double d) {
        int i;
        int i2;
        double tan = 0.5d / Math.tan(Math.toRadians(d / 2.0d));
        int length = frameArr.length;
        int i3 = 0;
        int i4 = 0;
        while (true) {
            i = 2;
            if (i4 >= length) {
                break;
            }
            double d2 = tan;
            int i5 = i4;
            Frame frame = frameArr[i5];
            for (Frame frame2 : frameArr) {
                if (frame != frame2 && (frame.pose[2] * frame2.pose[2]) + (frame.pose[5] * frame2.pose[5]) + (frame.pose[8] * frame2.pose[8]) > 0.4d) {
                    frame.neighbors.add(frame2);
                }
            }
            i4 = i5 + 1;
            tan = d2;
            i3 = 0;
        }
        double[] dArr = {2.0d, 1.0d, 0.5d, 0.25d, 0.125d};
        int i6 = i3;
        double d3 = tan;
        for (int i7 = dArr.length; i6 < i7; i7 = dArr.length) {
            double d4 = dArr[i6];
            int i8 = 1;
            int i9 = 1;
            while (true) {
                i2 = 3;
                if (i9 >= frameArr.length) {
                    break;
                }
                double d5 = tan;
                int i10 = i9;
                Frame frame3 = frameArr[i10];
                double cost = cost(frame3, frame3.pose, d3);
                int i11 = 0;
                while (i11 < 3) {
                    float[] fArr = frame3.pose;
                    int[] iArr = {-1, i8};
                    int i12 = 0;
                    while (i12 < i) {
                        double[] dArr2 = dArr;
                        int i13 = i6;
                        float[] rotate = rotate(fArr, i11, Math.toRadians(iArr[i12] * d4));
                        double cost2 = cost(frame3, rotate, d3);
                        if (cost2 + 0.02d < cost) {
                            frame3.pose = rotate;
                            cost = cost2;
                        }
                        i12++;
                        dArr = dArr2;
                        i6 = i13;
                        i = 2;
                    }
                    i11++;
                    i8 = 1;
                }
                i9 = i10 + 1;
                tan = d5;
                i3 = 0;
            }
            double[] dArr3 = new double[3];
            dArr3[i3] = 1.0d;
            double d6 = d4 * 0.012d;
            dArr3[i8] = 1.0d - d6;
            dArr3[i] = d6 + 1.0d;
            int i14 = i3;
            double d7 = d3;
            double d8 = Double.POSITIVE_INFINITY;
            while (i14 < i2) {
                double d9 = dArr3[i14] * d3;
                int length2 = frameArr.length;
                double d10 = 0.0d;
                int i15 = i3;
                while (i15 < length2) {
                    int i16 = i15;
                    Frame frame4 = frameArr[i16];
                    d10 += cost(frame4, frame4.pose, d9);
                    i15 = i16 + 1;
                    dArr3 = dArr3;
                    tan = tan;
                }
                double[] dArr4 = dArr3;
                double d11 = tan;
                double length3 = d10 + (frameArr.length * 25 * Math.pow((d9 / tan) - 1.0d, 2.0d));
                if (length3 < d8) {
                    d7 = d9;
                    d8 = length3;
                }
                i14++;
                dArr3 = dArr4;
                tan = d11;
                i2 = 3;
                i3 = 0;
            }
            i6++;
            d3 = d7;
        }
        return d3;
    }
}
