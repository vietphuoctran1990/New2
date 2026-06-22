package com.einkcaro.gomoku;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Renders the caro board and stones. Pure black-on-white, no animations:
 * designed to look crisp on a 7.8" e-ink panel. Stones are drawn as X and O
 * so they stay distinguishable without colour.
 */
public class GomokuView extends View {

    public interface OnCellTouchListener {
        void onCellTouched(int row, int col);
    }

    private GameLogic game;
    private OnCellTouchListener listener;
    private boolean inputEnabled = true;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stonePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lastPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float cell;       // distance between grid lines
    private float originX, originY;
    private int boardPx;      // size of the drawn board in pixels

    public GomokuView(Context c) { super(c); init(); }
    public GomokuView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        setBackgroundColor(Color.WHITE);

        gridPaint.setColor(Color.BLACK);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(2f);

        stonePaint.setColor(Color.BLACK);
        stonePaint.setStyle(Paint.Style.STROKE);
        stonePaint.setStrokeCap(Paint.Cap.ROUND);

        dotPaint.setColor(Color.BLACK);
        dotPaint.setStyle(Paint.Style.FILL);

        lastPaint.setColor(Color.BLACK);
        lastPaint.setStyle(Paint.Style.STROKE);
        lastPaint.setStrokeWidth(3f);
    }

    public void setGame(GameLogic g) { this.game = g; requestLayout(); invalidate(); }
    public void setOnCellTouchListener(OnCellTouchListener l) { this.listener = l; }
    public void setInputEnabled(boolean e) { this.inputEnabled = e; }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int s = Math.min(w, h);
        setMeasuredDimension(s, s); // keep the board square
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        computeMetrics(Math.min(w, h));
    }

    private void computeMetrics(int s) {
        if (game == null) return;
        float margin = s * 0.04f;
        boardPx = (int) (s - 2 * margin);
        cell = boardPx / (float) (game.size - 1);
        originX = margin;
        originY = margin;

        stonePaint.setStrokeWidth(Math.max(3f, cell * 0.12f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (game == null) return;
        if (cell <= 0) computeMetrics(Math.min(getWidth(), getHeight()));

        int n = game.size;

        // Grid lines.
        for (int i = 0; i < n; i++) {
            float p = originX + i * cell;
            canvas.drawLine(originX, originY + i * cell,
                    originX + (n - 1) * cell, originY + i * cell, gridPaint);
            canvas.drawLine(p, originY,
                    p, originY + (n - 1) * cell, gridPaint);
        }

        // Star points (purely decorative, helps orientation like a real board).
        drawStar(canvas, n, 3, 3);
        drawStar(canvas, n, 3, n - 4);
        drawStar(canvas, n, n - 4, 3);
        drawStar(canvas, n, n - 4, n - 4);
        drawStar(canvas, n, n / 2, n / 2);

        // Stones.
        float r = cell * 0.38f;
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                int v = game.board[row][col];
                if (v == GameLogic.EMPTY) continue;
                float cx = originX + col * cell;
                float cy = originY + row * cell;
                if (v == GameLogic.X) {
                    canvas.drawLine(cx - r, cy - r, cx + r, cy + r, stonePaint);
                    canvas.drawLine(cx + r, cy - r, cx - r, cy + r, stonePaint);
                } else {
                    canvas.drawCircle(cx, cy, r, stonePaint);
                }
            }
        }

        // Mark the last move with a small square outline.
        if (game.lastR >= 0) {
            float cx = originX + game.lastC * cell;
            float cy = originY + game.lastR * cell;
            float h = r * 1.35f;
            canvas.drawRect(cx - h, cy - h, cx + h, cy + h, lastPaint);
        }
    }

    private void drawStar(Canvas canvas, int n, int row, int col) {
        if (n < 9) return;
        float cx = originX + col * cell;
        float cy = originY + row * cell;
        canvas.drawCircle(cx, cy, Math.max(3f, cell * 0.06f), dotPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!inputEnabled || game == null || listener == null) return false;
        if (event.getAction() != MotionEvent.ACTION_DOWN) return true;

        float x = event.getX(), y = event.getY();
        int col = Math.round((x - originX) / cell);
        int row = Math.round((y - originY) / cell);
        if (game.inBounds(row, col)) {
            listener.onCellTouched(row, col);
        }
        return true;
    }
}
