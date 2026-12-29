package com.alienforce.assets;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.FloatControl.Type;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.swing.ImageIcon;

/// Loads images and audio resources and caches reusable clips.
public class AssetManager {

    private static final Map<String, SuperClip> clips = new ConcurrentHashMap<>();

    /// Resolves a resource relative to the asset directory.
    ///
    /// @param path the path
    /// @return the resource URL, or an empty optional if absent
    public static Optional<URL> getResource(final String path) {
        return Optional.of(path).map(AssetManager.class::getResource);
    }

    /// Loads the image identified by the asset key when available.
    ///
    /// @param imageKey the image key
    /// @return the loaded image, or an empty optional if absent
    public static Optional<Image> getImage(final ImageKey imageKey) {
        return getResource("images/" + imageKey.resourceId())
            .map(Toolkit.getDefaultToolkit()::getImage);
    }

    /// Retrieves an image icon with the default dimensions of 64 × 64.
    ///
    /// @param imageKey the key identifying the image
    /// @return an Optional containing the resized image icon, if available
    public static Optional<ImageIcon> getIcon(final ImageKey imageKey) {
        return getImage(imageKey).map(AssetManager::getIcon);
    }

    /// Resizes the given image to a 80 × 80 image icon.
    ///
    /// @param image the image to be resized
    /// @return a new resized image icon
    public static ImageIcon getIcon(final Image image) {
        return getIcon(image, 80, 80);
    }


    /// Retrieves an image icon with the specified dimensions.
    ///
    /// @param imageKey     the key identifying the image
    /// @param targetWidth  the desired width
    /// @param targetHeight the desired height
    /// @return an Optional containing the resized image icon, if available
    public static Optional<ImageIcon> getIcon(final ImageKey imageKey, final int targetWidth,
        final int targetHeight) {
        return getImage(imageKey)
            .map(image -> getIcon(image, targetWidth, targetHeight));
    }

    /// Resizes the given image to the specified dimensions.
    ///
    /// Transparency is preserved, and bicubic interpolation is used to improve the quality of the resized image.
    ///
    /// @param image        the image to be resized
    /// @param targetWidth  the desired width
    /// @param targetHeight the desired height
    /// @return a new resized image icon
    /// @throws NullPointerException     if the image is null
    /// @throws IllegalArgumentException if either dimension is non-positive
    public static ImageIcon getIcon(final Image image, final int targetWidth,
        final int targetHeight) {

        final BufferedImage resized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            graphics.setRenderingHint(
                RenderingHints.KEY_ALPHA_INTERPOLATION,
                RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY
            );

            graphics.drawImage(new ImageIcon(image).getImage(), 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }

        return new ImageIcon(resized);
    }

    /// Loads a new audio clip and applies the configured volume without caching it.
    ///
    /// @param soundKey the sound key
    /// @return the loaded clip, or an empty optional if loading fails
    private static Optional<SuperClip> getClipNoCache(final SoundKey soundKey) {
        System.out.printf("Loading %s%n", soundKey);
        return getAudioInputStream(soundKey.resourceId())
            .map(audioInputStream -> {
                try {
                    // Clip is a pre-loaded audio buffer that can be started/stopped
                    final Clip aClip = AudioSystem.getClip();
                    aClip.open(audioInputStream);
                    soundKey.soundVolume().ifPresent(volume -> {
                        final FloatControl control = (FloatControl) aClip.getControl(Type.MASTER_GAIN);
                        control.setValue(volume);
                    });
                    return new SuperClip(soundKey, aClip);
                } catch (final Exception exception) {
                    System.err.println(exception);
                }
                return null;
            });
    }

    /// Returns a cached audio clip, loading and caching it on first access.
    ///
    /// @param soundKey the sound key
    /// @return the cached or newly loaded clip, or an empty optional if unavailable
    public static Optional<SuperClip> getClip(final SoundKey soundKey) {
        final var aClip = new AtomicReference<>(clips.get(soundKey.resourceId()));
        if (aClip.get() == null) {
            getClipNoCache(soundKey)
                .ifPresent(localClip -> {
                    clips.put(soundKey.resourceId(), localClip);
                    aClip.set(localClip);
                });
        }
        return Optional.ofNullable(aClip.get());
    }

    /// Opens an audio resource, returning an empty optional if loading fails.
    ///
    /// @param path the path
    /// @return the audio stream, or an empty optional if unavailable
    public static Optional<AudioInputStream> getAudioInputStream(final String path) {
        return getResource("sounds/" + path)
            .map(url -> {
                try {
                    return AudioSystem.getAudioInputStream(url);
                } catch (final UnsupportedAudioFileException | IOException exception) {
                    System.err.println("Error loading audio file: " + url);
                    System.err.println("Exception: " + exception.getMessage());
                    exception.printStackTrace();
                }
                return null;
            });
    }
}
