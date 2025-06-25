package com.example.wumpus_w;

public class GameState {
    public int playerRow;
    public int playerCol;
    public int direction;
    public boolean hasGold;
    public int arrows;
    public boolean hasStench;
    public boolean hasBreeze;
    public int[][] aiKnowledge;
    public boolean[][] aiVisited;
    public int score;

    public GameState(int playerRow, int playerCol, int direction, boolean hasGold,
                     int arrows, int[][] aiKnowledge, boolean[][] aiVisited,
                     int score, boolean hasStench, boolean hasBreeze) {
        this.playerRow = playerRow;
        this.playerCol = playerCol;
        this.direction = direction;
        this.hasGold = hasGold;
        this.arrows = arrows;
        this.score = score;
        this.hasStench = hasStench;
        this.hasBreeze = hasBreeze;

        // Cópia profunda dos arrays
        this.aiKnowledge = new int[4][4];
        this.aiVisited = new boolean[4][4];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                this.aiKnowledge[i][j] = aiKnowledge[i][j];
                this.aiVisited[i][j] = aiVisited[i][j];
            }
        }
    }
}
