package io.github.shivambarot.bikewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.text.format.DateUtils;
import android.util.Log;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/** Draws the widgets and refreshes them on unlock, on tap, and after a change in settings. */
public class BikeWidget extends AppWidgetProvider {
    private static final String TAG = "BikeWidget";
    private static final String ACTION_REFRESH = "io.github.shivambarot.bikewidget.REFRESH";
    /** Android may stop a receiver after about 10 seconds, so give up before that. */
    private static final long BUDGET_MS = 8500;

    static void requestRefresh(Context context) {
        context.sendBroadcast(refreshIntent(context));
    }

    private static Intent refreshIntent(Context context) {
        return new Intent(context, BikeWidget.class).setAction(ACTION_REFRESH);
    }

    static int[] widgetIds(Context context) {
        return AppWidgetManager.getInstance(context)
                .getAppWidgetIds(new ComponentName(context, BikeWidget.class));
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.i(TAG, "Received " + action);
        if (Intent.ACTION_USER_PRESENT.equals(action)) {
            refresh(context);
        } else if (ACTION_REFRESH.equals(action)) {
            for (int id : widgetIds(context)) draw(context, id, context.getString(R.string.updating));
            refresh(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) draw(context, id, null);
        refresh(context);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        for (int id : ids) WidgetConfig.delete(context, id);
    }

    private void refresh(Context context) {
        int[] ids = widgetIds(context);
        if (ids.length == 0) return;
        Context app = context.getApplicationContext();
        PendingResult pending = goAsync();
        new Thread(() -> {
            try {
                long deadline = SystemClock.elapsedRealtime() + BUDGET_MS;
                // Widgets for the same system share one download. Null means it failed.
                Map<String, Map<String, Gbfs.Count>> downloads = new HashMap<>();
                for (int id : ids) {
                    WidgetConfig config = WidgetConfig.load(app, id);
                    if (!downloads.containsKey(config.status)) {
                        downloads.put(config.status, downloadWithRetry(config.status, deadline));
                    }
                    Map<String, Gbfs.Count> counts = downloads.get(config.status);
                    if (counts != null) config.saveCounts(app, id, counts);
                    draw(app, id, counts != null ? null : app.getString(R.string.failed, lastUpdated(app, id)));
                }
            } finally {
                pending.finish();
            }
        }).start();
    }

    /** Wi-Fi or mobile data can take a few seconds to return after the phone wakes. */
    private static Map<String, Gbfs.Count> downloadWithRetry(String url, long deadline) {
        while (true) {
            try {
                Map<String, Gbfs.Count> counts = Gbfs.counts(Http.get(url, deadline));
                Log.i(TAG, "Updated");
                return counts;
            } catch (Exception e) {
                Log.w(TAG, "Update failed: " + e);
            }
            if (deadline - SystemClock.elapsedRealtime() < 2000) return null;
            SystemClock.sleep(1000);
        }
    }

    /** Draws the last saved numbers. A station with no number shows a dash. */
    private static void draw(Context context, int widgetId, String note) {
        JSONObject saved = WidgetConfig.lastCounts(context, widgetId);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.removeAllViews(R.id.rows);
        for (Gbfs.Station station : WidgetConfig.load(context, widgetId).stations) {
            JSONArray count = saved.optJSONArray(station.id);
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_row);
            row.setTextViewText(R.id.name, station.name);
            row.setTextViewText(R.id.bikes, number(count, 0));
            row.setTextViewText(R.id.docks, number(count, 1));
            views.addView(R.id.rows, row);
        }
        views.setTextViewText(R.id.updated, note != null ? note : lastUpdated(context, widgetId));
        views.setOnClickPendingIntent(android.R.id.background, PendingIntent.getBroadcast(context, 0,
                refreshIntent(context), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        AppWidgetManager.getInstance(context).updateAppWidget(widgetId, views);
    }

    private static String number(JSONArray count, int index) {
        int n = count == null ? Gbfs.Count.UNKNOWN : count.optInt(index, Gbfs.Count.UNKNOWN);
        return n == Gbfs.Count.UNKNOWN ? "–" : String.valueOf(n);
    }

    private static String lastUpdated(Context context, int widgetId) {
        long time = WidgetConfig.lastCounts(context, widgetId).optLong("time");
        if (time == 0) return context.getString(R.string.never);
        String clock = android.text.format.DateFormat.getTimeFormat(context).format(new Date(time));
        return DateUtils.isToday(time) ? clock : DateUtils.formatDateTime(context, time,
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_ALL) + ", " + clock;
    }
}
