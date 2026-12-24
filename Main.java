import javax.swing.*;
import java.awt.*;

/**
 * Main class
 * Creates the SwingUtilities invoke later
 * Initializes the GamePanel object and adds sprites
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public class Main {

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel
     * Adds sprites to the GamePanel
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Low Tide");

            // Initialize the game: the three-beach campaign, the player, the
            // crabs, the gulls, the shells, the score, and the lives. Game owns
            // which beach is active and the progression between them.
            Game game = new Game();

            // Initialize GamePanel to be a sand color, passing in the game
            GamePanel panel = new GamePanel(Color.decode("#e8d39b"), game);

            // Set up the frame parameters and make visible
            // Size the window to fit the beach exactly (40-pixel tiles), so there
            // is no empty strip below the board.
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            panel.setPreferredSize(new Dimension(game.getBoard().getWidth() * 40,
                    game.getBoard().getHeight() * 40));
            frame.add(panel);
            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

