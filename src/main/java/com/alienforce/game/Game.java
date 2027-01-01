package com.alienforce.game;

import static com.alienforce.utils.Constants.PLAYER_CARD_DATE;

import com.alienforce.assets.AssetManager;
import com.alienforce.assets.ImageKey;
import com.alienforce.assets.SoundLoopKey;
import com.alienforce.assets.SoundManager;
import com.alienforce.entities.Player;
import com.alienforce.input.GamePadManager;
import com.alienforce.leaderboard.GameStore;
import com.alienforce.leaderboard.PlayerData;
import com.alienforce.leaderboard.PlayerScore;
import com.alienforce.utils.Settings;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GraphicsDevice;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import lombok.Getter;
import net.java.games.input.Event;

/// Coordinates the application window, player selection, and game screens.
public class Game extends JFrame {

    static final String FULL_SCREEN_PROPERTY = "fullScreen";
    private static final Font ARIAL_FONT = new Font("Arial", Font.PLAIN, 20);
    private static final Font ARIA_BOLD = ARIAL_FONT.deriveFont(Font.BOLD);
    // CardLayout stacks panels on top of each other — only one is visible at a time.
    // Calling cardLayout.show(container, "name") switches which panel is displayed.
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContainer = new JPanel(cardLayout);
    private final GamePanel gamepanel;
    private final GameOverPanel gameOverPanel;
    private final GamePadManager gamePadManager = new GamePadManager(this::gamePadEventHandler);
    private final AtomicBoolean useMenuInputs;
    private final GameStore gameStore;
    private Rectangle windowedBounds;
    private GraphicsDevice fullScreenDevice;
    /// Whether the game window currently occupies the display in fullscreen mode.
    @Getter
    private boolean fullScreen;
    private boolean changingDisplayMode;
    @Getter
    private String playerName;

    /// Creates a `Game` with its default configuration.
    public Game() {
        gameStore = GameStore.load();
        playerName = gameStore.playerName();
        final MenuPanel menupanel = new MenuPanel(this);
        gamepanel = new GamePanel(this, gameStore);
        gameOverPanel = new GameOverPanel(this);
        useMenuInputs = new AtomicBoolean(true);

        // Each panel is registered under a string key used by cardLayout.show()
        mainContainer.add(menupanel, "MENU");
        mainContainer.add(gamepanel, "GAME");
        mainContainer.add(gameOverPanel, "GAME OVER");
        this.add(mainContainer);

        setTitle("Alien Force");
        setIconImages(loadWindowIcons());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            /// Saves the active game as appropriate and exits.
            ///
            /// @param event the event
            @Override
            public void windowClosing(final WindowEvent event) {
                quit();
            }

            /// Pauses an active game when the window loses focus.
            ///
            /// @param event the event
            public void windowDeactivated(final WindowEvent event) {
                if (changingDisplayMode) {
                    return;
                }
                final WorldState worldState = gamepanel.worldState;
                final Player player = worldState.getPlayer();
                if (player.isAlive() && player.getScore() > 0 && !worldState.isPaused()) {
                    worldState.pause();
                }
            }
        });
        setResizable(false); // Prevents layout glitches during gameplay

        // pack() sizes the JFrame to fit the preferred sizes of its child components
        this.pack();
        // setLocationRelativeTo(null) centres the window on screen
        this.setLocationRelativeTo(null);
        this.setVisible(true);

        registerGlobalKeyBindings();

        Thread.ofPlatform().start(() -> {
            while (true) {
                if (useMenuInputs.get()) {
                    gamePadManager.update();
                }
            }

        });
    }

    /// Loads the platform-specific window icon sizes from the application classpath.
    ///
    /// @return the boss-alien images ordered from smallest to largest
    private static List<Image> loadWindowIcons() {
        return List.of(
            AssetManager.getImage(ImageKey.ICON_16).get(),
            AssetManager.getImage(ImageKey.ICON_32).get(),
            AssetManager.getImage(ImageKey.ICON_64).get()
        );
    }


    /// Returns the action label for the current display mode.
    ///
    /// @param fullScreen whether fullscreen is currently active
    /// @return `Restore Screen` in fullscreen, otherwise `Full Screen`
    static String fullScreenButtonText(final boolean fullScreen) {
        return fullScreen ? "Restore Screen" : "Full Screen";
    }

    /// Returns the operating system user name, or an empty string if unavailable.
    ///
    /// @return the operating system user name, or an empty string if unavailable
    private static String platformUserName() {
        final String platformName = System.getProperty("user.name", "").trim();
        return platformName.length() <= 50 ? platformName : "";
    }

    /// Creates an opaque black panel.
    ///
    /// @return the new black panel
    private static JPanel getBlackPanel() {
        final JPanel blackPanel = new JPanel(new FlowLayout());
        blackPanel.setBackground(Color.BLACK);
        return blackPanel;
    }

    /// Builds the scrollable player selection list.
    ///
    /// @param playerCardInfoList the player card info list
    /// @param playerName         the player's name
    /// @return the list and its enclosing scroll pane
    private static PlayerSelectionList getPlayerSectionList(final List<PlayerCardInfo> playerCardInfoList, final String playerName) {
        final DefaultListModel<PlayerCardInfo> model = new DefaultListModel<>() {{
            playerCardInfoList.forEach(this::addElement);
        }};

        final JList<PlayerCardInfo> list = new JList<>(model) {
            /// Keeps the player list fitted to the viewport width.
            ///
            /// @return keeps the player list fitted to the viewport width
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
        };
        list.setCellRenderer(new PlayerCardRenderer());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(Themes.TABLE_BACKGROUND);
        list.setSelectionBackground(Themes.TABLE_SELECTION);
        list.setSelectionForeground(Color.WHITE);
        list.setFixedCellHeight(100);
        list.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        final JScrollPane jScrollPane = new JScrollPane(list);
        jScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        jScrollPane.setBorder(BorderFactory.createLineBorder(Themes.TABLE_GRID));
        jScrollPane.getViewport().setBackground(Themes.TABLE_BACKGROUND);
        final JScrollBar nameScrollBar = jScrollPane.getVerticalScrollBar();
        nameScrollBar.setBackground(Themes.SCROLLBAR_TRACK);
        nameScrollBar.setUnitIncrement(100);
        nameScrollBar.setUI(new DarkScrollBarUI());
        final AtomicInteger index = new AtomicInteger(-1);
        playerCardInfoList
            .stream()
            .takeWhile(s -> !s.playerName().equals(playerName))
            .forEach(_ -> index.incrementAndGet());

        final int selectedIndex = index.get();
        if (selectedIndex > -1) {
            list.setSelectedIndex(selectedIndex);
        }
        return new PlayerSelectionList(jScrollPane, list);
    }

    /// Updates input state in response to a gamepad event.
    ///
    /// @param event the event
    private void gamePadEventHandler(final Event event) {
        switch (event.getComponent().getName()) {
            case "A", "X", "rz", "Right Thumb", "Start" -> {
                if (event.getValue() > 0) {
                    restartGame();
                }
            }
            default -> {
            }
        }
    }

    /// Register key bindings on the root pane so they work regardless of which panel or component currently has focus.
    private void registerGlobalKeyBindings() {
        final JRootPane rootPane1 = getRootPane();
        final InputMap inputMap = rootPane1.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        final ActionMap actionMap = rootPane1.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke("pressed M"), "toggleMute");
        actionMap.put("toggleMute", new AbstractAction() {
            /// Handles the action event.
            ///
            /// @param e the e
            @Override
            public void actionPerformed(ActionEvent e) {
                SoundManager.setMuted(!Settings.muted);
            }
        });

        inputMap.put(KeyStroke.getKeyStroke("pressed F11"), "toggleFullScreen");
        actionMap.put("toggleFullScreen", new AbstractAction() {
            /// Handles the action event.
            ///
            /// @param event the event
            @Override
            public void actionPerformed(final ActionEvent event) {
                toggleFullScreen();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke("pressed ESCAPE"), "exitFullScreen");
        actionMap.put("exitFullScreen", new AbstractAction() {
            /// Handles the action event.
            ///
            /// @param event the event
            @Override
            public void actionPerformed(final ActionEvent event) {
                if (fullScreen) {
                    toggleFullScreen();
                }
            }
        });
    }

    /// Toggles fullscreen without changing the monitor's display mode.
    ///
    /// Fullscreen uses the display containing the window. The game panel scales its fixed logical viewport to the available resolution, and leaving fullscreen
    /// restores the window's previous bounds.
    public void toggleFullScreen() {
        changingDisplayMode = true;
        try {
            final boolean previousFullScreen = fullScreen;
            if (fullScreen) {
                leaveFullScreen();
            } else {
                enterFullScreen();
            }
            fullScreen = !fullScreen;
            firePropertyChange(FULL_SCREEN_PROPERTY, previousFullScreen, fullScreen);
            mainContainer.revalidate();
            mainContainer.repaint();
            gamepanel.requestFocusInWindow();
        } finally {
            changingDisplayMode = false;
        }
    }

    /// Enters fullscreen on the display containing the window.
    ///
    /// The current window bounds are saved before changing decoration state. When fullscreen windows are unsupported, this falls back to borderless maximized
    /// mode while preserving the display's current resolution.
    private void enterFullScreen() {
        windowedBounds = getBounds();
        fullScreenDevice = getGraphicsConfiguration().getDevice();
        dispose();
        setUndecorated(true);
        setResizable(false);
        if (fullScreenDevice.isFullScreenSupported()) {
            fullScreenDevice.setFullScreenWindow(this);
        } else {
            setExtendedState(JFrame.MAXIMIZED_BOTH);
            setVisible(true);
        }
    }

    /// Leaves fullscreen and restores the previously saved window bounds.
    ///
    /// If no bounds were captured, the frame is packed to its preferred size and centered on the screen.
    private void leaveFullScreen() {
        if (fullScreenDevice != null && fullScreenDevice.getFullScreenWindow() == this) {
            fullScreenDevice.setFullScreenWindow(null);
        }
        dispose();
        setUndecorated(false);
        setResizable(false);
        setExtendedState(JFrame.NORMAL);
        if (windowedBounds == null) {
            pack();
            setLocationRelativeTo(null);
        } else {
            setBounds(windowedBounds);
        }
        setVisible(true);
        fullScreenDevice = null;
    }

    /// Starts a game for the already selected player and records its start.
    public void showGameSameUser() {
        if (playerName == null || playerName.isBlank()) {
            return;
        }
        useMenuInputs.set(false);
        gameStore.recordPlay(playerName);
        cardLayout.show(mainContainer, "GAME");
        SoundManager.stop(SoundLoopKey.MENU_MUSIC);
        SoundManager.play(SoundLoopKey.BACK_GROUND);
        gamepanel.startGame();
        // requestFocusInWindow() is required for KeyListener to receive keyboard events.
        // Without focus, key presses go to another component and the player can't move.
        // getComponent(1) retrieves the GamePanel (index 1 in the CardLayout).
        mainContainer.getComponent(1).requestFocusInWindow();
    }

    /// Selects a player before starting a new game.
    public void showGameSwitchUser() {
        if (!ensurePlayerName()) {
            return;
        }
        showGameSameUser();
    }

    /// Records the completed game at its difficulty and displays that ranking.
    ///
    /// @param level the displayed level reached by the player
    /// @param difficulty the difficulty used for the completed game
    /// @param score the final score
    public void showGameOver(final int level, final Difficulty difficulty, final int score) {
        useMenuInputs.set(true);
        gameStore.addPlayerScore(
            PlayerScore
                .builder()
                .name(playerName)
                .level(level)
                .difficulty(difficulty)
                .score(score)
                .build()
        );

        gameOverPanel.setScore(score, level, gamepanel.worldState.getLeaderBoardStore().leaderBoard());
        SoundManager.stop(SoundLoopKey.BACK_GROUND);
        SoundManager.play(SoundLoopKey.MENU_MUSIC);
        cardLayout.show(mainContainer, "GAME OVER");

    }

    /// Resets the world and starts another game with the current player and difficulty.
    public void restartGameSameUser() {
        gamepanel.reset(gameStore.difficulty());
        showGameSameUser();
    }

    /// Opens player selection and starts a new game if a profile is chosen.
    public void restartGame() {
        showGameSwitchUser();
    }

    /// Records an active game when appropriate and exits the application.
    public void quit() {
        useMenuInputs.set(false);
        final Player player = gamepanel.worldState.getPlayer();
        if (player.isAlive() && player.getScore() > 0) {
            player.die();
            gameStore.addPlayerScore(
                PlayerScore
                    .builder()
                    .name(player.name())
                    .level(gamepanel.worldState.gameLevel().levelNumber() + 1)
                    .difficulty(gamepanel.worldState.getDifficulty())
                    .score(player.getScore())
                    .build()
            );
        }
        dispose();
        System.exit(0);
    }

    /// Prompts for player selection or creation when a name is required.
    ///
    /// @return `true` if a player was selected
    private boolean ensurePlayerName() {
        final List<ImageKey> imageKeys = List.of(
            ImageKey.SPACE_SHIP_1, ImageKey.SPACE_SHIP_2, ImageKey.SPACE_SHIP_3,
            ImageKey.SPACE_SHIP_4, ImageKey.SPACE_SHIP_5, ImageKey.SPACE_SHIP_6
        );
        final List<PlayerCardInfo> choices = gameStore.playerNames()
            .stream()
            .sorted(String::compareToIgnoreCase)
            .map(name -> {
                final PlayerScore personalBest = gameStore.getPersonalBest(gameStore.difficulty(), name).orElse(null);
                final int shipNumber = personalBest == null
                    ? Math.floorMod(name.toLowerCase().hashCode(), imageKeys.size())
                    : Player.getShipNumber(personalBest.level());

                return new PlayerCardInfo(
                    name, imageKeys.get(shipNumber), personalBest, gameStore.playerData(name).get()
                );
            })
            .toList();

        if (choices.isEmpty()) {
            return requestNewName(this, platformUserName())
                .map(this::selectPlayerName)
                .orElse(false);
        }

        while (true) {
            final JDialog modalDialog = new JDialog(this, "Select Player", true);
            modalDialog.setMinimumSize(new Dimension(820, 500));
            modalDialog.setLocationRelativeTo(this);

            final JPanel prompt = (JPanel) modalDialog.add(getBlackPanel());
            prompt.setLayout(new BoxLayout(prompt, BoxLayout.Y_AXIS));

            final JLabel message = (JLabel) prompt.add(new JLabel("A player must be selected to play!"));
            message.setFont(ARIA_BOLD);
            message.setForeground(Color.RED);
            message.setVisible(false);

            final JPanel difficultyPanel = (JPanel) prompt.add(getBlackPanel());
            final JLabel difficultyLabel = (JLabel) difficultyPanel.add(new JLabel("Difficulty"));
            difficultyLabel.setFont(ARIA_BOLD);
            difficultyLabel.setForeground(Color.YELLOW);
            final JComboBox<String> difficultyField = new JComboBox<>(Difficulty.labels.toArray(String[]::new));
            difficultyField.setSelectedItem(gameStore.difficulty().label());
            difficultyField.setFont(ARIAL_FONT.deriveFont(Font.BOLD, 16f));
            difficultyField.setBackground(Themes.TABLE_BACKGROUND);
            difficultyField.setForeground(Color.WHITE);
            difficultyField.setFocusable(false);
            difficultyPanel.add(difficultyField);

            final JLabel label = (JLabel) prompt.add(new JLabel("Player name"));
            final JPanel subPanel = (JPanel) prompt.add(getBlackPanel());
            label.setFont(ARIA_BOLD);
            label.setForeground(Color.YELLOW);

            final PlayerSelectionList playerSelection = getPlayerSectionList(choices, playerName);
            final JList<PlayerCardInfo> nameField = playerSelection.list();
            final JScrollPane nameScrollPane = playerSelection.pane();
            subPanel.setLayout(new BorderLayout());
            subPanel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
            subPanel.add(nameScrollPane, BorderLayout.CENTER);

            nameField.addListSelectionListener(event -> {
                if (event.getValueIsAdjusting()) {
                    return;
                }

                Optional
                    .ofNullable(nameField.getSelectedValue())
                    .map(PlayerCardInfo::playerName)
                    .map(gameStore::difficulty)
                    .ifPresent(difficultyField::setSelectedItem);
            });

            choices
                .stream()
                .filter(choice -> choice.playerName().equalsIgnoreCase(playerName))
                .findFirst()
                .ifPresent(choice -> nameField.setSelectedValue(choice, true));

            final var optNewName = new AtomicReference<Optional<String>>(Optional.empty());

            final JPanel buttonPanel = (JPanel) prompt.add(getBlackPanel());
            buttonPanel.setMinimumSize(new Dimension(10, 80));
            buttonPanel.add(new RoundedButton("Play", () -> {
                final Optional<String> selectedValue = Optional.ofNullable(nameField.getSelectedValue())
                    .map(PlayerCardInfo::playerName);

                if (selectedValue.isPresent()) {
                    gameStore.setDifficulty(
                        selectedValue.get(), Difficulty.valueFromLabel((String) difficultyField.getSelectedItem())
                    );
                    optNewName.set(selectedValue);
                    modalDialog.dispose();
                    return;
                }
                message.setVisible(true);
            }));
            buttonPanel.add(new RoundedButton("Add New Player", () -> {
                requestNewName(this, platformUserName())
                    .ifPresent(newName -> {
                        optNewName.set(Optional.of(newName));
                        modalDialog.dispose();
                    });
            }));
            buttonPanel.add(new RoundedButton("Cancel", () -> {
                optNewName.set(Optional.empty());
                modalDialog.dispose();
            }));

            // This line blocks user interaction with the main frame until closed
            modalDialog.setVisible(true);
            nameField.requestFocus();
            modalDialog.repaint();

            final var selection = optNewName.get();

            if (selection.isEmpty()) {
                playerName = null;
                return false;
            }

            final boolean selected = selectPlayerName(selection.get());
            if (selected) {
                gamepanel.reset(gameStore.difficulty());
            }
            return selected;
        }
    }

    /// Prompts for a player name and returns an empty optional on cancellation.
    ///
    /// @param parent      the parent
    /// @param initialName the initial name
    /// @return prompts for a player name and returns an empty optional on cancellation
    private Optional<String> requestNewName(final Frame parent, final String initialName) {
        final JDialog modalDialog = new JDialog(parent, "Add player name", true);
        modalDialog.setMinimumSize(new Dimension(700, 150));
        modalDialog.setLocationRelativeTo(this);

        final JPanel prompt = (JPanel) modalDialog.add(getBlackPanel());

        final JLabel message = (JLabel) prompt.add(new JLabel("Player name must unique and (1–50 characters)"));
        message.setFont(ARIA_BOLD);
        message.setForeground(Color.RED);
        message.setVisible(false);

        final JPanel subPanel = (JPanel) prompt.add(getBlackPanel());

        final JLabel label = (JLabel) subPanel.add(new JLabel("Player name"));
        label.setFont(ARIA_BOLD);
        label.setForeground(Color.YELLOW);

        final JTextField nameField = (JTextField) subPanel.add(new JTextField(initialName, 25));
        nameField.setFont(ARIAL_FONT);
        nameField.setBackground(Color.GRAY);
        nameField.setForeground(Color.YELLOW);
        nameField.setPreferredSize(new Dimension(200, 30));

        final var optNewName = new AtomicReference<Optional<String>>();

        final JPanel buttonPanel = (JPanel) prompt.add(getBlackPanel());
        buttonPanel.add(new RoundedButton("Confirm", () -> {
            final Optional<String> newValue = Optional.ofNullable(nameField.getText())
                .map(String::trim)
                .filter(value -> value.length() <= 50)
                .filter(Predicate.not(String::isEmpty));
            if (newValue.isPresent() && gameStore.addPlayerName(newValue.get())) {
                modalDialog.dispose();
                optNewName.set(newValue);
                return;
            }
            nameField.requestFocus();
            message.setVisible(true);
        }));
        buttonPanel.add(new RoundedButton("Cancel", modalDialog::dispose));

        // This line blocks user interaction with the main frame until closed
        modalDialog.setVisible(true);
        nameField.requestFocus();
        return optNewName.get();
    }

    /// Selects a stored player and updates the active player name.
    ///
    /// @param name the player name
    /// @return `true` if the stored player was selected
    private boolean selectPlayerName(final String name) {
        if (!gameStore.selectPlayerName(name)) {
            return false;
        }
        playerName = gameStore.playerName();
        return true;
    }

    /// Groups the player list with its scroll pane.
    ///
    /// @param pane the scroll pane containing the player list
    /// @param list the player card list
    private record PlayerSelectionList(JScrollPane pane, JList<PlayerCardInfo> list) {

    }

    /// Contains the player identity and statistics displayed on a selection card.
    ///
    /// @param playerName  the player name
    /// @param imageKey the ship image displayed on the card
    /// @param playerScore the selected difficulty's personal best, if any
    /// @param playerData the stored play count, difficulty, and last-played time
    public record PlayerCardInfo(
        String playerName,
        ImageKey imageKey,
        PlayerScore playerScore,
        PlayerData playerData
    ) {

        /// Formats the personal best score for a player card.
        ///
        /// @return formats the personal best score for a player card
        String bestScoreLabel() {
            return playerScore == null ? "Best score  —" : "Best score  %,d".formatted(playerScore.score());
        }

        /// Formats the personal best level for a player card.
        ///
        /// @return formats the personal best level for a player card
        String bestLevelLabel() {
            return playerScore == null ? "Best level  —" : "Best level  %d".formatted(playerScore.level());
        }

        /// Formats the date of the personal best, or a message when no games exist.
        ///
        /// @return formats the date of the personal best, or a message when no games exist
        String bestDateLabel() {
            return playerScore == null
                ? "No completed games yet"
                : "Best set  %s".formatted(playerScore.createTime().format(PLAYER_CARD_DATE));
        }

        /// Formats the most recent game start as a relative time, or a placeholder.
        ///
        /// @return the last-played label for this card
        String lastPlayedAsLabel() {
            final LocalDateTime localDateTime = playerData.lastPlayed();
            if (localDateTime == null) {
                return "Last Played —";
            }

            long duration = Duration.between(localDateTime, LocalDateTime.now()).getSeconds();
            if (duration < 60) {
                return "Last Played now";
            }

            duration /= 60;
            if (duration < 60) {
                return "Last Played %s minutes ago".formatted(duration);
            }

            duration /= 60;
            if (duration < 24) {
                return "Last Played %s hours ago".formatted(duration);
            }

            duration /= 24;
            if (duration < 31) {
                return "Last Played %s days ago".formatted(duration);
            }

            duration /= 31;
            if (duration < 12) {
                return "Last Played %s months ago".formatted(duration);
            }

            return "Last Played more than a year";
        }

        /// Formats the number of recorded plays for a player card.
        ///
        /// @return formats the number of recorded plays for a player card
        String playCountLabel() {
            return "Plays  %,d".formatted(playerData.playCount());
        }
    }

    /// Renders player selection cards with avatars and statistics.
    public static class PlayerCardRenderer extends JPanel implements ListCellRenderer<PlayerCardInfo> {

        private final Map<ImageKey, ImageIcon> imageMap = new HashMap<>();
        private final JLabel playerNameLabel = new JLabel();
        private final JLabel bestScoreLabel = new JLabel();
        private final JLabel bestLevelLabel = new JLabel();
        private final JLabel bestDateLabel = new JLabel();
        private final JLabel playCountLabel = new JLabel();
        private final JLabel avatarLabel = new JLabel();
        private final JLabel lastPlayedLabel = new JLabel();

        /// Creates a `PlayerCardRenderer` with its default configuration.
        public PlayerCardRenderer() {
            setLayout(new BorderLayout(16, 0));
            setOpaque(true);

            avatarLabel.setPreferredSize(new Dimension(72, 72));
            avatarLabel.setHorizontalAlignment(JLabel.CENTER);
            playerNameLabel.setFont(ARIA_BOLD.deriveFont(22f));

            final Font baseFont = ARIAL_FONT.deriveFont(Font.BOLD, 16f);
            bestScoreLabel.setFont(baseFont);
            bestLevelLabel.setFont(baseFont);
            bestDateLabel.setFont(ARIAL_FONT.deriveFont(14f));
            playCountLabel.setFont(baseFont);

            final JPanel detailsPanel = new JPanel(new BorderLayout(0, 5));
            detailsPanel.setOpaque(false);
            detailsPanel.add(playerNameLabel, BorderLayout.NORTH);

            final JPanel statsPanel = new JPanel(new GridLayout(2, 2, 12, 0));
            statsPanel.setOpaque(false);
            statsPanel.add(bestScoreLabel);
            statsPanel.add(bestLevelLabel);
            statsPanel.add(lastPlayedLabel);
            statsPanel.add(playCountLabel);
            statsPanel.add(bestDateLabel);
            detailsPanel.add(statsPanel, BorderLayout.CENTER);

            add(avatarLabel, BorderLayout.WEST);
            add(detailsPanel, BorderLayout.CENTER);
        }

        /// Configures a player card for the requested list entry.
        ///
        /// @param list         the list
        /// @param value        the value
        /// @param index        the index
        /// @param isSelected   the is selected
        /// @param cellHasFocus the cell has focus
        /// @return this renderer configured for the player
        @Override
        public Component getListCellRendererComponent(final JList<? extends PlayerCardInfo> list, final PlayerCardInfo value, final int index,
            final boolean isSelected,
            final boolean cellHasFocus) {
            imageMap.computeIfAbsent(
                value.imageKey(), imageKey -> AssetManager.getIcon(imageKey, 72, 72)
                    .orElse(null)
            );
            avatarLabel.setIcon(imageMap.get(value.imageKey()));
            playerNameLabel.setText(value.playerName());
            bestScoreLabel.setText(value.bestScoreLabel());
            bestLevelLabel.setText(value.bestLevelLabel());
            bestDateLabel.setText(value.bestDateLabel());
            playCountLabel.setText(value.playCountLabel());
            lastPlayedLabel.setText(value.lastPlayedAsLabel());

            final Color background = isSelected
                ? Themes.TABLE_SELECTION
                : index % 2 == 0 ? Themes.TABLE_BACKGROUND : Themes.TABLE_ALTERNATE_BACKGROUND;
            final Color primaryText = isSelected ? Color.WHITE : Themes.TABLE_FOREGROUND;
            final Color secondaryText = isSelected ? new Color(220, 235, 244) : new Color(165, 177, 196);
            setBackground(background);
            playerNameLabel.setForeground(primaryText);
            bestScoreLabel.setForeground(primaryText);
            bestLevelLabel.setForeground(primaryText);
            playCountLabel.setForeground(primaryText);
            bestDateLabel.setForeground(secondaryText);

            final boolean isLast = (index == list.getModel().getSize() - 1);
            final int dividerWidth = isLast ? 0 : 1;
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, dividerWidth, 0, Themes.TABLE_GRID),
                new EmptyBorder(12, 14, 12, 14)
            ));
            return this;
        }
    }
}
