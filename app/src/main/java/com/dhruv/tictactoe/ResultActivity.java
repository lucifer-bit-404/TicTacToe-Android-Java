package com.dhruv.tictactoe;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class ResultActivity extends AppCompatActivity {

    public static final String EXTRA_PLAYER1_NAME = "extra_player1_name";
    public static final String EXTRA_PLAYER2_NAME = "extra_player2_name";
    public static final String EXTRA_SCORE_P1 = "extra_score_p1";
    public static final String EXTRA_SCORE_P2 = "extra_score_p2";

    private SoundManager soundManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        soundManager = new SoundManager(this);
        soundManager.playWin();

        String p1 = getIntent().getStringExtra(EXTRA_PLAYER1_NAME);
        String p2 = getIntent().getStringExtra(EXTRA_PLAYER2_NAME);
        if (p1 == null) p1 = getString(R.string.default_player1);
        if (p2 == null) p2 = getString(R.string.default_player2);
        int scoreP1 = getIntent().getIntExtra(EXTRA_SCORE_P1, 0);
        int scoreP2 = getIntent().getIntExtra(EXTRA_SCORE_P2, 0);

        TextView tvTrophy = findViewById(R.id.tvTrophy);
        TextView tvWinnerName = findViewById(R.id.tvWinnerName);
        TextView tvFinalScore = findViewById(R.id.tvFinalScore);
        Button btnPlayAgain = findViewById(R.id.btnPlayAgain);
        Button btnMainMenu = findViewById(R.id.btnMainMenu);

        if (scoreP1 == scoreP2) {
            tvWinnerName.setText(R.string.match_drawn);
        } else {
            String winner = scoreP1 > scoreP2 ? p1 : p2;
            tvWinnerName.setText(getString(R.string.winner_is, winner));
        }
        tvFinalScore.setText(getString(R.string.final_score, p1, scoreP1, p2, scoreP2));

        animateTrophy(tvTrophy);
        animateWinnerName(tvWinnerName);
        animateCelebrationParticles();

        btnPlayAgain.setOnClickListener(v -> {
            soundManager.playTap();
            Intent intent = new Intent(this, MenuActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        btnMainMenu.setOnClickListener(v -> {
            soundManager.playTap();
            Intent intent = new Intent(this, MenuActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    private void animateTrophy(TextView trophy) {
        trophy.setScaleX(0f);
        trophy.setScaleY(0f);
        ObjectAnimator sx = ObjectAnimator.ofFloat(trophy, "scaleX", 0f, 1.25f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(trophy, "scaleY", 0f, 1.25f, 1f);
        sx.setDuration(800);
        sy.setDuration(800);
        sx.setInterpolator(new OvershootInterpolator());
        sy.setInterpolator(new OvershootInterpolator());
        sx.start();
        sy.start();

        ObjectAnimator bob = ObjectAnimator.ofFloat(trophy, "translationY", 0f, -22f, 0f);
        bob.setDuration(1200);
        bob.setStartDelay(800);
        bob.setRepeatCount(ValueAnimator.INFINITE);
        bob.start();
    }

    private void animateWinnerName(TextView nameView) {
        ObjectAnimator sx = ObjectAnimator.ofFloat(nameView, "scaleX", 0.95f, 1.08f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(nameView, "scaleY", 0.95f, 1.08f);
        sx.setDuration(900);
        sy.setDuration(900);
        sx.setRepeatCount(ValueAnimator.INFINITE);
        sy.setRepeatCount(ValueAnimator.INFINITE);
        sx.setRepeatMode(ValueAnimator.REVERSE);
        sy.setRepeatMode(ValueAnimator.REVERSE);
        sx.start();
        sy.start();
    }

    private void animateCelebrationParticles() {
        int[] ids = {
                R.id.tvConfetti1, R.id.tvConfetti2, R.id.tvConfetti3,
                R.id.tvConfetti4, R.id.tvConfetti5, R.id.tvConfetti6
        };

        for (int i = 0; i < ids.length; i++) {
            TextView particle = findViewById(ids[i]);
            if (particle == null) continue;

            particle.setAlpha(0f);
            particle.setScaleX(0.2f);
            particle.setScaleY(0.2f);

            int delay = i * 150;

            particle.animate()
                    .alpha(1f)
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .setStartDelay(delay)
                    .setDuration(600)
                    .withEndAction(() -> {
                        particle.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(300)
                                .start();

                        ObjectAnimator floatAnim = ObjectAnimator.ofFloat(particle, "translationY", 0f, -20f, 10f, 0f);
                        floatAnim.setDuration(1500 + (delay % 500));
                        floatAnim.setRepeatCount(ValueAnimator.INFINITE);
                        floatAnim.start();

                        ObjectAnimator rotAnim = ObjectAnimator.ofFloat(particle, "rotation", -18f, 18f);
                        rotAnim.setDuration(1000 + (delay % 400));
                        rotAnim.setRepeatCount(ValueAnimator.INFINITE);
                        rotAnim.setRepeatMode(ValueAnimator.REVERSE);
                        rotAnim.start();
                    })
                    .start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundManager != null) soundManager.release();
    }
}
