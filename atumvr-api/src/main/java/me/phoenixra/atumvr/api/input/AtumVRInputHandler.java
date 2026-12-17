package me.phoenixra.atumvr.api.input;

import me.phoenixra.atumvr.api.AtumVRProvider;
import me.phoenixra.atumvr.api.input.action.AtumVRActionSet;
import me.phoenixra.atumvr.api.input.body.AtumVRBodyView;
import me.phoenixra.atumvr.api.input.body.skeleton.AtumVRBodySkeletonView;
import me.phoenixra.atumvr.api.input.body.hand.AtumVRHandsView;
import me.phoenixra.atumvr.api.input.haptics.AtumVRBodyHaptics;
import me.phoenixra.atumvr.api.input.treadmill.AtumVRTreadmillView;
import me.phoenixra.atumvr.api.input.device.AtumVRDevice;
import me.phoenixra.atumvr.api.input.tracker.AtumVRTracker;
import me.phoenixra.atumvr.api.input.profile.VRInteractionProfileType;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Base class for VR input
 */
public interface AtumVRInputHandler {

    /**
     * Initialize VR input
     */
    void init();

    /**
     * Update input data from VR session
     */
    void update();

    /**
     * Destroy VR input and release all resources attached
     */
    void destroy();


    /**
     * Returns all registered action sets.
     *
     * @return collection of action sets
     */
    Collection<? extends AtumVRActionSet> getActionSets();

    /**
     * Registers a VR device.
     *
     * @param device the device to register
     */
    void registerDevice(AtumVRDevice device);

    /**
     * Gets a device by its ID.
     *
     * @param id the device ID
     * @return the device, or null if not found
     */
    AtumVRDevice getDevice(String id);

    /**
     * Gets a device by ID with type casting.
     *
     * @param id    the device ID
     * @param clazz the expected device class
     * @param <T>   the device type
     * @return the device cast to the specified type
     */
    default <T extends AtumVRDevice> T getDevice(String id, Class<T> clazz){
        return (T) getDevice(id);
    }

    /**
     * Returns all registered VR devices.
     *
     * @return collection of devices
     */
    Collection<? extends AtumVRDevice> getDevices();

    /**
     * Toggle body tracking at runtime (body tracker providers).
     * <p>
     *     Head and hand joints stay exposed while disabled.
     *     Disabling releases the providers' resources and skips their per-frame
     *     updates, so the feature costs nothing until enabled again
     * </p>
     *
     * @param enabled the new state
     */
    void setBodyTrackingEnabled(boolean enabled);

    boolean isBodyTrackingEnabled();

    /**
     * Toggle body skeleton tracking at runtime (the estimated body skeleton source).
     * <p>
     *     Disabling releases the provider's resources and skips its per-frame
     *     updates, so the feature costs nothing until enabled again
     * </p>
     *
     * @param enabled the new state
     */
    void setBodySkeletonEnabled(boolean enabled);

    boolean isBodySkeletonEnabled();

    /**
     * Toggle hand tracking at runtime.
     * <p>
     *     Disabling releases the providers' resources and skips their per-frame
     *     updates, so the feature costs nothing until enabled again
     * </p>
     * @param enabled the new state
     */
    void setHandTrackingEnabled(boolean enabled);

    boolean isHandTrackingEnabled();

    /**
     * Toggle treadmill input at runtime.
     * <p>
     *     Disabling releases the providers' resources and skips their per-frame
     *     updates, so the feature costs nothing until enabled again
     * </p>
     *
     * @param enabled the new state
     */
    void setTreadmillEnabled(boolean enabled);

    boolean isTreadmillEnabled();

    /**
     * Toggle body haptics at runtime.
     * <p>
     *     Disabling releases the providers' resources and skips their per-frame
     *     updates, so the feature costs nothing until enabled again
     * </p>
     *
     * @param enabled the new state
     */
    void setBodyHapticsEnabled(boolean enabled);

    boolean isBodyHapticsEnabled();

    /**
     * Get VR Body view
     *
     * @return the VR Body view
     */
    @NotNull AtumVRBodyView getVRBody();

    /**
     * Get VR Body Skeleton view (estimated full body skeleton)
     *
     * @return the VR Body Skeleton view
     */
    @NotNull AtumVRBodySkeletonView getVRBodySkeleton();

    /**
     * If body trackers are currently active
     * (for example a physical tracker set on the user's body)
     */
    boolean hasBodyTrackers();

    /**
     * Get all body trackers of the active providers
     * <p>
     *     Empty while body tracking is disabled
     * </p>
     */
    @NotNull Collection<? extends AtumVRTracker> getTrackers();
    /**
     * If the body skeleton is currently delivering joint data
     * (for example camera-based full body tracking)
     */
    boolean hasBodySkeleton();

    /**
     * If the active runtime supports a body tracker source
     * (headset and controllers aside)
     */
    boolean isBodyTrackersSupported();

    /**
     * If the active runtime supports body skeleton estimation
     */
    boolean isBodySkeletonSupported();

    /**
     * Get VR Hands view (hand tracking)
     *
     * @return the VR Hands view
     */
    @NotNull AtumVRHandsView getVRHands();

    /**
     * Get VR Treadmill view (locomotion hardware)
     *
     * @return the VR Treadmill view
     */
    @NotNull AtumVRTreadmillView getVRTreadmill();

    /**
     * Get VR Body haptics (vests, suits and their accessories)
     *
     * @return the VR Body haptics bridge
     */
    @NotNull AtumVRBodyHaptics getVRBodyHaptics();


    /**
     * Get supported interaction profile types by the user's hardware
     */
    @NotNull List<VRInteractionProfileType> getSupportedProfileTypes();

    /**
     * Get supported interaction profile types by the user's hardware of specified kind
     */
    default @NotNull List<VRInteractionProfileType> getSupportedProfileTypes(@NotNull VRInteractionProfileType.Kind kind){
        return getSupportedProfileTypes()
                .stream()
                .filter(profile -> profile.getKind() == kind)
                .toList();
    }

    /**
     * Get VR provider associated with this instance
     *
     * @return VRProvider
     */
    @NotNull
    AtumVRProvider getVrProvider();


}
