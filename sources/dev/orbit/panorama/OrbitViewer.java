package dev.orbit.panorama;

import android.R;
import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import org.json.JSONObject;

/* loaded from: classes.dex */
public final class OrbitViewer {
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static ViewerDialog current;
    private static File previousHtml;

    private OrbitViewer() {
    }

    public static void show(final Activity activity, final File file, String str) {
        if (activity == null || file == null) {
            return;
        }
        dismissCurrent();
        if (str == null) {
            str = "Orbit tour";
        }
        final String str2 = str;
        final ViewerDialog viewerDialog = new ViewerDialog(activity);
        viewerDialog.requestWindowFeature(1);
        viewerDialog.setCloseAction(new Runnable() { // from class: dev.orbit.panorama.OrbitViewer.1
            @Override // java.lang.Runnable
            public void run() {
                OrbitViewer.reopenGallery(activity);
            }
        });
        FrameLayout frameLayout = new FrameLayout(activity);
        frameLayout.setBackgroundColor(-16051690);
        final WebView webView = new WebView(activity);
        webView.setBackgroundColor(-16051690);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportZoom(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new Bridge(viewerDialog), "OrbitNative");
        frameLayout.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        viewerDialog.setContentView(frameLayout);
        Window window = viewerDialog.getWindow();
        if (window != null) {
            window.setFlags(1024, 1024);
            window.setLayout(-1, -1);
            window.getDecorView().setSystemUiVisibility(5894);
        }
        viewerDialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: dev.orbit.panorama.OrbitViewer.2
            @Override // android.content.DialogInterface.OnDismissListener
            public void onDismiss(DialogInterface dialogInterface) {
                if (OrbitViewer.current == viewerDialog) {
                    ViewerDialog unused = OrbitViewer.current = null;
                }
                try {
                    webView.stopLoading();
                    webView.loadUrl("about:blank");
                    webView.destroy();
                } catch (Throwable th) {
                }
            }
        });
        webView.loadDataWithBaseURL(null, "<!doctype html><html><body style=\"margin:0;height:100vh;background:#0b1216;color:#dfe9e7;font:15px system-ui,sans-serif;display:flex;align-items:center;justify-content:center\">Preparing panorama…</body></html>", "text/html", "utf-8", null);
        current = viewerDialog;
        viewerDialog.show();
        final Handler handler = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() { // from class: dev.orbit.panorama.OrbitViewer.3
            @Override // java.lang.Runnable
            public void run() {
                File builtFile = null;
                Throwable err = null;
                try {
                    builtFile = OrbitViewer.build(activity, file, str2);
                } catch (Throwable t) {
                    err = t;
                }
                final File file2 = builtFile;
                final Throwable th = err;
                handler.post(new Runnable() { // from class: dev.orbit.panorama.OrbitViewer.3.1
                    @Override // java.lang.Runnable
                    public void run() {
                        String str3;
                        if (OrbitViewer.current != viewerDialog || !viewerDialog.isShowing()) {
                            return;
                        }
                        if (file2 != null) {
                            webView.loadUrl(Uri.fromFile(file2).toString());
                            return;
                        }
                        if (th != null && th.getMessage() != null) {
                            str3 = th.getMessage();
                        } else {
                            str3 = "Could not open this panorama";
                        }
                        webView.loadDataWithBaseURL(null, "<!doctype html><html><body style=\"margin:0;height:100vh;background:#0b1216;color:#fff;font:15px system-ui,sans-serif;display:flex;align-items:center;justify-content:center;text-align:center;padding:24px\">" + OrbitViewer.escape(str3) + "</body></html>", "text/html", "utf-8", null);
                    }
                });
            }
        }, "OrbitViewerBuild").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static File build(Activity activity, File file, String str) throws Exception {
        File file2 = new File(activity.getCacheDir(), "orbit-inapp-" + System.currentTimeMillis() + ".html");
        BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(new FileOutputStream(file2));
        try {
            copy(activity.getAssets().open("tour.html"), bufferedOutputStream);
            bufferedOutputStream.write(("<script>openTour(" + JSONObject.quote(str).replace("<", "\\u003c") + ",[").getBytes(UTF8));
            for (int i = 0; i < 8; i++) {
                if (i > 0) {
                    bufferedOutputStream.write(44);
                }
                bufferedOutputStream.write("\"data:image/png;base64,".getBytes(UTF8));
                bufferedOutputStream.write(Base64.encodeToString(read(new File(file, "sphere-" + (i % 4) + "-" + (i / 4) + ".png")), 2).getBytes(UTF8));
                bufferedOutputStream.write(34);
            }
            bufferedOutputStream.write("]);</script></html>".getBytes(UTF8));
            File file3 = previousHtml;
            previousHtml = file2;
            if (file3 != null && !file3.equals(file2)) {
                try {
                    file3.delete();
                } catch (Throwable th) {
                }
            }
            return file2;
        } finally {
            try {
                bufferedOutputStream.close();
            } catch (Throwable th2) {
            }
        }
    }

    private static byte[] read(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream((int) Math.max(1024L, file.length()));
            byte[] bArr = new byte[32768];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read == -1) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, read);
            }
            return byteArrayOutputStream.toByteArray();
        } finally {
            try {
                fileInputStream.close();
            } catch (Throwable th) {
            }
        }
    }

    private static void copy(InputStream inputStream, OutputStream outputStream) throws Exception {
        try {
            byte[] bArr = new byte[32768];
            while (true) {
                int read = inputStream.read(bArr);
                if (read != -1) {
                    outputStream.write(bArr, 0, read);
                } else {
                    try {
                        inputStream.close();
                        return;
                    } catch (Throwable th) {
                        return;
                    }
                }
            }
        } catch (Throwable th2) {
            try {
                inputStream.close();
            } catch (Throwable th3) {
            }
            throw th2;
        }
    }

    private static void dismissCurrent() {
        ViewerDialog viewerDialog = current;
        current = null;
        if (viewerDialog != null) {
            try {
                viewerDialog.setCloseAction(null);
                viewerDialog.dismiss();
            } catch (Throwable th) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void reopenGallery(Activity activity) {
        try {
            activity.getClass().getMethod("orbitCloseViewer", new Class[0]).invoke(activity, new Object[0]);
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String escape(String str) {
        return str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static final class ViewerDialog extends Dialog {
        private Runnable closeAction;

        ViewerDialog(Activity activity) {
            super(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        }

        void setCloseAction(Runnable runnable) {
            this.closeAction = runnable;
        }

        @Override // android.app.Dialog
        public void onBackPressed() {
            closeViewer();
        }

        void closeViewer() {
            Runnable runnable = this.closeAction;
            this.closeAction = null;
            try {
                dismiss();
            } catch (Throwable th) {
            }
            if (runnable != null) {
                runnable.run();
            }
        }
    }

    public static final class Bridge {
        private final ViewerDialog dialog;

        Bridge(ViewerDialog viewerDialog) {
            this.dialog = viewerDialog;
        }

        @JavascriptInterface
        public void close() {
            new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: dev.orbit.panorama.OrbitViewer.Bridge.1
                @Override // java.lang.Runnable
                public void run() {
                    Bridge.this.dialog.closeViewer();
                }
            });
        }
    }
}
