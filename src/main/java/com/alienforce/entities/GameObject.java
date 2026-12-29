package com.alienforce.entities;

import static com.alienforce.game.GamePanel.getAffineTransform;

import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.Optional;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.awt.Image;

/// Stores shared entity state and supplies default rendering and health behavior.
@Setter
@Getter
@ToString
public abstract class GameObject implements Updatable, Collidable {

    private static Image sprite;
    private Velocity velocity;
    private double rotationAngle; // radians
    private Position position;
    private double radius;
    private int health;
    private double scale = 1.0;

    /// Reports whether health is greater than zero.
    ///
    /// @return whether health is greater than zero
    public final boolean isAlive() {
        return health > 0;
    }

    /// Reports whether the object has no remaining health.
    ///
    /// @return whether the object has no remaining health
    public final boolean isDead() {
        return !isAlive();
    }

    /// Marks the object as dead by setting its health to zero.
    public void die() {
        health = 0;
    }

    /// Returns the image used to draw this object, or `null` if no sprite is available.
    ///
    /// @return the image used to draw this object, or `null` if no sprite is available
    public abstract Image getSprite();

    /// Returns the drawing color for the current transition or object state.
    ///
    /// @return the drawing color for the current transition or object state
    public Color getColor() {
        return Color.WHITE;
    }

    /// Draws the object at its current position, rotation, and scale.
    ///
    /// @param graphics the graphics context to draw into
    public void repaint(final Graphics graphics) {
        final Graphics2D g2d = (Graphics2D) graphics;
        Optional
            .ofNullable(getSprite())
            .ifPresentOrElse(sprite -> {
                    final int w = sprite.getWidth(null);
                    final int h = sprite.getHeight(null);
                    if (w <= 0 || h <= 0) {
                        return;
                    }
                    final AffineTransform transform = getAffineTransform(this, w, h);

                    g2d.drawImage(sprite, transform, null);
                },
                () -> {
                    g2d.setColor(getColor());
                    final Position position = getPosition();
                    g2d.fillOval((int) position.x(), (int) position.y(), (int) getRadius(),
                        (int) getRadius());
                }
            );
    }

}
