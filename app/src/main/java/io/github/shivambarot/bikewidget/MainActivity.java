package io.github.shivambarot.bikewidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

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
            View add = findViewById(R.id.add);
            add.setVisibility(View.VISIBLE);
            add.setOnClickListener(v ->
                    manager.requestPinAppWidget(new ComponentName(this, BikeWidget.class), null, null));
        }
        findViewById(R.id.allow).setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (!focused) return;
        listWidgets(); // also runs after the "add widget" and battery dialogs close
        boolean allowed = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        findViewById(R.id.battery).setVisibility(allowed ? View.GONE : View.VISIBLE);
    }

    private void listWidgets() {
        LinearLayout list = findViewById(R.id.widgets);
        list.removeAllViews();
        for (int id : BikeWidget.widgetIds(this)) {
            List<String> names = new ArrayList<>();
            for (Gbfs.Station s : WidgetConfig.load(this, id).stations) names.add(s.name);
            Button edit = new Button(this);
            edit.setAllCaps(false);
            edit.setText(getString(R.string.edit, String.join(", ", names)));
            edit.setOnClickListener(v -> startActivity(new Intent(this, StationPickerActivity.class)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)));
            list.addView(edit);
        }
    }
}
