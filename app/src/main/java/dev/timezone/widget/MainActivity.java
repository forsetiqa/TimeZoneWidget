package dev.timezone.widget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Экран приложения и настройки: города, время созвона, доступ к календарю, какие календари видны, ближайший созвон, добавление виджета. */
public class MainActivity extends Activity {
    private TextView status;
    private Button access;
    private Button left;
    private Button right;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        text(box, 26).setText(R.string.app_name);
        text(box, 16).setText("По центру всегда UTC. Слева и справа:");
        left = button(box, "", v -> chooseCity(Store.LEFT));
        right = button(box, "", v -> chooseCity(Store.RIGHT));
        callSideChooser(box);
        status = text(box, 16);
        access = button(box, "Открыть доступ к календарю", v -> askAccess());
        button(box, "Добавить виджет", v -> pin());
        text(box, 13).setText("Версия " + version());

        ScrollView root = new ScrollView(this);
        root.addView(box);
        root.setOnApplyWindowInsetsListener((v, i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            return i;
        });
        setContentView(root);
        if (state == null && !CalendarReader.hasAccess(this)) {
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        show();
        WidgetUpdater.updateAsync(this, null);
    }

    private void show() {
        left.setText("Левый: " + Zones.label(Store.zone(this, Store.LEFT)));
        right.setText("Правый: " + Zones.label(Store.zone(this, Store.RIGHT)));
        boolean ok = CalendarReader.hasAccess(this);
        access.setVisibility(ok ? View.GONE : View.VISIBLE);
        if (!ok) {
            status.setText("Нет доступа к календарю: часы работают, а созвоны виджет не видит.");
            return;
        }
        StringBuilder s = new StringBuilder("Календари, из которых берутся созвоны:\n");
        List<String> names = CalendarReader.calendars(this);
        if (names.isEmpty()) s.append("— ни одного\n");
        for (String n : names) s.append("• ").append(n).append('\n');

        Agenda.Call first = null;
        for (Agenda.Call c : CalendarReader.upcoming(this, System.currentTimeMillis())) {
            if (first == null || c.begin < first.begin) first = c;
        }
        s.append("\nБлижайший созвон: ");
        if (first == null) {
            s.append("в ближайшие двое суток нет");
        } else {
            s.append(first.title.isEmpty() ? "без названия" : first.title).append(", ")
                    .append(WidgetUpdater.callTime(this, first.begin)).append(" (")
                    .append(Zones.city(Store.zone(this, Store.callSide(this)))).append(')');
        }
        status.setText(s);
    }

    private void callSideChooser(LinearLayout box) {
        TextView title = text(box, 16);
        title.setText("Время созвона показывать:");
        title.setPadding(0, title.getPaddingBottom(), 0, 0);
        RadioGroup group = new RadioGroup(this);
        RadioButton byLeft = radio(group, "по левому циферблату");
        RadioButton byRight = radio(group, "по правому циферблату");
        group.check(Store.LEFT.equals(Store.callSide(this)) ? byLeft.getId() : byRight.getId());
        group.setPadding(0, 0, 0, title.getPaddingTop());
        group.setOnCheckedChangeListener((g, id) -> {
            Store.setCallSide(this, id == byLeft.getId() ? Store.LEFT : Store.RIGHT);
            changed();
        });
        box.addView(group);
    }

    private RadioButton radio(RadioGroup group, String label) {
        RadioButton b = new RadioButton(this);
        b.setId(View.generateViewId());
        b.setText(label);
        b.setTextSize(16);
        group.addView(b);
        return b;
    }

    /** Список городов с поиском по названию. */
    private void chooseCity(String side) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, 0);
        EditText search = new EditText(this);
        search.setHint("Город");
        search.setSingleLine(true);
        ListView list = new ListView(this);
        box.addView(search);
        box.addView(list);

        List<Zones.Item> all = Zones.all();
        ArrayAdapter<Zones.Item> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, new ArrayList<>(all));
        list.setAdapter(adapter);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(Store.LEFT.equals(side) ? "Левый циферблат" : "Правый циферблат")
                .setView(box)
                .setNegativeButton("Отмена", null)
                .create();
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable text) {
                adapter.setNotifyOnChange(false);
                adapter.clear();
                adapter.addAll(Zones.filter(all, text.toString()));
                adapter.notifyDataSetChanged();
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            Zones.Item item = adapter.getItem(position);
            if (item == null) return;
            Store.setZone(this, side, item.zone);
            dialog.dismiss();
            changed();
        });
        dialog.show();
    }

    private void changed() {
        show();
        WidgetUpdater.updateAsync(this, null);
    }

    private void askAccess() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, 1);
        } else {
            // Android больше не покажет запрос — только через настройки приложения.
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)));
        }
    }

    private void pin() {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        if (!m.isRequestPinAppWidgetSupported()
                || !m.requestPinAppWidget(new ComponentName(this, ZonesWidget.class), null, null)) {
            Toast.makeText(this, "Зажми пустое место на экране → Виджеты → Time Zones", Toast.LENGTH_LONG).show();
        }
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    private TextView text(LinearLayout box, int sp) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setPadding(0, 0, 0, Math.round(16 * getResources().getDisplayMetrics().density));
        box.addView(t);
        return t;
    }

    private Button button(LinearLayout box, String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        box.addView(b);
        return b;
    }
}
