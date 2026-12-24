/**
 * Levels class
 * Holds the playable beaches for Low Tide as character maps, the tile the duck
 * starts each beach on, and a parallel height map for each beach. A beach is a
 * 13-row by 20-column grid using the same tile characters as Board: '.' sand,
 * '#' rock, '~' water, 'c' crab spawn, 's' collectible shell, 'g' gull spawn,
 * and 'R' the rowboat (win tile), which floats on a water tile right at the
 * shore rather than sitting on the sand.
 *
 * Each beach also has a height map of the SAME shape, written as a grid of digit
 * characters from '1' (lowest) to '5' (highest). The tide (owned by Game) rises
 * from the sea and floods any tile whose height is at or below the current tide
 * level AND that is reachable from the open water through other flooded tiles;
 * a low pocket ringed by high ground therefore stays dry. Game performs every
 * flood calculation; this class only supplies the static layouts, spawns, and
 * heights so JUnit can drive them without a GUI.
 *
 * The three beaches get progressively harder: later beaches add rocks, crabs,
 * gulls, and shells. Every shell is reachable from that beach's spawn tile over
 * walkable sand, and each rowboat is moored in the top water band directly next
 * to a sand tile, so the player can always step aboard from the beach and no
 * level is unwinnable. Each beach has its own height map (see below) with a
 * dry dip and a dry ridge to the boat, so every shell and the rowboat stay
 * reachable at tide levels 1 to 3. Water everywhere else stays unwalkable.
 *
 * This class is intentionally free of any Swing/AWT imports so it can be
 * unit-tested with JUnit without a GUI.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 12, 2026
 */
public class Levels {

    // Number of playable beaches in a full run.
    public static final int BEACH_COUNT = 3;

    // Beach 1: the original layout. 3 shells, 4 crabs, 2 gulls, a few rocks.
    public static final String[] BEACH_1 = {
        "~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~R~",
        "....g...............",
        "..#...s.............",
        "....c.......#.......",
        ".......#......s.....",
        "................#...",
        "...............c....",
        "..s.......g.........",
        "....#.......c.......",
        "..............#.....",
        "...c.....#..........",
        "...................."
    };

    // Beach 1 spawn: {col, row} on open sand, at least 3 tiles from any gull or crab.
    public static final int[] SPAWN_1 = { 11, 5 };

    // Beach 2: more rocks, 5 shells, 6 crabs, 3 gulls.
    public static final String[] BEACH_2 = {
        "~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~R~~~~~~",
        "....g..........g....",
        ".#...s...#..........",
        "...c.......#....c...",
        ".......#.....s......",
        "..s................#",
        "....c...#...g.......",
        ".........s....#.....",
        "....#....c.......c..",
        "...............s....",
        "....#...c...........",
        "...................."
    };

    // Beach 2 spawn: {col, row} on open sand.
    public static final int[] SPAWN_2 = { 8, 8 };

    // Beach 3: the hardest beach, 7 shells, 8 crabs, 4 gulls, many rocks.
    public static final String[] BEACH_3 = {
        "~~~~~~~~~~~~~~~~~~~~",
        "~~~~~#~~~~~~~R~~~~~~",
        "...g......g......g..",
        ".#...s..#....s.....#",
        "..c....#....c...#...",
        "......s....#.....s..",
        "..#....c......#.....",
        "....g.....s......c..",
        "...#........s.#.....",
        ".c.....s...c.....#..",
        "......#......g...#..",
        "..c........#........",
        "........#..........."
    };

    // Beach 3 spawn: {col, row} on open sand.
    public static final int[] SPAWN_3 = { 9, 8 };

    /*
     * Height maps, one per beach, with the same 13x20 shape as the beach maps.
     * Each digit is a tile's height, from 1 (lowest) to 5 (highest). The two top
     * rows are sea. Below them the shore rises: row 2 is height 1, row 3 is 2 and
     * row 4 is 3, so each tide level from 1 to 3 floods one more shore row. The
     * rest of the beach is height 4 or 5 and stays dry at tides 1 to 3.
     *
     * Every beach has two special features:
     *   - A dip: the shell nearest the sea sits in a two-tile hollow of height 1
     *     (rows 3-4), ringed by a sand bar of height 4. Water never reaches it
     *     because the flood can only spread through tiles that are already
     *     flooded, so the dip stays dry while the shore around it goes under.
     *     The player walks into the dip from the tile below it.
     *   - A ridge: the column under the rowboat is height 4 from row 2 down, so a
     *     dry path to the boat stays open at tides 1 to 3.
     * Beach 2 also has an inlet on the right (columns 17-18) that floods down to
     * row 6 at tide 3, and beach 3 has a lagoon on the left (columns 0-1) that
     * floods down to row 7 at tide 3. ValidateLevels checks that the rowboat and
     * every shell stay reachable over dry land at tides 1, 2 and 3.
     */

    // Beach 1 heights: dip around the shell at (6,3), ridge under the boat at column 18.
    public static final String[] HEIGHTS_1 = {
        "11111111111111111111",
        "11111111111111111111",
        "11111141111111111141",
        "22222414222222222242",
        "33333414333333333343",
        "44444444444444444444",
        "44444444444444444444",
        "44444444444444444444",
        "44444444444444444444",
        "44444444444444444444",
        "55555555555555555555",
        "55555555555555555555",
        "55555555555555555555"
    };

    // Beach 2 heights: dip around the shell at (5,3), ridge at column 13, and an
    // inlet at columns 17-18 that reaches row 6 at tide 3.
    public static final String[] HEIGHTS_2 = {
        "11111111111111111111",
        "11111111111111111111",
        "11111411111114111111",
        "22224142222224222222",
        "33334143333334333223",
        "44444444444444444334",
        "44444444444444444334",
        "44444444444444444444",
        "44444444444444444444",
        "55555555555555555555",
        "55555555555555555555",
        "55555555555555555555",
        "55555555555555555555"
    };

    // Beach 3 heights: dip around the shell at (5,3), ridge at column 13, and a
    // lagoon at columns 0-1 that reaches row 7 at tide 3.
    public static final String[] HEIGHTS_3 = {
        "11111111111111111111",
        "11111111111111111111",
        "22111411111114111111",
        "22224142222224222222",
        "22334143333334333333",
        "33444444444444444444",
        "33444444444444444444",
        "33444444444444444444",
        "44444444444444444444",
        "55555555555555555555",
        "55555555555555555555",
        "55555555555555555555",
        "55555555555555555555"
    };

    // All beach maps, in play order.
    public static final String[][] BEACHES = { BEACH_1, BEACH_2, BEACH_3 };

    // Each beach's height map, in the same order as BEACHES.
    public static final String[][] HEIGHTS = { HEIGHTS_1, HEIGHTS_2, HEIGHTS_3 };

    // Each beach's spawn tile, in the same order as BEACHES.
    public static final int[][] SPAWNS = { SPAWN_1, SPAWN_2, SPAWN_3 };

    /*
     * Converts one beach's digit height map into a grid of integers (1-5), so
     * Game can run its flood fill against plain numbers instead of characters.
     * Any non-digit is read as the highest ground so it can never flood.
     */
    public static int[][] parseHeights(String[] heightRows) {
        int[][] heights = new int[heightRows.length][];
        for (int row = 0; row < heightRows.length; row++) {
            heights[row] = new int[heightRows[row].length()];
            for (int col = 0; col < heightRows[row].length(); col++) {
                char c = heightRows[row].charAt(col);
                heights[row][col] = (c >= '1' && c <= '5') ? (c - '0') : MAX_HEIGHT_DIGIT;
            }
        }
        return heights;
    }

    // Highest authored height; used as the safe default for unknown cells.
    private static final int MAX_HEIGHT_DIGIT = 5;
}
