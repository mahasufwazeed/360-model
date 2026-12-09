package dev.orbit.panorama;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.util.LruCache;
import android.util.Size;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.List;

/* loaded from: classes.dex */
final class TourCards extends BaseAdapter {
    private final Context context;
    private final List<Uri> images;
    private final List<String> names;
    private final LruCache<Integer, Bitmap> previews = new LruCache<>(12);
    private final List<File> scenes;

    TourCards(Context context, List<String> list, List<File> list2, List<Uri> list3) {
        this.context = context;
        this.names = list;
        this.scenes = list2;
        this.images = list3;
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return this.names.size();
    }

    @Override // android.widget.Adapter
    public String getItem(int i) {
        return this.names.get(i);
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return i;
    }

    private Bitmap preview(int i) {
        Bitmap loadThumbnail;
        Bitmap bitmap = this.previews.get(Integer.valueOf(i));
        if (bitmap != null) {
            return bitmap;
        }
        if (i >= this.scenes.size()) {
            try {
                loadThumbnail = this.context.getContentResolver().loadThumbnail(this.images.get(i - this.scenes.size()), new Size(512, 256), null);
            } catch (Exception e) {
                return null;
            }
        } else {
            File file = this.scenes.get(i);
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 8;
            if (new File(file, "sphere-0-0.png").isFile()) {
                Bitmap createBitmap = Bitmap.createBitmap(512, 256, Bitmap.Config.RGB_565);
                Canvas canvas = new Canvas(createBitmap);
                int i2 = 2;
                Paint paint = new Paint(2);
                for (int i3 = 0; i3 < i2; i3++) {
                    int i4 = 0;
                    while (i4 < 4) {
                        Bitmap decodeFile = BitmapFactory.decodeFile(new File(file, "sphere-" + i4 + "-" + i3 + ".png").getPath(), options);
                        if (decodeFile != null) {
                            canvas.drawBitmap(decodeFile, (Rect) null, new Rect(i4 * 128, i3 * 128, (i4 + 1) * 128, (i3 + 1) * 128), paint);
                            decodeFile.recycle();
                        }
                        i4++;
                        i2 = 2;
                    }
                }
                loadThumbnail = createBitmap;
            } else {
                loadThumbnail = BitmapFactory.decodeFile(new File(file, "0.png").getPath(), options);
            }
        }
        if (loadThumbnail != null) {
            this.previews.put(Integer.valueOf(i), loadThumbnail);
        }
        return loadThumbnail;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        LinearLayout linearLayout = (LinearLayout) view;
        if (linearLayout == null) {
            linearLayout = new LinearLayout(this.context);
            linearLayout.setOrientation(1);
            int i2 = (int) (this.context.getResources().getDisplayMetrics().density * 12.0f);
            linearLayout.setPadding(i2, i2, i2, i2);
            linearLayout.setBackgroundColor(-15457754);
            ImageView imageView = new ImageView(this.context);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            linearLayout.addView(imageView, -1, i2 * 12);
            TextView textView = new TextView(this.context);
            textView.setTextColor(-1);
            textView.setTextSize(17.0f);
            textView.setPadding(0, i2 / 2, 0, 0);
            linearLayout.addView(textView);
        }
        ((ImageView) linearLayout.getChildAt(0)).setImageBitmap(preview(i));
        ((TextView) linearLayout.getChildAt(1)).setText(getItem(i));
        return linearLayout;
    }
}
