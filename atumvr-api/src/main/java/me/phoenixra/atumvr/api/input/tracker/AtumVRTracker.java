package me.phoenixra.atumvr.api.input.tracker;

import me.phoenixra.atumvr.api.input.device.AtumVRDevice;
import org.jetbrains.annotations.NotNull;

/**
 * A body tracker without a pre-assigned role.
 * <p>
 *     Trackers are exposed with identifying info only
 *     (name, serial and type specific accessors),
 *     clients map them to body joints themselves
 * </p>
 */
public interface AtumVRTracker extends AtumVRDevice {

    /**
     * Get the user visible name of the tracker
     */
    @NotNull
    String getName();

    /**
     * Get the hardware serial of the tracker, or empty if unknown
     */
    @NotNull
    String getSerial();

    /**
     * Trigger a haptic pulse on the tracker,
     *  with frequency 160 and amplitude 1.
     * <p>
     *     Only has an effect if the tracker
     *     supports haptic pulse
     * </p>
     *
     * @param durationMilliseconds the pulse duration in milliseconds
     */
    default void triggerHapticPulse(float durationMilliseconds){
        triggerHapticPulse(
                160f,
                1f,
                (long) (durationMilliseconds * 1_000_000)
        );
    }

    /**
     * Trigger a haptic pulse on the tracker.
     * <p>
     *     Only has an effect if the tracker
     *     supports haptic pulse
     * </p>
     * @param frequency the pulse frequency
     * @param amplitude the pulse amplitude
     * @param durationMilliseconds the pulse duration in milliseconds
     */
    default void triggerHapticPulse(float frequency, float amplitude,
                                    float durationMilliseconds){
        triggerHapticPulse(
                frequency,
                amplitude,
                (long) (durationMilliseconds * 1_000_000)
        );
    }

    /**
     * Trigger a haptic pulse on the tracker.
     * <p>
     *     Only has an effect if the tracker
     *     supports haptic pulse
     * </p>
     * @param frequency the pulse frequency
     * @param amplitude the pulse amplitude
     * @param durationNanoSec the pulse duration in nanoseconds
     */
    void triggerHapticPulse(float frequency, float amplitude,
                            long durationNanoSec);
}
