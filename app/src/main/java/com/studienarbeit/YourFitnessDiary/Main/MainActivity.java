package com.studienarbeit.YourFitnessDiary.Main;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import android.app.DatePickerDialog;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.GetterSetter.GetterSetterNahrungsmittel;
import com.studienarbeit.YourFitnessDiary.GetterSetter.GetterSetterTaetigkeiten;
import com.studienarbeit.YourFitnessDiary.Adapter.MainAdapter;
import com.studienarbeit.YourFitnessDiary.Nahrungsliste.NahrungslisteActivity;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;
import com.studienarbeit.YourFitnessDiary.Adapter.TaetigkeitenlisteAdapter;

import java.util.ArrayList;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {
    private static final String EXTRA_SELECTED_DATE = "selectedDate";
    private static final String STATE_SELECTED_DATE = "selectedDate";
    private static final String STATE_LAST_TODAY_DATE = "lastTodayDate";
    private DBHelper dbHelper;

    private TextView tVmain_carbs, tVmain_fette, tVmain_eiweiss, tVmain_KcalGes, tV_kcalUebrig;
    private Button btn_Nahrunghinzu, btn_verbrKcalHinzu;
    private RecyclerView rV_main, rV_TaetigkeitenMain;
    private ArrayList<GetterSetterNahrungsmittel> nahrungList= new ArrayList<>();
    private MainAdapter mainAdapter;
    private TaetigkeitenlisteAdapter taetigkeitenlisteAdapter;
    private ArrayList<GetterSetterTaetigkeiten> taetigkeitenlist = new ArrayList<>();
    private ImageView imgV_kcalRechner, imgV_ziel;
    private LinearLayout layout_emptyDataMain;
    private ScrollView scrollview_main;
    private TextView tVmain_kcalverbrauch, tVmain_differenz, tvSelectedDate, tvWeekBalance;
    private TextView tvPreviousDate, tvNextDate;

    // Für Nährwerterechner
    private String kcalKonsum;
    private String carbs;
    private String fette;
    private String eiweiss;
    private String kcalVerbrauch;
    private String kcaldifferenz;
    double[] kalorienArray, carbsArray, fetteArray, eiweissArray, portionenArray;
    double kcaldifferenzD = 0;
    double uebrigeKcalD = 0;

    // Für passiven Verbrauchsrechner:
    private String idUd="null", geschlechtS="null", gewichtS="null", alterS="null", groesseS="null",
            kalorienzufuhrS="null", sportS="null";
    double gewichtD, alterD, groesseD, kalorienzufuhrD, sportD, ergebnisD;

    private TextView tV_ziel;
    private String selectedDate;
    private String lastTodayDate;
    private String selectedWeight;

    private static final String TAG = "creation";
    String ziel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        dbHelper = new DBHelper(this);
        String today = DBHelper.getTodayDate();
        selectedDate = savedInstanceState == null
                ? getIntent().getStringExtra(EXTRA_SELECTED_DATE) : savedInstanceState.getString(STATE_SELECTED_DATE);
        if (!isValidDate(selectedDate)) {
            selectedDate = today;
        }
        lastTodayDate = savedInstanceState == null
                ? today : savedInstanceState.getString(STATE_LAST_TODAY_DATE, today);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }
        tV_ziel = findViewById(R.id.tV_ziel);
        tV_kcalUebrig = findViewById(R.id.tV_kcalUebrig);
        imgV_ziel = findViewById(R.id.imgV_ziel);
        tvSelectedDate = findViewById(R.id.tv_selectedDate);
        tvWeekBalance = findViewById(R.id.tv_weekBalance);
        tvPreviousDate = findViewById(R.id.tv_previousDate);
        tvNextDate = findViewById(R.id.tv_nextDate);
        scrollview_main = findViewById(R.id.scrollview_main);
        layout_emptyDataMain = findViewById(R.id.layout_emptyDataMain);
        tVmain_differenz = findViewById(R.id.tVmain_differenz);
        tVmain_carbs = findViewById(R.id.tVmain_carbs);
        tVmain_fette = findViewById(R.id.tVmain_fette);
        tVmain_eiweiss = findViewById(R.id.tVmain_eiweiss);
        tVmain_KcalGes = findViewById(R.id.tVmain_KcalGes);
        btn_Nahrunghinzu = findViewById(R.id.btnMain_Nahrunghinzu);
        rV_main = findViewById(R.id.rV_main);
        rV_TaetigkeitenMain = findViewById(R.id.rV_TaetigkeitenMain);
        btn_verbrKcalHinzu = findViewById(R.id.btn_verbrKcalHinzu);
        imgV_kcalRechner = findViewById(R.id.imgV_kcalRechner);
        tVmain_kcalverbrauch = findViewById(R.id.tVmain_kcalverbrauch);
        imgV_ziel.setOnClickListener(this);
        btn_verbrKcalHinzu.setOnClickListener(this);
        btn_Nahrunghinzu.setOnClickListener(this);
        imgV_kcalRechner.setOnClickListener(this);
        tvPreviousDate.setOnClickListener(v -> changeSelectedDate(-1));
        tvNextDate.setOnClickListener(v -> changeSelectedDate(1));
        tvSelectedDate.setOnClickListener(v -> showDatePicker());

        mainAdapter = new MainAdapter(MainActivity.this, this, nahrungList, selectedDate);
        rV_main.setAdapter(mainAdapter);
        rV_main.setLayoutManager(new LinearLayoutManager(MainActivity.this));
        taetigkeitenlisteAdapter = new TaetigkeitenlisteAdapter(MainActivity.this, this, taetigkeitenlist);
        rV_TaetigkeitenMain.setAdapter(taetigkeitenlisteAdapter);
        rV_TaetigkeitenMain.setLayoutManager(new LinearLayoutManager(MainActivity.this));

        createDummyUser();
        swipeToDelete();
        swipeToDeleteTaet();
        refreshSelectedDate();
    }


    // Kalorienverbrauch berechnen und anzeigen
    // Bedingungen: dummy-Userdata (onCreate) oder Userdata (Display), Kalorienkonsum (onCreate)
    private void kalorienverbrauchsrechner() {
        // Benutzerdaten von Datenbank abfragen
        String maxID3 = dbHelper.getMaxIdUserdata();
        Cursor cursor3 = dbHelper.readUserdataBody(maxID3);
        int s = 0;
        if (cursor3.moveToFirst()) {
            do {
                idUd = cursor3.getString(0); // ID
                geschlechtS = cursor3.getString(1); // geschlecht
                gewichtS = cursor3.getString(2); // gewicht
                alterS = cursor3.getString(3); // alter
                groesseS = cursor3.getString(4); // groesse
                kalorienzufuhrS = cursor3.getString(5); // kalorienzufuhr
                sportS = cursor3.getString(6); // sport
                s++;
            } while (cursor3.moveToNext());
        }
        cursor3.close();

        // .addUserdata fehlgeschlagen, speichert trotzdem die Werte, aber beim Ersten abrufen sind sie null
        if (geschlechtS.equals("null")) {
            geschlechtS = "Männlich";
            gewichtS = "80";
            alterS = "25";
            groesseS = "180";
            kalorienzufuhrS = "0";
            sportS = "0";
        }
        //  Alle Strings zu Double konvertieren
        gewichtD = Double.parseDouble(selectedWeight == null ? gewichtS : selectedWeight);
        alterD = Double.parseDouble(alterS);
        groesseD = Double.parseDouble(groesseS);
        kalorienzufuhrD = Double.parseDouble(kcalKonsum);
        // Aktivitäten von Datenbank abfragen und aufsummieren
        String[] sportA = dbHelper.getAllVerbrKcalMainTaet(selectedDate);
        sportD = 0.0;
        for (String value : sportA) {
            double num = Double.parseDouble(value);
            sportD += num;
        }
        sportS = String.valueOf(sportD);
        sportD = Double.parseDouble(sportS);

        // Formeln zur Berechnung des Gesamtverbrauchs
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
        kcalVerbrauch = tVmain_kcalverbrauch.getText().toString().trim();
        if (kcalVerbrauch.length() > 0) {
            kcaldifferenzD = (Double.parseDouble(kcalKonsum) - Double.parseDouble(kcalVerbrauch));
        }
        kcaldifferenzD = Math.round(kcaldifferenzD * 100.0) / 100.0;
        kcaldifferenz = String.valueOf(kcaldifferenzD);
        tVmain_differenz.setText(kcaldifferenz);
        if (tVmain_differenz.getText().toString().equals("0.0")) {
            tVmain_differenz.setText("0");
        } else {
            tVmain_differenz.setText(kcaldifferenz);
        }

        // Übrige Kcal berechnen und setzen (Differenz + Zieldifferenz)
        if (!tVmain_differenz.getText().toString().isEmpty() && !tV_ziel.getText().toString().isEmpty()) {
            String diff = tVmain_differenz.getText().toString().trim();
            String zielDiff = tV_ziel.getText().toString().trim();
            double diffD = Double.parseDouble(diff);
            double zielDiffD = Double.parseDouble(zielDiff);

            // Noch zu essen
            uebrigeKcalD = Double.parseDouble(kcalVerbrauch) + zielDiffD - Double.parseDouble(kcalKonsum);
            uebrigeKcalD = Math.round(uebrigeKcalD * 100.0) / 100.0;
            tV_kcalUebrig.setText(String.valueOf(uebrigeKcalD));
        } else {
            tV_kcalUebrig.setText("0");
        }
    }




    @Override
    protected void onResume() {
        super.onResume();
        if (dbHelper == null) {
            return;
        }
        String today = DBHelper.getTodayDate();
        if (!today.equals(lastTodayDate)) {
            if (lastTodayDate.equals(selectedDate)) {
                selectedDate = today;
            }
            lastTodayDate = today;
        }
        refreshSelectedDate();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(STATE_SELECTED_DATE, selectedDate);
        outState.putString(STATE_LAST_TODAY_DATE, lastTodayDate);
        super.onSaveInstanceState(outState);
    }


    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btnMain_Nahrunghinzu) {
            Intent intent = new Intent(this, NahrungslisteActivity.class);
            intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
            startActivity(intent);
        }
        if (v.getId() == R.id.imgV_ziel) {
            ZielSetzenPopup zielSetzenPopup = new ZielSetzenPopup
                    (MainActivity.this, tV_ziel.getText().toString().trim());
            zielSetzenPopup.show();
            zielSetzenPopup.setOnCancelListener(new DialogInterface.OnCancelListener() {
                @Override
                public void onCancel(DialogInterface dialog) { }
            });
            zielSetzenPopup.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    // Variable von MainPopupZielSetzen.class empfangen
                    SharedPreferences prefs = MainActivity.this.getSharedPreferences
                            ("MyPrefs.MainPopupZielSetzen", MainActivity.MODE_PRIVATE);
                    ziel = prefs.getString("schlüsselZiel", "nichts");
                    tV_ziel.setText(ziel);

                    String maxID = dbHelper.getMaxIdUserdata();
                    dbHelper.updateZielUserdata(maxID, ziel);
                    dbHelper.saveDailyMeta(selectedDate, tVmain_kcalverbrauch.getText().toString(),
                            ziel, selectedWeight);
                    kalorienverbrauchsrechner();
                    kaloriendifferenzenrechner();
                    saveSelectedDayMeta();
                    updateWeekBalance();
                }
            });


        }
        if (v.getId() == R.id.imgV_kcalRechner) {
            String maxID = dbHelper.getMaxIdUserdata();
            dbHelper.updateDailyKcal(maxID, tVmain_KcalGes.getText().toString().trim());
            KcalRechnerPopup mainKcalrechnerPopup = new KcalRechnerPopup(MainActivity.this, selectedDate);
            mainKcalrechnerPopup.show();

            mainKcalrechnerPopup.setOnCancelListener(new DialogInterface.OnCancelListener() {
                @Override
                public void onCancel(DialogInterface dialog) { }
            });
            mainKcalrechnerPopup.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    refreshSelectedDate();
                }
            });
        }

        if (v.getId() == R.id.btn_verbrKcalHinzu) {
            VerbrKcalHinzuPopup taetigkeitSchnellHinzufuegen =
                    new VerbrKcalHinzuPopup(MainActivity.this, selectedDate);
            taetigkeitSchnellHinzufuegen.show();

            taetigkeitSchnellHinzufuegen.setOnCancelListener(new DialogInterface.OnCancelListener() {
                @Override
                public void onCancel(DialogInterface dialog) { }
            });
            taetigkeitSchnellHinzufuegen.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) { }
            });
        }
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

                try (Cursor cursor = dbHelper.readNaehrwerteMain(selectedDate)) {
                    kalorienArray = new double[cursor.getCount()];
                    carbsArray = new double[cursor.getCount()];
                    fetteArray = new double[cursor.getCount()];
                    eiweissArray = new double[cursor.getCount()];
                    portionenArray = new double[cursor.getCount()];
                    int i = 0;
                    if (cursor.moveToFirst()) {
                        do {
                            // new*-Werte sind bereits auf die gewählte Portionsmenge skaliert.
                            kalorienArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(0), 0);
                            carbsArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(1), 0);
                            fetteArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(2), 0);
                            eiweissArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(3), 0);
                            portionenArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(4), 0);
                            i++;
                        } while (cursor.moveToNext());
                    }
                }

                kcalKonsum = sumAndFormat(kalorienArray);
                carbs = sumAndFormat(carbsArray);
                fette = sumAndFormat(fetteArray);
                eiweiss = sumAndFormat(eiweissArray);

                tVmain_KcalGes.setText(kcalKonsum);
                tVmain_carbs.setText(carbs);
                tVmain_fette.setText(fette);
                tVmain_eiweiss.setText(eiweiss);

                kalorienverbrauchsrechner();
                kaloriendifferenzenrechner();
                saveSelectedDayMeta();
                updateWeekBalance();
                updateEmptyState();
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
                updateWeekBalance();
                updateEmptyState();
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
        try (Cursor cursor = dbHelper.readNaehrwerteMain(selectedDate)) {
            kalorienArray = new double[cursor.getCount()];  // getCount() = Länge von size of cursor
            carbsArray = new double[cursor.getCount()];
            fetteArray = new double[cursor.getCount()];
            eiweissArray = new double[cursor.getCount()];
            portionenArray = new double[cursor.getCount()];
            int i = 0;
            if (cursor.moveToFirst()) {
                do {
                    // new*-Werte sind bereits auf die gewählte Portionsmenge skaliert.
                    kalorienArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(0), 0);
                    carbsArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(1), 0);
                    fetteArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(2), 0);
                    eiweissArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(3), 0);
                    portionenArray[i] = NumericUtils.parseDoubleSafe(cursor.getString(4), 0);
                    i++;
                } while (cursor.moveToNext());
            }
        }

        kcalKonsum = sumAndFormat(kalorienArray);
        carbs = sumAndFormat(carbsArray);
        fette = sumAndFormat(fetteArray);
        eiweiss = sumAndFormat(eiweissArray);

        tVmain_KcalGes.setText(kcalKonsum);
        tVmain_carbs.setText(carbs);
        tVmain_fette.setText(fette);
        tVmain_eiweiss.setText(eiweiss);
    }

    private void createDummyUser() {
        SharedPreferences prefs = MainActivity.this.getSharedPreferences
                ("MyPrefs.MainCustomPopupFirstStart19", Context.MODE_PRIVATE);
        boolean addUserdataLeer = prefs.getBoolean("addUserdataLeer", true);  // true, wenn kein Wert in "addUserdata" gefunden
        if (addUserdataLeer) {
            // Tabelle leer, Dummy Userdata-Zeile anlegen
            Log.e(TAG, "SP addUserdataLeer ist true");
            dbHelper.addUserdata("Männlich", "80", "25", "180",
                    "0", "0", "0", "0", "0", "0", "0", "0");
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("addUserdataLeer", false);  // SP auf false setzen
            editor.apply();
        } else {
            Log.e(TAG, "SP addUserdataLeer ist false");
        }

        // Zieldifferenz von Datenbank abfragen und setzen
        String maxxID = dbHelper.getMaxIdUserdata();
        String ziel = dbHelper.getZielByID(maxxID);
        if (ziel == null) {
            tV_ziel.setText("0");
        } else {
            tV_ziel.setText(ziel);
        }

    }

    private void refreshSelectedDate() {
        mainAdapter.setSelectedDate(selectedDate);
        refreshDateBar();
        loadSelectedDayMeta();
        storeDataInArraysMain();
        storeDataInArraysMainTaet();
        readNaehrwerteAndSet();
        kalorienverbrauchsrechner();
        kaloriendifferenzenrechner();
        saveSelectedDayMeta();
        updateWeekBalance();
        updateEmptyState();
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
        layout_emptyDataMain.setVisibility(nahrungList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateWeekBalance() {
        Calendar start = calendarForDate(selectedDate);
        start.add(Calendar.DAY_OF_MONTH, -6);
        String startDate = formatDate(start);
        try (Cursor balance = dbHelper.getWeeklyBalance(startDate, selectedDate)) {
            if (balance.moveToFirst()) {
                int days = balance.getInt(0);
                double average = days == 0 ? 0 : balance.getDouble(1);
                double difference = days == 0 ? 0 : balance.getDouble(2);
                tvWeekBalance.setText(days + "/7 Tage: Ø " + sumAndFormat(new double[]{average})
                        + " kcal/Tag · " + sumAndFormat(new double[]{difference}) + " kcal");
            }
        }
    }

    private void refreshDateBar() {
        tvSelectedDate.setText(selectedDate);
    }

    private void changeSelectedDate(int days) {
        Calendar date = calendarForDate(selectedDate);
        date.add(Calendar.DAY_OF_MONTH, days);
        selectedDate = formatDate(date);
        refreshSelectedDate();
    }

    private void showDatePicker() {
        Calendar date = calendarForDate(selectedDate);
        new DatePickerDialog(this, (DatePicker view, int year, int month, int dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);
            selectedDate = formatDate(selected);
            refreshSelectedDate();
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)).show();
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

}
