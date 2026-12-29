package com.studienarbeit.YourFitnessDiary.Main;

import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.NumericUtils;
import com.studienarbeit.YourFitnessDiary.R;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class VerlaufFragment extends Fragment {
    private View rootView;
    private DBHelper dbHelper;
    private String selectedDate;
    private TextView monthTitle;
    private LinearLayout weekdays;
    private LinearLayout calendarGrid;
    private TextView weekStats;
    private TextView monthStatsLabel;
    private TextView monthStats;
    private TextView previewDate;
    private TextView previewCalories;
    private TextView previewNutrients;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_verlauf, container, false);
        dbHelper = new DBHelper(requireContext());
        selectedDate = ((MainActivity) requireActivity()).getSelectedDate();

        monthTitle = findViewById(R.id.history_month_title);
        weekdays = findViewById(R.id.history_weekdays);
        calendarGrid = findViewById(R.id.history_calendar_grid);
        weekStats = findViewById(R.id.history_week_stats);
        monthStatsLabel = findViewById(R.id.history_month_stats_label);
        monthStats = findViewById(R.id.history_month_stats);
        previewDate = findViewById(R.id.history_preview_date);
        previewCalories = findViewById(R.id.history_preview_calories);
        previewNutrients = findViewById(R.id.history_preview_nutrients);

        findViewById(R.id.history_previous_month).setOnClickListener(view -> changeMonth(-1));
        findViewById(R.id.history_next_month).setOnClickListener(view -> changeMonth(1));
        MaterialButton openDay = findViewById(R.id.history_open_day);
        openDay.setOnClickListener(view -> openSelectedDay());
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

    boolean refreshForHost() {
        if (!isAdded() || getView() == null || getView() != rootView || dbHelper == null
                || monthTitle == null || weekdays == null || calendarGrid == null
                || weekStats == null || monthStatsLabel == null || monthStats == null
                || previewDate == null || previewCalories == null || previewNutrients == null
                || !(getActivity() instanceof MainActivity)) {
            return false;
        }
        selectedDate = ((MainActivity) getActivity()).getSelectedDate();
        if (!isValidDate(selectedDate)) {
            return false;
        }
        render();
        return true;
    }

    private void render() {
        Calendar selected = calendarForDate(selectedDate);
        monthTitle.setText(new SimpleDateFormat("MMMM yyyy", Locale.GERMANY)
                .format(selected.getTime()));
        renderCalendar(selected);
        renderBalances(selected);
        renderPreview();
    }

    private void renderCalendar(Calendar selected) {
        String[] dayNames = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
        weekdays.removeAllViews();
        for (String dayName : dayNames) {
            TextView label = new TextView(requireContext());
            label.setGravity(Gravity.CENTER);
            label.setText(dayName);
            label.setTextColor(requireContext().getColor(R.color.fd_text_secondary));
            label.setTextSize(requireContext().getResources().getDimension(R.dimen.fd_text_caption)
                    / requireContext().getResources().getDisplayMetrics().scaledDensity);
            weekdays.addView(label, new LinearLayout.LayoutParams(0,
                    dp(32), 1));
        }

        Calendar first = (Calendar) selected.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int leadingDays = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        String monthStart = formatDate(first);
        Calendar last = (Calendar) first.clone();
        last.set(Calendar.DAY_OF_MONTH, daysInMonth);
        Map<String, double[]> summaries = new HashMap<>();
        try (Cursor cursor = dbHelper.getCalendarDaySummaries(monthStart, formatDate(last))) {
            while (cursor.moveToNext()) {
                summaries.put(cursor.getString(0), new double[]{
                        cursor.getDouble(1), cursor.getDouble(2), cursor.getDouble(3)
                });
            }
        }

        calendarGrid.removeAllViews();
        for (int week = 0; week < 6; week++) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            calendarGrid.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            for (int weekday = 0; weekday < 7; weekday++) {
                int dayNumber = week * 7 + weekday - leadingDays + 1;
                if (dayNumber < 1 || dayNumber > daysInMonth) {
                    addCalendarCell(row, null, null, false);
                    continue;
                }
                Calendar date = (Calendar) first.clone();
                date.set(Calendar.DAY_OF_MONTH, dayNumber);
                String dateValue = formatDate(date);
                addCalendarCell(row, dateValue, summaries.get(dateValue),
                        dateValue.equals(selectedDate));
            }
        }
    }

    private void addCalendarCell(LinearLayout row, String date, double[] summary, boolean selected) {
        LinearLayout cell = new LinearLayout(requireContext());
        cell.setGravity(Gravity.CENTER);
        cell.setOrientation(LinearLayout.VERTICAL);
        if (date != null) {
            GradientDrawable selection = new GradientDrawable();
            selection.setShape(GradientDrawable.OVAL);
            selection.setColor(selected
                    ? requireContext().getColor(R.color.fd_primary_container) : Color.TRANSPARENT);
            if (selected) {
                selection.setStroke(dp(1), requireContext().getColor(R.color.fd_primary));
            }
            cell.setBackground(selection);

            TextView number = new TextView(requireContext());
            Calendar calendar = calendarForDate(date);
            number.setText(String.valueOf(calendar.get(Calendar.DAY_OF_MONTH)));
            number.setTextColor(requireContext().getColor(
                    selected ? R.color.fd_primary : R.color.fd_text_primary));
            number.setTextSize(requireContext().getResources().getDimension(R.dimen.fd_text_caption)
                    / requireContext().getResources().getDisplayMetrics().scaledDensity);
            number.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            cell.addView(number, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            View dot = new View(requireContext());
            dot.setBackgroundResource(R.drawable.fd_calendar_dot);
            if (summary == null) {
                dot.setVisibility(View.INVISIBLE);
            } else {
                int color = summary[0] - summary[1] > summary[2]
                        ? R.color.fd_accent_fat : R.color.fd_primary;
                dot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        requireContext().getColor(color)));
            }
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(5), dp(5));
            dotParams.topMargin = dp(2);
            cell.addView(dot, dotParams);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setOnClickListener(view -> {
                selectedDate = date;
                ((MainActivity) requireActivity()).updateSelectedDate(date);
                render();
            });
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1f);
        params.setMargins(dp(1), dp(1), dp(1), dp(1));
        row.addView(cell, params);
    }

    private void renderBalances(Calendar selected) {
        Calendar weekStart = (Calendar) selected.clone();
        weekStart.add(Calendar.DAY_OF_MONTH, -6);
        updateBalance(weekStart, selected, weekStats, 7);

        Calendar monthStart = (Calendar) selected.clone();
        monthStart.set(Calendar.DAY_OF_MONTH, 1);
        Calendar monthEnd = (Calendar) selected.clone();
        monthEnd.set(Calendar.DAY_OF_MONTH, monthEnd.getActualMaximum(Calendar.DAY_OF_MONTH));
        monthStatsLabel.setText(new SimpleDateFormat("MMMM", Locale.GERMANY).format(selected.getTime()));
        updateBalance(monthStart, monthEnd, monthStats, monthEnd.get(Calendar.DAY_OF_MONTH));
    }

    private void updateBalance(Calendar start, Calendar end, TextView target, int periodDays) {
        try (Cursor balance = dbHelper.getBalanceForRange(formatDate(start), formatDate(end))) {
            if (balance.moveToFirst()) {
                int days = balance.getInt(0);
                double average = days == 0 ? 0 : balance.getDouble(1);
                double difference = days == 0 ? 0 : balance.getDouble(2);
                target.setText(getString(R.string.history_balance_summary, days, periodDays,
                        formatNumber(average), formatSigned(difference)));
            }
        }
    }

    private void renderPreview() {
        Calendar date = calendarForDate(selectedDate);
        previewDate.setText(new SimpleDateFormat("EEEE, d. MMMM yyyy", Locale.GERMANY)
                .format(date.getTime()));
        double[] nutrients = new double[4];
        try (Cursor cursor = dbHelper.readNaehrwerteMain(selectedDate)) {
            while (cursor.moveToNext()) {
                for (int i = 0; i < nutrients.length; i++) {
                    nutrients[i] += NumericUtils.parseDoubleSafe(cursor.getString(i), 0);
                }
            }
        }

        double consumption = 0;
        try (Cursor meta = dbHelper.readDailyMeta(selectedDate)) {
            if (meta.moveToFirst()) {
                consumption = NumericUtils.parseDoubleSafe(meta.getString(0), 0);
            }
        }
        previewCalories.setText(getString(R.string.history_calories,
                formatNumber(nutrients[0]), formatNumber(consumption)));
        previewNutrients.setText(getString(R.string.history_nutrients,
                formatNumber(nutrients[1]), formatNumber(nutrients[2]), formatNumber(nutrients[3])));
    }

    private void openSelectedDay() {
        ((MainActivity) requireActivity()).openDateInTagebuch(selectedDate);
    }

    private void changeMonth(int months) {
        Calendar date = calendarForDate(selectedDate);
        int dayOfMonth = date.get(Calendar.DAY_OF_MONTH);
        date.set(Calendar.DAY_OF_MONTH, 1);
        date.add(Calendar.MONTH, months);
        date.set(Calendar.DAY_OF_MONTH,
                Math.min(dayOfMonth, date.getActualMaximum(Calendar.DAY_OF_MONTH)));
        selectedDate = formatDate(date);
        ((MainActivity) requireActivity()).updateSelectedDate(selectedDate);
        render();
    }

    private String formatNumber(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        if (rounded == Math.rint(rounded)) {
            return String.valueOf((long) rounded);
        }
        return String.format(Locale.GERMANY, "%.1f", rounded);
    }

    private String formatSigned(double value) {
        return value > 0 ? "+" + formatNumber(value) : formatNumber(value);
    }

    private int dp(int value) {
        return Math.round(value * requireContext().getResources().getDisplayMetrics().density);
    }

    private Calendar calendarForDate(String date) {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        format.setTimeZone(TimeZone.getDefault());
        try {
            calendar.setTime(format.parse(date));
        } catch (ParseException exception) {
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
        } catch (ParseException exception) {
            return false;
        }
    }
}
