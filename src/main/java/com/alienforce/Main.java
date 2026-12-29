package com.alienforce;

import com.alienforce.game.Game;

import javax.swing.SwingUtilities;

/// Launches the Alien Force desktop game.
public class Main {

    /// Starts the game on the Swing event dispatch thread.
    ///
    /// @param ignored an unused argument
    static void main(final String[] ignored) {
        SwingUtilities.invokeLater(Game::new);
    }
}
