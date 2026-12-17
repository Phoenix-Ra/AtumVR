package me.phoenixra.atumvr.api.input.body;

/**
 * Standardized body tracking points
 * <p>
 *     Head and hands are always delivered from the headset and controllers,
 *     the remaining points are mapped to physical body trackers by the client
 * </p>
 */
public enum AtumVRBodyJoint {

    // Head
    HEAD,

    // Body
    CHEST,
    WAIST,

    // Arms
    LEFT_ELBOW, RIGHT_ELBOW,
    LEFT_HAND, RIGHT_HAND,

    // Legs
    LEFT_KNEE, RIGHT_KNEE,
    LEFT_ANKLE, RIGHT_ANKLE,
    LEFT_FOOT, RIGHT_FOOT;
}
