package me.phoenixra.atumvr.core.input.body.skeleton;

import lombok.Getter;
import me.phoenixra.atumvr.api.input.body.skeleton.AtumVRBodySkeletonJoint;
import me.phoenixra.atumvr.api.misc.pose.AtumVRPose;
import me.phoenixra.atumvr.api.misc.pose.AtumVRPoseMutable;
import me.phoenixra.atumvr.core.XRProvider;
import me.phoenixra.atumvr.core.utils.XRUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.openxr.FBBodyTracking;
import org.lwjgl.openxr.XR10;
import org.lwjgl.openxr.XrBodyJointLocationFB;
import org.lwjgl.openxr.XrBodyJointLocationsFB;
import org.lwjgl.openxr.XrBodyJointsLocateInfoFB;
import org.lwjgl.openxr.XrBodySkeletonFB;
import org.lwjgl.openxr.XrBodySkeletonJointFB;
import org.lwjgl.openxr.XrBodyTrackerCreateInfoFB;
import org.lwjgl.openxr.XrBodyTrackerFB;
import org.lwjgl.openxr.XrPosef;
import org.lwjgl.openxr.XrSystemBodyTrackingPropertiesFB;
import org.lwjgl.openxr.XrSystemProperties;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Body skeleton provider via FB body tracking extensions
 * (the body is estimated by a camera, e.g. IOBT)
 */
public class FBBodyTrackingProvider implements XRBodySkeletonProvider {

    public static final String EXTENSION_NAME = FBBodyTracking.XR_FB_BODY_TRACKING_EXTENSION_NAME;
    public static final String EXTENSION_FULL_BODY_META = "XR_META_body_tracking_full_body";
    public static final String EXTENSION_FIDELITY_META = "XR_META_body_tracking_fidelity";

    // XR_META_body_tracking_full_body values, absent from LWJGL 3.3.6 bindings
    private static final int XR_BODY_JOINT_SET_FULL_BODY_META = 1000274000;
    private static final int FULL_BODY_JOINT_COUNT_META = AtumVRBodySkeletonJoint.COUNT;

    // XR_META_body_tracking_fidelity values, absent from LWJGL 3.3.6 bindings
    private static final int XR_BODY_TRACKING_FIDELITY_HIGH_META = 2;

    private static final long POSE_VALID_FLAGS =
            XR10.XR_SPACE_LOCATION_ORIENTATION_VALID_BIT
                    | XR10.XR_SPACE_LOCATION_POSITION_VALID_BIT;

    @Getter
    private final XRProvider vrProvider;

    @Getter
    private final boolean hardwareSupported;

    /**
     * If the tracker delivers leg joints
     */
    @Getter
    private boolean fullBody;

    private final AtumVRPoseMutable[] poses =
            new AtumVRPoseMutable[AtumVRBodySkeletonJoint.COUNT];
    private final EnumSet<AtumVRBodySkeletonJoint> tracked =
            EnumSet.noneOf(AtumVRBodySkeletonJoint.class);
    private final Set<AtumVRBodySkeletonJoint> trackedView =
            Collections.unmodifiableSet(tracked);

    private final AtumVRPoseMutable[] tposes =
            new AtumVRPoseMutable[AtumVRBodySkeletonJoint.COUNT];
    private final EnumSet<AtumVRBodySkeletonJoint> tposeTracked =
            EnumSet.noneOf(AtumVRBodySkeletonJoint.class);

    private int tposeVersion;
    private int lastSkeletonChangedCount = -1;

    private boolean active;

    private XrBodyTrackerFB tracker;
    private int jointCount;
    private XrBodyJointsLocateInfoFB locateInfo;
    private XrBodyJointLocationsFB locations;
    private XrBodyJointLocationFB.Buffer jointLocations;

    private final Matrix4f cachedMatrix = new Matrix4f();
    private final Quaternionf cachedOrientation = new Quaternionf();
    private final Vector3f cachedPosition = new Vector3f();


    public FBBodyTrackingProvider(@NotNull XRProvider vrProvider) {
        this.vrProvider = vrProvider;
        var instance = vrProvider.getSession().getInstance();
        this.hardwareSupported = instance.isExtensionEnabled(EXTENSION_NAME)
                && querySystemSupport();
        this.fullBody = hardwareSupported
                && instance.isExtensionEnabled(EXTENSION_FULL_BODY_META);

        for (int i = 0; i < poses.length; i++) {
            poses[i] = new AtumVRPoseMutable();
            tposes[i] = new AtumVRPoseMutable();
        }
    }

    private boolean querySystemSupport() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var bodyProps = XrSystemBodyTrackingPropertiesFB.calloc(stack)
                    .type$Default();
            var sysProps = XrSystemProperties.calloc(stack)
                    .type(XR10.XR_TYPE_SYSTEM_PROPERTIES)
                    .next(bodyProps.address());
            int result = XR10.xrGetSystemProperties(
                    vrProvider.getSession().getInstance().getHandle(),
                    vrProvider.getSession().getSystem().getSystemId(),
                    sysProps
            );
            return result >= 0 && bodyProps.supportsBodyTracking();
        }
    }


    @Override
    public boolean isSupported() {
        return hardwareSupported;
    }

    @Override
    public void onAttached() {
        releaseNative();
        resetTpose();

        jointCount = fullBody
                ? FULL_BODY_JOINT_COUNT_META
                : FBBodyTracking.XR_BODY_JOINT_COUNT_FB;
        int jointSet = fullBody
                ? XR_BODY_JOINT_SET_FULL_BODY_META
                : FBBodyTracking.XR_BODY_JOINT_SET_DEFAULT_FB;

        if (!createTracker(jointSet) && fullBody) {
            fullBody = false;
            jointCount = FBBodyTracking.XR_BODY_JOINT_COUNT_FB;
            createTracker(FBBodyTracking.XR_BODY_JOINT_SET_DEFAULT_FB);
        }
        if (tracker == null) {
            return;
        }

        jointLocations = XrBodyJointLocationFB.calloc(jointCount);
        locations = XrBodyJointLocationsFB.calloc()
                .type$Default();
        MemoryUtil.memPutInt(locations.address() + XrBodyJointLocationsFB.JOINTCOUNT, jointLocations.remaining());
        MemoryUtil.memPutAddress(locations.address() + XrBodyJointLocationsFB.JOINTLOCATIONS, jointLocations.address());
        locateInfo = XrBodyJointsLocateInfoFB.calloc()
                .type$Default()
                .baseSpace(vrProvider.getSession().getXrAppSpace());

        requestHighFidelity();

        vrProvider.getLogger().logInfo(
                "FB body tracking attached, full body: " + fullBody
        );
    }

    private boolean createTracker(int jointSet) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var createInfo = XrBodyTrackerCreateInfoFB.calloc(stack)
                    .type$Default()
                    .bodyJointSet(jointSet);
            var pointer = stack.callocPointer(1);
            int result = FBBodyTracking.xrCreateBodyTrackerFB(
                    vrProvider.getSession().getHandle(),
                    createInfo,
                    pointer
            );
            if (result < 0) {
                vrProvider.getLogger().logError(
                        "xrCreateBodyTrackerFB failed for joint set " + jointSet
                                + ": " + vrProvider.getXRActionResult(result)
                );
                return false;
            }
            tracker = new XrBodyTrackerFB(pointer.get(0), vrProvider.getSession().getHandle());
            return true;
        }
    }

    /**
     * Ask the runtime for IOBT instead of the three-point estimate.
     * No LWJGL 3.3.6 binding for this call, invoked through the function pointer
     */
    private void requestHighFidelity() {
        if (!vrProvider.getSession().getInstance().isExtensionEnabled(EXTENSION_FIDELITY_META)) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var fnPointer = stack.callocPointer(1);
            int result = XR10.xrGetInstanceProcAddr(
                    vrProvider.getSession().getInstance().getHandle(),
                    stack.UTF8("xrRequestBodyTrackingFidelityMETA"),
                    fnPointer
            );
            if (result < 0 || fnPointer.get(0) == 0L) {
                return;
            }
            result = JNI.callPI(
                    tracker.address(),
                    XR_BODY_TRACKING_FIDELITY_HIGH_META,
                    fnPointer.get(0)
            );
            vrProvider.checkXRError(false, result, "xrRequestBodyTrackingFidelityMETA");
        }
    }

    /**
     * Retrieves the body skeleton in T-pose.
     * The joint poses are in the skeleton's model space
     * (the root at the origin, on the floor),
     * they provide the body size and proportions
     */
    private void fetchTpose() {
        if (tracker == null) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var skeletonJoints = XrBodySkeletonJointFB.calloc(jointCount, stack);
            var skeleton = XrBodySkeletonFB.calloc(stack)
                    .type$Default()
                    .joints(skeletonJoints);
            MemoryUtil.memPutInt(skeleton.address() + XrBodySkeletonFB.JOINTCOUNT, jointCount);
            int result = FBBodyTracking.xrGetBodySkeletonFB(tracker, skeleton);
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrGetBodySkeletonFB");
                return;
            }
            int count = skeleton.jointCount();
            if (count <= 0 || count > jointCount) {
                vrProvider.checkXRError(false, XR10.XR_ERROR_VALIDATION_FAILURE,
                        "xrGetBodySkeletonFB returned " + count + " joints");
                return;
            }
            tposeTracked.clear();
            for (int i = 0; i < count; i++) {
                XrBodySkeletonJointFB entry = skeletonJoints.get(i);
                int index = entry.joint();
                if (index < 0 || index >= jointCount) {
                    continue;
                }
                XrPosef pose = entry.pose();
                tposes[index].update(
                        XRUtils.normalizeXrPose(pose, cachedMatrix),
                        XRUtils.normalizeXrQuaternion(pose.orientation(), cachedOrientation),
                        XRUtils.normalizeXrVector(pose.position$(), cachedPosition)
                );
                tposeTracked.add(AtumVRBodySkeletonJoint.fromIndex(index));
            }
            tposeVersion++;
        }
    }

    private void resetTpose() {
        tposeTracked.clear();
        tposeVersion = 0;
        lastSkeletonChangedCount = -1;
    }


    @Override
    public void update() {
        if (tracker == null) {
            return;
        }
        tracked.clear();
        active = false;

        locateInfo.time(vrProvider.getXrDisplayTime());
        int result = FBBodyTracking.xrLocateBodyJointsFB(tracker, locateInfo, locations);
        if (result < 0) {
            vrProvider.checkXRError(false, result, "xrLocateBodyJointsFB");
            return;
        }
        if (!locations.isActive()) {
            return;
        }
        active = true;
        if (locations.skeletonChangedCount() != lastSkeletonChangedCount) {
            lastSkeletonChangedCount = locations.skeletonChangedCount();
            fetchTpose();
        }

        for (int i = 0; i < jointCount; i++) {
            AtumVRBodySkeletonJoint joint = AtumVRBodySkeletonJoint.fromIndex(i);
            XrBodyJointLocationFB location = jointLocations.get(i);
            if ((location.locationFlags() & POSE_VALID_FLAGS) != POSE_VALID_FLAGS) {
                continue;
            }
            XrPosef xrPose = location.pose();
            poses[joint.ordinal()].update(
                    XRUtils.normalizeXrPose(xrPose, cachedMatrix),
                    XRUtils.normalizeXrQuaternion(xrPose.orientation(), cachedOrientation),
                    XRUtils.normalizeXrVector(xrPose.position$(), cachedPosition)
            );
            tracked.add(joint);
        }
    }


    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public @Nullable AtumVRPose getJointPose(@NotNull AtumVRBodySkeletonJoint joint) {
        return tracked.contains(joint) ? poses[joint.ordinal()] : null;
    }

    @Override
    public @Nullable AtumVRPose getTposeJointPose(@NotNull AtumVRBodySkeletonJoint joint) {
        return tposeTracked.contains(joint) ? tposes[joint.ordinal()] : null;
    }

    @Override
    public int getTposeVersion() {
        return tposeVersion;
    }

    @Override
    public void collectJoints(@NotNull BiConsumer<AtumVRBodySkeletonJoint, AtumVRPose> sink) {
        for (AtumVRBodySkeletonJoint joint : tracked) {
            sink.accept(joint, poses[joint.ordinal()]);
        }
    }

    @Override
    public @NotNull Set<AtumVRBodySkeletonJoint> getTrackedJoints() {
        return trackedView;
    }


    @Override
    public void destroy() {
        releaseNative();
        tracked.clear();
        resetTpose();
        active = false;
    }

    private void releaseNative() {
        if (tracker != null) {
            vrProvider.checkXRError(
                    false,
                    FBBodyTracking.xrDestroyBodyTrackerFB(tracker),
                    "xrDestroyBodyTrackerFB"
            );
            tracker = null;
        }
        if (locateInfo != null) {
            locateInfo.free();
            locateInfo = null;
        }
        if (locations != null) {
            locations.free();
            locations = null;
        }
        if (jointLocations != null) {
            jointLocations.free();
            jointLocations = null;
        }
    }
}
