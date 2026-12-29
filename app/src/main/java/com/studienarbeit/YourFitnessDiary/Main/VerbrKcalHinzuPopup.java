package com.studienarbeit.YourFitnessDiary.Main;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.R;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public class VerbrKcalHinzuPopup extends BottomSheetDialog implements View.OnClickListener {
    private static final String EXTRA_SELECTED_DATE = "selectedDate";

    private final String selectedDate;
    private final Runnable onSaved;

    public VerbrKcalHinzuPopup(@NonNull Context context, String selectedDate) {
        this(context, selectedDate, null);
    }

    public VerbrKcalHinzuPopup(@NonNull Context context, String selectedDate, Runnable onSaved) {
        super(context);
        this.selectedDate = selectedDate;
        this.onSaved = onSaved;
    }

    private Button btn_verbrKcalClose, btn_verbrKcalSpeichern;
    private EditText pT_verbrKcalBeschr, pT_verbrKcalAnzahl;
    private String id = "0";
    private String beschreibung = "0";
    private String laenge = "0";
    private String anzahl = "0";
    private String startzeit = "0";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verbr_kcal_hinzu_popup);

        Window window = getWindow();
        if (window != null) {
            window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            View bottomSheet = window.getDecorView().findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.TRANSPARENT);
                ViewGroup.LayoutParams bottomSheetLayoutParams = bottomSheet.getLayoutParams();
                bottomSheetLayoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
                bottomSheetLayoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                bottomSheet.setLayoutParams(bottomSheetLayoutParams);
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        }

        View sheetContent = findViewById(R.id.verbrKcalSheetScroll);
        if (sheetContent != null) {
            int initialLeft = sheetContent.getPaddingLeft();
            int initialTop = sheetContent.getPaddingTop();
            int initialRight = sheetContent.getPaddingRight();
            int initialBottom = sheetContent.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(sheetContent, (view, windowInsets) -> {
                Insets systemInsets = windowInsets.getInsets(
                        WindowInsetsCompat.Type.navigationBars()
                                | WindowInsetsCompat.Type.displayCutout());
                view.setPadding(
                        initialLeft,
                        initialTop,
                        initialRight,
                        initialBottom + systemInsets.bottom);
                return windowInsets;
            });
            ViewCompat.requestApplyInsets(sheetContent);
        }

        setCancelable(true);
        setCanceledOnTouchOutside(true);

        pT_verbrKcalBeschr = findViewById(R.id.pT_verbrKcalBeschr);
        pT_verbrKcalAnzahl = findViewById(R.id.pT_verbrKcalAnzahl);
        btn_verbrKcalClose = findViewById(R.id.btn_verbrKcalClose);
        btn_verbrKcalSpeichern = findViewById(R.id.btn_verbrKcalAbschliessen);
        btn_verbrKcalClose.setOnClickListener(this);
        btn_verbrKcalSpeichern.setOnClickListener(this);
    }


    public void onClick(View v) {
        if (v.getId() == R.id.btn_verbrKcalClose) {
            cancel();
        }
        if (v.getId() == R.id.btn_verbrKcalAbschliessen) {
            safeData();
            dismiss();
            if (onSaved != null) {
                onSaved.run();
            } else {
                Intent intent = new Intent(getContext(), MainActivity.class);
                intent.putExtra(EXTRA_SELECTED_DATE, selectedDate);
                getContext().startActivity(intent);
            }
        }
    }

    private void safeData() {
        DBHelper dbHelper = new DBHelper(VerbrKcalHinzuPopup.this.getContext());
        beschreibung = pT_verbrKcalBeschr.getText().toString().trim();
        anzahl = pT_verbrKcalAnzahl.getText().toString().trim();
        dbHelper.addNahrungMainTaet(selectedDate, id, beschreibung, laenge, anzahl, startzeit);
    }

}
