package com.alienforce.assets;

import lombok.Builder;

import javax.sound.sampled.Clip;
import java.util.Objects;

/// Wraps an audio clip with its resource key and playback operations.
///
/// @param soundKey the sound key
/// @param clip the clip
@Builder(toBuilder = true)
public record SuperClip(SoundKey soundKey, Clip clip) {

    /// Creates a wrapper for a non-null sound key and audio clip.
    ///
    /// @param soundKey the resource key associated with the clip
    /// @param clip the loaded audio clip
    /// @throws NullPointerException if either argument is null
    public SuperClip {
        Objects.requireNonNull(soundKey);
        Objects.requireNonNull(clip);
    }

    /// Reports whether the audio clip is currently running.
    ///
    /// @return whether the audio clip is currently running
    public boolean isRunning() {
        return clip.isRunning();
    }

    /// Moves the audio playback cursor to the requested frame.
    ///
    /// @param frames the audio frame position
    public void setFramePosition(final int frames) {
        clip.setFramePosition(frames);
    }

    /// Returns the current audio frame position.
    ///
    /// @return the current audio frame position
    public int framePosition() {
        return clip.getFramePosition();
    }

    /// Returns the number of audio frames in the clip.
    ///
    /// @return the number of audio frames in the clip
    public int frameLength() {
        return clip.getFrameLength();
    }

    /// Reports whether the sound key identifies a looping sound.
    ///
    /// @return whether the sound key identifies a looping sound
    public boolean isLoopable() {
        return soundKey instanceof SoundLoopKey;
    }

    /// Starts playback with the requested number of repetitions.
    ///
    /// @param count the number of additional loop repetitions
    public void loop(final int count) {
        clip.loop(count);
    }

    /// Stops playback of the requested sound.
    public void stop() {
        if (clip.isRunning()) {
            clip.stop();
        }
    }

    /// Starts audio playback unless the clip is already running.
    public void start() {
        if (clip.isRunning()) {
            return;
        }
        clip.start();
    }
}
