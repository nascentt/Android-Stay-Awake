package com.nascentt.stayawake;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String PREFS = "stay_awake_timeout_preferences";
    private static final String KEY_ENABLED = "timeout_override_enabled";
    private static final String KEY_HAS_ORIGINAL = "has_original_timeout";
    private static final String KEY_ORIGINAL_TIMEOUT = "original_timeout_ms";
    private static final String KEY_APPLIED_TIMEOUT = "applied_timeout_ms";
    private static final int REQUEST_WRITE_SETTINGS = 41;
    private static final int MAX_TIMEOUT_MS = Integer.MAX_VALUE;
    private static final int DEFAULT_TIMEOUT_MS = 60_000;

    private Switch awakeSwitch;
    private TextView stateText;
    private boolean waitingForWriteSettings;
    private boolean waitingToDisable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(245, 247, 248));
        getWindow().setNavigationBarColor(Color.rgb(245, 247, 248));
        int systemUiFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            systemUiFlags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(systemUiFlags);
        setContentView(createContent());
        attachToggleListener();
        syncUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!waitingForWriteSettings) syncUi();
    }

    private View createContent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(245, 247, 248));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(30), dp(24), dp(24));
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(page);

        TextView eyebrow = text("FOCUS TOOL", 13, 0xFF087F8C, true);
        eyebrow.setLetterSpacing(0.12f);
        page.addView(eyebrow, matchWrap());

        TextView title = text("Stay Awake", 34, 0xFF18242B, true);
        title.setPadding(0, dp(8), 0, dp(8));
        page.addView(title, matchWrap());

        TextView intro = text("Keep your screen on while you use other apps.", 16, 0xFF5E6B72, false);
        intro.setLineSpacing(dp(3), 1f);
        page.addView(intro, matchWrap());

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        card.setBackground(roundRect(0xFFFFFFFF, dp(20)));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(28);
        page.addView(card, cardParams);

        LinearLayout toggleRow = new LinearLayout(this);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(toggleRow, matchWrap());

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        toggleRow.addView(labels, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView toggleTitle = text("Prevent sleep", 18, 0xFF18242B, true);
        labels.addView(toggleTitle, matchWrap());
        stateText = text("Off · screen can turn off normally", 14, 0xFF68767D, false);
        stateText.setPadding(0, dp(5), 0, 0);
        labels.addView(stateText, matchWrap());

        awakeSwitch = new Switch(this);
        awakeSwitch.setContentDescription("Prevent the screen from sleeping");
        toggleRow.addView(awakeSwitch, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView explanation = text(
                "Background keep-awake on your phone requires Android's one-time Modify system settings access. While enabled, Stay Awake raises the screen timeout; turning this switch off restores your previous timeout.",
                14, 0xFF5E6B72, false);
        explanation.setLineSpacing(dp(4), 1f);
        explanation.setPadding(0, dp(16), 0, 0);
        card.addView(explanation, matchWrap());

        TextView noteHeader = text("GOOD TO KNOW", 12, 0xFF087F8C, true);
        noteHeader.setLetterSpacing(0.1f);
        LinearLayout.LayoutParams noteHeaderParams = matchWrap();
        noteHeaderParams.topMargin = dp(28);
        page.addView(noteHeader, noteHeaderParams);

        addNote(page, "The screen stays awake after you leave this app while the toggle is on.");
        addNote(page, "Keeping the display on uses more battery.");
        addNote(page, "The Power button and your lock-screen security still work normally.");
        addNote(page, "If Android force-stops this app while enabled, reopen it and switch the feature off to restore your timeout.");

        TextView footer = text("Stay Awake changes only the screen timeout; it does not disable your screen lock.",
                13, 0xFF7A858A, false);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams footerParams = matchWrap();
        footerParams.topMargin = dp(26);
        page.addView(footer, footerParams);
        return scroll;
    }

    private void addNote(LinearLayout page, String message) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams rowParams = matchWrap();
        rowParams.topMargin = dp(13);
        page.addView(row, rowParams);

        TextView bullet = text("•", 18, 0xFF087F8C, true);
        bullet.setPadding(0, 0, dp(10), 0);
        row.addView(bullet, wrapWrap());
        TextView body = text(message, 14, 0xFF5E6B72, false);
        body.setLineSpacing(dp(3), 1f);
        row.addView(body, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void attachToggleListener() {
        awakeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) requestAccessOrEnable(); else requestAccessOrDisable();
            }
        });
    }

    private void requestAccessOrEnable() {
        if (!Settings.System.canWrite(this)) {
            requestWriteSettingsAccess(false);
            return;
        }
        enableTimeoutOverride();
    }

    private void requestAccessOrDisable() {
        boolean hasOriginal = getPreferences().getBoolean(KEY_HAS_ORIGINAL, false);
        if (hasOriginal && !Settings.System.canWrite(this)) {
            requestWriteSettingsAccess(true);
            return;
        }
        disableTimeoutOverride();
    }

    private void requestWriteSettingsAccess(boolean disabling) {
        waitingForWriteSettings = true;
        waitingToDisable = disabling;
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, REQUEST_WRITE_SETTINGS);
        } catch (RuntimeException exception) {
            waitingForWriteSettings = false;
            waitingToDisable = false;
            setSwitchChecked(disabling);
            updateState(disabling);
            Toast.makeText(this, "Open Android's Modify system settings access for Stay Awake.",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_WRITE_SETTINGS || !waitingForWriteSettings) return;

        boolean wasDisabling = waitingToDisable;
        waitingForWriteSettings = false;
        waitingToDisable = false;
        if (Settings.System.canWrite(this)) {
            if (wasDisabling) disableTimeoutOverride(); else enableTimeoutOverride();
        } else {
            setSwitchChecked(wasDisabling);
            updateState(wasDisabling);
            Toast.makeText(this, wasDisabling
                            ? "Allow Modify system settings so Stay Awake can restore your timeout."
                            : "Allow Modify system settings to enable background keep-awake.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void enableTimeoutOverride() {
        android.content.SharedPreferences preferences = getPreferences();
        boolean hasOriginal = preferences.getBoolean(KEY_HAS_ORIGINAL, false);
        int originalTimeout = hasOriginal
                ? preferences.getInt(KEY_ORIGINAL_TIMEOUT, DEFAULT_TIMEOUT_MS)
                : Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT,
                        DEFAULT_TIMEOUT_MS);
        if (!Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT,
                MAX_TIMEOUT_MS)) {
            setSwitchChecked(false);
            updateState(false);
            Toast.makeText(this, "Android did not allow changing the screen timeout.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        int appliedTimeout = Settings.System.getInt(getContentResolver(),
                Settings.System.SCREEN_OFF_TIMEOUT, MAX_TIMEOUT_MS);
        preferences.edit()
                .putBoolean(KEY_HAS_ORIGINAL, true)
                .putInt(KEY_ORIGINAL_TIMEOUT, originalTimeout)
                .putInt(KEY_APPLIED_TIMEOUT, appliedTimeout)
                .putBoolean(KEY_ENABLED, true)
                .apply();
        updateState(true);
    }

    private void disableTimeoutOverride() {
        android.content.SharedPreferences preferences = getPreferences();
        if (preferences.getBoolean(KEY_HAS_ORIGINAL, false)) {
            int currentTimeout = Settings.System.getInt(getContentResolver(),
                    Settings.System.SCREEN_OFF_TIMEOUT, DEFAULT_TIMEOUT_MS);
            int appliedTimeout = preferences.getInt(KEY_APPLIED_TIMEOUT, MAX_TIMEOUT_MS);
            if (currentTimeout == appliedTimeout) {
                int originalTimeout = preferences.getInt(KEY_ORIGINAL_TIMEOUT, DEFAULT_TIMEOUT_MS);
                if (!Settings.System.putInt(getContentResolver(),
                        Settings.System.SCREEN_OFF_TIMEOUT, originalTimeout)) {
                    setSwitchChecked(true);
                    updateState(true);
                    Toast.makeText(this, "Android could not restore your previous screen timeout.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
            }
        }
        preferences.edit()
                .putBoolean(KEY_ENABLED, false)
                .putBoolean(KEY_HAS_ORIGINAL, false)
                .remove(KEY_ORIGINAL_TIMEOUT)
                .remove(KEY_APPLIED_TIMEOUT)
                .apply();
        updateState(false);
    }

    private android.content.SharedPreferences getPreferences() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void syncUi() {
        if (awakeSwitch == null) return;
        boolean enabled = getPreferences().getBoolean(KEY_ENABLED, false);
        setSwitchChecked(enabled);
        updateState(enabled);
    }

    private void setSwitchChecked(boolean checked) {
        if (awakeSwitch == null || awakeSwitch.isChecked() == checked) return;
        awakeSwitch.setOnCheckedChangeListener(null);
        awakeSwitch.setChecked(checked);
        attachToggleListener();
    }

    private void updateState(boolean enabled) {
        if (stateText != null) {
            stateText.setText(enabled
                    ? "On · system timeout extended"
                    : "Off · screen can turn off normally");
            stateText.setTextColor(enabled ? 0xFF087F8C : 0xFF68767D);
        }
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        shape.setStroke(dp(1), 0xFFE7EBED);
        return shape;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
