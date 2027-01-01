package io.github.shivambarot.bikewidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Adds a widget to the home screen, and opens the settings of widgets already there. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        if (Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported()) {
            Button add = findViewById(R.id.add);
            add.setVisibility(View.VISIBLE);
            add.setOnClickListener(v ->
                    manager.requestPinAppWidget(new ComponentName(this, BikeWidget.class), null, null));
        }
        findViewById(R.id.allow).setOnClickListener(v -> {
            Uri app = Uri.parse("package:" + getPackageName());
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, app));
            } catch (ActivityNotFoundException e) { // some phones leave this dialog out
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app));
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (!focused) return;
        listWidgets(); // also runs after the "add widget" and battery dialogs close
        boolean allowed = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        findViewById(R.id.battery).setVisibility(allowed ? View.GONE : View.VISIBLE);
        findViewById(R.id.allowed).setVisibility(allowed ? View.VISIBLE : View.GONE);
    }

    private void listWidgets() {
        LinearLayout list = findViewById(R.id.widgets);
        list.removeAllViews();
        for (int id : BikeWidget.widgetIds(this)) {
            List<String> names = new ArrayList<>();
            for (Gbfs.Station s : WidgetConfig.load(this, id).stations) names.add(s.name);
            View card = getLayoutInflater().inflate(R.layout.main_widget, list, false);
            ((TextView) card.findViewById(R.id.names)).setText(TextUtils.join("\n", names));
            card.findViewById(R.id.edit).setOnClickListener(v -> startActivity(new Intent(this, StationPickerActivity.class)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)));
            list.addView(card);
        }
        Button add = findViewById(R.id.add);
        boolean first = list.getChildCount() == 0;
        findViewById(R.id.start).setVisibility(first ? View.VISIBLE : View.GONE);
        add.setText(first ? R.string.add_button : R.string.add_another);
        add.setBackgroundResource(first ? R.drawable.button_primary : R.drawable.button_secondary);
        add.setTextColor(getColor(first ? R.color.on_accent : R.color.accent));
    }
}
