import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * PlayerTest class
 * Unit tests for the Player.move collision checking using a tiny board.
 *
 * Test map (3 wide, 3 tall):
 *   row 0:  . . .     all sand
 *   row 1:  . # ~     sand, rock, water
 *   row 2:  . . .     all sand
 *
 * @author Esha Bapat, CS 180 Blck
 * @version December 9, 2026
 */
public class PlayerTest {

    // Builds the small map used by all tests.
    private Board makeBoard() {
        String[] map = {
            "...",
            ".#~",
            "..."
        };
        return new Board(map);
    }

    /*
     * A normal move onto sand should change the player's position.
     */
    @Test
    public void testMoveOntoSand() {
        Board board = makeBoard();
        Player player = new Player(0, 0);

        player.move(1, 0, board); // step right onto sand at (1,0)

        assertEquals(1, player.getCol());
        assertEquals(0, player.getRow());
    }

    /*
     * Trying to move onto a rock should leave the player in place.
     */
    @Test
    public void testMoveOntoRockIsBlocked() {
        Board board = makeBoard();
        Player player = new Player(0, 1);

        player.move(1, 0, board); // step right onto rock at (1,1)

        assertEquals(0, player.getCol());
        assertEquals(1, player.getRow());
    }

    /*
     * Trying to move onto water should leave the player in place.
     */
    @Test
    public void testMoveOntoWaterIsBlocked() {
        Board board = makeBoard();
        Player player = new Player(2, 0);

        player.move(0, 1, board); // step down onto water at (2,1)

        assertEquals(2, player.getCol());
        assertEquals(0, player.getRow());
    }

    /*
     * Moving off the left edge (into a negative column) is blocked.
     */
    @Test
    public void testMovePastLeftEdgeIsBlocked() {
        Board board = makeBoard();
        Player player = new Player(0, 0);

        player.move(-1, 0, board); // step left out of bounds

        assertEquals(0, player.getCol());
        assertEquals(0, player.getRow());
    }

    /*
     * Moving off the top edge (into a negative row) is blocked.
     */
    @Test
    public void testMovePastTopEdgeIsBlocked() {
        Board board = makeBoard();
        Player player = new Player(0, 0);

        player.move(0, -1, board); // step up out of bounds

        assertEquals(0, player.getCol());
        assertEquals(0, player.getRow());
    }

    /*
     * Moving past the right edge (column >= width) is blocked.
     */
    @Test
    public void testMovePastRightEdgeIsBlocked() {
        Board board = makeBoard();
        Player player = new Player(2, 0);

        player.move(1, 0, board); // step right out of bounds

        assertEquals(2, player.getCol());
        assertEquals(0, player.getRow());
    }

    /*
     * Moving past the bottom edge (row >= height) is blocked.
     */
    @Test
    public void testMovePastBottomEdgeIsBlocked() {
        Board board = makeBoard();
        Player player = new Player(0, 2);

        player.move(0, 1, board); // step down out of bounds

        assertEquals(0, player.getCol());
        assertEquals(2, player.getRow());
    }
}
