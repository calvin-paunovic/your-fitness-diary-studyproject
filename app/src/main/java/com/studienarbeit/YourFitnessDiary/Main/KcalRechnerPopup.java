package com.studienarbeit.YourFitnessDiary.Main;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.activity.ComponentDialog;
import androidx.activity.OnBackPressedCallback;

import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;

import java.util.Locale;

public class KcalRechnerPopup extends ComponentDialog implements View.OnClickListener {

    private final String selectedDate;

    public KcalRechnerPopup(@NonNull Context context, String selectedDate) {
        super(context);
        this.selectedDate = selectedDate;
    }

    private static final String TAG = "creation";

    private Button btn_mainPopupClose, btn_mainPopupSpeichern;
    private EditText gewichtEt, alterEt, groesseEt;
    private TextView kalorienzufuhrEt, ergebnisTv, sportEt;
    private String geschlechtS, gewichtS, alterS, groesseS, kalorienzufuhrS, ergebnisS, idUd, sportS;
    private double gewichtD, alterD, groesseD, kalorienzufuhrD, ergebnisD, sportD;
    DBHelper dbHelper = new DBHelper(getContext());

    String [] dd_items = {"Männlich", "Weiblich"};
    AutoCompleteTextView dd_geschlecht;
    ArrayAdapter<String> adapterItems;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_kcalrechner_popup);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                setOnDismissListener(null);
                cancel();
            }
        });

        btn_mainPopupClose = findViewById(R.id.btn_mainPopupClose);
        sportEt = findViewById(R.id.sportEt);
        btn_mainPopupSpeichern = findViewById(R.id.btn_mainPopupSpeichern);
        gewichtEt = findViewById(R.id.gewichtEt);
        alterEt = findViewById(R.id.alterEt);
        groesseEt = findViewById(R.id.groesseEt);
        kalorienzufuhrEt = findViewById(R.id.kalorienzufuhrEt);
        ergebnisTv = findViewById(R.id.ergebnisTv);
        btn_mainPopupClose.setOnClickListener(this);
        btn_mainPopupSpeichern.setOnClickListener(this);
        Log.i(TAG, "MainCustomPopup gestartet");

        dd_geschlecht = findViewById(R.id.dd_geschlecht);
        adapterItems = new ArrayAdapter<String>(getContext(), android.R.layout.simple_spinner_dropdown_item, dd_items);
        dd_geschlecht.setAdapter(adapterItems);

        // Breite und Höhe des Popups einstellen
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        getWindow().setAttributes(params);

        getAndSetUserdata();
        kalorienverbrauchsrechner();

        TextWatcherErgebnis();
    }


    private void getAndSetUserdata() {
        String maxID = dbHelper.getMaxIdUserdata();
        Cursor cursor = dbHelper.readUserdataBody(maxID);
        int i = 0;
        if (cursor.moveToFirst()) {
            do {
                idUd = cursor.getString(0); // ID
                geschlechtS = cursor.getString(1); // geschlecht
                gewichtS = cursor.getString(2); // gewicht
                alterS = cursor.getString(3); // alter
                groesseS = cursor.getString(4); // groesse
                kalorienzufuhrS = cursor.getString(5); // kalorienzufuhr
                sportS = cursor.getString(6); // sport
                i++;
            } while (cursor.moveToNext());
        }
        cursor.close();
        dd_geschlecht.setText(geschlechtS);
        adapterItems = new ArrayAdapter<String>(getContext(), android.R.layout.simple_spinner_dropdown_item, dd_items);
        dd_geschlecht.setAdapter(adapterItems);
        gewichtEt.setText(gewichtS);
        alterEt.setText(alterS);
        groesseEt.setText(groesseS);

        String maxID2 = dbHelper.getMaxIdUserdata();
        kalorienzufuhrEt.setText(dbHelper.getDailyKcal(maxID2));

        // Verbrannte Kcal der Tätigkeiten von Datenbank abfragen
        String[] sportA = dbHelper.getAllVerbrKcalMainTaet(selectedDate);
        sportD = 0.0;
        for (String value : sportA) {
            double num = NumericUtils.parseDoubleSafe(value, 0);
            sportD += num;
        }
        sportS = String.valueOf(sportD);
        sportEt.setText(sportS);
    }


    private boolean kalorienverbrauchsrechner() {
        // Kalorienverbrauchsrechner
        gewichtS = gewichtEt.getText().toString().trim();
        alterS = alterEt.getText().toString().trim();
        groesseS = groesseEt.getText().toString().trim();
        kalorienzufuhrS = kalorienzufuhrEt.getText().toString().trim();
        sportS = sportEt.getText().toString().trim();
        gewichtD = NumericUtils.parseDoubleSafe(gewichtS, Double.NaN);
        alterD = NumericUtils.parseDoubleSafe(alterS, Double.NaN);
        groesseD = NumericUtils.parseDoubleSafe(groesseS, Double.NaN);
        kalorienzufuhrD = NumericUtils.parseDoubleSafe(kalorienzufuhrS, Double.NaN);
        sportD = NumericUtils.parseDoubleSafe(sportS, Double.NaN);
        String geschlecht = dd_geschlecht.getText().toString();
        if (!Double.isFinite(gewichtD) || !Double.isFinite(alterD) || !Double.isFinite(groesseD)
                || !Double.isFinite(kalorienzufuhrD) || !Double.isFinite(sportD)
                || (!geschlecht.equals("Männlich") && !geschlecht.equals("Weiblich"))) {
            ergebnisTv.setText("");
            return false;
        }

        double geschlechtsFaktor = geschlecht.equals("Männlich") ? 5 : -161;
        ergebnisD = (10 * gewichtD) + (6.25 * groesseD) - (5 * alterD) + geschlechtsFaktor
                + kalorienzufuhrD / 10 + sportD;
        ergebnisTv.setText(String.format(Locale.US, "%.1f", ergebnisD));
        return true;
    }


    private void TextWatcherErgebnis() {
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) { }
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                kalorienverbrauchsrechner();
            }
            @Override
            public void afterTextChanged(Editable editable) { }
        };
        dd_geschlecht.addTextChangedListener(textWatcher);
        gewichtEt.addTextChangedListener(textWatcher);
        alterEt.addTextChangedListener(textWatcher);
        groesseEt.addTextChangedListener(textWatcher);
        kalorienzufuhrEt.addTextChangedListener(textWatcher);
        sportEt.addTextChangedListener(textWatcher);
    }




    public void onClick(View v) {
        if (v.getId() == R.id.btn_mainPopupClose) {
            setOnDismissListener(null);
            cancel();
        }
        if (v.getId() == R.id.btn_mainPopupSpeichern) {
            if (kalorienverbrauchsrechner()) {
                DBHelper dbHelper = new DBHelper(getContext());
                geschlechtS = dd_geschlecht.getText().toString();
                gewichtS = String.valueOf(gewichtD);
                alterS = String.valueOf(alterD);
                groesseS = String.valueOf(groesseD);
                kalorienzufuhrS = String.valueOf(kalorienzufuhrD);
                sportS = String.valueOf(sportD);
                ergebnisS = ergebnisTv.getText().toString().trim();
                dbHelper.updateUserdata(idUd ,geschlechtS, gewichtS, alterS, groesseS, kalorienzufuhrS,
                        sportS, ergebnisS);
                String goal = dbHelper.getZielByID(idUd);
                try (Cursor meta = dbHelper.readDailyMeta(selectedDate)) {
                    if (meta.moveToFirst()) {
                        goal = meta.getString(1);
                    }
                }
                dbHelper.saveDailyMeta(selectedDate, ergebnisS, goal == null ? "0" : goal, gewichtS);
                dismiss();
            } else {
                Toast.makeText(getContext(), "Bitte gib nur gültige Zahlen ein.", Toast.LENGTH_SHORT).show();
            }
        }
    }

}
