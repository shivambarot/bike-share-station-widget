package io.github.shivambarot.bikewidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Settings for one widget: which bike share system, which stations, and what to call them. */
public class StationPickerActivity extends Activity {
    private static final int MAX_RESULTS = 10;

    private int widgetId;
    private WidgetConfig config;
    private List<Gbfs.Station> all = new ArrayList<>();
    /** Goes up with each load, so a slow answer for an earlier address is ignored. */
    private int loads;

    private EditText system;
    private EditText search;
    private TextView message;
    private LinearLayout chosen;
    private LinearLayout results;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setResult(RESULT_CANCELED);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }
        setContentView(R.layout.picker);
        // Kept when the phone switches between light and dark, so unsaved changes survive.
        config = (WidgetConfig) getLastNonConfigurationInstance();
        if (config == null) config = WidgetConfig.load(this, widgetId);
        system = findViewById(R.id.system);
        search = findViewById(R.id.search);
        message = findViewById(R.id.message);
        chosen = findViewById(R.id.chosen);
        results = findViewById(R.id.results);

        system.setText(config.system);
        findViewById(R.id.load).setOnClickListener(v -> load());
        findViewById(R.id.save).setOnClickListener(v -> save());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                showResults();
                if (search.hasFocus()) showSearchAtTop();
            }
        });
        for (Gbfs.Station s : config.stations) addChosen(s);
        load();
    }

    /** Otherwise the keyboard covers the results. */
    private void showSearchAtTop() {
        ScrollView scroll = findViewById(R.id.scroll);
        View card = findViewById(R.id.search_card);
        scroll.post(() -> scroll.smoothScrollTo(0, card.getTop()));
    }

    private void load() {
        String address = system.getText().toString().trim();
        if (!address.startsWith("https://")) {
            message.setText(R.string.need_https);
            return;
        }
        int thisLoad = ++loads;
        message.setText(R.string.loading);
        new Thread(() -> {
            try {
                long deadline = SystemClock.elapsedRealtime() + 20000;
                String discovery = Http.get(address, deadline);
                String status = Gbfs.feedUrl(discovery, "station_status");
                List<Gbfs.Station> found =
                        Gbfs.stations(Http.get(Gbfs.feedUrl(discovery, "station_information"), deadline));
                runOnUiThread(() -> {
                    if (thisLoad != loads) return;
                    if (!address.equals(config.system)) chosen.removeAllViews(); // ids belong to one system
                    config.system = address;
                    config.status = status;
                    all = found;
                    showResults();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (thisLoad == loads) message.setText(R.string.load_failed);
                });
            }
        }).start();
    }

    private void showResults() {
        results.removeAllViews();
        if (all.isEmpty()) return;
        String[] words = Gbfs.searchKey(search.getText().toString()).split("\\s+");
        int matches = 0;
        for (Gbfs.Station s : all) {
            boolean match = !isChosen(s.id);
            for (String word : words) match &= s.key.contains(word);
            if (!match || ++matches > MAX_RESULTS) continue;
            Button add = (Button) getLayoutInflater().inflate(R.layout.picker_result, results, false);
            add.setText(s.name);
            add.setOnClickListener(v -> {
                if (chosen.getChildCount() == WidgetConfig.MAX_STATIONS) {
                    toast(getString(R.string.too_many, WidgetConfig.MAX_STATIONS));
                    return;
                }
                addChosen(s);
                showResults();
                toast(getString(R.string.added, s.name)); // the list above may be scrolled out of view
            });
            results.addView(add);
        }
        message.setText(matches > MAX_RESULTS ? getString(R.string.more, MAX_RESULTS, matches)
                : matches == 0 ? getString(R.string.none) : getString(R.string.tap_to_add));
    }

    private void addChosen(Gbfs.Station s) {
        View row = getLayoutInflater().inflate(R.layout.picker_chosen, chosen, false);
        row.setTag(s);
        ((EditText) row.findViewById(R.id.label)).setText(s.name);
        View remove = row.findViewById(R.id.remove);
        remove.setContentDescription(getString(R.string.remove, s.name));
        remove.setOnClickListener(v -> {
            chosen.removeView(row);
            showResults();
        });
        chosen.addView(row);
    }

    private boolean isChosen(String id) {
        for (int i = 0; i < chosen.getChildCount(); i++) {
            if (((Gbfs.Station) chosen.getChildAt(i).getTag()).id.equals(id)) return true;
        }
        return false;
    }

    @Override
    public Object onRetainNonConfigurationInstance() {
        if (config != null) readChosen();
        return config;
    }

    private void save() {
        if (chosen.getChildCount() == 0) {
            toast(getString(R.string.choose_one));
            return;
        }
        readChosen();
        config.save(this, widgetId);
        setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
        BikeWidget.requestRefresh(this);
        finish();
    }

    private void readChosen() {
        config.stations.clear();
        for (int i = 0; i < chosen.getChildCount(); i++) {
            View row = chosen.getChildAt(i);
            Gbfs.Station s = (Gbfs.Station) row.getTag();
            String label = ((EditText) row.findViewById(R.id.label)).getText().toString().trim();
            config.stations.add(new Gbfs.Station(s.id, label.isEmpty() ? s.name : label));
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
