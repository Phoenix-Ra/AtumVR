package me.phoenixra.atumvr.core.input.profile.tracker;

import lombok.Getter;
import me.phoenixra.atumvr.core.XRProvider;
import me.phoenixra.atumvr.core.input.device.XRTracker;
import me.phoenixra.atumvr.core.utils.XRUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.openxr.XR10;
import org.lwjgl.openxr.XrPosef;
import org.lwjgl.openxr.XrSpace;
import org.lwjgl.openxr.XrSpaceLocation;
import org.lwjgl.system.MemoryStack;

/**
 * A generic body tracker delivered through an xdev space
 * (monado xdev, e.g. a WiVRn virtual tracker)
 * <p>
 *     The pose is delivered through the xdev space,
 *     rather than a pose action
 * </p>
 */
public class MndxXDevTrackerDevice extends XRTracker {

    private final long xdevId;

    @Getter
    @Nullable
    private XrSpace space;

    private final Matrix4f cachedMatrix = new Matrix4f();
    private final Quaternionf cachedOrientation = new Quaternionf();
    private final Vector3f cachedPosition = new Vector3f();


    public MndxXDevTrackerDevice(@NotNull XRProvider vrProvider,
                                 @NotNull String deviceId,
                                 @NotNull XrSpace space,
                                 long xdevId,
                                 @NotNull String name,
                                 @NotNull String serial) {
        super(vrProvider, deviceId, name, serial);
        this.xdevId = xdevId;
        this.space = space;
    }

    /**
     * Locate the xdev space, package-private since the provider drives updates,
     * to avoid double-locating the space per frame
     */
    void updateSpace() {
        if (space == null) {
            active = false;
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            XrSpaceLocation location = XrSpaceLocation.calloc(stack).type(XR10.XR_TYPE_SPACE_LOCATION);
            int result = XR10.xrLocateSpace(
                    space,
                    vrProvider.getSession().getXrAppSpace(),
                    vrProvider.getXrDisplayTime(),
                    location
            );
            vrProvider.checkXRError(
                    false,
                    result,
                    "xrLocateSpace",
                    "xdev " + xdevId
            );
            if (result < 0) {
                active = false;
                return;
            }
            if ((location.locationFlags()
                    & (XR10.XR_SPACE_LOCATION_POSITION_VALID_BIT | XR10.XR_SPACE_LOCATION_ORIENTATION_VALID_BIT))
                    != (XR10.XR_SPACE_LOCATION_POSITION_VALID_BIT | XR10.XR_SPACE_LOCATION_ORIENTATION_VALID_BIT)) {
                active = false;
                return;
            }
            active = true;

            XrPosef pose = location.pose();
            this.pose.update(
                    XRUtils.normalizeXrPose(pose, cachedMatrix),
                    XRUtils.normalizeXrQuaternion(pose.orientation(), cachedOrientation),
                    XRUtils.normalizeXrVector(pose.position$(), cachedPosition)
            );
        }
    }

    /**
     * Destroy the xdev space of this device
     */
    void destroy() {
        if (space == null) {
            return;
        }
        vrProvider.checkXRError(
                false,
                XR10.xrDestroySpace(space),
                "xrDestroySpace",
                "xdev " + xdevId
        );
        active = false;
        space = null;
    }
}
