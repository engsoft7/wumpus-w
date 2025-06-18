package com.example.wumpus_w;

import java.util.Random;

public class GameBoard {
    public static final int EMPTY = 0;
    public static final int WUMPUS = 1;
    public static final int PIT = 2;
    public static final int GOLD = 3;

    private static final int GRID_SIZE = 4;
    private int[][] board = new int[GRID_SIZE][GRID_SIZE];
    private boolean[][] visited = new boolean[GRID_SIZE][GRID_SIZE];

    public GameBoard() {
        initializeBoard();
    }

    private void initializeBoard() {
        // Limpar tabuleiro
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                board[i][j] = EMPTY;
                visited[i][j] = false;
            }
        }

        Random random = new Random();

        // Colocar Wumpus (evitando posição inicial)
        int wumpusRow, wumpusCol;
        do {
            wumpusRow = random.nextInt(GRID_SIZE);
            wumpusCol = random.nextInt(GRID_SIZE);
        } while (wumpusRow == 0 && wumpusCol == 0);
        board[wumpusRow][wumpusCol] = WUMPUS;

        // Colocar ouro (evitando posição inicial e Wumpus)
        int goldRow, goldCol;
        do {
            goldRow = random.nextInt(GRID_SIZE);
            goldCol = random.nextInt(GRID_SIZE);
        } while ((goldRow == 0 && goldCol == 0) ||
                (goldRow == wumpusRow && goldCol == wumpusCol));
        board[goldRow][goldCol] = GOLD;

        // Colocar poços (2-3 poços)
        int numPits = 2 + random.nextInt(2);
        for (int i = 0; i < numPits; i++) {
            int pitRow, pitCol;
            do {
                pitRow = random.nextInt(GRID_SIZE);
                pitCol = random.nextInt(GRID_SIZE);
            } while ((pitRow == 0 && pitCol == 0) ||
                    board[pitRow][pitCol] != EMPTY);
            board[pitRow][pitCol] = PIT;
        }
    }

    public int getRoom(int row, int col) {
        if (row >= 0 && row < GRID_SIZE && col >= 0 && col < GRID_SIZE) {
            return board[row][col];
        }
        return -1; // Fora dos limites
    }

    public void visit(int row, int col) {
        if (row >= 0 && row < GRID_SIZE && col >= 0 && col < GRID_SIZE) {
            visited[row][col] = true;
        }
    }

    public boolean isVisited(int row, int col) {
        if (row >= 0 && row < GRID_SIZE && col >= 0 && col < GRID_SIZE) {
            return visited[row][col];
        }
        return false;
    }


    public void setRoom(int row, int col, int type) {
        board[row][col] = type;
    }


}
