package dev.orbit.panorama;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/* loaded from: classes.dex */
final class SceneTiles {
    SceneTiles() {
    }

    static int[] write(File file, int i, byte[] bArr, int i2, double d, double d2, double d3, double d4) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        int i3 = 1;
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
        int i4 = i2 % 180 == 0 ? options.outHeight : options.outWidth;
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (i4 / (options.inSampleSize * 2) >= 2160) {
            options.inSampleSize *= 2;
            i3 = i3;
        }
        Bitmap decodeByteArray = BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
        if (decodeByteArray == null) {
            throw new IOException("Invalid still");
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(i2);
        Bitmap createBitmap = Bitmap.createBitmap(decodeByteArray, 0, 0, decodeByteArray.getWidth(), decodeByteArray.getHeight(), matrix, true);
        if (createBitmap != decodeByteArray) {
            decodeByteArray.recycle();
        }
        double width = createBitmap.getWidth() / (Math.tan(Math.toRadians(d / 2.0d)) * 2.0d);
        double height = createBitmap.getHeight() * 0.88d;
        int min = Math.min(2160, (int) height);
        int max = Math.max(i3, (int) Math.round(Math.toRadians(d2) * width * (min / height)));
        Bitmap createBitmap2 = Bitmap.createBitmap(max, min, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(createBitmap2);
        Paint paint = new Paint(2);
        Rect rect = new Rect();
        Rect rect2 = new Rect();
        int i5 = 0;
        while (i5 < max) {
            double radians = Math.toRadians(((((i5 + 0.5d) / max) - 0.5d) * d2) - d3);
            int max2 = Math.max(0, Math.min(createBitmap.getWidth() - 1, (int) Math.round((createBitmap.getWidth() / 2.0d) + (Math.tan(radians) * width))));
            Canvas canvas2 = canvas;
            Paint paint2 = paint;
            double height2 = (createBitmap.getHeight() / 2.0d) + (Math.tan(Math.toRadians(d4)) * width);
            double cos = height / (Math.cos(radians) * 2.0d);
            rect.set(max2, Math.max(0, (int) (height2 - cos)), max2 + 1, Math.min(createBitmap.getHeight(), (int) (height2 + cos)));
            int i6 = i5 + 1;
            rect2.set(i5, 0, i6, min);
            canvas2.drawBitmap(createBitmap, rect, rect2, paint2);
            i5 = i6;
            paint = paint2;
            width = width;
            canvas = canvas2;
            createBitmap2 = createBitmap2;
        }
        createBitmap.recycle();
        Throwable th = null;
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(new File(file, String.valueOf(i) + ".png"));
            try {
                if (!createBitmap2.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream)) {
                    throw new IOException();
                }
                fileOutputStream.close();
                createBitmap2.recycle();
                return new int[]{max, min};
            } catch (Throwable th2) {
                fileOutputStream.close();
                throw th2;
            }
        } catch (Throwable th3) {
            if (0 == 0) {
                throw th3;
            }
            if (null != th3) {
                try {
                    th.addSuppressed(th3);
                    throw null;
                } catch (Throwable th4) {
                    createBitmap2.recycle();
                    throw th4;
                }
            }
            throw null;
            createBitmap2.recycle();
            throw th4;
        }
    }
}
