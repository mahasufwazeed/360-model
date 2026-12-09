package dev.orbit.panorama;

/* loaded from: classes.dex */
final class Overlap {
    static final int CELL = 48;

    Overlap() {
    }

    static int difference(int i, int i2) {
        return Math.abs(((i >> 16) & 255) - ((i2 >> 16) & 255)) + Math.abs(((i >> 8) & 255) - ((i2 >> 8) & 255)) + Math.abs((i & 255) - (i2 & 255));
    }

    static void merge(int[] iArr, byte[] bArr, int[] iArr2, byte[] bArr2, int i, int i2, int i3, int i4) {
        int i5;
        int i6 = i;
        int i7 = i2;
        int i8 = i4;
        int i9 = (i6 + CELL) - 1;
        int i10 = CELL;
        int i11 = (i9 / CELL) + 1;
        int i12 = ((((i7 + CELL) - 1) / CELL) + 1) * i11;
        float[] fArr = new float[i12];
        float[] fArr2 = new float[i12];
        int max = Math.max(CELL, (((i3 + CELL) - 1) / CELL) * CELL);
        while (max < Math.min(i7 - 26, i8)) {
            int i13 = i10;
            while (i13 < i6 - 26) {
                int i14 = (max * i6) + i13;
                if (bArr[i14] != 0 && bArr2[i14] != 0) {
                    int i15 = Integer.MAX_VALUE;
                    int i16 = Integer.MAX_VALUE;
                    int i17 = Integer.MAX_VALUE;
                    int i18 = -18;
                    int i19 = 0;
                    int i20 = 0;
                    while (true) {
                        int i21 = 18;
                        if (i18 > 18) {
                            break;
                        }
                        int i22 = -18;
                        while (i22 <= i21) {
                            int i23 = -6;
                            int i24 = 0;
                            int i25 = 0;
                            while (true) {
                                if (i23 > 6) {
                                    break;
                                }
                                int i26 = i11;
                                int i27 = -6;
                                for (int i28 = 6; i27 <= i28; i28 = 6) {
                                    int i29 = i14 + (i23 * i6) + i27;
                                    int i30 = i29 + (i18 * i6) + i22;
                                    if (bArr[i29] != 0 && bArr2[i30] != 0) {
                                        i25 += Math.min(160, difference(iArr[i29], iArr2[i30]));
                                        i24++;
                                    }
                                    i27 += 3;
                                    i6 = i;
                                }
                                i23 += 3;
                                i11 = i26;
                            }
                            if (i24 >= 22) {
                                int abs = ((i25 * 25) / i24) + ((Math.abs(i22) + Math.abs(i18)) * 3);
                                if (i22 == 0 && i18 == 0) {
                                    i16 = abs;
                                }
                                if (abs < i17) {
                                    i17 = abs;
                                    i19 = i22;
                                    i20 = i18;
                                }
                            }
                            i22 += 3;
                            i21 = 18;
                            i15 = Integer.MAX_VALUE;
                        }
                        i18 += 3;
                    }
                    if (i16 < i15 && i17 < i16 * 0.78d && i17 < 1500) {
                        int i31 = ((max / CELL) * i11) + (i13 / CELL);
                        fArr[i31] = i19;
                        fArr2[i31] = i20;
                    }
                }
                i13 += CELL;
                i6 = i;
                i7 = i2;
                i11 = i11;
                i10 = CELL;
            }
            max += CELL;
            i8 = i4;
        }
        int i32 = i3;
        while (i32 < i8) {
            int i33 = 0;
            while (i33 < i6) {
                int i34 = (i32 * i6) + i33;
                int i35 = bArr2[i34] & 255;
                int i36 = bArr[i34] & 255;
                if (i35 != 0) {
                    int i37 = i35 + 20;
                    if (i37 < i36) {
                        i5 = i32;
                    } else {
                        int i38 = iArr2[i34];
                        if (i36 == 0) {
                            i5 = i32;
                        } else {
                            int i39 = ((i32 / CELL) * i11) + (i33 / CELL);
                            float f = (i33 % CELL) / 48.0f;
                            float f2 = (i32 % CELL) / 48.0f;
                            int round = i33 + Math.round(interpolate(fArr, i39, i11, f, f2));
                            int round2 = Math.round(interpolate(fArr2, i39, i11, f, f2)) + i32;
                            if (round >= 0 && round < i6 && round2 >= 0 && round2 < i7) {
                                int i40 = (round2 * i6) + round;
                                if (bArr2[i40] != 0) {
                                    i38 = iArr2[i40];
                                }
                            }
                            int i41 = iArr[i34];
                            int difference = difference(i38, i41);
                            i5 = i32;
                            if (i33 + 2 < i6 && round + 2 < i6 && round2 >= 0 && round2 < i7 && round >= 0) {
                                int i42 = i34 + 2;
                                if (bArr[i42] != 0) {
                                    int i43 = (round2 * i6) + round + 2;
                                    if (bArr2[i43] != 0) {
                                        difference = Math.max(difference, difference(iArr[i42], iArr2[i43]));
                                    }
                                }
                            }
                            if (difference >= 54) {
                                if (i35 > i36) {
                                    iArr[i34] = i38;
                                    bArr[i34] = (byte) i35;
                                }
                            } else {
                                int min = Math.min(40, Math.max(0, i37 - i36));
                                int i44 = 40 - min;
                                i38 = (-16777216) | ((((((i38 >> 16) & 255) * min) + (((i41 >> 16) & 255) * i44)) / 40) << 16) | ((((((i38 >> 8) & 255) * min) + (((i41 >> 8) & 255) * i44)) / 40) << 8) | ((((i38 & 255) * min) + ((i41 & 255) * i44)) / 40);
                            }
                        }
                        iArr[i34] = i38;
                        bArr[i34] = (byte) Math.max(i35, i36);
                    }
                } else {
                    i5 = i32;
                }
                i33++;
                i8 = i4;
                i32 = i5;
            }
            i32++;
        }
    }

    static float interpolate(float[] fArr, int i, int i2, float f, float f2) {
        float f3 = 1.0f - f;
        float f4 = (1.0f - f2) * ((fArr[i] * f3) + (fArr[i + 1] * f));
        int i3 = i + i2;
        return f4 + (f2 * ((f3 * fArr[i3]) + (f * fArr[i3 + 1])));
    }
}
