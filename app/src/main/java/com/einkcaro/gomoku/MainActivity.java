package com.einkcaro.gomoku;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Caro / Gomoku for e-ink readers (e.g. Likebook Mars, Android 8, 7.8" screen).
 * UI is built in code, high-contrast black-on-white, no animations.
 */
public class MainActivity extends Activity implements GomokuView.OnCellTouchListener {

    private static final String PREFS = "caro_prefs";

    private GameLogic game;
    private GomokuView boardView;
    private TextView status;

    private boolean modeAi = true;      // true: vs computer, false: 2 players
    private boolean aiFirst = false;    // computer plays X (moves first)
    private int boardSize = 15;
    private boolean blockedEndsRule = false;
    private Ai.Level level = Ai.Level.MEDIUM;

    private int aiPlayer = GameLogic.O;
    private boolean aiBusy = false;

    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadPrefs();
        buildUi();
        newGame();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        // Top bar with action buttons.
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(pad(8), pad(8), pad(8), pad(4));

        bar.addView(makeButton(getString(R.string.new_game), new View.OnClickListener() {
            @Override public void onClick(View v) { newGame(); }
        }), weight(1));
        bar.addView(makeButton(getString(R.string.undo), new View.OnClickListener() {
            @Override public void onClick(View v) { onUndo(); }
        }), weight(1));
        bar.addView(makeButton(getString(R.string.menu), new View.OnClickListener() {
            @Override public void onClick(View v) { showOptions(); }
        }), weight(1));

        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Status line.
        status = new TextView(this);
        status.setTextColor(Color.BLACK);
        status.setTextSize(22f);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setGravity(Gravity.CENTER);
        status.setPadding(pad(8), pad(4), pad(8), pad(8));
        root.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Board, centred, takes the remaining space.
        boardView = new GomokuView(this);
        boardView.setOnCellTouchListener(this);
        LinearLayout boardWrap = new LinearLayout(this);
        boardWrap.setGravity(Gravity.CENTER);
        boardWrap.setBackgroundColor(Color.WHITE);
        boardWrap.addView(boardView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(boardWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private Button makeButton(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18f);
        b.setAllCaps(false);
        b.setTextColor(Color.BLACK);
        b.setBackgroundColor(Color.WHITE);
        // Visible border so it reads well on e-ink.
        b.setPadding(pad(6), pad(10), pad(6), pad(10));
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout.LayoutParams weight(float w) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
        lp.setMargins(pad(4), 0, pad(4), 0);
        return lp;
    }

    private int pad(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ---- Game flow ----

    private void newGame() {
        aiBusy = false;
        game = new GameLogic(boardSize);
        game.blockedEndsRule = blockedEndsRule;
        aiPlayer = aiFirst ? GameLogic.X : GameLogic.O;
        boardView.setGame(game);
        boardView.setInputEnabled(true);
        updateStatus();
        if (modeAi && aiFirst) {
            triggerAi();
        }
    }

    private void onUndo() {
        if (aiBusy || game == null) return;
        if (modeAi) {
            // Undo back to the human's turn (undo AI move + human move).
            game.undo();
            if (game.current() == aiPlayer && game.canUndo()) {
                game.undo();
            }
        } else {
            game.undo();
        }
        boardView.setInputEnabled(true);
        boardView.invalidate();
        updateStatus();
    }

    @Override
    public void onCellTouched(int row, int col) {
        if (aiBusy || game == null || game.finished()) return;
        if (modeAi && game.current() == aiPlayer) return; // not your turn

        if (!game.play(row, col)) return;
        boardView.invalidate();
        updateStatus();

        if (!game.finished() && modeAi && game.current() == aiPlayer) {
            triggerAi();
        }
    }

    private void triggerAi() {
        if (game.finished()) return;
        aiBusy = true;
        boardView.setInputEnabled(false);
        status.setText(R.string.ai_thinking);

        final int[][] snapshot = copyBoard();
        final int who = aiPlayer;
        final Ai.Level lvl = level;
        final boolean rule = blockedEndsRule;
        final int sz = boardSize;

        new Thread(new Runnable() {
            @Override public void run() {
                Ai ai = new Ai(sz, rule);
                final int[] move = ai.bestMove(snapshot, who, lvl);
                ui.post(new Runnable() {
                    @Override public void run() {
                        aiBusy = false;
                        boardView.setInputEnabled(true);
                        if (move != null && game != null && !game.finished()) {
                            game.play(move[0], move[1]);
                            boardView.invalidate();
                        }
                        updateStatus();
                    }
                });
            }
        }).start();
    }

    private int[][] copyBoard() {
        int[][] b = new int[boardSize][boardSize];
        for (int i = 0; i < boardSize; i++)
            System.arraycopy(game.board[i], 0, b[i], 0, boardSize);
        return b;
    }

    private void updateStatus() {
        if (game == null) return;
        if (game.finished()) {
            if (game.isDraw()) {
                status.setText(R.string.draw);
            } else {
                status.setText(game.winner() == GameLogic.X ? R.string.win_x : R.string.win_o);
            }
            return;
        }
        status.setText(game.current() == GameLogic.X ? R.string.turn_x : R.string.turn_o);
    }

    // ---- Options ----

    private void showOptions() {
        final String[] items = {
                getString(R.string.opt_mode),
                getString(R.string.opt_level),
                getString(R.string.opt_first),
                getString(R.string.opt_size),
                getString(R.string.opt_rule)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.menu)
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0: chooseMode(); break;
                        case 1: chooseLevel(); break;
                        case 2: chooseFirst(); break;
                        case 3: chooseSize(); break;
                        case 4: chooseRule(); break;
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void chooseMode() {
        String[] opts = {getString(R.string.opt_mode_ai), getString(R.string.opt_mode_pvp)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.opt_mode)
                .setSingleChoiceItems(opts, modeAi ? 0 : 1, (d, w) -> {
                    modeAi = (w == 0);
                    savePrefs();
                    d.dismiss();
                    newGame();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void chooseLevel() {
        String[] opts = {getString(R.string.lvl_easy), getString(R.string.lvl_medium), getString(R.string.lvl_hard)};
        int cur = level == Ai.Level.EASY ? 0 : (level == Ai.Level.MEDIUM ? 1 : 2);
        new AlertDialog.Builder(this)
                .setTitle(R.string.opt_level)
                .setSingleChoiceItems(opts, cur, (d, w) -> {
                    level = (w == 0) ? Ai.Level.EASY : (w == 1 ? Ai.Level.MEDIUM : Ai.Level.HARD);
                    savePrefs();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void chooseFirst() {
        String[] opts = {getString(R.string.first_human), getString(R.string.first_ai)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.opt_first)
                .setSingleChoiceItems(opts, aiFirst ? 1 : 0, (d, w) -> {
                    aiFirst = (w == 1);
                    savePrefs();
                    d.dismiss();
                    newGame();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void chooseSize() {
        final int[] sizes = {13, 15, 19};
        String[] opts = {"13 x 13", "15 x 15", "19 x 19"};
        int cur = boardSize == 13 ? 0 : (boardSize == 15 ? 1 : 2);
        new AlertDialog.Builder(this)
                .setTitle(R.string.opt_size)
                .setSingleChoiceItems(opts, cur, (d, w) -> {
                    boardSize = sizes[w];
                    savePrefs();
                    d.dismiss();
                    newGame();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void chooseRule() {
        String[] opts = {getString(R.string.rule_off), getString(R.string.rule_on)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.opt_rule)
                .setSingleChoiceItems(opts, blockedEndsRule ? 1 : 0, (d, w) -> {
                    blockedEndsRule = (w == 1);
                    if (game != null) game.blockedEndsRule = blockedEndsRule;
                    savePrefs();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ---- Persistence ----

    private void loadPrefs() {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        modeAi = p.getBoolean("modeAi", true);
        aiFirst = p.getBoolean("aiFirst", false);
        boardSize = p.getInt("boardSize", 15);
        blockedEndsRule = p.getBoolean("rule", false);
        level = Ai.Level.valueOf(p.getString("level", Ai.Level.MEDIUM.name()));
    }

    private void savePrefs() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("modeAi", modeAi)
                .putBoolean("aiFirst", aiFirst)
                .putInt("boardSize", boardSize)
                .putBoolean("rule", blockedEndsRule)
                .putString("level", level.name())
                .apply();
    }
}
