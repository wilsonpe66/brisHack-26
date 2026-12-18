package com.alienforce.game;

import com.alienforce.leaderboard.LeaderBoard;
import com.alienforce.utils.Constants;
import com.alienforce.utils.CustomFonts;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

public class GameOverPanel extends JPanel {

    private static final Color TABLE_BACKGROUND = new Color(18, 22, 31);
    private static final Color TABLE_ALTERNATE_BACKGROUND = new Color(24, 30, 42);
    private static final Color TABLE_HEADER_BACKGROUND = new Color(37, 45, 61);
    private static final Color TABLE_FOREGROUND = new Color(232, 238, 247);
    private static final Color TABLE_GRID = new Color(57, 68, 88);
    private static final Color TABLE_SELECTION = new Color(40, 86, 112);
    private static final Color SCROLLBAR_TRACK = new Color(22, 27, 38);
    private static final Color SCROLLBAR_THUMB = new Color(83, 98, 124);

    private final JLabel scoreLabel;
    private final DefaultTableModel leaderboardModel;
    private final Game game;

    public GameOverPanel(final Game game) {
        this.game = game;
        setPreferredSize(new Dimension(Constants.WIDTH, Constants.HEIGHT));
        setBackground(new Color(30, 30, 40));
        // GridBagLayout centres components and allows flexible grid positioning
        setLayout(new GridBagLayout());
        // GridBagConstraints controls where each component sits in the grid
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; // all components in column 0 (single column layout)
        // Insets(top, left, bottom, right) — adds spacing around each component
        gbc.insets = new Insets(10, 0, 10, 0);

        final JLabel titleLabel = new JLabel("GAME OVER");
        titleLabel.setFont(CustomFonts.TITLE);
        titleLabel.setForeground(Color.WHITE);
        gbc.gridy = 0; // row 0
        add(titleLabel, gbc);

        scoreLabel = new JLabel("Score: 0");
        scoreLabel.setFont(CustomFonts.PLAIN_28);
        scoreLabel.setForeground(new Color(220, 220, 220));
        gbc.gridy = 1; // row 1
        add(scoreLabel, gbc);

        leaderboardModel = new DefaultTableModel(new Object[]{"Player", "Score", "Level", "Date"}, 0) {
            @Override
            public boolean isCellEditable(final int row, final int column) {
                return false;
            }
        };
        final JTable leaderboardTable = new JTable(leaderboardModel);
        leaderboardTable.setFont(CustomFonts.PLAIN_22);
        leaderboardTable.setRowHeight(28);
        leaderboardTable.setBackground(TABLE_BACKGROUND);
        leaderboardTable.setForeground(TABLE_FOREGROUND);
        leaderboardTable.setGridColor(TABLE_GRID);
        leaderboardTable.setSelectionBackground(TABLE_SELECTION);
        leaderboardTable.setSelectionForeground(Color.WHITE);
        leaderboardTable.setShowHorizontalLines(true);
        leaderboardTable.setShowVerticalLines(true);
        leaderboardTable.setIntercellSpacing(new Dimension(1, 1));
        leaderboardTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        leaderboardTable.setFillsViewportHeight(true);
        leaderboardTable.setDefaultRenderer(Object.class, new LeaderboardCellRenderer());
        leaderboardTable.getTableHeader().setFont(CustomFonts.PLAIN_22);
        leaderboardTable.getTableHeader().setBackground(TABLE_HEADER_BACKGROUND);
        leaderboardTable.getTableHeader().setForeground(TABLE_FOREGROUND);
        leaderboardTable.getTableHeader().setReorderingAllowed(false);
        leaderboardTable.getTableHeader().setDefaultRenderer(new LeaderboardHeaderRenderer());

        final JScrollPane tableScrollPane = new JScrollPane(leaderboardTable);
        tableScrollPane.setPreferredSize(new Dimension(700, 310));
        tableScrollPane.setBorder(BorderFactory.createLineBorder(TABLE_GRID));
        tableScrollPane.getViewport().setBackground(TABLE_BACKGROUND);
        tableScrollPane.getVerticalScrollBar().setBackground(SCROLLBAR_TRACK);
        tableScrollPane.getVerticalScrollBar().setUnitIncrement(28);
        tableScrollPane.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        gbc.gridy = 3;
        add(tableScrollPane, gbc);

        // FlowLayout(CENTER, hgap, vgap) places buttons side-by-side, centred
        final JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        // setOpaque(false) makes the panel transparent so the parent's background shows through
        buttonPanel.setOpaque(false);

        final JButton fullScreenButton = new RoundedButton(Game.fullScreenButtonText(game.isFullScreen()), game::toggleFullScreen);
        game.addPropertyChangeListener(
                Game.FULL_SCREEN_PROPERTY,
                event -> fullScreenButton.setText(Game.fullScreenButtonText((boolean) event.getNewValue()))
        );

        buttonPanel.add(new RoundedButton("Retry", game::restartGameSameUser));
        buttonPanel.add(new RoundedButton("Switch User", game::restartGame));
        buttonPanel.add(fullScreenButton);
        buttonPanel.add(new RoundedButton("GIVE UP", game::quit));

        gbc.gridy = 4;
        add(buttonPanel, gbc);
    }

    public void setScore(final int score, final int level, final LeaderBoard leaderBoard) {
        scoreLabel.setText("Score: %,d, Level: %d".formatted(score, level));

        leaderboardModel.setRowCount(0);
        final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MM-dd");
        final AtomicInteger rank = new AtomicInteger(1);
        leaderBoard.getTopScorers(10)
                .forEach(playerScore -> leaderboardModel.addRow(new Object[]{
                        playerScore.name(),
                        "%,d".formatted(playerScore.score()),
                        playerScore.level(),
                        playerScore.createTime().format(dateFormatter)
                }));
    }

    private static final class LeaderboardCellRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                final JTable table,
                final Object value,
                final boolean selected,
                final boolean focused,
                final int row,
                final int column
        ) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setForeground(selected ? Color.WHITE : TABLE_FOREGROUND);
            setBackground(selected
                    ? TABLE_SELECTION
                    : row % 2 == 0 ? TABLE_BACKGROUND : TABLE_ALTERNATE_BACKGROUND);
            setHorizontalAlignment(column == 0 ? LEFT : CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            return this;
        }
    }

    private static final class LeaderboardHeaderRenderer extends DefaultTableCellRenderer {

        private LeaderboardHeaderRenderer() {
            setHorizontalAlignment(CENTER);
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                final JTable table,
                final Object value,
                final boolean selected,
                final boolean focused,
                final int row,
                final int column
        ) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setFont(CustomFonts.PLAIN_22);
            setForeground(TABLE_FOREGROUND);
            setBackground(TABLE_HEADER_BACKGROUND);
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, TABLE_GRID));
            return this;
        }
    }

    private static final class DarkScrollBarUI extends BasicScrollBarUI {

        @Override
        protected void configureScrollBarColors() {
            trackColor = SCROLLBAR_TRACK;
            thumbColor = SCROLLBAR_THUMB;
            thumbDarkShadowColor = TABLE_GRID;
            thumbHighlightColor = new Color(105, 121, 151);
            thumbLightShadowColor = SCROLLBAR_THUMB;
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
                    SCROLLBAR_TRACK,
                    TABLE_GRID,
                    TABLE_FOREGROUND,
                    SCROLLBAR_TRACK
            );
        }
    }
}
