package me.phoenixra.atumvr.core.input.device;

import lombok.Getter;
import me.phoenixra.atumvr.api.input.tracker.AtumVRTracker;
import me.phoenixra.atumvr.core.XRProvider;
import org.jetbrains.annotations.NotNull;

/**
 * Base class for body tracker devices.
 * <p>
 *     Trackers carry identifying info only,
 *     the pose is driven by the device or its provider
 * </p>
 */
@Getter
public abstract class XRTracker extends XRDevice implements AtumVRTracker {

    private final String name;

    private final String serial;

    protected XRTracker(@NotNull XRProvider vrProvider,
                        @NotNull String deviceId,
                        @NotNull String name,
                        @NotNull String serial) {
        super(vrProvider, deviceId);
        this.name = name;
        this.serial = serial;
    }

    @Override
    public void update() {
        // driven by the owning provider
    }

    @Override
    public void triggerHapticPulse(float frequency, float amplitude, long durationNanoSec) {
        // no haptic support by default
    }
}
