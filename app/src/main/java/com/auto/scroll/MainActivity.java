package com.auto.scroll;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences p = getSharedPreferences("s", Context.MODE_PRIVATE);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 80, 48, 48);
        l.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView t = new TextView(this);
        t.setText("1) Включи «АвтоЛисталка» в спецвозможностях\n2) Задай паузу между видео\n3) Жми «Старт» и открой ТикТок");
        t.setTextSize(16);
        l.addView(t);

        Button acc = new Button(this);
        acc.setText("Открыть спецвозможности");
        acc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        l.addView(acc);

        final TextView lbl = new TextView(this);
        lbl.setTextSize(18);
        lbl.setPadding(0, 48, 0, 0);
        l.addView(lbl);
        SeekBar sb = new SeekBar(this);
        sb.setMax(57);
        sb.setProgress(p.getInt("sec", 8) - 3);
        lbl.setText("Пауза: " + p.getInt("sec", 8) + " сек");
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean u) {
                p.edit().putInt("sec", v + 3).apply();
                lbl.setText("Пауза: " + (v + 3) + " сек");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        l.addView(sb);

        final Button go = new Button(this);
        go.setText(SwipeService.running ? "Стоп" : "Старт");
        go.setOnClickListener(v -> {
            if (SwipeService.instance == null) {
                Toast.makeText(this, "Сначала включи службу в спецвозможностях", Toast.LENGTH_LONG).show();
                return;
            }
            boolean on = !SwipeService.running;
            SwipeService.setRunning(on);
            go.setText(on ? "Стоп" : "Старт");
            if (on) openTikTok();
        });
        l.addView(go);
        setContentView(l);
    }

    private void openTikTok() {
        for (String pkg : new String[]{"com.zhiliaoapp.musically", "com.ss.android.ugc.trill"}) {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) { startActivity(i); return; }
        }
        Toast.makeText(this, "ТикТок не найден", Toast.LENGTH_LONG).show();
    }
}
