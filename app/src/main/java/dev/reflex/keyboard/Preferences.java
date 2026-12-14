package dev.reflex.keyboard;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;

final class Preferences {
    static final String[][] CHOICES = {
        {"scale","normal","compact","tall"},
        {"theme","auto","dark","light"},
        {"delay","350","500","700"},
        {"rate","60","100","40"},
        {"slide","18","12","25"},
        {"hold","400","600","800"}
    };
    static final String[] FLAGS = {"preview","dynamic","repeat","haptics","sound","paste","motion","privateMode"};
    static boolean enabled(SharedPreferences p, String key) {
        return p.getBoolean(key, !key.equals("sound") && !key.equals("privateMode"));
    }

    static JSONObject read(SharedPreferences p) throws JSONException {
        JSONObject result = new JSONObject();
        for (String[] options : CHOICES) result.put(options[0], p.getString(options[0], options[1]));
        for (String key : FLAGS) result.put(key, enabled(p, key));
        return result;
    }

    static void save(SharedPreferences p, JSONObject values) {
        SharedPreferences.Editor update = p.edit();
        for (String[] options : CHOICES) {
            String key = options[0];
            for (int i = 1; i < options.length; i++) {
                if (options[i].equals(values.opt(key))) update.putString(key, options[i]);
            }
        }
        for (String key : FLAGS) {
            if (values.opt(key) instanceof Boolean) update.putBoolean(key, values.optBoolean(key));
        }
        update.apply();
    }
}
