package com.alienforce.game;

import com.alienforce.assets.SoundLoopKey;
import com.alienforce.assets.SoundManager;
import com.alienforce.entities.Explosion;
import com.alienforce.entities.GameObject;
import com.alienforce.entities.Planet;
import com.alienforce.entities.Player;
import com.alienforce.game.ViewPort.ViewPortData;
import com.alienforce.input.InputHandler;
import com.alienforce.leaderboard.GameStore;
import com.alienforce.motion.Position;
import com.alienforce.utils.ColorTransition;
import com.alienforce.utils.Constants;
import com.alienforce.utils.CustomFonts;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.AffineTransform;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;

/// Runs the game timer and renders the active world and status indicators.
public class GamePanel extends JPanel implements ActionListener {

    private static final ColorTransition colorTransition = new ColorTransition(List.of(
        Color.YELLOW, Color.CYAN, Color.RED, Color.YELLOW
    ));
    private static final Random random = new Random();

    private static double pauseTime = 0;
    private final Lazy<Background> backGround = Lazy.of(Background::new);
    private final Timer gameTimer;
    private final InputHandler inputHandler;
    private final Game game;
    private final GameStore leaderBoardStore;
    WorldState worldState;

    /// Creates a `GamePanel` with the supplied configuration.
    ///
    /// @param game the application window that owns this panel
    /// @param leaderBoardStore the persistent player and score store
    public GamePanel(final Game game, final GameStore leaderBoardStore) {
        this.game = game;
        inputHandler = new InputHandler(game);
        this.leaderBoardStore = leaderBoardStore;

        setPreferredSize(new Dimension(Constants.WIDTH, Constants.HEIGHT));
        setBackground(Color.BLACK);
        // setFocusable(true) allows this panel to receive keyboard events via KeyListener
        setFocusable(true);
        addKeyListener(inputHandler);

        worldState = new WorldState(inputHandler, leaderBoardStore, leaderBoardStore.difficulty());

        // Swing Timer fires actionPerformed() every FRAME_DELAY ms (~16 ms = 60 FPS).
        // This is the game loop driver — each tick updates state and repaints.
        gameTimer = new Timer(Constants.FRAME_DELAY, this);
        // Timer started in startGame() when user presses Play
    }

    /// Builds an AffineTransform to position, rotate, and scale a sprite. Transforms are applied in reverse order (last added = first applied):
    ///
    /// 1. `translate(-w / 2, -h / 2)` shifts the sprite center to the origin.
    /// 2. `scale` resizes the sprite.
    /// 3. `rotate` turns the sprite around its center, adding 270 degrees to align its default direction.
    /// 4. `translate(cx, cy)` moves the origin to the object's world position.
    ///
    /// @param object the object
    /// @param w the sprite width in pixels
    /// @param h the sprite height in pixels
    /// @return the transform from sprite coordinates to world coordinates
    public static AffineTransform getAffineTransform(final GameObject object, int w, int h) {
        final Position position = object.getPosition();
        final double cx = position.x();
        final double cy = position.y();

        final AffineTransform transform = new AffineTransform();
        transform.translate(cx, cy);
        transform.rotate(object.getRotationAngle() + Math.toRadians(270));
        transform.scale(object.getScale(), object.getScale());
        transform.translate(-w / 2.0, -h / 2.0);
        return transform;
    }

    /// Draws the player health indicator.
    ///
    /// @param graphics the graphics context to draw into
    /// @param player the player whose health is displayed
    private static void drawHealthBar(final Graphics graphics, final Player player) {
        graphics.setColor(Color.RED);
        final int X_RIGHT_MARGIN = 10;
        final int MAX_HEALTH = 100;
        final int startX = Constants.WIDTH - 2 * MAX_HEALTH - X_RIGHT_MARGIN;

        graphics.fillRect(startX, 20, 2 * MAX_HEALTH, 10);
        graphics.setColor(Color.GREEN);
        graphics.fillRect(startX, 20, 2 * player.getHealth(), 10);
        graphics.setColor(Color.YELLOW);
        graphics.drawRect(startX, 20, 2 * MAX_HEALTH, 10);
    }

    /// Draws continuous-fire stamina and its cooldown indicator.
    ///
    /// @param graphics the graphics context to draw into
    /// @param player the player whose stamina is displayed
    private static void drawStaminaBar(final Graphics graphics, final Player player) {
        graphics.setColor(player.isContinuousFireCoolingDown() ? Color.DARK_GRAY : Color.CYAN);
        final int X_RIGHT_MARGIN = 10;
        final int MAX_HEALTH = 100;
        final int startX = Constants.WIDTH - 2 * MAX_HEALTH - X_RIGHT_MARGIN;

        graphics.fillRect(startX, 40, 2 * MAX_HEALTH, 10);
        graphics.setColor(Color.GREEN.darker());
        graphics.fillRect(startX, 40, 2 * player.getStamina(), 10);
        graphics.setColor(Color.YELLOW);
        graphics.drawRect(startX, 40, 2 * MAX_HEALTH, 10);

        if (player.isContinuousFireCoolingDown()) {
            graphics.setFont(CustomFonts.PLAIN_10.deriveFont(Font.ITALIC));
            graphics.drawString(
                "Continuous fire cooldown: %ds".formatted(player.getContinuousFireCooldownSeconds()),
                startX, 60
            );
        }
    }

    /// Draws the pause indicator with its animated color.
    ///
    /// @param graphics the graphics context to draw into
    private static void showPauseAction(final Graphics graphics) {
        graphics.setFont(CustomFonts.TITLE);
        pauseTime += .02;
        if (pauseTime > 3) {
            pauseTime -= 3;
        }
        graphics.setColor(Color.BLACK);
        graphics.drawString("PAUSED", Constants.WIDTH / 2 - 400 + 2, (Constants.HEIGHT + CustomFonts.TITLE.getSize()) / 2 + 2);

        graphics.setColor(colorTransition.getColor(pauseTime));
        graphics.drawString("PAUSED", Constants.WIDTH / 2 - 400, (Constants.HEIGHT + CustomFonts.TITLE.getSize()) / 2);
    }

    /// Starts the Swing timer when entering gameplay.
    public void startGame() {
        if (!gameTimer.isRunning()) {
            gameTimer.start();
        }
    }

    /// Stops the Swing timer after player death.
    public void stopGame() {
        gameTimer.stop();
    }

    /// Reset world state for a new game.
    ///
    /// @param difficulty the game difficulty
    public void reset(final Difficulty difficulty) {
        inputHandler.clearAllKeys(); // keys held during game over never got keyReleased (panel lost focus)
        SoundManager.stop(SoundLoopKey.THRUSTER);
        worldState = new WorldState(inputHandler, leaderBoardStore, difficulty);
    }

    // called every frame
    /// Advances the world, opens game over on death, and repaints the panel.
    ///
    /// @param event the event
    @Override
    public void actionPerformed(final ActionEvent event) {
        worldState.updateState();
        final Player player = worldState.getPlayer();
        if (player.isDead()) {
            stopGame();
            game.showGameOver(worldState.gameLevel().levelNumber() + 1, worldState.getDifficulty(), player.getScore());
        }
        repaint();
    }

    // paintComponent is called by Swing whenever the panel needs to be redrawn (e.game. after repaint()).
    // Always call super.paintComponent(game) first to clear the previous frame.
    /// Renders the world inside the scaled logical viewport.
    ///
    /// @param game the panel's graphics context
    @Override
    protected void paintComponent(final Graphics game) {
        super.paintComponent(game);

        final ViewPort viewPort = (viewPortGraphics, viewPortData) -> {
            drawBackground(viewPortGraphics, viewPortData);
            drawObjects(viewPortGraphics);
            drawHud(viewPortGraphics);
        };
        viewPort.draw(game, getWidth(), getHeight());
    }

    /// Draws the background in the supplied viewport.
    ///
    /// @param graphics the graphics context to draw into
    /// @param viewPortData the viewport dimensions and scale
    private void drawBackground(final Graphics graphics, final ViewPortData viewPortData) {
        backGround.get()
            .ifPresent(background -> background.drawBackground(graphics, viewPortData));
        graphics.setColor(Color.WHITE);
    }

    /// Draws the player sprite, name, difficulty, score, level, and applicable status bars.
    ///
    /// @param graphics the graphics context to draw into
    private void drawHud(final Graphics graphics) {
        graphics.setColor(Color.WHITE);
        graphics.setFont(CustomFonts.PLAIN_24);

        final Player player = worldState.getPlayer();
        final int levelNumber = worldState.gameLevel().levelNumber() + 1;
        graphics.drawImage(player.getSprite(), 20, 20, 72, 60, null);
        graphics.setColor(Color.BLUE);
        graphics.setFont(CustomFonts.HUD_TITLE);
        graphics.drawString(game.getPlayerName(), 98, 48);

        graphics.setFont(CustomFonts.PLAIN_10.deriveFont(Font.BOLD, 14f));
        graphics.setColor(Color.GREEN);
        graphics.setFont(CustomFonts.HUD_TITLE.deriveFont(CustomFonts.HUD_TITLE.getSize()*.3f));
        graphics.drawString(worldState.getDifficulty().label(), 98, 67);

        final String scoreString = "Score: %,d".formatted(player.getScore());
        final String levelAsLabel = "Level: %s".formatted(levelNumber);
        int middleX = (Constants.WIDTH / 2) - Math.max(levelAsLabel.length(), scoreString.length()) * 5;

        graphics.setFont(CustomFonts.PLAIN_24.deriveFont(Font.BOLD));
        graphics.setColor(Color.WHITE);

        graphics.drawString(scoreString, middleX, 65);

        graphics.setColor(Color.YELLOW);
        graphics.drawString(levelAsLabel, middleX, 40);

        drawHealthBar(graphics, player);
        if (worldState.getDifficulty() != Difficulty.EASY) {
            drawStaminaBar(graphics, player);
        }
    }

    /// Draws game objects, explosions, and the pause overlay.
    ///
    /// @param graphics the graphics context to draw into
    private void drawObjects(final Graphics graphics) {
        final Graphics2D g2d = (Graphics2D) graphics;

        worldState.backgroundObjects.forEach(gameObject -> {
            switch (gameObject) {
                case Planet planet -> planet.repaint(g2d);
                default -> {
                }
            }
        });

        worldState.explosionObjects.forEach(gameObject -> {
            switch (gameObject) {
                case Explosion explosion -> explosion.repaint(g2d);
                default -> {
                }
            }
        });

        // iterate over worldState
        worldState.objects
            .stream()
            .filter(gameObject -> Objects.nonNull(gameObject.getSprite()))
            .forEach(object -> object.repaint(g2d));

        if (worldState.isPaused()) {
            showPauseAction(graphics);
        }
    }


}
