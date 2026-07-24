package com.reyy.snakegame;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class MainActivity extends Activity {

    private SnakeView snakeView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_main);

        FrameLayout container = findViewById(R.id.game_container);
        snakeView = new SnakeView(this);
        container.addView(snakeView);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (snakeView != null) snakeView.pauseGame();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (snakeView != null) snakeView.resumeGame();
    }
}
