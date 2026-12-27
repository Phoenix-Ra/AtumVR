package me.phoenixra.atumvr.core.input.device;

import lombok.Getter;
import me.phoenixra.atumvr.api.input.profile.tracker.ViveTrackerRole;
import me.phoenixra.atumvr.api.input.tracker.AtumVRViveTracker;
import me.phoenixra.atumvr.core.XRProvider;
import me.phoenixra.atumvr.core.input.action.types.HapticPulseAction;
import me.phoenixra.atumvr.core.input.action.types.multi.PoseMultiAction;
import me.phoenixra.atumvr.core.input.profile.tracker.ViveTrackerProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


@Getter
public class XRDeviceViveTracker extends XRTracker implements AtumVRViveTracker {

    private final ViveTrackerRole role;

    private final ViveTrackerProvider provider;

    @Nullable
    private final PoseMultiAction.SubActionPose poseSubAction;

    @Nullable
    private final HapticPulseAction hapticPulseAction;

    public XRDeviceViveTracker(@NotNull XRProvider vrProvider,
                               @NotNull ViveTrackerRole role,
                               @NotNull ViveTrackerProvider provider,
                               @NotNull PoseMultiAction.SubActionPose poseSubAction,
                               @Nullable HapticPulseAction hapticPulseAction) {
        super(vrProvider, role.getDeviceId(), role.getKey(), "");
        this.role = role;
        this.provider = provider;
        this.poseSubAction = poseSubAction;
        this.hapticPulseAction = hapticPulseAction;
    }

    public XRDeviceViveTracker(@NotNull XRProvider vrProvider,
                               @NotNull ViveTrackerRole role,
                               @NotNull ViveTrackerProvider provider) {
        super(vrProvider, role.getDeviceId(), role.getKey(), "");
        this.role = role;
        this.provider = provider;
        this.poseSubAction = null;
        this.hapticPulseAction = null;
    }

    @Override
    public void update() {
        if (provider.isEmulated()) {
            provider.getEmulator().computePose(role.getBodyJoint(), pose);
            active = true;
            return;
        }
        if (poseSubAction == null) {
            active = false;
            return;
        }
        pose.update(poseSubAction.getPose());
        active = poseSubAction.isActive();
    }

    @Override
    public void triggerHapticPulse(float frequency, float amplitude, long durationNanoSec) {
        if (hapticPulseAction == null || poseSubAction == null) {
            return;
        }
        hapticPulseAction.triggerHapticPulse(
                poseSubAction.getPathName(),
                frequency,
                amplitude,
                durationNanoSec
        );
    }
}
