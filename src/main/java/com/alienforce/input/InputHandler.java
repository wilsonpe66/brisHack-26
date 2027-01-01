package com.alienforce.input;

import com.alienforce.game.Game;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import lombok.Getter;
import net.java.games.input.Event;

/// Tracks keyboard and gamepad actions for the game.
public class InputHandler implements KeyListener {

    // Double-brace initializer: creates an anonymous HashMap subclass and immediately
    // populates it. Each entry maps a key code to a lambda that sets the corresponding flag.
    // Consumer<Boolean> accepts true (pressed) or false (released).
    private final Map<Integer, Consumer<Boolean>> keyMap;
    private final GamePadManager gamePadManager = new GamePadManager(this::gamePadEventHandler);
    private Game game = null;
    @Getter
    private boolean escapePressed;
    @Getter
    private boolean muteTogglePressed;
    @Getter
    private boolean leftPressed;
    @Getter
    private boolean rightPressed;
    @Getter
    private boolean upPressed;
    @Getter
    private boolean downPressed;
    @Getter
    private boolean shootPressed;
    @Getter
    private boolean superShootPressed;
    @Getter
    private boolean pausedPressed;

    /// Creates a `InputHandler` with the supplied configuration.
    ///
    /// @param game the application window used for fullscreen input
    public InputHandler(final Game game) {
        this.game = game;
        keyMap = new HashMap<>() {{
            put(KeyEvent.VK_ESCAPE, v -> escapePressed = v);
            put(KeyEvent.VK_M, v -> muteTogglePressed = v);
            put(KeyEvent.VK_W, v -> upPressed = v);
            put(KeyEvent.VK_UP, v -> upPressed = v);
            put(KeyEvent.VK_S, v -> downPressed = v);
            put(KeyEvent.VK_DOWN, v -> downPressed = v);
            put(KeyEvent.VK_A, v -> leftPressed = v);
            put(KeyEvent.VK_LEFT, v -> leftPressed = v);
            put(KeyEvent.VK_D, v -> rightPressed = v);
            put(KeyEvent.VK_RIGHT, v -> rightPressed = v);
            put(KeyEvent.VK_SPACE, v -> shootPressed = v);
            put(KeyEvent.VK_ENTER, v -> pausedPressed = v);
            put(KeyEvent.VK_Z, v -> shootPressed = v);
            put(KeyEvent.VK_X, v -> superShootPressed = v);
            put(KeyEvent.VK_F11, v -> game.toggleFullScreen());
        }};
    }

    /// Updates input state in response to a gamepad event.
    ///
    /// @param event the event
    private void gamePadEventHandler(final Event event) {
        final float value = event.getValue();
//        System.out.println(event);
        switch (event.getComponent().getName()) {
            case "Start" -> pausedPressed = value > 0;
            case "X", "rz" -> superShootPressed = value > 0;
            case "A", "Right Thumb" -> shootPressed = value > 0;
            case "pov" -> {
                switch ((int) (value * 8)) {
                    case 1 -> {
                        leftPressed = true;
                        rightPressed = false;
                        downPressed = false;
                        upPressed = true;
                    }
                    case 2 -> {
                        leftPressed = false;
                        rightPressed = false;
                        downPressed = false;
                        upPressed = true;
                    }
                    case 3 -> {
                        leftPressed = false;
                        rightPressed = true;
                        downPressed = false;
                        upPressed = true;
                    }
                    case 4 -> {
                        leftPressed = false;
                        rightPressed = true;
                        downPressed = false;
                        upPressed = false;
                    }
                    case 5 -> {
                        leftPressed = false;
                        rightPressed = true;
                        downPressed = true;
                        upPressed = false;
                    }
                    case 6 -> {
                        leftPressed = false;
                        rightPressed = false;
                        downPressed = true;
                        upPressed = false;
                    }
                    case 7 -> {
                        leftPressed = true;
                        rightPressed = false;
                        downPressed = true;
                        upPressed = false;
                    }
                    case 8 -> {
                        leftPressed = true;
                        rightPressed = false;
                        downPressed = false;
                        upPressed = false;
                    }
                    default -> {
                        leftPressed = false;
                        rightPressed = false;
                        downPressed = false;
                        upPressed = false;
                    }
                }
            }
        }
    }

    /// Polls the gamepad and dispatches its pending events.
    public void updateGamePad() {
        gamePadManager.update();
    }

    // keyTyped is for character input (e.g. typing text). Not used here — we only care about
    // key press/release for continuous movement, which is handled by keyPressed/keyReleased.
    /// Receives typed key events without changing the pressed-key state.
    ///
    /// @param event the event
    @Override
    public void keyTyped(final KeyEvent event) {
    }

    /// Marks the action associated with the pressed key as active.
    ///
    /// @param event the event
    @Override
    public void keyPressed(final KeyEvent event) {
        final Consumer<Boolean> action = keyMap.get(event.getKeyCode());
        if (action != null) {
            action.accept(true);
        }
    }

    /// Marks the action associated with the released key as inactive.
    ///
    /// @param event the event
    @Override
    public void keyReleased(final KeyEvent event) {
        final Consumer<Boolean> action = keyMap.get(event.getKeyCode());
        if (action != null) {
            action.accept(false);
        }
    }

    /// Clear all key states. Call when restarting so keys held during game over don't carry over.
    public void clearAllKeys() {
        escapePressed = false;
        muteTogglePressed = false;
        leftPressed = false;
        rightPressed = false;
        upPressed = false;
        downPressed = false;
        shootPressed = false;
        superShootPressed = false;
        pausedPressed = false;
    }
}
