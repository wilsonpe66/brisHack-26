package com.alienforce.game;

import com.alienforce.assets.AssetManager;
import com.alienforce.assets.ImageKey;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class A {

    public static class PanelJListExample {

        static void main(String[] args) {
            SwingUtilities.invokeLater(() -> {
                JFrame frame = new JFrame("JList with Panel Renderer");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.add(getPlayerSectionList(
                    List.of(
                        new PlayerCardInfo("Pete", ImageKey.ALIEN_BOSS_3),
                        new PlayerCardInfo("Lennox", ImageKey.SPACE_SHIP_2),
                        new PlayerCardInfo("Andy", ImageKey.PLANET_7)
                    )
                ));
                frame.setSize(380, 300);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            });
        }

        private static JScrollPane getPlayerSectionList(final List<PlayerCardInfo> playerCardInfoList) {
            final DefaultListModel<PlayerCardInfo> model = new DefaultListModel<>() {{
                playerCardInfoList.forEach(this::addElement);
            }};

            JList<PlayerCardInfo> list = new JList<>(model);
            list.addListSelectionListener((_) -> {
                System.out.println(model.get(list.getSelectedIndex()));
            });
            list.setCellRenderer(new TaskPanelRenderer());
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            list.setBackground(Color.DARK_GRAY);
            list.repaint();

            final JScrollPane jScrollPane = new JScrollPane(list);
            final JScrollBar nameScrollBar = jScrollPane.getVerticalScrollBar();
            nameScrollBar.setBackground(Themes.SCROLLBAR_TRACK);
            nameScrollBar.setUnitIncrement(28);
            nameScrollBar.setUI(new DarkScrollBarUI());
            return jScrollPane;
        }

        // 1. Data Model Object (Use a record or POJO, not a JPanel)
        public record PlayerCardInfo(String title, ImageKey imageKey) {

        }

        // 2. Custom Renderer extending JPanel
        public static class TaskPanelRenderer extends JPanel implements ListCellRenderer<PlayerCardInfo> {

            private final Map<ImageKey, ImageIcon> imageMap = new HashMap<>();
            private final JLabel titleLabel = new JLabel();
            private final JLabel badge = new JLabel();

            public TaskPanelRenderer() {
                setLayout(new BorderLayout(10, 4));
                setBorder(new EmptyBorder(8, 12, 8, 12));
                setOpaque(true); // Required for background selection colors to paint

                badge.setSize(new Dimension(250, 250));
                titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
                setForeground(Color.YELLOW);

                JPanel textPanel = new JPanel(new GridLayout(2, 1));
                textPanel.setOpaque(false); // Inherit parent renderer background
                textPanel.add(titleLabel);

                add(badge, BorderLayout.WEST);
                add(textPanel, BorderLayout.CENTER);
            }

            @Override
            public Component getListCellRendererComponent(
                JList<? extends PlayerCardInfo> list,
                PlayerCardInfo value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {

                badge.setSize(100, 100);
                // Populate data
                imageMap.computeIfAbsent(
                    value.imageKey, imageKey -> AssetManager.getIcon(imageKey)
                        .orElse(null)
                );
                badge.setIcon(imageMap.get(value.imageKey));
                titleLabel.setText(value.title());

                // Handle selection styling manually
                if (isSelected) {
                    setBackground(list.getSelectionBackground());
                    titleLabel.setForeground(list.getSelectionForeground());
                } else {
                    setBackground(list.getBackground());
                    titleLabel.setForeground(list.getForeground());
                }

                final boolean isLast = (index == list.getModel().getSize() - 1);
                final int boarderWidth = isLast ? 0 : 1;
                setBorder(BorderFactory.createMatteBorder(0, 0, boarderWidth, 0, Color.YELLOW));
                return this;
            }
        }
    }
}
