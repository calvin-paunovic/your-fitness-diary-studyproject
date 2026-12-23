package com.studienarbeit.YourFitnessDiary.OFFBarcodescanner;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.URLSpan;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.Main.MainActivity;
import com.studienarbeit.YourFitnessDiary.Nahrungsliste.NahrungslisteActivity;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;
import com.studienarbeit.YourFitnessDiary.WindowInsetsHelper;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class OpenFoodFactsActivity extends AppCompatActivity implements View.OnClickListener {
    private static final String EXTRA_SELECTED_DATE = "selectedDate";
    private static final String EXTRA_FORCE_REFRESH = "forceRefreshOpenFoodFacts";
    private static final String OPEN_FOOD_FACTS_URL = "https://world.openfoodfacts.org/";
    private static final String ODBL_URL = "https://opendatacommons.org/licenses/odbl/";

    public final String TAG = "creation";
    public final String TEST = "test";

    private TextView tV_offTopic, pT_offKcal, pT_offCarbs, pT_offFette, pT_offEiweiss, pT_offMarke;
    private TextView tV_offDataSource, tV_offNeuLaden;
    private EditText pT_offAnzahlPrt;
    private Button btn_offAufzeichnen;

    private String barcode, brands, productName, serving = "null", quantity = "null",
            barcodeAbfrage, servingSize = "null", quantitySize = "null", portionsmenge;
    private String selectedDate;
    private String[] nutri100g, nutriServing;
    private double[] nutri100gD, nutriServingD;

    private String[] dd_items100g = {"100 g"};
    private String[] dd_items100gUndServing = {"100 g", "serving"};
    private AutoCompleteTextView dd_Einheiten;
    private ArrayAdapter<String> adapterItems;

    private LinearLayout layout_ladescreen, layout_off;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_open_food_facts);
        WindowInsetsHelper.applyToActivity(this);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent(OpenFoodFactsActivity.this, NahrungslisteActivity.class);
                intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
                startActivity(intent);
                finish();
            }
        });
        selectedDate = getIntent().getStringExtra(EXTRA_SELECTED_DATE);
        if (selectedDate == null || selectedDate.isEmpty()) {
            selectedDate = DBHelper.getTodayDate();
        }
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }

        tV_offTopic = findViewById(R.id.tV_offTopic);
        pT_offAnzahlPrt = findViewById(R.id.pT_offAnzahlPrt);
        pT_offKcal = findViewById(R.id.pT_offKcal);
        pT_offCarbs = findViewById(R.id.pT_offCarbs);
        pT_offFette = findViewById(R.id.pT_offFette);
        pT_offEiweiss = findViewById(R.id.pT_offEiweiss);
        pT_offMarke = findViewById(R.id.pT_offMarke);
        btn_offAufzeichnen = findViewById(R.id.btn_offAufzeichnen);
        tV_offDataSource = findViewById(R.id.tV_offDataSource);
        tV_offNeuLaden = findViewById(R.id.tV_offNeuLaden);
        dd_Einheiten = findViewById(R.id.dd_Einheiten);
        btn_offAufzeichnen.setOnClickListener(this);
        tV_offDataSource.setOnClickListener(v -> showOpenFoodFactsAttribution());
        tV_offNeuLaden.setOnClickListener(v -> reloadFromOpenFoodFacts());
        Log.w("creation", "21");

        // Ladescreen anzeigen
        layout_ladescreen = findViewById(R.id.layout_ladescreen);
        layout_off = findViewById(R.id.layout_off);

        openFoodFactsJSONRequest(new OpenFoodFactsCallback() {
            @Override
            public void onSuccess() {
                layout_ladescreen.setVisibility(View.GONE);
                layout_off.setVisibility(View.VISIBLE);

                // nutri100g = (carbs, kcal, fett, eiweiss)
                TextWatcher100g();

                // Wenn ein Item bei der AutoCompleteTextView geklickt wird
                dd_Einheiten.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(AdapterView<?> adapterView, View view, int position, long id) {
                        String item = adapterView.getItemAtPosition(position).toString();
                        double anzahlPrt = NumericUtils.parseDoubleSafe(
                                pT_offAnzahlPrt.getText().toString(), Double.NaN);
                        if (!Double.isFinite(anzahlPrt)) {
                            return;
                        }
                        if (item.equals("100 g")) {
                            pT_offKcal.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[1]));
                            pT_offCarbs.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[0]));
                            pT_offFette.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[2]));
                            pT_offEiweiss.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[3]));
                            TextWatcher100g();
                        }
                        if (item.equals(serving)) {
                            pT_offKcal.setText(String.format(Locale.US, "%.2f", nutriServingD[1] * anzahlPrt));
                            pT_offCarbs.setText(String.format(Locale.US, "%.2f", nutriServingD[0] * anzahlPrt));
                            pT_offFette.setText(String.format(Locale.US, "%.2f", nutriServingD[2] * anzahlPrt));
                            pT_offEiweiss.setText(String.format(Locale.US, "%.2f", nutriServingD[3] * anzahlPrt));
                            TextWatcherServing();
                        }
                    }
                });
            }

            @Override
            public void onError(VolleyError error) {
            }
        }, getIntent().getBooleanExtra(EXTRA_FORCE_REFRESH, false));

    }

    private void reloadFromOpenFoodFacts() {
        Intent intent = new Intent(this, OpenFoodFactsActivity.class);
        intent.putExtra("barcode", barcode);
        intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
        intent.putExtra(EXTRA_FORCE_REFRESH, true);
        startActivity(intent);
        finish();
    }

    private void showOpenFoodFactsAttribution() {
        String messageText = getString(R.string.off_source_message);
        SpannableString message = new SpannableString(messageText);
        addLink(message, OPEN_FOOD_FACTS_URL);
        addLink(message, ODBL_URL);

        TextView messageView = new TextView(this);
        messageView.setText(message);
        messageView.setMovementMethod(LinkMovementMethod.getInstance());
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        messageView.setPadding(padding, padding, padding, padding);

        new AlertDialog.Builder(this)
                .setTitle(R.string.off_data_source)
                .setView(messageView)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void addLink(SpannableString text, String url) {
        int start = text.toString().indexOf(url);
        if (start >= 0) {
            text.setSpan(new URLSpan(url), start, start + url.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private void TextWatcher100g() {
        pT_offAnzahlPrt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                String selectedItem = dd_Einheiten.getText().toString();
                if (selectedItem.equals("100 g")) {
                    double anzahlPrt = NumericUtils.parseDoubleSafe(
                            pT_offAnzahlPrt.getText().toString().trim(), Double.NaN);
                    if (Double.isFinite(anzahlPrt)) {
                        pT_offKcal.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[1]));
                        pT_offCarbs.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[0]));
                        pT_offFette.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[2]));
                        pT_offEiweiss.setText(String.format(Locale.US, "%.2f", anzahlPrt * nutri100gD[3]));
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });
    }


    public interface OpenFoodFactsCallback {
        void onSuccess();
        void onError(VolleyError error);
    }


    private void TextWatcherServing() {
        pT_offAnzahlPrt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                String selectedItem = dd_Einheiten.getText().toString();
                if (selectedItem.equals(serving)) {
                    double anzahlPrt = NumericUtils.parseDoubleSafe(
                            pT_offAnzahlPrt.getText().toString().trim(), Double.NaN);
                    if (Double.isFinite(anzahlPrt)) {
                        pT_offKcal.setText(String.format(Locale.US, "%.2f", nutriServingD[1] * anzahlPrt));
                        pT_offCarbs.setText(String.format(Locale.US, "%.2f", nutriServingD[0] * anzahlPrt));
                        pT_offFette.setText(String.format(Locale.US, "%.2f", nutriServingD[2] * anzahlPrt));
                        pT_offEiweiss.setText(String.format(Locale.US, "%.2f", nutriServingD[3] * anzahlPrt));
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });
    }


    private void openFoodFactsJSONRequest(OpenFoodFactsCallback callback, boolean forceRefresh) {
        //barcode = "8712429350100";

        /*https://jsonformatter.org/json-viewer
        https://world.openfoodfacts.org/api/v2/product/*/

        /* API-Anfrage, um Daten vom Server abzurufen (GET), senden (POST), aktualisieren (PUT), löschen (DELETE)
        json = JavaScript Object Notation, strukturiertes Format, um Daten zwischen Server und Client auszutauschen */
                /* StringRequest ist eine Klasse in der Bib 'Volley', sendet HTTP-Anfrage und gibt String als Antwort zurück
        new Response.Listener<String>() = Erste anonyme innere Klasse, um die Antwort vom Server auf die
                                          HTTP-Anfrage zu verarbeiten, empfangene Antwort kann hier verarbeitet werden */
        Intent intent = getIntent();
        barcode = intent.getStringExtra("barcode");
        DBHelper dbHelper = new DBHelper(this);
        boolean hasCachedProduct = barcode != null && !barcode.isEmpty()
                && loadCachedProduct(dbHelper, !forceRefresh);
        if (hasCachedProduct) {
            tV_offNeuLaden.setVisibility(View.VISIBLE);
            if (!forceRefresh) {
                callback.onSuccess();
                return;
            }
        } else {
            tV_offNeuLaden.setVisibility(View.GONE);
        }

        String url = "https://world.openfoodfacts.org/api/v2/product/" + barcode + ".json";
        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.GET, url, null, new Response.Listener<JSONObject>() {
            @Override
            public void onResponse(JSONObject response) {
                try {
                    barcodeAbfrage = response.getString("code");
                    JSONObject productObject = response.getJSONObject("product");
                    if (productObject.has("brands")) {
                        brands = productObject.getString("brands");
                    } else {
                        brands = "Keine Marke gefunden";
                    }

                    try {
                        productName = productObject.getString("product_name_de");
                    } catch (JSONException exceptionProductName0) {
                        try {
                            productName = productObject.getString("product_name");
                        } catch (JSONException exceptionProductName1) {
                            try {
                                productName = productObject.getString("product_name_en");
                            } catch (JSONException exceptionProductName2) {
                                try {
                                    productName = productObject.getString("product_name_fr");
                                } catch (JSONException exceptionProductName3) {
                                    try {
                                        productName = productObject.getString("product_name_it");
                                    } catch (JSONException exceptionProductName5) {
                                        productName = "Keine Produktbeschreibung gefunden";
                                    }
                                }
                            }
                        }
                    }
                    try {
                        serving = productObject.getString("serving_size");
                    } catch (JSONException exceptionServing) {
                        serving = "null";
                    }

                    JSONObject nutriments = productObject.optJSONObject("nutriments");
                    nutri100g = new String[]{
                            getNutrientValue(nutriments, "carbohydrates_100g"),
                            getNutrientValue(nutriments, "energy-kcal_100g"),
                            getNutrientValue(nutriments, "fat_100g"),
                            getNutrientValue(nutriments, "proteins_100g")
                    };
                    nutriServing = new String[]{
                            getNutrientValue(nutriments, "carbohydrates_serving"),
                            getNutrientValue(nutriments, "energy-kcal_serving"),
                            getNutrientValue(nutriments, "fat_serving"),
                            getNutrientValue(nutriments, "proteins_serving")
                    };

                    boolean hasServing = nutriments != null && nutriments.has("energy-kcal_serving")
                            && !nutriments.isNull("energy-kcal_serving");
                    if (!hasServing) {
                        serving = "null";
                    }

                    setUnitAdapter(hasServing);
                    setData(brands, productName, serving, nutri100g, nutriServing);

                } catch (JSONException error) {  // Wenn kein Strichcode zur Anfrage gefunden wurde
                    Log.e(TAG, "JSONException : " + error);
                    error.printStackTrace();
                    UngueltigerStrichcodePopup ungueltigerStrichcodePopup =
                            new UngueltigerStrichcodePopup(OpenFoodFactsActivity.this, selectedDate);
                    ungueltigerStrichcodePopup.show();
                }
                callback.onSuccess();
            }  // onResponse
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {  // Bei Problemen mit dem Internet oder Server
                Log.e(TAG, "VolleyError : " + error);
                error.printStackTrace();
                InternetFailPopup internetFailPopup = new InternetFailPopup(OpenFoodFactsActivity.this, selectedDate);
                internetFailPopup.show();
            }
        }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = super.getHeaders();
                if (headers == null || headers.equals(Collections.emptyMap())) {
                    headers = new HashMap<>();
                }
                // Schlüssel = "User-Agent", Wert = "YourFitnessDiary (Study work) - Android - Version 1.0"
                headers.put("User-Agent", "YourFitnessDiary (Study work) - Android - Version 1.0");
                return headers;
            }
        };
        RequestQueue queue = Volley.newRequestQueue(this);
        queue.add(jsonObjectRequest);
        // 'Volley' = Bib von Google, vereinfacht das Senden von HTTP-Anfragen
        // HTTP-Anfrage wird der RequestQueue (Anfrage-Warteschlange) mit 'add' hinzugefügt

        // 1) stringRequest wird erstellt und an RequestQueue (Warteschlange) angehängt
        // 2) queue.add(stringRequest); sendet HTTP-Anfrage an Server (RequestQueue prüft Warteschlange regelmäßig)
        // 3) Callback-Methode 'onResponse' oder 'onErrorResponse' wird aufgerufen

    }

    private boolean loadCachedProduct(DBHelper dbHelper, boolean useCachedData) {
        try (Cursor cachedProduct = dbHelper.readNahrungslisteByBarcode(barcode)) {
            if (cachedProduct.moveToFirst()) {
                if (useCachedData) {
                    populateCachedProduct(cachedProduct);
                }
                return true;
            }
        }
        try (Cursor cachedProduct = dbHelper.readTageslisteOffByBarcode(barcode)) {
            if (cachedProduct.moveToFirst()) {
                if (useCachedData) {
                    populateCachedProduct(cachedProduct);
                }
                return true;
            }
        }
        return false;
    }

    private void populateCachedProduct(Cursor cachedProduct) {
        brands = cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_Markenname));
        productName = cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_Beschreibung));
        barcodeAbfrage = cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_Barcode));
        serving = cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_ServingSize));
        quantitySize = cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_QuantitySize));
        nutri100g = new String[]{
                cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_carbs100g)),
                cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_kcal100g)),
                cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_fette100g)),
                cachedProduct.getString(cachedProduct.getColumnIndexOrThrow(DBHelper.COLUMN_eiweiss100g))
        };

        double servingAmount = serving == null || "null".equalsIgnoreCase(serving)
                ? Double.NaN
                : NumericUtils.parseDoubleSafe(
                        serving.replaceAll("[^\\d.,-]", "").replace(',', '.'), Double.NaN);
        boolean hasServing = Double.isFinite(servingAmount) && servingAmount > 0;
        if (hasServing) {
            nutriServing = new String[nutri100g.length];
            for (int i = 0; i < nutri100g.length; i++) {
                double per100g = NumericUtils.parseDoubleSafe(nutri100g[i], 0);
                nutriServing[i] = String.valueOf(per100g * servingAmount / 100);
            }
        } else {
            serving = "null";
            nutriServing = new String[]{"0", "0", "0", "0"};
        }

        setUnitAdapter(hasServing);
        setData(brands, productName, serving, nutri100g, nutriServing);
    }

    private void setUnitAdapter(boolean hasServing) {
        if (hasServing) {
            dd_items100gUndServing[1] = serving;
            adapterItems = new ArrayAdapter<>(this,
                    androidx.appcompat.R.layout.support_simple_spinner_dropdown_item,
                    dd_items100gUndServing);
        } else {
            adapterItems = new ArrayAdapter<>(this,
                    androidx.appcompat.R.layout.support_simple_spinner_dropdown_item,
                    dd_items100g);
        }
        dd_Einheiten.setAdapter(adapterItems);
    }


    private String getNutrientValue(JSONObject nutriments, String key) {
        String value = nutriments == null ? null : nutriments.optString(key, null);
        return String.valueOf(NumericUtils.parseDoubleSafe(value, 0));
    }

    private void setData(String brands, String product_name, String serving,
                         String[] nutri100g, String[] nutriServing) {
        // nutri100g = (carbs, kcal, fett, eiweiss)
        pT_offMarke.setText(brands);
        tV_offTopic.setText(product_name);
        pT_offKcal.setText(nutri100g[1]);
        pT_offCarbs.setText(nutri100g[0]);
        pT_offFette.setText(nutri100g[2]);
        pT_offEiweiss.setText(nutri100g[3]);

        // nutri100g und nutriServing von String[] zu double[]
        nutri100gD = new double[nutri100g.length];
        for (int i = 0; i < nutri100g.length; i++) {
            nutri100gD[i] = NumericUtils.parseDoubleSafe(nutri100g[i], 0);
        }
        nutriServingD = new double[nutriServing.length];
        for (int i = 0; i < nutriServing.length; i++) {
            nutriServingD[i] = NumericUtils.parseDoubleSafe(nutriServing[i], 0);
        }

    }


    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btn_offAufzeichnen) {
            DBHelper dbHelper = new DBHelper(OpenFoodFactsActivity.this);
            double amount = NumericUtils.parseDoubleSafe(
                    pT_offAnzahlPrt.getText().toString().trim(), Double.NaN);
            String portionsgroesse = dd_Einheiten.getText().toString().trim();
            String portionsgroesseNumber = portionsgroesse.replaceAll("[^\\d.,-]+", "").replace(',', '.');
            double unitSize = NumericUtils.parseDoubleSafe(portionsgroesseNumber, Double.NaN);
            if (Double.isFinite(amount) && Double.isFinite(unitSize)) {

                // Teilt ausgewählte Einheit in Zahl und Buchstaben auf
                String portionsgroesseLetters = portionsgroesse.replaceAll("[\\d.,-]", "").replaceAll("\\s+", ""); // Entfernt alle Zahlen und Leerzeichen


                // Rechnet Portionsmenge (anzahl Portionen * ausgewählte Portionseinheit)
                Double portionsmengeD = unitSize * amount;
                String portionsmengeString = String.valueOf(portionsmengeD);

                // Schneidet ggf. ".0" ab und fügt in beiden Fällen Portionsmenge mit Einheit zusammen
                if (portionsmengeString.matches("\\d+\\.0")) {
                    int portionsmengeInteger = portionsmengeD.intValue();
                    portionsmenge = portionsmengeInteger + " " + portionsgroesseLetters;
                } else {
                    portionsmenge = portionsmengeD + " " + portionsgroesseLetters;
                }


                servingSize = serving;


                if (dbHelper.checkIfBarcodeExists(barcodeAbfrage) == 1) {  // Artikel bereits in der Nahrungsliste
                    Toast.makeText(this, "Der Artikel befindet sich bereits in deiner " + "Nahrungsliste, wurde aber zur Tagesliste hinzugefügt", Toast.LENGTH_SHORT).show();
                    // Sucht mit übergebenem Barcode die ID dazu raus
                    String ID = String.valueOf(dbHelper.getIDFromBarcode(barcodeAbfrage));
                    dbHelper.addNahrungMainOff(selectedDate, ID, pT_offMarke.getText().toString().trim(), tV_offTopic.getText().toString().trim(), portionsgroesseNumber, String.valueOf(amount), pT_offKcal.getText().toString().trim(), pT_offCarbs.getText().toString().trim(), pT_offFette.getText().toString().trim(), pT_offEiweiss.getText().toString().trim(), portionsgroesseLetters, portionsmenge, pT_offKcal.getText().toString().trim(), pT_offCarbs.getText().toString().trim(), pT_offFette.getText().toString().trim(), pT_offEiweiss.getText().toString().trim(), barcodeAbfrage, servingSize, quantitySize, nutri100g[1], nutri100g[0], nutri100g[2], nutri100g[3], dd_Einheiten.getText().toString().trim());

                    Intent intent = new Intent(this, MainActivity.class);
                    intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
                    startActivity(intent);
                    this.finish();

                } else {  // Artikel noch nicht in der Nahrungsliste
                    Log.e(TAG, dd_Einheiten.getText().toString().trim());
                    dbHelper.addNahrungOff(pT_offMarke.getText().toString(), tV_offTopic.getText().toString().trim(), portionsgroesseNumber, String.valueOf(amount), pT_offKcal.getText().toString(), pT_offCarbs.getText().toString(), pT_offFette.getText().toString(), pT_offEiweiss.getText().toString(), portionsgroesseLetters, portionsmenge, barcodeAbfrage, servingSize, quantitySize, nutri100g[1], nutri100g[0], nutri100g[2], nutri100g[3], dd_Einheiten.getText().toString().trim());

                    String ID = dbHelper.getMaxIdNahrungsliste();
                    dbHelper.addNahrungMainOff(selectedDate, ID, pT_offMarke.getText().toString().trim(), tV_offTopic.getText().toString().trim(), portionsgroesseNumber, String.valueOf(amount), pT_offKcal.getText().toString().trim(), pT_offCarbs.getText().toString().trim(), pT_offFette.getText().toString().trim(), pT_offEiweiss.getText().toString().trim(), portionsgroesseLetters, portionsmenge, pT_offKcal.getText().toString().trim(), pT_offCarbs.getText().toString().trim(), pT_offFette.getText().toString().trim(), pT_offEiweiss.getText().toString().trim(), barcodeAbfrage, servingSize, quantitySize, nutri100g[1], nutri100g[0], nutri100g[2], nutri100g[3], dd_Einheiten.getText().toString().trim());

                    Toast.makeText(this, "Der Artikel wurde der Nahrungsliste " + "und der Tagesliste hinzugefügt", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
                    startActivity(intent);
                    this.finish();
                }
            } else {
                Toast.makeText(this, "Bitte gib eine gültige Zahl an.", Toast.LENGTH_SHORT).show();
            }
        }
    }


}