package dev.timezone.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Будильник созвона, перезагрузка, обновление приложения, перевод часов. */
public class EventReceiver extends BroadcastReceiver {
    static final String ACTION_UPDATE = "dev.timezone.widget.action.UPDATE";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) return;
        switch (action) {
            case ACTION_UPDATE:
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
                WidgetUpdater.updateAsync(context, goAsync());
                break;
            default:
                break;
        }
    }
}
