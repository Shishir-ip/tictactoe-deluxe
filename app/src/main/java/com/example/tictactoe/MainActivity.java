package com.example.tictactoe;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity implements GameBoardView.GameListener {

    private GameBoardView board;
    private TextView playerScore, compScore, tieScore, status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        board = findViewById(R.id.gameBoard);
        board.setListener(this);

        playerScore = findViewById(R.id.playerScore);
        compScore = findViewById(R.id.compScore);
        tieScore = findViewById(R.id.tieScore);
        status = findViewById(R.id.status);

        Button newGame = findViewById(R.id.newGame);
        newGame.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                board.resetGame();
            }
        });

        refresh();
    }

    @Override
    public void onScoreUpdate() {
        runOnUiThread(this::refresh);
    }

    private void refresh() {
        if (playerScore == null) return;
        playerScore.setText(String.valueOf(board.getPlayerWins()));
        compScore.setText(String.valueOf(board.getCompWins()));
        tieScore.setText(String.valueOf(board.getTies()));
        status.setText(board.getStatus());
    }
}
