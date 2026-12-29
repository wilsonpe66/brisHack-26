package com.alienforce.input;

import net.java.games.input.Controller;
import net.java.games.input.ControllerEnvironment;
import net.java.games.input.Event;

import java.util.function.Consumer;
import java.util.stream.Stream;

/// Polls a gamepad and forwards controller events to a consumer.
public class GamePadManager {
    private final Consumer<Event> consumer;
    private Controller controller;

    /// Creates a `GamePadManager` with the supplied configuration.
    ///
    /// @param consumer the consumer
    public GamePadManager(final Consumer<Event> consumer) {
        this.consumer = consumer;
        initialize();
    }

    /// Selects the first available gamepad controller.
    private void initialize() {
        controller = Stream.of(ControllerEnvironment.getDefaultEnvironment().getControllers())
                .filter(controllerLocal -> controllerLocal.getType() == Controller.Type.GAMEPAD)
                .findFirst()
                .orElse(null);
    }

    /// Advances this object by one update tick.
    public void update() {
        if (controller == null) {
            return;
        }

        controller.poll();
        final var queue = controller.getEventQueue();
        final var event = new Event();
        while (queue.getNextEvent(event)) {
            consumer.accept(event);
        }
    }
}
