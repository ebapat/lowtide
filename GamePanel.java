import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * GamePanel class
 * A class that extends JPanel. It is the thin Swing layer: it forwards arrow-key
 * presses to the non-GUI Game (which advances one turn), forwards Enter to the
 * Game's screen transitions (start from the title, reset from win/lose), and
 * asks Art to paint the current state. All screen and game rules live in
 * Game/Crab/Player/Board so they stay testable.
 *
 * This layer also owns the slide animations. When the player presses an arrow
 * key, the full turn is still resolved instantly inside Game (so the logic stays
 * strictly turn-based and JUnit never needs a timer), but on the way here we
 * first remember where the player, every crab, and every gull was. A javax.swing
 * Timer then repaints for about 100ms, each frame handing Art a RenderState that
 * places those sprites partway between their old and new tiles so they appear to
 * slide rather than teleport. Only one turn animates at a time, but arrow keys
 * pressed during a slide are not dropped: the most recent one is remembered as a
 * single queued move and runs as soon as the slide finishes, so holding or
 * tapping a direction feels responsive instead of stuck. The animation is purely
 * visual: Game and the sprites' real positions are already final the instant the
 * turn runs.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // The non-GUI game: board, player, crabs, lives, and turn logic
    private final Game game;
    // The object that does all of the drawing
    private final Art art;

    // How long a single slide should take, in milliseconds.
    private static final int ANIM_MS = 100;
    // How often the animation timer wakes up to advance a frame (~60 fps).
    private static final int ANIM_DELAY_MS = 15;

    // True while a slide is in progress; only one turn animates at a time, but
    // arrow keys pressed while set are buffered into the single queued move below.
    private boolean animating = false;
    // The one buffered arrow press: the deltas of the most recent arrow key hit
    // during a slide, run as a turn the moment that slide finishes. Only the last
    // press is kept, so the queue is never more than one move deep.
    private boolean hasQueuedMove = false;
    private int queuedCol = 0;
    private int queuedRow = 0;
    // Wall-clock time (System.nanoTime) at which the current slide began.
    private long animStartNs = 0;
    // Each sprite's (Player/Crab/Gull) tile position captured just before the turn
    // that is currently animating, keyed by object identity.
    private final Map<Object, double[]> animFrom = new HashMap<>();
    // The fractional positions handed to Art on every animation frame; null when
    // nothing is animating (so Art paints the sprites at their logical tiles).
    private RenderState renderState = null;
    // Reused across frames so we are not allocating a new Timer each turn.
    private final Timer animTimer;

    public GamePanel(Color color, Game game) {
        this.game = game;
        this.art = new Art();
        setFocusable(true);
        setBackground(color);

        // Drives the slide: repaints with interpolated positions until the
        // animation window has elapsed, then unlocks input again.
        this.animTimer = new Timer(ANIM_DELAY_MS, e -> stepAnimation());

        // Arrow keys play one turn (only while actively playing and not already
        // sliding); Enter moves between the title, play, and end screens via the
        // Game's state machine; N jumps to the next beach (a testing shortcut
        // handled by the Game).
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:
                        startAnimatedTurn(0, -1);
                        break;
                    case KeyEvent.VK_DOWN:
                        startAnimatedTurn(0, 1);
                        break;
                    case KeyEvent.VK_LEFT:
                        startAnimatedTurn(-1, 0);
                        break;
                    case KeyEvent.VK_RIGHT:
                        startAnimatedTurn(1, 0);
                        break;
                    case KeyEvent.VK_ENTER:
                        game.pressEnter();
                        repaint();
                        break;
                    case KeyEvent.VK_N:
                        // Skip the testing shortcut mid-slide so the board cannot
                        // change underneath an animation in progress.
                        if (!animating) {
                            game.pressN();
                            repaint();
                        }
                        break;
                    default:
                        break;
                }
            }
        });

        // A basic timer that calls repaint on a set interval
        new Timer(64, e -> {
            repaint();
        }).start();
    }

    /*
     * Resolves one full turn in Game immediately (keeping the logic turn-based)
     * and kicks off a visual slide from the sprites' pre-turn tiles to their
     * post-turn tiles. If a slide is already running, the press is not dropped:
     * it replaces any earlier buffered press and runs as the single queued move
     * the moment the current slide finishes. If the turn ended the run or loaded
     * a different beach, the board has effectively reset, so we just repaint with
     * no slide instead of interpolating across an unrelated layout.
     */
    private void startAnimatedTurn(int dCol, int dRow) {
        if (animating) {
            hasQueuedMove = true;
            queuedCol = dCol;
            queuedRow = dRow;
            return;
        }
        // Remember where everything is before the turn mutates it.
        animFrom.clear();
        animFrom.put(game.getPlayer(), pos(game.getPlayer().getCol(), game.getPlayer().getRow()));
        for (Crab crab : game.getCrabs()) {
            animFrom.put(crab, pos(crab.getCol(), crab.getRow()));
        }
        for (Gull gull : game.getGulls()) {
            animFrom.put(gull, pos(gull.getCol(), gull.getRow()));
        }
        int beachBefore = game.getBeachNumber();

        game.takeTurn(dCol, dRow);

        boolean levelChanged = game.getBeachNumber() != beachBefore;
        boolean gameStopped = game.getState() != Game.GameState.PLAYING;
        if (levelChanged || gameStopped) {
            renderState = null;
            animFrom.clear();
            repaint();
            return;
        }

        // Nothing to animate: the player's move was blocked and no gull advanced
        // this turn, so every sprite is still on the tile it started on.
        if (isStaticAfter(animFrom)) {
            renderState = null;
            animFrom.clear();
            repaint();
            return;
        }

        renderState = new RenderState();
        // Seed the RenderState with every sprite's starting tile right away: a
        // repaint can land before the animation timer's first tick (the panel
        // repaints on its own 64ms cadence too), and an empty RenderState would
        // make Art fall back to the already-final end tiles, flashing each sprite
        // to its destination before snapping back for the slide.
        for (Map.Entry<Object, double[]> entry : animFrom.entrySet()) {
            double[] from = entry.getValue();
            renderState.setPosition(entry.getKey(), from[0], from[1]);
        }
        animStartNs = System.nanoTime();
        animating = true;
        animTimer.restart();
    }

    /*
     * One animation tick: computes how far through the slide we are, builds a
     * RenderState whose positions are linear interpolations between each sprite's
     * remembered start tile and its (already final) logical tile, and repaints.
     * When the window elapses it snaps the sprites home and unlocks input.
     */
    private void stepAnimation() {
        long elapsedNs = System.nanoTime() - animStartNs;
        double t = Math.min(1.0, (elapsedNs / 1_000_000.0) / ANIM_MS);

        // Two-frame walk cycle: alternate the duck's legs twice over the slide.
        renderState.setWalkFrame((int) (t * 2) % 2);

        Player player = game.getPlayer();
        interpolate(player, player.getCol(), player.getRow(), t);
        for (Crab crab : game.getCrabs()) {
            interpolate(crab, crab.getCol(), crab.getRow(), t);
        }
        for (Gull gull : game.getGulls()) {
            interpolate(gull, gull.getCol(), gull.getRow(), t);
        }

        if (t >= 1.0) {
            animTimer.stop();
            animating = false;
            renderState = null;
            animFrom.clear();
            // Drain any arrow press buffered during the slide so movement flows
            // from one turn into the next instead of feeling stuck.
            if (hasQueuedMove) {
                hasQueuedMove = false;
                startAnimatedTurn(queuedCol, queuedRow);
            }
        }
        repaint();
    }

    /*
     * Writes the interpolated position of the given sprite into the current
     * RenderState, sliding from its remembered start tile toward (endCol, endRow).
     * Sprites with no remembered start (should not happen mid-slide) just paint at
     * their end tile.
     */
    private void interpolate(Object sprite, double endCol, double endRow, double t) {
        double[] from = animFrom.get(sprite);
        double col = (from == null) ? endCol : from[0] + (endCol - from[0]) * t;
        double row = (from == null) ? endRow : from[1] + (endRow - from[1]) * t;
        renderState.setPosition(sprite, col, row);
    }

    // Packs a tile coordinate into the little array the snapshot map stores.
    private static double[] pos(int col, int row) {
        return new double[] { col, row };
    }

    /*
     * Returns true when every snapshot position still equals the sprite's current
     * logical tile, meaning no entity actually moved this turn (e.g. a blocked
     * player step on an odd turn when gulls rest).
     */
    private boolean isStaticAfter(Map<Object, double[]> from) {
        if (!samePos(from.get(game.getPlayer()), game.getPlayer().getCol(), game.getPlayer().getRow())) {
            return false;
        }
        for (Crab crab : game.getCrabs()) {
            if (!samePos(from.get(crab), crab.getCol(), crab.getRow())) {
                return false;
            }
        }
        for (Gull gull : game.getGulls()) {
            if (!samePos(from.get(gull), gull.getCol(), gull.getRow())) {
                return false;
            }
        }
        return true;
    }

    // True when the remembered position matches the given tile (or was never set).
    private static boolean samePos(double[] from, int col, int row) {
        return from == null || (from[0] == col && from[1] == row);
    }

    /*
     * Paints the whole game by delegating to Art, passing the live RenderState so
     * sprites slide while animating (and paint at their logical tiles otherwise).
     * Art also draws the single status bar (score, lives, and shells) during
     * active play only.
     */
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        art.drawGame(g, game, getWidth(), getHeight(), renderState);
    }
}
