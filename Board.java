/**
 * Board class
 * Stores the beach map as a grid of characters, one per tile.
 * '.' = sand, '#' = rock, '~' = water, 'c' = crab spawn (walkable sand),
 * 's' = collectible shell (walkable sand), 'g' = gull spawn (walkable sand),
 * and 'R' = the rowboat / win tile, which floats on water right at the shore: it
 * is the only water tile the player can step onto, reached from the sand beside
 * it (every other '~' stays unwalkable).
 *
 * This class is intentionally free of any Swing/AWT imports so it can be
 * unit-tested with JUnit without a GUI.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 8, 2026
 */
public class Board {

    // The default map: 13 rows tall, each row 20 columns wide.
    // Top 2 rows are water; a few rocks are scattered on the sand.
    private static final String[] DEFAULT_MAP = {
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

    // The map this board actually uses.
    private final String[] map;

    // Default constructor: builds the standard full-size beach map.
    public Board() {
        this.map = DEFAULT_MAP;
    }

    // Second constructor: lets callers supply their own map, useful for testing
    // with smaller boards. Each row is a String of tile characters.
    public Board(String[] map) {
        this.map = map;
    }

    /*
     * Returns true if the player can stand on the tile at the given column and
     * row. Out-of-bounds positions, rocks (#), and water (~) are not walkable;
     * sand (.) is. The bounds check happens before getTile so checking an edge
     * never causes an index-out-of-bounds crash.
     */
    public boolean isWalkable(int col, int row) {
        if (row < 0 || row >= map.length || col < 0 || col >= map[0].length()) {
            return false;
        }
        char tile = getTile(col, row);
        // Sand ('.'), crab spawns ('c'), shells ('s'), gull spawns ('g'), and the
        // rowboat ('R') are walkable; rock and water are not. The rowboat floats on
        // a water tile at the shore, but its 'R' tile is still walkable so the
        // player can step aboard from the adjacent sand; all other water stays
        // unwalkable.
        return tile == '.' || tile == 'c' || tile == 's' || tile == 'g' || tile == 'R';
    }

    /*
     * Returns true if a flying gull is blocked from the tile at the given column
     * and row. Unlike the player and crabs, gulls fly, so they may pass over
     * water, shells, the rowboat, and spawns; the only tiles they refuse to enter
     * are rocks ('#') and the off-board edges. The bounds check happens before
     * getTile so checking an edge never causes an index-out-of-bounds crash.
     */
    public boolean blocksGull(int col, int row) {
        if (row < 0 || row >= map.length || col < 0 || col >= map[0].length()) {
            return true;
        }
        return getTile(col, row) == '#';
    }

    /*
     * Scans the map for crab spawn tiles ('c') and returns their positions as
     * a list of {col, row} arrays. Game uses this to build the crabs at the
     * start of a turn-based game.
     */
    public java.util.ArrayList<int[]> findCrabSpawns() {
        java.util.ArrayList<int[]> spawns = new java.util.ArrayList<>();
        for (int row = 0; row < map.length; row++) {
            for (int col = 0; col < map[row].length(); col++) {
                if (map[row].charAt(col) == 'c') {
                    spawns.add(new int[] { col, row });
                }
            }
        }
        return spawns;
    }

    /*
     * Scans the map for gull spawn tiles ('g') and returns their positions as a
     * list of {col, row} arrays. Game uses this to build the seagulls at the
     * start of a turn-based game.
     */
    public java.util.ArrayList<int[]> findGullSpawns() {
        java.util.ArrayList<int[]> spawns = new java.util.ArrayList<>();
        for (int row = 0; row < map.length; row++) {
            for (int col = 0; col < map[row].length(); col++) {
                if (map[row].charAt(col) == 'g') {
                    spawns.add(new int[] { col, row });
                }
            }
        }
        return spawns;
    }

    /*
     * Scans the map for shell tiles ('s') and returns their positions as a list
     * of {col, row} arrays. Game uses this to build the collectible shells at the
     * start of a turn-based game.
     */
    public java.util.ArrayList<int[]> findShells() {
        java.util.ArrayList<int[]> shells = new java.util.ArrayList<>();
        for (int row = 0; row < map.length; row++) {
            for (int col = 0; col < map[row].length(); col++) {
                if (map[row].charAt(col) == 's') {
                    shells.add(new int[] { col, row });
                }
            }
        }
        return shells;
    }

    /*
     * Scans the map for the rowboat tile ('R') and returns its position as a
     * single {col, row} array, or null if there is none. Game uses this as the
     * win tile. If the map contains more than one 'R', the first found is returned.
     */
    public int[] findRowboat() {
        for (int row = 0; row < map.length; row++) {
            for (int col = 0; col < map[row].length(); col++) {
                if (map[row].charAt(col) == 'R') {
                    return new int[] { col, row };
                }
            }
        }
        return null;
    }

    // Returns the number of columns (tiles wide).
    public int getWidth() {
        return map[0].length();
    }

    // Returns the number of rows (tiles tall).
    public int getHeight() {
        return map.length;
    }

    // Returns the tile character at the given column and row.
    public char getTile(int col, int row) {
        return map[row].charAt(col);
    }
}
