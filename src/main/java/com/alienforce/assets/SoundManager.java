package com.alienforce.assets;

import com.alienforce.utils.Settings;

import javax.sound.sampled.Clip;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/// Controls sound effects, requested loops, muting, and paused playback.
public class SoundManager {

    /// Looping clips by soundKey – can be stopped later with stop(soundKey).
    private static final Map<SoundLoopKey, SuperClip> loopingClips = new HashMap<>();
    private static final Set<SoundLoopKey> requestedLoops = EnumSet.noneOf(SoundLoopKey.class);
    private static boolean paused = false;

    /// Plays a one-shot sound by rewinding its cached clip, unless sound is muted.
    ///
    /// @param soundKey the resource key of the sound effect
    public static void play(final SoundKey soundKey) {
        if (Settings.muted) {
            return;
        }

        AssetManager.getClip(soundKey)
                .ifPresent(clip -> {
                    clip.setFramePosition(0);
                    clip.start();
                });
    }

    /// Start a looping sound under the given soundLoopKey. No-op if that soundLoopKey is already playing.
    ///
    /// @param soundLoopKey the soundLoopKey of the looping clip
    public static synchronized void play(final SoundLoopKey soundLoopKey) {
        requestedLoops.add(soundLoopKey);
        if (Settings.muted || paused) {
            return;
        }

        AssetManager.getClip(soundLoopKey)
                .ifPresent(clip -> {
                    loopingClips.put(soundLoopKey, clip);
                    startLoop(clip);
                });
    }

    /// Pauses or resumes requested loops while respecting the mute setting.
    ///
    /// @param isPaused whether looping playback should be paused
    public static synchronized void togglePauseLooping(final boolean isPaused) {
        paused = isPaused;
        if (paused || Settings.muted) {
            stopPlaybackOnly();
            return;
        }

        // This method is called from the game loop, so it also recovers a requested loop
        // if the underlying audio line unexpectedly stopped.
        resumeRequestedLoops();
    }

    /// Stop a looping sound by soundLoopKey. Safe to call if not playing.
    ///
    /// @param soundLoopKey the sound loop key
    public static synchronized void stop(final SoundLoopKey soundLoopKey) {
        requestedLoops.remove(soundLoopKey);
        final SuperClip clip = loopingClips.remove(soundLoopKey);
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
        }
    }

    /// Stops playback of the requested sound.
    ///
    /// @param soundLoopKey the sound loop key
    public static void stop(final SoundEffectKey soundLoopKey) {
        AssetManager.getClip(soundLoopKey)
                .ifPresent(SuperClip::stop);
    }

    /// Stop all currently looping sounds.
    public static synchronized void stopAllLooping() {
        requestedLoops.clear();
        loopingClips.values().forEach(SuperClip::stop);
        loopingClips.clear();
    }

    /// Set the muted state. When muting, all currently looping sounds are stopped but remembered. When unmuting, remembered loops are restarted.
    ///
    /// @param muted the muted
    public static synchronized void setMuted(final boolean muted) {
        Settings.muted = muted;
        if (muted) {
            stopPlaybackOnly();
            return;
        }

        if (!paused) {
            resumeRequestedLoops();
        }
    }

    /// Restarts the loops that are still requested.
    private static void resumeRequestedLoops() {
        requestedLoops.forEach(soundLoopKey -> AssetManager.getClip(soundLoopKey)
                .ifPresent(clip -> {
                    loopingClips.put(soundLoopKey, clip);
                    startLoop(clip);
                }));
    }

    /// Starts continuous playback, rewinding a clip that has reached its end.
    ///
    /// @param clip the clip
    private static void startLoop(final SuperClip clip) {
        if (clip.isRunning()) {
            return;
        }

        // A paused or muted clip retains its current frame and resumes from there.
        // A clip that stopped because it reached the end must rewind before looping.
        if (clip.framePosition() >= Math.max(0, clip.frameLength() - 1)) {
            clip.setFramePosition(0);
        }
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /// Stops active looping clips while retaining the requested loops.
    private static void stopPlaybackOnly() {
        loopingClips.values().forEach(SuperClip::stop);
    }

}
