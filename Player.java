/**
 * Player class
 * Tracks the player's position as a board column and row.
 * Provides a move method that shifts the position by a column/row delta.
 * Intentionally free of any Swing dependencies so it can be unit tested in isolation.
 *
 * @author Esha Bapat, CS 180 Blck
 * @version December 8, 2026
 */

public class Player {

    // Tile position on the board
    private int col;
    private int row;

    /*
     * Player constructor - starts the player at column 10, row 8.
     */
    public Player() {
        this.col = 10;
        this.row = 8;
    }

    /*
     * Second constructor - starts the player at a chosen column and row.
     * Handy for testing so the player can be placed on a small board.
     */
    public Player(int col, int row) {
        this.col = col;
        this.row = row;
    }

    /*
     * Moves the player one step by the given column and row deltas, but only if
     * the destination tile is walkable. For example, up is (0, -1), down is
     * (0, 1), left is (-1, 0), and right is (1, 0). If the next position is a
     * rock, water, or off the map, the player stays where they are.
     */
    public void move(int dCol, int dRow, Board board) {
        int nextCol = this.col + dCol;
        int nextRow = this.row + dRow;
        if (board.isWalkable(nextCol, nextRow)) {
            this.col = nextCol;
            this.row = nextRow;
        }
    }

    /*
     * Places the player on a specific tile. Used when the game resets the
     * level so the duck returns to its starting position.
     */
    public void setPosition(int col, int row) {
        this.col = col;
        this.row = row;
    }

    // Method to get the current column
    public int getCol() {
        return this.col;
    }

    // Method to get the current row
    public int getRow() {
        return this.row;
    }
}
