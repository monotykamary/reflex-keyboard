package dev.reflex.keyboard;

import static org.junit.Assert.*;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebView;
import android.widget.FrameLayout;
import java.util.ArrayList;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
public class EditorTest {
    static class Connection extends BaseInputConnection {
        final ArrayList<KeyEvent> events = new ArrayList<>();
        int action, edit;
        Connection() { super(new View(RuntimeEnvironment.getApplication()), true); }
        @Override public boolean sendKeyEvent(KeyEvent event) { events.add(event); return true; }
        @Override public boolean performEditorAction(int id) { action = id; return true; }
        @Override public boolean performContextMenuAction(int id) { edit = id; return true; }
    }

    @Test public void settingsValidateAndReset() throws Exception {
        var prefs = RuntimeEnvironment.getApplication().getSharedPreferences("test-settings",0);
        Preferences.save(prefs, new JSONObject("{slide:'12',hold:'-1',privateMode:true,paste:false,sound:'true'}"));
        JSONObject values = Preferences.read(prefs);
        assertEquals("12",values.getString("slide"));
        assertEquals("400",values.getString("hold"));
        assertTrue(values.getBoolean("privateMode"));
        assertFalse(values.getBoolean("paste"));
        assertFalse(values.getBoolean("sound"));
        prefs.edit().clear().apply();
        assertEquals("18", Preferences.read(prefs).getString("slide"));
    }

    @Test public void handlesTextAndEditorActions() throws Exception {
        Connection ic = new Connection();
        EditorInfo info = new EditorInfo();
        info.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        info.imeOptions = EditorInfo.IME_ACTION_SEARCH;
        assertEquals("Search", Editor.enterLabel(info));
        JSONObject enter = new JSONObject().put("kind","enter");
        Editor.apply(ic,info,enter);
        assertEquals(EditorInfo.IME_ACTION_SEARCH,ic.action);
        info.imeOptions |= EditorInfo.IME_FLAG_NO_ENTER_ACTION;
        Editor.apply(ic,info,new JSONObject().put("kind","text").put("value","Hi"));
        Editor.apply(ic,info,enter);
        assertEquals("Hi\n",ic.getEditable().toString());
        Editor.apply(ic,info,new JSONObject().put("kind","edit").put("value","paste"));
        assertEquals(android.R.id.paste,ic.edit);
    }

    @Test public void sendsPairedKeyEvents() throws Exception {
        Connection ic = new Connection();
        EditorInfo info = new EditorInfo();
        Editor.apply(ic,info,new JSONObject().put("kind","delete"));
        Editor.apply(ic,info,new JSONObject().put("kind","key").put("value","LEFT").put("shift",true));
        assertEquals(4,ic.events.size());
        assertEquals(KeyEvent.KEYCODE_DEL,ic.events.get(0).getKeyCode());
        assertEquals(KeyEvent.ACTION_DOWN,ic.events.get(2).getAction());
        assertTrue(ic.events.get(2).isShiftPressed());
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT,ic.events.get(3).getKeyCode());
        assertEquals(KeyEvent.ACTION_UP,ic.events.get(3).getAction());
    }

    @Test public void protectsPasswordAndNoLearningFields() throws Exception {
        Connection ic = new Connection();
        EditorInfo info = new EditorInfo();
        for (int type : new int[]{InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD}) {
            info.inputType = type;
            assertTrue(Editor.isPrivate(info));
        }
        info.inputType = InputType.TYPE_CLASS_TEXT;
        assertFalse(Editor.isPrivate(info));
        info.imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;
        assertTrue(Editor.isPrivate(info));
        Editor.apply(ic,info,new JSONObject().put("kind","text").put("value","\033[A"));
        assertEquals("",ic.getEditable().toString());
    }

    @Test public void onlyBundledAssetsAndCurrentSessionAreAccepted() {
        var controller = Robolectric.buildService(KeyboardService.class).create();
        KeyboardService service = controller.get();
        FrameLayout panel = (FrameLayout)service.onCreateInputView();
        WebView web = (WebView)panel.getChildAt(0);
        assertTrue(web.getSettings().getBlockNetworkLoads());
        assertFalse(web.getSettings().getAllowFileAccess());
        assertFalse(web.getSettings().getAllowContentAccess());
        for (String file : new String[]{"index.html","keyboard.css","main.js"})
            assertEquals(200,service.resource("https://keyboard.invalid/"+file).getStatusCode());
        assertEquals(404,service.resource("https://example.org/main.js").getStatusCode());
        assertEquals(404,service.resource("file:///etc/hosts").getStatusCode());
        EditorInfo info = new EditorInfo();
        service.onStartInput(info,false);
        service.onStartInputView(info,false);
        var prefs = service.getSharedPreferences("keyboard",0);
        String command = "{id:2,kind:settings,prefs:{theme:light}}";
        service.receive("bad");
        service.receive(command.replace("2","1"));
        assertFalse(prefs.contains("theme"));
        service.receive(command);
        assertEquals("light",prefs.getString("theme",null));
        service.onFinishInputView(true);
        service.receive(command.replace("light","dark"));
        assertEquals("light",prefs.getString("theme",null));
        controller.destroy();
    }
}
