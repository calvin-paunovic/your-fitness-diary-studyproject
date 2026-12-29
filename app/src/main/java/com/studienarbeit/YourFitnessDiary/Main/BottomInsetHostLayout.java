package com.studienarbeit.YourFitnessDiary.Main;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

import com.studienarbeit.YourFitnessDiary.R;

public class BottomInsetHostLayout extends LinearLayout {
    private View bottomNavigation;
    private int initialRootBottom;
    private int initialNavigationBottom;

    public BottomInsetHostLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public BottomInsetHostLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        bottomNavigation = findViewById(R.id.bottom_navigation);
        if (bottomNavigation == null) {
            throw new IllegalStateException("Host layout must contain bottom_navigation");
        }
        initialRootBottom = getPaddingBottom();
        initialNavigationBottom = bottomNavigation.getPaddingBottom();
    }

    @Override
    public void setPadding(int left, int top, int right, int bottom) {
        if (bottomNavigation == null) {
            super.setPadding(left, top, right, bottom);
            return;
        }
        int bottomInset = Math.max(0, bottom - initialRootBottom);
        bottomNavigation.setPadding(
                bottomNavigation.getPaddingLeft(),
                bottomNavigation.getPaddingTop(),
                bottomNavigation.getPaddingRight(),
                initialNavigationBottom + bottomInset);
        super.setPadding(left, top, right, initialRootBottom);
    }
}
