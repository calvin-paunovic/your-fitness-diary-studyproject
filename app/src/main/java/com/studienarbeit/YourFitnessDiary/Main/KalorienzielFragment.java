package com.studienarbeit.YourFitnessDiary.Main;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;

import java.util.Locale;

public class KalorienzielFragment extends Fragment {
    private static final String GOAL_PREFERENCES = "MyPrefs.MainPopupZielSetzen";
    private static final String GOAL_PREFERENCE_KEY = "schlüsselZiel";

    private static final String[] GENDERS = {"Männlich", "Weiblich"};
    private static final double[] GOAL_PRESETS = {-500, -300, -200, 0, 200, 300};
    private static final int[] GOAL_PRESET_IDS = {
            R.id.btn_goal_minus_500,
            R.id.btn_goal_minus_300,
            R.id.btn_goal_minus_200,
            R.id.btn_goal_zero,
            R.id.btn_goal_plus_200,
            R.id.btn_goal_plus_300
    };

    private final MaterialButton[] goalPresetButtons = new MaterialButton[GOAL_PRESET_IDS.length];

    private DBHelper dbHelper;
    private String selectedDate;
    private String userId;
    private String dailyCalories = "0";
    private double activityCalories;

    private AutoCompleteTextView genderInput;
    private EditText weightInput;
    private EditText ageInput;
    private EditText heightInput;
    private EditText goalInput;
    private TextView dailyGoalPreview;
    private TextView consumptionPreview;
    private TextView goalDifferencePreview;
    private MaterialButton saveButton;

    private double currentConsumption = Double.NaN;
    private double currentGoal = Double.NaN;
    private View rootView;
    private boolean valuesLoaded;
    private String loadedDate;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_kalorienziel, container, false);
        selectedDate = ((MainActivity) requireActivity()).getSelectedDate();
        dbHelper = new DBHelper(requireContext());
        bindViews();
        configureGenderDropdown();
        configureQuickGoals();
        attachPreviewWatchers();
        saveButton.setOnClickListener(view -> saveValues());
        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((MainActivity) requireActivity()).refreshVisibleFragmentIfDirty();
    }

    private <T extends View> T findViewById(int id) {
        return rootView.findViewById(id);
    }

    boolean refreshForHost(boolean force) {
        if (!isAdded() || getView() == null || getView() != rootView || dbHelper == null
                || genderInput == null || weightInput == null || ageInput == null
                || heightInput == null || goalInput == null || dailyGoalPreview == null
                || consumptionPreview == null || goalDifferencePreview == null
                || saveButton == null || !(getActivity() instanceof MainActivity)) {
            return false;
        }
        for (MaterialButton button : goalPresetButtons) {
            if (button == null) {
                return false;
            }
        }
        String currentDate = ((MainActivity) getActivity()).getSelectedDate();
        if (currentDate == null) {
            return false;
        }
        if (force || !valuesLoaded || !currentDate.equals(loadedDate)) {
            selectedDate = currentDate;
            loadCurrentValues();
            valuesLoaded = true;
            loadedDate = currentDate;
            updatePreview();
            return true;
        }
        return false;
    }

    private void bindViews() {
        genderInput = findViewById(R.id.kalorienziel_gender);
        weightInput = findViewById(R.id.kalorienziel_weight);
        ageInput = findViewById(R.id.kalorienziel_age);
        heightInput = findViewById(R.id.kalorienziel_height);
        goalInput = findViewById(R.id.kalorienziel_goal);
        dailyGoalPreview = findViewById(R.id.tv_kalorienziel_preview);
        consumptionPreview = findViewById(R.id.tv_kalorienziel_verbrauch);
        goalDifferencePreview = findViewById(R.id.tv_kalorienziel_differenz);
        saveButton = findViewById(R.id.btn_kalorienziel_save);

        for (int i = 0; i < GOAL_PRESET_IDS.length; i++) {
            goalPresetButtons[i] = findViewById(GOAL_PRESET_IDS[i]);
        }
    }

    private void loadCurrentValues() {
        userId = dbHelper.getMaxIdUserdata();
        String gender = "Männlich";
        String weight = "80";
        String age = "25";
        String height = "180";

        try (Cursor cursor = dbHelper.readUserdataBody(userId)) {
            if (cursor != null && cursor.moveToFirst()) {
                gender = valueOrDefault(cursor.getString(1), gender);
                weight = valueOrDefault(cursor.getString(2), weight);
                age = valueOrDefault(cursor.getString(3), age);
                height = valueOrDefault(cursor.getString(4), height);
            }
        }

        genderInput.setText(isValidGender(gender) ? gender : GENDERS[0], false);
        weightInput.setText(weight);
        ageInput.setText(age);
        heightInput.setText(height);

        dailyCalories = valueOrDefault(dbHelper.getDailyKcal(userId), "0");
        activityCalories = sumActivityCalories(dbHelper.getAllVerbrKcalMainTaet(selectedDate));

        String goal = valueOrDefault(dbHelper.getZielByID(userId), "0");
        try (Cursor meta = dbHelper.readDailyMeta(selectedDate)) {
            if (meta.moveToFirst()) {
                goal = valueOrDefault(meta.getString(1), goal);
            }
        }
        goalInput.setText(goal);
    }

    private void configureGenderDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), R.layout.fd_dropdown_item, android.R.id.text1, GENDERS);
        genderInput.setDropDownBackgroundResource(R.drawable.fd_bg_surface_elevated);
        genderInput.setAdapter(adapter);
        genderInput.setOnItemClickListener((parent, view, position, id) -> updatePreview());
    }

    private void configureQuickGoals() {
        for (int i = 0; i < goalPresetButtons.length; i++) {
            final double preset = GOAL_PRESETS[i];
            goalPresetButtons[i].setOnClickListener(view -> goalInput.setText(formatInputGoal(preset)));
        }
    }

    private void attachPreviewWatchers() {
        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                updatePreview();
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        };
        weightInput.addTextChangedListener(watcher);
        ageInput.addTextChangedListener(watcher);
        heightInput.addTextChangedListener(watcher);
        goalInput.addTextChangedListener(watcher);
    }

    private void updatePreview() {
        currentConsumption = calculateConsumption();
        currentGoal = parseValue(goalInput.getText().toString());
        boolean valid = Double.isFinite(currentConsumption) && Double.isFinite(currentGoal);

        if (valid) {
            consumptionPreview.setText(formatKcal(currentConsumption) + " kcal");
            goalDifferencePreview.setText(formatSignedKcal(currentGoal) + " kcal");
            dailyGoalPreview.setText(formatKcal(currentConsumption + currentGoal) + " kcal");
        } else {
            consumptionPreview.setText("—");
            goalDifferencePreview.setText("—");
            dailyGoalPreview.setText("—");
        }
        saveButton.setEnabled(valid);
        updateSelectedPreset();
    }

    private double calculateConsumption() {
        double weight = parseValue(weightInput.getText().toString());
        double age = parseValue(ageInput.getText().toString());
        double height = parseValue(heightInput.getText().toString());
        double calories = parseValue(dailyCalories);
        String gender = genderInput.getText().toString();

        if (!Double.isFinite(weight) || !Double.isFinite(age) || !Double.isFinite(height)
                || !Double.isFinite(calories) || !Double.isFinite(activityCalories)
                || !isValidGender(gender)) {
            return Double.NaN;
        }

        double genderFactor = gender.equals(GENDERS[0]) ? 5 : -161;
        return (10 * weight) + (6.25 * height) - (5 * age) + genderFactor
                + calories / 10 + activityCalories;
    }

    private void updateSelectedPreset() {
        for (int i = 0; i < goalPresetButtons.length; i++) {
            boolean selected = Double.isFinite(currentGoal)
                    && Double.compare(currentGoal, GOAL_PRESETS[i]) == 0;
            int background = selected ? R.color.fd_primary_container : R.color.fd_surface_elevated;
            int stroke = selected ? R.color.fd_primary : R.color.fd_stroke_subtle;
            int text = selected ? R.color.fd_text_primary : R.color.fd_text_secondary;
            goalPresetButtons[i].setBackgroundTintList(
                    ColorStateList.valueOf(requireContext().getColor(background)));
            goalPresetButtons[i].setStrokeColor(
                    ColorStateList.valueOf(requireContext().getColor(stroke)));
            goalPresetButtons[i].setTextColor(requireContext().getColor(text));
        }
    }

    private void saveValues() {
        double consumption = calculateConsumption();
        double goal = parseValue(goalInput.getText().toString());
        double weight = parseValue(weightInput.getText().toString());
        double age = parseValue(ageInput.getText().toString());
        double height = parseValue(heightInput.getText().toString());
        double calories = parseValue(dailyCalories);

        if (!Double.isFinite(consumption) || !Double.isFinite(goal) || !Double.isFinite(weight)
                || !Double.isFinite(age) || !Double.isFinite(height) || !Double.isFinite(calories)
                || !isValidGender(genderInput.getText().toString())) {
            Toast.makeText(requireContext(), "Bitte gib gültige Werte ein.", Toast.LENGTH_SHORT).show();
            return;
        }

        String gender = genderInput.getText().toString();
        String weightValue = String.valueOf(weight);
        String ageValue = String.valueOf(age);
        String heightValue = String.valueOf(height);
        String caloriesValue = String.valueOf(calories);
        String activitiesValue = String.valueOf(activityCalories);
        String consumptionValue = String.format(Locale.US, "%.1f", consumption);
        String goalValue = goalInput.getText().toString().trim();

        dbHelper.updateUserdata(userId, gender, weightValue, ageValue, heightValue,
                caloriesValue, activitiesValue, consumptionValue);
        dbHelper.updateZielUserdata(userId, goalValue);
        dbHelper.saveDailyMeta(selectedDate, consumptionValue, goalValue, weightValue);

        SharedPreferences preferences = requireContext().getSharedPreferences(
                GOAL_PREFERENCES, android.content.Context.MODE_PRIVATE);
        preferences.edit().putString(GOAL_PREFERENCE_KEY, goalValue).apply();
        loadCurrentValues();
        valuesLoaded = true;
        loadedDate = selectedDate;
        updatePreview();
        Toast.makeText(requireContext(), R.string.kalorienziel_saved, Toast.LENGTH_SHORT).show();
        ((MainActivity) requireActivity()).markDiaryAndHistoryDirty();
    }

    private double sumActivityCalories(String[] values) {
        double total = 0;
        for (String value : values) {
            total += NumericUtils.parseDoubleSafe(value, 0);
        }
        return total;
    }

    private static boolean isValidGender(String gender) {
        return GENDERS[0].equals(gender) || GENDERS[1].equals(gender);
    }

    private static String valueOrDefault(String value, String fallback) {
        return value == null || value.isEmpty() || value.equals("null") ? fallback : value;
    }

    private static double parseValue(String value) {
        return NumericUtils.parseDoubleSafe(value.trim(), Double.NaN);
    }

    private static String formatInputGoal(double value) {
        if (value > 0) {
            return "+" + formatKcal(value);
        }
        return formatKcal(value);
    }

    private static String formatSignedKcal(double value) {
        String formatted = formatKcal(value);
        return value > 0 ? "+" + formatted : formatted;
    }

    private static String formatKcal(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.000001) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }
}
