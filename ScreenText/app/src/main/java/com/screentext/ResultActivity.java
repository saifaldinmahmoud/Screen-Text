package com.screentext;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.widget.*;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
public class ResultActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setFitsSystemWindows(true);
    Button copy = new Button(this);
    copy.setText("نسخ الكل");
    EditText text = new EditText(this);
    text.setHint("جارٍ قراءة النص…");
    text.setGravity(android.view.Gravity.TOP);
    box.addView(copy);
    box.addView(text, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(box);
    copy.setOnClickListener(v -> {
      getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("text", text.getText()));
      Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
    });
    new Thread(() -> {
      String result;
      try { result = read(); } catch (Exception e) { result = "حدث خطأ: " + e.getMessage(); }
      String r = result;
      runOnUiThread(() -> { text.setText(r); text.setHint("لم يتم العثور على نص"); });
    }).start();
  }

  private String read() throws IOException {
    File dir = new File(getFilesDir(), "tessdata");
    dir.mkdirs();
    for (String name : new String[]{"ara.traineddata", "eng.traineddata"}) {
      File f = new File(dir, name), tmp = new File(dir, name + ".tmp");
      if (f.exists()) continue;
      try (InputStream in = getAssets().open("tessdata/" + name); OutputStream out = new FileOutputStream(tmp)) {
        byte[] buf = new byte[65536]; int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      }
      if (!tmp.renameTo(f)) throw new IOException("copy failed");
    }
    File shotFile = new File(getCacheDir(), "shot.png");
    Bitmap src = BitmapFactory.decodeFile(shotFile.getPath());
    shotFile.delete();
    if (src == null) throw new IOException("no image");

    // grayscale, 1.5x upscale, invert dark screens
    long sum = 0; int count = 0;
    for (int y = 0; y < src.getHeight(); y += 20)
      for (int x = 0; x < src.getWidth(); x += 20) { sum += Color.green(src.getPixel(x, y)); count++; }
    ColorMatrix cm = new ColorMatrix(); cm.setSaturation(0);
    if (sum / count < 110)
      cm.postConcat(new ColorMatrix(new float[]{-1,0,0,0,255, 0,-1,0,0,255, 0,0,-1,0,255, 0,0,0,1,0}));
    Bitmap big = Bitmap.createBitmap(src.getWidth() * 3 / 2, src.getHeight() * 3 / 2, Bitmap.Config.ARGB_8888);
    Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    paint.setColorFilter(new ColorMatrixColorFilter(cm));
    new Canvas(big).drawBitmap(src, null, new Rect(0, 0, big.getWidth(), big.getHeight()), paint);

    TessBaseAPI api = new TessBaseAPI();
    try {
      if (!api.init(getFilesDir().getPath(), "ara+eng")) throw new IOException("OCR init failed");
      api.setImage(big);
      return api.getUTF8Text();
    } finally { api.recycle(); }
  }
}
