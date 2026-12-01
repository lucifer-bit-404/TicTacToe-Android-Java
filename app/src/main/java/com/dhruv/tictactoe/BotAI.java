package com.dhruv.tictactoe;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Offline AI opponent for 3x3, 4x4, and 5x5 Tic-Tac-Toe.
 *
 * Difficulty calibration (target human win rates over 10 rounds against attentive play):
 * - DIFFICULTY_EASY         (~70% human win rate / ~7 out of 10)
 * - DIFFICULTY_INTERMEDIATE (~40% human win rate / ~4 out of 10)
 * - DIFFICULTY_EXTREME      (~10-20% human win rate / ~1-2 out of 10)
 */
public class BotAI {

    public static final int DIFFICULTY_EASY = 0;
    public static final int DIFFICULTY_INTERMEDIATE = 1;
    public static final int DIFFICULTY_EXTREME = 2;

    private static final int EMPTY = 0;
    private static final int WIN_SCORE = 1_000_000;

    private final Random random;

    public BotAI() {
        this.random = new SecureRandom();
    }

    public BotAI(Random random) {
        this.random = random;
    }

    public static String getDifficultyLabel(int difficulty) {
        switch (difficulty) {
            case DIFFICULTY_INTERMEDIATE:
                return "Intermediate";
            case DIFFICULTY_EXTREME:
                return "Extreme";
            case DIFFICULTY_EASY:
            default:
                return "Easy";
        }
    }

    /**
     * Computes Human's match score for the Device High Score leaderboard (Bot mode only).
     * Rewards winning rounds, harder difficulties, larger boards, and winning the overall match.
     */
    public static int calculateMatchScore(int humanRoundsWon, int botRoundsWon, int difficulty, int boardSize) {
        if (humanRoundsWon <= 0) return 0;

        int perRoundBase;
        int matchWinBonus;
        switch (difficulty) {
            case DIFFICULTY_EXTREME:
                perRoundBase = 50;
                matchWinBonus = 100;
                break;
            case DIFFICULTY_INTERMEDIATE:
                perRoundBase = 25;
                matchWinBonus = 50;
                break;
            case DIFFICULTY_EASY:
            default:
                perRoundBase = 10;
                matchWinBonus = 20;
                break;
        }

        int boardBonus = (boardSize == 5) ? 10 : (boardSize == 4 ? 5 : 0);
        int total = humanRoundsWon * (perRoundBase + boardBonus);
        if (humanRoundsWon > botRoundsWon) {
            total += matchWinBonus;
        }
        return total;
    }

    /**
     * Chooses the next cell [row, col] for botPlayer on the given board.
     */
    public int[] chooseMove(int[][] board, int boardSize, int botPlayer, int humanPlayer, int difficulty) {
        List<int[]> emptyCells = getEmptyCells(board, boardSize);
        if (emptyCells.isEmpty()) return null;
        if (emptyCells.size() == 1) return emptyCells.get(0);

        int[] immediateWin = findImmediateWinningMove(board, boardSize, botPlayer);
        int[] immediateBlock = findImmediateWinningMove(board, boardSize, humanPlayer);

        if (difficulty == DIFFICULTY_EASY) {
            return chooseEasyMove(boardSize, emptyCells, immediateWin, immediateBlock);
        } else if (difficulty == DIFFICULTY_INTERMEDIATE) {
            return chooseIntermediateMove(board, boardSize, botPlayer, humanPlayer, emptyCells, immediateWin, immediateBlock);
        } else {
            return chooseExtremeMove(board, boardSize, botPlayer, humanPlayer, emptyCells, immediateWin, immediateBlock);
        }
    }

    private int[] chooseEasyMove(int boardSize, List<int[]> emptyCells, int[] immediateWin, int[] immediateBlock) {
        // Easy: ~70% human win rate across 3x3, 4x4, 5x5.
        int winChance = (boardSize == 3) ? 30 : 35;
        int blockChance = (boardSize == 3) ? 22 : 5;
        if (immediateWin != null && random.nextInt(100) < winChance) {
            return immediateWin;
        }
        if (immediateBlock != null && random.nextInt(100) < blockChance) {
            return immediateBlock;
        }
        return emptyCells.get(random.nextInt(emptyCells.size()));
    }

    private int[] chooseIntermediateMove(
            int[][] board, int boardSize, int botPlayer, int humanPlayer,
            List<int[]> emptyCells, int[] immediateWin, int[] immediateBlock) {
        // Intermediate: ~40% human win rate across 3x3, 4x4, 5x5.
        int winChance = 90;
        int blockChance = (boardSize == 3) ? 62 : (boardSize == 4 ? 38 : 22);
        int smartChance = (boardSize == 3) ? 45 : (boardSize == 4 ? 35 : 15);

        if (immediateWin != null && random.nextInt(100) < winChance) {
            return immediateWin;
        }
        if (immediateBlock != null && random.nextInt(100) < blockChance) {
            return immediateBlock;
        }

        if (random.nextInt(100) < smartChance) {
            List<ScoredMove> ranked = rankMoves(board, boardSize, botPlayer, humanPlayer, emptyCells);
            return pickRandomTopTie(ranked);
        }

        return emptyCells.get(random.nextInt(emptyCells.size()));
    }

    private int[] chooseExtremeMove(
            int[][] board, int boardSize, int botPlayer, int humanPlayer,
            List<int[]> emptyCells, int[] immediateWin, int[] immediateBlock) {
        // Extreme: ~10-20% human win rate (1-2 out of 10 rounds).
        int blockChance = (boardSize == 3) ? 95 : (boardSize == 4 ? 66 : 45);
        int slipChance = (boardSize == 3) ? 18 : (boardSize == 4 ? 32 : 55);

        if (immediateWin != null) {
            return immediateWin;
        }
        if (immediateBlock != null && random.nextInt(100) < blockChance) {
            return immediateBlock;
        }

        List<ScoredMove> ranked = rankMoves(board, boardSize, botPlayer, humanPlayer, emptyCells);
        if (ranked.size() >= 2 && random.nextInt(100) < slipChance) {
            int bestScore = ranked.get(0).score;
            for (int i = 1; i < ranked.size(); i++) {
                if (ranked.get(i).score < bestScore) {
                    return new int[]{ranked.get(i).row, ranked.get(i).col};
                }
            }
        }
        return pickRandomTopTie(ranked);
    }

    private int[] pickRandomTopTie(List<ScoredMove> ranked) {
        int bestScore = ranked.get(0).score;
        int tieCount = 0;
        for (ScoredMove m : ranked) {
            if (m.score == bestScore) tieCount++;
            else break;
        }
        ScoredMove chosen = ranked.get(random.nextInt(tieCount));
        return new int[]{chosen.row, chosen.col};
    }

    private List<ScoredMove> rankMoves(
            int[][] board, int boardSize, int botPlayer, int humanPlayer, List<int[]> emptyCells) {
        int maxDepth = getSearchDepth(boardSize, emptyCells.size());
        List<int[]> candidates = selectCandidateCells(board, boardSize, emptyCells);

        List<ScoredMove> scored = new ArrayList<>(candidates.size());
        for (int[] cell : candidates) {
            board[cell[0]][cell[1]] = botPlayer;
            int score;
            if (hasWon(board, boardSize, botPlayer)) {
                score = WIN_SCORE;
            } else {
                score = minimax(board, boardSize, maxDepth - 1, false,
                        Integer.MIN_VALUE / 2, Integer.MAX_VALUE / 2, botPlayer, humanPlayer, 1);
            }
            board[cell[0]][cell[1]] = EMPTY;
            scored.add(new ScoredMove(cell[0], cell[1], score));
        }

        Collections.sort(scored, (a, b) -> Integer.compare(b.score, a.score));
        return scored;
    }

    private int getSearchDepth(int boardSize, int emptyCount) {
        if (boardSize == 3) return emptyCount;
        if (boardSize == 4) return emptyCount <= 7 ? emptyCount : 3;
        return emptyCount <= 5 ? emptyCount : 2;
    }

    private List<int[]> selectCandidateCells(int[][] board, int boardSize, List<int[]> emptyCells) {
        // On 3x3 or late game, inspect all empty cells.
        if (boardSize == 3 || emptyCells.size() <= 10) {
            return emptyCells;
        }
        // On 4x4/5x5 early game, prioritize center and cells adjacent to existing marks for speed & focus.
        List<int[]> near = new ArrayList<>();
        int mid = boardSize / 2;
        for (int[] cell : emptyCells) {
            int r = cell[0], c = cell[1];
            if ((Math.abs(r - mid) <= 1 && Math.abs(c - mid) <= 1) || hasAdjacentMark(board, boardSize, r, c)) {
                near.add(cell);
            }
        }
        return near.isEmpty() ? emptyCells : near;
    }

    private boolean hasAdjacentMark(int[][] board, int boardSize, int r, int c) {
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int nr = r + dr, nc = c + dc;
                if (nr >= 0 && nr < boardSize && nc >= 0 && nc < boardSize && board[nr][nc] != EMPTY) {
                    return true;
                }
            }
        }
        return false;
    }

    private int minimax(
            int[][] board, int boardSize, int depth, boolean isMaximizing,
            int alpha, int beta, int botPlayer, int humanPlayer, int ply) {
        if (hasWon(board, boardSize, botPlayer)) return WIN_SCORE - ply;
        if (hasWon(board, boardSize, humanPlayer)) return -WIN_SCORE + ply;

        List<int[]> empty = getEmptyCells(board, boardSize);
        if (empty.isEmpty()) return 0;
        if (depth <= 0) {
            return evaluateBoard(board, boardSize, botPlayer, humanPlayer);
        }

        List<int[]> candidates = selectCandidateCells(board, boardSize, empty);
        if (isMaximizing) {
            int best = Integer.MIN_VALUE / 2;
            for (int[] cell : candidates) {
                board[cell[0]][cell[1]] = botPlayer;
                int val = minimax(board, boardSize, depth - 1, false, alpha, beta, botPlayer, humanPlayer, ply + 1);
                board[cell[0]][cell[1]] = EMPTY;
                if (val > best) best = val;
                if (best > alpha) alpha = best;
                if (beta <= alpha) break;
            }
            return best;
        } else {
            int best = Integer.MAX_VALUE / 2;
            for (int[] cell : candidates) {
                board[cell[0]][cell[1]] = humanPlayer;
                int val = minimax(board, boardSize, depth - 1, true, alpha, beta, botPlayer, humanPlayer, ply + 1);
                board[cell[0]][cell[1]] = EMPTY;
                if (val < best) best = val;
                if (best < beta) beta = best;
                if (beta <= alpha) break;
            }
            return best;
        }
    }

    private int evaluateBoard(int[][] board, int boardSize, int botPlayer, int humanPlayer) {
        int score = 0;

        // Rows
        for (int r = 0; r < boardSize; r++) {
            score += evaluateLine(board, boardSize, r, 0, 0, 1, botPlayer, humanPlayer);
        }
        // Columns
        for (int c = 0; c < boardSize; c++) {
            score += evaluateLine(board, boardSize, 0, c, 1, 0, botPlayer, humanPlayer);
        }
        // Main diagonal
        score += evaluateLine(board, boardSize, 0, 0, 1, 1, botPlayer, humanPlayer);
        // Anti-diagonal
        score += evaluateLine(board, boardSize, 0, boardSize - 1, 1, -1, botPlayer, humanPlayer);

        // Slight center preference
        int mid = boardSize / 2;
        if (board[mid][mid] == botPlayer) score += 4;
        else if (board[mid][mid] == humanPlayer) score -= 4;

        return score;
    }

    private int evaluateLine(
            int[][] board, int boardSize, int startR, int startC, int dr, int dc,
            int botPlayer, int humanPlayer) {
        int botCount = 0;
        int humanCount = 0;
        for (int i = 0; i < boardSize; i++) {
            int val = board[startR + i * dr][startC + i * dc];
            if (val == botPlayer) botCount++;
            else if (val == humanPlayer) humanCount++;
        }

        if (botCount > 0 && humanCount > 0) return 0; // Contested line
        if (botCount == 0 && humanCount == 0) return 0;

        if (botCount > 0) {
            return weightForCount(botCount, boardSize);
        } else {
            // Slightly higher penalty for opponent threats so bot prioritizes defense
            return -((int) (weightForCount(humanCount, boardSize) * 1.2));
        }
    }

    private int weightForCount(int count, int boardSize) {
        if (count >= boardSize) return WIN_SCORE;
        int val = 1;
        for (int i = 0; i < count; i++) {
            val *= 10;
        }
        return val;
    }

    private int[] findImmediateWinningMove(int[][] board, int boardSize, int player) {
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                if (board[r][c] == EMPTY) {
                    board[r][c] = player;
                    boolean wins = hasWon(board, boardSize, player);
                    board[r][c] = EMPTY;
                    if (wins) return new int[]{r, c};
                }
            }
        }
        return null;
    }

    public static boolean hasWon(int[][] board, int boardSize, int player) {
        for (int r = 0; r < boardSize; r++) {
            boolean win = true;
            for (int c = 0; c < boardSize; c++) {
                if (board[r][c] != player) { win = false; break; }
            }
            if (win) return true;
        }
        for (int c = 0; c < boardSize; c++) {
            boolean win = true;
            for (int r = 0; r < boardSize; r++) {
                if (board[r][c] != player) { win = false; break; }
            }
            if (win) return true;
        }
        boolean mainDiag = true;
        boolean antiDiag = true;
        for (int i = 0; i < boardSize; i++) {
            if (board[i][i] != player) mainDiag = false;
            if (board[i][boardSize - 1 - i] != player) antiDiag = false;
        }
        return mainDiag || antiDiag;
    }

    private List<int[]> getEmptyCells(int[][] board, int boardSize) {
        List<int[]> empty = new ArrayList<>();
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                if (board[r][c] == EMPTY) empty.add(new int[]{r, c});
            }
        }
        return empty;
    }

    private static final class ScoredMove {
        final int row;
        final int col;
        final int score;

        ScoredMove(int row, int col, int score) {
            this.row = row;
            this.col = col;
            this.score = score;
        }
    }
}
