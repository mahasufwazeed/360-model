package dev.orbit.panorama;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentUris;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.text.format.DateFormat;
import android.util.LruCache;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import dev.orbit.panorama.Sphere;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* loaded from: classes.dex */
public class OrbitActivity extends Activity implements SensorEventListener, TextureView.SurfaceTextureListener {
    private static final int HEIGHT = 480;
    private static final int INK = -300736222;
    private Button action;
    private boolean active;
    private int aim;
    private Camera camera;
    private int cameraAngle;
    private boolean capturing;
    private boolean complete;
    private boolean exposing;
    private double field;
    private double focal;
    private float[] gravity;
    private Sensor gravitySensor;
    private TextView guide;
    private double heading;
    private boolean headingReady;
    private SphereView immersive;
    private double lastHeading;
    private double lastPitch;
    private float[] magnetic;
    private Sensor magneticSensor;
    private Button motion;
    private boolean motionOn;
    private Bitmap panorama;
    private double pitch;
    private Button play;
    private boolean playing;
    private TextureView preview;
    private boolean processing;
    private Sensor rotation;
    private boolean saved;
    private boolean saving;
    private File scene;
    private Button secondary;
    private SensorManager sensors;
    private int shots;
    private Sphere sphere;
    private boolean spherical;
    private FrameLayout stage;
    private double step;
    private TargetView target;
    private int tileHeight;
    private int tileWidth;
    private int total;
    private PanoramaView viewer;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private boolean galleryOpen = true;
    private final float[] pose = new float[9];
    private String tourName = "";
    private String description = "";
    private final AimGuide guidance = new AimGuide();
    private final SteadyHold hold = new SteadyHold();
    private final Paint paint = new Paint(2);
    private String message = "";

    public void orbitCloseViewer() {
        reset();
        m20lambda$5$devorbitpanoramaOrbitActivity();
    }

    private boolean hasPoseSensor() {
        if (this.rotation == null) {
            return (this.gravitySensor == null || this.magneticSensor == null) ? false : true;
        }
        return true;
    }

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(1152);
        SensorManager sensorManager = (SensorManager) getSystemService("sensor");
        this.sensors = sensorManager;
        Sensor defaultSensor = sensorManager.getDefaultSensor(15);
        this.rotation = defaultSensor;
        if (defaultSensor == null) {
            this.rotation = this.sensors.getDefaultSensor(11);
        }
        this.gravitySensor = this.sensors.getDefaultSensor(1);
        this.magneticSensor = this.sensors.getDefaultSensor(2);
        FrameLayout frameLayout = new FrameLayout(this);
        this.stage = frameLayout;
        frameLayout.setBackgroundColor(-15853285);
        TextureView textureView = new TextureView(this);
        this.preview = textureView;
        this.stage.addView(textureView);
        TargetView targetView = new TargetView();
        this.target = targetView;
        this.stage.addView(targetView);
        PanoramaView panoramaView = new PanoramaView();
        this.viewer = panoramaView;
        this.stage.addView(panoramaView);
        this.viewer.setVisibility(8);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(18, 6, 18, 6);
        linearLayout.setBackgroundColor(INK);
        TextView textView = new TextView(this);
        this.guide = textView;
        textView.setTextColor(-1);
        this.guide.setTextSize(16.0f);
        linearLayout.addView(this.guide, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setGravity(17);
        linearLayout.addView(linearLayout2);
        this.secondary = new Button(this);
        this.action = new Button(this);
        linearLayout2.addView(this.secondary);
        linearLayout2.addView(this.action);
        this.motion = new Button(this);
        this.play = new Button(this);
        linearLayout2.addView(this.motion);
        linearLayout2.addView(this.play);
        this.motion.setOnClickListener(new View.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                OrbitActivity.this.m0lambda$0$devorbitpanoramaOrbitActivity(view);
            }
        });
        this.play.setOnClickListener(new View.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                OrbitActivity.this.m1lambda$1$devorbitpanoramaOrbitActivity(view);
            }
        });
        this.stage.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2, 80));
        setContentView(this.stage);
        this.preview.setSurfaceTextureListener(this);
        this.secondary.setOnClickListener(new View.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                OrbitActivity.this.m12lambda$2$devorbitpanoramaOrbitActivity(view);
            }
        });
        this.action.setOnClickListener(new View.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                OrbitActivity.this.m18lambda$3$devorbitpanoramaOrbitActivity(view);
            }
        });
        refresh();
        this.stage.post(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                OrbitActivity.this.m20lambda$5$devorbitpanoramaOrbitActivity();
            }
        });
    }

    /* renamed from: lambda$0$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m0lambda$0$devorbitpanoramaOrbitActivity(View view) {
        this.motionOn = !this.motionOn;
        this.playing = false;
        this.lastHeading = this.heading;
        this.lastPitch = this.pitch;
        this.immersive.play(false);
        refresh();
    }

    /* renamed from: lambda$1$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m1lambda$1$devorbitpanoramaOrbitActivity(View view) {
        boolean z = !this.playing;
        this.playing = z;
        this.motionOn = false;
        this.immersive.play(z);
        refresh();
    }

    /* renamed from: lambda$2$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m12lambda$2$devorbitpanoramaOrbitActivity(View view) {
        if (this.viewer.getVisibility() != 0 || !this.saved) {
            if (this.capturing || this.viewer.getVisibility() == 0) {
                reset();
                return;
            } else {
                m20lambda$5$devorbitpanoramaOrbitActivity();
                return;
            }
        }
        reset();
        m20lambda$5$devorbitpanoramaOrbitActivity();
    }

    /* renamed from: lambda$3$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m18lambda$3$devorbitpanoramaOrbitActivity(View view) {
        if (this.capturing) {
            captureShot(true);
            return;
        }
        if (this.processing) {
            return;
        }
        if (this.viewer.getVisibility() != 0 || !this.saved || !this.spherical) {
            if (this.viewer.getVisibility() != 0) {
                if (permitted()) {
                    if (this.camera != null) {
                        if (!this.headingReady || this.capturing) {
                            return;
                        }
                        new AlertDialog.Builder(this).setTitle("Capture a full sphere").setMessage("Stand in one spot and rotate around the rear lens. Follow the direction beside the fixed center dot, then hold still. Look up for the ceiling and down for the floor. The map shows the targets left to capture.").setPositiveButton("Start", new DialogInterface.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda18
                            @Override // android.content.DialogInterface.OnClickListener
                            public final void onClick(DialogInterface dialogInterface, int i) {
                                OrbitActivity.this.m19lambda$4$devorbitpanoramaOrbitActivity(dialogInterface, i);
                            }
                        }).setNegativeButton("Back", (DialogInterface.OnClickListener) null).show();
                        return;
                    }
                    openCamera();
                    return;
                }
                requestPermissions(new String[]{"android.permission.CAMERA"}, 1);
                return;
            }
            details();
            return;
        }
        shareTour();
    }

    /* renamed from: lambda$4$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m19lambda$4$devorbitpanoramaOrbitActivity(DialogInterface dialogInterface, int i) {
        begin();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.viewer.getVisibility() != 0 || !this.saved) {
            super.onBackPressed();
        } else {
            reset();
            m20lambda$5$devorbitpanoramaOrbitActivity();
        }
    }

    private boolean permitted() {
        return checkSelfPermission("android.permission.CAMERA") == 0;
    }

    private void refresh() {
        String str;
        boolean z = this.viewer.getVisibility() == 0;
        this.target.setVisibility(this.capturing ? 0 : 8);
        this.secondary.setVisibility(0);
        this.secondary.setText((z && this.saved) ? "Gallery" : z ? "Camera" : this.capturing ? "Cancel" : "My Gallery");
        this.secondary.setEnabled((this.saving || this.processing) ? false : true);
        this.action.setVisibility(this.processing ? 8 : 0);
        this.action.setText(this.capturing ? this.exposing ? "Capturing…" : "Take shot" : z ? this.saved ? "Saved" : "Save panorama" : !permitted() ? "Allow camera" : this.camera == null ? "Open camera" : "Start guided shots");
        this.action.setEnabled(!this.capturing ? !(!z ? !(!permitted() || this.camera == null || (hasPoseSensor() && this.headingReady)) : this.saved || this.saving) : this.exposing);
        boolean z2 = z && this.spherical && this.immersive != null;
        this.motion.setVisibility((!z2 || this.rotation == null) ? 8 : 0);
        this.play.setVisibility(z2 ? 0 : 8);
        this.motion.setText(this.motionOn ? "Gyro on" : "Gyro");
        this.play.setText(this.playing ? "Pause" : "Play");
        if (z && this.saved) {
            this.action.setVisibility(z2 ? 0 : 8);
            this.action.setText("Share");
            this.action.setEnabled(true ^ this.saving);
        }
        Button[] buttonArr = {this.secondary, this.action, this.motion, this.play};
        for (int i = 0; i < 4; i++) {
            Button button = buttonArr[i];
            button.setMinWidth(0);
            button.setMinimumWidth(0);
        }
        if (z2 && !this.saved) {
            this.secondary.setVisibility(8);
        }
        TextView textView = this.guide;
        if (!this.message.isEmpty()) {
            str = this.message;
        } else if (z) {
            str = "Swipe to look around";
        } else if (!hasPoseSensor()) {
            str = "This phone needs a rotation sensor.";
        } else if (permitted()) {
            str = !this.headingReady ? "Hold the phone upright in portrait." : "Hold upright. Follow the capture directions.";
        } else {
            str = "Allow camera access to begin.";
        }
        textView.setText(str);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        this.active = true;
        SphereView sphereView = this.immersive;
        if (sphereView != null) {
            sphereView.onResume();
        }
        Sensor sensor = this.rotation;
        if (sensor != null) {
            this.sensors.registerListener(this, sensor, 1);
        }
        if (this.rotation == null && hasPoseSensor()) {
            this.magnetic = null;
            this.gravity = null;
            this.sensors.registerListener(this, this.gravitySensor, 1);
            this.sensors.registerListener(this, this.magneticSensor, 1);
        }
        openCamera();
    }

    @Override // android.app.Activity
    protected void onPause() {
        this.active = false;
        SphereView sphereView = this.immersive;
        if (sphereView != null) {
            sphereView.onPause();
        }
        this.sensors.unregisterListener(this);
        this.headingReady = false;
        if (this.capturing) {
            this.capturing = false;
            this.panorama = null;
            discardDraft();
            this.message = "Capture interrupted. Start again.";
        }
        closeCamera();
        refresh();
        super.onPause();
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        this.message = permitted() ? "" : "Camera access is required. Enable it in app settings if prompted.";
        openCamera();
        refresh();
    }

    private void openCamera() {
        if (this.galleryOpen || this.processing || !this.active || !permitted() || !this.preview.isAvailable() || this.camera != null || this.viewer.getVisibility() == 0) {
            return;
        }
        try {
            Camera.CameraInfo cameraInfo = new Camera.CameraInfo();
            int i = 0;
            while (i < Camera.getNumberOfCameras()) {
                Camera.getCameraInfo(i, cameraInfo);
                if (cameraInfo.facing == 0) {
                    break;
                } else {
                    i++;
                }
            }
            this.camera = Camera.open(i);
            int rotation = ((cameraInfo.orientation - (getWindowManager().getDefaultDisplay().getRotation() * 90)) + 360) % 360;
            this.camera.setDisplayOrientation(rotation);
            Camera.Parameters parameters = this.camera.getParameters();
            Camera.Size size = (Camera.Size) Collections.min(parameters.getSupportedPreviewSizes(), new Comparator() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda22
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    Camera.Size size2 = (Camera.Size) obj;
                    Camera.Size size3 = (Camera.Size) obj2;
                    compare = Integer.compare(Math.abs(size2.width - 1280) + Math.abs(size2.height - 720), Math.abs(size3.width - 1280) + Math.abs(size3.height - 720));
                    return compare;
                }
            });
            Camera.Size size2 = (Camera.Size) Collections.max(parameters.getSupportedPictureSizes(), new Comparator() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda23
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    int compare;
                    Camera.Size size3 = (Camera.Size) obj;
                    Camera.Size size4 = (Camera.Size) obj2;
                    compare = Long.compare(size3.width * size3.height, size4.width * size4.height);
                    return compare;
                }
            });
            parameters.setPictureSize(size2.width, size2.height);
            parameters.setRotation(0);
            parameters.setJpegQuality(98);
            this.cameraAngle = rotation;
            List<String> supportedFocusModes = parameters.getSupportedFocusModes();
            if (supportedFocusModes != null && supportedFocusModes.contains("continuous-picture")) {
                parameters.setFocusMode("continuous-picture");
            }
            parameters.setPreviewSize(size.width, size.height);
            try {
                this.camera.setParameters(parameters);
            } catch (RuntimeException e) {
                parameters = this.camera.getParameters();
                size = parameters.getPreviewSize();
            }
            boolean z = rotation % 180 != 0;
            int round = (int) Math.round(480.0d * (z ? size.height / size.width : size.width / size.height));
            float f = round;
            float min = Math.min(this.stage.getWidth() / f, this.stage.getHeight() / 480.0f);
            if (min > 0.0f) {
                this.preview.setLayoutParams(new FrameLayout.LayoutParams(Math.round(f * min), Math.round(min * 480.0f), 17));
            }
            double verticalViewAngle = z ? parameters.getVerticalViewAngle() : parameters.getHorizontalViewAngle();
            if (verticalViewAngle <= 10.0d || verticalViewAngle >= 160.0d) {
                verticalViewAngle = 60.0d;
            }
            this.field = verticalViewAngle;
            int max = Math.max(8, (int) Math.ceil(360.0d / (0.6d * verticalViewAngle)));
            this.total = max;
            this.step = 360.0d / max;
            this.focal = round / (Math.tan(Math.toRadians(verticalViewAngle / 2.0d)) * 2.0d);
            this.camera.setPreviewTexture(this.preview.getSurfaceTexture());
            this.camera.startPreview();
        } catch (Exception e2) {
            closeCamera();
            this.message = "Camera unavailable. Close other camera apps and retry.";
        }
        refresh();
    }

    private void closeCamera() {
        Camera camera = this.camera;
        if (camera != null) {
            camera.release();
            this.camera = null;
        }
    }

    private void begin() {
        this.spherical = true;
        this.complete = false;
        this.tourName = "";
        this.description = "";
        File file = new File(getFilesDir(), "draft-" + UUID.randomUUID());
        this.scene = file;
        if (!file.mkdir()) {
            this.message = "Couldn’t start capture. Check available storage.";
            refresh();
            return;
        }
        this.exposing = false;
        this.capturing = true;
        Sphere sphere = new Sphere(this.scene, this.heading, this.field, Math.toDegrees(Math.atan(480.0d / (this.focal * 2.0d)) * 2.0d));
        this.sphere = sphere;
        this.total = sphere.points.size();
        this.aim = this.sphere.nearest(this.heading, this.pitch);
        this.shots = 0;
        this.guidance.aligned = false;
        this.hold.clear();
        this.message = "Shot 1 of " + this.total + " · Hold the phone steady";
        refresh();
    }

    private void discardDraft() {
        final File file = this.scene;
        this.scene = null;
        this.exposing = false;
        if (file == null || !file.getName().startsWith("draft-")) {
            return;
        }
        this.worker.execute(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                OrbitActivity.lambda$8(file);
            }
        });
    }

    static /* synthetic */ void lambda$8(File file) {
        File[] listFiles = file.listFiles();
        if (listFiles != null) {
            for (File file2 : listFiles) {
                file2.delete();
            }
        }
        file.delete();
    }

    private void reset() {
        this.playing = false;
        this.motionOn = false;
        this.saved = false;
        this.capturing = false;
        this.panorama = null;
        discardDraft();
        this.message = "";
        SphereView sphereView = this.immersive;
        if (sphereView != null) {
            this.stage.removeView(sphereView);
            this.immersive = null;
        }
        this.spherical = false;
        this.viewer.setVisibility(8);
        openCamera();
        refresh();
    }

    @Override // android.hardware.SensorEventListener
    public void onSensorChanged(SensorEvent sensorEvent) {
        float[] fArr;
        SphereView sphereView;
        float[] fArr2 = new float[9];
        if (this.rotation != null) {
            SensorManager.getRotationMatrixFromVector(fArr2, sensorEvent.values);
        } else {
            if (sensorEvent.sensor == this.gravitySensor) {
                this.gravity = (float[]) sensorEvent.values.clone();
            }
            if (sensorEvent.sensor == this.magneticSensor) {
                this.magnetic = (float[]) sensorEvent.values.clone();
            }
            float[] fArr3 = this.gravity;
            if (fArr3 == null || (fArr = this.magnetic) == null || !SensorManager.getRotationMatrix(fArr2, null, fArr3, fArr)) {
                return;
            }
        }
        System.arraycopy(fArr2, 0, this.pose, 0, 9);
        this.heading = Math.toDegrees(Math.atan2(-fArr2[2], -fArr2[5]));
        this.pitch = Math.toDegrees(Math.asin(Math.max(-1.0f, Math.min(1.0f, -fArr2[8]))));
        if (this.capturing && !this.exposing) {
            Sphere.Point point = this.sphere.points.get(this.aim);
            this.guidance.update(this.pose, point.yaw, point.pitch);
            this.hold.update(this.pose, SystemClock.elapsedRealtime(), this.guidance.aligned);
        }
        if (this.motionOn && (sphereView = this.immersive) != null && this.headingReady) {
            sphereView.moveBy((float) Sphere.wrap(this.heading - this.lastHeading), (float) (this.pitch - this.lastPitch));
        }
        this.lastHeading = this.heading;
        this.lastPitch = this.pitch;
        if (!this.headingReady) {
            this.headingReady = true;
            refresh();
        }
    }

    @Override // android.hardware.SensorEventListener
    public void onAccuracyChanged(Sensor sensor, int i) {
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
        if (this.capturing && !this.exposing) {
            long elapsedRealtime = SystemClock.elapsedRealtime();
            this.guide.setText("Shot " + (this.shots + 1) + " of " + this.total + " · " + (this.guidance.aligned ? "Hold still" : String.valueOf(this.guidance.direction()) + " · " + Math.round(this.guidance.error) + "°"));
            this.target.invalidate();
            if (!this.guidance.aligned || !this.hold.ready(elapsedRealtime)) {
                return;
            }
            captureShot(false);
        }
    }

    private void captureShot(boolean z) {
        if (!this.capturing || this.exposing || this.camera == null) {
            return;
        }
        if (z && !this.hold.ready(SystemClock.elapsedRealtime())) {
            Toast.makeText(this, "Follow the direction and hold steady", 0).show();
            return;
        }
        this.hold.clear();
        this.exposing = true;
        refresh();
        final File file = this.scene;
        final int i = this.aim;
        final int i2 = this.cameraAngle;
        final Sphere sphere = this.sphere;
        final float[] fArr = (float[]) this.pose.clone();
        try {
            final boolean[] zArr = new boolean[1];
            this.camera.takePicture(new Camera.ShutterCallback() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda15
                @Override // android.hardware.Camera.ShutterCallback
                public final void onShutter() {
                    OrbitActivity.this.m21lambda$9$devorbitpanoramaOrbitActivity(sphere, i, fArr, zArr);
                }
            }, null, new Camera.PictureCallback() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda16
                @Override // android.hardware.Camera.PictureCallback
                public final void onPictureTaken(byte[] bArr, Camera camera) {
                    OrbitActivity.this.m2lambda$10$devorbitpanoramaOrbitActivity(file, zArr, sphere, i, i2, fArr, bArr, camera);
                }
            });
        } catch (RuntimeException e) {
            captureFailed();
        }
    }

    /* renamed from: lambda$9$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m21lambda$9$devorbitpanoramaOrbitActivity(Sphere sphere, int i, float[] fArr, boolean[] zArr) {
        boolean z;
        Sphere.Point point = sphere.points.get(i);
        if (SteadyHold.angle(fArr, this.pose) <= 4.0d) {
            if (Sphere.distance(point, this.heading, this.pitch) <= (Math.abs(point.pitch) == 90.0d ? 8 : 6)) {
                z = false;
                zArr[0] = z;
                System.arraycopy(this.pose, 0, fArr, 0, 9);
            }
        }
        z = true;
        zArr[0] = z;
        System.arraycopy(this.pose, 0, fArr, 0, 9);
    }

    /* renamed from: lambda$10$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m2lambda$10$devorbitpanoramaOrbitActivity(final File file, boolean[] zArr, final Sphere sphere, final int i, final int i2, final float[] fArr, final byte[] bArr, Camera camera) {
        if (!this.capturing || this.scene != file || camera != this.camera) {
            return;
        }
        try {
            camera.startPreview();
            if (zArr[0]) {
                this.exposing = false;
                this.guidance.aligned = false;
                this.hold.clear();
                this.message = "Phone moved. Hold steady to retry this shot.";
                refresh();
                return;
            }
            this.worker.execute(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda19
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m3lambda$11$devorbitpanoramaOrbitActivity(sphere, i, bArr, i2, fArr, file);
                }
            });
        } catch (RuntimeException e) {
            captureFailed();
        }
    }

    /* renamed from: lambda$11$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m3lambda$11$devorbitpanoramaOrbitActivity(final Sphere sphere, final int i, byte[] bArr, int i2, float[] fArr, final File file) {
        try {
            sphere.record(i, bArr, i2, fArr);
            runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m4lambda$12$devorbitpanoramaOrbitActivity(file, sphere, i);
                }
            });
        } catch (Exception | OutOfMemoryError e) {
            runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m5lambda$13$devorbitpanoramaOrbitActivity(file);
                }
            });
        }
    }

    /* renamed from: lambda$12$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m4lambda$12$devorbitpanoramaOrbitActivity(File file, Sphere sphere, int i) {
        if (!this.capturing || this.scene != file) {
            return;
        }
        sphere.points.get(i).done = true;
        this.shots++;
        this.exposing = false;
        this.guidance.aligned = false;
        if (this.shots == this.total) {
            processSphere();
            return;
        }
        this.aim = this.sphere.nearest(this.heading, this.pitch);
        this.message = "Shot " + (this.shots + 1) + " of " + this.total + " · Find the next target";
        refresh();
    }

    /* renamed from: lambda$13$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m5lambda$13$devorbitpanoramaOrbitActivity(File file) {
        if (this.scene == file) {
            captureFailed();
        }
    }

    private void captureFailed() {
        reset();
        closeCamera();
        openCamera();
        this.message = "Capture interrupted. Check storage and start again.";
        refresh();
    }

    private class TargetView extends View {
        private final Paint marker;

        TargetView() {
            super(OrbitActivity.this);
            this.marker = new Paint(1);
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            float width = getWidth() / 2.0f;
            float height = getHeight() / 2.0f;
            float f = getResources().getDisplayMetrics().density;
            float f2 = 20.0f * f;
            this.marker.setStyle(Paint.Style.FILL);
            int i = 0;
            while (true) {
                if (i >= OrbitActivity.this.sphere.points.size()) {
                    break;
                }
                Sphere.Point point = OrbitActivity.this.sphere.points.get(i);
                float wrap = ((float) ((Sphere.wrap(point.yaw - OrbitActivity.this.sphere.points.get(0).yaw) / 180.0d) * width * 0.78d)) + width;
                float height2 = (getHeight() * 0.19f) - ((((float) (point.pitch / 90.0d)) * 34.0f) * f);
                Paint paint = this.marker;
                int r7 = -1;
                if (point.done) {
                    r7 = -12199775;
                } else if (i != OrbitActivity.this.aim) {
                    r7 = -8219752;
                }
                paint.setColor(r7);
                canvas.drawCircle(wrap, height2, (i == OrbitActivity.this.aim ? 4.0f : 2.5f) * f, this.marker);
                i++;
            }
            this.marker.setStyle(Paint.Style.STROKE);
            float f3 = 3.0f * f;
            this.marker.setStrokeWidth(f3);
            this.marker.setColor(-1);
            canvas.drawCircle(width, height, f2, this.marker);
            this.marker.setStyle(Paint.Style.FILL);
            this.marker.setColor(OrbitActivity.this.guidance.aligned ? -12261972 : -15286);
            canvas.drawCircle(width, height, 7.0f * f, this.marker);
            if (OrbitActivity.this.exposing) {
                return;
            }
            if (OrbitActivity.this.guidance.aligned) {
                this.marker.setStyle(Paint.Style.STROKE);
                canvas.drawArc(width - f2, height - f2, width + f2, height + f2, -90.0f, OrbitActivity.this.hold.progress(SystemClock.elapsedRealtime()) * 360.0f, false, this.marker);
                return;
            }
            canvas.save();
            canvas.rotate((float) Math.toDegrees(Math.atan2(-OrbitActivity.this.guidance.up, OrbitActivity.this.guidance.right)), width, height);
            Path path = new Path();
            float f4 = width + f2;
            path.moveTo((14.0f * f) + f4, height);
            float f5 = f4 + f3;
            float f6 = f * 6.0f;
            path.lineTo(f5, height - f6);
            path.lineTo(f5, height + f6);
            path.close();
            canvas.drawPath(path, this.marker);
            canvas.restore();
        }
    }

    private void processSphere() {
        this.capturing = false;
        this.processing = true;
        this.message = "Aligning overlapping photos…";
        closeCamera();
        refresh();
        final Sphere sphere = this.sphere;
        this.worker.execute(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                OrbitActivity.this.m6lambda$14$devorbitpanoramaOrbitActivity(sphere);
            }
        });
    }

    /* renamed from: lambda$14$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m6lambda$14$devorbitpanoramaOrbitActivity(Sphere sphere) {
        try {
            sphere.stitch(new Sphere.Progress() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda11
                @Override // dev.orbit.panorama.Sphere.Progress
                public final void update(int i) {
                    OrbitActivity.this.m7lambda$15$devorbitpanoramaOrbitActivity(i);
                }
            });
            runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m9lambda$17$devorbitpanoramaOrbitActivity();
                }
            });
        } catch (Exception | OutOfMemoryError e) {
            runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda13
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m10lambda$18$devorbitpanoramaOrbitActivity();
                }
            });
        }
    }

    /* renamed from: lambda$15$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m7lambda$15$devorbitpanoramaOrbitActivity(final int i) {
        runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                OrbitActivity.this.m8lambda$16$devorbitpanoramaOrbitActivity(i);
            }
        });
    }

    /* renamed from: lambda$16$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m8lambda$16$devorbitpanoramaOrbitActivity(int i) {
        this.message = "Building your sphere · " + i + "%";
        refresh();
    }

    /* renamed from: lambda$17$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m9lambda$17$devorbitpanoramaOrbitActivity() {
        this.processing = false;
        this.complete = true;
        showPhoto(false);
        if (this.active) {
            details();
        }
    }

    /* renamed from: lambda$18$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m10lambda$18$devorbitpanoramaOrbitActivity() {
        this.processing = false;
        captureFailed();
    }

    private void shareTour() {
        if (this.saving || this.scene == null) {
            return;
        }
        this.saving = true;
        this.message = "Preparing interactive tour…";
        refresh();
        final File file = this.scene;
        final String str = this.tourName;
        this.worker.execute(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                OrbitActivity.this.m11lambda$19$devorbitpanoramaOrbitActivity(file, str);
            }
        });
    }

    /* renamed from: lambda$19$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m11lambda$19$devorbitpanoramaOrbitActivity(File file, final String str) {
        try {
            final Uri create = TourExport.create(this, file, str);
            runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda24
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m13lambda$20$devorbitpanoramaOrbitActivity(create, str);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda25
                @Override // java.lang.Runnable
                public final void run() {
                    OrbitActivity.this.m14lambda$21$devorbitpanoramaOrbitActivity();
                }
            });
        }
    }

    /* renamed from: lambda$20$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m13lambda$20$devorbitpanoramaOrbitActivity(Uri uri, String str) {
        this.saving = false;
        this.message = "Interactive copy in Downloads/Orbit";
        refresh();
        if (!this.active || isFinishing() || isDestroyed()) {
            return;
        }
        Intent type = new Intent("android.intent.action.SEND").setType("text/html");
        type.putExtra("android.intent.extra.STREAM", uri);
        type.setClipData(ClipData.newRawUri(str, uri));
        type.addFlags(1);
        startActivity(Intent.createChooser(type, "Share interactive tour"));
    }

    /* renamed from: lambda$21$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m14lambda$21$devorbitpanoramaOrbitActivity() {
        this.saving = false;
        this.message = "Export failed. Check free space and retry.";
        refresh();
    }

    private void details() {
        if (!this.spherical) {
            save();
            return;
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(36, 12, 36, 0);
        final EditText editText = new EditText(this);
        final EditText editText2 = new EditText(this);
        editText.setSingleLine();
        editText.setHint("Tour name");
        editText.setText(this.tourName);
        editText2.setHint("Description (optional)");
        linearLayout.addView(editText);
        linearLayout.addView(editText2);
        new AlertDialog.Builder(this).setTitle("Save your 360° tour").setView(linearLayout).setNegativeButton("Review", (DialogInterface.OnClickListener) null).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda7
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                OrbitActivity.this.m15lambda$22$devorbitpanoramaOrbitActivity(editText, editText2, dialogInterface, i);
            }
        }).show();
    }

    /* renamed from: lambda$22$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m15lambda$22$devorbitpanoramaOrbitActivity(EditText editText, EditText editText2, DialogInterface dialogInterface, int i) {
        String trim = editText.getText().toString().trim();
        this.tourName = trim;
        if (trim.isEmpty()) {
            this.tourName = "Room panorama";
        }
        this.description = editText2.getText().toString().trim();
        save();
    }

    private void showPhoto(boolean z) {
        String str;
        File file;
        this.saved = z;
        if (z && this.spherical && (file = this.scene) != null) {
            OrbitViewer.show(this, file, this.tourName);
            return;
        }
        this.message = z ? "Saved panorama  ·  Swipe to explore" : "";
        if (this.spherical) {
            SphereView sphereView = new SphereView(this, this.scene);
            this.immersive = sphereView;
            FrameLayout frameLayout = this.stage;
            frameLayout.addView(sphereView, frameLayout.indexOfChild(this.viewer) + 1, new FrameLayout.LayoutParams(-1, -1));
            if (z) {
                str = String.valueOf(this.tourName) + (this.description.isEmpty() ? "" : " · " + this.description);
            } else {
                str = "Drag to look around, up or down";
            }
            this.message = str;
        }
        this.viewer.resetView();
        this.viewer.offset = 0.0f;
        this.viewer.setVisibility(0);
        this.viewer.invalidate();
        closeCamera();
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:52:0x0116  */
    /* JADX WARN: Removed duplicated region for block: B:58:0x0121  */
    /* renamed from: openSaved, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void m20lambda$5$devorbitpanoramaOrbitActivity() {
        boolean queryFailed = false;
        this.galleryOpen = true;
        closeCamera();
        ArrayList<String> arrayList = new ArrayList<>();
        final ArrayList<Uri> arrayList2 = new ArrayList<>();
        final ArrayList<File> arrayList3 = new ArrayList<>();
        File[] listFiles = getFilesDir().listFiles(new FileFilter() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda8
            @Override // java.io.FileFilter
            public final boolean accept(File file) {
                return OrbitActivity.lambda$23(file);
            }
        });
        if (listFiles != null) {
            Arrays.sort(listFiles, Collections.reverseOrder());
            for (File file : listFiles) {
                arrayList3.add(file);
                String str = "Tour";
                try (FileInputStream fileInputStream = new FileInputStream(new File(file, "scene.properties"))) {
                    Properties properties = new Properties();
                    properties.load(fileInputStream);
                    str = properties.getProperty("name", "Tour");
                } catch (IOException e) {
                }
                arrayList.add(String.valueOf(str) + " · " + ((Object) DateFormat.format("MMM d, h:mm a", file.lastModified())));
            }
        }
        Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        try (Cursor query = getContentResolver().query(uri, new String[]{"_id", "_display_name", "date_added"}, "relative_path=? AND is_pending=0", new String[]{"Pictures/Orbit/"}, "date_added DESC")) {
            while (query != null && query.moveToNext()) {
                arrayList2.add(ContentUris.withAppendedId(uri, query.getLong(0)));
                arrayList.add(DateFormat.format("MMM d, yyyy · h:mm:ss a", query.getLong(2) * 1000).toString());
            }
        } catch (RuntimeException e2) {
            queryFailed = true;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle("My Gallery");
        if (!arrayList.isEmpty()) {
            builder.setAdapter(new TourCards(this, arrayList, arrayList3, arrayList2), new DialogInterface.OnClickListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda9
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    OrbitActivity.this.m16lambda$24$devorbitpanoramaOrbitActivity(arrayList3, arrayList2, dialogInterface, i);
                }
            });
        } else {
            builder.setMessage(queryFailed ? "No saved tours found. Older photos could not be loaded." : "Your saved 360° tours will appear here. Tap Open camera to capture your first room.");
        }
        builder.setNegativeButton("Open camera", (DialogInterface.OnClickListener) null);
        AlertDialog show = builder.show();
        show.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: dev.orbit.panorama.OrbitActivity$$ExternalSyntheticLambda10
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                OrbitActivity.this.m17lambda$25$devorbitpanoramaOrbitActivity(dialogInterface);
            }
        });
        if (show.getWindow() != null) {
            show.getWindow().setLayout(-1, -1);
        }
    }

    static /* synthetic */ boolean lambda$23(File file) {
        return file.isDirectory() && file.getName().startsWith("tour-");
    }

    /* renamed from: lambda$24$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m16lambda$24$devorbitpanoramaOrbitActivity(ArrayList arrayList, ArrayList arrayList2, DialogInterface dialogInterface, int i) {
        String str = "";
        Throwable th = null;
        if (i < arrayList.size()) {
            File file = (File) arrayList.get(i);
            try (FileInputStream fileInputStream = new FileInputStream(new File(file, "scene.properties"))) {
                Properties properties = new Properties();
                properties.load(fileInputStream);
                this.shots = Integer.parseInt(properties.getProperty("count"));
                this.step = Double.parseDouble(properties.getProperty("step"));
                this.tileWidth = Integer.parseInt(properties.getProperty("width"));
                this.tileHeight = Integer.parseInt(properties.getProperty("height"));
                this.spherical = "sphere".equals(properties.getProperty("format"));
                this.tourName = properties.getProperty("name", "Tour");
                this.description = properties.getProperty("description", "");
                this.complete = Boolean.parseBoolean(properties.getProperty("complete"));
                this.scene = file;
                showPhoto(true);
                return;
            } catch (Exception e) {
                this.message = "Couldn’t open this tour.";
                refresh();
                return;
            }
        }
        int size = i - arrayList.size();
        try (InputStream openInputStream = getContentResolver().openInputStream((Uri) arrayList2.get(size))) {
            Bitmap decodeStream = BitmapFactory.decodeStream(openInputStream);
            if (decodeStream == null) {
                throw new IOException();
            }
            this.panorama = decodeStream;
            boolean z = false;
            try (Cursor query = getContentResolver().query((Uri) arrayList2.get(size), new String[]{"_display_name"}, null, null, null)) {
                if (query != null && query.moveToFirst()) {
                    str = query.getString(0);
                }
            }
            if (!str.startsWith("Orbit-wide-")) {
                z = true;
            }
            this.complete = z;
            showPhoto(true);
        } catch (Exception e2) {
            this.message = "Couldn’t open this photo.";
            refresh();
            return;
        }
    }

    /* renamed from: lambda$25$dev-orbit-panorama-OrbitActivity, reason: not valid java name */
    /* synthetic */ void m17lambda$25$devorbitpanoramaOrbitActivity(DialogInterface dialogInterface) {
        this.galleryOpen = false;
        openCamera();
        refresh();
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int i, int i2) {
        openCamera();
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int i, int i2) {
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
        closeCamera();
        return true;
    }

    private void save() {
        if (this.saved || this.scene == null) {
            return;
        }
        Properties properties = new Properties();
        properties.setProperty("count", Integer.toString(this.shots));
        properties.setProperty("step", Double.toString(this.step));
        properties.setProperty("width", Integer.toString(this.tileWidth));
        properties.setProperty("height", Integer.toString(this.tileHeight));
        properties.setProperty("complete", Boolean.toString(this.complete));
        if (this.spherical) {
            properties.setProperty("format", "sphere");
            properties.setProperty("name", this.tourName);
            properties.setProperty("description", this.description);
        }
        File file = new File(getFilesDir(), "tour-" + System.currentTimeMillis());
        try (FileOutputStream fileOutputStream = new FileOutputStream(new File(this.scene, "scene.properties"))) {
            properties.store(fileOutputStream, "Orbit cylindrical scene");
        } catch (IOException e) {
            this.message = "Couldn’t save. Check free space and try again.";
            refresh();
            return;
        }
        try {
            if (!this.scene.renameTo(file)) {
                throw new IOException();
            }
            this.scene = file;
            this.saved = true;
            SphereView sphereView = this.immersive;
            if (sphereView != null) {
                sphereView.relocate(file);
            }
            this.message = "Saved · " + this.tourName + " · 4320 × 2160";
            refresh();
        } catch (IOException e2) {
            this.message = "Couldn’t save. Check free space and try again.";
            refresh();
        }
    }

    private class PanoramaView extends View {
        float last;
        float lastY;
        float offset;
        final LruCache<Integer, Bitmap> tiles;
        double vertical;
        double yaw;

        void resetView() {
            this.tiles.evictAll();
            this.yaw = 0.0d;
            this.vertical = 0.0d;
        }

        Bitmap tile(int i) {
            Bitmap bitmap = this.tiles.get(Integer.valueOf(i));
            if (bitmap == null && (bitmap = BitmapFactory.decodeFile(new File(OrbitActivity.this.scene, String.valueOf(i) + ".png").getPath())) != null) {
                this.tiles.put(Integer.valueOf(i), bitmap);
            }
            return bitmap;
        }

        void drawTour(Canvas canvas) {
            double d;
            RectF rectF;
            int i;
            double d2;
            double d3 = OrbitActivity.this.shots * OrbitActivity.this.step;
            double radians = OrbitActivity.this.tileWidth / Math.toRadians(OrbitActivity.this.step);
            double max = Math.max(getWidth() * 0.85d, (getHeight() * radians) / OrbitActivity.this.tileHeight);
            double d4 = 2.0d;
            double degrees = Math.toDegrees(Math.atan(getWidth() / (max * 2.0d)));
            if (!OrbitActivity.this.complete) {
                this.yaw = Math.max(Math.min(degrees, d3 / 2.0d), Math.min(d3 - degrees, this.yaw));
            }
            Rect rect = new Rect();
            RectF rectF2 = new RectF();
            int i2 = 0;
            while (i2 < getWidth()) {
                int i3 = i2;
                double atan = Math.atan((i2 - (getWidth() / d4)) / max);
                double degrees2 = this.yaw + Math.toDegrees(atan);
                if (OrbitActivity.this.complete) {
                    degrees2 = ((degrees2 % d3) + d3) % d3;
                }
                if (degrees2 < 0.0d) {
                    d = d3;
                    rectF = rectF2;
                    i = i3;
                    d2 = 2.0d;
                } else if (degrees2 >= d3) {
                    d = d3;
                    rectF = rectF2;
                    i = i3;
                    d2 = 2.0d;
                } else {
                    int i4 = (int) (degrees2 / OrbitActivity.this.step);
                    Bitmap tile = tile(i4);
                    if (tile == null) {
                        d = d3;
                        rectF = rectF2;
                        i = i3;
                        d2 = 2.0d;
                    } else {
                        d = d3;
                        int min = Math.min(OrbitActivity.this.tileWidth - 1, (int) (((degrees2 - (i4 * OrbitActivity.this.step)) * OrbitActivity.this.tileWidth) / OrbitActivity.this.step));
                        double cos = OrbitActivity.this.tileHeight * (max / (Math.cos(atan) * radians));
                        d2 = 2.0d;
                        double height = ((getHeight() - cos) / 2.0d) + (this.vertical * Math.max(0.0d, (cos - getHeight()) / 2.0d));
                        rect = rect;
                        rect.set(min, 0, Math.min(OrbitActivity.this.tileWidth, min + Math.max(1, (int) Math.ceil((((4.0d * radians) * Math.cos(atan)) * Math.cos(atan)) / max))), OrbitActivity.this.tileHeight);
                        i = i3;
                        rectF = rectF2;
                        rectF.set(i, (float) height, i + 4, (float) (height + cos));
                        canvas.drawBitmap(tile, rect, rectF, OrbitActivity.this.paint);
                    }
                }
                rectF2 = rectF;
                d4 = d2;
                i2 = i + 4;
                d3 = d;
            }
        }

        PanoramaView() {
            super(OrbitActivity.this);
            this.tiles = new LruCache<>(5);
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            if (OrbitActivity.this.spherical) {
                return;
            }
            if (OrbitActivity.this.scene != null) {
                drawTour(canvas);
                return;
            }
            if (OrbitActivity.this.panorama == null) {
                return;
            }
            float width = OrbitActivity.this.panorama.getWidth() * (getHeight() / OrbitActivity.this.panorama.getHeight());
            if (!OrbitActivity.this.complete) {
                this.offset = width <= ((float) getWidth()) ? (getWidth() - width) / 2.0f : Math.min(0.0f, Math.max(getWidth() - width, this.offset));
                canvas.drawColor(-15853285);
                Bitmap bitmap = OrbitActivity.this.panorama;
                float f = this.offset;
                canvas.drawBitmap(bitmap, (Rect) null, new RectF(f, 0.0f, width + f, getHeight()), OrbitActivity.this.paint);
                return;
            }
            float f2 = (((this.offset % width) + width) % width) - width;
            while (f2 < getWidth()) {
                float f3 = f2 + width;
                canvas.drawBitmap(OrbitActivity.this.panorama, (Rect) null, new RectF(f2, 0.0f, f3, getHeight()), OrbitActivity.this.paint);
                f2 = f3;
            }
        }

        @Override // android.view.View
        public boolean onTouchEvent(MotionEvent motionEvent) {
            if (motionEvent.getActionMasked() == 2) {
                if (OrbitActivity.this.scene != null) {
                    this.yaw -= ((motionEvent.getX() - this.last) * 55.0f) / Math.max(1, getWidth());
                    this.vertical = Math.max(-1.0d, Math.min(1.0d, this.vertical + (((motionEvent.getY() - this.lastY) * 2.0f) / getHeight())));
                } else {
                    this.offset += motionEvent.getX() - this.last;
                }
                invalidate();
            }
            this.last = motionEvent.getX();
            this.lastY = motionEvent.getY();
            return true;
        }
    }
}
