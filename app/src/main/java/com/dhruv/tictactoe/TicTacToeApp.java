package com.dhruv.tictactoe;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class TicTacToeApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs prefs = new Prefs(this);
        AppCompatDelegate.setDefaultNightMode(prefs.getThemeMode());
    }
}
