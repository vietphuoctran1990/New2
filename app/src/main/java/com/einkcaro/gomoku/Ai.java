package com.einkcaro.gomoku;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Heuristic gomoku AI with alpha-beta search.
 * Three difficulty levels control search depth and branching.
 */
public class Ai {

    public enum Level { EASY, MEDIUM, HARD }

    private static final long WIN = 100_000_000L;
    private static final int[][] DIRS = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};

    private final int size;
    private final boolean blockedEndsRule;
    private final Random rnd = new Random();

    private int ai, opp;

    public Ai(int size, boolean blockedEndsRule) {
        this.size = size;
        this.blockedEndsRule = blockedEndsRule;
    }

    public int[] bestMove(int[][] src, int aiPlayer, Level level) {
        this.ai = aiPlayer;
        this.opp = (aiPlayer == GameLogic.X) ? GameLogic.O : GameLogic.X;

        int[][] b = copy(src);

        // Opening: take (near) the centre.
        if (isEmpty(b)) {
            int m = size / 2;
            return new int[]{m, m};
        }

        List<int[]> cands = candidates(b);

        // 1) Win immediately if possible.
        for (int[] c : cands) {
            b[c[0]][c[1]] = ai;
            boolean w = checkWin(b, c[0], c[1], ai);
            b[c[0]][c[1]] = GameLogic.EMPTY;
            if (w) return c;
        }
        // 2) Block an immediate opponent win.
        for (int[] c : cands) {
            b[c[0]][c[1]] = opp;
            boolean w = checkWin(b, c[0], c[1], opp);
            b[c[0]][c[1]] = GameLogic.EMPTY;
            if (w) return c;
        }

        int depth, k;
        switch (level) {
            case EASY:   depth = 1; k = 6;  break;
            case HARD:   depth = 4; k = 8;  break;
            case MEDIUM:
            default:     depth = 2; k = 12; break;
        }

        List<int[]> ordered = orderMoves(b, cands, ai, k);

        if (level == Level.EASY) {
            // Pick randomly among a few of the best moves to feel less robotic.
            int top = Math.min(3, ordered.size());
            return ordered.get(rnd.nextInt(top));
        }

        long bestScore = Long.MIN_VALUE;
        int[] best = ordered.get(0);
        long alpha = Long.MIN_VALUE, beta = Long.MAX_VALUE;
        for (int[] c : ordered) {
            b[c[0]][c[1]] = ai;
            long sc;
            if (checkWin(b, c[0], c[1], ai)) {
                sc = WIN + depth;
            } else {
                sc = search(b, depth - 1, opp, alpha, beta);
            }
            b[c[0]][c[1]] = GameLogic.EMPTY;
            if (sc > bestScore) {
                bestScore = sc;
                best = c;
            }
            if (sc > alpha) alpha = sc;
        }
        return best;
    }

    private long search(int[][] b, int depth, int mover, long alpha, long beta) {
        if (depth == 0) return evaluateBoard(b);

        List<int[]> cands = candidates(b);
        if (cands.isEmpty()) return evaluateBoard(b);
        int k = (depth >= 3) ? 8 : 10;
        List<int[]> ordered = orderMoves(b, cands, mover, k);

        int next = (mover == ai) ? opp : ai;

        if (mover == ai) {
            long best = Long.MIN_VALUE;
            for (int[] c : ordered) {
                b[c[0]][c[1]] = ai;
                long sc = checkWin(b, c[0], c[1], ai)
                        ? WIN + depth
                        : search(b, depth - 1, next, alpha, beta);
                b[c[0]][c[1]] = GameLogic.EMPTY;
                if (sc > best) best = sc;
                if (best > alpha) alpha = best;
                if (alpha >= beta) break;
            }
            return best;
        } else {
            long best = Long.MAX_VALUE;
            for (int[] c : ordered) {
                b[c[0]][c[1]] = opp;
                long sc = checkWin(b, c[0], c[1], opp)
                        ? -(WIN + depth)
                        : search(b, depth - 1, next, alpha, beta);
                b[c[0]][c[1]] = GameLogic.EMPTY;
                if (sc < best) best = sc;
                if (best < beta) beta = best;
                if (alpha >= beta) break;
            }
            return best;
        }
    }

    /** Order candidate moves by a one-ply evaluation; keep the best k. */
    private List<int[]> orderMoves(int[][] b, List<int[]> cands, int mover, int k) {
        final boolean maxForAi = (mover == ai);
        List<long[]> scored = new ArrayList<>(cands.size()); // {score, r, c}
        for (int[] c : cands) {
            b[c[0]][c[1]] = mover;
            long sc = evaluateBoard(b);
            b[c[0]][c[1]] = GameLogic.EMPTY;
            scored.add(new long[]{sc, c[0], c[1]});
        }
        Collections.sort(scored, new Comparator<long[]>() {
            @Override public int compare(long[] a, long[] b2) {
                return maxForAi ? Long.compare(b2[0], a[0]) : Long.compare(a[0], b2[0]);
            }
        });
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < Math.min(k, scored.size()); i++) {
            out.add(new int[]{(int) scored.get(i)[1], (int) scored.get(i)[2]});
        }
        return out;
    }

    /** Empty cells within distance 2 of an existing stone. */
    private List<int[]> candidates(int[][] b) {
        List<int[]> list = new ArrayList<>();
        boolean[][] mark = new boolean[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (b[r][c] == GameLogic.EMPTY) continue;
                for (int dr = -2; dr <= 2; dr++) {
                    for (int dc = -2; dc <= 2; dc++) {
                        int nr = r + dr, nc = c + dc;
                        if (nr < 0 || nc < 0 || nr >= size || nc >= size) continue;
                        if (b[nr][nc] == GameLogic.EMPTY && !mark[nr][nc]) {
                            mark[nr][nc] = true;
                            list.add(new int[]{nr, nc});
                        }
                    }
                }
            }
        }
        return list;
    }

    private long evaluateBoard(int[][] b) {
        return scoreFor(b, ai) - (scoreFor(b, opp) * 11 / 10);
    }

    private long scoreFor(int[][] b, int p) {
        long s = 0;
        for (int[] d : DIRS) s += scanDir(b, p, d[0], d[1]);
        return s;
    }

    private long scanDir(int[][] b, int p, int dr, int dc) {
        long s = 0;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (b[r][c] != p) continue;
                int pr = r - dr, pc = c - dc;
                if (in(pr, pc) && b[pr][pc] == p) continue; // not the start of a run
                int len = 0, rr = r, cc = c;
                while (in(rr, cc) && b[rr][cc] == p) { len++; rr += dr; cc += dc; }
                boolean openBack = in(pr, pc) && b[pr][pc] == GameLogic.EMPTY;
                boolean openFront = in(rr, cc) && b[rr][cc] == GameLogic.EMPTY;
                int open = (openBack ? 1 : 0) + (openFront ? 1 : 0);
                s += scoreRun(len, open);
            }
        }
        return s;
    }

    private static long scoreRun(int len, int open) {
        if (len >= 5) return 10_000_000L;
        switch (len) {
            case 4: return open == 2 ? 1_000_000L : (open == 1 ? 100_000L : 0L);
            case 3: return open == 2 ? 50_000L : (open == 1 ? 1_000L : 0L);
            case 2: return open == 2 ? 500L : (open == 1 ? 100L : 0L);
            case 1: return open == 2 ? 50L : (open == 1 ? 10L : 0L);
            default: return 0L;
        }
    }

    private boolean checkWin(int[][] b, int r, int c, int p) {
        for (int[] d : DIRS) {
            int dr = d[0], dc = d[1];
            int count = 1;
            int fr = r + dr, fc = c + dc;
            while (in(fr, fc) && b[fr][fc] == p) { count++; fr += dr; fc += dc; }
            int br = r - dr, bc = c - dc;
            while (in(br, bc) && b[br][bc] == p) { count++; br -= dr; bc -= dc; }
            if (count >= 5) {
                if (blockedEndsRule && count == 5) {
                    boolean fb = !in(fr, fc) || b[fr][fc] != GameLogic.EMPTY;
                    boolean bb = !in(br, bc) || b[br][bc] != GameLogic.EMPTY;
                    if (fb && bb) continue;
                }
                return true;
            }
        }
        return false;
    }

    private boolean in(int r, int c) { return r >= 0 && c >= 0 && r < size && c < size; }

    private boolean isEmpty(int[][] b) {
        for (int[] row : b) for (int v : row) if (v != GameLogic.EMPTY) return false;
        return true;
    }

    private int[][] copy(int[][] src) {
        int[][] b = new int[size][size];
        for (int i = 0; i < size; i++) System.arraycopy(src[i], 0, b[i], 0, size);
        return b;
    }
}
