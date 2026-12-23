package com.studienarbeit.YourFitnessDiary.OFFBarcodescanner;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.studienarbeit.YourFitnessDiary.Nahrungsliste.NahrungslisteActivity;
import com.studienarbeit.YourFitnessDiary.R;
import com.studienarbeit.YourFitnessDiary.WindowInsetsHelper;

public class ScannerActivity extends CaptureActivity implements View.OnClickListener {
    private static final String EXTRA_SELECTED_DATE = "selectedDate";
    private OnBackInvokedCallback onBackInvokedCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedCallback = this::returnToNahrungsliste;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, onBackInvokedCallback);
        }
        EditText eT_Strichcode = findViewById(R.id.eT_Strichcode);
        Button btn_strichcodeDone = findViewById(R.id.btn_strichcodeDone);
        Button btn_flash_off = findViewById(R.id.btn_flash_off);
        Button btn_flash_on = findViewById(R.id.btn_flash_on);
        btn_flash_off.setOnClickListener(this);
        btn_flash_on.setOnClickListener(this);
        btn_strichcodeDone.setOnClickListener(this);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            returnToNahrungsliste();
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && onBackInvokedCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(onBackInvokedCallback);
        }
        super.onDestroy();
    }


    // Scanner-Oberfläche initialisieren
    @Override
    protected DecoratedBarcodeView initializeContent() {
        setContentView(R.layout.scanner_overlay);
        WindowInsetsHelper.applyToActivity(this);
        return findViewById(R.id.zxing_barcode_scanner);
    }

    private void returnToNahrungsliste() {
        Intent intent = new Intent(this, NahrungslisteActivity.class);
        intent.putExtra(EXTRA_SELECTED_DATE, getIntent().getStringExtra(EXTRA_SELECTED_DATE));
        startActivity(intent);
        finish();
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btn_flash_on) {
            v.setVisibility(View.GONE);
            DecoratedBarcodeView barcodeView = findViewById(R.id.zxing_barcode_scanner);
            barcodeView.setTorchOff();
            findViewById(R.id.btn_flash_off).setVisibility(View.VISIBLE);
        }
        if (v.getId() == R.id.btn_flash_off) {
            v.setVisibility(View.GONE);
            DecoratedBarcodeView barcodeView = findViewById(R.id.zxing_barcode_scanner);
            barcodeView.setTorchOn();
            findViewById(R.id.btn_flash_on).setVisibility(View.VISIBLE);
        }
        if (v.getId() == R.id.btn_strichcodeDone) {
            EditText eT_Strichcode = findViewById(R.id.eT_Strichcode);
            if (eT_Strichcode.getText().toString().length() > 0) {
                String barcode = eT_Strichcode.getText().toString().trim();
                Log.w("creation", barcode + " ScannerActivity Intent");
                Intent intent = new Intent(ScannerActivity.this, OpenFoodFactsActivity.class);
                intent.putExtra("barcode", barcode);
                intent.putExtra(EXTRA_SELECTED_DATE, getIntent().getStringExtra(EXTRA_SELECTED_DATE));
                startActivity(intent);
                this.finish();
            } else {
                Toast.makeText(this, "Bitte einen Strichcode eingeben", Toast.LENGTH_SHORT).show();
            }

        }
    }

}







