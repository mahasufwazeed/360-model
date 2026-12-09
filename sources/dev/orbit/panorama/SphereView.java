package dev.orbit.panorama;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLSurfaceView;
import android.opengl.GLU;
import android.opengl.GLUtils;
import android.os.SystemClock;
import android.view.MotionEvent;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/* loaded from: classes.dex */
final class SphereView extends GLSurfaceView implements GLSurfaceView.Renderer {
    private final Runnable advance;
    private volatile File dir;
    private float lastX;
    private float lastY;
    private volatile float pitch;
    private boolean playing;
    private final int[] textures;
    private long tick;
    private final FloatBuffer[] uv;
    private final FloatBuffer[] vertices;
    private volatile float yaw;

    void relocate(File file) {
        this.dir = file;
    }

    void moveBy(float f, float f2) {
        this.yaw = (this.yaw + f) % 360.0f;
        this.pitch = Math.max(-90.0f, Math.min(90.0f, this.pitch + f2));
        requestRender();
    }

    void play(boolean z) {
        this.playing = z;
        removeCallbacks(this.advance);
        this.tick = SystemClock.elapsedRealtime();
        if (z) {
            postOnAnimation(this.advance);
        }
    }

    @Override // android.opengl.GLSurfaceView, android.view.SurfaceView, android.view.View
    protected void onDetachedFromWindow() {
        play(false);
        super.onDetachedFromWindow();
    }

    @Override // android.opengl.GLSurfaceView
    public void onResume() {
        super.onResume();
        if (this.playing) {
            play(true);
        }
    }

    @Override // android.opengl.GLSurfaceView
    public void onPause() {
        removeCallbacks(this.advance);
        super.onPause();
    }

    private static FloatBuffer buffer(float[] fArr) {
        FloatBuffer asFloatBuffer = ByteBuffer.allocateDirect(fArr.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        asFloatBuffer.put(fArr).position(0);
        return asFloatBuffer;
    }

    SphereView(Context context, File file) {
        super(context);
        this.textures = new int[8];
        this.vertices = new FloatBuffer[8];
        this.uv = new FloatBuffer[8];
        this.advance = new Runnable() { // from class: dev.orbit.panorama.SphereView.1
            @Override // java.lang.Runnable
            public void run() {
                if (!SphereView.this.playing || !SphereView.this.isShown()) {
                    return;
                }
                long elapsedRealtime = SystemClock.elapsedRealtime();
                SphereView.this.moveBy(Math.min(100L, elapsedRealtime - SphereView.this.tick) * 0.009f, 0.0f);
                SphereView.this.tick = elapsedRealtime;
                SphereView.this.postOnAnimation(this);
            }
        };
        this.dir = file;
        setRenderer(this);
        setRenderMode(0);
    }

    @Override // android.opengl.GLSurfaceView.Renderer
    public void onSurfaceCreated(GL10 gl10, EGLConfig eGLConfig) {
        SphereView sphereView = this;
        GL10 gl102 = gl10;
        int i = 8;
        int i2 = 0;
        gl102.glGenTextures(8, sphereView.textures, 0);
        int i3 = 3553;
        gl102.glEnable(3553);
        gl102.glEnableClientState(32884);
        gl102.glEnableClientState(32888);
        int i4 = 0;
        while (i4 < i) {
            int i5 = i4 % 4;
            int i6 = i4 / 4;
            Bitmap decodeFile = BitmapFactory.decodeFile(new File(sphereView.dir, "sphere-" + i5 + "-" + i6 + ".png").getPath());
            gl102.glBindTexture(i3, sphereView.textures[i4]);
            gl102.glTexParameterf(i3, 10241, 9729.0f);
            gl102.glTexParameterf(i3, 10240, 9729.0f);
            gl102.glTexParameterf(i3, 10242, 33071.0f);
            gl102.glTexParameterf(i3, 10243, 33071.0f);
            if (decodeFile != null) {
                GLUtils.texImage2D(i3, i2, decodeFile, i2);
                decodeFile.recycle();
            }
            float[] fArr = new float[4608];
            float[] fArr2 = new float[3072];
            int i7 = 6;
            int[] iArr = {0, 1, 0, 1, 1, 0};
            int[] iArr2 = {0, 0, 1, 0, 1, 1};
            int i8 = i2;
            int i9 = i8;
            int i10 = i9;
            while (true) {
                if (i8 >= 16) {
                    break;
                }
                int i11 = i2;
                for (int i12 = 16; i11 < i12; i12 = 16) {
                    int i13 = i2;
                    while (i13 < i7) {
                        float f = (i11 + iArr[i13]) / 16.0f;
                        double d = (((i5 + f) / 4.0f) - 0.5d) * 2.0d * 3.141592653589793d;
                        int i14 = i11;
                        int i15 = i4;
                        float vCoord = (i8 + iArr2[i13]) / 16.0f;
                        double d2 = (0.5d - ((i6 + vCoord) / 2.0f)) * 3.141592653589793d;
                        int i16 = i9 + 1;
                        fArr[i9] = (float) (Math.cos(d2) * Math.sin(d));
                        int i17 = i16 + 1;
                        fArr[i16] = (float) Math.sin(d2);
                        int i18 = i17 + 1;
                        fArr[i17] = (float) ((-Math.cos(d2)) * Math.cos(d));
                        int i19 = i10 + 1;
                        fArr2[i10] = f;
                        i10 = i19 + 1;
                        fArr2[i19] = (i8 + iArr2[i13]) / 16.0f;
                        i13++;
                        sphereView = this;
                        gl102 = gl10;
                        i6 = i6;
                        i5 = i5;
                        i4 = i15;
                        i2 = 0;
                        i7 = 6;
                        i9 = i18;
                        i11 = i14;
                    }
                    i11++;
                }
                i8++;
                i = 8;
            }
            sphereView.vertices[i4] = buffer(fArr);
            sphereView.uv[i4] = buffer(fArr2);
            i4++;
            i3 = 3553;
        }
    }

    @Override // android.opengl.GLSurfaceView.Renderer
    public void onSurfaceChanged(GL10 gl10, int i, int i2) {
        gl10.glViewport(0, 0, i, i2);
        gl10.glMatrixMode(5889);
        gl10.glLoadIdentity();
        GLU.gluPerspective(gl10, 75.0f, i / Math.max(i2, 1), 0.05f, 3.0f);
    }

    @Override // android.opengl.GLSurfaceView.Renderer
    public void onDrawFrame(GL10 gl10) {
        gl10.glClear(16384);
        gl10.glMatrixMode(5888);
        gl10.glLoadIdentity();
        gl10.glRotatef(-this.pitch, 1.0f, 0.0f, 0.0f);
        gl10.glRotatef(this.yaw, 0.0f, 1.0f, 0.0f);
        for (int i = 0; i < 8; i++) {
            gl10.glBindTexture(3553, this.textures[i]);
            gl10.glVertexPointer(3, 5126, 0, this.vertices[i]);
            gl10.glTexCoordPointer(2, 5126, 0, this.uv[i]);
            gl10.glDrawArrays(4, 0, 1536);
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 2) {
            this.yaw -= ((motionEvent.getX() - this.lastX) * 75.0f) / getHeight();
            this.pitch = Math.max(-90.0f, Math.min(90.0f, this.pitch + (((motionEvent.getY() - this.lastY) * 75.0f) / getHeight())));
            requestRender();
        }
        this.lastX = motionEvent.getX();
        this.lastY = motionEvent.getY();
        return true;
    }
}
