package io.github.shivambarot.bikewidget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What one widget shows, and the last numbers it received. Each widget has its own. */
final class WidgetConfig {
    static final int MAX_STATIONS = 6;

    /** Used until someone picks their own. */
    private static final City DEFAULT = City.TORONTO;

    /** Address of the system's main GBFS file. */
    String system = DEFAULT.system;
    /** Address of its live counts, found through {@link #system}. */
    String status = DEFAULT.status;
    /** Station ids with the label to show, in display order. */
    final List<Gbfs.Station> stations = new ArrayList<>();

    private WidgetConfig() {}

    static WidgetConfig load(Context context, int widgetId) {
        WidgetConfig config = new WidgetConfig();
        try {
            JSONObject json = new JSONObject(prefs(context).getString("config" + widgetId, ""));
            config.system = json.getString("system");
            config.status = json.getString("status");
            JSONArray list = json.getJSONArray("stations");
            for (int i = 0; i < list.length(); i++) {
                JSONObject s = list.getJSONObject(i);
                config.stations.add(new Gbfs.Station(s.getString("id"), s.getString("label")));
            }
        } catch (JSONException notChosenYet) {
            config = new WidgetConfig();
            config.stations.addAll(DEFAULT.examples);
        }
        return config;
    }

    void save(Context context, int widgetId) {
        try {
            JSONArray list = new JSONArray();
            for (Gbfs.Station s : stations) {
                list.put(new JSONObject().put("id", s.id).put("label", s.name));
            }
            JSONObject json = new JSONObject().put("system", system).put("status", status).put("stations", list);
            prefs(context).edit().putString("config" + widgetId, json.toString()).remove("counts" + widgetId).commit();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    void saveCounts(Context context, int widgetId, Map<String, Gbfs.Count> all) {
        try {
            JSONObject json = new JSONObject().put("time", System.currentTimeMillis());
            for (Gbfs.Station s : stations) {
                Gbfs.Count c = all.get(s.id);
                if (c != null) json.put(s.id, new JSONArray().put(c.bikes).put(c.docks));
            }
            prefs(context).edit().putString("counts" + widgetId, json.toString()).commit();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The last numbers: station id to [bikes, docks], plus "time". Empty before the first update. */
    static JSONObject lastCounts(Context context, int widgetId) {
        try {
            return new JSONObject(prefs(context).getString("counts" + widgetId, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    static void delete(Context context, int widgetId) {
        prefs(context).edit().remove("config" + widgetId).remove("counts" + widgetId).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("widgets", Context.MODE_PRIVATE);
    }
}
