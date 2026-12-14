package dev.reflex.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public final class SetupActivity extends Activity {
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff10131b);
        scroll.setFitsSystemWindows(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int gap = Math.round(22 * getResources().getDisplayMetrics().density);
        body.setPadding(gap, gap, gap, gap);
        scroll.addView(body);
        label(body, R.string.app_name, 29);
        label(body, R.string.intro, 16);
        Button enable = new Button(this);
        enable.setText(R.string.enable);
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        body.addView(enable);
        Button choose = new Button(this);
        choose.setText(R.string.choose);
        choose.setOnClickListener(v -> getSystemService(InputMethodManager.class).showInputMethodPicker());
        body.addView(choose);
        Button configure = new Button(this);
        configure.setText(R.string.keyboard_settings);
        configure.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        body.addView(configure);
        EditText example = new EditText(this);
        example.setHint(R.string.try_keyboard);
        example.setMinLines(2);
        example.setSaveEnabled(false);
        example.setImportantForAutofill(EditText.IMPORTANT_FOR_AUTOFILL_NO);
        body.addView(example);
        label(body, R.string.tips, 15);
        setContentView(scroll);
    }

    private void label(LinearLayout body, int text, int size) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(Color.WHITE);
        label.setLineSpacing(0, 1.2f);
        label.setPadding(0, 20, 0, 28);
        body.addView(label);
    }
}
