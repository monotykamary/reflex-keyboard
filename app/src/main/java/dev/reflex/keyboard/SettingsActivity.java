package dev.reflex.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;

public final class SettingsActivity extends Activity {
    private static final int[] LABELS = {R.string.height, R.string.theme, R.string.delay, R.string.rate,
        R.string.slide, R.string.hold, R.string.preview, R.string.dynamic, R.string.repeat,
        R.string.haptics, R.string.sound, R.string.paste, R.string.motion, R.string.private_mode};
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("keyboard", MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(0xff10131b);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        body.setPadding(pad,pad,pad,pad);
        scroll.addView(body);
        TextView title = new TextView(this);
        title.setText(R.string.keyboard_settings);
        title.setTextSize(24);
        body.addView(title);
        int i = 0;
        for (String[] options : Preferences.CHOICES) {
            String name = getString(LABELS[i++]);
            String key = options[0];
            Button choice = new Button(this);
            choice.setAllCaps(false);
            choice.setText(getString(R.string.value_format, name, prefs.getString(key, options[1])));
            choice.setOnClickListener(v -> {
                String[] items = java.util.Arrays.copyOfRange(options, 1, options.length);
                int selected = java.util.Arrays.asList(items).indexOf(prefs.getString(key, items[0]));
                new AlertDialog.Builder(this).setTitle(name).setSingleChoiceItems(items, selected, (dialog,index) -> {
                    prefs.edit().putString(key, items[index]).apply();
                    choice.setText(getString(R.string.value_format, name, items[index]));
                    dialog.dismiss();
                }).show();
            });
            body.addView(choice);
        }
        for (String key : Preferences.FLAGS) {
            Switch toggle = new Switch(this);
            toggle.setText(LABELS[i++]);
            toggle.setMinHeight(Math.round(50 * getResources().getDisplayMetrics().density));
            toggle.setChecked(Preferences.enabled(prefs, key));
            toggle.setOnCheckedChangeListener((v,on) -> prefs.edit().putBoolean(key,on).apply());
            body.addView(toggle);
        }
        TextView note = new TextView(this);
        note.setText(R.string.private_note);
        body.addView(note);
        Button reset = new Button(this);
        reset.setText(R.string.reset);
        reset.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage(R.string.reset_confirm)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.reset,(dialog,id) -> {
                prefs.edit().clear().apply();
                recreate();
            }).show());
        body.addView(reset);
        Button done = new Button(this);
        done.setText(android.R.string.ok);
        done.setOnClickListener(v -> finish());
        body.addView(done);
        setContentView(scroll);
    }
}
