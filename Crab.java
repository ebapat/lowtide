/**
 * Crab class
 * A crab patrols horizontally: each turn it moves one tile left or right. When
 * the next tile in its direction is a rock, water, or off the edge of the board,
 * it reverses direction instead of moving, so it bounces back and forth along a
 * row of sand.
 *
 * This class is intentionally free of any Swing/AWT imports so it can be
 * unit-tested with JUnit without a GUI.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 11, 2026
 */
public class Crab {

    // Tile position on the board
    private int col;
    private int row;

    // Horizontal direction: +1 = right, -1 = left
    private int dir;

    /*
     * Crab constructor - starts at the given column and row, facing right.
     */
    public Crab(int col, int row) {
        this.col = col;
        this.row = row;
        this.dir = 1;
    }

    /*
     * Second constructor - lets the caller choose the starting direction
     * (any negative value faces left, otherwise right). Handy for testing.
     */
    public Crab(int col, int row, int dir) {
        this.col = col;
        this.row = row;
        this.dir = (dir < 0) ? -1 : 1;
    }

    /*
     * Advances the crab one turn. It tries to move one tile in its current
     * horizontal direction. If that tile is walkable, it steps there. If not
     * (rock, water, or edge), it flips its direction and stays put until the
     * next turn. This makes a crab bounce back and forth along its row.
     */
    public void move(Board board) {
        int nextCol = this.col + this.dir;
        if (board.isWalkable(nextCol, this.row)) {
            this.col = nextCol;
        } else {
            // Blocked ahead: reverse and try the other way next turn.
            this.dir = -this.dir;
        }
    }

    // Method to get the current column
    public int getCol() {
        return this.col;
    }

    // Method to get the current row
    public int getRow() {
        return this.row;
    }

    // Method to get the current direction (+1 right, -1 left)
    public int getDir() {
        return this.dir;
    }
}
