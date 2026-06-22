package com.einkcaro.gomoku;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Core caro / gomoku rules. The board stores 0 = empty, 1 = X, 2 = O.
 * X always moves first.
 */
public class GameLogic {

    public static final int EMPTY = 0;
    public static final int X = 1;
    public static final int O = 2;

    public final int size;
    public final int[][] board;

    /** When true a run of exactly 5 blocked on both ends does not win (Vietnamese "chặn 2 đầu"). */
    public boolean blockedEndsRule = false;

    private int current = X;          // whose turn it is
    private int winner = EMPTY;       // EMPTY until someone wins
    private boolean finished = false; // true when win or draw
    private int moveCount = 0;

    public int lastR = -1, lastC = -1;

    private final Deque<int[]> history = new ArrayDeque<>(); // {r, c, player}

    public GameLogic(int size) {
        this.size = size;
        this.board = new int[size][size];
    }

    public int current() { return current; }
    public int winner() { return winner; }
    public boolean finished() { return finished; }
    public boolean isDraw() { return finished && winner == EMPTY; }
    public boolean isEmpty() { return moveCount == 0; }
    public boolean canUndo() { return !history.isEmpty(); }

    public boolean inBounds(int r, int c) {
        return r >= 0 && r < size && c >= 0 && c < size;
    }

    /** Place a stone for the current player. Returns true on success. */
    public boolean play(int r, int c) {
        if (finished || !inBounds(r, c) || board[r][c] != EMPTY) return false;
        int p = current;
        board[r][c] = p;
        history.push(new int[]{r, c, p});
        lastR = r; lastC = c;
        moveCount++;

        if (winsAt(r, c, p)) {
            winner = p;
            finished = true;
        } else if (moveCount == size * size) {
            finished = true; // draw, board full
        } else {
            current = (p == X) ? O : X;
        }
        return true;
    }

    /** Undo a single move. */
    public boolean undo() {
        if (history.isEmpty()) return false;
        int[] m = history.pop();
        board[m[0]][m[1]] = EMPTY;
        moveCount--;
        finished = false;
        winner = EMPTY;
        current = m[2];
        if (!history.isEmpty()) {
            int[] prev = history.peek();
            lastR = prev[0]; lastC = prev[1];
        } else {
            lastR = -1; lastC = -1;
        }
        return true;
    }

    public void reset() {
        for (int[] row : board) java.util.Arrays.fill(row, EMPTY);
        history.clear();
        current = X;
        winner = EMPTY;
        finished = false;
        moveCount = 0;
        lastR = lastC = -1;
    }

    private static final int[][] DIRS = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};

    /** Does placing player p at (r,c) form a winning line under the active rule? */
    public boolean winsAt(int r, int c, int p) {
        for (int[] d : DIRS) {
            int dr = d[0], dc = d[1];
            int count = 1;
            // forward
            int fr = r + dr, fc = c + dc;
            while (inBounds(fr, fc) && board[fr][fc] == p) { count++; fr += dr; fc += dc; }
            // backward
            int br = r - dr, bc = c - dc;
            while (inBounds(br, bc) && board[br][bc] == p) { count++; br -= dr; bc -= dc; }

            if (count >= 5) {
                if (blockedEndsRule && count == 5) {
                    boolean frontBlocked = !inBounds(fr, fc) || board[fr][fc] != EMPTY;
                    boolean backBlocked = !inBounds(br, bc) || board[br][bc] != EMPTY;
                    if (frontBlocked && backBlocked) continue; // blocked both ends -> not a win
                }
                return true;
            }
        }
        return false;
    }
}
