import java.util.ArrayDeque;

/**
 * ValidateLevels class
 * A small console checker (no Swing) that verifies every shipped beach is still
 * playable once the tide is applied. For each beach, at every tide level from
 * 1 to 3, it confirms:
 *   1. the authored height grid has the same shape as the beach map, and every
 *      cell is a digit between 1 and 5;
 *   2. from the beach's spawn tile the player can still reach the rowboat and
 *      every shell walking only over DRY, walkable land (open water, rock, and
 *      any tile the current tide submerges are all treated as blocked).
 *
 * It owns no flood rules of its own: it reuses Game.computeFlood and the shipped
 * Levels data, so it stays consistent with what the game actually enforces. Run
 * it with {@code java ValidateLevels}; it prints one line per beach and tide and a PASS /
 * FAIL summary, exiting non-zero if anything is wrong so it can guard a build.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 12, 2026
 */
public class ValidateLevels {

    // The tide levels every beach must stay winnable at.
    private static final int MIN_TIDE = 1;
    private static final int MAX_TIDE = 3;

    // Runs the checks and prints a per-beach report. Exit code 1 on any failure.
    public static void main(String[] args) {
        boolean allGood = true;
        for (int i = 0; i < Levels.BEACHES.length; i++) {
            for (int tide = MIN_TIDE; tide <= MAX_TIDE; tide++) {
                boolean ok = checkBeach(i, tide);
                System.out.println("Beach " + (i + 1) + ", tide " + tide + ": " + (ok ? "OK" : "PROBLEM"));
                allGood = allGood && ok;
            }
        }
        System.out.println(allGood ? "PASS - every beach is playable under the tide"
                : "FAIL - a beach is unplayable under the tide");
        if (!allGood) {
            System.exit(1);
        }
    }

    /*
     * Validates a single beach by index at the given tide level: shape check
     * first, then a dry-land reachability flood from the spawn to the rowboat
     * and every shell.
     */
    private static boolean checkBeach(int index, int tide) {
        Board board = new Board(Levels.BEACHES[index]);
        int[][] heights = Levels.parseHeights(Levels.HEIGHTS[index]);

        // 1. Height grid must match the map shape and stay within 1..5.
        if (heights.length != board.getHeight()) {
            System.out.println("  height rows " + heights.length + " != map rows " + board.getHeight());
            return false;
        }
        for (int row = 0; row < heights.length; row++) {
            if (heights[row].length != board.getWidth()) {
                System.out.println("  height row " + row + " width " + heights[row].length
                        + " != map width " + board.getWidth());
                return false;
            }
            for (int col = 0; col < heights[row].length; col++) {
                if (heights[row][col] < 1 || heights[row][col] > 5) {
                    System.out.println("  height out of range at (" + col + "," + row + ")");
                    return false;
                }
            }
        }

        // 2. The tide's flooded set, computed exactly as the game does it.
        int[] boat = board.findRowboat();
        boolean[][] flooded = Game.computeFlood(board, heights, tide, boat);

        int spawnCol = Levels.SPAWNS[index][0];
        int spawnRow = Levels.SPAWNS[index][1];
        if (flooded[spawnRow][spawnCol]) {
            System.out.println("  spawn tile is flooded");
            return false;
        }
        boolean[][] seen = reachDryLand(board, flooded, spawnCol, spawnRow);

        if (boat == null) {
            System.out.println("  no rowboat on this beach");
            return false;
        }
        if (!seen[boat[1]][boat[0]]) {
            System.out.println("  rowboat is unreachable over dry land");
            return false;
        }
        for (int[] shell : board.findShells()) {
            if (!seen[shell[1]][shell[0]]) {
                System.out.println("  shell at (" + shell[0] + "," + shell[1] + ") unreachable over dry land");
                return false;
            }
        }
        return true;
    }

    /*
     * BFS from (startCol, startRow) over tiles that are walkable sand AND not
     * currently flooded, returning the set of reachable dry tiles. Flooded land
     * blocks the walk just as water does, mirroring the player's rule in Game.
     */
    private static boolean[][] reachDryLand(Board board, boolean[][] flooded, int startCol, int startRow) {
        int h = board.getHeight();
        int w = board.getWidth();
        boolean[][] seen = new boolean[h][w];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] { startCol, startRow });
        seen[startRow][startCol] = true;
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int[] d : dirs) {
                int nc = cur[0] + d[0];
                int nr = cur[1] + d[1];
                if (nr >= 0 && nr < h && nc >= 0 && nc < w && !seen[nr][nc]
                        && board.isWalkable(nc, nr) && !flooded[nr][nc]) {
                    seen[nr][nc] = true;
                    queue.add(new int[] { nc, nr });
                }
            }
        }
        return seen;
    }
}
