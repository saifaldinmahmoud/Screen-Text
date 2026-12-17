package com.screentext;
import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
public class MainActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    TextView t = new TextView(this);
    t.setText("اسحب لوحة الإعدادات السريعة، واضغط تعديل، وأضف زر «نسخ النص».\n\nبعدها افتح أي شاشة واضغط الزر، ووافق على تصوير الشاشة كلها.\n\nالتطبيق يعمل بدون إنترنت.");
    t.setTextSize(20); t.setPadding(48, 96, 48, 48);
    setContentView(t);
  }
}
