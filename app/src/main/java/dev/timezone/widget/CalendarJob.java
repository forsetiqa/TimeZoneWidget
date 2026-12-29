package dev.timezone.widget;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.CalendarContract;
import android.util.Log;

/** Система запускает эту задачу, когда календарь изменился: встречу добавили, перенесли, удалили. */
public class CalendarJob extends JobService {
    private static final int JOB_ID = 1;

    /** Слежение одноразовое, поэтому после каждого срабатывания ставится заново. */
    static void schedule(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        if (WidgetUpdater.widgetIds(c).length == 0 || !CalendarReader.hasAccess(c)) {
            js.cancel(JOB_ID);
            return;
        }
        js.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(c, CalendarJob.class))
                .addTriggerContentUri(new JobInfo.TriggerContentUri(CalendarContract.CONTENT_URI,
                        JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
                .setTriggerContentUpdateDelay(2_000L)
                .setTriggerContentMaxDelay(15_000L)
                .build());
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        Context app = getApplicationContext();
        new Thread(() -> {
            try {
                WidgetUpdater.updateNow(app);
            } catch (RuntimeException e) {
                Log.w("CalendarJob", "update failed", e);
            }
            // Новое слежение — до завершения этого: изменения между ними не потеряются.
            schedule(app);
            jobFinished(params, false);
        }, "calendar-job").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
