package com.dhruv.tictactoe;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class ResultActivity extends AppCompatActivity {

    public static final String EXTRA_PLAYER1_NAME = "extra_player1_name";
    public static final String EXTRA_PLAYER2_NAME = "extra_player2_name";
    public static final String EXTRA_SCORE_P1 = "extra_score_p1";
    public static final String EXTRA_SCORE_P2 = "extra_score_p2";
    public static final String EXTRA_IS_BOT_MODE = "extra_is_bot_mode";
    public static final String EXTRA_BOT_DIFFICULTY = "extra_bot_difficulty";
    public static final String EXTRA_BOT_SCORE = "extra_bot_score";
    public static final String EXTRA_PREV_HIGH_SCORE = "extra_prev_high_score";
    public static final String EXTRA_IS_NEW_HIGH_SCORE = "extra_is_new_high_score";

    private SoundManager soundManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.applyAutoRotate(this);
        setContentView(R.layout.activity_result);

        soundManager = new SoundManager(this);
        soundManager.playWin();

        String rawP1 = getIntent().getStringExtra(EXTRA_PLAYER1_NAME);
        String rawP2 = getIntent().getStringExtra(EXTRA_PLAYER2_NAME);
        final String p1 = (rawP1 == null) ? getString(R.string.default_player1) : rawP1;
        final String p2 = (rawP2 == null) ? getString(R.string.default_player2) : rawP2;
        int scoreP1 = getIntent().getIntExtra(EXTRA_SCORE_P1, 0);
        int scoreP2 = getIntent().getIntExtra(EXTRA_SCORE_P2, 0);

        final boolean isBotMode = getIntent().getBooleanExtra(EXTRA_IS_BOT_MODE, false);
        final int botDifficulty = getIntent().getIntExtra(EXTRA_BOT_DIFFICULTY, BotAI.DIFFICULTY_EASY);
        int botScore = getIntent().getIntExtra(EXTRA_BOT_SCORE, 0);
        boolean isNewHighScore = getIntent().getBooleanExtra(EXTRA_IS_NEW_HIGH_SCORE, false);
        final int boardSize = getIntent().getIntExtra(GameActivity.EXTRA_BOARD_SIZE, 3);
        final int totalRounds = getIntent().getIntExtra(GameActivity.EXTRA_TOTAL_ROUNDS, 3);

        TextView tvTrophy = findViewById(R.id.tvTrophy);
        TextView tvWinnerName = findViewById(R.id.tvWinnerName);
        TextView tvFinalScore = findViewById(R.id.tvFinalScore);
        TextView tvBotScoreSummary = findViewById(R.id.tvBotScoreSummary);
        TextView tvNewHighScoreCard = findViewById(R.id.tvNewHighScoreCard);
        Button btnPlayAgain = findViewById(R.id.btnPlayAgain);
        Button btnMainMenu = findViewById(R.id.btnMainMenu);

        if (scoreP1 == scoreP2) {
            tvWinnerName.setText(R.string.match_drawn);
        } else {
            String winner = scoreP1 > scoreP2 ? p1 : (isBotMode ? ("🤖 " + p2) : p2);
            tvWinnerName.setText(getString(R.string.winner_is, winner));
        }
        String displayP2 = isBotMode ? ("🤖 " + p2) : p2;
        tvFinalScore.setText(getString(R.string.final_score, p1, scoreP1, displayP2, scoreP2));

        if (isBotMode) {
            Prefs prefs = new Prefs(this);
            int deviceBest = prefs.getBotHighScore();
            tvBotScoreSummary.setText(getString(R.string.bot_result_score, botScore, deviceBest));
            tvBotScoreSummary.setVisibility(View.VISIBLE);

            if (isNewHighScore) {
                tvNewHighScoreCard.setVisibility(View.VISIBLE);
                animateNewHighScoreCard(tvNewHighScoreCard);
            }
        }

        animateTrophy(tvTrophy);
        animateWinnerName(tvWinnerName);
        animateCelebrationParticles();

        btnPlayAgain.setOnClickListener(v -> {
            soundManager.playTap();
            Intent intent = new Intent(this, GameActivity.class);
            intent.putExtra(GameActivity.EXTRA_BOARD_SIZE, boardSize);
            intent.putExtra(GameActivity.EXTRA_TOTAL_ROUNDS, totalRounds);
            intent.putExtra(GameActivity.EXTRA_PLAYER1_NAME, p1);
            intent.putExtra(GameActivity.EXTRA_PLAYER2_NAME, p2);
            intent.putExtra(GameActivity.EXTRA_IS_BOT_MODE, isBotMode);
            intent.putExtra(GameActivity.EXTRA_BOT_DIFFICULTY, botDifficulty);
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

    private void animateNewHighScoreCard(TextView card) {
        card.setAlpha(0f);
        card.setScaleX(0.3f);
        card.setScaleY(0.3f);

        card.animate()
                .alpha(1f)
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setStartDelay(250)
                .setDuration(650)
                .setInterpolator(new OvershootInterpolator(1.6f))
                .withEndAction(() -> {
                    ObjectAnimator pulseX = ObjectAnimator.ofFloat(card, "scaleX", 1.06f, 0.98f, 1.06f);
                    ObjectAnimator pulseY = ObjectAnimator.ofFloat(card, "scaleY", 1.06f, 0.98f, 1.06f);
                    pulseX.setDuration(1100);
                    pulseY.setDuration(1100);
                    pulseX.setRepeatCount(ValueAnimator.INFINITE);
                    pulseY.setRepeatCount(ValueAnimator.INFINITE);
                    pulseX.start();
                    pulseY.start();
                })
                .start();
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
