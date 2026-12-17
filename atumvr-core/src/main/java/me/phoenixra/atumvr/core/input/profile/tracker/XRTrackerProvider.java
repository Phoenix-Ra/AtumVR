package me.phoenixra.atumvr.core.input.profile.tracker;

import me.phoenixra.atumvr.core.input.action.XRActionSet;
import me.phoenixra.atumvr.core.input.device.XRTracker;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public interface XRTrackerProvider {

    boolean isSupported();

    default @NotNull Collection<? extends XRActionSet> getActionSets() {
        return List.of();
    }

    default void onAttached() {
    }

    default void update() {
    }

    /**
     * Get all the trackers of the provider
     */
    @NotNull Collection<? extends XRTracker> getTrackers();

    /**
     * Version of the tracker list,
     * incremented when trackers are added or removed
     */
    default long getTrackersVersion() {
        return 0;
    }

    /**
     * If the provider currently has any active trackers
     */
    default boolean hasActiveTrackers() {
        for (XRTracker tracker : getTrackers()) {
            if (tracker.isActive()) {
                return true;
            }
        }
        return false;
    }

    default void destroy() {
    }
}
