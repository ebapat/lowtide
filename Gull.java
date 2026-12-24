/**
 * Gull class
 * A seagull stalks the player from the air: on the turns it is asked to move it
 * steps one tile closer to the player, choosing first the direction that shrinks
 * the gap the most (the axis with the larger separation) and falling back to the
 * other axis when that one tile is blocked. Gulls fly, so unlike crabs they may
 * cross water, shells, the rowboat, and plain sand; the only tiles they refuse to
 * enter are rocks and the off-board edges, supplied by Board.blocksGull.
 *
 * This class is intentionally free of any Swing/AWT imports so it can be
 * unit-tested with JUnit without a GUI. The "every two turns" cadence and the
 * life-costing collisions live in Game, not here, so those rules stay testable.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 12, 2026
 */
public class Gull {

    // Tile position on the board
    private int col;
    private int row;

    /*
     * Gull constructor - starts at the given column and row.
     */
    public Gull(int col, int row) {
        this.col = col;
        this.row = row;
    }

    /*
     * Advances the gull one step toward the player (at playerCol, playerRow) if
     * it is not already on the player's tile. It measures the horizontal and
     * vertical gaps and tries to close the larger one first, because that move
     * reduces the overall distance the most; when the gaps tie it prefers the
     * horizontal step. If that tile is a rock or off the board it tries the
     * other axis instead, and if both are blocked it stays put for the turn. A
     * zero-length step (when already aligned on an axis) is skipped.
     */
    public void move(int playerCol, int playerRow, Board board) {
        int dCol = playerCol - this.col;
        int dRow = playerRow - this.row;

        // Already sharing the player's tile: nothing closer to move to.
        if (dCol == 0 && dRow == 0) {
            return;
        }

        // Step sign per axis (0 when already aligned on that axis).
        int hStep = Integer.compare(dCol, 0);
        int vStep = Integer.compare(dRow, 0);

        // The axis with the larger gap shrinks the distance the most, so try it
        // first; ties go to the horizontal move.
        int[][] options = (Math.abs(dCol) >= Math.abs(dRow))
                ? new int[][] { { hStep, 0 }, { 0, vStep } }
                : new int[][] { { 0, vStep }, { hStep, 0 } };

        for (int[] step : options) {
            int nextCol = this.col + step[0];
            int nextRow = this.row + step[1];
            // Skip an empty move and any tile that blocks a flying gull.
            if ((step[0] == 0 && step[1] == 0) || board.blocksGull(nextCol, nextRow)) {
                continue;
            }
            this.col = nextCol;
            this.row = nextRow;
            return;
        }
        // Both directions blocked: the gull waits in place this turn.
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
