package dev.timezone.widget;

import android.content.Context;
import android.content.SharedPreferences;

/** Настройки: города слева и справа, по какому циферблату показывать время созвона. */
final class Store {
    static final String LEFT = "left";
    static final String RIGHT = "right";
    private static final String CALL_SIDE = "call_side";

    private Store() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static String zone(Context c, String side) {
        return prefs(c).getString(side, LEFT.equals(side) ? Zones.BUENOS_AIRES : Zones.MOSCOW);
    }

    static void setZone(Context c, String side, String zone) {
        prefs(c).edit().putString(side, zone).apply();
    }

    static String callSide(Context c) {
        return prefs(c).getString(CALL_SIDE, LEFT);
    }

    static void setCallSide(Context c, String side) {
        prefs(c).edit().putString(CALL_SIDE, side).apply();
    }
}
