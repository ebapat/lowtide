import java.util.ArrayDeque;
import java.util.ArrayList;

/**
 * Game class
 * Holds the non-GUI game state for Low Tide: the campaign of playable beaches,
 * the active board, the player, the crabs, the seagulls, the collectible shells,
 * the rowboat, the player's score, and the player's lives. It runs one turn at a
 * time. After the player moves, the player picks up any shell left on the tile
 * they landed on (raising the score), then every crab takes one horizontal step,
 * and every seagull steps one tile toward the player on every second turn. A crab
 * or gull costs the player a life if it ends the turn on the player's tile, or if
 * the player moves onto the tile it started the turn on (covering a head-on swap).
 * When lives reach zero the game is over. The rowboat only finishes a beach once
 * every shell on that beach has been collected; until then it is just another
 * sand tile and the turn continues normally.
 *
 * A full run is a campaign of three beaches (see Levels). Completing a beach -
 * collecting every shell and reaching its rowboat - automatically loads the next
 * beach with a full set of lives, while the score keeps adding up. Only
 * after the LAST beach is completed does the game reach the WON screen. All of
 * that progression and level-switching logic lives here so JUnit can test it
 * without a GUI.
 *
 * Game also owns the screen flow: a fresh game sits on the TITLE screen,
 * pressing Enter moves it to PLAYING, and the run ends in WON or LOST. Pressing
 * Enter on either end screen restarts the whole campaign from Beach 1 and returns
 * to TITLE. A pressN() shortcut (bound to the N key) advances to the next beach
 * during play for testing; pressing it on the last beach triggers the final win.
 *
 * Game also owns the tide. Each beach carries a height grid (1-5, from Levels),
 * and the current tide level decides which tiles are submerged: a tile floods only
 * when its height is at or below the tide AND it is connected to the open sea
 * through other flooded tiles, so a low pocket ringed by high ground stays dry.
 * The tide starts at 1 on every beach and rises by 1 every TIDE_RISE_INTERVAL
 * turns, stopping at MAX_TIDE; it resets to 1 on each new beach and on a restart.
 * Flooded tiles are impassable to the player, exactly like water, and to crabs
 * and gulls, exactly like rocks. If the rising tide floods the tile the player is
 * standing on, the player loses one life and is swept back to the beach's start
 * tile (that turn's step is lost, but crabs and gulls still move). The rowboat and
 * the sand tile beneath it are protected from the flood, and the levels are
 * authored so a dry route always links the spawn to the rowboat. Every flood
 * calculation lives here (see computeFlood), never in the Swing layer, so JUnit
 * can drive the tide without a GUI.
 *
 * For convenience and unit testing, Game also supports single-board campaigns via
 * the Board/Player constructors: such a game is just a one-beach campaign, so
 * reaching its rowboat wins immediately. Boards built by hand for those tests get
 * flat, highest ground, so they never flood and the older rules stay unchanged.
 *
 * This class is intentionally free of any Swing/AWT imports so it can be
 * unit-tested with JUnit without a GUI.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 12, 2026
 */
public class Game {

    // The number of lives the player starts a run with.
    public static final int STARTING_LIVES = 3;

    // The number of turns between each tide rise.
    public static final int TIDE_RISE_INTERVAL = 15;

    // The highest the tide can reach (inclusive).
    public static final int MAX_TIDE = 3;

    // The starting tide level on every new beach.
    public static final int STARTING_TIDE = 1;

    // The screens the game can be on. TITLE shows the opening screen, PLAYING
    // is active gameplay, and WON/LOST are the end screens.
    public enum GameState { TITLE, PLAYING, WON, LOST }

    // The full campaign: every beach's board, in play order.
    private final Board[] boards;
    // Each beach's height grid (1-5 per tile), parallel to boards; drives the
    // tide flood fill. Beaches without authored heights default to the highest
    // ground everywhere, so they never flood.
    private final int[][][] heights;
    // Each beach's spawn column and row, parallel to boards.
    private final int[] spawnCols;
    private final int[] spawnRows;

    private final Player player;
    private final ArrayList<Crab> crabs;
    // The seagulls spawned from 'g' tiles; they chase the player one tile every
    // second turn (see turnCount below).
    private final ArrayList<Gull> gulls;
    // The remaining collectible shells as {col, row} pairs; a shell is removed
    // once the player walks onto it.
    private final ArrayList<int[]> shells;

    // Which beach (index into boards) the player is currently on.
    private int currentBeach;
    // The active board for the current beach.
    private Board board;
    // The remaining-shell total for the current beach; rebuilt on every load so
    // the HUD can show "Shells: X/Y" where Y is this total.
    private int totalShells;
    // The current beach's rowboat {col, row} (the win tile), or null if none.
    private int[] rowboat;
    // The current beach's spawn tile, remembered on load so a reset can put the
    // player back where the beach started.
    private int startCol;
    private int startRow;

    // The tiles the current tide has submerged on the active beach, recomputed in
    // loadBeach whenever the beach changes. Flooded tiles are impassable to the
    // player (like water). This is the result of the BFS flood fill over the
    // beach's height grid (see computeFlood).
    private boolean[][] flooded;

    // A copy of the active board where every flooded tile is turned into a rock
    // ('#'). Crabs and gulls move on this board instead of the real one, so they
    // treat flooded tiles exactly like rocks without Crab or Gull needing to know
    // about the tide. Rebuilt every time the flood changes (see refreshFlood).
    private Board creatureBoard;

    // How many turns have been played on the current beach; gulls advance every
    // second one.
    private int turnCount;
    // The current tide level (STARTING_TIDE..MAX_TIDE). Rises by 1 every
    // TIDE_RISE_INTERVAL turns; resets to STARTING_TIDE on each new beach.
    private int tideLevel;
    private int lives;
    private int score;
    // Which screen the game is currently on.
    private GameState state;

    /*
     * Campaign constructor: builds the three-beach Low Tide run from Levels, with
     * the player at Beach 1's spawn. This is what the GUI uses.
     */
    public Game() {
        this.boards = new Board[Levels.BEACHES.length];
        this.heights = new int[Levels.BEACHES.length][][];
        for (int i = 0; i < Levels.BEACHES.length; i++) {
            this.boards[i] = new Board(Levels.BEACHES[i]);
            this.heights[i] = Levels.parseHeights(Levels.HEIGHTS[i]);
        }
        this.spawnCols = new int[Levels.SPAWNS.length];
        this.spawnRows = new int[Levels.SPAWNS.length];
        for (int i = 0; i < Levels.SPAWNS.length; i++) {
            this.spawnCols[i] = Levels.SPAWNS[i][0];
            this.spawnRows[i] = Levels.SPAWNS[i][1];
        }
        this.player = new Player();
        this.crabs = new ArrayList<>();
        this.gulls = new ArrayList<>();
        this.shells = new ArrayList<>();
        this.lives = STARTING_LIVES;
        this.score = 0;
        this.state = GameState.TITLE;
        loadBeach(0);
    }

    /*
     * Game constructor - builds a single-beach game from a board: places the
     * player and spawns one crab at each 'c' tile on the board, each starting at
     * full lives. Reaching the board's rowboat (after every shell) wins the run.
     */
    public Game(Board board) {
        this(board, new Player());
    }

    /*
     * Second constructor - lets the caller supply a specific player (and thus a
     * starting position) for a single-beach game. The board doubles as the only
     * beach and the player's position doubles as its spawn. Crabs are spawned
     * from 'c' tiles, shells from 's' tiles, and the rowboat from its 'R' tile.
     */
    public Game(Board board, Player player) {
        // Hand-built test boards have no authored heights: give them flat,
        // highest ground so the tide never floods them and existing rules hold.
        this(board, highGround(board), player);
    }

    /*
     * Third single-beach constructor - like Game(Board, Player), but with an
     * authored height grid (one row per board row, 1-5) so tests can build tiny
     * beaches that actually flood as the tide rises.
     */
    public Game(Board board, int[][] beachHeights, Player player) {
        this.boards = new Board[] { board };
        this.heights = new int[][][] { beachHeights };
        this.spawnCols = new int[] { player.getCol() };
        this.spawnRows = new int[] { player.getRow() };
        this.player = player;
        this.crabs = new ArrayList<>();
        this.gulls = new ArrayList<>();
        this.shells = new ArrayList<>();
        this.lives = STARTING_LIVES;
        this.score = 0;
        this.state = GameState.TITLE;
        loadBeach(0);
    }

    /*
     * Multi-beach constructor - builds a campaign from the given boards and their
     * parallel spawn tiles. Handy for testing the progression/switching logic with
     * tiny hand-built maps so a test does not depend on the shipped Levels. The
     * player starts on Beach 1's spawn and the run begins on the title screen.
     */
    public Game(Board[] boards, int[] spawnCols, int[] spawnRows) {
        this.boards = boards;
        // Same as the single-board constructor: hand-built campaign boards get flat
        // highest ground so they never flood unless a test supplies authored heights.
        this.heights = new int[boards.length][][];
        for (int i = 0; i < boards.length; i++) {
            this.heights[i] = highGround(boards[i]);
        }
        this.spawnCols = spawnCols;
        this.spawnRows = spawnRows;
        this.player = new Player();
        this.crabs = new ArrayList<>();
        this.gulls = new ArrayList<>();
        this.shells = new ArrayList<>();
        this.lives = STARTING_LIVES;
        this.score = 0;
        this.state = GameState.TITLE;
        loadBeach(0);
    }

    /*
     * Loads the beach at the given campaign index: it becomes the active board
     * and fresh crabs, gulls, and shells are spawned from its tiles, the player
     * is moved to that beach's spawn, the turn counter resets, and the player
     * gets a full set of lives (lives are per beach). The score and the screen
     * state are deliberately left untouched so callers can either carry the
     * score across beaches (advance) or reset it (resetLevel).
     */
    private void loadBeach(int index) {
        currentBeach = index;
        // Lives are per beach: every beach starts with a full set.
        lives = STARTING_LIVES;
        board = boards[index];
        crabs.clear();
        for (int[] spawn : board.findCrabSpawns()) {
            crabs.add(new Crab(spawn[0], spawn[1]));
        }
        gulls.clear();
        for (int[] spawn : board.findGullSpawns()) {
            gulls.add(new Gull(spawn[0], spawn[1]));
        }
        shells.clear();
        shells.addAll(board.findShells());
        totalShells = shells.size();
        rowboat = board.findRowboat();
        startCol = spawnCols[index];
        startRow = spawnRows[index];
        player.setPosition(startCol, startRow);
        turnCount = 0;
        // Reset the tide to its starting level on every new beach.
        tideLevel = STARTING_TIDE;
        // Recompute which tiles the current tide submerges on this beach.
        refreshFlood();
    }

    /*
     * Recomputes which tiles the current tide submerges on the active beach, and
     * rebuilds the board crabs and gulls move on so flooded tiles block them like
     * rocks.
     */
    private void refreshFlood() {
        flooded = computeFlood(board, heights[currentBeach], tideLevel, rowboat);
        String[] rows = new String[board.getHeight()];
        for (int row = 0; row < rows.length; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = 0; col < board.getWidth(); col++) {
                line.append(flooded[row][col] ? '#' : board.getTile(col, row));
            }
            rows[row] = line.toString();
        }
        creatureBoard = new Board(rows);
    }

    /*
     * Builds a height grid of the same shape as the board filled with the highest
     * ground (5), so a board with no authored heights never floods. Used by the
     * hand-built test constructors.
     */
    private static int[][] highGround(Board board) {
        int[][] h = new int[board.getHeight()][board.getWidth()];
        for (int row = 0; row < h.length; row++) {
            for (int col = 0; col < h[row].length; col++) {
                h[row][col] = 5;
            }
        }
        return h;
    }

    /*
     * Flood-fills the sea (BFS) over the given beach and returns the land tiles
     * the water actually submerges. A tile is submerged only when BOTH hold: its
     * height is at or below tideLevel, AND it is orthogonally connected to the
     * open sea through a chain of water or other submerged tiles. This means a
     * low pocket ringed by high ground stays dry, and a low tile touching the sea
     * only across a rock also stays dry (rocks block water like the highest land).
     *
     * The search is seeded from every open-water '~' tile. Rocks ('#') and tiles
     * that are too high are never entered, so they wall the water off. The rowboat
     * tile and the sand tile directly beneath it are protected: water can neither
     * submerge them nor pass through them, which keeps the boat boardable and the
     * final step onto it dry. The result is the shallow-water overlay used both to
     * block the player (see isFlooded) and to shade the map in Art.
     */
    public static boolean[][] computeFlood(Board board, int[][] heights, int tideLevel, int[] rowboat) {
        int h = board.getHeight();
        int w = board.getWidth();
        boolean[][] submerged = new boolean[h][w];
        boolean[][] reached = new boolean[h][w];
        ArrayDeque<int[]> queue = new ArrayDeque<>();

        // Seed from every open-water tile so the search knows where the sea is.
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                if (board.getTile(col, row) == '~') {
                    reached[row][col] = true;
                    queue.add(new int[] { col, row });
                }
            }
        }

        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int col = cur[0];
            int row = cur[1];
            for (int[] d : dirs) {
                int nc = col + d[0];
                int nr = row + d[1];
                if (nr < 0 || nr >= h || nc < 0 || nc >= w || reached[nr][nc]) {
                    continue;
                }
                // The rowboat and the sand beneath it are protected high ground:
                // water stops dead at them and never flows past.
                if (isProtected(rowboat, nc, nr)) {
                    continue;
                }
                char tile = board.getTile(nc, nr);
                if (tile == '~') {
                    reached[nr][nc] = true;
                    queue.add(new int[] { nc, nr });
                } else if (tile != '#' && heights[nr][nc] <= tideLevel) {
                    // Low land connected to the sea: it goes under.
                    reached[nr][nc] = true;
                    submerged[nr][nc] = true;
                    queue.add(new int[] { nc, nr });
                }
                // Rocks and high land are left unreached, walling the water off.
            }
        }
        return submerged;
    }

    // True for the rowboat tile and the sand tile directly beneath it.
    private static boolean isProtected(int[] rowboat, int col, int row) {
        return rowboat != null
                && col == rowboat[0]
                && (row == rowboat[1] || row == rowboat[1] + 1);
    }

    // Returns the current tide level (rises over time, capped at MAX_TIDE).
    public int getTideLevel() {
        return tideLevel;
    }

    // Returns true if the tile is submerged and therefore impassable to the player.
    public boolean isFlooded(int col, int row) {
        if (row < 0 || row >= flooded.length || col < 0 || col >= flooded[0].length) {
            return false;
        }
        return flooded[row][col];
    }

    // Returns the authored height (1-5) of the given tile on the active beach.
    public int heightAt(int col, int row) {
        int[][] beachHeights = heights[currentBeach];
        if (row < 0 || row >= beachHeights.length || col < 0 || col >= beachHeights[0].length) {
            return 5;
        }
        return beachHeights[row][col];
    }

    /*
     * Plays one turn: the player steps by the given deltas (only if walkable).
     * If the player lands on a collectible shell, that shell disappears and the
     * score goes up by one. If the player lands on the rowboat with every shell
     * on the current beach already collected, the beach is complete: a later
     * beach auto-loads (full lives, score carried over) and the turn ends, or - on the
     * final beach - the whole run is won (the crabs and gulls do not get to move
     * that turn). Landing on the rowboat early does nothing special. Otherwise
     * every crab then takes its turn, and every gull steps one tile toward the
     * player on every second turn. A crab or gull costs the player one life if it
     * ends the turn on the player's tile, or if the player actually moved and
     * ended on the tile it started the turn on (which also covers the two of them
     * swapping tiles, and covers walking into a gull that did not move this turn).
     * A player who never moved is only hit by the landing check, never by the
     * stepped-onto check. Each crab and gull can cost at most one life per turn.
     * A gull that was already sitting on the player's tile at the start of the
     * turn costs no additional life: its catch was counted on an earlier turn, so
     * one catch costs exactly one life even while the player stays put and the
     * gull keeps resting on them. Does nothing on the title screen or once the
     * game is over or won.
     */
    public void takeTurn(int dCol, int dRow) {
        if (state != GameState.PLAYING) {
            return;
        }
        turnCount++;
        // The tide rises by one every TIDE_RISE_INTERVAL turns, stopping at
        // MAX_TIDE. When it rises, recompute which tiles are submerged so the
        // new flood applies to this and all later turns.
        if (turnCount % TIDE_RISE_INTERVAL == 0 && tideLevel < MAX_TIDE) {
            tideLevel++;
            refreshFlood();
        }

        // If the water now covers the player's tile, the player loses one life
        // and is swept back to the beach's start tile. The swept player does not
        // also take a step this turn. Losing the last life ends the game at once.
        boolean sweptBack = false;
        if (isFlooded(player.getCol(), player.getRow())) {
            loseLife();
            player.setPosition(startCol, startRow);
            sweptBack = true;
            if (state != GameState.PLAYING) {
                return;
            }
        }

        int playerStartCol = player.getCol();
        int playerStartRow = player.getRow();

        // The player may step only onto a tile that is both walkable sand and not
        // currently submerged by the tide. A flooded tile blocks movement exactly
        // like water. (Board.isWalkable is intentionally left untouched; the tide
        // is a rule owned here in Game.)
        int destCol = playerStartCol + dCol;
        int destRow = playerStartRow + dRow;
        if (!sweptBack && board.isWalkable(destCol, destRow) && !isFlooded(destCol, destRow)) {
            player.move(dCol, dRow, board);
        }
        boolean playerMoved = player.getCol() != playerStartCol || player.getRow() != playerStartRow;

        collectShellAtPlayer();

        if (atRowboat() && allShellsCollected()) {
            // Beach complete. Auto-load the next one (full lives, keeping the score),
            // or win the whole run if this was the last beach.
            if (currentBeach < boards.length - 1) {
                loadBeach(currentBeach + 1);
            } else {
                state = GameState.WON;
            }
            return;
        }

        for (Crab crab : crabs) {
            int crabStartCol = crab.getCol();
            int crabStartRow = crab.getRow();

            // Crabs move on the flood-aware board, so they turn around at
            // flooded tiles the same way they do at rocks.
            crab.move(creatureBoard);

            if (hitsPlayer(crab, crabStartCol, crabStartRow, playerMoved)) {
                loseLife();
            }
        }

        // Gulls only advance one tile every second turn, but their collision is
        // checked every turn so a player walking into a resting gull still loses
        // a life.
        boolean gullMoves = (turnCount % 2 == 0);
        for (Gull gull : gulls) {
            int gullStartCol = gull.getCol();
            int gullStartRow = gull.getRow();

            // A gull already on the player at the start of the turn was caught
            // on an earlier turn; skip the check so it does not drain a second
            // life while the player stays put (one catch = one life).
            boolean gullOnPlayerAtStart =
                    gullStartCol == playerStartCol && gullStartRow == playerStartRow;

            if (gullMoves) {
                // Gulls also move on the flood-aware board, so a flooded tile
                // blocks them like a rock.
                gull.move(player.getCol(), player.getRow(), creatureBoard);
            }

            if (!gullOnPlayerAtStart && hitsPlayer(gull, gullStartCol, gullStartRow, playerMoved)) {
                loseLife();
            }
        }
    }

    /*
     * Removes any shell sitting on the player's current tile and adds one point
     * per removed shell to the score. Only one shell can occupy a tile, so at
     * most one point is collected per turn.
     */
    private void collectShellAtPlayer() {
        for (int i = 0; i < shells.size(); i++) {
            int[] shell = shells.get(i);
            if (shell[0] == player.getCol() && shell[1] == player.getRow()) {
                shells.remove(i);
                score++;
                break;
            }
        }
    }

    // Returns true if the player is standing on the current beach's rowboat tile.
    private boolean atRowboat() {
        return rowboat != null
                && player.getCol() == rowboat[0] && player.getRow() == rowboat[1];
    }

    // Returns true once every shell on the current beach has been collected.
    private boolean allShellsCollected() {
        return shells.isEmpty();
    }

    /*
     * Returns true if the given crab touched the player during this turn: the
     * player walked onto the crab's starting tile (head-on or from behind), or
     * the crab finished on the player's tile. Checked per crab so a single
     * touch costs only one life even when both are true. The "stepped onto the
     * crab" case only counts when the player actually moved this turn, so a
     * stationary player is never penalized just because a crab began (and then
     * walked off) the player's tile.
     */
    private boolean hitsPlayer(Crab crab, int crabStartCol, int crabStartRow, boolean playerMoved) {
        boolean playerSteppedOnCrab = playerMoved
                && player.getCol() == crabStartCol && player.getRow() == crabStartRow;
        boolean crabLandedOnPlayer = crab.getCol() == player.getCol() && crab.getRow() == player.getRow();
        return playerSteppedOnCrab || crabLandedOnPlayer;
    }

    /*
     * Gull version of the touch check, mirroring the crab one: the player walked
     * onto the gull's starting tile (head-on, from behind, or into a gull resting
     * this turn), or the gull finished on the player's tile. Checked per gull so
     * a single touch costs only one life even when both are true. The stepped-onto
     * case only counts when the player actually moved this turn.
     */
    private boolean hitsPlayer(Gull gull, int gullStartCol, int gullStartRow, boolean playerMoved) {
        boolean playerSteppedOnGull = playerMoved
                && player.getCol() == gullStartCol && player.getRow() == gullStartRow;
        boolean gullLandedOnPlayer = gull.getCol() == player.getCol() && gull.getRow() == player.getRow();
        return playerSteppedOnGull || gullLandedOnPlayer;
    }

    /*
     * Subtracts one life, floored at zero. Losing the last one moves the game
     * to the LOST screen.
     */
    public void loseLife() {
        if (lives > 0) {
            lives--;
            if (lives == 0) {
                state = GameState.LOST;
            }
        }
    }

    // Returns true when the player is out of lives.
    public boolean isGameOver() {
        return lives <= 0;
    }

    // Returns true when the player has finished the final beach and won.
    public boolean isWon() {
        return state == GameState.WON;
    }

    // Method to get the current screen state of the game
    public GameState getState() {
        return state;
    }

    // Moves the game from the title screen to active play. No-op in any state.
    public void startGame() {
        if (state == GameState.TITLE) {
            state = GameState.PLAYING;
        }
    }

    /*
     * Handles the Enter key: from the title screen it starts the game, from
     * the win or lose screen it restarts the whole campaign from Beach 1 and
     * returns to the title screen, and during play it does nothing.
     */
    public void pressEnter() {
        switch (state) {
            case TITLE:
                startGame();
                break;
            case WON:
            case LOST:
                resetLevel();
                break;
            default:
                break;
        }
    }

    /*
     * Testing shortcut bound to the N key: while playing, advance to the next
     * beach (full lives, score carried over). On the final beach there is no next
     * beach, so it triggers the run's win screen instead. Does nothing on the
     * title, win, or lose screens.
     */
    public void pressN() {
        if (state != GameState.PLAYING) {
            return;
        }
        if (currentBeach < boards.length - 1) {
            loadBeach(currentBeach + 1);
        } else {
            state = GameState.WON;
        }
    }

    /*
     * Restarts the campaign from Beach 1: the active board is rebuilt to its
     * starting configuration (player on the spawn tile, fresh crabs, gulls, and
     * shells), lives are refilled, the score resets to zero, and the screen goes
     * back to TITLE.
     */
    public void resetLevel() {
        loadBeach(0);
        lives = STARTING_LIVES;
        score = 0;
        state = GameState.TITLE;
    }

    // Method to get the active board
    public Board getBoard() {
        return board;
    }

    // Method to get the player
    public Player getPlayer() {
        return player;
    }

    // Method to get the list of crabs
    public ArrayList<Crab> getCrabs() {
        return crabs;
    }

    // Method to get the list of seagulls
    public ArrayList<Gull> getGulls() {
        return gulls;
    }

    // Method to get the current number of lives
    public int getLives() {
        return lives;
    }

    // Method to get the current score (shells collected across all beaches)
    public int getScore() {
        return score;
    }

    // Method to get the list of remaining shells as {col, row} pairs
    public ArrayList<int[]> getShells() {
        return shells;
    }

    // Method to get the current beach's rowboat position as {col, row}, or null
    public int[] getRowboat() {
        return rowboat;
    }

    // Method to get how many shells the current beach started with (the "Y" in "X/Y")
    public int getTotalShells() {
        return totalShells;
    }

    /*
     * Method to get how many shells have been collected on the current beach
     * (the "X" in "X/Y"). This is per-beach, so it restarts at zero whenever a
     * new beach loads, unlike the score which accumulates across the campaign.
     */
    public int getShellsCollected() {
        return totalShells - shells.size();
    }

    // Returns the 1-based number of the beach currently being played (for the HUD).
    public int getBeachNumber() {
        return currentBeach + 1;
    }

    // Returns the total number of beaches in the campaign (for the HUD).
    public int getBeachCount() {
        return boards.length;
    }
}
