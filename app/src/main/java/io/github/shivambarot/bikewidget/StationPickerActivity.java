package io.github.shivambarot.bikewidget;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Settings for one widget: which city, which stations, and what to call them. */
public class StationPickerActivity extends Activity {
    private static final int MAX_RESULTS = 10;

    /** What has been chosen on this screen but not saved yet. */
    private static final class Draft {
        List<City> cities;
        City city;
        /** The stations chosen in each city, so looking at another city loses nothing. */
        final Map<City, List<Gbfs.Station>> stations = new HashMap<>();

        List<Gbfs.Station> chosen() {
            return stations.computeIfAbsent(city, c -> new ArrayList<>(c.examples));
        }
    }

    private int widgetId;
    private Draft draft;
    /** Every station in the city. Empty until loaded. */
    private List<Gbfs.Station> all = new ArrayList<>();
    /** Goes up with each load, so a slow answer for another city is ignored. */
    private int loads;

    private EditText search;
    private TextView message;
    private View retry;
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
        draft = (Draft) getLastNonConfigurationInstance();
        if (draft == null) draft = savedChoices();
        search = findViewById(R.id.search);
        message = findViewById(R.id.message);
        retry = findViewById(R.id.retry);
        chosen = findViewById(R.id.chosen);
        results = findViewById(R.id.results);

        retry.setOnClickListener(v -> load());
        findViewById(R.id.save).setOnClickListener(v -> save());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                showResults();
                if (search.hasFocus()) showSearchAtTop();
            }
        });
        showCities();
        showChosen();
        load();
    }

    private Draft savedChoices() {
        WidgetConfig config = WidgetConfig.load(this, widgetId);
        Draft saved = new Draft();
        saved.cities = City.choicesFor(config, getString(R.string.other_system));
        for (City c : saved.cities) if (c.system.equals(config.system)) saved.city = c;
        saved.stations.put(saved.city, config.stations);
        return saved;
    }

    private void showCities() {
        LinearLayout list = findViewById(R.id.cities);
        list.removeAllViews();
        for (City city : draft.cities) {
            View row = getLayoutInflater().inflate(R.layout.picker_city, list, false);
            ((TextView) row.findViewById(R.id.city_name)).setText(city.name);
            ((TextView) row.findViewById(R.id.city_details)).setText(city.details);
            ((RadioButton) row.findViewById(R.id.city_selected)).setChecked(city == draft.city);
            row.setOnClickListener(v -> {
                if (city == draft.city) return;
                draft.city = city;
                all = new ArrayList<>();
                showCities();
                showChosen();
                search.setText("");
                load();
            });
            list.addView(row);
        }
    }

    private void load() {
        City city = draft.city;
        int thisLoad = ++loads;
        retry.setVisibility(View.GONE);
        message.setText(R.string.loading);
        new Thread(() -> {
            try {
                long deadline = SystemClock.elapsedRealtime() + 20000;
                String discovery = Http.get(city.system, deadline);
                List<Gbfs.Station> found =
                        Gbfs.stations(Http.get(Gbfs.feedUrl(discovery, "station_information"), deadline));
                runOnUiThread(() -> {
                    if (thisLoad != loads) return;
                    all = found;
                    showChosen(); // now with the original names of renamed stations
                    showResults();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (thisLoad != loads) return;
                    message.setText(R.string.load_failed);
                    retry.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    /** Otherwise the keyboard covers the results. */
    private void showSearchAtTop() {
        ScrollView scroll = findViewById(R.id.scroll);
        View card = findViewById(R.id.search_card);
        scroll.post(() -> scroll.smoothScrollTo(0, card.getTop()));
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
                if (draft.chosen().size() == WidgetConfig.MAX_STATIONS) {
                    toast(getString(R.string.too_many, WidgetConfig.MAX_STATIONS));
                    return;
                }
                draft.chosen().add(s);
                showChosen();
                showResults();
                toast(getString(R.string.added, s.name)); // the list above may be scrolled out of view
            });
            results.addView(add);
        }
        message.setText(matches > MAX_RESULTS ? getString(R.string.more, MAX_RESULTS, matches)
                : matches == 0 ? getString(R.string.none) : getString(R.string.tap_to_add));
    }

    private void showChosen() {
        chosen.removeAllViews();
        List<Gbfs.Station> stations = draft.chosen();
        for (int i = 0; i < stations.size(); i++) {
            int index = i;
            Gbfs.Station s = stations.get(i);
            View row = getLayoutInflater().inflate(R.layout.picker_chosen, chosen, false);
            ((TextView) row.findViewById(R.id.label)).setText(s.name);
            String original = originalName(s.id);
            if (original != null && !original.equals(s.name)) {
                TextView view = row.findViewById(R.id.original);
                view.setText(original);
                view.setVisibility(View.VISIBLE);
            }
            View rename = row.findViewById(R.id.rename);
            rename.setContentDescription(getString(R.string.rename_station, s.name));
            rename.setOnClickListener(v -> askName(index));
            View remove = row.findViewById(R.id.remove);
            remove.setContentDescription(getString(R.string.remove, s.name));
            remove.setOnClickListener(v -> {
                stations.remove(index);
                showChosen();
                showResults();
            });
            chosen.addView(row);
        }
        findViewById(R.id.chosen_empty).setVisibility(stations.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void askName(int index) {
        List<Gbfs.Station> stations = draft.chosen();
        Gbfs.Station s = stations.get(index);
        String original = originalName(s.id);
        View view = getLayoutInflater().inflate(R.layout.picker_rename, null);
        EditText input = view.findViewById(R.id.new_name);
        input.setText(s.name);
        input.setSelection(s.name.length());
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.rename_title)
                .setView(view)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.rename, (d, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) name = original != null ? original : s.name;
                    stations.set(index, new Gbfs.Station(s.id, name));
                    showChosen();
                });
        if (original != null && !original.equals(s.name)) {
            dialog.setNeutralButton(R.string.use_original, (d, which) -> {
                stations.set(index, new Gbfs.Station(s.id, original));
                showChosen();
            });
        }
        AlertDialog shown = dialog.create();
        int margin = Math.round(24 * getResources().getDisplayMetrics().density);
        shown.getWindow().setBackgroundDrawable(new InsetDrawable(getDrawable(R.drawable.card), margin));
        shown.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        shown.show();
        input.requestFocus();
    }

    /** The system's own name for a station, or null if it is not loaded or no longer exists. */
    private String originalName(String id) {
        for (Gbfs.Station s : all) if (s.id.equals(id)) return s.name;
        return null;
    }

    private boolean isChosen(String id) {
        for (Gbfs.Station s : draft.chosen()) if (s.id.equals(id)) return true;
        return false;
    }

    @Override
    public Object onRetainNonConfigurationInstance() {
        return draft;
    }

    private void save() {
        if (draft.chosen().isEmpty()) {
            toast(getString(R.string.choose_one));
            return;
        }
        WidgetConfig config = WidgetConfig.load(this, widgetId);
        config.system = draft.city.system;
        config.status = draft.city.status;
        config.stations.clear();
        config.stations.addAll(draft.chosen());
        config.save(this, widgetId);
        setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
        BikeWidget.requestRefresh(this);
        finish();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
