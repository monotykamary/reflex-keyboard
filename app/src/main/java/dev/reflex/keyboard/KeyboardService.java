package dev.reflex.keyboard;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.util.Collections;

public final class KeyboardService extends InputMethodService {
    private static final String ORIGIN = "https://keyboard.invalid";
    private static final String PAGE = ORIGIN + "/index.html";
    private FrameLayout panel;
    private WebView web;
    private WebMessagePort channel;
    private boolean ready, active;
    private long session;

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public View onCreateInputView() {
        release();
        panel = new FrameLayout(this);
        panel.setBackgroundColor(0xff10131b);
        // Keep the bottom row above the system gesture and keyboard switch buttons.
        panel.setOnApplyWindowInsetsListener((v, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.navigationBars());
                v.setPadding(bars.left,0,bars.right,bars.bottom);
            }
            return insets;
        });
        startRenderer();
        return panel;
    }

    private SharedPreferences preferences() {
        return getSharedPreferences("keyboard", MODE_PRIVATE);
    }

    private int height() {
        int dp = switch (preferences().getString("scale", "normal")) {
            case "compact" -> 192;
            case "tall" -> 290;
            default -> 238;
        };
        int available = getResources().getConfiguration().screenHeightDp;
        if (available > 0) dp = Math.min(dp, Math.max(162, Math.round(available * .54f) - 34));
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void startRenderer() {
        panel.removeAllViews();
        try {
            WebView view = new WebView(this);
            web = view;
            view.setBackgroundColor(0xff10131b);
            view.setFocusable(false);
            view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            view.setSaveEnabled(false);
            WebSettings settings = view.getSettings();
            settings.setAllowFileAccess(false);
            settings.setAllowContentAccess(false);
            settings.setBlockNetworkLoads(true);
            settings.setJavaScriptEnabled(true);
            settings.setTextZoom(100);
            settings.setSupportZoom(false);
            view.setWebViewClient(new WebViewClient() {
                @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                    return true;
                }

                @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                    return resource(req.getUrl().toString());
                }

                @Override public void onPageFinished(WebView v, String url) {
                    if (v != web || !PAGE.equals(url) || channel != null) return;
                    WebMessagePort[] pair = v.createWebMessageChannel();
                    channel = pair[0];
                    channel.setWebMessageCallback(new WebMessagePort.WebMessageCallback() {
                        @Override public void onMessage(WebMessagePort port, WebMessage message) {
                            if (pair[0] != channel || v != web) return;
                            if ("ready".equals(message.getData())) {
                                ready = true;
                                publish();
                            } else receive(message.getData());
                        }
                    });
                    v.postWebMessage(new WebMessage("reflex-keyboard", new WebMessagePort[]{pair[1]}), Uri.parse(ORIGIN));
                }

                @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                    if (v == web) fallback();
                    return true;
                }
            });
            panel.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, height());
            view.loadUrl(PAGE);
            panel.postDelayed(() -> { if (web == view && !ready) fallback(); }, 6000);
        } catch (RuntimeException unavailable) {
            fallback();
        }
    }

    WebResourceResponse resource(String url) {
        String mime = switch (url) {
            case PAGE -> "text/html";
            case ORIGIN + "/keyboard.css" -> "text/css";
            case ORIGIN + "/main.js" -> "application/javascript";
            default -> null;
        };
        if (mime != null) {
            try {
                return new WebResourceResponse(mime, "UTF-8", 200, "OK", Collections.singletonMap("Cache-Control", "no-store"),
                    getAssets().open(url.substring(ORIGIN.length() + 1)));
            } catch (IOException ignored) { /* Fail closed. */ }
        }
        return new WebResourceResponse("text/plain", "UTF-8", 404, "Not found", null, null);
    }

    private void picker() {
        getSystemService(InputMethodManager.class).showInputMethodPicker();
    }

    private void fallback() {
        release();
        LinearLayout recovery = new LinearLayout(this);
        recovery.setOrientation(LinearLayout.VERTICAL);
        TextView label = new TextView(this);
        label.setText(R.string.failure);
        label.setTextColor(0xffffffff);
        recovery.addView(label);
        Button choose = new Button(this);
        choose.setText(R.string.switch_keyboard);
        choose.setOnClickListener(v -> picker());
        recovery.addView(choose);
        Button retry = new Button(this);
        retry.setText(R.string.retry);
        retry.setOnClickListener(v -> startRenderer());
        recovery.addView(retry);
        panel.addView(recovery);
    }

    private void release() {
        ready = false;
        if (channel != null) {
            channel.close();
            channel = null;
        }
        if (web != null) {
            panel.removeView(web);
            web.destroy();
            web = null;
        }
    }

    @Override public void onStartInput(EditorInfo info, boolean restarting) {
        super.onStartInput(info, restarting);
        changeSession(false);
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        resize();
        changeSession(true);
    }

    @Override public void onFinishInputView(boolean finishing) {
        changeSession(false);
        super.onFinishInputView(finishing);
    }

    @Override public void onFinishInput() {
        changeSession(false);
        super.onFinishInput();
    }

    @Override public void onDestroy() {
        active = false;
        release();
        super.onDestroy();
    }

    private void changeSession(boolean visible) {
        session++;
        active = visible;
        publish();
    }

    private void publish() {
        if (!ready || channel == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        SharedPreferences p = preferences();
        try {
            JSONObject prefs = Preferences.read(p);
            JSONObject data = new JSONObject().put("id", session).put("active", active)
                .put("privateInput", Editor.isPrivate(info)).put("enter", Editor.enterLabel(info))
                .put("prefs", prefs);
            channel.postMessage(new WebMessage(data.toString()));
        } catch (JSONException | IllegalStateException failed) {
            fallback();
        }
    }

    private void configure(JSONObject prefs) {
        if (prefs == null) return;
        Preferences.save(preferences(), prefs);
        resize();
    }

    private void resize() {
        if (web == null) return;
        ViewGroup.LayoutParams size = web.getLayoutParams();
        size.height = height();
        web.setLayoutParams(size);
    }

    void receive(String data) {
        if (!active || data == null || data.length() > 512) return;
        try {
            JSONObject msg = new JSONObject(data);
            if (msg.optLong("id", -1) != session) return;
            switch (msg.optString("kind")) {
                case "picker" -> picker();
                case "hide" -> requestHideSelf(0);
                case "haptic" -> {
                    if (Preferences.enabled(preferences(), "haptics"))
                        web.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    if (Preferences.enabled(preferences(), "sound") && !Editor.isPrivate(getCurrentInputEditorInfo())
                            && !Preferences.enabled(preferences(),"privateMode"))
                        web.playSoundEffect(android.view.SoundEffectConstants.CLICK);
                }
                case "settings" -> configure(msg.optJSONObject("prefs"));
                default -> Editor.apply(getCurrentInputConnection(), getCurrentInputEditorInfo(), msg);
            }
        } catch (JSONException ignored) { /* No logging of input. */ }
    }
}
