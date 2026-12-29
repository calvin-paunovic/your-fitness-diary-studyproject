package com.studienarbeit.YourFitnessDiary.OFFBarcodescanner;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.activity.ComponentDialog;
import androidx.activity.OnBackPressedCallback;

import com.studienarbeit.YourFitnessDiary.Nahrungsliste.NahrungslisteActivity;
import com.studienarbeit.YourFitnessDiary.R;

public class InternetFailPopup extends ComponentDialog implements View.OnClickListener {
    private final String selectedDate;

    public InternetFailPopup(@NonNull Context context, String selectedDate) {
        super(context);
        this.selectedDate = selectedDate;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_internet_fail_popup);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                returnToNahrungsliste();
            }
        });

        Button btn_internetFailClose = findViewById(R.id.btn_internetFailClose);
        btn_internetFailClose.setOnClickListener(this);

        getWindow().setDimAmount(1f);
    }

    public void onClick(View v) {
        if (v.getId() == R.id.btn_internetFailClose) {
            returnToNahrungsliste();
        }
    }

    private void returnToNahrungsliste() {
        Intent intent = new Intent(getContext(), NahrungslisteActivity.class);
        intent.putExtra("selectedDate", selectedDate);
        getContext().startActivity(intent);
    }

}
