package com.studienarbeit.YourFitnessDiary.Main;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.studienarbeit.YourFitnessDiary.DBHelper;
import com.studienarbeit.YourFitnessDiary.R;
import com.studienarbeit.YourFitnessDiary.WindowInsetsHelper;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_SELECTED_DATE = "selectedDate";

    private static final String STATE_SELECTED_DATE = "selectedDate";
    private static final String STATE_LAST_TODAY_DATE = "lastTodayDate";
    private static final String STATE_ACTIVE_TAB = "activeTab";
    private static final String TAG_DIARY = "tab_tagebuch";
    private static final String TAG_HISTORY = "tab_verlauf";
    private static final String TAG_GOAL = "tab_ziel";
    private static final long EXIT_FADE_DURATION_MS = 90L;
    private static final long ENTER_FADE_DURATION_MS = 170L;
    private static final Interpolator TAB_INTERPOLATOR =
            new PathInterpolator(0.4f, 0f, 0.2f, 1f);

    private BottomNavigationView bottomNavigation;
    private String selectedDate;
    private String lastTodayDate;
    private int activeTabId = R.id.navigation_diary;
    private int displayedTabId = R.id.navigation_diary;
    private int pendingTabId = View.NO_ID;
    private int transitionGeneration;
    private boolean diaryDirty = true;
    private boolean historyDirty = true;
    private boolean goalDirty = true;

    private TagebuchFragment diaryFragment;
    private VerlaufFragment historyFragment;
    private KalorienzielFragment goalFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }
        setContentView(R.layout.activity_main_host);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        WindowInsetsHelper.applyToActivity(this);

        String today = DBHelper.getTodayDate();
        selectedDate = savedInstanceState == null
                ? getIntent().getStringExtra(EXTRA_SELECTED_DATE)
                : savedInstanceState.getString(STATE_SELECTED_DATE);
        if (!isValidDate(selectedDate)) {
            selectedDate = today;
        }
        lastTodayDate = savedInstanceState == null
                ? today : savedInstanceState.getString(STATE_LAST_TODAY_DATE, today);
        if (savedInstanceState != null) {
            activeTabId = savedInstanceState.getInt(STATE_ACTIVE_TAB, R.id.navigation_diary);
        }
        displayedTabId = activeTabId;

        initializeFragments();
        bottomNavigation.setOnItemSelectedListener(item -> {
            selectTab(item.getItemId(), true);
            return true;
        });
        bottomNavigation.setOnItemReselectedListener(item -> { });
        markActiveTab();
        refreshVisibleFragmentIfDirty();
    }

    private void initializeFragments() {
        FragmentManager manager = getSupportFragmentManager();
        diaryFragment = (TagebuchFragment) manager.findFragmentByTag(TAG_DIARY);
        historyFragment = (VerlaufFragment) manager.findFragmentByTag(TAG_HISTORY);
        goalFragment = (KalorienzielFragment) manager.findFragmentByTag(TAG_GOAL);

        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        if (diaryFragment == null) {
            diaryFragment = new TagebuchFragment();
            transaction.add(R.id.main_fragment_container, diaryFragment, TAG_DIARY);
        }
        if (historyFragment == null) {
            historyFragment = new VerlaufFragment();
            transaction.add(R.id.main_fragment_container, historyFragment, TAG_HISTORY);
        }
        if (goalFragment == null) {
            goalFragment = new KalorienzielFragment();
            transaction.add(R.id.main_fragment_container, goalFragment, TAG_GOAL);
        }

        for (int tabId : new int[]{R.id.navigation_diary, R.id.navigation_history, R.id.navigation_goal}) {
            Fragment fragment = fragmentFor(tabId);
            if (tabId == activeTabId) {
                transaction.show(fragment);
            } else {
                transaction.hide(fragment);
            }
        }
        transaction.commitNow();
    }

    public void selectTab(int tabId, boolean animate) {
        if (tabId != R.id.navigation_diary
                && tabId != R.id.navigation_history
                && tabId != R.id.navigation_goal) {
            return;
        }
        activeTabId = tabId;
        bottomNavigation.getMenu().findItem(tabId).setChecked(true);
        showTab(tabId, animate);
    }

    private void showTab(int tabId, boolean animate) {
        FragmentManager manager = getSupportFragmentManager();
        if (manager.isStateSaved()) {
            cancelFragmentAnimations();
            pendingTabId = tabId;
            return;
        }

        cancelFragmentAnimations();
        if (tabId == displayedTabId) {
            refreshVisibleFragmentIfDirty();
            return;
        }

        Fragment outgoing = fragmentFor(displayedTabId);
        Fragment incoming = fragmentFor(tabId);
        View outgoingView = outgoing == null ? null : outgoing.getView();
        View incomingView = incoming == null ? null : incoming.getView();
        if (!animate || outgoingView == null || incomingView == null) {
            showImmediately(tabId);
            return;
        }

        final int generation = transitionGeneration;
        outgoingView.animate()
                .alpha(0f)
                .setDuration(EXIT_FADE_DURATION_MS)
                .setInterpolator(TAB_INTERPOLATOR)
                .withEndAction(() -> {
                    if (generation != transitionGeneration) {
                        return;
                    }
                    FragmentManager currentManager = getSupportFragmentManager();
                    if (currentManager.isStateSaved()) {
                        outgoingView.setAlpha(1f);
                        pendingTabId = tabId;
                        return;
                    }
                    showFragments(currentManager, tabId);
                    displayedTabId = tabId;
                    incomingView.setAlpha(0f);
                    incomingView.setTranslationY(dp(8));
                    incomingView.animate()
                            .alpha(1f)
                            .translationY(0f)
                            .setDuration(ENTER_FADE_DURATION_MS)
                            .setInterpolator(TAB_INTERPOLATOR)
                            .withEndAction(() -> {
                                if (generation == transitionGeneration) {
                                    incomingView.setAlpha(1f);
                                    incomingView.setTranslationY(0f);
                                    refreshVisibleFragmentIfDirty();
                                }
                            })
                            .start();
                })
                .start();
    }

    private void showImmediately(int tabId) {
        showFragments(getSupportFragmentManager(), tabId);
        displayedTabId = tabId;
        refreshVisibleFragmentIfDirty();
    }

    private void showFragments(FragmentManager manager, int tabId) {
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        for (int id : new int[]{R.id.navigation_diary, R.id.navigation_history, R.id.navigation_goal}) {
            Fragment fragment = fragmentFor(id);
            if (id == tabId) {
                transaction.show(fragment);
            } else {
                transaction.hide(fragment);
            }
        }
        transaction.commitNow();
    }

    private void cancelFragmentAnimations() {
        transitionGeneration++;
        for (int id : new int[]{R.id.navigation_diary, R.id.navigation_history, R.id.navigation_goal}) {
            Fragment fragment = fragmentFor(id);
            View view = fragment == null ? null : fragment.getView();
            if (view != null) {
                view.animate().cancel();
                view.setAlpha(1f);
                view.setTranslationY(0f);
            }
        }
    }

    private Fragment fragmentFor(int tabId) {
        if (tabId == R.id.navigation_diary) {
            return diaryFragment;
        }
        if (tabId == R.id.navigation_history) {
            return historyFragment;
        }
        if (tabId == R.id.navigation_goal) {
            return goalFragment;
        }
        return null;
    }

    private void markActiveTab() {
        bottomNavigation.getMenu().findItem(activeTabId).setChecked(true);
    }

    public void refreshVisibleFragmentIfDirty() {
        if (displayedTabId != activeTabId) {
            return;
        }
        if (displayedTabId == R.id.navigation_diary && diaryDirty) {
            if (diaryFragment != null && diaryFragment.refreshForHost()) {
                diaryDirty = false;
            }
        } else if (displayedTabId == R.id.navigation_history && historyDirty) {
            if (historyFragment != null && historyFragment.refreshForHost()) {
                historyDirty = false;
            }
        } else if (displayedTabId == R.id.navigation_goal && goalDirty) {
            if (goalFragment != null && goalFragment.refreshForHost(true)) {
                goalDirty = false;
            }
        }
    }

    public void markDiaryAndHistoryDirty() {
        diaryDirty = true;
        historyDirty = true;
    }

    public void markHistoryDirty() {
        historyDirty = true;
    }

    void markGoalDirty() {
        goalDirty = true;
    }

    void updateSelectedDate(String date) {
        if (isValidDate(date) && !date.equals(selectedDate)) {
            selectedDate = date;
            historyDirty = true;
            goalDirty = true;
        }
    }

    public String getSelectedDate() {
        return selectedDate;
    }

    public void openDateInTagebuch(String date) {
        if (!isValidDate(date)) {
            return;
        }
        updateSelectedDate(date);
        diaryDirty = true;
        if (diaryFragment != null) {
            diaryFragment.openDate(date);
        }
        selectTab(R.id.navigation_diary, true);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String requestedDate = intent.getStringExtra(EXTRA_SELECTED_DATE);
        if (isValidDate(requestedDate)) {
            updateSelectedDate(requestedDate);
            diaryDirty = true;
            selectTab(R.id.navigation_diary, false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String today = DBHelper.getTodayDate();
        if (!today.equals(lastTodayDate)) {
            if (lastTodayDate.equals(selectedDate)) {
                selectedDate = today;
            }
            lastTodayDate = today;
            markDiaryAndHistoryDirty();
        }
        markActiveTab();
        refreshVisibleFragmentIfDirty();
    }

    @Override
    protected void onPause() {
        diaryDirty = true;
        historyDirty = true;
        super.onPause();
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (pendingTabId != View.NO_ID) {
            int tabToShow = pendingTabId;
            pendingTabId = View.NO_ID;
            showTab(tabToShow, false);
        }
        refreshVisibleFragmentIfDirty();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        if (activeTabId != displayedTabId && !getSupportFragmentManager().isStateSaved()) {
            cancelFragmentAnimations();
            showImmediately(activeTabId);
        }
        outState.putString(STATE_SELECTED_DATE, selectedDate);
        outState.putString(STATE_LAST_TODAY_DATE, lastTodayDate);
        outState.putInt(STATE_ACTIVE_TAB, activeTabId);
        super.onSaveInstanceState(outState);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private boolean isValidDate(String date) {
        if (date == null) {
            return false;
        }
        java.text.SimpleDateFormat format =
                new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        format.setLenient(false);
        format.setTimeZone(java.util.TimeZone.getDefault());
        try {
            return format.parse(date) != null;
        } catch (java.text.ParseException exception) {
            return false;
        }
    }
}
