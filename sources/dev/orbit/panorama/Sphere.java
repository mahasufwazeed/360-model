package dev.orbit.panorama;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import dev.orbit.panorama.Registration;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;

/* loaded from: classes.dex */
final class Sphere {
    static final int SIZE = 2160;
    static final int W = 4320;
    final File dir;
    final double fov;
    final ArrayList<Point> points = new ArrayList<>();

    interface Progress {
        void update(int i);
    }

    static final class Point {
        boolean done;
        final double pitch;
        final double yaw;

        Point(double d, double d2) {
            this.yaw = d;
            this.pitch = d2;
        }
    }

    static final class Small {
        final double focal;
        final int h;
        final float[] pose;
        final int[] px;
        final int w;

        Small(int i, int i2, int[] iArr, float[] fArr, double d) {
            this.w = i;
            this.h = i2;
            this.px = iArr;
            this.pose = fArr;
            this.focal = d;
        }
    }

    Sphere(File file, double d, double d2, double d3) {
        double d4 = d2;
        this.dir = file;
        this.fov = d4;
        double d5 = 90.0d;
        int max = Math.max(2, (int) Math.ceil(90.0d / (0.6d * d3)));
        int i = 0;
        while (i < max) {
            double d6 = (i * d5) / max;
            double d7 = 360.0d;
            int max2 = Math.max(3, (int) Math.ceil((Math.cos(Math.toRadians(d6)) * 360.0d) / (0.62d * d4)));
            int i2 = 1;
            while (true) {
                if (i2 >= (i == 0 ? 1 : -1)) {
                    int i3 = 0;
                    while (i3 < max2) {
                        double d8 = d7;
                        this.points.add(new Point(d + ((i3 * d8) / max2), i2 * d6));
                        i3++;
                        d7 = d8;
                    }
                    i2 -= 2;
                }
            }
            i++;
            d4 = d2;
            d5 = 90.0d;
        }
        this.points.add(new Point(d, 90.0d));
        this.points.add(new Point(d, -90.0d));
    }

    static double wrap(double d) {
        return (((d % 360.0d) + 540.0d) % 360.0d) - 180.0d;
    }

    static double distance(Point point, double d, double d2) {
        double radians = Math.toRadians(d2);
        double radians2 = Math.toRadians(point.pitch);
        return Math.toDegrees(Math.acos(Math.min(1.0d, Math.max(-1.0d, (Math.sin(radians) * Math.sin(radians2)) + (Math.cos(radians) * Math.cos(radians2) * Math.cos(Math.toRadians(d - point.yaw)))))));
    }

    int nearest(double d, double d2) {
        int i = -1;
        double d3 = Double.MAX_VALUE;
        for (int i2 = 0; i2 < this.points.size(); i2++) {
            if (!this.points.get(i2).done) {
                double distance = distance(this.points.get(i2), d, d2);
                if (distance < d3) {
                    i = i2;
                    d3 = distance;
                }
            }
        }
        return i;
    }

    void record(int i, byte[] bArr, int i2, float[] fArr) throws IOException {
        FileOutputStream fileOutputStream = new FileOutputStream(new File(this.dir, i + ".shot"));
        try {
            fileOutputStream.write(bArr);
            fileOutputStream.close();
            DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(new File(this.dir, i + ".pose")));
            try {
                dataOutputStream.writeInt(i2);
                for (float f : fArr) {
                    dataOutputStream.writeFloat(f);
                }
            } finally {
                dataOutputStream.close();
            }
        } catch (Throwable th) {
            fileOutputStream.close();
            throw th;
        }
    }

    private int readPose(int i, float[] fArr) throws IOException {
        DataInputStream dataInputStream = new DataInputStream(new FileInputStream(new File(this.dir, i + ".pose")));
        try {
            int readInt = dataInputStream.readInt();
            for (int i2 = 0; i2 < 9; i2++) {
                fArr[i2] = dataInputStream.readFloat();
            }
            return readInt;
        } finally {
            dataInputStream.close();
        }
    }

    private Bitmap decodeShot(int i, int i2) throws IOException {
        File file = new File(this.dir, i + ".shot");
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw new IOException("Unreadable shot");
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > i2) {
            options.inSampleSize *= 2;
        }
        Bitmap decodeFile = BitmapFactory.decodeFile(file.getPath(), options);
        if (decodeFile == null) {
            throw new IOException("Unreadable shot");
        }
        return decodeFile;
    }

    private static int normaliseRotation(int i) {
        int i2 = ((i % 360) + 360) % 360;
        if (i2 < 45 || i2 >= 315) {
            return 0;
        }
        if (i2 < 135) {
            return 90;
        }
        return i2 < 225 ? 180 : 270;
    }

    private static Bitmap rotate(Bitmap bitmap, int i) {
        if (i == 0) {
            return bitmap;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(i);
        Bitmap createBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (createBitmap != bitmap) {
            bitmap.recycle();
        }
        return createBitmap;
    }

    /* JADX WARN: Multi-variable type inference failed */
    void stitch(Progress progress) throws IOException {
        int size = this.points.size();
        Registration.Frame[] frameArr = new Registration.Frame[size];
        int[] iArr = new int[size];
        int[][] iArr2 = new int[size][];
        int[] iArr3 = new int[size];
        int i = 0;
        while (i < size) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IOException();
            }
            float[] fArr = new float[9];
            int normaliseRotation = normaliseRotation(readPose(i, fArr));
            iArr[i] = normaliseRotation;
            Bitmap rotate = rotate(decodeShot(i, 420), normaliseRotation);
            int max = Math.max(2, (rotate.getHeight() * 224) / rotate.getWidth());
            Bitmap createScaledBitmap = Bitmap.createScaledBitmap(rotate, 224, max, true);
            if (createScaledBitmap != rotate) {
                rotate.recycle();
            }
            int i2 = max * 224;
            int[] iArr4 = new int[i2];
            createScaledBitmap.getPixels(iArr4, 0, 224, 0, 0, 224, max);
            createScaledBitmap.recycle();
            float[] fArr2 = new float[i2];
            double d = 0.0d;
            int i3 = 0;
            while (i3 < i2) {
                int i4 = iArr4[i3];
                int[][] iArr5 = iArr2;
                float f = (((i4 >> 16) & 255) * 0.3f) + (((i4 >> 8) & 255) * 0.59f) + ((i4 & 255) * 0.11f);
                fArr2[i3] = f;
                d += f;
                i3++;
                iArr3 = iArr3;
                iArr2 = iArr5;
            }
            int[][] iArr6 = iArr2;
            int[] iArr7 = iArr3;
            double d2 = d / i2;
            int i5 = 0;
            while (i5 < i2) {
                int i6 = i5;
                fArr2[i6] = (float) (fArr2[i5] - d2);
                i5 = i6 + 1;
            }
            frameArr[i] = new Registration.Frame(224, max, fArr2, fArr);
            iArr6[i] = iArr4;
            iArr7[i] = max;
            i++;
            iArr3 = iArr7;
            iArr2 = iArr6;
        }
        int[][] iArr8 = iArr2;
        int[] iArr9 = iArr3;
        progress.update(4);
        double align = Registration.align(frameArr, this.fov);
        float[][] fArr3 = new float[size][];
        Small[] smallArr = new Small[size];
        for (int i7 = 0; i7 < size; i7++) {
            fArr3[i7] = frameArr[i7].pose;
            smallArr[i7] = new Small(224, iArr9[i7], iArr8[i7], fArr3[i7], align * 224.0d);
        }
        double radians = Math.toRadians(this.points.get(0).yaw);
        Object[] objArr = true;
        double[] dArr = new double[W];
        double[] dArr2 = new double[W];
        int i8 = 0;
        while (i8 < W) {
            Object[] objArr2 = objArr;
            double d3 = ((((i8 + 0.5d) / 4320.0d) - 0.5d) * 2.0d * 3.141592653589793d) + radians;
            dArr[i8] = Math.cos(d3);
            dArr2[i8] = Math.sin(d3);
            i8++;
            objArr = objArr2;
        }
        Object[] objArr3 = objArr;
        double[][] solveGains = solveGains(smallArr, radians, 240, 120);
        progress.update(8);
        byte[][] bArr = new byte[size][];
        byte[][] bArr2 = new byte[size][];
        byte[][] bArr3 = new byte[size][];
        for (int i9 = 0; i9 < size; i9++) {
            bArr[i9] = makeLut(solveGains[i9][0]);
            bArr2[i9] = makeLut(solveGains[i9][objArr3 == true ? 1 : 0]);
            bArr3[i9] = makeLut(solveGains[i9][2]);
        }
        for (int i10 = 0; i10 < 4; i10++) {
            renderStrip(i10 % 2, i10 / 2, fArr3, iArr, align, dArr, dArr2, bArr, bArr2, bArr3, progress, i10, size);
        }
        progress.update(100);
        for (int i11 = 0; i11 < size; i11++) {
            new File(this.dir, i11 + ".shot").delete();
            new File(this.dir, i11 + ".pose").delete();
        }
    }

    private static double[][] solveGains(Small[] smallArr, double d, int i, int i2) {
        double d2;
        double d3;
        int i3;
        double d4;
        double d5;
        double[] dArr;
        double[] dArr2;
        double[] dArr3;
        double[] dArr4;
        char c;
        double[][] dArr5;
        double pow;
        Small[] smallArr2 = smallArr;
        int i4 = i;
        int i5 = i2;
        int length = smallArr2.length;
        char c2 = 2;
        boolean z = true;
        char c3 = 3;
        int i6 = 0;
        double[][] dArr6 = (double[][]) Array.newInstance((Class<?>) Double.TYPE, length, 3);
        for (int i7 = 0; i7 < length; i7++) {
            dArr6[i7][0] = 1.0d;
            dArr6[i7][1] = 1.0d;
            dArr6[i7][2] = 1.0d;
        }
        double[] dArr7 = new double[256];
        int i8 = 0;
        while (i8 < 256) {
            double d6 = i8 / 255.0d;
            if (d6 <= 0.04045d) {
                pow = d6 / 12.92d;
                c = c2;
                dArr5 = dArr6;
            } else {
                c = c2;
                dArr5 = dArr6;
                pow = Math.pow((d6 + 0.055d) / 1.055d, 2.4d);
            }
            dArr7[i8] = pow;
            i8++;
            c2 = c;
            dArr6 = dArr5;
        }
        char c4 = c2;
        double[][] dArr8 = dArr6;
        double[] dArr9 = new double[i4];
        double[] dArr10 = new double[i4];
        int i9 = 0;
        while (i9 < i4) {
            boolean z2 = z;
            int i10 = i9;
            double d7 = d + ((((i9 + 0.5d) / i4) - 0.5d) * 2.0d * 3.141592653589793d);
            dArr9[i10] = Math.cos(d7);
            dArr10[i10] = Math.sin(d7);
            i9 = i10 + 1;
            z = z2;
            c3 = c3;
            i6 = i6;
        }
        boolean z3 = z;
        char c5 = c3;
        int i11 = i6;
        int i12 = i4 * i5;
        double[] dArr11 = new double[i12];
        double[] dArr12 = new double[i12];
        double[] dArr13 = new double[i12];
        double[] dArr14 = new double[i12];
        int i13 = i11;
        while (true) {
            char c6 = 4;
            d2 = 0.0d;
            if (i13 >= 4) {
                break;
            }
            Arrays.fill(dArr11, 0.0d);
            Arrays.fill(dArr12, 0.0d);
            Arrays.fill(dArr13, 0.0d);
            Arrays.fill(dArr14, 0.0d);
            int i14 = i11;
            while (i14 < length) {
                Small small = smallArr2[i14];
                double[] dArr15 = dArr8[i14];
                char c7 = c6;
                float[] fArr = small.pose;
                boolean z4 = z3;
                int i15 = i11;
                while (i15 < i5) {
                    double[] dArr16 = dArr9;
                    double[] dArr17 = dArr10;
                    double d8 = (0.5d - ((i15 + 0.5d) / i5)) * 3.141592653589793d;
                    double cos = Math.cos(d8);
                    double sin = Math.sin(d8);
                    int i16 = i15 * i4;
                    int i17 = i11;
                    while (i17 < i4) {
                        double d9 = dArr16[i17] * cos;
                        double d10 = dArr17[i17] * cos;
                        int i18 = i17;
                        double d11 = sin;
                        double d12 = -((fArr[c4] * d9) + (fArr[5] * d10) + (fArr[8] * d11));
                        if (d12 <= 0.08d) {
                            dArr = dArr14;
                            dArr2 = dArr11;
                            dArr3 = dArr12;
                            dArr4 = dArr13;
                        } else {
                            double d13 = ((small.focal * (((fArr[i11] * d9) + (fArr[c5] * d10)) + (fArr[6] * d11))) / d12) + (small.w * 0.5d);
                            dArr = dArr14;
                            dArr2 = dArr11;
                            double d14 = (small.h * 0.5d) - ((small.focal * (((fArr[z4 ? 1 : 0] * d9) + (fArr[c7] * d10)) + (fArr[7] * d11))) / d12);
                            if (d13 < 0.0d || d14 < 0.0d) {
                                dArr3 = dArr12;
                                dArr4 = dArr13;
                            } else {
                                dArr3 = dArr12;
                                dArr4 = dArr13;
                                if (d13 < small.w - 1 && d14 < small.h - 1) {
                                    double min = Math.min(1.0d, Math.min(Math.min(d13, small.w - d13) / small.w, Math.min(d14, small.h - d14) / small.h) * 8.0d) * d12;
                                    if (min > 0.0d) {
                                        int bilinear = bilinear(small.px, small.w, small.h, d13, d14);
                                        int i19 = i16 + i18;
                                        dArr2[i19] = dArr2[i19] + (dArr15[i11] * dArr7[(bilinear >> 16) & 255] * min);
                                        dArr3[i19] = dArr3[i19] + (dArr15[z4 ? 1 : 0] * dArr7[(bilinear >> 8) & 255] * min);
                                        dArr4[i19] = dArr4[i19] + (dArr15[c4] * dArr7[bilinear & 255] * min);
                                        dArr[i19] = dArr[i19] + min;
                                    }
                                }
                            }
                        }
                        i17 = i18 + 1;
                        dArr12 = dArr3;
                        dArr13 = dArr4;
                        sin = d11;
                        dArr11 = dArr2;
                        dArr14 = dArr;
                    }
                    i15++;
                    dArr9 = dArr16;
                    dArr10 = dArr17;
                }
                i14++;
                smallArr2 = smallArr;
                c6 = c7;
                z3 = z4 ? 1 : 0;
            }
            double[] dArr18 = dArr9;
            double[] dArr19 = dArr10;
            double[] dArr20 = dArr14;
            double[] dArr21 = dArr11;
            double[] dArr22 = dArr12;
            double[] dArr23 = dArr13;
            char c8 = c6;
            boolean z5 = z3;
            int i20 = i11;
            while (i20 < length) {
                Small small2 = smallArr[i20];
                double[] dArr24 = dArr8[i20];
                float[] fArr2 = small2.pose;
                double d15 = 0.0d;
                double d16 = 0.0d;
                double d17 = 0.0d;
                double d18 = 0.0d;
                double d19 = 0.0d;
                double d20 = 0.0d;
                int i21 = i11;
                while (i21 < i5) {
                    double[] dArr25 = dArr24;
                    float[] fArr3 = fArr2;
                    double d21 = (0.5d - ((i21 + 0.5d) / i5)) * 3.141592653589793d;
                    double cos2 = Math.cos(d21);
                    double sin2 = Math.sin(d21);
                    int i22 = i21 * i4;
                    int i23 = i20;
                    int i24 = i11;
                    while (i24 < i4) {
                        double d22 = dArr18[i24] * cos2;
                        double d23 = dArr19[i24] * cos2;
                        int i25 = i24;
                        double d24 = -((fArr3[c4] * d22) + (fArr3[5] * d23) + (fArr3[8] * sin2));
                        if (d24 <= 0.08d) {
                            d3 = sin2;
                            i3 = i21;
                            d4 = d15;
                        } else {
                            double d25 = ((small2.focal * (((fArr3[i11] * d22) + (fArr3[c5] * d23)) + (fArr3[6] * sin2))) / d24) + (small2.w * 0.5d);
                            d3 = sin2;
                            double d26 = (small2.h * 0.5d) - ((small2.focal * (((fArr3[z5 ? 1 : 0] * d22) + (fArr3[c8] * d23)) + (fArr3[7] * d3))) / d24);
                            if (d25 < 0.0d || d26 < 0.0d) {
                                i3 = i21;
                                d4 = d15;
                            } else {
                                i3 = i21;
                                d4 = d15;
                                if (d25 < small2.w - 1 && d26 < small2.h - 1) {
                                    int i26 = i22 + i25;
                                    double d27 = dArr20[i26];
                                    if (d27 > 1.0E-4d) {
                                        double min2 = Math.min(1.0d, Math.min(Math.min(d25, small2.w - d25) / small2.w, Math.min(d26, small2.h - d26) / small2.h) * 8.0d) * d24;
                                        if (min2 > 0.0d) {
                                            int bilinear2 = bilinear(small2.px, small2.w, small2.h, d25, d26);
                                            double d28 = dArr21[i26] / d27;
                                            double d29 = dArr22[i26] / d27;
                                            double d30 = dArr23[i26] / d27;
                                            double d31 = dArr25[i11] * dArr7[(bilinear2 >> 16) & 255];
                                            double d32 = dArr25[z5 ? 1 : 0] * dArr7[(bilinear2 >> 8) & 255];
                                            double d33 = dArr25[c4] * dArr7[bilinear2 & 255];
                                            if (d31 > 0.0015d && d28 > 0.0015d) {
                                                d16 += clampD(d28 / d31, 0.6d, 1.6667d) * min2;
                                                d5 = d4 + min2;
                                            } else {
                                                d5 = d4;
                                            }
                                            if (d32 > 0.0015d && d29 > 0.0015d) {
                                                d18 += clampD(d29 / d32, 0.6d, 1.6667d) * min2;
                                                d17 += min2;
                                            }
                                            if (d33 <= 0.0015d || d30 <= 0.0015d) {
                                                d15 = d5;
                                            } else {
                                                d20 += clampD(d30 / d33, 0.6d, 1.6667d) * min2;
                                                d19 += min2;
                                                d15 = d5;
                                            }
                                            i24 = i25 + 1;
                                            i4 = i;
                                            i21 = i3;
                                            sin2 = d3;
                                        }
                                    }
                                }
                            }
                        }
                        d15 = d4;
                        i24 = i25 + 1;
                        i4 = i;
                        i21 = i3;
                        sin2 = d3;
                    }
                    i21++;
                    i4 = i;
                    i5 = i2;
                    dArr24 = dArr25;
                    fArr2 = fArr3;
                    i20 = i23;
                }
                int i27 = i20;
                double[] dArr26 = dArr24;
                if (d15 > 1.0d) {
                    dArr26[i11] = clampD(dArr26[i11] * Math.pow(d16 / d15, 0.6d), 0.35d, 2.8d);
                }
                if (d17 > 1.0d) {
                    dArr26[z5 ? 1 : 0] = clampD(dArr26[z5 ? 1 : 0] * Math.pow(d18 / d17, 0.6d), 0.35d, 2.8d);
                }
                if (d19 > 1.0d) {
                    dArr26[c4] = clampD(dArr26[c4] * Math.pow(d20 / d19, 0.6d), 0.35d, 2.8d);
                }
                i20 = i27 + 1;
                i4 = i;
                i5 = i2;
            }
            i13++;
            smallArr2 = smallArr;
            i4 = i;
            i5 = i2;
            z3 = z5 ? 1 : 0;
            dArr9 = dArr18;
            dArr10 = dArr19;
            dArr12 = dArr22;
            dArr13 = dArr23;
            dArr11 = dArr21;
            dArr14 = dArr20;
        }
        boolean z6 = z3;
        for (int i28 = i11; i28 < length; i28++) {
            d2 += dArr8[i28][i11] + dArr8[i28][z6 ? 1 : 0] + dArr8[i28][c4];
        }
        double d34 = d2 / (length * 3.0d);
        if (d34 > 1.0E-4d) {
            for (int i29 = i11; i29 < length; i29++) {
                double[] dArr27 = dArr8[i29];
                dArr27[i11] = dArr27[i11] / d34;
                double[] dArr28 = dArr8[i29];
                dArr28[z6 ? 1 : 0] = dArr28[z6 ? 1 : 0] / d34;
                double[] dArr29 = dArr8[i29];
                dArr29[c4] = dArr29[c4] / d34;
            }
        }
        return dArr8;
    }

    private static byte[] makeLut(double d) {
        byte[] bArr;
        double pow;
        byte[] bArr2 = new byte[256];
        int i = 0;
        for (int i2 = 256; i < i2; i2 = 256) {
            double d2 = i / 255.0d;
            if (d2 <= 0.04045d) {
                pow = d2 / 12.92d;
                bArr = bArr2;
            } else {
                bArr = bArr2;
                pow = Math.pow((d2 + 0.055d) / 1.055d, 2.4d);
            }
            double d3 = pow * d;
            int round = (int) Math.round((d3 <= 0.0031308d ? d3 * 12.92d : (Math.pow(d3, 0.4166666666666667d) * 1.055d) - 0.055d) * 255.0d);
            if (round < 0) {
                round = 0;
            } else if (round > 255) {
                round = 255;
            }
            bArr[i] = (byte) round;
            i++;
            bArr2 = bArr;
        }
        return bArr2;
    }

    private void renderStrip(int i, int i2, float[][] fArr, int[] iArr, double d, double[] dArr, double[] dArr2, byte[][] bArr, byte[][] bArr2, byte[][] bArr3, Progress progress, int i3, int i4) throws IOException {
        int i5;
        int i6;
        int i7;
        int i8;
        int i9;
        int i10;
        int i11;
        int[] iArr2;
        char c;
        int i12 = i * SIZE;
        int i13 = i2 * 1080;
        int[] iArr3 = new int[2332800];
        short[] sArr = new short[2332800];
        byte[] accumWt = new byte[2332800];
        int[] shotPx = new int[2332800];
        byte[] shotWt = new byte[2332800];
        int i14 = 0;
        while (i14 < i4) {
            if (!Thread.currentThread().isInterrupted()) {
                Bitmap decodeShot = decodeShot(i14, 2400);
                int width = decodeShot.getWidth();
                int height = decodeShot.getHeight();
                int[] iArr4 = new int[width * height];
                int i15 = height;
                int i16 = width;
                decodeShot.getPixels(iArr4, 0, i16, 0, 0, i16, i15);
                decodeShot.recycle();
                int i17 = iArr[i14];
                int i18 = (i17 == 90 || i17 == 270) ? i15 : i16;
                int i19 = (i17 == 90 || i17 == 270) ? i16 : i15;
                int[] iArr5 = iArr3;
                double d2 = i18;
                double d3 = d2 * d;
                float[] fArr2 = fArr[i14];
                double asin = Math.asin(clampD(-fArr2[8], -1.0d, 1.0d));
                int i20 = i14;
                int i21 = i18;
                double d4 = i19;
                double atan = Math.atan(Math.hypot(d2, d4) / (2.0d * d3));
                int max = Math.max(i13, ((int) ((0.5d - ((asin + atan) / 3.141592653589793d)) * 2160.0d)) - 1);
                int min = Math.min(i13 + 1080, ((int) ((0.5d - ((asin - atan) / 3.141592653589793d)) * 2160.0d)) + 2);
                int rowStart = max;
                int rowEnd = min;
                if (rowEnd > rowStart) {
                    Arrays.fill(shotWt, (rowStart - i13) * SIZE, (rowEnd - i13) * SIZE, (byte) 0);
                }
                byte[] bArr4 = bArr[i20];
                byte[] bArr5 = bArr2[i20];
                byte[] bArr6 = bArr3[i20];
                while (max < min) {
                    double d5 = (0.5d - ((max + 0.5d) / 2160.0d)) * 3.141592653589793d;
                    double cos = Math.cos(d5);
                    double sin = Math.sin(d5);
                    int i22 = (max - i13) * SIZE;
                    int i23 = i12;
                    while (i23 < i12 + SIZE) {
                        double d6 = dArr[i23] * cos;
                        double d7 = dArr2[i23] * cos;
                        int i24 = i12;
                        int i25 = i13;
                        double d8 = -((fArr2[2] * d6) + (fArr2[5] * d7) + (fArr2[8] * sin));
                        if (d8 <= 0.05d) {
                            i7 = max;
                            i8 = min;
                            i9 = i22;
                            i10 = i23;
                            i11 = i19;
                            iArr2 = iArr5;
                            c = 2160;
                        } else {
                            double d9 = (((((fArr2[0] * d6) + (fArr2[3] * d7)) + (fArr2[6] * sin)) * d3) / d8) + (d2 * 0.5d);
                            i7 = max;
                            i8 = min;
                            double d10 = (d4 * 0.5d) - (((((fArr2[1] * d6) + (fArr2[4] * d7)) + (fArr2[7] * sin)) * d3) / d8);
                            if (d9 < 0.0d || d10 < 0.0d) {
                                i9 = i22;
                                i10 = i23;
                                i11 = i19;
                                iArr2 = iArr5;
                            } else {
                                short[] sArr2 = sArr;
                                i9 = i22;
                                if (d9 >= i21 - 1) {
                                    i10 = i23;
                                    i11 = i19;
                                    iArr2 = iArr5;
                                    sArr = sArr2;
                                } else if (d10 >= i19 - 1) {
                                    i10 = i23;
                                    i11 = i19;
                                    iArr2 = iArr5;
                                    sArr = sArr2;
                                    c = 2160;
                                } else {
                                    double min2 = d8 * d8 * Math.min(1.0d, Math.min(Math.min(d9, d2 - d9) / d2, Math.min(d10, d4 - d10) / d4) * 8.0d);
                                    if (min2 <= 0.0d) {
                                        i10 = i23;
                                        i11 = i19;
                                        iArr2 = iArr5;
                                        sArr = sArr2;
                                        c = 2160;
                                    } else {
                                        int i26 = i16;
                                        int i27 = i15;
                                        int sampleRotated = sampleRotated(iArr4, i26, i27, i17, d9, d10);
                                        i15 = i27;
                                        i16 = i26;
                                        int i28 = bArr4[(sampleRotated >> 16) & 255] & 255;
                                        int i29 = bArr5[(sampleRotated >> 8) & 255] & 255;
                                        int i30 = bArr6[sampleRotated & 255] & 255;
                                        int i31 = ((int) (min2 * 250.0d)) + 1;
                                        int i32 = i31 <= 255 ? i31 : 255;
                                        i11 = i19;
                                        i10 = i23;
                                        iArr2 = iArr5;
                                        sArr = sArr2;
                                        c = 2160;
                                        int dstIdx = i9 + (i23 - i24);
                                        shotPx[dstIdx] = (-16777216) | (i28 << 16) | (i29 << 8) | i30;
                                        shotWt[dstIdx] = (byte) i32;
                                    }
                                }
                            }
                            c = 2160;
                        }
                        i23 = i10 + 1;
                        i19 = i11;
                        iArr5 = iArr2;
                        i22 = i9;
                        i12 = i24;
                        i13 = i25;
                        min = i8;
                        max = i7;
                    }
                    max++;
                    i12 = i12;
                    i13 = i13;
                    min = min;
                }
                iArr3 = iArr5;
                if (rowEnd > rowStart) {
                    Overlap.merge(iArr3, accumWt, shotPx, shotWt, SIZE, 1080, rowStart - i13, rowEnd - i13);
                }
                progress.update(((int) (((((i3 * i4) + i20) + 1) * 88.0d) / (i4 * 4.0d))) + 10);
                i14 = i20 + 1;
                i12 = i12;
                i13 = i13;
            } else {
                throw new IOException();
            }
        }
        for (int k = 0; k < 2332800; k++) {
            sArr[k] = (short) (accumWt[k] & 255);
        }
        int i34 = 2;
        fillHoles(iArr3, sArr, SIZE, 1080);
        if (i2 != 0) {
            i5 = 0;
            i6 = 1;
        } else {
            i5 = 0;
            i6 = 1;
            poleRow(iArr3, sArr, SIZE, 0, 1);
        }
        if (i2 == i6) {
            poleRow(iArr3, sArr, SIZE, 1079, -1);
        }
        for (int i35 = i5; i35 < i34; i35++) {
            Bitmap createBitmap = Bitmap.createBitmap(iArr3, i35 * 1080, SIZE, 1080, 1080, Bitmap.Config.ARGB_8888);
            i34 = 2;
            FileOutputStream fileOutputStream = new FileOutputStream(new File(this.dir, "sphere-" + ((i * 2) + i35) + "-" + i2 + ".png"));
            try {
                if (!createBitmap.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream)) {
                    throw new IOException();
                }
                try {
                    fileOutputStream.close();
                } catch (IOException e) {
                }
                createBitmap.recycle();
            } catch (Throwable th) {
                try {
                    fileOutputStream.close();
                } catch (IOException e2) {
                }
                createBitmap.recycle();
                throw th;
            }
        }
    }

    private static int sampleRotated(int[] iArr, int i, int i2, int i3, double d, double d2) {
        double d3;
        double d4;
        if (i3 == 90) {
            d4 = (i2 - 1) - d;
            d3 = d2;
        } else if (i3 == 180) {
            d3 = (i - 1) - d;
            d4 = (i2 - 1) - d2;
        } else if (i3 == 270) {
            d4 = d;
            d3 = (i - 1) - d2;
        } else {
            d3 = d;
            d4 = d2;
        }
        return bilinear(iArr, i, i2, d3, d4);
    }

    private static int bilinear(int[] iArr, int i, int i2, double d, double d2) {
        double d3;
        if (d >= 0.0d) {
            d3 = d;
        } else {
            d3 = 0.0d;
        }
        double d4 = d2 >= 0.0d ? d2 : 0.0d;
        double d5 = i - 1.001d;
        if (d3 > d5) {
            d3 = d5;
        }
        double d6 = i2 - 1.001d;
        if (d4 > d6) {
            d4 = d6;
        }
        int i3 = (int) d3;
        int i4 = (int) d4;
        double d7 = d3 - i3;
        double d8 = d4 - i4;
        int i5 = (i4 * i) + i3;
        int i6 = iArr[i5];
        int i7 = iArr[i5 + 1];
        int i8 = i5 + i;
        int i9 = iArr[i8];
        int i10 = iArr[i8 + 1];
        double d9 = 1.0d - d7;
        double d10 = 1.0d - d8;
        return ((int) (((((i6 & 255) * d9) + ((i7 & 255) * d7)) * d10) + ((((i9 & 255) * d9) + ((i10 & 255) * d7)) * d8))) | (((int) ((((((i6 >> 8) & 255) * d9) + (((i7 >> 8) & 255) * d7)) * d10) + (((((i9 >> 8) & 255) * d9) + (((i10 >> 8) & 255) * d7)) * d8))) << 8) | (((int) ((((((i6 >> 16) & 255) * d9) + (((i7 >> 16) & 255) * d7)) * d10) + (((((i9 >> 16) & 255) * d9) + (((i10 >> 16) & 255) * d7)) * d8))) << 16);
    }

    private static void blend(int[] iArr, short[] sArr, int i, int i2, int i3, int i4, int i5) {
        int i6 = sArr[i] & 65535;
        if (i6 == 0) {
            iArr[i] = (i2 << 16) | (-16777216) | (i3 << 8) | i4;
            sArr[i] = (short) i5;
            return;
        }
        int i7 = i6 + i5;
        if (i7 > 4095) {
            i6 = (i6 + 1) >> 1;
            i5 = (i5 + 1) >> 1;
            i7 = i6 + i5;
        }
        int i8 = ((((iArr[i] >> 16) & 255) * i6) + (i2 * i5)) / i7;
        int i9 = ((((iArr[i] >> 8) & 255) * i6) + (i3 * i5)) / i7;
        iArr[i] = (i9 << 8) | (i8 << 16) | (-16777216) | ((((iArr[i] & 255) * i6) + (i4 * i5)) / i7);
        sArr[i] = (short) i7;
    }

    private static void fillHoles(int[] iArr, short[] sArr, int i, int i2) {
        int i3 = i2 * i;
        int[] iArr2 = new int[i3];
        int i4 = 0;
        int i5 = 0;
        for (int i6 = 0; i6 < i3; i6++) {
            if (sArr[i6] != 0) {
                iArr2[i5] = i6;
                i5++;
            }
        }
        if (i5 != 0) {
            int i7 = 0;
            while (i7 < i5) {
                int i8 = i7 + 1;
                int i9 = iArr2[i7];
                int i10 = iArr[i9] | (-16777216);
                int i11 = i9 - 1;
                if (i9 % i != 0 && sArr[i11] == 0) {
                    iArr[i11] = i10;
                    sArr[i11] = 2;
                    iArr2[i5] = i11;
                    i5++;
                }
                int i12 = i9 + 1;
                if (i12 % i != 0 && sArr[i12] == 0) {
                    iArr[i12] = i10;
                    sArr[i12] = 2;
                    iArr2[i5] = i12;
                    i5++;
                }
                int i13 = i9 - i;
                if (i9 >= i && sArr[i13] == 0) {
                    iArr[i13] = i10;
                    sArr[i13] = 2;
                    iArr2[i5] = i13;
                    i5++;
                }
                int i14 = i9 + i;
                if (i9 < i3 - i && sArr[i14] == 0) {
                    iArr[i14] = i10;
                    sArr[i14] = 2;
                    iArr2[i5] = i14;
                    i5++;
                }
                i7 = i8;
            }
            while (i4 < i3) {
                if (sArr[i4] == 0) {
                    iArr[i4] = -16777216;
                    sArr[i4] = 1;
                }
                i4++;
            }
            return;
        }
        while (i4 < i3) {
            iArr[i4] = -16777216;
            sArr[i4] = 1;
            i4++;
        }
    }

    private static void poleRow(int[] iArr, short[] sArr, int i, int i2, int i3) {
        int i4;
        long j;
        int i5;
        int i6;
        int i7 = i;
        int i8 = 0;
        long j2 = 0;
        long j3 = 0;
        long j4 = 0;
        long j5 = 0;
        while (true) {
            i4 = 1080;
            if (i8 >= 4) {
                j = 0;
                break;
            }
            int i9 = i2 + (i8 * i3);
            if (i9 < 0) {
                j = 0;
                break;
            }
            if (i9 >= 1080) {
                j = 0;
                break;
            }
            int i10 = i9 * i7;
            for (int i11 = 0; i11 < i7; i11++) {
                if ((iArr[i10 + i11] >>> 24) != 0) {
                    j2 += (r15 >> 16) & 255;
                    j3 += (r15 >> 8) & 255;
                    j4 += r15 & 255;
                    j5++;
                }
            }
            i8++;
        }
        if (j5 == j) {
            return;
        }
        int i12 = (int) (j2 / j5);
        int i13 = (int) (j3 / j5);
        int i14 = (int) (j4 / j5);
        int i15 = 27;
        while (i15 >= 0) {
            int i16 = i2 + (i15 * i3);
            if (i16 >= 0 && i16 < i4) {
                double d = (28 - i15) / 28.0d;
                double d2 = d * d * (3.0d - (d * 2.0d));
                int i17 = i16 * i7;
                int i18 = 0;
                while (i18 < i7) {
                    int i19 = i17 + i18;
                    if ((iArr[i19] >>> 24) == 0) {
                        int i20 = i14;
                        i5 = i12;
                        i6 = i20;
                    } else {
                        int i21 = i14;
                        double d3 = 1.0d - d2;
                        int i22 = (int) ((((r11 >> 16) & 255) * d3) + (i12 * d2) + 0.5d);
                        i5 = i12;
                        i6 = i21;
                        iArr[i19] = (((int) (((((r11 >> 8) & 255) * d3) + (i13 * d2)) + 0.5d)) << 8) | (i22 << 16) | (-16777216) | ((int) (((r11 & 255) * d3) + (i6 * d2) + 0.5d));
                        sArr[i19] = 1;
                    }
                    i18++;
                    int i23 = i5;
                    i14 = i6;
                    i12 = i23;
                    i7 = i;
                }
            }
            i15--;
            i14 = i14;
            i12 = i12;
            i7 = i;
            i4 = 1080;
        }
    }

    private static double clampD(double d, double d2, double d3) {
        return d < d2 ? d2 : d > d3 ? d3 : d;
    }
}
