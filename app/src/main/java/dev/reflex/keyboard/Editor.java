package dev.reflex.keyboard;

import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import org.json.JSONObject;

final class Editor {
    static boolean isPrivate(EditorInfo info) {
        if (info == null || (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) return true;
        int variation = info.inputType & InputType.TYPE_MASK_VARIATION;
        switch (info.inputType & InputType.TYPE_MASK_CLASS) {
            case InputType.TYPE_CLASS_NUMBER: return variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
            case InputType.TYPE_CLASS_TEXT:
                return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
            default: return false;
        }
    }

    static String enterLabel(EditorInfo info) {
        if (info == null || (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "";
        if (info.actionLabel != null && info.actionId != 0) return "Action";
        return switch (info.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_SEARCH -> "Search";
            case EditorInfo.IME_ACTION_GO -> "Go";
            case EditorInfo.IME_ACTION_SEND -> "Send";
            case EditorInfo.IME_ACTION_NEXT -> "Next";
            case EditorInfo.IME_ACTION_PREVIOUS -> "Prev";
            case EditorInfo.IME_ACTION_DONE -> "Done";
            default -> "";
        };
    }

    static void apply(InputConnection ic, EditorInfo info, JSONObject msg) {
        String value = msg.optString("value", "");
        if (ic == null || info == null || value.length() > 32) return;
        switch (msg.optString("kind")) {
            case "text":
                if (value.isEmpty()) return;
                if (isPrivate(info) && value.chars().anyMatch(Character::isISOControl)) return;
                if (info.inputType == InputType.TYPE_NULL && value.length() == 1) {
                    KeyEvent[] events = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(value.toCharArray());
                    if (events != null) {
                        for (KeyEvent e : events) ic.sendKeyEvent(e);
                        return;
                    }
                }
                ic.commitText(value, 1);
                break;
            case "enter":
                int action = info.actionLabel != null && info.actionId != 0
                    ? info.actionId : (info.imeOptions & EditorInfo.IME_MASK_ACTION);
                if (enterLabel(info).isEmpty() || !ic.performEditorAction(action)) {
                    if ((info.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) ic.commitText("\n", 1);
                    else press(ic, KeyEvent.KEYCODE_ENTER, 0);
                }
                break;
            case "delete":
                // Let the editor handle selected text, graphemes and raw terminal deletion.
                press(ic, KeyEvent.KEYCODE_DEL, 0);
                break;
            case "edit":
                int operation = switch (value) {
                    case "selectAll" -> android.R.id.selectAll;
                    case "paste" -> android.R.id.paste;
                    case "copy" -> android.R.id.copy;
                    case "cut" -> android.R.id.cut;
                    case "undo" -> android.R.id.undo;
                    case "redo" -> android.R.id.redo;
                    default -> 0;
                };
                if (operation != 0) ic.performContextMenuAction(operation);
                break;
            case "key":
                int meta = (msg.optBoolean("shift") ? KeyEvent.META_SHIFT_ON : 0)
                    | (msg.optBoolean("ctrl") ? KeyEvent.META_CTRL_ON : 0)
                    | (msg.optBoolean("alt") ? KeyEvent.META_ALT_ON : 0)
                    | (msg.optBoolean("meta") ? KeyEvent.META_META_ON : 0);
                int code = switch (value) {
                    case "UP" -> KeyEvent.KEYCODE_DPAD_UP;
                    case "DOWN" -> KeyEvent.KEYCODE_DPAD_DOWN;
                    case "LEFT" -> KeyEvent.KEYCODE_DPAD_LEFT;
                    case "RIGHT" -> KeyEvent.KEYCODE_DPAD_RIGHT;
                    case "HOME" -> KeyEvent.KEYCODE_MOVE_HOME;
                    case "END" -> KeyEvent.KEYCODE_MOVE_END;
                    case "PAGE_UP" -> KeyEvent.KEYCODE_PAGE_UP;
                    case "PAGE_DOWN" -> KeyEvent.KEYCODE_PAGE_DOWN;
                    case "TAB" -> KeyEvent.KEYCODE_TAB;
                    case "ENTER" -> KeyEvent.KEYCODE_ENTER;
                    case "ESCAPE" -> KeyEvent.KEYCODE_ESCAPE;
                    case "BACKSPACE" -> KeyEvent.KEYCODE_DEL;
                    case "DELETE" -> KeyEvent.KEYCODE_FORWARD_DEL;
                    default -> KeyEvent.KEYCODE_UNKNOWN;
                };
                if (code == KeyEvent.KEYCODE_UNKNOWN && value.length() == 1) {
                    KeyEvent[] events = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(value.toCharArray());
                    if (events != null) for (KeyEvent e : events) {
                        if (e.getAction() == KeyEvent.ACTION_DOWN && !KeyEvent.isModifierKey(e.getKeyCode())) {
                            press(ic, e.getKeyCode(), meta | e.getMetaState());
                            return;
                        }
                    }
                } else if (code != KeyEvent.KEYCODE_UNKNOWN) press(ic, code, meta);
                break;
        }
    }

    private static void press(InputConnection ic, int code, int modifiers) {
        long time = SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0, modifiers,
            KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE);
        ic.sendKeyEvent(down);
        ic.sendKeyEvent(KeyEvent.changeAction(down, KeyEvent.ACTION_UP));
    }
}
