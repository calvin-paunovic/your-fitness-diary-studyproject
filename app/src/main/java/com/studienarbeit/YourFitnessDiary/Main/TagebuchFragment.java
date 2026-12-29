package com.studienarbeit.YourFitnessDiary.Main;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studienarbeit.YourFitnessDiary.Adapter.MainAdapter;
import com.studienarbeit.YourFitnessDiary.Adapter.TaetigkeitenlisteAdapter;
import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.GetterSetter.GetterSetterNahrungsmittel;
import com.studienarbeit.YourFitnessDiary.GetterSetter.GetterSetterTaetigkeiten;
import com.studienarbeit.YourFitnessDiary.Nahrungsliste.NahrungslisteActivity;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class TagebuchFragment extends Fragment implements View.OnClickListener {
    public static final String EXTRA_SELECTED_DATE = "selectedDate";
    private View rootView;
    private DBHelper dbHelper;

    private TextView tVmain_KcalGes;
    private RecyclerView rV_main, rV_TaetigkeitenMain;
    private final ArrayList<GetterSetterNahrungsmittel> nahrungList = new ArrayList<>();
    private MainAdapter mainAdapter;
    private TaetigkeitenlisteAdapter taetigkeitenlisteAdapter;
    private final ArrayList<GetterSetterTaetigkeiten> taetigkeitenlist = new ArrayList<>();
    private TextView tVmain_kcalverbrauch, tvSelectedDate;
    private LinearLayout weekStrip;

    // Für Nährwerterechner
    private String kcalKonsum;

    // Für passiven Verbrauchsrechner:
    private String geschlechtS, gewichtS, alterS, groesseS;

    private TextView tV_ziel;
    private String selectedDate;
    private String pendingDate;
    private String selectedWeight;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_tagebuch, container, false);
        MainActivity host = (MainActivity) requireActivity();
        dbHelper = new DBHelper(requireContext());
        selectedDate = isValidDate(pendingDate) ? pendingDate : host.getSelectedDate();
        tV_ziel = findViewById(R.id.tV_ziel);
        tvSelectedDate = findViewById(R.id.tv_selectedDate);
        TextView tvPreviousDate = findViewById(R.id.tv_previousDate);
        TextView tvNextDate = findViewById(R.id.tv_nextDate);
        TextView tvToday = findViewById(R.id.tv_today);
        weekStrip = findViewById(R.id.week_strip);
        tVmain_KcalGes = findViewById(R.id.tVmain_KcalGes);
        Button btn_Nahrunghinzu = findViewById(R.id.btnMain_Nahrunghinzu);
        rV_main = findViewById(R.id.rV_main);
        rV_TaetigkeitenMain = findViewById(R.id.rV_TaetigkeitenMain);
        Button btn_verbrKcalHinzu = findViewById(R.id.btn_verbrKcalHinzu);
        tVmain_kcalverbrauch = findViewById(R.id.tVmain_kcalverbrauch);
        findViewById(R.id.card_kcalUebrig).setOnClickListener(v -> openKalorienziel());
        btn_verbrKcalHinzu.setOnClickListener(this);
        btn_Nahrunghinzu.setOnClickListener(this);
        tvPreviousDate.setOnClickListener(v -> changeSelectedDate(-7));
        tvNextDate.setOnClickListener(v -> changeSelectedDate(7));
        tvSelectedDate.setOnClickListener(v -> showDatePicker());
        tvToday.setOnClickListener(v -> {
            selectDate(DBHelper.getTodayDate());
        });

        mainAdapter = new MainAdapter(requireActivity(), requireContext(), nahrungList, selectedDate);
        rV_main.setAdapter(mainAdapter);
        rV_main.setLayoutManager(new LinearLayoutManager(requireContext()));
        taetigkeitenlisteAdapter = new TaetigkeitenlisteAdapter(requireActivity(), requireContext(), taetigkeitenlist);
        rV_TaetigkeitenMain.setAdapter(taetigkeitenlisteAdapter);
        rV_TaetigkeitenMain.setLayoutManager(new LinearLayoutManager(requireContext()));

        ensureDefaultUser();
        swipeToDelete();
        swipeToDeleteTaet();
        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        MainActivity host = (MainActivity) requireActivity();
        host.refreshVisibleFragmentIfDirty();
    }

    private <T extends View> T findViewById(int id) {
        return rootView.findViewById(id);
    }

    void openDate(String date) {
        if (isValidDate(date)) {
            pendingDate = date;
            selectedDate = date;
        }
    }

    boolean refreshForHost() {
        if (!canRefresh()) {
            return false;
        }
        MainActivity host = (MainActivity) getActivity();
        String date = isValidDate(pendingDate) ? pendingDate : host.getSelectedDate();
        if (isValidDate(date)) {
            selectedDate = date;
        }
        return refreshSelectedDate();
    }


    // Kalorienverbrauch berechnen und anzeigen
    private void kalorienverbrauchsrechner() {
        String maxID3 = dbHelper.getMaxIdUserdata();
        try (Cursor cursor3 = dbHelper.readUserdataBody(maxID3)) {
            if (cursor3 != null && cursor3.moveToFirst()) {
                geschlechtS = cursor3.getString(1);
                gewichtS = cursor3.getString(2);
                alterS = cursor3.getString(3);
                groesseS = cursor3.getString(4);
            }
        }

        if (geschlechtS == null || geschlechtS.isEmpty() || "null".equals(geschlechtS)) {
            geschlechtS = "Männlich";
            gewichtS = "80";
            alterS = "25";
            groesseS = "180";
        }
        double gewichtD = NumericUtils.parseDoubleSafe(
                selectedWeight == null ? gewichtS : selectedWeight, 0);
        double alterD = NumericUtils.parseDoubleSafe(alterS, 0);
        double groesseD = NumericUtils.parseDoubleSafe(groesseS, 0);
        double kalorienzufuhrD = NumericUtils.parseDoubleSafe(kcalKonsum, 0);
        String[] sportA = dbHelper.getAllVerbrKcalMainTaet(selectedDate);
        double sportD = 0.0;
        for (String value : sportA) {
            sportD += NumericUtils.parseDoubleSafe(value, 0);
        }

        double ergebnisD = 0;
        if (geschlechtS.equals("Männlich")) {
            ergebnisD = (10 * gewichtD) + (6.25 * groesseD) - (5 * alterD) + 5
                    + kalorienzufuhrD / 10 + sportD;
        }
        if (geschlechtS.equals("Weiblich")) {
            ergebnisD = (10 * gewichtD) + (6.25 * groesseD) - (5 * alterD) - 161
                    + kalorienzufuhrD/10 + sportD;
            }

        tVmain_kcalverbrauch.setText(String.format(Locale.US, "%.1f", ergebnisD));
    }

    // Kcaldiff, Zieldiff und uebrigeKcal berechnen und anzeigen
    // Bedingungen: Kalorienverbrauch (Display), Zielkaloriendifferenz (Display), Kalorienkonsum (onCreate)
    private void kaloriendifferenzenrechner() {
        // Gesamtkaloriendifferenz berechnen und anzeigen (ist GONE)
        String kcalVerbrauch = tVmain_kcalverbrauch.getText().toString().trim();
        double kcaldifferenzD = 0;
        if (!kcalVerbrauch.isEmpty()) {
            kcaldifferenzD = NumericUtils.parseDoubleSafe(kcalKonsum, 0)
                    - NumericUtils.parseDoubleSafe(kcalVerbrauch, 0);
        }
        kcaldifferenzD = Math.round(kcaldifferenzD * 100.0) / 100.0;
        String kcaldifferenz = String.valueOf(kcaldifferenzD);
        TextView tVmain_differenz = findViewById(R.id.tVmain_differenz);
        TextView tV_kcalUebrig = findViewById(R.id.tV_kcalUebrig);
        if (kcaldifferenz.equals("0.0")) {
            tVmain_differenz.setText("0");
        } else {
            tVmain_differenz.setText(kcaldifferenz);
        }

        // Übrige Kcal berechnen und setzen (Differenz + Zieldifferenz)
        if (!tVmain_differenz.getText().toString().isEmpty() && !tV_ziel.getText().toString().isEmpty()) {
            String zielDiff = tV_ziel.getText().toString().trim();
            double zielDiffD = NumericUtils.parseDoubleSafe(zielDiff, 0);

            // Noch zu essen
            double uebrigeKcalD = NumericUtils.parseDoubleSafe(kcalVerbrauch, 0)
                    + zielDiffD - NumericUtils.parseDoubleSafe(kcalKonsum, 0);
            uebrigeKcalD = Math.round(uebrigeKcalD * 100.0) / 100.0;
            tV_kcalUebrig.setText(String.valueOf(uebrigeKcalD));
        } else {
            tV_kcalUebrig.setText("0");
        }
    }


    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btnMain_Nahrunghinzu) {
            Intent intent = new Intent(requireContext(), NahrungslisteActivity.class);
            intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
            startActivity(intent);
        }
        if (v.getId() == R.id.btn_verbrKcalHinzu) {
            VerbrKcalHinzuPopup taetigkeitSchnellHinzufuegen =
                    new VerbrKcalHinzuPopup(requireContext(), selectedDate, () -> {
                        MainActivity host = (MainActivity) requireActivity();
                        host.markDiaryAndHistoryDirty();
                        host.refreshVisibleFragmentIfDirty();
                    });
            taetigkeitSchnellHinzufuegen.show();
        }
    }

    private void openKalorienziel() {
        String maxID = dbHelper.getMaxIdUserdata();
        dbHelper.updateDailyKcal(maxID, tVmain_KcalGes.getText().toString().trim());
        MainActivity host = (MainActivity) requireActivity();
        host.markGoalDirty();
        host.selectTab(R.id.navigation_goal, true);
    }



    private void storeDataInArraysMain() {
        nahrungList.clear();
        try (Cursor cursor = dbHelper.readAllDataMain(selectedDate)) {
            while (cursor.moveToNext()) {  // Liest alle Daten vom cursor
                nahrungList.add(new GetterSetterNahrungsmittel(cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6),
                        cursor.getString(7),
                        cursor.getString(8),
                        cursor.getString(9),
                        cursor.getString(10),
                        cursor.getInt(11),
                        cursor.getString(12),
                        cursor.getString(13),
                        cursor.getString(14),
                        cursor.getString(15),
                        cursor.getString(16),
                        cursor.getString(17),
                        cursor.getString(18),
                        cursor.getString(19),
                        cursor.getString(20),
                        cursor.getString(21),
                        cursor.getString(22),
                        cursor.getString(23)));
            }
        }
        mainAdapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void storeDataInArraysMainTaet() {
        taetigkeitenlist.clear();
        try (Cursor cursor = dbHelper.readAllDataMainTaet(selectedDate)) {
            while (cursor.moveToNext()) {  // Liest alle Daten vom cursor
                taetigkeitenlist.add(new GetterSetterTaetigkeiten(cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getInt(5)));
            }
        }
        taetigkeitenlisteAdapter.notifyDataSetChanged();
    }


    private void swipeToDelete() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                String newID = (String) viewHolder.itemView.getTag();
                dbHelper.deleteOneRow_main(selectedDate, newID);
                mainAdapter.removeItem(viewHolder.getBindingAdapterPosition());  // Methode in MainAdapter

                readNaehrwerteAndSet();

                kalorienverbrauchsrechner();
                kaloriendifferenzenrechner();
                saveSelectedDayMeta();
                updateWeekStrip();
                updateEmptyState();
                MainActivity host = (MainActivity) requireActivity();
                host.markHistoryDirty();
                host.markGoalDirty();
            }
        }).attachToRecyclerView(rV_main);
    }

    private void swipeToDeleteTaet() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                String newID = (String) viewHolder.itemView.getTag();
                dbHelper.deleteOneRow_mainTaet(selectedDate, newID);
                taetigkeitenlisteAdapter.removeItem(viewHolder.getBindingAdapterPosition());

                kalorienverbrauchsrechner();
                kaloriendifferenzenrechner();
                saveSelectedDayMeta();
                updateWeekStrip();
                updateEmptyState();
                MainActivity host = (MainActivity) requireActivity();
                host.markHistoryDirty();
                host.markGoalDirty();
            }
        }).attachToRecyclerView(rV_TaetigkeitenMain);
    }


    private String sumAndFormat(double[] values) {
        double sum = 0;
        for (double value : values) {
            sum += value;
        }
        double rounded = Math.round(sum * 10.0) / 10.0;
        if (rounded == 0) {
            return "0";
        }
        if (rounded == Math.rint(rounded)) {
            return String.valueOf((long) rounded);
        }
        return String.format(Locale.US, "%.1f", rounded);
    }

    private void readNaehrwerteAndSet() {
        // Nährwerte und ProPortion ablesen
        double[] kalorienArray;
        double[] carbsArray;
        double[] fetteArray;
        double[] eiweissArray;
        try (Cursor cursor = dbHelper.readNaehrwerteMain(selectedDate)) {
            kalorienArray = new double[cursor.getCount()];  // getCount() = Länge von size of cursor
            carbsArray = new double[cursor.getCount()];
            fetteArray = new double[cursor.getCount()];
            eiweissArray = new double[cursor.getCount()];
            int i = 0;
            if (cursor.moveToFirst()) {
                do {
                    // new*-Werte sind bereits auf die gewählte Portionsmenge skaliert.
                    kalorienArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(0), 0);
                    carbsArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(1), 0);
                    fetteArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(2), 0);
                    eiweissArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(3), 0);
                    i++;
                } while (cursor.moveToNext());
            }
        }

        kcalKonsum = sumAndFormat(kalorienArray);
        String carbs = sumAndFormat(carbsArray);
        String fette = sumAndFormat(fetteArray);
        String eiweiss = sumAndFormat(eiweissArray);

        TextView tVmain_carbs = findViewById(R.id.tVmain_carbs);
        TextView tVmain_fette = findViewById(R.id.tVmain_fette);
        TextView tVmain_eiweiss = findViewById(R.id.tVmain_eiweiss);
        tVmain_KcalGes.setText(kcalKonsum);
        tVmain_carbs.setText(carbs);
        tVmain_fette.setText(fette);
        tVmain_eiweiss.setText(eiweiss);
    }

    private void ensureDefaultUser() {
        String maxId = dbHelper.getMaxIdUserdata();
        boolean hasUserData;
        try (Cursor cursor = dbHelper.readUserdataBody(maxId)) {
            hasUserData = cursor != null && cursor.moveToFirst();
        }
        if (!hasUserData) {
            dbHelper.addUserdata("Männlich", "80", "25", "180",
                    "0", "0", "0", "0", "0", "0", "0", "0");
        }
    }

    private boolean refreshSelectedDate() {
        if (!canRefresh()) {
            return false;
        }
        MainActivity host = (MainActivity) getActivity();
        host.updateSelectedDate(selectedDate);
        host.markGoalDirty();
        mainAdapter.setSelectedDate(selectedDate);
        refreshDateBar();
        loadSelectedDayMeta();
        storeDataInArraysMain();
        storeDataInArraysMainTaet();
        readNaehrwerteAndSet();
        kalorienverbrauchsrechner();
        kaloriendifferenzenrechner();
        saveSelectedDayMeta();
        updateWeekStrip();
        updateEmptyState();
        pendingDate = null;
        return true;
    }

    private boolean canRefresh() {
        return isAdded() && getView() != null && getView() == rootView
                && dbHelper != null && mainAdapter != null && taetigkeitenlisteAdapter != null
                && rV_main != null && rV_TaetigkeitenMain != null
                && tVmain_KcalGes != null && tVmain_kcalverbrauch != null
                && tvSelectedDate != null && weekStrip != null && tV_ziel != null
                && selectedDate != null && getActivity() instanceof MainActivity;
    }

    private void loadSelectedDayMeta() {
        String maxId = dbHelper.getMaxIdUserdata();
        try (Cursor user = dbHelper.readUserdataBody(maxId)) {
            if (user != null && user.moveToFirst()) {
                geschlechtS = user.getString(1);
                gewichtS = user.getString(2);
                alterS = user.getString(3);
                groesseS = user.getString(4);
            }
        }
        String currentGoal = dbHelper.getZielByID(maxId);
        try (Cursor meta = dbHelper.readDailyMeta(selectedDate)) {
            if (meta.moveToFirst()) {
                tV_ziel.setText(meta.getString(1));
                selectedWeight = meta.getString(2);
            } else {
                tV_ziel.setText(currentGoal == null ? "0" : currentGoal);
                selectedWeight = gewichtS;
            }
        }
        if (selectedWeight == null || selectedWeight.isEmpty()) {
            selectedWeight = "0";
        }
    }

    private void saveSelectedDayMeta() {
        dbHelper.saveDailyMeta(selectedDate, tVmain_kcalverbrauch.getText().toString().trim(),
                tV_ziel.getText().toString().trim(), selectedWeight);
    }

    private void updateEmptyState() {
        LinearLayout layout_emptyDataMain = findViewById(R.id.layout_emptyDataMain);
        layout_emptyDataMain.setVisibility(nahrungList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void refreshDateBar() {
        String today = DBHelper.getTodayDate();
        Calendar selected = calendarForDate(selectedDate);
        if (selectedDate.equals(today)) {
            tvSelectedDate.setText("Heute · " + new SimpleDateFormat("d. MMM.", Locale.GERMANY)
                    .format(selected.getTime()));
        } else {
            tvSelectedDate.setText(new SimpleDateFormat("EEE, d. MMM yyyy", Locale.GERMANY)
                    .format(selected.getTime()));
        }
        findViewById(R.id.tv_today).setVisibility(selectedDate.equals(today) ? View.GONE : View.VISIBLE);
    }

    private void updateWeekStrip() {
        Calendar firstDay = calendarForDate(selectedDate);
        int offsetFromMonday = (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        firstDay.add(Calendar.DAY_OF_MONTH, -offsetFromMonday);
        String weekStart = formatDate(firstDay);
        Calendar lastDay = (Calendar) firstDay.clone();
        lastDay.add(Calendar.DAY_OF_MONTH, 6);
        Map<String, double[]> days = new HashMap<>();
        try (Cursor cursor = dbHelper.getCalendarDaySummaries(weekStart, formatDate(lastDay))) {
            while (cursor.moveToNext()) {
                days.put(cursor.getString(0), new double[]{
                        cursor.getDouble(1), cursor.getDouble(2), cursor.getDouble(3)
                });
            }
        }
        String[] dayNames = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
        weekStrip.removeAllViews();
        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) firstDay.clone();
            day.add(Calendar.DAY_OF_MONTH, i);
            String date = formatDate(day);
            boolean selected = date.equals(selectedDate);
            LinearLayout cell = new LinearLayout(requireContext());
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(android.view.Gravity.CENTER);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setPadding(0, dp(6), 0, dp(6));
            if (selected) {
                cell.setBackgroundResource(R.drawable.fd_bg_surface_elevated);
            }

            TextView label = new TextView(requireContext());
            label.setText(dayNames[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            label.setTextColor(requireContext().getColor(
                    selected ? R.color.fd_primary : R.color.fd_text_secondary));
            cell.addView(label, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView number = new TextView(requireContext());
            number.setText(String.valueOf(day.get(Calendar.DAY_OF_MONTH)));
            number.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            number.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            number.setTextColor(requireContext().getColor(
                    selected ? R.color.fd_primary : R.color.fd_text_primary));
            cell.addView(number, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(6), dp(6));
            dotParams.topMargin = dp(3);
            double[] summary = days.get(date);
            dot.setBackgroundResource(R.drawable.fd_calendar_dot);
            int dotColor = summary == null ? R.color.fd_stroke_subtle
                    : summary[0] - summary[1] > summary[2] ? R.color.fd_accent_fat : R.color.fd_primary;
            dot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    requireContext().getColor(dotColor)));
            cell.addView(dot, dotParams);
            cell.setOnClickListener(view -> {
                selectDate(date);
            });
            LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            cellParams.setMargins(dp(2), 0, dp(2), 0);
            weekStrip.addView(cell, cellParams);
        }
    }

    private void changeSelectedDate(int days) {
        Calendar date = calendarForDate(selectedDate);
        date.add(Calendar.DAY_OF_MONTH, days);
        selectDate(formatDate(date));
    }

    private void showDatePicker() {
        Calendar date = calendarForDate(selectedDate);
        new DatePickerDialog(requireContext(), (DatePicker view, int year, int month, int dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);
            selectDate(formatDate(selected));
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void selectDate(String date) {
        if (!isValidDate(date)) {
            return;
        }
        selectedDate = date;
        ((MainActivity) requireActivity()).updateSelectedDate(date);
        refreshSelectedDate();
    }

    private Calendar calendarForDate(String date) {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        format.setTimeZone(TimeZone.getDefault());
        try {
            calendar.setTime(format.parse(date));
        } catch (ParseException e) {
            calendar.setTimeInMillis(System.currentTimeMillis());
        }
        return calendar;
    }

    private String formatDate(Calendar date) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setTimeZone(TimeZone.getDefault());
        return format.format(date.getTime());
    }

    private boolean isValidDate(String date) {
        if (date == null) {
            return false;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        format.setTimeZone(TimeZone.getDefault());
        try {
            return format.parse(date) != null;
        } catch (ParseException e) {
            return false;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

}
