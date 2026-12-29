package com.alienforce.game;

import java.awt.Color;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicScrollBarUI;

/// Applies the game dark theme to Swing scrollbars.
final class DarkScrollBarUI extends BasicScrollBarUI {

    /// Applies the dark theme to the scrollbar.
    @Override
    protected void configureScrollBarColors() {
        trackColor = Themes.SCROLLBAR_TRACK;
        thumbColor = Themes.SCROLLBAR_THUMB;
        thumbDarkShadowColor = Themes.TABLE_GRID;
        thumbHighlightColor = new Color(105, 121, 151);
        thumbLightShadowColor = Themes.SCROLLBAR_THUMB;
    }

    /// Creates the scrollbar decrease button.
    ///
    /// @param direction the direction
    /// @return the decrease button
    @Override
    protected JButton createDecreaseButton(final int direction) {
        return createArrowButton(direction);
    }

    /// Creates the scrollbar increase button.
    ///
    /// @param direction the direction
    /// @return the increase button
    @Override
    protected JButton createIncreaseButton(final int direction) {
        return createArrowButton(direction);
    }

    /// Creates a scrollbar arrow button with the dark theme.
    ///
    /// @param direction the direction
    /// @return the themed arrow button
    private JButton createArrowButton(final int direction) {
        return new BasicArrowButton(
            direction,
            Themes.SCROLLBAR_TRACK,
            Themes.TABLE_GRID,
            Themes.TABLE_FOREGROUND,
            Themes.SCROLLBAR_TRACK
        );
    }
}
