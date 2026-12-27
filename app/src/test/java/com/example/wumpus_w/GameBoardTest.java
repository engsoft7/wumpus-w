package com.example.wumpus_w;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GameBoardTest {

    @Test
    public void toda_caverna_tem_caminho_ate_o_ouro() {
        for (int i = 0; i < 5000; i++) {
            assertTrue(new GameBoard().isGoldReachable());
        }
    }

    @Test
    public void toda_caverna_tem_um_wumpus_um_ouro_e_dois_ou_tres_pocos() {
        for (int i = 0; i < 500; i++) {
            GameBoard board = new GameBoard();
            int[] count = new int[4];
            for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) count[board.getRoom(r, c)]++;
            assertEquals(1, count[GameBoard.WUMPUS]);
            assertEquals(1, count[GameBoard.GOLD]);
            assertTrue(count[GameBoard.PIT] == 2 || count[GameBoard.PIT] == 3);
            assertEquals(GameBoard.EMPTY, board.getRoom(0, 0));
        }
    }

    @Test
    public void pocos_em_volta_da_entrada_fecham_o_caminho() {
        GameBoard board = new GameBoard();
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) board.setRoom(r, c, GameBoard.EMPTY);
        board.setRoom(3, 3, GameBoard.GOLD);
        assertTrue(board.isGoldReachable());
        board.setRoom(0, 1, GameBoard.PIT);
        board.setRoom(1, 0, GameBoard.PIT);
        assertFalse(board.isGoldReachable());
    }
}
