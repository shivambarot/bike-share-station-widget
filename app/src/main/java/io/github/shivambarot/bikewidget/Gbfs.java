package io.github.shivambarot.bikewidget;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads GBFS, the open format most bike share systems publish (https://gbfs.org).
 * Handles versions 1, 2 and 3. No Android classes are used beyond org.json, so it is unit tested.
 */
final class Gbfs {
    static final class Station {
        final String id;
        final String name;
        /** The name as used for searching. */
        final String key;

        Station(String id, String name) {
            this.id = id;
            this.name = name;
            this.key = searchKey(name);
        }
    }

    /** Available bikes and docks. UNKNOWN when the system does not report the number. */
    static final class Count {
        static final int UNKNOWN = -1;
        final int bikes;
        final int docks;

        Count(int bikes, int docks) {
            this.bikes = bikes;
            this.docks = docks;
        }
    }

    private Gbfs() {}

    /** Lower case and without accents, so "metro" finds "Métro". */
    static String searchKey(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    /** Finds a feed such as "station_status" in a system's main gbfs.json. */
    static String feedUrl(String discovery, String feed) throws JSONException {
        JSONObject data = new JSONObject(discovery).getJSONObject("data");
        JSONArray feeds = data.optJSONArray("feeds"); // version 3
        if (feeds == null) { // versions 1 and 2 list the feeds once per language
            JSONObject language = data.optJSONObject("en");
            Iterator<String> keys = data.keys();
            while (language == null && keys.hasNext()) language = data.optJSONObject(keys.next());
            if (language == null) throw new JSONException("No feeds listed");
            feeds = language.getJSONArray("feeds");
        }
        for (int i = 0; i < feeds.length(); i++) {
            JSONObject f = feeds.getJSONObject(i);
            if (feed.equals(f.optString("name"))) return f.getString("url");
        }
        throw new JSONException("No " + feed + " feed");
    }

    /** All stations, sorted by name. */
    static List<Station> stations(String stationInformation) throws JSONException {
        JSONArray all = new JSONObject(stationInformation).getJSONObject("data").getJSONArray("stations");
        List<Station> result = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject s = all.getJSONObject(i);
            result.add(new Station(s.getString("station_id"), name(s)));
        }
        Collections.sort(result, (a, b) -> a.name.compareToIgnoreCase(b.name));
        return result;
    }

    private static String name(JSONObject station) {
        JSONArray translations = station.optJSONArray("name"); // version 3
        if (translations == null) return station.optString("name").trim().replaceAll("\\s+", " ");
        String first = "";
        for (int i = 0; i < translations.length(); i++) {
            JSONObject t = translations.optJSONObject(i);
            if (t == null) continue;
            if (t.optString("language").startsWith("en")) return t.optString("text").trim();
            if (first.isEmpty()) first = t.optString("text").trim();
        }
        return first;
    }

    /** Counts for every station in the feed, by station id. */
    static Map<String, Count> counts(String stationStatus) throws JSONException {
        JSONArray all = new JSONObject(stationStatus).getJSONObject("data").getJSONArray("stations");
        Map<String, Count> result = new HashMap<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject s = all.getJSONObject(i);
            int bikes = s.optInt("num_bikes_available", s.optInt("num_vehicles_available", Count.UNKNOWN));
            int docks = s.optInt("num_docks_available", Count.UNKNOWN);
            // Bikes at a station that is not lending cannot be used, and the same goes for docks.
            if (!flag(s, "is_renting")) bikes = 0;
            if (!flag(s, "is_returning")) docks = 0;
            result.put(s.getString("station_id"), new Count(bikes, docks));
        }
        return result;
    }

    /** Version 1 writes flags as 1 or 0, later versions as true or false. Missing means yes. */
    private static boolean flag(JSONObject station, String key) {
        Object value = station.opt(key);
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        return !Boolean.FALSE.equals(value);
    }
}
