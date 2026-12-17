package com.screentext;
import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
public class CaptureService extends Service {
  static volatile boolean ready;
  @Override public int onStartCommand(Intent i, int f, int id) {
    if (Build.VERSION.SDK_INT >= 26)
      getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("c", "Capture", NotificationManager.IMPORTANCE_LOW));
    Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "c") : new Notification.Builder(this);
    Notification n = b.setSmallIcon(android.R.drawable.ic_menu_crop).setContentTitle("جارٍ التقاط الشاشة").build();
    if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
    else startForeground(1, n);
    ready = true;
    return START_NOT_STICKY;
  }
  @Override public void onDestroy() { ready = false; }
  @Override public IBinder onBind(Intent i) { return null; }
}
