package com.example.wumpus_w;

import java.util.ArrayDeque;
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
        Random random = new Random();
        // Sorteia de novo até existir um caminho sem poços até o ouro
        do {
            sortRooms(random);
        } while (!isGoldReachable());
    }

    /** Diz se dá para chegar ao ouro sem cair em poço (o Wumpus morre com a flecha). */
    boolean isGoldReachable() {
        boolean[][] seen = new boolean[GRID_SIZE][GRID_SIZE];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{0, 0});
        seen[0][0] = true;
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        while (!queue.isEmpty()) {
            int[] room = queue.poll();
            if (board[room[0]][room[1]] == GOLD) return true;
            for (int[] d : directions) {
                int r = room[0] + d[0];
                int c = room[1] + d[1];
                int type = getRoom(r, c); // -1 fora do tabuleiro
                if (type == -1 || type == PIT || seen[r][c]) continue;
                seen[r][c] = true;
                queue.add(new int[]{r, c});
            }
        }
        return false;
    }

    private void sortRooms(Random random) {
        // Limpar tabuleiro
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                board[i][j] = EMPTY;
                visited[i][j] = false;
            }
        }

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
