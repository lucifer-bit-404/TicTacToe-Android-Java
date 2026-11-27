package com.dhruv.tictactoe;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Local-only settings storage. MODE_PRIVATE so no other app can read/write this file.
 * No sensitive data is ever stored here (just volume level, vibration flag, and theme mode).
 */
public class Prefs {

    private static final String FILE_NAME = "tictactoe_prefs";
    private static final String KEY_VOLUME = "volume";
    private static final String KEY_VIBRATION = "vibration";
    private static final String KEY_THEME_MODE = "theme_mode";

    private final SharedPreferences prefs;

    public Prefs(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public int getVolume() {
        int v = prefs.getInt(KEY_VOLUME, 70);
        // Defensive clamp in case the stored value was ever corrupted.
        if (v < 0) return 0;
        if (v > 100) return 100;
        return v;
    }

    public void setVolume(int volume) {
        int clamped = Math.max(0, Math.min(100, volume));
        prefs.edit().putInt(KEY_VOLUME, clamped).apply();
    }

    public boolean isVibrationOn() {
        return prefs.getBoolean(KEY_VIBRATION, true);
    }

    public void setVibrationOn(boolean on) {
        prefs.edit().putBoolean(KEY_VIBRATION, on).apply();
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
    }
}
