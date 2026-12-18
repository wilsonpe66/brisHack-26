package com.alienforce.game;

import java.awt.Color;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicScrollBarUI;

final class DarkScrollBarUI extends BasicScrollBarUI {

    @Override
    protected void configureScrollBarColors() {
        trackColor = Themes.SCROLLBAR_TRACK;
        thumbColor = Themes.SCROLLBAR_THUMB;
        thumbDarkShadowColor = Themes.TABLE_GRID;
        thumbHighlightColor = new Color(105, 121, 151);
        thumbLightShadowColor = Themes.SCROLLBAR_THUMB;
    }

    @Override
    protected JButton createDecreaseButton(final int direction) {
        return createArrowButton(direction);
    }

    @Override
    protected JButton createIncreaseButton(final int direction) {
        return createArrowButton(direction);
    }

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
