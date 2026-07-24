package com.reyy.snakegame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Random;

public class SnakeView extends SurfaceView implements SurfaceHolder.Callback {

    private static final int CELL_SIZE = 40;
    private static final long MOVE_INTERVAL_MS = 150;

    private GameThread thread;
    private final Paint paint = new Paint();
    private final Random random = new Random();

    private int cols, rows;
    private final ArrayList<int[]> snake = new ArrayList<>();
    private int[] food;
    private int dirX = 1, dirY = 0;
    private int pendingDirX = 1, pendingDirY = 0;
    private long lastMoveTime = 0;
    private int score = 0;
    private boolean gameOver = false;

    private float touchStartX, touchStartY;

    public SnakeView(Context context) {
        super(context);
        getHolder().addCallback(this);
        setFocusable(true);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        cols = getWidth() / CELL_SIZE;
        rows = getHeight() / CELL_SIZE;
        if (cols == 0) cols = 15;
        if (rows == 0) rows = 25;
        resetGame();

        thread = new GameThread(getHolder(), this);
        thread.setRunning(true);
        thread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        cols = width / CELL_SIZE;
        rows = height / CELL_SIZE;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        boolean retry = true;
        thread.setRunning(false);
        while (retry) {
            try {
                thread.join();
                retry = false;
            } catch (InterruptedException ignored) {}
        }
    }

    private void resetGame() {
        snake.clear();
        int startX = cols / 2;
        int startY = rows / 2;
        snake.add(new int[]{startX, startY});
        snake.add(new int[]{startX - 1, startY});
        snake.add(new int[]{startX - 2, startY});
        dirX = 1;
        dirY = 0;
        pendingDirX = 1;
        pendingDirY = 0;
        score = 0;
        gameOver = false;
        spawnFood();
    }

    private void spawnFood() {
        while (true) {
            int fx = random.nextInt(cols);
            int fy = random.nextInt(rows);
            boolean onSnake = false;
            for (int[] seg : snake) {
                if (seg[0] == fx && seg[1] == fy) {
                    onSnake = true;
                    break;
                }
            }
            if (!onSnake) {
                food = new int[]{fx, fy};
                return;
            }
        }
    }

    public void update() {
        if (gameOver) return;

        long now = System.currentTimeMillis();
        if (now - lastMoveTime < MOVE_INTERVAL_MS) return;
        lastMoveTime = now;

        if (!(pendingDirX == -dirX && pendingDirY == -dirY)) {
            dirX = pendingDirX;
            dirY = pendingDirY;
        }

        int[] head = snake.get(0);
        int newX = head[0] + dirX;
        int newY = head[1] + dirY;

        if (newX < 0 || newX >= cols || newY < 0 || newY >= rows) {
            gameOver = true;
            return;
        }

        for (int[] seg : snake) {
            if (seg[0] == newX && seg[1] == newY) {
                gameOver = true;
                return;
            }
        }

        int[] newHead = new int[]{newX, newY};
        snake.add(0, newHead);

        if (newX == food[0] && newY == food[1]) {
            score++;
            spawnFood();
        } else {
            snake.remove(snake.size() - 1);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                touchStartX = event.getX();
                touchStartY = event.getY();
                if (gameOver) {
                    resetGame();
                }
                return true;
            case MotionEvent.ACTION_UP:
                float dx = event.getX() - touchStartX;
                float dy = event.getY() - touchStartY;
                if (Math.abs(dx) > Math.abs(dy)) {
                    if (Math.abs(dx) > 30) {
                        if (dx > 0) {
                            pendingDirX = 1;
                            pendingDirY = 0;
                        } else {
                            pendingDirX = -1;
                            pendingDirY = 0;
                        }
                    }
                } else {
                    if (Math.abs(dy) > 30) {
                        if (dy > 0) {
                            pendingDirX = 0;
                            pendingDirY = 1;
                        } else {
                            pendingDirX = 0;
                            pendingDirY = -1;
                        }
                    }
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    public void render(Canvas canvas) {
        canvas.drawColor(Color.BLACK);

        paint.setColor(Color.RED);
        canvas.drawRect(
                food[0] * CELL_SIZE, food[1] * CELL_SIZE,
                food[0] * CELL_SIZE + CELL_SIZE, food[1] * CELL_SIZE + CELL_SIZE,
                paint);

        paint.setColor(Color.GREEN);
        for (int[] seg : snake) {
            canvas.drawRect(
                    seg[0] * CELL_SIZE, seg[1] * CELL_SIZE,
                    seg[0] * CELL_SIZE + CELL_SIZE, seg[1] * CELL_SIZE + CELL_SIZE,
                    paint);
        }

        paint.setColor(Color.WHITE);
        paint.setTextSize(60);
        canvas.drawText("Score: " + score, 20, 80, paint);

        if (gameOver) {
            paint.setTextSize(90);
            paint.setColor(Color.YELLOW);
            String msg = "GAME OVER";
            Rect bounds = new Rect();
            paint.getTextBounds(msg, 0, msg.length(), bounds);
            float x = (getWidth() - bounds.width()) / 2f;
            float y = getHeight() / 2f;
            canvas.drawText(msg, x, y, paint);

            paint.setTextSize(45);
            String tap = "Tap layar buat main lagi";
            paint.getTextBounds(tap, 0, tap.length(), bounds);
            x = (getWidth() - bounds.width()) / 2f;
            canvas.drawText(tap, x, y + 100, paint);
        }
    }

    public void pauseGame() {
        if (thread != null) {
            thread.setRunning(false);
        }
    }

    public void resumeGame() {
        if (thread != null && !thread.isAlive()) {
            thread = new GameThread(getHolder(), this);
            thread.setRunning(true);
            thread.start();
        }
    }

    private static class GameThread extends Thread {
        private final SurfaceHolder holder;
        private final SnakeView view;
        private boolean running = false;

        GameThread(SurfaceHolder holder, SnakeView view) {
            this.holder = holder;
            this.view = view;
        }

        void setRunning(boolean running) {
            this.running = running;
        }

        @Override
        public void run() {
            while (running) {
                Canvas canvas = null;
                try {
                    canvas = holder.lockCanvas();
                    synchronized (holder) {
                        view.update();
                        if (canvas != null) view.render(canvas);
                    }
                } finally {
                    if (canvas != null) {
                        holder.unlockCanvasAndPost(canvas);
                    }
                }
                try {
                    Thread.sleep(16);
                } catch (InterruptedException ignored) {}
            }
        }
    }
}
