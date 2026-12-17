package me.phoenixra.atumvr.api.input.body.skeleton;

import me.phoenixra.atumvr.api.misc.pose.AtumVRPose;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Represents a view of the body skeleton estimated by the runtime
 * (for example camera-based full body tracking)
 */
public interface AtumVRBodySkeletonView {

    AtumVRBodySkeletonView EMPTY = new AtumVRBodySkeletonView() {
        @Override
        public boolean isActive() {
            return false;
        }

        @Override
        public @Nullable AtumVRPose getJointPose(@NotNull AtumVRBodySkeletonJoint joint) {
            return null;
        }

        @Override
        public void collectJoints(@NotNull BiConsumer<AtumVRBodySkeletonJoint, AtumVRPose> sink) {
        }

        @Override
        public @NotNull Set<AtumVRBodySkeletonJoint> getTrackedJoints() {
            return Collections.emptySet();
        }
    };


    /**
     * If the skeleton is currently delivering joint data as a whole
     */
    boolean isActive();

    /**
     * If lower body joints are delivered
     * in addition to the upper body
     */
    default boolean isFullBody() {
        return false;
    }

    @Nullable AtumVRPose getJointPose(@NotNull AtumVRBodySkeletonJoint joint);

    /**
     * The T-pose (default reference pose) of the skeleton, if delivered by the runtime.
     * The joint pose is chained to the root, so it is expressed in the skeleton's
     * canonical frame - joint positions and orientations in room space are not
     * guaranteed, the skeleton exists to provide body size and proportions
     * (for example for retargeting).
     *
     * @return the T-pose pose of the joint, or null when the skeleton
     * or the joint is not available
     */
    default @Nullable AtumVRPose getTposeJointPose(@NotNull AtumVRBodySkeletonJoint joint) {
        return null;
    }

    /**
     * Version counter for the T-pose skeleton,
     * incremented every time the T-pose is (re)delivered
     *
     * @return the current T-pose version, 0 when the skeleton was never delivered
     */
    default int getTposeVersion() {
        return 0;
    }

    default boolean isJointTracked(@NotNull AtumVRBodySkeletonJoint joint) {
        return getJointPose(joint) != null;
    }

    default void collectJoints(@NotNull BiConsumer<AtumVRBodySkeletonJoint, AtumVRPose> sink) {
        for (int i = 0; i < AtumVRBodySkeletonJoint.COUNT; i++) {
            AtumVRBodySkeletonJoint joint = AtumVRBodySkeletonJoint.fromIndex(i);
            AtumVRPose pose = getJointPose(joint);
            if (pose != null) {
                sink.accept(joint, pose);
            }
        }
    }

    default @NotNull Set<AtumVRBodySkeletonJoint> getTrackedJoints() {
        EnumSet<AtumVRBodySkeletonJoint> out = EnumSet.noneOf(AtumVRBodySkeletonJoint.class);
        collectJoints((joint, pose) -> out.add(joint));
        return out;
    }
}
