package local.mc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class AppBlockVpnService extends VpnService {
    static final String ACTION_UPDATE = "local.mc.appblock.UPDATE";
    static final String ACTION_STOP = "local.mc.appblock.STOP";
    static final String EXTRA_APPS = "apps";
    private static final String CHANNEL_ID = "nabd_app_block";
    private static final int NOTIF_ID = 902;

    interface Listener {
        void onAppBlockChanged();
    }

    static volatile boolean running;
    static volatile String lastError = "";
    static volatile Set<String> activeApps = Collections.emptySet();
    static volatile Listener listener;

    private ParcelFileDescriptor tun;
    private Thread drainThread;
    private volatile boolean active;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_STOP;
        if (ACTION_STOP.equals(action)) {
            lastError = "";
            shutdown();
            stopSelf();
            return START_NOT_STICKY;
        }
        ArrayList<String> list = intent != null ? intent.getStringArrayListExtra(EXTRA_APPS) : null;
        if (list == null || list.isEmpty()) {
            lastError = "";
            shutdown();
            stopSelf();
            return START_NOT_STICKY;
        }
        applyApps(new HashSet<>(list));
        return START_STICKY;
    }

    @Override
    public void onRevoke() {
        lastError = "تم سحب صلاحية الـ VPN من النظام";
        shutdown();
        stopSelf();
    }

    @Override
    public void onDestroy() {
        shutdown();
        super.onDestroy();
    }

    private void applyApps(Set<String> pkgs) {
        lastError = "";
        closeTunOnly();
        try {
            Builder b = new Builder();
            b.setSession("نبض - تقييد التطبيقات");
            b.setMtu(1500);
            b.setBlocking(true);
            b.addAddress("10.8.0.2", 32);
            b.addRoute("0.0.0.0", 0);
            b.addDnsServer("10.8.0.1");
            try {
                b.addAddress("fd00:10:8::2", 128);
                b.addRoute("::", 0);
            } catch (Exception ignored) {
            }

            int added = 0;
            for (String pkg : pkgs) {
                if (pkg == null || pkg.isEmpty() || pkg.equals(getPackageName())) continue;
                try {
                    b.addAllowedApplication(pkg);
                    added++;
                } catch (PackageManager.NameNotFoundException ignored) {
                }
            }
            if (added == 0) {
                lastError = "لم يُعثر على التطبيق المحدد";
                shutdown();
                stopSelf();
                return;
            }

            tun = b.establish();
            if (tun == null) {
                lastError = "تعذّر إنشاء نفق الـ VPN (تأكد من عدم تشغيل VPN آخر)";
                shutdown();
                stopSelf();
                return;
            }

            activeApps = Collections.unmodifiableSet(pkgs);
            active = true;
            running = true;
            startForegroundNotification(added);
            notifyListener();

            final ParcelFileDescriptor pfd = tun;
            drainThread = new Thread(() -> drainTun(pfd), "nabd-app-block");
            drainThread.start();
        } catch (Exception e) {
            lastError = "تعذّر تشغيل الحجب: " + e.getClass().getSimpleName();
            shutdown();
            stopSelf();
        }
    }

    private void drainTun(ParcelFileDescriptor pfd) {
        byte[] buf = new byte[4096];
        try (FileInputStream in = new FileInputStream(pfd.getFileDescriptor())) {
            while (active && !Thread.currentThread().isInterrupted()) {
                if (in.read(buf) < 0) break;
            }
        } catch (IOException ignored) {
        }
    }

    private void startForegroundNotification(int count) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                    NotificationChannel ch = new NotificationChannel(
                            CHANNEL_ID, "تقييد التطبيقات", NotificationManager.IMPORTANCE_LOW);
                    ch.setShowBadge(false);
                    nm.createNotificationChannel(ch);
                }
            }
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            Intent openIntent = new Intent(this, Main.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent openPi = PendingIntent.getActivity(this, 0, openIntent, piFlags);

            Intent stopIntent = new Intent(this, AppBlockVpnService.class).setAction(ACTION_STOP);
            PendingIntent stopPi = PendingIntent.getService(this, 2, stopIntent, piFlags);

            Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            nb.setContentTitle("نبض • تقييد التطبيقات")
                    .setContentText("محجوب عن الإنترنت: " + count + " تطبيق")
                    .setSmallIcon(app.mc801a.signalmonitor.R.drawable.radio)
                    .setOngoing(true)
                    .setContentIntent(openPi)
                    .addAction(0, "فك الحجب عن الكل", stopPi);
            startForeground(NOTIF_ID, nb.build());
        } catch (Exception ignored) {
        }
    }

    private void closeTunOnly() {
        active = false;
        if (drainThread != null) {
            drainThread.interrupt();
            drainThread = null;
        }
        if (tun != null) {
            try {
                tun.close();
            } catch (IOException ignored) {
            }
            tun = null;
        }
    }

    private void shutdown() {
        closeTunOnly();
        running = false;
        activeApps = Collections.emptySet();
        try {
            stopForeground(true);
        } catch (Exception ignored) {
        }
        notifyListener();
    }

    private static void notifyListener() {
        Listener l = listener;
        if (l != null) l.onAppBlockChanged();
    }
}
