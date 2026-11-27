package com.dhruv.tictactoe;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Handles feedback (tap tones + vibration) without bundling any audio asset files.
 * ToneGenerator synthesizes short tones in-process, so there is nothing to load
 * from disk or network — keeps the app fully offline and lightweight.
 */
public class SoundManager {

    private final ToneGenerator toneGenerator;
    private final Vibrator vibrator;
    private final Prefs prefs;

    public SoundManager(Context context) {
        this.prefs = new Prefs(context);
        ToneGenerator tg;
        try {
            tg = new ToneGenerator(AudioManager.STREAM_MUSIC, mapVolumeToToneStrength(prefs.getVolume()));
        } catch (RuntimeException e) {
            tg = null; // Some emulators/devices without an audio stream may throw; fail silently.
        }
        toneGenerator = tg;
        vibrator = (Vibrator) context.getApplicationContext().getSystemService(Context.VIBRATOR_SERVICE);
    }

    private int mapVolumeToToneStrength(int volume0to100) {
        // ToneGenerator strength range is 0-100 as well, so pass through directly.
        return Math.max(0, Math.min(100, volume0to100));
    }

    public void playTap() {
        if (toneGenerator != null && prefs.getVolume() > 0) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 60);
        }
        vibrateShort(20);
    }

    public void playWin() {
        if (toneGenerator != null && prefs.getVolume() > 0) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 250);
        }
        vibrateShort(80);
    }

    public void playDraw() {
        if (toneGenerator != null && prefs.getVolume() > 0) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_NACK, 200);
        }
        vibrateShort(40);
    }

    private void vibrateShort(long ms) {
        if (vibrator == null || !prefs.isVibrationOn() || !vibrator.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(ms);
        }
    }

    public void release() {
        if (toneGenerator != null) {
            toneGenerator.release();
        }
    }
}
