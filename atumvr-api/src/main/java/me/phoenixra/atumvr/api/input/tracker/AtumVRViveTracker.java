package me.phoenixra.atumvr.api.input.tracker;

import me.phoenixra.atumvr.api.input.profile.tracker.ViveTrackerRole;
import org.jetbrains.annotations.NotNull;

/**
 * A Vive tracker, identified by its role
 */
public interface AtumVRViveTracker extends AtumVRTracker {

    /**
     * Get the assigned role of the tracker
     */
    @NotNull
    ViveTrackerRole getRole();
}
