package com.screentext;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;
import android.widget.Toast;
import java.io.*;
import java.nio.ByteBuffer;
public class CaptureActivity extends Activity {
  private final Handler h = new Handler(Looper.getMainLooper());
  private MediaProjectionManager manager;
  private MediaProjection projection;
  private VirtualDisplay display;
  private ImageReader reader;
  private boolean done;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    manager = getSystemService(MediaProjectionManager.class);
    Intent ask = Build.VERSION.SDK_INT >= 34
        ? manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        : manager.createScreenCaptureIntent();
    startActivityForResult(ask, 1);
  }

  @Override protected void onActivityResult(int req, int code, Intent data) {
    if (code != RESULT_OK) { finish(); return; }
    Intent s = new Intent(this, CaptureService.class);
    if (Build.VERSION.SDK_INT >= 26) startForegroundService(s); else startService(s);
    h.postDelayed(() -> capture(code, data), 800);
  }

  private void capture(int code, Intent data) {
    if (!CaptureService.ready) { h.postDelayed(() -> capture(code, data), 100); return; }
    DisplayMetrics m = new DisplayMetrics();
    getWindowManager().getDefaultDisplay().getRealMetrics(m);
    projection = manager.getMediaProjection(code, data);
    projection.registerCallback(new MediaProjection.Callback() {}, h);
    reader = ImageReader.newInstance(m.widthPixels, m.heightPixels, PixelFormat.RGBA_8888, 2);
    reader.setOnImageAvailableListener(r -> {
      if (done) return;
      try (Image img = r.acquireLatestImage()) {
        if (img == null) return;
        done = true;
        Image.Plane p = img.getPlanes()[0];
        ByteBuffer buf = p.getBuffer();
        Bitmap full = Bitmap.createBitmap(p.getRowStride() / p.getPixelStride(), img.getHeight(), Bitmap.Config.ARGB_8888);
        full.copyPixelsFromBuffer(buf);
        Bitmap shot = Bitmap.createBitmap(full, 0, 0, img.getWidth(), img.getHeight());
        try (FileOutputStream out = new FileOutputStream(new File(getCacheDir(), "shot.png"))) {
          shot.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        startActivity(new Intent(this, ResultActivity.class));
      } catch (IOException e) {
        Toast.makeText(this, "فشل الالتقاط", Toast.LENGTH_LONG).show();
      }
      finish();
    }, h);
    display = projection.createVirtualDisplay("shot", m.widthPixels, m.heightPixels, m.densityDpi,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, h);
  }

  @Override protected void onDestroy() {
    h.removeCallbacksAndMessages(null);
    if (display != null) display.release();
    if (projection != null) projection.stop();
    if (reader != null) reader.close();
    stopService(new Intent(this, CaptureService.class));
    super.onDestroy();
  }
}
