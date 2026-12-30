package dev.timezone.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.SystemClock;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Собирает виджет. Часы и отсчёт система тикает сама (TextClock, Chronometer),
 * поэтому обновлять виджет нужно только при смене созвона.
 */
final class WidgetUpdater {
    private static final String TAG = "WidgetUpdater";
    private static final float CLOCK_SP = 30f;
    private static final float CLOCK_SP_WITH_CALL = 23f;
    private static final float CALL_SP = 14f;
    private static final float CITY_SP = 9f;

    private WidgetUpdater() {}

    static int[] widgetIds(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, ZonesWidget.class));
    }

    static void updateAsync(Context c, BroadcastReceiver.PendingResult pending) {
        Context app = c.getApplicationContext();
        new Thread(() -> {
            try {
                updateNow(app);
                CalendarJob.schedule(app);
            } catch (RuntimeException e) {
                Log.w(TAG, "update failed", e);
            } finally {
                if (pending != null) pending.finish();
            }
        }, "widget-update").start();
    }

    static synchronized void updateNow(Context c) {
        int[] ids = widgetIds(c);
        if (ids.length == 0) {
            scheduleAlarm(c, -1);
            return;
        }
        long now = System.currentTimeMillis();
        Agenda agenda = Agenda.of(CalendarReader.upcoming(c, now), now);
        AppWidgetManager.getInstance(c).updateAppWidget(ids, render(c, agenda, now));
        scheduleAlarm(c, agenda.changeAt);
    }

    /** Время созвона по циферблату, выбранному в настройках. */
    static String callTime(Context c, long millis) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.ROOT);
        f.setTimeZone(TimeZone.getTimeZone(Store.zone(c, Store.callSide(c))));
        return f.format(new Date(millis));
    }

    private static RemoteViews render(Context c, Agenda a, long now) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        boolean access = CalendarReader.hasAccess(c);
        boolean call = access && a.next != null;

        dial(c, v, Store.LEFT, R.id.clock_left, R.id.bg_left, R.id.city_left);
        dial(c, v, Store.RIGHT, R.id.clock_right, R.id.bg_right, R.id.city_right);

        v.setViewVisibility(R.id.call_row, call || !access ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.need_access, access ? View.GONE : View.VISIBLE);
        for (int id : new int[]{R.id.call_left, R.id.call_countdown, R.id.call_right}) {
            v.setViewVisibility(id, access ? View.VISIBLE : View.GONE);
        }
        if (call) {
            boolean left = Store.LEFT.equals(Store.callSide(c));
            int timeId = left ? R.id.call_left : R.id.call_right;
            int otherId = left ? R.id.call_right : R.id.call_left;
            String text = c.getString(R.string.call_at, callTime(c, a.next.begin));
            v.setTextViewText(timeId, centeredOnTime(text));
            v.setContentDescription(timeId, text);
            String more = a.more > 0 ? c.getString(R.string.more_calls, a.more) : "";
            v.setTextViewText(otherId, more);
            v.setContentDescription(otherId, more);
            v.setChronometerCountDown(R.id.call_countdown, true);
            v.setChronometer(R.id.call_countdown, SystemClock.elapsedRealtime() + (a.next.begin - now),
                    c.getString(R.string.countdown), true);
        } else {
            v.setChronometer(R.id.call_countdown, SystemClock.elapsedRealtime(), null, false);
        }

        float size = call || !access ? CLOCK_SP_WITH_CALL : CLOCK_SP;
        for (int id : new int[]{R.id.clock_left, R.id.clock_utc, R.id.clock_right}) {
            textSize(c, v, id, size);
        }
        for (int id : new int[]{R.id.need_access, R.id.call_left, R.id.call_countdown, R.id.call_right}) {
            textSize(c, v, id, CALL_SP);
        }
        textSize(c, v, R.id.city_left, CITY_SP);
        textSize(c, v, R.id.city_right, CITY_SP);
        v.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    /**
     * Размер текста в пикселях экрана. Некоторые лаунчеры рисуют виджеты в своём масштабе,
     * и размер в sp выходит у них мельче, чем в остальной системе.
     */
    private static void textSize(Context c, RemoteViews v, int id, float sp) {
        v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX,
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, c.getResources().getDisplayMetrics()));
    }

    /** Пояс, фон и подпись одного циферблата. Город с рисунком не подписываем — его видно и так. */
    private static void dial(Context c, RemoteViews v, String side, int clockId, int bgId, int cityId) {
        String zone = Store.zone(c, side);
        int picture = Zones.picture(zone);
        v.setString(clockId, "setTimeZone", zone);
        v.setImageViewResource(bgId, picture != 0 ? picture : R.drawable.bg_other);
        v.setTextViewText(cityId, picture != 0 ? "" : Zones.city(zone));
    }

    /**
     * «В 14:00» так, чтобы ровно над часами стояло само время: справа добавляется
     * такое же, но прозрачное « В», и центр строки приходится на двоеточие.
     */
    private static CharSequence centeredOnTime(String text) {
        int space = text.indexOf(' ');
        if (space < 0) return text;
        SpannableString s = new SpannableString(text + " " + text.substring(0, space));
        s.setSpan(new ForegroundColorSpan(Color.TRANSPARENT), text.length(), s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** Будильник на момент, когда строка должна появиться или смениться; at < 0 — снять. */
    private static void scheduleAlarm(Context c, long at) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, 1,
                new Intent(c, EventReceiver.class).setAction(EventReceiver.ACTION_UPDATE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (at < 0) {
            am.cancel(pi);
            return;
        }
        // RTC без пробуждения: при выключенном экране виджет всё равно не виден.
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExact(AlarmManager.RTC, at, pi);
        } else {
            am.setWindow(AlarmManager.RTC, at, 10L * 60 * 1000, pi);
        }
    }
}
