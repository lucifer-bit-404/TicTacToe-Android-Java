package com.dhruv.tictactoe;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import java.security.SecureRandom;

public class GameActivity extends AppCompatActivity {

    public static final String EXTRA_BOARD_SIZE = "extra_board_size";
    public static final String EXTRA_TOTAL_ROUNDS = "extra_total_rounds";
    public static final String EXTRA_PLAYER1_NAME = "extra_player1_name";
    public static final String EXTRA_PLAYER2_NAME = "extra_player2_name";

    private static final int PLAYER_ONE = 1;
    private static final int PLAYER_TWO = 2;

    private final SecureRandom random = new SecureRandom();

    private int boardSize;
    private int totalRounds;
    private int currentRound = 1;
    private String player1Name, player2Name;

    private int scoreP1 = 0, scoreP2 = 0, draws = 0;

    // 0 = empty, 1 = player1's mark, 2 = player2's mark
    private int[][] board;
    private TextView[][] cellViews;

    private char symbolP1 = 0, symbolP2 = 0; // assigned fresh each round on start
    private boolean isBlueP1; // true if player 1 is the "blue" side for the whole match
    private int roundStarter = PLAYER_ONE;
    private int currentTurn = PLAYER_ONE;
    private boolean roundActive = true;

    private ConstraintLayout rootGame;
    private GridLayout gridBoard;
    private TextView tvRound, tvTurn, tvPlayer1Name, tvPlayer1Score, tvPlayer2Name, tvPlayer2Score, tvRoundResult;
    private LinearLayout cardPlayer1, cardPlayer2, overlayRoundEnd;
    private View dotPlayer1, dotPlayer2;
    private Button btnNextRound;
    private ImageButton btnBackToMenu;
    private Button btnGiveUp, btnQuitRoundOverlay;

    private SoundManager soundManager;
    private int currentBgColor = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        boardSize = clamp(getIntentExtraSafe(EXTRA_BOARD_SIZE, 3), 3, 5);
        totalRounds = clamp(getIntentExtraSafe(EXTRA_TOTAL_ROUNDS, 3), 1, 10);
        player1Name = getIntentStringSafe(EXTRA_PLAYER1_NAME, getString(R.string.default_player1));
        player2Name = getIntentStringSafe(EXTRA_PLAYER2_NAME, getString(R.string.default_player2));

        soundManager = new SoundManager(this);

        bindViews();

        if (savedInstanceState != null) {
            boardSize = savedInstanceState.getInt("boardSize", 3);
            totalRounds = savedInstanceState.getInt("totalRounds", 3);
            currentRound = savedInstanceState.getInt("currentRound", 1);
            player1Name = savedInstanceState.getString("player1Name", getString(R.string.default_player1));
            player2Name = savedInstanceState.getString("player2Name", getString(R.string.default_player2));
            scoreP1 = savedInstanceState.getInt("scoreP1", 0);
            scoreP2 = savedInstanceState.getInt("scoreP2", 0);
            draws = savedInstanceState.getInt("draws", 0);
            symbolP1 = savedInstanceState.getChar("symbolP1", (char) 0);
            symbolP2 = savedInstanceState.getChar("symbolP2", (char) 0);
            isBlueP1 = savedInstanceState.getBoolean("isBlueP1", true);
            roundStarter = savedInstanceState.getInt("roundStarter", PLAYER_ONE);
            currentTurn = savedInstanceState.getInt("currentTurn", PLAYER_ONE);
            roundActive = savedInstanceState.getBoolean("roundActive", true);

            tintDot(dotPlayer1, isBlueP1);
            tintDot(dotPlayer2, !isBlueP1);

            int[] flat = savedInstanceState.getIntArray("board");
            restoreRound(flat);
        } else {
            isBlueP1 = random.nextBoolean();
            roundStarter = random.nextBoolean() ? PLAYER_ONE : PLAYER_TWO;

            tintDot(dotPlayer1, isBlueP1);
            tintDot(dotPlayer2, !isBlueP1);

            startNewRound();
        }

        btnNextRound.setOnClickListener(v -> {
            overlayRoundEnd.setVisibility(View.GONE);
            if (currentRound >= totalRounds) {
                goToResult();
            } else {
                currentRound++;
                roundStarter = (roundStarter == PLAYER_ONE) ? PLAYER_TWO : PLAYER_ONE;
                startNewRound();
            }
        });

        if (btnBackToMenu != null) {
            btnBackToMenu.setOnClickListener(v -> showQuitMatchDialog());
        }

        if (btnGiveUp != null) {
            btnGiveUp.setOnClickListener(v -> showGiveUpDialog());
        }

        if (btnQuitRoundOverlay != null) {
            btnQuitRoundOverlay.setOnClickListener(v -> showOverlayQuitConfirmDialog());
        }
    }

    @Override
    public void onBackPressed() {
        showQuitMatchDialog();
    }

    private void showQuitMatchDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.quit_match_title)
                .setMessage(R.string.quit_match_msg)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    // Quit during match -> Nobody wins! Go straight to Game Modes setup page
                    Intent intent = new Intent(GameActivity.this, MenuActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.no, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showOverlayQuitConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.quit_match_title)
                .setMessage(R.string.quit_match_msg)
                .setPositiveButton(R.string.yes_quit, (dialog, which) -> {
                    goToResult();
                })
                .setNegativeButton(R.string.no_dont_quit, (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("boardSize", boardSize);
        outState.putInt("totalRounds", totalRounds);
        outState.putInt("currentRound", currentRound);
        outState.putString("player1Name", player1Name);
        outState.putString("player2Name", player2Name);
        outState.putInt("scoreP1", scoreP1);
        outState.putInt("scoreP2", scoreP2);
        outState.putInt("draws", draws);
        outState.putChar("symbolP1", symbolP1);
        outState.putChar("symbolP2", symbolP2);
        outState.putBoolean("isBlueP1", isBlueP1);
        outState.putInt("roundStarter", roundStarter);
        outState.putInt("currentTurn", currentTurn);
        outState.putBoolean("roundActive", roundActive);

        if (board != null) {
            int[] flat = new int[boardSize * boardSize];
            int idx = 0;
            for (int r = 0; r < boardSize; r++) {
                for (int c = 0; c < boardSize; c++) {
                    flat[idx++] = board[r][c];
                }
            }
            outState.putIntArray("board", flat);
        }
    }

    private void updatePlayerNameLabels() {
        if (symbolP1 != 0 && symbolP2 != 0) {
            tvPlayer1Name.setText(player1Name + " (" + symbolP1 + ")");
            tvPlayer2Name.setText(player2Name + " (" + symbolP2 + ")");
        } else {
            tvPlayer1Name.setText(player1Name);
            tvPlayer2Name.setText(player2Name);
        }
    }

    private void restoreRound(int[] flat) {
        board = new int[boardSize][boardSize];
        cellViews = new TextView[boardSize][boardSize];

        tvRound.setText(getString(R.string.round_label, currentRound, totalRounds));
        updatePlayerNameLabels();
        updateScoreLabels();
        buildBoardUi();
        updateTurnUi();

        if (flat != null && flat.length == boardSize * boardSize) {
            int idx = 0;
            for (int r = 0; r < boardSize; r++) {
                for (int c = 0; c < boardSize; c++) {
                    int val = flat[idx++];
                    board[r][c] = val;
                    if (val != 0) {
                        char s = (val == PLAYER_ONE) ? symbolP1 : symbolP2;
                        cellViews[r][c].setText(String.valueOf(s));
                        boolean isCellBlue = (val == PLAYER_ONE) == isBlueP1;
                        cellViews[r][c].setTextColor(ContextCompat.getColor(this,
                                isCellBlue ? R.color.player_blue_glow : R.color.player_red_glow));
                    }
                }
            }
        }
    }

    private void bindViews() {
        rootGame = findViewById(R.id.rootGame);
        tvRound = findViewById(R.id.tvRound);
        tvTurn = findViewById(R.id.tvTurn);
        tvPlayer1Name = findViewById(R.id.tvPlayer1Name);
        tvPlayer1Score = findViewById(R.id.tvPlayer1Score);
        tvPlayer2Name = findViewById(R.id.tvPlayer2Name);
        tvPlayer2Score = findViewById(R.id.tvPlayer2Score);
        cardPlayer1 = findViewById(R.id.cardPlayer1);
        cardPlayer2 = findViewById(R.id.cardPlayer2);
        dotPlayer1 = findViewById(R.id.dotPlayer1);
        dotPlayer2 = findViewById(R.id.dotPlayer2);
        gridBoard = findViewById(R.id.gridBoard);
        overlayRoundEnd = findViewById(R.id.overlayRoundEnd);
        tvRoundResult = findViewById(R.id.tvRoundResult);
        btnNextRound = findViewById(R.id.btnNextRound);
        btnBackToMenu = findViewById(R.id.btnBackToMenu);
        btnGiveUp = findViewById(R.id.btnGiveUp);
        btnQuitRoundOverlay = findViewById(R.id.btnQuitRoundOverlay);
    }

    private void showGiveUpDialog() {
        String activePlayer = (currentTurn == PLAYER_ONE) ? player1Name : player2Name;
        new AlertDialog.Builder(this)
                .setTitle(R.string.give_up_title)
                .setMessage(getString(R.string.give_up_confirm_msg, activePlayer))
                .setPositiveButton(R.string.yes_give_up, (dialog, which) -> {
                    // Active player surrenders -> Opponent player gets match win
                    if (currentTurn == PLAYER_ONE) {
                        scoreP2 = Math.max(scoreP2, scoreP1 + 1);
                    } else {
                        scoreP1 = Math.max(scoreP1, scoreP2 + 1);
                    }
                    goToResult();
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void tintDot(View dot, boolean blue) {
        dot.setBackgroundResource(R.drawable.oval_dot);
        dot.getBackground().setTint(ContextCompat.getColor(this,
                blue ? R.color.player_blue : R.color.player_red));
    }

    private void startNewRound() {
        board = new int[boardSize][boardSize];
        cellViews = new TextView[boardSize][boardSize];

        boolean p1GetsCross = random.nextBoolean();
        symbolP1 = p1GetsCross ? 'X' : 'O';
        symbolP2 = p1GetsCross ? 'O' : 'X';

        currentTurn = roundStarter;
        roundActive = true;

        tvRound.setText(getString(R.string.round_label, currentRound, totalRounds));
        updatePlayerNameLabels();
        updateScoreLabels();
        buildBoardUi();
        updateTurnUi();
    }

    private void buildBoardUi() {
        gridBoard.removeAllViews();
        gridBoard.setRowCount(boardSize);
        gridBoard.setColumnCount(boardSize);

        int cellMargin = (int) (4 * getResources().getDisplayMetrics().density);

        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                TextView cell = new TextView(this);
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(boardSize == 3 ? 34 : boardSize == 4 ? 26 : 20);
                cell.setTextColor(Color.WHITE);
                cell.setBackgroundResource(R.drawable.bg_cell_selector);

                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = 0;
                lp.rowSpec = GridLayout.spec(r, 1f);
                lp.columnSpec = GridLayout.spec(c, 1f);
                lp.setMargins(cellMargin, cellMargin, cellMargin, cellMargin);
                cell.setLayoutParams(lp);

                final int row = r, col = c;
                cell.setOnClickListener(v -> onCellClicked(row, col));

                gridBoard.addView(cell);
                cellViews[r][c] = cell;
            }
        }
    }

    private void onCellClicked(int row, int col) {
        if (!roundActive) return;
        if (board[row][col] != 0) return;

        board[row][col] = currentTurn;
        char symbol = (currentTurn == PLAYER_ONE) ? symbolP1 : symbolP2;
        cellViews[row][col].setText(String.valueOf(symbol));
        cellViews[row][col].setTextColor(ContextCompat.getColor(this,
                isCurrentTurnBlue() ? R.color.player_blue_glow : R.color.player_red_glow));
        cellViews[row][col].startAnimation(AnimationUtils.loadAnimation(this, R.anim.pop_in));
        soundManager.playTap();

        int[][] winningLine = findWinningLine(row, col);
        if (winningLine != null) {
            handleRoundWin(currentTurn, winningLine);
            return;
        }

        if (isBoardFull()) {
            handleRoundDraw();
            return;
        }

        currentTurn = (currentTurn == PLAYER_ONE) ? PLAYER_TWO : PLAYER_ONE;
        updateTurnUi();
    }

    private boolean isCurrentTurnBlue() {
        return (currentTurn == PLAYER_ONE) == isBlueP1;
    }

    private void updateTurnUi() {
        boolean turnIsBlue = isCurrentTurnBlue();
        String turnName = (currentTurn == PLAYER_ONE) ? player1Name : player2Name;
        tvTurn.setText(getString(R.string.turn_label, turnName));
        tvTurn.setTextColor(ContextCompat.getColor(this,
                turnIsBlue ? R.color.player_blue_glow : R.color.player_red_glow));

        boolean player1Active = (currentTurn == PLAYER_ONE);
        cardPlayer1.setBackgroundResource(player1Active
                ? (isBlueP1 ? R.drawable.bg_card_glow_blue : R.drawable.bg_card_glow_red)
                : R.drawable.bg_panel);
        cardPlayer2.setBackgroundResource(!player1Active
                ? (isBlueP1 ? R.drawable.bg_card_glow_red : R.drawable.bg_card_glow_blue)
                : R.drawable.bg_panel);

        // Smooth background color update depending on which player's turn it is
        int targetColor = ContextCompat.getColor(this,
                turnIsBlue ? R.color.player_blue_bg : R.color.player_red_bg);
        animateBackgroundColor(targetColor);
    }

    private void animateBackgroundColor(int targetColor) {
        if (rootGame == null) return;
        if (currentBgColor == 0) {
            rootGame.setBackgroundColor(targetColor);
            currentBgColor = targetColor;
            return;
        }
        if (currentBgColor == targetColor) return;

        ValueAnimator colorAnimation = ValueAnimator.ofObject(new ArgbEvaluator(), currentBgColor, targetColor);
        colorAnimation.setDuration(400);
        colorAnimation.addUpdateListener(animator -> {
            if (rootGame != null) {
                rootGame.setBackgroundColor((int) animator.getAnimatedValue());
            }
        });
        colorAnimation.start();
        currentBgColor = targetColor;
    }

    private void updateScoreLabels() {
        tvPlayer1Score.setText(String.valueOf(scoreP1));
        tvPlayer2Score.setText(String.valueOf(scoreP2));
    }

    private int[][] findWinningLine(int lastRow, int lastCol) {
        int player = board[lastRow][lastCol];

        // Row
        boolean rowWin = true;
        for (int c = 0; c < boardSize; c++) {
            if (board[lastRow][c] != player) { rowWin = false; break; }
        }
        if (rowWin) return lineCoords(true, lastRow, -1);

        // Column
        boolean colWin = true;
        for (int r = 0; r < boardSize; r++) {
            if (board[r][lastCol] != player) { colWin = false; break; }
        }
        if (colWin) return lineCoords(false, -1, lastCol);

        // Main diagonal
        if (lastRow == lastCol) {
            boolean diagWin = true;
            for (int i = 0; i < boardSize; i++) {
                if (board[i][i] != player) { diagWin = false; break; }
            }
            if (diagWin) return diagonalCoords(true);
        }

        // Anti-diagonal
        if (lastRow + lastCol == boardSize - 1) {
            boolean antiWin = true;
            for (int i = 0; i < boardSize; i++) {
                if (board[i][boardSize - 1 - i] != player) { antiWin = false; break; }
            }
            if (antiWin) return diagonalCoords(false);
        }

        return null;
    }

    private int[][] lineCoords(boolean isRow, int fixedIndex, int fixedCol) {
        int[][] coords = new int[boardSize][2];
        for (int i = 0; i < boardSize; i++) {
            coords[i][0] = isRow ? fixedIndex : i;
            coords[i][1] = isRow ? i : fixedCol;
        }
        return coords;
    }

    private int[][] diagonalCoords(boolean main) {
        int[][] coords = new int[boardSize][2];
        for (int i = 0; i < boardSize; i++) {
            coords[i][0] = i;
            coords[i][1] = main ? i : (boardSize - 1 - i);
        }
        return coords;
    }

    private boolean isBoardFull() {
        for (int[] row : board) {
            for (int v : row) {
                if (v == 0) return false;
            }
        }
        return true;
    }

    private void handleRoundWin(int winner, int[][] winningLine) {
        roundActive = false;
        for (int[] rc : winningLine) {
            cellViews[rc[0]][rc[1]].setBackgroundResource(R.drawable.bg_cell_win);
        }
        soundManager.playWin();

        String winnerName;
        if (winner == PLAYER_ONE) {
            scoreP1++;
            winnerName = player1Name;
        } else {
            scoreP2++;
            winnerName = player2Name;
        }
        updateScoreLabels();

        if (currentRound >= totalRounds) {
            // Final round of the match: Direct transition to Celebration Winner Screen! No overlay prompt.
            gridBoard.postDelayed(this::goToResult, 1000);
        } else {
            // Multi-round match with remaining rounds: Show overlay with Next Round & Quit options
            tvRoundResult.setText(getString(R.string.wins_round, winnerName));
            btnNextRound.setText(R.string.next_round);
            overlayRoundEnd.setVisibility(View.VISIBLE);
            overlayRoundEnd.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pop_in));
        }
    }

    private void handleRoundDraw() {
        roundActive = false;
        draws++;
        soundManager.playDraw();

        if (currentRound >= totalRounds) {
            // Final round of the match: Direct transition to Result Screen! No overlay prompt.
            gridBoard.postDelayed(this::goToResult, 1000);
        } else {
            // Multi-round match with remaining rounds: Show overlay with Next Round & Quit options
            tvRoundResult.setText(R.string.draw);
            btnNextRound.setText(R.string.next_round);
            overlayRoundEnd.setVisibility(View.VISIBLE);
            overlayRoundEnd.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pop_in));
        }
    }

    private void goToResult() {
        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra(ResultActivity.EXTRA_PLAYER1_NAME, player1Name);
        intent.putExtra(ResultActivity.EXTRA_PLAYER2_NAME, player2Name);
        intent.putExtra(ResultActivity.EXTRA_SCORE_P1, scoreP1);
        intent.putExtra(ResultActivity.EXTRA_SCORE_P2, scoreP2);
        startActivity(intent);
        finish();
    }

    private int getIntentExtraSafe(String key, int fallback) {
        return getIntent() != null ? getIntent().getIntExtra(key, fallback) : fallback;
    }

    private String getIntentStringSafe(String key, String fallback) {
        if (getIntent() == null) return fallback;
        String v = getIntent().getStringExtra(key);
        return (v == null || v.trim().isEmpty()) ? fallback : v;
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundManager != null) soundManager.release();
    }
}
