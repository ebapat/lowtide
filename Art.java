import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;

/**
 * Art class
 * Owns all of the game's drawing so GamePanel stays thin. It paints the title
 * screen, the beach tiles, the player's beachcomber kid, the patrolling crabs, the chasing
 * seagulls, the collectible shells, the rowboat, the single in-game status bar
 * (score, lives, and shells), and the lose and win screens. The kid, crab,
 * shell, gull, and rowboat have no image files, so they are drawn here in code
 * with Graphics2D, which counts as their picture.
 *
 * Which screen to paint is decided by the Game's state (see Game.GameState):
 * the title screen replaces the board, and the status bar is drawn only while
 * the state is PLAYING, never on the title, win, or lose screens.
 *
 * This class uses AWT/Swing, so it is exercised by eye rather than by JUnit;
 * the rules it renders live in the non-GUI Game/Crab/Player/Board classes.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 12, 2026
 */
public class Art {

    // Tile edge length in pixels; the board grid is built from squares this big.
    private static final int TILE = 40;

    // Colors for each tile type.
    private static final Color SAND = Color.decode("#e8d39b");
    private static final Color ROCK = Color.decode("#7a7a7a");
    private static final Color WATER = Color.decode("#3a7bd5");
    // Shallow water: a lighter, greener blue than the open sea, so flooded sand
    // reads as a thin sheet of tide over the beach rather than deep ocean.
    private static final Color SHALLOW = Color.decode("#7ec8e3");

    // Rock shading, and the light wave strokes drawn over deep and shallow water.
    private static final Color ROCK_LIGHT = Color.decode("#a3a3a3");
    private static final Color ROCK_DARK = Color.decode("#5c5c5c");
    private static final Color WAVE = new Color(255, 255, 255, 70);
    private static final Color SHALLOW_WAVE = new Color(255, 255, 255, 110);

    // How far to darken the sand for the lowest tile. Dry sand is shaded from
    // SAND (at the highest ground) toward a darker wet-looking tone as the tile
    // height drops, so low areas already look like they will flood first.
    private static final Color SAND_LOW = Color.decode("#c9ab6b");
    // The lowest and highest authored tile heights used for the shading ramp.
    private static final int HEIGHT_MIN = 1;
    private static final int HEIGHT_MAX = 5;

    /*
     * Art constructor - every sprite is drawn in code, so there is nothing to
     * load up front.
     */
    public Art() {
    }

    /*
     * Draws the whole current game state. On the title screen only the opening
     * screen is painted. Otherwise: tiles first, then the rowboat and the
     * remaining shells, then crabs and gulls, then the kid on top, then the
     * status bar (only during play), and finally the matching end screen when
     * the game is over or won.
     */
    public void drawGame(Graphics g, Game game, int width, int height) {
        drawGame(g, game, width, height, null);
    }

    /*
     * Draws the game using the given RenderState for the sprites' visual
     * positions. A null RenderState - or one with no entry for a sprite - falls
     * back to that entity's logical integer tile, so the static, test-facing path
     * is unchanged. The animated path from GamePanel passes fractional positions
     * so sprites can be caught mid-slide between two tiles.
     */
    public void drawGame(Graphics g, Game game, int width, int height, RenderState state) {
        if (game.getState() == Game.GameState.TITLE) {
            drawTitleScreen(g, width, height);
            return;
        }
        drawBoard(g, game);
        if (game.getRowboat() != null) {
            drawRowboat(g, game.getRowboat()[0], game.getRowboat()[1]);
        }
        for (int[] shell : game.getShells()) {
            drawShell(g, shell[0], shell[1]);
        }
        for (Crab crab : game.getCrabs()) {
            double col = state == null ? crab.getCol() : state.getCol(crab, crab.getCol());
            double row = state == null ? crab.getRow() : state.getRow(crab, crab.getRow());
            drawCrab(g, col, row, crab.getDir());
        }
        for (Gull gull : game.getGulls()) {
            double col = state == null ? gull.getCol() : state.getCol(gull, gull.getCol());
            double row = state == null ? gull.getRow() : state.getRow(gull, gull.getRow());
            drawGull(g, col, row);
        }
        drawPlayer(g, game.getPlayer(), state);
        drawHud(g, game);
        if (game.isWon()) {
            drawWinScreen(g, width, height, game.getScore());
        } else if (game.isGameOver()) {
            drawLoseScreen(g, width, height);
        }
    }

    /*
     * Draws every tile as a TILE x TILE square. Open sea and the rowboat's water
     * tile are solid water; rocks are grey. Every walkable land tile is shaded by
     * its authored height: lower tiles are painted progressively darker so the
     * beach reads as sloping down to the sea. A tile the current tide has
     * submerged (per Game's flood fill) is instead drawn as shallow water, on top
     * of the height shading, so a flooded low spot clearly reads as water.
     */
    private void drawBoard(Graphics g, Game game) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Board board = game.getBoard();

        // Pass 1: the ground. Every tile gets its base color first, so rocks and
        // waves drawn in the second pass can overlap neighboring tiles cleanly.
        for (int row = 0; row < board.getHeight(); row++) {
            for (int col = 0; col < board.getWidth(); col++) {
                char tile = board.getTile(col, row);
                if (tile == '~' || tile == 'R' || (tile == '#' && rockInSea(board, col, row))) {
                    // The rowboat floats on water, so its tile paints as water.
                    // A rock out in the sea sits on water too, not on sand.
                    g2.setColor(WATER);
                } else if (game.isFlooded(col, row)) {
                    // A submerged land tile is shallow water over the beach.
                    g2.setColor(SHALLOW);
                } else {
                    // Dry land, including under rocks: shade the sand by height,
                    // lower tiles darker, plus a tiny per-tile variation so the
                    // height bands look like sand instead of flat stripes.
                    g2.setColor(vary(sandForHeight(game.heightAt(col, row)), col, row));
                }
                g2.fillRect(col * TILE, row * TILE, TILE, TILE);
            }
        }

        // Pass 2: details on top of the ground.
        for (int row = 0; row < board.getHeight(); row++) {
            for (int col = 0; col < board.getWidth(); col++) {
                char tile = board.getTile(col, row);
                if (tile == '#') {
                    drawRock(g2, col, row);
                } else if (tile == '~' || tile == 'R') {
                    drawWaves(g2, col, row, WAVE);
                } else if (game.isFlooded(col, row)) {
                    drawWaves(g2, col, row, SHALLOW_WAVE);
                }
            }
        }
    }

    /*
     * Returns a deterministic small number (0-99) for a tile, so the same tile
     * always gets the same texture and nothing flickers between repaints.
     */
    private static int tileHash(int col, int row) {
        int h = col * 73856093 ^ row * 19349663;
        return Math.abs(h % 100);
    }

    // True for a rock with sea on at least three of its four sides.
    private static boolean rockInSea(Board board, int col, int row) {
        int sea = 0;
        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        for (int[] d : dirs) {
            int c = col + d[0];
            int r = row + d[1];
            if (r >= 0 && r < board.getHeight() && c >= 0 && c < board.getWidth()
                    && board.getTile(c, r) == '~') {
                sea++;
            }
        }
        return sea >= 3;
    }

    // Lightens or darkens a color by up to 2 steps, picked by the tile's hash.
    private static Color vary(Color c, int col, int row) {
        int d = tileHash(col, row) % 5 - 2;
        return new Color(clamp(c.getRed() + d), clamp(c.getGreen() + d), clamp(c.getBlue() + d));
    }

    // Keeps a color channel inside 0-255.
    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    /*
     * Draws a rock as a rounded boulder sitting on the sand: a soft shadow,
     * a grey body, and a lighter highlight on the top left.
     */
    private void drawRock(Graphics2D g2, int col, int row) {
        int x = col * TILE;
        int y = row * TILE;
        g2.setColor(new Color(0, 0, 0, 45));
        g2.fillOval(x + 5, y + 12, TILE - 6, TILE - 12);
        g2.setColor(ROCK);
        g2.fillRoundRect(x + 3, y + 5, TILE - 6, TILE - 9, 18, 18);
        g2.setColor(ROCK_LIGHT);
        g2.fillOval(x + 9, y + 9, 13, 8);
        g2.setColor(ROCK_DARK);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x + 3, y + 5, TILE - 6, TILE - 9, 18, 18);
    }

    /*
     * Draws one or two short curved wave strokes on a water tile. Where they go
     * comes from the tile's hash, so the pattern looks random but never moves.
     */
    private void drawWaves(Graphics2D g2, int col, int row, Color color) {
        int h = tileHash(col, row);
        int x = col * TILE + 6 + h % 14;
        int y = row * TILE + 10 + (h / 7) % 18;
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(x, y, 9, 6, 0, 180);
        g2.drawArc(x + 9, y, 9, 6, 0, 180);
        if (h % 3 == 0) {
            int x2 = col * TILE + 4 + (h / 3) % 20;
            int y2 = row * TILE + 26;
            g2.drawArc(x2, y2, 8, 5, 0, 180);
        }
    }

    /*
     * Linearly blends SAND toward SAND_LOW as the tile height falls from
     * HEIGHT_MAX down to HEIGHT_MIN, so lower ground looks progressively wetter.
     */
    private Color sandForHeight(int height) {
        double t = (height - HEIGHT_MIN) / (double) (HEIGHT_MAX - HEIGHT_MIN);
        t = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(SAND_LOW.getRed() + (SAND.getRed() - SAND_LOW.getRed()) * t);
        int gr = (int) Math.round(SAND_LOW.getGreen() + (SAND.getGreen() - SAND_LOW.getGreen()) * t);
        int b = (int) Math.round(SAND_LOW.getBlue() + (SAND.getBlue() - SAND_LOW.getBlue()) * t);
        return new Color(r, gr, b);
    }

    // How long each frame of the crab and gull animations lasts, in milliseconds.
    private static final int CREATURE_FRAME_MS = 250;

    /*
     * Returns which of two animation frames (0 or 1) a crab or gull at the given
     * tile should show right now. It flips every CREATURE_FRAME_MS from the
     * clock, so crabs keep scuttling and gulls keep flapping on every repaint,
     * and the tile position offsets the phase so they do not all move in step.
     * This is purely visual: no game rule reads it.
     */
    private static int creatureFrame(double col, double row) {
        long tick = System.currentTimeMillis() / CREATURE_FRAME_MS;
        return (int) ((tick + (long) Math.floor(col) + (long) Math.floor(row)) % 2);
    }

    /*
     * Draws the player as a beachcomber kid in a straw sun hat, carrying a red
     * bucket. When a RenderState is supplied the kid slides between tiles using
     * the fractional position recorded there; otherwise it snaps to the player's
     * logical tile. A simple two-frame walk alternates which leg is lifted (and
     * bobs the bucket) while a RenderState is present; otherwise the kid stands
     * in frame 0.
     */
    private void drawPlayer(Graphics g, Player player, RenderState state) {
        double col = state == null ? player.getCol() : state.getCol(player, player.getCol());
        double row = state == null ? player.getRow() : state.getRow(player, player.getRow());
        int px = (int) Math.round(col * TILE);
        int py = (int) Math.round(row * TILE);
        drawKid(g, px, py, state == null ? 0 : state.getWalkFrame());
    }

    /*
     * Draws the beachcomber kid inside the tile whose top-left corner is
     * (px, py). Frame 0 lifts the right leg, frame 1 lifts the left leg, so
     * flipping between them during a slide reads as walking.
     */
    private void drawKid(Graphics g, int px, int py, int frame) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color skin = Color.decode("#f1c27d");
        Color shirt = Color.decode("#2bb3a3");
        Color stripe = Color.decode("#f4f1de");
        Color shorts = Color.decode("#2f5fa8");
        Color sandal = Color.decode("#7a4a24");
        Color straw = Color.decode("#f2cf73");
        Color strawDark = Color.decode("#b8893a");
        Color band = Color.decode("#d94f30");
        Color bucket = Color.decode("#e04848");
        Color outline = Color.decode("#3b2a1a");

        int cx = px + TILE / 2;
        boolean leftLifted = frame % 2 == 1;

        // Soft shadow on the sand.
        g2.setColor(new Color(0, 0, 0, 45));
        g2.fill(new Ellipse2D.Double(cx - 10, py + 34, 20, 5));

        // Legs: the lifted leg is drawn shorter so the two frames look like steps.
        int leftLen = leftLifted ? 5 : 7;
        int rightLen = leftLifted ? 7 : 5;
        g2.setColor(skin);
        g2.fillRect(cx - 6, py + 29, 4, leftLen);
        g2.fillRect(cx + 2, py + 29, 4, rightLen);
        g2.setColor(sandal);
        g2.fillRect(cx - 7, py + 29 + leftLen, 6, 2);
        g2.fillRect(cx + 1, py + 29 + rightLen, 6, 2);

        // Shorts.
        g2.setColor(shorts);
        g2.fillRoundRect(cx - 8, py + 25, 16, 6, 3, 3);

        // Arms (the right arm holds the bucket).
        g2.setColor(skin);
        g2.fillRoundRect(cx - 12, py + 19, 4, 8, 3, 3);
        g2.fillRoundRect(cx + 8, py + 19, 4, 8, 3, 3);

        // T-shirt with one pale stripe.
        g2.setColor(shirt);
        g2.fillRoundRect(cx - 9, py + 18, 18, 9, 5, 5);
        g2.setColor(stripe);
        g2.fillRect(cx - 9, py + 22, 18, 2);

        // Bucket in the right hand, bobbing by a pixel on the second frame.
        int by = py + 24 + (frame % 2);
        GeneralPath pail = new GeneralPath();
        pail.moveTo(cx + 9, by);
        pail.lineTo(cx + 18, by);
        pail.lineTo(cx + 17, by + 8);
        pail.lineTo(cx + 10, by + 8);
        pail.closePath();
        g2.setColor(bucket);
        g2.fill(pail);
        g2.setColor(outline);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(pail);
        g2.drawArc(cx + 9, by - 5, 9, 10, 0, 180);

        // Head.
        g2.setColor(skin);
        g2.fill(new Ellipse2D.Double(cx - 7, py + 5, 14, 14));
        g2.setColor(new Color(240, 120, 120, 120));
        g2.fill(new Ellipse2D.Double(cx - 6, py + 13, 3, 2));
        g2.fill(new Ellipse2D.Double(cx + 3, py + 13, 3, 2));
        g2.setColor(outline);
        g2.fillRect(cx - 4, py + 11, 2, 2);
        g2.fillRect(cx + 2, py + 11, 2, 2);
        g2.drawArc(cx - 3, py + 13, 6, 3, 200, 140);

        // Straw sun hat: a wide brim, a rounded crown, and a red band.
        g2.setColor(straw);
        g2.fill(new Ellipse2D.Double(cx - 14, py + 5, 28, 6));
        g2.setColor(strawDark);
        g2.draw(new Ellipse2D.Double(cx - 14, py + 5, 28, 6));
        g2.setColor(straw);
        g2.fillArc(cx - 7, py, 14, 14, 0, 180);
        g2.setColor(band);
        g2.fillRect(cx - 7, py + 5, 14, 2);
    }

    /*
     * Draws a crab centered in the tile at (col, row): a round red body with
     * six little legs, two eyes on stalks, and two rounded pincers held up on
     * either side. The eyes look the way the crab is walking (dir = +1 right,
     * -1 left). The legs scuttle between two frames (see creatureFrame), and the
     * pincers lift a little on the second frame. Drawn entirely in code.
     */
    private void drawCrab(Graphics g, double col, double row, int dir) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = (int) Math.round(col * TILE + TILE / 2.0);   // tile center x
        int cy = (int) Math.round(row * TILE + TILE / 2.0);   // tile center y

        Color shell = Color.decode("#d94f30");
        Color light = Color.decode("#ef7a57");
        Color dark = Color.decode("#8f2e18");

        int frame = creatureFrame(col, row);

        // Legs: three short lines angling down on each side of the body. The
        // two frames swap which legs reach out and which tuck in, so the crab
        // looks like it is scuttling.
        g2.setColor(dark);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            int ly = cy + 3 + i * 3;
            boolean reachOut = (i + frame) % 2 == 0;
            int footX = reachOut ? 16 : 13;
            int footY = reachOut ? ly + 3 : ly + 5;
            g2.drawLine(cx - 9, ly, cx - footX, footY);
            g2.drawLine(cx + 9, ly, cx + footX, footY);
        }

        // Arms reaching up and out to the pincers, which lift a pixel or two on
        // the second frame.
        int lift = frame * 2;
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(shell);
        g2.drawLine(cx - 9, cy, cx - 13, cy - 7 - lift);
        g2.drawLine(cx + 9, cy, cx + 13, cy - 7 - lift);

        // Pincers: a round claw on each side with a small notch cut in the top.
        for (int side = -1; side <= 1; side += 2) {
            double clawX = cx + side * 14;
            double clawY = cy - 11 - lift;
            g2.setColor(shell);
            g2.fill(new Ellipse2D.Double(clawX - 5, clawY - 5, 10, 10));
            g2.setColor(dark);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Ellipse2D.Double(clawX - 5, clawY - 5, 10, 10));
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) clawX, (int) clawY, (int) clawX + side * 2, (int) clawY - 5);
        }

        // Body: a wide rounded shell with a lighter top.
        g2.setColor(shell);
        g2.fill(new Ellipse2D.Double(cx - 12, cy - 5, 24, 16));
        g2.setColor(light);
        g2.fill(new Ellipse2D.Double(cx - 8, cy - 4, 16, 6));
        g2.setColor(dark);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(cx - 12, cy - 5, 24, 16));

        // Eye stalks with eyes on top; the pupils look the way the crab walks.
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(cx - 4, cy - 4, cx - 4, cy - 10);
        g2.drawLine(cx + 4, cy - 4, cx + 4, cy - 10);
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(cx - 7, cy - 16, 6, 6));
        g2.fill(new Ellipse2D.Double(cx + 1, cy - 16, 6, 6));
        g2.setColor(Color.BLACK);
        g2.fill(new Ellipse2D.Double(cx - 5 + dir, cy - 14, 2.5, 2.5));
        g2.fill(new Ellipse2D.Double(cx + 3 + dir, cy - 14, 2.5, 2.5));

        // A small smile.
        g2.setColor(dark);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawArc(cx - 3, cy + 3, 6, 4, 200, 140);
        g2.setStroke(new BasicStroke(1f));
    }

    /*
     * Draws a seagull centered in the tile at (col, row): a white body with two
     * raised grey wings, an orange beak, and a dark eye. The gull faces the way
     * it last moved is not tracked, so it is drawn facing right (toward its usual
     * prey). Drawn entirely in code, like the crab, shell, and rowboat.
     */
    private void drawGull(Graphics g, double col, double row) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = (int) Math.round(col * TILE + TILE / 2.0);   // tile center x
        int cy = (int) Math.round(row * TILE + TILE / 2.0);   // tile center y

        Color feather = Color.decode("#f4f4f4");
        Color wing = Color.decode("#a3adb8");
        Color beak = Color.decode("#e8a13a");
        Color outline = Color.decode("#6b7280");

        // Wings: two swept grey triangles behind the body. They flap between two
        // frames (see creatureFrame): raised in an M silhouette, then swept down
        // below the body.
        int tipY = creatureFrame(col, row) == 0 ? cy - 12 : cy + 9;
        GeneralPath wingL = new GeneralPath();
        wingL.moveTo(cx - 2, cy - 2);
        wingL.lineTo(cx - 16, tipY);
        wingL.lineTo(cx - 9, cy - 1);
        wingL.closePath();
        GeneralPath wingR = new GeneralPath();
        wingR.moveTo(cx + 2, cy - 2);
        wingR.lineTo(cx + 16, tipY);
        wingR.lineTo(cx + 9, cy - 1);
        wingR.closePath();
        g2.setColor(wing);
        g2.fill(wingL);
        g2.fill(wingR);
        // A thin outline so the wings stay visible over pale shallow water.
        g2.setColor(outline);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(wingL);
        g2.draw(wingR);

        // Body: a small horizontal white ellipse.
        g2.setColor(feather);
        int bodyW = 18;
        int bodyH = 11;
        g2.fill(new Ellipse2D.Double(cx - bodyW / 2.0, cy - bodyH / 2.0 + 2, bodyW, bodyH));
        g2.setColor(outline);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(cx - bodyW / 2.0, cy - bodyH / 2.0 + 2, bodyW, bodyH));

        // Head: a small circle on the right end of the body.
        int headX = cx + 8;
        int headY = cy - 2;
        g2.setColor(feather);
        g2.fill(new Ellipse2D.Double(headX - 4, headY - 4, 8, 8));
        g2.setColor(outline);
        g2.draw(new Ellipse2D.Double(headX - 4, headY - 4, 8, 8));

        // Eye.
        g2.setColor(Color.BLACK);
        g2.fill(new Ellipse2D.Double(headX + 1, headY - 2, 2, 2));

        // Beak: an orange triangle pointing right.
        GeneralPath bill = new GeneralPath();
        bill.moveTo(headX + 3, headY - 1);
        bill.lineTo(headX + 10, headY + 1);
        bill.lineTo(headX + 3, headY + 3);
        bill.closePath();
        g2.setColor(beak);
        g2.fill(bill);
    }

    /*
     * Draws a collectible seashell centered in the tile at (col, row). A simple
     * fan-shaped shell: a pale filled wedge with a few radiating ridges. Drawn
     * entirely in code, on top of the sand the Board already painted for 's'.
     */
    private void drawShell(Graphics g, int col, int row) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = col * TILE + TILE / 2;   // tile center x
        int cy = row * TILE + TILE / 2;   // tile center y

        Color fill = Color.decode("#f7d9c4");
        Color edge = Color.decode("#c98a5e");

        // Shell body: a fan wedge opening downward.
        GeneralPath body = new GeneralPath();
        body.moveTo(cx, cy + 9);                    // hinge at the bottom
        body.quadTo(cx - 11, cy + 2, cx - 9, cy - 8); // left rim
        body.quadTo(cx, cy - 13, cx + 9, cy - 8);    // top arc
        body.quadTo(cx + 11, cy + 2, cx, cy + 9);    // right rim
        body.closePath();
        g2.setColor(fill);
        g2.fill(body);
        g2.setColor(edge);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(body);

        // Ridges radiating from the hinge up toward the rim.
        g2.setStroke(new BasicStroke(1f));
        for (int dx = -6; dx <= 6; dx += 4) {
            g2.drawLine(cx, cy + 8, cx + dx, cy - 7);
        }
    }

    /*
     * Draws the rowboat (the win tile) centered in the tile at (col, row): a
     * small hull with a mast. Drawn entirely in code, on top of the water the
     * Board paints for 'R', so the boat reads as floating at the shore.
     */
    private void drawRowboat(Graphics g, int col, int row) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = col * TILE + TILE / 2;   // tile center x
        int cy = row * TILE + TILE / 2;   // tile center y

        Color hull = Color.decode("#8b5a2b");
        Color hullDark = Color.decode("#5e3d1c");

        // Mast.
        g2.setColor(hullDark);
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(cx, cy - 11, cx, cy + 3);

        // Sail: a small triangle off the mast.
        GeneralPath sail = new GeneralPath();
        sail.moveTo(cx, cy - 11);
        sail.lineTo(cx + 9, cy - 2);
        sail.lineTo(cx, cy - 2);
        sail.closePath();
        g2.setColor(Color.WHITE);
        g2.fill(sail);
        g2.setColor(hullDark);
        g2.draw(sail);

        // Hull: a shallow trapezoid boat body.
        GeneralPath boat = new GeneralPath();
        boat.moveTo(cx - 12, cy + 3);
        boat.lineTo(cx + 12, cy + 3);
        boat.lineTo(cx + 8, cy + 10);
        boat.lineTo(cx - 8, cy + 10);
        boat.closePath();
        g2.setColor(hull);
        g2.fill(boat);
        g2.setColor(hullDark);
        g2.draw(boat);
    }

    /*
     * Draws the single status bar in the top-left corner over the water row:
     * score, lives, and the shells collected on the current beach out of that
     * beach's total, all on one line. Only drawn while the game is actually
     * being played, so the title, win, and lose screens never show it.
     */
    private void drawHud(Graphics g, Game game) {
        if (game.getState() != Game.GameState.PLAYING) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        String status = "Beach " + game.getBeachNumber() + "/" + game.getBeachCount()
                + "   Score: " + game.getScore()
                + "   Lives: " + game.getLives()
                + "   Shells: " + game.getShellsCollected() + "/" + game.getTotalShells()
                + "   Tide: " + game.getTideLevel() + "/" + Game.MAX_TIDE;
        // A rounded, see-through dark panel behind white text, so the status
        // bar stays readable over the sea without looking pasted on.
        int textWidth = g2.getFontMetrics().stringWidth(status);
        g2.setColor(new Color(10, 30, 60, 150));
        g2.fillRoundRect(6, 6, textWidth + 20, 26, 14, 14);
        g2.setColor(Color.WHITE);
        g2.drawString(status, 16, 25);
    }

    /*
     * Draws the opening screen: the game title, a one-line objective, and the
     * prompt to press Enter. The Game switches out of the title state when the
     * player presses Enter; this method only paints it.
     */
    private void drawTitleScreen(Graphics g, int width, int height) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Evening-sky wash over the whole panel.
        g2.setPaint(new GradientPaint(0, 0, Color.decode("#1b2a49"),
                0, height, Color.decode("#e07a5f")));
        g2.fillRect(0, 0, width, height);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 56));
        drawCentered(g2, "LOW TIDE", width, 78);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
        drawCentered(g2, "Collect every shell on the beach, then reach your rowboat", width, 112);

        // A see-through panel holding a short legend: each kind of thing next to
        // its own picture, so a new player learns the rules from the game.
        int panelW = 620;
        int panelX = (width - panelW) / 2;
        int panelY = 132;
        int rowH = 44;
        String[] lines = {
            "Shells: pick up every one on the beach",
            "Rowboat: step aboard once all shells are collected",
            "Crabs walk back and forth. Touching one costs a life",
            "Gulls chase you. Touching one costs a life",
            "The tide rises every 15 turns and floods low sand.",
        };
        String tideDetail = "Get caught by the water and you lose a life";
        g2.setColor(new Color(10, 30, 60, 150));
        g2.fillRoundRect(panelX, panelY, panelW, rowH * lines.length + 28, 18, 18);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 17));
        for (int i = 0; i < lines.length; i++) {
            int iconX = panelX + 14;
            int iconY = panelY + 6 + i * rowH;
            Graphics2D icon = (Graphics2D) g2.create();
            icon.translate(iconX, iconY);
            switch (i) {
                case 0:
                    drawShell(icon, 0, 0);
                    break;
                case 1:
                    icon.setColor(WATER);
                    icon.fillRoundRect(0, 0, TILE, TILE, 10, 10);
                    drawRowboat(icon, 0, 0);
                    break;
                case 2:
                    drawCrab(icon, 0, 0, 1);
                    break;
                case 3:
                    drawGull(icon, 0, 0);
                    break;
                default:
                    icon.setColor(SHALLOW);
                    icon.fillRoundRect(0, 0, TILE, TILE, 10, 10);
                    drawWaves(icon, 0, 0, SHALLOW_WAVE);
                    break;
            }
            icon.dispose();
            g2.setColor(Color.WHITE);
            g2.drawString(lines[i], iconX + TILE + 14, iconY + 26);
        }
        g2.drawString(tideDetail, panelX + 14 + TILE + 14, panelY + 6 + (lines.length - 1) * rowH + 46);

        // Controls.
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        int controlsY = panelY + rowH * lines.length + 58;
        drawCentered(g2, "Arrow keys: move one tile (crabs and gulls move when you do)", width, controlsY);
        drawCentered(g2, "3 lives on each beach   \u2022   N: skip to the next beach", width, controlsY + 24);

        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        drawCentered(g2, "Press Enter to start", width, controlsY + 66);
    }

    // Draws a string horizontally centered at the given baseline y.
    private void drawCentered(Graphics g, String text, int width, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (width - fm.stringWidth(text)) / 2, y);
    }

    /*
     * Draws a translucent overlay with a "YOU WIN" message, the final score,
     * and the prompt to return to the title screen.
     */
    private void drawWinScreen(Graphics g, int width, int height, int score) {
        g.setColor(new Color(0, 90, 0, 170));
        g.fillRect(0, 0, width, height);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 48));
        String msg = "YOU WIN!";
        FontMetrics fm = g.getFontMetrics();
        int tx = (width - fm.stringWidth(msg)) / 2;
        int ty = height / 2;
        g.drawString(msg, tx, ty);

        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        String sub = "Final Score: " + score;
        FontMetrics subFm = g.getFontMetrics();
        int sx = (width - subFm.stringWidth(sub)) / 2;
        g.drawString(sub, sx, ty + 36);

        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        drawCentered(g, "Press Enter to return to the title screen", width, ty + 76);
    }

    /*
     * Draws a translucent overlay with a "YOU LOSE" message across the board
     * and the prompt to return to the title screen.
     */
    private void drawLoseScreen(Graphics g, int width, int height) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, width, height);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 48));
        String msg = "YOU LOSE";
        FontMetrics fm = g.getFontMetrics();
        int tx = (width - fm.stringWidth(msg)) / 2;
        int ty = height / 2;
        g.drawString(msg, tx, ty);

        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        drawCentered(g, "Out of lives", width, ty + 38);

        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        drawCentered(g, "Press Enter to return to the title screen", width, ty + 78);
    }
}
