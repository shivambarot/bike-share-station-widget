package io.github.shivambarot.bikewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.format.DateUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws the widgets and refreshes them on unlock, on tap, and after a change in settings. */
public class BikeWidget extends AppWidgetProvider {
    private static final String TAG = "BikeWidget";
    private static final String ACTION_REFRESH = "io.github.shivambarot.bikewidget.REFRESH";
    /** Android may stop a receiver after about 10 seconds, so give up before that. */
    private static final long BUDGET_MS = 8500;
    /** Feeds are only refreshed every 10 seconds or so, so a second download sooner brings nothing new. */
    private static final long FRESH_MS = 10000;
    /** Taps made during a failing update arrive right after it. They should not each start another one. */
    private static final long AFTER_FAILURE_MS = 1000;

    /** When the last failed update ended, in SystemClock.elapsedRealtime time. 0 if none. */
    private static volatile long lastFailure;

    static void requestRefresh(Context context) {
        lastFailure = 0;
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
            if (!upToDate(context)) refresh(context);
        } else if (ACTION_REFRESH.equals(action)) {
            if (upToDate(context)) return;
            for (int id : widgetIds(context)) draw(context, id, context.getString(R.string.updating));
            refresh(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    private static boolean upToDate(Context context) {
        if (lastFailure != 0 && SystemClock.elapsedRealtime() - lastFailure < AFTER_FAILURE_MS) return true;
        for (int id : widgetIds(context)) {
            long age = System.currentTimeMillis() - WidgetConfig.lastCounts(context, id).optLong("time");
            if (age < 0 || age > FRESH_MS) return false;
        }
        return true;
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        draw(context, id, null); // the text size depends on the widget's height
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
                    String status = WidgetConfig.load(app, id).status;
                    if (!downloads.containsKey(status)) downloads.put(status, downloadWithRetry(status, deadline));
                    Map<String, Gbfs.Count> counts = downloads.get(status);
                    WidgetConfig config = WidgetConfig.load(app, id); // may have changed during the download
                    if (!config.status.equals(status)) continue; // saving the change started its own refresh
                    if (counts != null) config.saveCounts(app, id, counts);
                    draw(app, id, counts != null ? null : app.getString(R.string.failed, lastUpdated(app, id)));
                }
                lastFailure = downloads.containsValue(null) ? SystemClock.elapsedRealtime() : 0;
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
            } catch (Http.Refused | JSONException e) {
                Log.w(TAG, "Update failed, not retrying: " + e);
                return null;
            } catch (IOException e) {
                Log.w(TAG, "Update failed: " + e);
            }
            if (deadline - SystemClock.elapsedRealtime() < 2000) return null;
            SystemClock.sleep(1000);
        }
    }

    /** Draws the last saved numbers. A station with no number shows a dash. */
    private static void draw(Context context, int widgetId, String note) {
        JSONObject saved = WidgetConfig.lastCounts(context, widgetId);
        List<Gbfs.Station> stations = WidgetConfig.load(context, widgetId).stations;
        Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId);
        WidgetSize size = WidgetSize.of(
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
                stations.size(), context.getResources().getConfiguration().fontScale);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        float density = context.getResources().getDisplayMetrics().density;
        int side = Math.round(size.sidePadding * density);
        int top = Math.round(size.topPadding * density);
        views.setViewPadding(android.R.id.background, side, top, side, top);
        for (int view : new int[]{R.id.updated, R.id.bikes_head, R.id.docks_head}) textSize(views, view, size.header);
        int heads = size.narrow ? View.GONE : View.VISIBLE;
        views.setViewVisibility(R.id.bikes_head, heads);
        views.setViewVisibility(R.id.docks_head, heads);

        views.removeAllViews(R.id.rows);
        for (Gbfs.Station station : stations.subList(0, size.rows)) {
            JSONArray count = saved.optJSONArray(station.id);
            RemoteViews row = new RemoteViews(context.getPackageName(),
                    size.narrow ? R.layout.widget_row_narrow : R.layout.widget_row);
            row.setTextViewText(R.id.name, station.name);
            row.setTextViewText(R.id.bikes, number(count, 0));
            row.setTextViewText(R.id.docks, number(count, 1));
            textSize(row, R.id.name, size.name);
            textSize(row, R.id.bikes, size.number);
            textSize(row, R.id.docks, size.number);
            if (size.narrow) {
                textSize(row, R.id.bikes_word, size.word);
                textSize(row, R.id.docks_word, size.word);
            }
            row.setContentDescription(R.id.row, context.getString(R.string.row_spoken, station.name,
                    spoken(context, count, 0), spoken(context, count, 1)));
            views.addView(R.id.rows, row);
        }
        String corner = note != null ? note : lastUpdated(context, widgetId);
        int hidden = stations.size() - size.rows;
        views.setTextViewText(R.id.updated, hidden == 0 ? corner : context.getString(R.string.hidden, corner, hidden));
        views.setOnClickPendingIntent(android.R.id.background, PendingIntent.getBroadcast(context, 0,
                refreshIntent(context), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        AppWidgetManager.getInstance(context).updateAppWidget(widgetId, views);
    }

    private static void textSize(RemoteViews views, int view, float dp) {
        views.setTextViewTextSize(view, TypedValue.COMPLEX_UNIT_DIP, dp);
    }

    /** For screen readers, which would otherwise read two bare numbers. */
    private static String spoken(Context context, JSONArray count, int index) {
        String n = number(count, index);
        return n.equals("–") ? context.getString(R.string.unknown) : n;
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
