import java.util.HashMap;
import java.util.Map;

/**
 * RenderState class
 * A tiny, non-GUI holder for where sprites should be PAINTED as opposed to where
 * the game logic says they ARE. The turn-based Game stores integer tile
 * coordinates on Player/Crab/Gull and owns every rule; this class only carries
 * the smooth, fractional tile coordinates used during a slide animation plus the
 * player's current walk frame. GamePanel builds one of these per animation tick
 * and hands it to Art. Because Game/Crab/Gull/Player are never changed here, JUnit
 * tests never need timers or a GUI.
 *
 * @author Esha Bapat, CS 180 Blck.
 * @version December 12, 2026
 */
class RenderState {

    // Fractional visual position per object identity (keyed by the entity itself).
    private final Map<Object, double[]> positions = new HashMap<>();
    // Which frame of the two-frame walk cycle the player is currently in.
    private int walkFrame;

    /*
     * Records the fractional tile coordinates at which the given sprite
     * (a Player, Crab, or Gull) should be drawn this paint.
     */
    void setPosition(Object sprite, double col, double row) {
        positions.put(sprite, new double[] { col, row });
    }

    // Returns the recorded column for the sprite, or fallbackCol if it has none.
    double getCol(Object sprite, double fallbackCol) {
        double[] pos = positions.get(sprite);
        return pos != null ? pos[0] : fallbackCol;
    }

    // Returns the recorded row for the sprite, or fallbackRow if it has none.
    double getRow(Object sprite, double fallbackRow) {
        double[] pos = positions.get(sprite);
        return pos != null ? pos[1] : fallbackRow;
    }

    // Which of the two walk frames (0 or 1) the player's legs are in.
    int getWalkFrame() {
        return walkFrame;
    }

    void setWalkFrame(int frame) {
        this.walkFrame = frame;
    }
}
