package com.example.tictactoe;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Custom view that draws the whole Tic-Tac-Toe board: grid, animated X/O
 * marks, a glowing winning line and a particle effect for the end state.
 */
public class GameBoardView extends View implements View.OnTouchListener {

    public interface GameListener {
        void onScoreUpdate();
    }

    private static final int[][] WIN = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}
    };

    // board values: 0 empty, 1 = X (player), 2 = O (computer)
    private final int[] board = new int[9];
    private final long[] placedTime = new long[9];
    private boolean over;
    private int[] winLine;
    private int playerWins, compWins, ties;
    private String status = "Your turn";
    private GameListener listener;

    private final Random rnd = new Random();
    private final List<Particle> particles = new ArrayList<>();
    private ValueAnimator renderLoop;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable computerRunnable = this::computerTurn;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint winPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boardBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();

    private static final int[] CONFETTI = {
            0xFFFFD54F, 0xFF29B6F6, 0xFFFF8A80,
            0xFFA5D6A7, 0xFFCE93D8, 0xFFF4F6FF
    };

    public GameBoardView(Context c, AttributeSet a) {
        super(c, a);
        setOnTouchListener(this);
        initPaints();
        startRenderLoop();
        resetGame();
    }

    // ------------------------------------------------------------- setup

    private void initPaints() {
        gridPaint.setColor(Color.parseColor("#2E4A7C"));
        gridPaint.setStrokeWidth(dp(5));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeCap(Paint.Cap.ROUND);

        markPaint.setStyle(Paint.Style.STROKE);
        markPaint.setStrokeCap(Paint.Cap.ROUND);
        markPaint.setStrokeWidth(dp(9));
        markPaint.setShadowLayer(dp(14), 0, 0, 0x55FFFFFF);

        winPaint.setColor(Color.parseColor("#FFD54F"));
        winPaint.setStyle(Paint.Style.STROKE);
        winPaint.setStrokeCap(Paint.Cap.ROUND);
        winPaint.setStrokeWidth(dp(12));
        winPaint.setShadowLayer(dp(24), 0, 0, 0xFFFFD54F);

        boardBgPaint.setColor(Color.parseColor("#16223F"));
        shardPaint.setStyle(Paint.Style.FILL);
    }

    private void startRenderLoop() {
        renderLoop = ValueAnimator.ofFloat(0f, 1f);
        renderLoop.setRepeatCount(ValueAnimator.INFINITE);
        renderLoop.setDuration(16);
        renderLoop.addUpdateListener(a -> {
            updateParticles();
            invalidate();
        });
        renderLoop.start();
    }

    // ------------------------------------------------------------- public API

    public void setListener(GameListener l) { listener = l; }

    public int getPlayerWins() { return playerWins; }
    public int getCompWins() { return compWins; }
    public int getTies() { return ties; }
    public String getStatus() { return status; }

    public void resetGame() {
        handler.removeCallbacks(computerRunnable);
        for (int i = 0; i < 9; i++) {
            board[i] = 0;
            placedTime[i] = 0;
        }
        over = false;
        winLine = null;
        particles.clear();
        status = "Your turn";
        notifyListener();
        invalidate();
    }

    private void notifyListener() {
        if (listener != null) listener.onScoreUpdate();
    }

    // ------------------------------------------------------------- game logic

    private void placeMark(int idx, int mark) {
        board[idx] = mark;
        placedTime[idx] = SystemClock.uptimeMillis();
        SoundManager.click();
        checkWinner(mark);
        notifyListener();
        invalidate();
    }

    private boolean checkWinner(int mark) {
        for (int[] p : WIN) {
            if (board[p[0]] == mark && board[p[1]] == mark && board[p[2]] == mark) {
                winLine = new int[]{p[0], p[1], p[2]};
                over = true;
                endGame(mark);
                return true;
            }
        }
        boolean full = true;
        for (int b : board) {
            if (b == 0) { full = false; break; }
        }
        if (full) {
            over = true;
            ties++;
            status = "It's a draw!";
            SoundManager.tie();
            notifyListener();
        }
        return false;
    }

    private void endGame(int mark) {
        if (mark == 1) {
            playerWins++;
            status = "You win!  \uD83C\uDF89";
            SoundManager.win();
            spawnConfetti(winCenter());
        } else {
            compWins++;
            status = "Computer wins...";
            SoundManager.lose();
            spawnDust(winCenter());
        }
        notifyListener();
    }

    private void computerTurn() {
        if (over) return;
        int move = bestMove();
        if (move == -1) return;
        placeMark(move, 2);
        if (!over) status = "Your turn";
        notifyListener();
    }

    private int bestMove() {
        // 1) win if possible
        for (int[] p : WIN) {
            int a = board[p[0]], b = board[p[1]], c = board[p[2]];
            if (a == 2 && b == 2 && c == 0) return p[2];
            if (a == 2 && c == 2 && b == 0) return p[1];
            if (b == 2 && c == 2 && a == 0) return p[0];
        }
        // 2) block the player
        for (int[] p : WIN) {
            int a = board[p[0]], b = board[p[1]], c = board[p[2]];
            if (a == 1 && b == 1 && c == 0) return p[2];
            if (a == 1 && c == 1 && b == 0) return p[1];
            if (b == 1 && c == 1 && a == 0) return p[0];
        }
        // 3) take the center
        if (board[4] == 0) return 4;
        // 4) take a (random) corner
        int[] corners = {0, 2, 6, 8};
        for (int i = corners.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = corners[i]; corners[i] = corners[j]; corners[j] = t;
        }
        for (int c : corners) if (board[c] == 0) return c;
        // 5) anywhere left
        for (int i = 0; i < 9; i++) if (board[i] == 0) return i;
        return -1;
    }

    // ------------------------------------------------------------- input

    @Override
    public boolean onTouch(View v, MotionEvent ev) {
        if (ev.getAction() != MotionEvent.ACTION_UP || over || ev.getX() < 0) return true;
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h) * 0.94f;
        float left = (w - size) / 2f, top = (h - size) / 2f;
        float g = size / 3f;
        float x = ev.getX(), y = ev.getY();
        if (x < left || x > left + size || y < top || y > top + size) return true;
        int c = (int) ((x - left) / g);
        int r = (int) ((y - top) / g);
        if (r > 2) r = 2;
        if (c > 2) c = 2;
        int idx = r * 3 + c;
        if (board[idx] != 0) return true;
        placeMark(idx, 1);
        if (!over) {
            status = "Computer thinking...";
            listenerNotifySafe();
            handler.postDelayed(computerRunnable, 430);
        }
        return true;
    }

    private void listenerNotifySafe() {
        if (listener != null) listener.onScoreUpdate();
    }

    // ------------------------------------------------------------- rendering

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h) * 0.94f;
        float left = (w - size) / 2f, top = (h - size) / 2f;
        float g = size / 3f;

        bgRect.set(left, top, left + size, top + size);
        canvas.drawRoundRect(bgRect, dp(24), dp(24), boardBgPaint);

        // grid
        for (int i = 1; i < 3; i++) {
            float p = left + g * i;
            canvas.drawLine(p, top + dp(14), p, top + size - dp(14), gridPaint);
            canvas.drawLine(left + dp(14), p, left + size - dp(14), p, gridPaint);
        }

        long now = SystemClock.uptimeMillis();

        // marks
        for (int i = 0; i < 9; i++) {
            if (board[i] == 0) continue;
            float cx = left + g * ((i % 3) + 0.5f);
            float cy = top + g * ((i / 3) + 0.5f);
            float t = clamp((now - placedTime[i]) / 380f);
            float e = 1f - (1f - t) * (1f - t) * (1f - t);
            if (board[i] == 1) {
                markPaint.setColor(Color.parseColor("#F4F6FF"));
                markPaint.setAlpha(255);
                float o = g * 0.30f * e;
                canvas.drawLine(cx - o, cy - o, cx + o, cy + o, markPaint);
                canvas.drawLine(cx - o, cy + o, cx + o, cy - o, markPaint);
            } else {
                markPaint.setColor(Color.parseColor("#FF8A80"));
                float rad = g * 0.32f * e;
                canvas.drawArc(cx - rad, cy - rad, cx + rad, cy + rad,
                        -90f, 360f * e, false, markPaint);
            }
        }

        // glowing winning line
        if (winLine != null) {
            float[] a = cellCenter(winLine[0]);
            float[] b = cellCenter(winLine[2]);
            float dx = b[0] - a[0], dy = b[1] - a[1];
            float len = (float) Math.hypot(dx, dy);
            if (len > 0) {
                float ux = dx / len, uy = dy / len;
                float ext = g * 0.34f;
                winPaint.setAlpha(225);
                canvas.drawLine(a[0] - ux * ext, a[1] - uy * ext,
                        b[0] + ux * ext, b[1] + uy * ext, winPaint);
            }
        }

        // particles
        for (Particle p : particles) {
            shardPaint.setColor(p.color);
            shardPaint.setAlpha((int) (255 * clamp(p.life)));
            float rr = p.r * (0.5f + 0.5f * p.life);
            canvas.drawCircle(p.x, p.y, rr, shardPaint);
        }
    }

    // ------------------------------------------------------------- helpers

    private float[] cellCenter(int idx) {
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h) * 0.94f;
        float left = (w - size) / 2f, top = (h - size) / 2f;
        float g = size / 3f;
        int r = idx / 3, c = idx % 3;
        return new float[]{left + g * (c + 0.5f), top + g * (r + 0.5f)};
    }

    private float[] winCenter() {
        if (winLine == null) return new float[]{getWidth() / 2f, getHeight() / 2f};
        float[] a = cellCenter(winLine[0]);
        float[] b = cellCenter(winLine[2]);
        return new float[]{(a[0] + b[0]) / 2f, (a[1] + b[1]) / 2f};
    }

    private void spawnConfetti(float[] c) {
        for (int i = 0; i < 70; i++) {
            float ang = (float) (rnd.nextDouble() * 2 * Math.PI);
            float sp = 90f + rnd.nextFloat() * 300f;
            Particle p = new Particle();
            p.x = c[0] + (rnd.nextFloat() - 0.5f) * 60f;
            p.y = c[1] + (rnd.nextFloat() - 0.5f) * 60f;
            p.vx = (float) Math.cos(ang) * sp;
            p.vy = (float) Math.sin(ang) * sp - 120f;
            p.r = 3f + rnd.nextFloat() * 6f;
            p.color = CONFETTI[rnd.nextInt(CONFETTI.length)];
            p.life = 1f;
            p.decay = 0.7f + rnd.nextFloat() * 0.8f;
            p.gravity = 260f;
            particles.add(p);
        }
    }

    private void spawnDust(float[] c) {
        for (int i = 0; i < 26; i++) {
            float ang = (float) (rnd.nextDouble() * 2 * Math.PI);
            float sp = 20f + rnd.nextFloat() * 80f;
            Particle p = new Particle();
            p.x = c[0];
            p.y = c[1];
            p.vx = (float) Math.cos(ang) * sp;
            p.vy = (float) Math.sin(ang) * sp + 40f;
            p.r = 2f + rnd.nextFloat() * 4f;
            p.color = 0xFF8E9BC0;
            p.life = 1f;
            p.decay = 0.5f + rnd.nextFloat() * 0.6f;
            p.gravity = 80f;
            particles.add(p);
        }
    }

    private void updateParticles() {
        float dt = 0.016f;
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.vy += p.gravity * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.life -= p.decay * dt;
            if (p.life <= 0f) particles.remove(i);
        }
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private static class Particle {
        float x, y, vx, vy, r, life, decay, gravity;
        int color;
    }
}
