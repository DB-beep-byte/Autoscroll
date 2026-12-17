package com.auto.scroll;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.Toast;
import java.util.List;
import java.util.Random;

public class SwipeService extends AccessibilityService {
    static volatile boolean running = false;
    static SwipeService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private String fg = "";
    private Button overlay;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            if (isTikTok(fg)) swipe();
            SharedPreferences p = getSharedPreferences("s", Context.MODE_PRIVATE);
            int sec = p.getInt("sec", 8);
            h.postDelayed(this, sec * 1000L + rnd.nextInt(1500));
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

    // ---- like + repost ----
    private AccessibilityNodeInfo find(String[] keys, String[] skip) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        for (String k : keys) {
            List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByText(k);
            if (list == null) continue;
            for (AccessibilityNodeInfo n : list) {
                CharSequence d = n.getContentDescription(), t = n.getText();
                String s = ((d == null ? "" : d.toString()) + " " + (t == null ? "" : t.toString())).toLowerCase();
                boolean bad = false;
                for (String x : skip) if (s.contains(x)) bad = true;
                if (bad) continue;
                AccessibilityNodeInfo c = n;
                while (c != null && !c.isClickable()) c = c.getParent();
                if (c != null) return c;
            }
        }
        return null;
    }

    private void likeAndRepost() {
        String[] noSkip = new String[]{"unlike", "comment", "коммент", "убрать"};
        AccessibilityNodeInfo like = find(new String[]{"Like", "Нравится", "Лайк"}, noSkip);
        if (like != null) like.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        h.postDelayed(() -> {
            AccessibilityNodeInfo share = find(new String[]{"Share", "Поделиться"}, new String[]{});
            if (share == null) { Toast.makeText(this, "Кнопка «Поделиться» не найдена", Toast.LENGTH_SHORT).show(); return; }
            share.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            tryRepost(0);
        }, 500);
    }

    private void tryRepost(final int attempt) {
        h.postDelayed(() -> {
            AccessibilityNodeInfo rp = find(new String[]{"Repost", "Репост"}, new String[]{"remove", "убрать"});
            if (rp != null) { rp.performAction(AccessibilityNodeInfo.ACTION_CLICK); return; }
            if (attempt < 2) tryRepost(attempt + 1);
            else {
                Toast.makeText(this, "«Репост» не найден", Toast.LENGTH_SHORT).show();
                performGlobalAction(GLOBAL_ACTION_BACK);
            }
        }, 800);
    }

    private void showOverlay() {
        if (overlay != null) return;
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        overlay = new Button(this);
        overlay.setText("♥↗");
        overlay.setTextSize(22);
        overlay.setAlpha(0.85f);
        overlay.setOnClickListener(v -> likeAndRepost());
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        overlay.setVisibility(View.GONE);
        wm.addView(overlay, lp);
    }

    static void setRunning(boolean on) {
        running = on;
        if (instance != null) {
            instance.h.removeCallbacks(instance.tick);
            if (on) instance.h.postDelayed(instance.tick, 1500);
        }
    }

    @Override protected void onServiceConnected() { instance = this; showOverlay(); }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String p = e.getPackageName().toString();
        if (p.equals(getPackageName()) || p.equals("com.android.systemui")) return;
        fg = p;
        if (overlay != null) overlay.setVisibility(isTikTok(fg) ? View.VISIBLE : View.GONE);
    }

    @Override public void onInterrupt() {}

    @Override public boolean onUnbind(android.content.Intent i) {
        running = false; instance = null;
        try { if (overlay != null) ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(overlay); } catch (Exception ignored) {}
        overlay = null;
        return super.onUnbind(i);
    }
}
