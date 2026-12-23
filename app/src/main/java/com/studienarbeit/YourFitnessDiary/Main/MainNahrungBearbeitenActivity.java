package com.studienarbeit.YourFitnessDiary.Main;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;

import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;
import com.studienarbeit.YourFitnessDiary.WindowInsetsHelper;

import java.util.Locale;

public class MainNahrungBearbeitenActivity extends AppCompatActivity implements View.OnClickListener {

    TextView pTbrbMain_Beschreibung, pTbrbMain_Marke, pTbrbMain_Kcal, pTbrbMain_carbs,
            pTbrbMain_fette, pTbrbMain_eiweiss, pTbrbMain_Einheiten, pTBrbMain_Portionsgroesse;
    EditText pTbrbMain_Portionen;

    Button btnBrbMain_aktualisieren;
    String id, marke, beschreibung, portionsgroesse, portionen, kcal, carbs, fette,
            eiweiss, einheit, portionsmenge, mainID, newKcal, newCarbs, newFette, newEiweiss;
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_bearbeiten);
        WindowInsetsHelper.applyToActivity(this);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent(MainNahrungBearbeitenActivity.this, MainActivity.class);
                intent.putExtra("selectedDate", selectedDate);
                startActivity(intent);
                finish();
            }
        });
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }

        pTbrbMain_Marke = findViewById(R.id.pTbrbMain_Marke);
        pTbrbMain_Beschreibung = findViewById(R.id.pTbrbMain_Beschreibung);
        //pTbrbMain_Einheiten = findViewById(R.id.pTbrbMain_Einheiten);
        pTBrbMain_Portionsgroesse = findViewById(R.id.pTBrbMain_Portionsgroesse);
        pTbrbMain_Portionen = findViewById(R.id.pTbrbMain_Portionen);
        pTbrbMain_Kcal = findViewById(R.id.pTbrbMain_Kcal);
        pTbrbMain_carbs = findViewById(R.id.pTbrbMain_carbs);
        pTbrbMain_fette = findViewById(R.id.pTbrbMain_fette);
        pTbrbMain_eiweiss = findViewById(R.id.pTbrbMain_eiweiss);
        btnBrbMain_aktualisieren = findViewById(R.id.btnBrbMain_aktualisieren);
        btnBrbMain_aktualisieren.setOnClickListener(this);

        TextWatcher();
        getAndSetIntentData();
    }

    private void TextWatcher() {
        pTbrbMain_Portionen.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) { }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                double portionen = NumericUtils.parseDoubleSafe(charSequence.toString(), Double.NaN);
                double basisKcal = NumericUtils.parseDoubleSafe(kcal, Double.NaN);
                double basisCarbs = NumericUtils.parseDoubleSafe(carbs, Double.NaN);
                double basisFette = NumericUtils.parseDoubleSafe(fette, Double.NaN);
                double basisEiweiss = NumericUtils.parseDoubleSafe(eiweiss, Double.NaN);
                if (Double.isFinite(portionen) && Double.isFinite(basisKcal)
                        && Double.isFinite(basisCarbs) && Double.isFinite(basisFette)
                        && Double.isFinite(basisEiweiss)) {
                    double newKcal = basisKcal * portionen;
                    pTbrbMain_Kcal.setText(String.format(Locale.US, "%.2f", newKcal));
                    double newCarbs = basisCarbs * portionen;
                    pTbrbMain_carbs.setText(String.format(Locale.US, "%.2f", newCarbs));
                    double newFette = basisFette * portionen;
                    pTbrbMain_fette.setText(String.format(Locale.US, "%.2f", newFette));
                    double newEiweiss = basisEiweiss * portionen;
                    pTbrbMain_eiweiss.setText(String.format(Locale.US, "%.2f", newEiweiss));
                }
            }
            @Override
            public void afterTextChanged(Editable editable) { }
        });
    }


    @SuppressLint("SetTextI18n")
    private void getAndSetIntentData() {
        selectedDate = getIntent().getStringExtra("selectedDate");
        if (selectedDate == null) {
            selectedDate = DBHelper.getTodayDate();
        }
        if (getIntent().hasExtra("mainID")) {
            id = getIntent().getStringExtra("id");
            marke = getIntent().getStringExtra("marke");
            beschreibung = getIntent().getStringExtra("beschreibung");
            portionsgroesse = getIntent().getStringExtra("portionsgroesse");
            portionen = getIntent().getStringExtra("portionen");
            kcal = getIntent().getStringExtra("kcal");
            carbs = getIntent().getStringExtra("carbs");
            fette = getIntent().getStringExtra("fette");
            eiweiss = getIntent().getStringExtra("eiweiss");
            einheit = getIntent().getStringExtra("einheit");
            portionsmenge = getIntent().getStringExtra("portionsmenge");
            mainID = getIntent().getStringExtra("mainID");
            newKcal = getIntent().getStringExtra("newKcal");
            newFette = getIntent().getStringExtra("newFette");
            newCarbs = getIntent().getStringExtra("newCarbs");
            newEiweiss = getIntent().getStringExtra("newEiweiss");


            pTbrbMain_Beschreibung.setText("\"" + beschreibung + "\"" + " bearbeiten");
            String prtgrEinh = portionsgroesse + " " + einheit;
            pTbrbMain_Marke.setText(marke);
            pTBrbMain_Portionsgroesse.setText(prtgrEinh);
            pTbrbMain_Portionen.setText(portionen);
            pTbrbMain_Kcal.setText(newKcal);
            pTbrbMain_fette.setText(newFette);
            pTbrbMain_carbs.setText(newCarbs);
            pTbrbMain_eiweiss.setText(newEiweiss);

        } else {
            Toast.makeText(this, "Keine Daten in Main", Toast.LENGTH_SHORT).show();
        }
    }


    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btnBrbMain_aktualisieren) {
            safeData();
        }
    }

    private void safeData() {
        DBHelper dbHelper = new DBHelper(MainNahrungBearbeitenActivity.this);
        double portionenWert = NumericUtils.parseDoubleSafe(
                pTbrbMain_Portionen.getText().toString(), Double.NaN);
        double portionsgroesseWert = NumericUtils.parseDoubleSafe(portionsgroesse, Double.NaN);
        if (Double.isFinite(portionenWert) && Double.isFinite(portionsgroesseWert)) {
            // Rechnet Portionsmenge (anzahl Portionen * ausgewählte Portionseinheit)
            double portionsmengeD = portionenWert * portionsgroesseWert;

            // Schneidet ggf. ".0" ab und fügt in beiden Fällen Portionsmenge mit Einheit zusammen
            if (String.valueOf(portionsmengeD).matches("\\d+\\.0")) {
                int portionsmengeInteger = (int) portionsmengeD;
                portionsmenge = portionsmengeInteger + " " + einheit;
            } else {
                portionsmenge = portionsmengeD + " " + einheit;
            }

            portionen = String.valueOf(portionenWert);
            newKcal = pTbrbMain_Kcal.getText().toString().trim();
            newCarbs = pTbrbMain_carbs.getText().toString().trim();
            newFette = pTbrbMain_fette.getText().toString().trim();
            newEiweiss = pTbrbMain_eiweiss.getText().toString().trim();
            dbHelper.updateDataMain(selectedDate, mainID, portionen, portionsmenge,
                    newKcal, newCarbs, newFette, newEiweiss);

            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("selectedDate", selectedDate);
            startActivity(intent);
            this.finish();
        } else {
            Toast.makeText(this, "Bitte gib eine gültige Zahl an.", Toast.LENGTH_SHORT).show();
        }
    }



}