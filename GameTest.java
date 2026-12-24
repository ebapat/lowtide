import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * GameTest class
 * Unit tests for the non-GUI crab, board-spawn, and game/lives logic.
 * The crab logic is checked against tiny hand-built maps so the tests do not
 * depend on the default beach layout.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 11, 2026
 */
public class GameTest {

    // Builds a 5-wide, 3-tall board from a single top row, rest sand.
    private Board boardFromTopRow(String topRow) {
        String[] map = {
            topRow,
            ".....",
            "....."
        };
        return new Board(map);
    }

    /*
     * A crab moves one tile to the right each turn.
     */
    @Test
    public void testCrabMovesRightOneCell() {
        Board board = boardFromTopRow("..c.."); // crab spawn at col 2, row 0
        Crab crab = new Crab(2, 0);

        crab.move(board);

        assertEquals(3, crab.getCol());
        assertEquals(0, crab.getRow());
    }

    /*
     * A crab reverses direction at the right edge and stays put that turn.
     */
    @Test
    public void testCrabReversesAtRightEdge() {
        Board board = boardFromTopRow("....c"); // crab at col 4, last column
        Crab crab = new Crab(4, 0);             // facing right

        crab.move(board);

        // Could not move right off the map: stays and flips left.
        assertEquals(4, crab.getCol());
        assertEquals(-1, crab.getDir());
    }

    /*
     * A crab reverses direction when a rock blocks the way.
     */
    @Test
    public void testCrabReversesAtRock() {
        Board board = boardFromTopRow(".c#.."); // crab at col 1, rock at col 2
        Crab crab = new Crab(1, 0);             // facing right into the rock

        crab.move(board);

        assertEquals(1, crab.getCol());
        assertEquals(-1, crab.getDir());
    }

    /*
     * A crab bounces back and forth along a row between the edges.
     */
    @Test
    public void testCrabBouncesAlongRow() {
        Board board = boardFromTopRow(".c..."); // crab at col 1, row 0
        Crab crab = new Crab(1, 0);             // facing right

        crab.move(board);            // 1 -> 2
        assertEquals(2, crab.getCol());
        crab.move(board);            // 2 -> 3
        assertEquals(3, crab.getCol());
        crab.move(board);            // 3 -> 4
        assertEquals(4, crab.getCol());
        crab.move(board);            // blocked by edge, stays 4, faces left
        assertEquals(4, crab.getCol());
        crab.move(board);            // 4 -> 3 going left
        assertEquals(3, crab.getCol());
        assertEquals(0, crab.getRow()); // never changed rows
    }

    /*
     * A crab spawn tile 'c' is walkable, so the player and crabs can stand on it.
     */
    @Test
    public void testCrabSpawnTileIsWalkable() {
        Board board = boardFromTopRow("..c..");
        assertTrue(board.isWalkable(2, 0));
    }

    /*
     * The game spawns one crab for every 'c' tile on the board.
     */
    @Test
    public void testGameSpawnsCrabPerSpawnTile() {
        String[] map = {
            "c.c..",
            ".....",
            "..c.."
        };
        Game game = new Game(new Board(map), new Player(0, 0));

        assertEquals(3, game.getCrabs().size());
    }

    /*
     * The player starts with the documented number of lives and is not over.
     */
    @Test
    public void testGameStartsWithThreeLives() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));

        assertEquals(3, game.getLives());
        assertFalse(game.isGameOver());
    }

    /*
     * When a crab ends its turn on the player's tile, the player loses a life.
     * The player is nudged with an out-of-bounds move so it stays put while the
     * crab steps into it.
     */
    @Test
    public void testCrabLandingOnPlayerCostsALife() {
        Board board = boardFromTopRow("..c..");   // crab at col 2, row 0
        Player player = new Player(3, 0);         // directly right of the crab
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(0, -1);                     // player tries to move off the top: blocked, stays

        assertEquals(2, game.getLives());         // crab stepped onto the player
    }

    /*
     * A player who stays put after being hit is not penalized again the next
     * turn: the crab started that turn on the player's tile and then walked
     * away, and since the player did not move this turn, no step-on hit is
     * counted. Exactly one life is lost for the original hit.
     */
    @Test
    public void testStayingPutAfterCrabHitCostsOnlyOneLife() {
        Board board = boardFromTopRow("..c..");   // crab at col 2, row 0, facing right
        Player player = new Player(3, 0);         // directly in the crab's path
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(0, -1);                     // blocked move: player stays, crab steps onto it
        assertEquals(2, game.getLives());         // the landing hit costs one life

        game.takeTurn(0, -1);                     // blocked again: the crab now walks off the player

        assertEquals(2, game.getLives());         // no second hit for a player that never moved
        assertEquals(4, game.getCrabs().get(0).getCol());
    }

    /*
     * Walking head-on into a crab costs a life even though the two swap tiles,
     * so neither ends the turn on the other's starting square occupied.
     */
    @Test
    public void testWalkingHeadOnIntoCrabCostsALife() {
        Board board = boardFromTopRow("..c..");   // crab at col 2, row 0, facing right
        Player player = new Player(3, 0);        // directly in the crab's path
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(-1, 0);                    // player steps left into the crab's tile

        // They swapped tiles: the player is now at col 2, the crab at col 3.
        assertEquals(2, player.getCol());
        assertEquals(2, game.getLives());        // exactly one life, not two
    }

    /*
     * Walking onto a crab from behind costs a life even though the crab steps
     * away the same turn, so they never share a tile at the end.
     */
    @Test
    public void testWalkingOntoCrabFromBehindCostsALife() {
        Board board = boardFromTopRow("..c..");   // crab at col 2, row 0, facing right
        Player player = new Player(1, 0);        // directly behind the crab
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(1, 0);                     // player steps right onto the crab's tile

        // The crab walked away to col 3; no overlap remains, but the touch still counts.
        assertEquals(2, player.getCol());
        assertEquals(3, game.getCrabs().get(0).getCol());
        assertEquals(2, game.getLives());        // exactly one life
    }

    /*
     * Losing all lives ends the game.
     */
    @Test
    public void testGameOverAfterLosingAllLives() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));

        game.loseLife();
        game.loseLife();
        assertFalse(game.isGameOver());
        game.loseLife();

        assertEquals(0, game.getLives());
        assertTrue(game.isGameOver());
    }

    /*
     * Lives never drop below zero.
     */
    @Test
    public void testLivesDoNotGoBelowZero() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));

        game.loseLife();
        game.loseLife();
        game.loseLife();
        game.loseLife(); // past zero: should be ignored

        assertEquals(0, game.getLives());
    }

    /*
     * Turns are ignored once the game is over, so nothing keeps getting deducted.
     */
    @Test
    public void testTakeTurnDoesNothingAfterGameOver() {
        Board board = boardFromTopRow("..c..");   // a crab sits next to the player
        Player player = new Player(3, 0);
        Game game = new Game(board, player);
        game.startGame();

        // Drain lives directly, then confirm a turn cannot make it worse.
        game.loseLife();
        game.loseLife();
        game.loseLife();
        assertTrue(game.isGameOver());

        game.takeTurn(1, 0);

        assertEquals(0, game.getLives());
    }

    /*
     * A shell tile 's' is walkable, so the player can stand on it.
     */
    @Test
    public void testShellTileIsWalkable() {
        Board board = boardFromTopRow("..s..");
        assertTrue(board.isWalkable(2, 0));
    }

    /*
     * The rowboat tile 'R' is walkable, so the player can reach it.
     */
    @Test
    public void testRowboatTileIsWalkable() {
        Board board = boardFromTopRow("..R..");
        assertTrue(board.isWalkable(2, 0));
    }

    /*
     * The game spawns one shell for every 's' tile on the board.
     */
    @Test
    public void testGameSpawnsShellPerShellTile() {
        String[] map = {
            "s.s..",
            ".....",
            "..s.."
        };
        Game game = new Game(new Board(map), new Player(0, 0));

        assertEquals(3, game.getShells().size());
    }

    /*
     * Moving onto a shell removes it and raises the score by one.
     */
    @Test
    public void testMovingOntoShellCollectsItAndScores() {
        Board board = boardFromTopRow(".s...");   // shell at col 1, row 0
        Player player = new Player(0, 0);
        Game game = new Game(board, player);
        game.startGame();

        assertEquals(0, game.getScore());

        game.takeTurn(1, 0);                     // step right onto the shell

        assertEquals(1, game.getScore());
        assertEquals(0, game.getShells().size()); // shell disappeared
    }

    /*
     * Collecting the same shell twice is impossible: the score does not increase
     * on a later turn while the player sits on the now-empty tile.
     */
    @Test
    public void testShellCollectedOnlyOnce() {
        Board board = boardFromTopRow(".s...");   // shell at col 1, row 0
        Player player = new Player(0, 0);
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(1, 0);                     // collect the shell: score 1
        game.takeTurn(0, 1);                     // step down onto the empty row
        game.takeTurn(0, -1);                    // step back onto the old shell tile

        assertEquals(1, game.getScore());        // no double-count
    }

    /*
     * Reaching the rowboat wins the game.
     */
    @Test
    public void testReachingRowboatWins() {
        Board board = boardFromTopRow("..R..");   // rowboat at col 2, row 0
        Player player = new Player(1, 0);
        Game game = new Game(board, player);
        game.startGame();

        assertFalse(game.isWon());

        game.takeTurn(1, 0);                     // step right onto the rowboat

        assertTrue(game.isWon());
    }

    /*
     * A shell collected on the same turn as a move toward the rowboat is counted
     * in the score before the win is registered.
     */
    @Test
    public void testScorePersistsOnWinningTurn() {
        String[] map = {
            ".sR",
            "..."
        };
        Game game = new Game(new Board(map), new Player(0, 0));
        game.startGame();

        game.takeTurn(1, 0);                     // onto the shell: score 1
        game.takeTurn(1, 0);                     // onto the rowboat: win

        assertEquals(1, game.getScore());
        assertTrue(game.isWon());
    }

    /*
     * Once the game is won, further turns are ignored so the state is frozen.
     */
    @Test
    public void testTakeTurnDoesNothingAfterWin() {
        Board board = boardFromTopRow(".R..");   // rowboat at col 1, row 0
        Player player = new Player(0, 0);
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(1, 0);                     // step onto the rowboat: win
        assertTrue(game.isWon());

        game.takeTurn(0, 1);                     // ignored: the game is already won

        // The player's position and lives are frozen after the win.
        assertEquals(1, game.getPlayer().getCol());
        assertEquals(0, game.getPlayer().getRow());
        assertEquals(3, game.getLives());
    }

    /*
     * The total shell count reflects every 's' tile the level started with.
     */
    @Test
    public void testTotalShellsCountsEveryShellTile() {
        String[] map = {
            "s.s..",
            ".....",
            "..s.."
        };
        Game game = new Game(new Board(map), new Player(0, 0));

        assertEquals(3, game.getTotalShells());
    }

    /*
     * Reaching the rowboat while a shell is still on the beach does NOT win: the
     * rowboat does nothing until every shell is collected.
     */
    @Test
    public void testRowboatDoesNotWinBeforeAllShellsCollected() {
        String[] map = {
            ".R",
            "s."
        };
        Player player = new Player(0, 0);
        Game game = new Game(new Board(map), player);
        game.startGame();

        game.takeTurn(1, 0);                     // step right onto the rowboat, shell still on map

        assertFalse(game.isWon());               // the rowboat should do nothing yet
        assertEquals(0, game.getScore());         // no shell collected
        assertEquals(1, game.getPlayer().getCol()); // player is standing on the rowboat
        assertEquals(0, game.getPlayer().getRow());
    }

    /*
     * Standing on the rowboat early, then collecting the last shell, does not win
     * on the collecting turn: the win only registers on a later turn when the
     * player is on the rowboat with the shells cleared.
     */
    @Test
    public void testWinsAfterCollectingAllShellsThenOnRowboat() {
        String[] map = {
            ".R",
            ".s"
        };
        Player player = new Player(0, 0);
        Game game = new Game(new Board(map), player);
        game.startGame();

        game.takeTurn(1, 0);                     // onto the rowboat, but a shell remains
        assertFalse(game.isWon());

        game.takeTurn(0, 1);                     // step down onto the shell: collect it
        assertEquals(1, game.getScore());
        assertEquals(0, game.getShells().size());
        assertFalse(game.isWon());               // collected the last shell but not on the rowboat

        game.takeTurn(0, -1);                    // step back up onto the rowboat
        assertTrue(game.isWon());                // now every shell is gone: this wins
    }

    /*
     * A gull spawn tile 'g' is walkable, so the player can stand on it.
     */
    @Test
    public void testGullSpawnTileIsWalkable() {
        Board board = boardFromTopRow("..g..");
        assertTrue(board.isWalkable(2, 0));
    }

    /*
     * The game spawns one gull for every 'g' tile on the board.
     */
    @Test
    public void testGameSpawnsGullPerSpawnTile() {
        String[] map = {
            "g.g..",
            ".....",
            "..g.."
        };
        Game game = new Game(new Board(map), new Player(0, 0));

        assertEquals(3, game.getGulls().size());
    }

    /*
     * A gull steps one tile toward the player, closing the larger (here
     * horizontal) gap first.
     */
    @Test
    public void testGullMovesHorizontallyTowardPlayer() {
        Board board = boardFromTopRow(".....");   // open sand
        Gull gull = new Gull(0, 0);

        gull.move(4, 0, board);                   // player four tiles to the right

        assertEquals(1, gull.getCol());
        assertEquals(0, gull.getRow());
    }

    /*
     * When the vertical gap is larger than the horizontal one, the gull closes
     * the vertical gap (rows) first, prioritizing the direction that reduces the
     * distance the most.
     */
    @Test
    public void testGullPrefersTheLargerVerticalGap() {
        String[] map = {
            ".....",
            ".....",
            ".....",
            ".....",
            "....."
        };
        Board board = new Board(map);
        Gull gull = new Gull(0, 0);

        gull.move(1, 3, board);                   // player is down 3 but only right 1

        assertEquals(0, gull.getCol());
        assertEquals(1, gull.getRow());           // stepped vertically, the bigger gap
    }

    /*
     * A gull cannot move onto a rock, so when its preferred (horizontal) step is
     * blocked it falls back to the other axis instead.
     */
    @Test
    public void testGullAvoidsRockByUsingOtherAxis() {
        String[] map = {
            ".#...",                               // rock directly right of the gull
            "....."
        };
        Board board = new Board(map);
        Gull gull = new Gull(0, 0);

        gull.move(2, 1, board);                   // horizontal gap 2 preferred, but a rock blocks it

        assertEquals(0, gull.getCol());
        assertEquals(1, gull.getRow());           // fell back to the vertical step
    }

    /*
     * A gull will not step onto a rock even when that is its only direction toward
     * the player: it stays put rather than crossing it.
     */
    @Test
    public void testGullStaysPutWhenOnlyStepIsARock() {
        String[] map = {
            ".#..."                                // rock between gull and player, same row
        };
        Board board = new Board(map);
        Gull gull = new Gull(0, 0);

        gull.move(2, 0, board);                   // only a horizontal step exists, and it is a rock

        assertEquals(0, gull.getCol());
        assertEquals(0, gull.getRow());
    }

    /*
     * Gulls fly, so unlike crabs they cross water: a gull happily steps over a
     * water tile toward the player.
     */
    @Test
    public void testGullFliesOverWater() {
        String[] map = {
            "~...."                                // water directly right of the gull
        };
        Board board = new Board(map);
        Gull gull = new Gull(0, 0);

        gull.move(2, 0, board);

        assertEquals(1, gull.getCol());           // stepped over the water
        assertEquals(0, gull.getRow());
    }

    /*
     * A gull only advances on every second turn: it stays put after the first
     * turn and steps onto the (stationary) player on the second.
     */
    @Test
    public void testGullMovesOnlyEveryTwoTurns() {
        Board board = boardFromTopRow("g....");    // gull at col 0, row 0
        Player player = new Player(1, 0);          // right beside the gull
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(0, -1);                      // blocked move: turn 1, odd, gull rests
        assertEquals(3, game.getLives());          // no hit yet
        assertEquals(0, game.getGulls().get(0).getCol());

        game.takeTurn(0, -1);                      // blocked move: turn 2, even, gull steps on

        assertEquals(2, game.getLives());          // gull landed on the player
        assertEquals(1, game.getGulls().get(0).getCol());
    }

    /*
     * Walking into a gull costs a life. On an odd turn the gull is resting, so
     * the collision comes purely from the player stepping onto the gull's tile.
     */
    @Test
    public void testWalkingIntoGullCostsALife() {
        Board board = boardFromTopRow("..g..");    // gull at col 2, row 0
        Player player = new Player(1, 0);          // one tile left of the gull
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(1, 0);                       // step right onto the resting gull (turn 1, odd)

        assertEquals(2, game.getLives());          // exactly one life
        assertEquals(2, player.getCol());
        assertEquals(2, game.getGulls().get(0).getCol());
    }

    /*
     * A gull that ends a (moving) turn on the player's tile costs a life the same
     * way a crab does, and only once for that turn.
     */
    @Test
    public void testGullLandingOnPlayerCostsALife() {
        Board board = boardFromTopRow("g....");    // gull at col 0, row 0
        Player player = new Player(1, 0);
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(0, -1);                      // turn 1: gull rests
        game.takeTurn(0, -1);                      // turn 2: gull steps onto player

        assertEquals(2, game.getLives());          // only one life lost on the landing turn
    }

    /*
     * When a gull lands on the player and the player then stays still for several
     * turns, the gull keeps resting on the player's tile but only costs one life:
     * the catch is counted once, and a gull already on the player at the start of
     * a turn does not drain another life.
     */
    @Test
    public void testGullOnStayingPlayerCostsOnlyOneLife() {
        Board board = boardFromTopRow("g....");    // gull at col 0, row 0
        Player player = new Player(1, 0);          // one tile to the gull's right
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(0, -1);                      // turn 1: blocked, gull rests
        game.takeTurn(0, -1);                      // turn 2: blocked, gull steps onto the player
        assertEquals(2, game.getLives());          // the landing costs one life

        game.takeTurn(0, -1);                      // turn 3: player stays, gull still on top
        game.takeTurn(0, -1);                      // turn 4: gull would move but is already on the player
        game.takeTurn(0, -1);                      // turn 5: player keeps staying put

        assertEquals(2, game.getLives());          // no additional lives lost
        assertEquals(1, player.getCol());          // player never moved
        assertEquals(0, player.getRow());
        assertEquals(1, game.getGulls().get(0).getCol()); // gull still perched on the player
    }

    /*
     * A freshly built game starts on the title screen.
     */
    @Test
    public void testGameStartsOnTitleScreen() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));

        assertEquals(Game.GameState.TITLE, game.getState());
    }

    /*
     * Pressing Enter on the title screen moves the game into active play.
     */
    @Test
    public void testEnterOnTitleStartsTheGame() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));

        game.pressEnter();

        assertEquals(Game.GameState.PLAYING, game.getState());
    }

    /*
     * Arrow turns are ignored while the game is still on the title screen, so
     * the player cannot move before pressing Enter.
     */
    @Test
    public void testTurnsIgnoredOnTitleScreen() {
        Board board = boardFromTopRow("....");
        Player player = new Player(0, 0);
        Game game = new Game(board, player);

        game.takeTurn(1, 0);                       // never left the title screen

        assertEquals(0, player.getCol());          // player did not move
        assertEquals(Game.GameState.TITLE, game.getState());
    }

    /*
     * Pressing Enter during active play does nothing: the game keeps playing.
     */
    @Test
    public void testEnterDuringPlayDoesNothing() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));
        game.startGame();

        game.pressEnter();

        assertEquals(Game.GameState.PLAYING, game.getState());
    }

    /*
     * Reaching the rowboat with every shell collected moves the game to WON.
     */
    @Test
    public void testWinningMovesStateToWon() {
        Board board = boardFromTopRow(".R..");      // rowboat at col 1, row 0
        Player player = new Player(0, 0);
        Game game = new Game(board, player);
        game.startGame();

        game.takeTurn(1, 0);                       // step onto the rowboat: win

        assertEquals(Game.GameState.WON, game.getState());
        assertTrue(game.isWon());
    }

    /*
     * Losing the last life moves the game to LOST.
     */
    @Test
    public void testLosingAllLivesMovesStateToLost() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));
        game.startGame();

        game.loseLife();
        game.loseLife();
        assertEquals(Game.GameState.PLAYING, game.getState()); // still alive
        game.loseLife();

        assertEquals(Game.GameState.LOST, game.getState());
        assertTrue(game.isGameOver());
    }

    /*
     * Turns are ignored once the game has reached the LOST screen, so the
     * player cannot keep playing after a game over.
     */
    @Test
    public void testTurnsIgnoredAfterLost() {
        Board board = boardFromTopRow("..c..");     // crab at col 2, row 0
        Player player = new Player(3, 0);
        Game game = new Game(board, player);
        game.startGame();

        game.loseLife();
        game.loseLife();
        game.loseLife();                           // out of lives: LOST screen
        assertEquals(Game.GameState.LOST, game.getState());

        game.takeTurn(1, 0);                       // should be ignored

        assertEquals(Game.GameState.LOST, game.getState());
    }

    /*
     * Pressing Enter on the win screen returns to the title screen and resets
     * the level: full lives, zero score, and the player back on the spawn tile.
     */
    @Test
    public void testEnterOnWinScreenResetsToTitle() {
        Board board = boardFromTopRow(".R..");
        Player player = new Player(0, 0);
        Game game = new Game(board, player);
        game.startGame();
        game.takeTurn(1, 0);                       // win
        assertEquals(Game.GameState.WON, game.getState());

        game.pressEnter();

        assertEquals(Game.GameState.TITLE, game.getState());
        assertEquals(Game.STARTING_LIVES, game.getLives());
        assertEquals(0, game.getScore());
        assertEquals(0, game.getPlayer().getCol()); // player back at the spawn tile
        assertEquals(0, game.getPlayer().getRow());
    }

    /*
     * Pressing Enter on the lose screen also returns to the title screen and
     * resets the level.
     */
    @Test
    public void testEnterOnLoseScreenResetsToTitle() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));
        game.startGame();
        game.loseLife();
        game.loseLife();
        game.loseLife();                           // LOST screen
        assertEquals(Game.GameState.LOST, game.getState());

        game.pressEnter();

        assertEquals(Game.GameState.TITLE, game.getState());
        assertEquals(Game.STARTING_LIVES, game.getLives());
        assertEquals(0, game.getScore());
    }

    /*
     * Resetting the level brings the shells and every enemy back to their
     * spawn tiles, so the same game instance can be played again.
     */
    @Test
    public void testResetRestoresShellsCrabsAndGulls() {
        String[] map = {
            "s.c..",        // shell at (0,0), crab at (2,0)
            ".....",
            "..g.."         // gull at (2,2)
        };
        Player player = new Player(1, 0);          // spawn just right of the shell
        Game game = new Game(new Board(map), player);
        game.startGame();

        game.takeTurn(-1, 0);                      // step left onto the shell: score 1
        assertEquals(1, game.getScore());
        assertEquals(0, game.getShells().size());

        game.resetLevel();

        assertEquals(Game.GameState.TITLE, game.getState());
        assertEquals(1, game.getShells().size());  // shell respawned from the map
        assertEquals(1, game.getTotalShells());    // level total unchanged
        assertEquals(1, game.getCrabs().size());
        assertEquals(2, game.getCrabs().get(0).getCol()); // crab back at its spawn
        assertEquals(0, game.getCrabs().get(0).getRow());
        assertEquals(1, game.getGulls().size());
        assertEquals(2, game.getGulls().get(0).getCol()); // gull back at its spawn
        assertEquals(2, game.getGulls().get(0).getRow());
        assertEquals(1, game.getPlayer().getCol()); // player back at its spawn
        assertEquals(0, game.getPlayer().getRow());
        assertEquals(0, game.getScore());
        assertEquals(Game.STARTING_LIVES, game.getLives());
    }

    /*
     * Builds a three-beach campaign out of identical tiny maps so progression can
     * be tested without depending on the shipped Levels. Each beach has one shell
     * at (1,0) and a rowboat at (3,1), and the player spawns at (0,0).
     */
    private Game threeBeachCampaign() {
        String[] map = {
            ".s...",
            "...R."
        };
        Board[] boards = { new Board(map), new Board(map), new Board(map) };
        int[] spawnCols = { 0, 0, 0 };
        int[] spawnRows = { 0, 0, 0 };
        return new Game(boards, spawnCols, spawnRows);
    }

    /*
     * Walks the current tiny beach from its spawn to the rowboat, collecting the
     * single shell on the way: right (collect shell), right, down, right (boat).
     * Finishing the beach either auto-advances to the next one or, on the final
     * beach, wins the run.
     */
    private void finishCurrentBeach(Game game) {
        game.takeTurn(1, 0);   // onto the shell: collect it
        game.takeTurn(1, 0);   // further right
        game.takeTurn(0, 1);   // down to the boat's row
        game.takeTurn(1, 0);   // onto the rowboat: beach complete
    }

    /*
     * The shipped default campaign is three beaches long and starts on Beach 1.
     */
    @Test
    public void testDefaultCampaignIsThreeBeachesStartingOnBeachOne() {
        Game game = new Game();

        assertEquals(3, game.getBeachCount());
        assertEquals(1, game.getBeachNumber());
    }

    /*
     * A game built from N boards reports N as its beach count.
     */
    @Test
    public void testBeachCountMatchesNumberOfBoards() {
        String[] map = { "..." };
        Board[] boards = { new Board(map), new Board(map) };
        Game game = new Game(boards, new int[] { 0, 0 }, new int[] { 0, 0 });

        assertEquals(2, game.getBeachCount());
        assertEquals(1, game.getBeachNumber());
    }

    /*
     * Collecting every shell and reaching the rowboat on a non-final beach
     * auto-loads the next beach, keeps the game playing, and adds the shell to
     * the accumulated score.
     */
    @Test
    public void testCompletingBeachAutoLoadsNextAndCarriesScore() {
        Game game = threeBeachCampaign();
        game.startGame();

        finishCurrentBeach(game);

        assertEquals(2, game.getBeachNumber());
        assertEquals(Game.GameState.PLAYING, game.getState());
        assertEquals(1, game.getScore());
    }

    /*
     * Lives are per beach but the score adds up: losing lives on one beach still
     * starts the next beach with a full set, while every shell already collected
     * stays counted.
     */
    @Test
    public void testLivesRefillOnEachBeachButScoreCarriesOver() {
        Game game = threeBeachCampaign();
        game.startGame();

        game.loseLife();           // spend one life on beach 1
        assertEquals(2, game.getLives());
        finishCurrentBeach(game);  // -> beach 2
        assertEquals(Game.STARTING_LIVES, game.getLives(), "full lives on beach 2");
        assertEquals(1, game.getScore());
        assertEquals(2, game.getBeachNumber());

        game.loseLife();
        game.loseLife();           // down to one life on beach 2
        finishCurrentBeach(game);  // -> beach 3
        assertEquals(Game.STARTING_LIVES, game.getLives(), "full lives on beach 3");
        assertEquals(2, game.getScore());
        assertEquals(3, game.getBeachNumber());
    }

    /*
     * The score keeps growing across beaches and only the FINAL beach's rowboat
     * produces the WON screen; earlier beaches just advance.
     */
    @Test
    public void testFinalBeachCompletesTheRunWithWin() {
        Game game = threeBeachCampaign();
        game.startGame();

        finishCurrentBeach(game);  // -> beach 2
        finishCurrentBeach(game);  // -> beach 3
        assertFalse(game.isWon());

        finishCurrentBeach(game);  // last beach's boat: win the whole run

        assertTrue(game.isWon());
        assertEquals(Game.GameState.WON, game.getState());
        assertEquals(3, game.getScore());
    }

    /*
     * The N shortcut advances to the next beach during play (with full lives, like
     * finishing a beach), and pressing it on the final beach triggers the win
     * screen.
     */
    @Test
    public void testPressNAdvancesThroughBeachesThenWins() {
        Game game = threeBeachCampaign();
        game.startGame();

        game.loseLife();           // lives 2, score 0

        game.pressN();             // -> beach 2
        assertEquals(2, game.getBeachNumber());
        game.pressN();             // -> beach 3
        assertEquals(3, game.getBeachNumber());
        assertEquals(Game.STARTING_LIVES, game.getLives());

        game.pressN();             // already on the last beach: win

        assertEquals(Game.GameState.WON, game.getState());
        assertTrue(game.isWon());
    }

    /*
     * The N shortcut is ignored off the play screen, so a player cannot skip a
     * beach from the title screen.
     */
    @Test
    public void testPressNIgnoredOffPlayingScreen() {
        Game game = threeBeachCampaign();  // still on the title screen

        game.pressN();

        assertEquals(1, game.getBeachNumber());
        assertEquals(Game.GameState.TITLE, game.getState());
    }

    /*
     * Pressing Enter on the win screen restarts the whole campaign from Beach 1
     * with full lives and a zero score.
     */
    @Test
    public void testEnterOnWinScreenRestartsFromBeachOne() {
        Game game = threeBeachCampaign();
        game.startGame();
        finishCurrentBeach(game);
        finishCurrentBeach(game);
        finishCurrentBeach(game);          // win on the last beach
        assertEquals(Game.GameState.WON, game.getState());

        game.pressEnter();

        assertEquals(Game.GameState.TITLE, game.getState());
        assertEquals(1, game.getBeachNumber());
        assertEquals(0, game.getScore());
        assertEquals(Game.STARTING_LIVES, game.getLives());
    }

    /*
     * Pressing Enter on the lose screen also restarts from Beach 1: the player is
     * back on the first beach with full lives and no score after dying later on.
     */
    @Test
    public void testEnterOnLoseScreenRestartsFromBeachOne() {
        Game game = threeBeachCampaign();
        game.startGame();
        finishCurrentBeach(game);          // -> beach 2 with score 1, lives 3
        game.loseLife();
        game.loseLife();
        game.loseLife();                   // out of lives on beach 2: LOST
        assertEquals(Game.GameState.LOST, game.getState());

        game.pressEnter();

        assertEquals(Game.GameState.TITLE, game.getState());
        assertEquals(1, game.getBeachNumber());
        assertEquals(0, game.getScore());
        assertEquals(Game.STARTING_LIVES, game.getLives());
    }

    /*
     * The per-beach shell counter starts at zero on every new beach, even though
     * the overall score keeps accumulating across the campaign. Finishing each of
     * the three identical one-shell beaches collects that beach's only shell (so
     * the counter reads 1 just before advancing) yet the freshly loaded beach
     * resets it back to 0, independent of the carried-over score.
     */
    @Test
    public void testShellCounterRestartsAtZeroOnEachBeach() {
        Game game = threeBeachCampaign();
        game.startGame();

        // Beach 1 starts with nothing collected.
        assertEquals(0, game.getShellsCollected());

        finishCurrentBeach(game);          // -> beach 2
        assertEquals(2, game.getBeachNumber());
        assertEquals(0, game.getShellsCollected());  // resets despite score of 1
        assertEquals(1, game.getScore());            // score, however, carries over

        finishCurrentBeach(game);          // -> beach 3
        assertEquals(3, game.getBeachNumber());
        assertEquals(0, game.getShellsCollected());  // resets again despite score of 2
        assertEquals(2, game.getScore());
    }

    /*
     * On every shipped beach the rowboat must float on a water tile right at the
     * shore: it sits in the water band (so it has a water neighbour) while also
     * touching the sand (so the duck can step aboard from the beach). The rowboat
     * tile stays walkable, but it is the only water tile the player may stand on.
     */
    @Test
    public void testRowboatFloatsOnWaterNextToSand() {
        for (int i = 0; i < Levels.BEACHES.length; i++) {
            String[] beach = Levels.BEACHES[i];
            Board board = new Board(beach);
            int[] boat = board.findRowboat();
            assertNotNull(boat, "Beach " + (i + 1) + " has a rowboat");

            String around = neighbours(beach, boat[0], boat[1]);
            assertTrue(around.indexOf('~') >= 0, "Beach " + (i + 1) + " rowboat touches water");
            assertTrue(around.indexOf('.') >= 0, "Beach " + (i + 1) + " rowboat touches sand");

            // The rowboat tile itself is the only water tile the player may step on.
            assertTrue(board.isWalkable(boat[0], boat[1]),
                    "Beach " + (i + 1) + " rowboat is boardable");
        }
    }

    /*
     * Moving the rowboat onto a water tile must not strand anything: from each
     * beach's spawn tile the player can still reach every shell and step aboard
     * the rowboat, walking only over sand-like tiles (open water and rock are
     * excluded by Board.isWalkable).
     */
    @Test
    public void testEveryShellAndRowboatReachableFromSpawn() {
        for (int i = 0; i < Levels.BEACHES.length; i++) {
            Board board = new Board(Levels.BEACHES[i]);
            boolean[][] seen = flood(board, Levels.SPAWNS[i][0], Levels.SPAWNS[i][1]);

            for (int[] shell : board.findShells()) {
                assertTrue(seen[shell[1]][shell[0]], "Beach " + (i + 1) + " shell is reachable");
            }
            int[] boat = board.findRowboat();
            assertTrue(seen[boat[1]][boat[0]], "Beach " + (i + 1) + " rowboat is reachable");
        }
    }

    // Returns the four orthogonally adjacent tile characters as one String.
    private String neighbours(String[] map, int col, int row) {
        StringBuilder sb = new StringBuilder();
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        for (int[] d : dirs) {
            int nc = col + d[0];
            int nr = row + d[1];
            if (nr >= 0 && nr < map.length && nc >= 0 && nc < map[nr].length()) {
                sb.append(map[nr].charAt(nc));
            }
        }
        return sb.toString();
    }

    /*
     * Flood-fills the walkable tiles reachable from (startCol, startRow) so tests
     * can check that shells and the rowboat can be reached by walking only over
     * sand (water and rock are rejected by Board.isWalkable, so the flood never
     * crosses open sea except onto the rowboat's single boardable water tile).
     */
    private boolean[][] flood(Board board, int startCol, int startRow) {
        int h = board.getHeight();
        int w = board.getWidth();
        boolean[][] seen = new boolean[h][w];
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        queue.add(new int[] { startCol, startRow });
        seen[startRow][startCol] = true;
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int[] d : dirs) {
                int nc = cur[0] + d[0];
                int nr = cur[1] + d[1];
                if (nr >= 0 && nr < h && nc >= 0 && nc < w && !seen[nr][nc]
                        && board.isWalkable(nc, nr)) {
                    seen[nr][nc] = true;
                    queue.add(new int[] { nc, nr });
                }
            }
        }
        return seen;
    }

    /*
     * ---------- Tide / flooding tests ----------
     */

    /*
     * A low sand tile that touches the sea goes under, but a taller tile beside
     * it (and any tile only reachable through the taller one) stays dry: the
     * flood spreads only through tiles at or below the tide level.
     */
    @Test
    public void testFloodCoversOnlyLowTilesConnectedToSea() {
        String[] map = {
            "~~~~~",
            ".....",
            "....."
        };
        int[][] heights = {
            { 1, 1, 1, 1, 1 },
            { 1, 2, 2, 2, 1 },
            { 2, 2, 2, 2, 2 }
        };
        boolean[][] flooded = Game.computeFlood(new Board(map), heights, 1, null);

        // The two height-1 edges flood from the sea above them.
        assertTrue(flooded[1][0]);
        assertTrue(flooded[1][4]);
        // Height-2 tiles never flood at tide 1.
        assertFalse(flooded[1][1]);
        assertFalse(flooded[2][2]);
        // Sea tiles are water already, not "flooded land".
        assertFalse(flooded[0][0]);
    }

    /*
     * A low pocket ringed by high ground stays dry even though it would be
     * submersible on its own, because it is not connected to the sea through
     * other flooded tiles.
     */
    @Test
    public void testFloodIsBlockedBySurroundingHighGround() {
        String[] map = {
            "~~~~~~",
            "......",
            "......",
            "......"
        };
        int[][] heights = {
            { 1, 1, 1, 1, 1, 1 },
            { 5, 5, 5, 5, 5, 5 },
            { 5, 1, 1, 1, 1, 5 },
            { 5, 5, 5, 5, 5, 5 }
        };
        boolean[][] flooded = Game.computeFlood(new Board(map), heights, 1, null);

        // The height-1 basin interior is sealed by a height-5 wall, so it stays dry.
        assertFalse(flooded[2][1]);
        assertFalse(flooded[2][3]);
        for (int col = 0; col < 6; col++) {
            assertFalse(flooded[1][col], "ridge row should not flood");
        }
    }

    /*
     * A rock wall blocks the water just like high ground: low tiles on the far
     * side of a solid rock row stay dry.
     */
    @Test
    public void testFloodCannotPassThroughRocks() {
        String[] map = {
            "~~~~",
            "####",
            "...."
        };
        int[][] heights = {
            { 1, 1, 1, 1 },
            { 5, 5, 5, 5 },
            { 1, 1, 1, 1 }
        };
        boolean[][] flooded = Game.computeFlood(new Board(map), heights, 1, null);

        // The low row below the rock wall is cut off from the sea, so it stays dry.
        for (int col = 0; col < 4; col++) {
            assertFalse(flooded[2][col], "behind-the-rock pocket should stay dry");
        }
    }

    /*
     * The rowboat tile and the sand tile directly beneath it are protected: water
     * neither submerges them nor flows through them, even when they sit at the
     * lowest height right at the shore.
     */
    @Test
    public void testRowboatAndTileBeneathAreProtectedFromFlood() {
        String[] map = {
            "~~~~",
            "..R.",
            "...."
        };
        int[][] heights = {
            { 1, 1, 1, 1 },
            { 1, 1, 1, 1 },
            { 1, 1, 1, 1 }
        };
        int[] rowboat = { 2, 1 };
        boolean[][] flooded = Game.computeFlood(new Board(map), heights, 1, rowboat);

        // Protected tiles never report flooded.
        assertFalse(flooded[1][2], "rowboat tile is protected");
        assertFalse(flooded[2][2], "tile beneath the rowboat is protected");
        // Because water cannot pass through them, the sand directly under the
        // protected column stays dry on the far side too.
        assertTrue(flooded[1][0], "unprotected low shore still floods");
    }

    /*
     * On the shipped campaign, the low shore inlet floods while the spawn tile
     * and the rowboat both stay dry.
     */
    @Test
    public void testShippedBeachFloodsInletButKeepsSpawnAndBoatDry() {
        Game game = new Game();
        game.startGame();

        // The shore row on beach 1 is height 1 and touches the sea, so the tide
        // puts it under water.
        assertTrue(game.isFlooded(0, 2), "shore should flood");
        // The spawn sits on higher, dry ground.
        assertFalse(game.isFlooded(11, 5), "spawn stays dry");
        // The rowboat and the tile beneath it are protected.
        int[] boat = game.getRowboat();
        assertNotNull(boat);
        assertFalse(game.isFlooded(boat[0], boat[1]));
        assertFalse(game.isFlooded(boat[0], boat[1] + 1));
    }

    /*
     * The tide never strands the player: on every shipped beach there is a dry,
     * walkable route from the spawn tile to the rowboat.
     */
    @Test
    public void testDryRouteAlwaysReachesRowboat() {
        Game game = new Game();
        game.startGame(); // pressN only advances beaches while PLAYING
        for (int i = 0; i < game.getBeachCount(); i++) {
            if (i > 0) {
                game.pressN(); // advance to the next beach, recomputing the flood
            }
            assertTrue(reachesRowboatOverDryLand(game),
                    "Beach " + (i + 1) + " keeps a dry route to the rowboat");
        }
    }

    /*
     * The player cannot step onto a submerged tile: a flooded destination blocks
     * movement exactly like water. The player stands on dry, high ground at
     * (5,3) on beach 1 and tries to step up onto the flooded shore at (5,2).
     */
    @Test
    public void testPlayerCannotStepOntoFloodedTile() {
        Game game = new Game();
        game.startGame();
        // Place the player on dry ground right below the flooded shore row.
        game.getPlayer().setPosition(5, 3);
        assertFalse(game.isFlooded(5, 3), "starting tile is dry");
        assertTrue(game.isFlooded(5, 2), "tile above is flooded");

        game.takeTurn(0, -1); // try to step up into the flooded shore

        assertEquals(5, game.getPlayer().getCol());
        assertEquals(3, game.getPlayer().getRow(), "blocked by the flood");
    }

    /*
     * BFS over dry (non-flooded) walkable tiles from the player's spawn, returning
     * true when the rowboat is reachable without crossing water.
     */
    private boolean reachesRowboatOverDryLand(Game game) {
        Board board = game.getBoard();
        int[] boat = game.getRowboat();
        if (boat == null) {
            return false;
        }
        int h = board.getHeight();
        int w = board.getWidth();
        boolean[][] seen = new boolean[h][w];
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        int sc = game.getPlayer().getCol();
        int sr = game.getPlayer().getRow();
        // Start from the beach spawn tile, not wherever the player left it.
        queue.add(new int[] { Levels.SPAWNS[game.getBeachNumber() - 1][0],
                Levels.SPAWNS[game.getBeachNumber() - 1][1] });
        seen[Levels.SPAWNS[game.getBeachNumber() - 1][1]][Levels.SPAWNS[game.getBeachNumber() - 1][0]] = true;
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int[] d : dirs) {
                int nc = cur[0] + d[0];
                int nr = cur[1] + d[1];
                if (nr >= 0 && nr < h && nc >= 0 && nc < w && !seen[nr][nc]
                        && board.isWalkable(nc, nr) && !game.isFlooded(nc, nr)) {
                    seen[nr][nc] = true;
                    queue.add(new int[] { nc, nr });
                }
            }
        }
        return seen[boat[1]][boat[0]];
    }

    // The column of each beach's dip (rows 3 and 4), in beach order.
    private static final int[] DIP_COLS = { 6, 5, 5 };

    // Runs the flood fill on one shipped beach at the given tide level.
    private boolean[][] floodShippedBeach(int beach, int tide) {
        Board board = new Board(Levels.BEACHES[beach]);
        int[][] heights = Levels.parseHeights(Levels.HEIGHTS[beach]);
        return Game.computeFlood(board, heights, tide, board.findRowboat());
    }

    /*
     * On every beach the dip is height 1 but walled in by a height-4 sand bar,
     * so it stays dry at tides 1 to 3, while the low shore right next to the
     * bar (same height or higher) goes under.
     */
    @Test
    public void testEachBeachDipStaysDryWhileShoreFloods() {
        for (int beach = 0; beach < Levels.BEACHES.length; beach++) {
            int c = DIP_COLS[beach];
            int[][] heights = Levels.parseHeights(Levels.HEIGHTS[beach]);
            assertEquals(1, heights[3][c], "beach " + (beach + 1) + " dip is the lowest ground");
            for (int tide = 1; tide <= 3; tide++) {
                boolean[][] flooded = floodShippedBeach(beach, tide);
                assertFalse(flooded[3][c], "beach " + (beach + 1) + " dip (row 3) dry at tide " + tide);
                assertFalse(flooded[4][c], "beach " + (beach + 1) + " dip (row 4) dry at tide " + tide);
                // The open shore beside the sand bar is height 1 and touches the sea.
                assertTrue(flooded[2][c - 1], "beach " + (beach + 1) + " shore floods at tide " + tide);
            }
        }
    }

    /*
     * Each beach has its own height map, not one shared copy.
     */
    @Test
    public void testEachBeachHasItsOwnHeightMap() {
        assertFalse(java.util.Arrays.equals(Levels.HEIGHTS_1, Levels.HEIGHTS_2));
        assertFalse(java.util.Arrays.equals(Levels.HEIGHTS_1, Levels.HEIGHTS_3));
        assertFalse(java.util.Arrays.equals(Levels.HEIGHTS_2, Levels.HEIGHTS_3));
    }

    /*
     * Raising the tide from 1 to 3 floods more of the shore on every beach, but
     * the spawn, the rowboat and every shell stay reachable over dry land, so a
     * rising tide can never make a beach unwinnable.
     */
    @Test
    public void testEveryBeachWinnableAtTidesOneToThree() {
        for (int beach = 0; beach < Levels.BEACHES.length; beach++) {
            Board board = new Board(Levels.BEACHES[beach]);
            int sc = Levels.SPAWNS[beach][0];
            int sr = Levels.SPAWNS[beach][1];
            int lastCount = -1;
            for (int tide = 1; tide <= 3; tide++) {
                boolean[][] flooded = floodShippedBeach(beach, tide);
                int count = 0;
                for (boolean[] row : flooded) {
                    for (boolean f : row) {
                        if (f) {
                            count++;
                        }
                    }
                }
                assertTrue(count > lastCount, "beach " + (beach + 1) + " floods more at tide " + tide);
                lastCount = count;

                assertFalse(flooded[sr][sc], "beach " + (beach + 1) + " spawn dry at tide " + tide);
                boolean[][] seen = new boolean[board.getHeight()][board.getWidth()];
                java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
                queue.add(new int[] { sc, sr });
                seen[sr][sc] = true;
                int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
                while (!queue.isEmpty()) {
                    int[] cur = queue.poll();
                    for (int[] d : dirs) {
                        int nc = cur[0] + d[0];
                        int nr = cur[1] + d[1];
                        if (board.isWalkable(nc, nr) && !flooded[nr][nc] && !seen[nr][nc]) {
                            seen[nr][nc] = true;
                            queue.add(new int[] { nc, nr });
                        }
                    }
                }
                int[] boat = board.findRowboat();
                assertTrue(seen[boat[1]][boat[0]], "beach " + (beach + 1) + " boat reachable at tide " + tide);
                for (int[] shell : board.findShells()) {
                    assertTrue(seen[shell[1]][shell[0]], "beach " + (beach + 1) + " shell at ("
                            + shell[0] + "," + shell[1] + ") reachable at tide " + tide);
                }
            }
        }
    }

    /*
     * Builds a single-beach game whose board has no rowboat and no enemies, so the
     * run never ends on its own and the tide can be advanced over many turns. The
     * flat, hand-built board is treated as the highest ground, so the rising tide
     * never actually floods it and the player's turns are never blocked.
     */
    private Game tidePlayground() {
        Board board = new Board(new String[] { ".....", "....." });
        Game game = new Game(board, new Player(0, 0));
        game.startGame();
        return game;
    }

    /*
     * Plays the given number of turns on a tide playground, standing still each
     * turn (a blocked up-step) so only the turn counter and tide advance.
     */
    private void playTurns(Game game, int turns) {
        for (int i = 0; i < turns; i++) {
            game.takeTurn(0, -1);
        }
    }

    /*
     * Each beach starts at tide 1.
     */
    @Test
    public void testTideStartsAtOne() {
        Game game = new Game(new Board(new String[] { "....", "...." }), new Player(0, 0));

        assertEquals(1, game.getTideLevel());
    }

    /*
     * The tide stays at 1 through the first interval minus one turn, then rises to
     * 2 on the fifteenth turn.
     */
    @Test
    public void testTideRisesEveryFifteenTurns() {
        Game game = tidePlayground();

        playTurns(game, Game.TIDE_RISE_INTERVAL - 1); // 14 turns
        assertEquals(1, game.getTideLevel(), "still at tide 1 before the first rise");

        game.takeTurn(0, -1); // turn 15
        assertEquals(2, game.getTideLevel(), "tide rises to 2 on the fifteenth turn");
    }

    /*
     * The tide climbs one step per interval: 2 at 15 turns, 3 at 30 turns.
     */
    @Test
    public void testTideKeepsRisingEachInterval() {
        Game game = tidePlayground();

        playTurns(game, Game.TIDE_RISE_INTERVAL);          // 15 turns -> tide 2
        assertEquals(2, game.getTideLevel());

        playTurns(game, Game.TIDE_RISE_INTERVAL);          // 30 turns -> tide 3
        assertEquals(3, game.getTideLevel());
    }

    /*
     * The tide stops at 3: it never climbs past the maximum no matter how many
     * extra intervals pass.
     */
    @Test
    public void testTideStopsAtThree() {
        Game game = tidePlayground();

        // Plenty of turns to pass three, four, and five rise points.
        playTurns(game, Game.TIDE_RISE_INTERVAL * 5);      // 75 turns

        assertEquals(3, game.getTideLevel(), "tide is capped at the maximum of 3");
    }

    /*
     * Loading a new beach resets the tide to 1, even after it had risen.
     */
    @Test
    public void testTideResetsOnNewBeach() {
        String[] map = { ".....", "....." };
        Board[] boards = { new Board(map), new Board(map) };
        Game game = new Game(boards, new int[] { 0, 0 }, new int[] { 0, 0 });
        game.startGame();

        playTurns(game, Game.TIDE_RISE_INTERVAL);          // 15 turns -> tide 2
        assertEquals(2, game.getTideLevel());

        game.pressN();                                     // advance to beach 2
        assertEquals(2, game.getBeachNumber());
        assertEquals(1, game.getTideLevel(), "tide resets to 1 on the new beach");
    }

    /*
     * Restarting the campaign resets the tide to 1 as well.
     */
    @Test
    public void testTideResetsOnRestart() {
        Game game = tidePlayground();

        playTurns(game, Game.TIDE_RISE_INTERVAL * 2);      // 30 turns -> tide 3
        assertEquals(3, game.getTideLevel());

        game.resetLevel();

        assertEquals(1, game.getTideLevel(), "tide resets to 1 after a restart");
    }

    /*
     * ---------- Tide flooding the player, crabs, and gulls ----------
     */

    // Turns a list of digit strings (one per board row) into a height grid.
    private int[][] heightGrid(String... rows) {
        int[][] h = new int[rows.length][];
        for (int r = 0; r < rows.length; r++) {
            h[r] = new int[rows[r].length()];
            for (int c = 0; c < rows[r].length(); c++) {
                h[r][c] = rows[r].charAt(c) - '0';
            }
        }
        return h;
    }

    /*
     * The player walks onto a height-2 tile beside the sea and waits there. When
     * the tide rises to 2 on turn 15 that tile floods, so the player loses one
     * life and is swept back to the start tile.
     */
    @Test
    public void testPlayerFloodedLosesLifeAndReturnsToStart() {
        String[] map = { "~~~~~", ".....", "....." };
        int[][] heights = heightGrid("11111", "25555", "55555");
        Game game = new Game(new Board(map), heights, new Player(1, 1)); // start (1,1)
        game.startGame();

        game.takeTurn(-1, 0); // turn 1: step onto the low tile (0,1)
        for (int turn = 2; turn < Game.TIDE_RISE_INTERVAL; turn++) {
            game.takeTurn(-1, 0); // blocked by the edge, so the player waits
        }
        assertEquals(0, game.getPlayer().getCol(), "still on the low tile before the rise");
        assertEquals(3, game.getLives());

        game.takeTurn(-1, 0); // turn 15: the tide rises to 2 and floods (0,1)

        assertEquals(2, game.getTideLevel());
        assertEquals(2, game.getLives(), "flooded player loses exactly one life");
        assertEquals(1, game.getPlayer().getCol(), "swept back to the start column");
        assertEquals(1, game.getPlayer().getRow(), "swept back to the start row");
    }

    /*
     * Being swept back costs only one life: the start tile is dry, so the
     * following turns cost nothing more.
     */
    @Test
    public void testFloodedPlayerOnlyLosesOneLife() {
        String[] map = { "~~~~~", ".....", "....." };
        int[][] heights = heightGrid("11111", "25555", "55555");
        Game game = new Game(new Board(map), heights, new Player(1, 1));
        game.startGame();

        game.takeTurn(-1, 0);
        for (int turn = 2; turn <= Game.TIDE_RISE_INTERVAL; turn++) {
            game.takeTurn(-1, 0); // wait on the low tile until it floods
        }
        for (int turn = 1; turn <= 10; turn++) {
            game.takeTurn(0, -1); // wait on the dry start tile (sea above blocks)
        }

        assertEquals(2, game.getLives());
        assertEquals(1, game.getPlayer().getCol());
    }

    /*
     * A flood on the player's last life ends the game on the LOST screen.
     */
    @Test
    public void testFloodOnLastLifeLosesGame() {
        String[] map = { "~~~~~", ".....", "....." };
        int[][] heights = heightGrid("11111", "25555", "55555");
        Game game = new Game(new Board(map), heights, new Player(1, 1));
        game.startGame();
        game.loseLife();
        game.loseLife(); // down to one life

        game.takeTurn(-1, 0);
        for (int turn = 2; turn <= Game.TIDE_RISE_INTERVAL; turn++) {
            game.takeTurn(-1, 0);
        }

        assertEquals(0, game.getLives());
        assertEquals(Game.GameState.LOST, game.getState());
    }

    /*
     * A crab patrolling a row turns around at a flooded tile exactly as it
     * would at a rock: both ends of its row are low and flood at tide 1.
     */
    @Test
    public void testCrabTurnsAroundAtFloodedTile() {
        String[] map = { "~~~~~", "..c..", "....." };
        int[][] heights = heightGrid("11111", "15551", "55555");
        Game game = new Game(new Board(map), heights, new Player(0, 2));
        game.startGame();
        assertTrue(game.isFlooded(4, 1), "right end of the crab's row is flooded");
        Crab crab = game.getCrabs().get(0);

        game.takeTurn(0, 1); // crab 2 -> 3 (player blocked by the bottom edge)
        assertEquals(3, crab.getCol());

        game.takeTurn(0, 1); // flooded tile at col 4 ahead: crab turns around
        assertEquals(3, crab.getCol(), "crab does not walk onto the flooded tile");
        assertEquals(-1, crab.getDir(), "crab reverses at the flood");

        game.takeTurn(0, 1); // 3 -> 2
        game.takeTurn(0, 1); // 2 -> 1
        game.takeTurn(0, 1); // flooded tile at col 0 ahead: turns around again
        assertEquals(1, crab.getCol());
        assertEquals(1, crab.getDir());
    }

    /*
     * A gull chasing the player will not fly onto a flooded tile; it waits
     * like it would behind a rock.
     */
    @Test
    public void testGullCannotMoveOntoFloodedTile() {
        String[] map = { "~~~~~", ".g...", "....." };
        int[][] heights = heightGrid("11111", "55155", "55555");
        Game game = new Game(new Board(map), heights, new Player(3, 1));
        game.startGame();
        assertTrue(game.isFlooded(2, 1));
        Gull gull = game.getGulls().get(0);

        game.takeTurn(0, -1); // turn 1: gulls rest; player blocked by the sea
        game.takeTurn(0, -1); // turn 2: gull wants (2,1), which is flooded

        assertEquals(1, gull.getCol(), "gull stays put instead of entering the flood");
        assertEquals(1, gull.getRow());
        assertEquals(3, game.getLives());
    }
}
