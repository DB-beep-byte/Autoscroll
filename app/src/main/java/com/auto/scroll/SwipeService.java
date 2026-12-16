package com.auto.scroll;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import java.util.Random;

public class SwipeService extends AccessibilityService {
    static volatile boolean running = false;
    static SwipeService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private String fg = "";

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            if (isTikTok(fg)) swipe();
            SharedPreferences p = getSharedPreferences("s", Context.MODE_PRIVATE);
            int sec = p.getInt("sec", 8);
            long delay = sec * 1000L + rnd.nextInt(1500);
            h.postDelayed(this, delay);
        }
    };

    private static boolean isTikTok(String p) {
        p = p.toLowerCase();
        return p.contains("musically") || p.contains("trill") || p.contains("tiktok") || p.contains("ugc");
    }

    private void swipe() {
        DisplayMetrics m = getResources().getDisplayMetrics();
        float x = m.widthPixels * (0.45f + rnd.nextFloat() * 0.1f);
        float y1 = m.heightPixels * 0.75f, y2 = m.heightPixels * 0.25f;
        Path path = new Path();
        path.moveTo(x, y1);
        path.lineTo(x + rnd.nextInt(30) - 15, y2);
        GestureDescription.Builder b = new GestureDescription.Builder();
        b.addStroke(new GestureDescription.StrokeDescription(path, 0, 200 + rnd.nextInt(150)));
        dispatchGesture(b.build(), null, null);
    }

    static void setRunning(boolean on) {
        running = on;
        if (instance != null) {
            instance.h.removeCallbacks(instance.tick);
            if (on) instance.h.postDelayed(instance.tick, 1500);
        }
    }

    @Override protected void onServiceConnected() { instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() != null) fg = e.getPackageName().toString();
    }
    @Override public void onInterrupt() {}
    @Override public boolean onUnbind(android.content.Intent i) { running = false; instance = null; return super.onUnbind(i); }
}
