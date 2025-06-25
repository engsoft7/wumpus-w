package com.example.wumpus_w;

public class Action {
    public static final int TYPE_MOVE = 0;
    public static final int TYPE_SHOOT = 1;
    public static final int TYPE_GRAB = 2;

    public int type;
    public int deltaRow;
    public int deltaCol;
    public int direction;

    public Action(int type, int deltaRow, int deltaCol, int direction) {
        this.type = type;
        this.deltaRow = deltaRow;
        this.deltaCol = deltaCol;
        this.direction = direction;
    }

    public static Action createMoveAction(int deltaRow, int deltaCol, int direction) {
        return new Action(TYPE_MOVE, deltaRow, deltaCol, direction);
    }

    public static Action createShootAction(int direction) {
        return new Action(TYPE_SHOOT, 0, 0, direction);
    }

    public static Action createGrabAction() {
        return new Action(TYPE_GRAB, 0, 0, 0);
    }
}
