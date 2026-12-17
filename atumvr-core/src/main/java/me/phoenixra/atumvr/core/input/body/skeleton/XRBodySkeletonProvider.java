package me.phoenixra.atumvr.core.input.body.skeleton;

import me.phoenixra.atumvr.api.input.body.skeleton.AtumVRBodySkeletonView;

/**
 * Provider of an estimated body skeleton
 * (for example camera-based full body tracking)
 */
public interface XRBodySkeletonProvider extends AtumVRBodySkeletonView {


    boolean isSupported();


    default void onAttached() {
    }

    default void update() {
    }

    default void destroy() {
    }
}
