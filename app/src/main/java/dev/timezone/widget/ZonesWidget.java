package dev.timezone.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** Виджет 4×1: Буэнос-Айрес, UTC, Москва и строка о ближайшем созвоне. */
public class ZonesWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        WidgetUpdater.updateAsync(context, goAsync());
    }

    @Override
    public void onDisabled(Context context) {
        WidgetUpdater.updateAsync(context, goAsync()); // виджетов не осталось — снимет будильник и слежение
    }
}
