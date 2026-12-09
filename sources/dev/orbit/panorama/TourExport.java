package dev.orbit.panorama;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Base64OutputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/* loaded from: classes.dex */
final class TourExport {
    TourExport() {
    }

    /* JADX WARN: Not initialized variable reg: 7, insn: 0x0156: INVOKE (r7 I:java.io.BufferedOutputStream) VIRTUAL call: java.io.BufferedOutputStream.close():void A[Catch: all -> 0x015a, MD:():void throws java.io.IOException (c), TRY_ENTER], block:B:97:0x0156 */
    /* JADX WARN: Removed duplicated region for block: B:103:0x0164  */
    /* JADX WARN: Removed duplicated region for block: B:110:0x017c  */
    /* JADX WARN: Removed duplicated region for block: B:114:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:120:0x016f A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:49:0x013a  */
    /* JADX WARN: Removed duplicated region for block: B:54:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    static Uri create(Context context, File file, String str) throws IOException {
        ContentValues contentValues = new ContentValues();
        contentValues.put("_display_name", "Orbit-" + file.getName() + ".html");
        contentValues.put("mime_type", "text/html");
        contentValues.put("relative_path", "Download/Orbit");
        contentValues.put("is_pending", (Integer) 1);
        ContentResolver contentResolver = context.getContentResolver();
        Uri insert = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
        if (insert == null) {
            throw new IOException();
        }
        try (OutputStream openOutputStream = contentResolver.openOutputStream(insert);
             BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(openOutputStream)) {
            try (InputStream open = context.getAssets().open("tour.html")) {
                copy(open, bufferedOutputStream);
            }
            text(bufferedOutputStream, "<script>openTour(" + JSONObject.quote(str).replace("<", "\\u003c") + ",[");
            for (int i = 0; i < 8; i++) {
                text(bufferedOutputStream, (i == 0 ? "" : ",") + "\"data:image/png;base64,");
                try (FileInputStream fileInputStream = new FileInputStream(new File(file, "sphere-" + (i % 4) + "-" + (i / 4) + ".png"));
                     Base64OutputStream base64OutputStream = new Base64OutputStream(bufferedOutputStream, 18)) {
                    copy(fileInputStream, base64OutputStream);
                }
                text(bufferedOutputStream, "\"");
            }
            text(bufferedOutputStream, "]);</script></html>");
        } catch (IOException | RuntimeException e) {
            contentResolver.delete(insert, null, null);
            throw e;
        }
        contentValues.clear();
        contentValues.put("is_pending", (Integer) 0);
        if (contentResolver.update(insert, contentValues, null, null) != 1) {
            throw new IOException();
        }
        return insert;
    }

    private static void text(OutputStream outputStream, String str) throws IOException {
        outputStream.write(str.getBytes(StandardCharsets.UTF_8));
    }

    private static void copy(InputStream inputStream, OutputStream outputStream) throws IOException {
        byte[] bArr = new byte[32768];
        while (true) {
            int read = inputStream.read(bArr);
            if (read != -1) {
                outputStream.write(bArr, 0, read);
            } else {
                return;
            }
        }
    }
}
