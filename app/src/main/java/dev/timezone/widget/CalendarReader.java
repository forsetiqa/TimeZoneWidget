package dev.timezone.widget;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract.Attendees;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Events;
import android.provider.CalendarContract.Instances;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/** Читает календарь телефона: там уже лежат события всех добавленных и расшаренных календарей. */
final class CalendarReader {
    private static final String TAG = "CalendarReader";
    private static final long HORIZON_MS = 48L * 60 * 60 * 1000;

    private CalendarReader() {}

    static boolean hasAccess(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    /** Встречи на двое суток вперёд, кроме событий на весь день, отменённых и отклонённых. */
    static List<Agenda.Call> upcoming(Context c, long now) {
        List<Agenda.Call> out = new ArrayList<>();
        if (!hasAccess(c)) return out;
        Uri.Builder uri = Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, now);
        ContentUris.appendId(uri, now + HORIZON_MS);
        String[] cols = {Instances.BEGIN, Instances.TITLE, Instances.STATUS, Instances.SELF_ATTENDEE_STATUS};
        String where = Instances.VISIBLE + "=1 AND " + Instances.ALL_DAY + "=0";
        try (Cursor q = c.getContentResolver().query(uri.build(), cols, where, null, Instances.BEGIN + " ASC")) {
            while (q != null && q.moveToNext()) {
                long begin = q.getLong(0);
                if (begin <= now) continue;
                if (!q.isNull(2) && q.getInt(2) == Events.STATUS_CANCELED) continue;
                if (q.getInt(3) == Attendees.ATTENDEE_STATUS_DECLINED) continue;
                out.add(new Agenda.Call(begin, q.getString(1)));
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "calendar query failed", e);
        }
        return out;
    }

    /** Названия календарей, которые телефон показывает и из которых берутся созвоны. */
    static List<String> calendars(Context c) {
        List<String> out = new ArrayList<>();
        if (!hasAccess(c)) return out;
        String[] cols = {Calendars.CALENDAR_DISPLAY_NAME};
        try (Cursor q = c.getContentResolver().query(Calendars.CONTENT_URI, cols,
                Calendars.VISIBLE + "=1", null, Calendars.CALENDAR_DISPLAY_NAME)) {
            while (q != null && q.moveToNext()) out.add(String.valueOf(q.getString(0)));
        } catch (RuntimeException e) {
            Log.w(TAG, "calendar list failed", e);
        }
        return out;
    }
}
