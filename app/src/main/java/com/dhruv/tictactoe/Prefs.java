package com.dhruv.tictactoe;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Local-only settings & tamper-checked device high score storage.
 * MODE_PRIVATE so no other app can read/write this file.
 */
public class Prefs {

    private static final String FILE_NAME = "tictactoe_prefs";
    private static final String KEY_VOLUME = "volume";
    private static final String KEY_VIBRATION = "vibration";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_AUTO_ROTATE = "auto_rotate";

    private static final String KEY_BOT_HIGH_SCORE = "bot_high_score";
    private static final String KEY_BOT_HIGH_HOLDER = "bot_high_holder";
    private static final String KEY_BOT_HIGH_DIFF = "bot_high_diff";
    private static final String KEY_BOT_HIGH_BOARD = "bot_high_board";
    private static final String KEY_BOT_MATCHES_WON = "bot_matches_won";
    private static final String KEY_BOT_HIGH_SIG = "bot_high_sig";
    private static final String INTERNAL_SALT = "TicTacToe_DeviceLock_v1_#9xK2";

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

    public boolean isAutoRotateOn() {
        return prefs.getBoolean(KEY_AUTO_ROTATE, true);
    }

    public void setAutoRotateOn(boolean on) {
        prefs.edit().putBoolean(KEY_AUTO_ROTATE, on).apply();
    }

    public static void applyAutoRotate(android.app.Activity activity) {
        if (activity != null) {
            Prefs prefs = new Prefs(activity);
            if (prefs.isAutoRotateOn()) {
                activity.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
            } else {
                activity.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            }
        }
    }

    /**
     * Returns the device-locked high score achieved in Human vs Bot mode.
     * Verifies an internal SHA-256 signature so the score cannot be casually forged.
     */
    public int getBotHighScore() {
        int score = prefs.getInt(KEY_BOT_HIGH_SCORE, 0);
        if (score <= 0) return 0;
        if (!isBotRecordValid(score)) return 0;
        return score;
    }

    public String getBotHighHolder() {
        int score = getBotHighScore();
        if (score <= 0) return "";
        return prefs.getString(KEY_BOT_HIGH_HOLDER, "");
    }

    public int getBotHighDifficulty() {
        int score = getBotHighScore();
        if (score <= 0) return BotAI.DIFFICULTY_EASY;
        return prefs.getInt(KEY_BOT_HIGH_DIFF, BotAI.DIFFICULTY_EASY);
    }

    public int getBotHighBoardSize() {
        int score = getBotHighScore();
        if (score <= 0) return 3;
        return prefs.getInt(KEY_BOT_HIGH_BOARD, 3);
    }

    public int getBotMatchesWon() {
        return Math.max(0, prefs.getInt(KEY_BOT_MATCHES_WON, 0));
    }

    /**
     * Records a completed Human vs Bot match result.
     * Strictly monotonic for the device high score: only updates if matchScore > current high score.
     * Returns true if a new device high score was achieved.
     */
    public boolean recordBotMatch(int matchScore, String playerName, int difficulty, int boardSize, boolean playerWonMatch) {
        int currentBest = getBotHighScore();
        SharedPreferences.Editor editor = prefs.edit();

        if (playerWonMatch) {
            editor.putInt(KEY_BOT_MATCHES_WON, getBotMatchesWon() + 1);
        }

        boolean isNewHighScore = matchScore > 0 && matchScore > currentBest;
        if (isNewHighScore) {
            String safeName = (playerName == null || playerName.trim().isEmpty())
                    ? "Player 1" : playerName.trim();
            if (safeName.length() > 14) safeName = safeName.substring(0, 14);
            int safeDiff = Math.max(BotAI.DIFFICULTY_EASY, Math.min(BotAI.DIFFICULTY_EXTREME, difficulty));
            int safeBoard = Math.max(3, Math.min(5, boardSize));

            String sig = computeSignature(matchScore, safeName, safeDiff, safeBoard);
            editor.putInt(KEY_BOT_HIGH_SCORE, matchScore);
            editor.putString(KEY_BOT_HIGH_HOLDER, safeName);
            editor.putInt(KEY_BOT_HIGH_DIFF, safeDiff);
            editor.putInt(KEY_BOT_HIGH_BOARD, safeBoard);
            editor.putString(KEY_BOT_HIGH_SIG, sig);
        }

        editor.apply();
        return isNewHighScore;
    }

    private boolean isBotRecordValid(int score) {
        String holder = prefs.getString(KEY_BOT_HIGH_HOLDER, "");
        int diff = prefs.getInt(KEY_BOT_HIGH_DIFF, BotAI.DIFFICULTY_EASY);
        int board = prefs.getInt(KEY_BOT_HIGH_BOARD, 3);
        String savedSig = prefs.getString(KEY_BOT_HIGH_SIG, "");
        if (savedSig.isEmpty()) return false;
        String expected = computeSignature(score, holder, diff, board);
        return MessageDigest.isEqual(
                savedSig.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }

    private String computeSignature(int score, String holder, int diff, int board) {
        String payload = score + "|" + holder + "|" + diff + "|" + board + "|" + INTERNAL_SALT;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(payload.hashCode());
        }
    }
}
