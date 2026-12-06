package com.dhruv.tictactoe;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class MenuActivity extends AppCompatActivity {

    private RadioGroup rgMode;
    private RadioGroup rgBotDifficulty;
    private LinearLayout layoutBotDifficulty;
    private TextView btnModeHuman, btnModeBot, tvBotOpponentBadge;
    private TextView tvHighScoreValue, tvHighScoreMeta;
    private SeekBar sbRounds;
    private TextView tvRoundsValue;
    private EditText etPlayer1, etPlayer2;
    private Prefs prefs;
    private SoundManager soundManager;
    private boolean isBotMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.applyAutoRotate(this);
        setContentView(R.layout.activity_menu);

        prefs = new Prefs(this);
        soundManager = new SoundManager(this);

        rgMode = findViewById(R.id.rgMode);
        rgBotDifficulty = findViewById(R.id.rgBotDifficulty);
        layoutBotDifficulty = findViewById(R.id.layoutBotDifficulty);
        btnModeHuman = findViewById(R.id.btnModeHuman);
        btnModeBot = findViewById(R.id.btnModeBot);
        tvBotOpponentBadge = findViewById(R.id.tvBotOpponentBadge);
        tvHighScoreValue = findViewById(R.id.tvHighScoreValue);
        tvHighScoreMeta = findViewById(R.id.tvHighScoreMeta);
        sbRounds = findViewById(R.id.sbRounds);
        tvRoundsValue = findViewById(R.id.tvRoundsValue);
        etPlayer1 = findViewById(R.id.etPlayer1);
        etPlayer2 = findViewById(R.id.etPlayer2);
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnSettings = findViewById(R.id.btnSettings);
        Button btnPlay = findViewById(R.id.btnPlay);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                soundManager.playTap();
                finish();
            });
        }

        btnModeHuman.setOnClickListener(v -> {
            soundManager.playTap();
            setBotMode(false);
        });

        btnModeBot.setOnClickListener(v -> {
            soundManager.playTap();
            setBotMode(true);
        });

        rgBotDifficulty.setOnCheckedChangeListener((group, checkedId) -> {
            soundManager.playTap();
            updateBotOpponentBadge();
        });

        rgMode.setOnCheckedChangeListener((group, checkedId) -> soundManager.playTap());

        setBotMode(false);
        refreshLocalLeaderboard();

        // Silent background update check on menu launch
        UpdateManager.checkForUpdates(this, false);

        // SeekBar progress 0-9 maps to rounds 1-10
        sbRounds.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvRoundsValue.setText(String.valueOf(progress + 1));
                if (fromUser) {
                    soundManager.playTap();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        btnSettings.setOnClickListener(v -> {
            soundManager.playTap();
            showSettingsDialog();
        });

        btnPlay.setOnClickListener(v -> {
            soundManager.playTap();
            startGame();
        });
    }

    private void showSettingsDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null);
        SeekBar sbVolume = dialogView.findViewById(R.id.sbVolume);
        Switch switchVibration = dialogView.findViewById(R.id.switchVibration);
        Switch switchAutoRotate = dialogView.findViewById(R.id.switchAutoRotate);
        RadioGroup rgTheme = dialogView.findViewById(R.id.rgTheme);
        View btnCheckUpdates = dialogView.findViewById(R.id.btnCheckUpdates);
        TextView tvCurrentVersion = dialogView.findViewById(R.id.tvCurrentVersion);
        View btnContactUs = dialogView.findViewById(R.id.btnContactUs);

        if (tvCurrentVersion != null) {
            tvCurrentVersion.setText(getString(R.string.current_version, BuildConfig.VERSION_NAME));
        }

        if (btnCheckUpdates != null) {
            btnCheckUpdates.setOnClickListener(v -> {
                soundManager.playTap();
                UpdateManager.checkForUpdates(MenuActivity.this, true);
            });
        }

        final int initialVolume = prefs.getVolume();
        final boolean initialVibration = prefs.isVibrationOn();
        final boolean initialAutoRotate = prefs.isAutoRotateOn();
        final int initialThemeMode = prefs.getThemeMode();

        final int[] pendingVolume = { initialVolume };
        final boolean[] pendingVibration = { initialVibration };
        final boolean[] pendingAutoRotate = { initialAutoRotate };
        final int[] pendingThemeMode = { initialThemeMode };

        sbVolume.setProgress(initialVolume);
        switchVibration.setChecked(initialVibration);
        switchAutoRotate.setChecked(initialAutoRotate);

        if (initialThemeMode == AppCompatDelegate.MODE_NIGHT_YES) {
            rgTheme.check(R.id.rbThemeDark);
        } else if (initialThemeMode == AppCompatDelegate.MODE_NIGHT_NO) {
            rgTheme.check(R.id.rbThemeLight);
        } else {
            rgTheme.check(R.id.rbThemeSystem);
        }

        sbVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                pendingVolume[0] = progress;
                if (fromUser) soundManager.playTap();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        switchVibration.setOnCheckedChangeListener((buttonView, isChecked) -> {
            pendingVibration[0] = isChecked;
            soundManager.playTap();
        });

        switchAutoRotate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            pendingAutoRotate[0] = isChecked;
            soundManager.playTap();
        });

        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            soundManager.playTap();
            if (checkedId == R.id.rbThemeDark) {
                pendingThemeMode[0] = AppCompatDelegate.MODE_NIGHT_YES;
            } else if (checkedId == R.id.rbThemeLight) {
                pendingThemeMode[0] = AppCompatDelegate.MODE_NIGHT_NO;
            } else {
                pendingThemeMode[0] = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            }
        });

        if (btnContactUs != null) {
            btnContactUs.setOnClickListener(v -> {
                soundManager.playTap();
                Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
                emailIntent.setData(Uri.parse("mailto:swarajpradhan514@gmail.com"));
                emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{"swarajpradhan514@gmail.com"});
                emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Tic Tac Toe Feedback / Support");
                try {
                    startActivity(Intent.createChooser(emailIntent, getString(R.string.contact_us)));
                } catch (Exception ignored) { }
            });
        }

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton(R.string.apply, (dialog, which) -> {
                    soundManager.playTap();
                    prefs.setVolume(pendingVolume[0]);
                    prefs.setVibrationOn(pendingVibration[0]);
                    prefs.setAutoRotateOn(pendingAutoRotate[0]);
                    Prefs.applyAutoRotate(MenuActivity.this);
                    if (pendingThemeMode[0] != prefs.getThemeMode()) {
                        prefs.setThemeMode(pendingThemeMode[0]);
                        AppCompatDelegate.setDefaultNightMode(pendingThemeMode[0]);
                    }
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    soundManager.playTap();
                    dialog.dismiss();
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLocalLeaderboard();
        UpdateManager.resumePendingInstall(this);
    }

    private void setBotMode(boolean botMode) {
        isBotMode = botMode;
        btnModeHuman.setBackgroundResource(botMode ? R.drawable.bg_panel : R.drawable.bg_mode_selected);
        btnModeBot.setBackgroundResource(botMode ? R.drawable.bg_mode_selected : R.drawable.bg_panel);
        layoutBotDifficulty.setVisibility(botMode ? View.VISIBLE : View.GONE);
        etPlayer2.setVisibility(botMode ? View.GONE : View.VISIBLE);
        tvBotOpponentBadge.setVisibility(botMode ? View.VISIBLE : View.GONE);
        if (botMode) {
            etPlayer2.setError(null);
            updateBotOpponentBadge();
        }
    }

    private void updateBotOpponentBadge() {
        String diffLabel = BotAI.getDifficultyLabel(getSelectedBotDifficulty());
        tvBotOpponentBadge.setText(getString(R.string.bot_opponent_badge, diffLabel));
    }

    private int getSelectedBotDifficulty() {
        int id = rgBotDifficulty.getCheckedRadioButtonId();
        if (id == R.id.rbBotIntermediate) return BotAI.DIFFICULTY_INTERMEDIATE;
        if (id == R.id.rbBotExtreme) return BotAI.DIFFICULTY_EXTREME;
        return BotAI.DIFFICULTY_EASY;
    }

    private void refreshLocalLeaderboard() {
        int bestScore = prefs.getBotHighScore();
        if (bestScore <= 0) {
            tvHighScoreValue.setText(R.string.high_score_empty);
            tvHighScoreMeta.setVisibility(View.GONE);
        } else {
            String holder = prefs.getBotHighHolder();
            if (holder.isEmpty()) holder = getString(R.string.default_player1);
            String diff = BotAI.getDifficultyLabel(prefs.getBotHighDifficulty());
            int board = prefs.getBotHighBoardSize();
            int wins = prefs.getBotMatchesWon();
            tvHighScoreValue.setText(getString(R.string.high_score_value, bestScore));
            tvHighScoreMeta.setText(getString(R.string.high_score_meta, holder, diff, board, wins));
            tvHighScoreMeta.setVisibility(View.VISIBLE);
        }
    }

    private void startGame() {
        String rawP1 = etPlayer1.getText() != null ? etPlayer1.getText().toString().trim() : "";
        String rawP2 = etPlayer2.getText() != null ? etPlayer2.getText().toString().trim() : "";

        // Mandatory player name check
        if (rawP1.isEmpty()) {
            etPlayer1.setError(getString(R.string.error_enter_player1));
            etPlayer1.requestFocus();
            return;
        }

        if (!isBotMode && rawP2.isEmpty()) {
            etPlayer2.setError(getString(R.string.error_enter_player2));
            etPlayer2.requestFocus();
            return;
        }

        int boardSize;
        int checkedId = rgMode.getCheckedRadioButtonId();
        if (checkedId == R.id.rbModerate) {
            boardSize = 4;
        } else if (checkedId == R.id.rbHard) {
            boardSize = 5;
        } else {
            boardSize = 3;
        }

        int totalRounds = sbRounds.getProgress() + 1; // 1-10
        int botDifficulty = getSelectedBotDifficulty();

        String p1 = sanitizeName(rawP1, getString(R.string.default_player1));
        String p2 = isBotMode
                ? getString(R.string.bot_name)
                : sanitizeName(rawP2, getString(R.string.default_player2));

        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_BOARD_SIZE, boardSize);
        intent.putExtra(GameActivity.EXTRA_TOTAL_ROUNDS, totalRounds);
        intent.putExtra(GameActivity.EXTRA_PLAYER1_NAME, p1);
        intent.putExtra(GameActivity.EXTRA_PLAYER2_NAME, p2);
        intent.putExtra(GameActivity.EXTRA_IS_BOT_MODE, isBotMode);
        intent.putExtra(GameActivity.EXTRA_BOT_DIFFICULTY, botDifficulty);
        startActivity(intent);
    }

    private String sanitizeName(String raw, String fallback) {
        if (raw == null) return fallback;
        String cleaned = raw.trim().replaceAll("\\p{Cntrl}", "");
        if (cleaned.isEmpty()) return fallback;
        if (cleaned.length() > 14) cleaned = cleaned.substring(0, 14);
        return cleaned;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundManager != null) soundManager.release();
    }
}
