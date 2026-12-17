package me.phoenixra.atumvr.api.input.body.skeleton;

/**
 * Raw joints of the body skeleton delivered by body tracking
 * (for example camera-based full body estimation)
 * <p>
 *     Constants are declared in runtime joint index order -
 *     indices 0 through 69 match {@code XrBodyJointFB} of
 *     {@code XR_FB_body_tracking}, indices 70 through 83 match
 *     {@code XrFullBodyJointMETA} of {@code XR_META_body_tracking_full_body}
 * </p>
 */
public enum AtumVRBodySkeletonJoint {

    ROOT(0),
    HIPS(1),
    SPINE_LOWER(2),
    SPINE_MIDDLE(3),
    SPINE_UPPER(4),
    CHEST(5),
    NECK(6),
    HEAD(7),

    LEFT_SHOULDER(8),
    LEFT_SCAPULA(9),
    LEFT_ARM_UPPER(10),
    LEFT_ARM_LOWER(11),
    LEFT_HAND_WRIST_TWIST(12),

    RIGHT_SHOULDER(13),
    RIGHT_SCAPULA(14),
    RIGHT_ARM_UPPER(15),
    RIGHT_ARM_LOWER(16),
    RIGHT_HAND_WRIST_TWIST(17),

    LEFT_HAND_PALM(18),
    LEFT_HAND_WRIST(19),
    LEFT_HAND_THUMB_METACARPAL(20),
    LEFT_HAND_THUMB_PROXIMAL(21),
    LEFT_HAND_THUMB_DISTAL(22),
    LEFT_HAND_THUMB_TIP(23),
    LEFT_HAND_INDEX_METACARPAL(24),
    LEFT_HAND_INDEX_PROXIMAL(25),
    LEFT_HAND_INDEX_INTERMEDIATE(26),
    LEFT_HAND_INDEX_DISTAL(27),
    LEFT_HAND_INDEX_TIP(28),
    LEFT_HAND_MIDDLE_METACARPAL(29),
    LEFT_HAND_MIDDLE_PROXIMAL(30),
    LEFT_HAND_MIDDLE_INTERMEDIATE(31),
    LEFT_HAND_MIDDLE_DISTAL(32),
    LEFT_HAND_MIDDLE_TIP(33),
    LEFT_HAND_RING_METACARPAL(34),
    LEFT_HAND_RING_PROXIMAL(35),
    LEFT_HAND_RING_INTERMEDIATE(36),
    LEFT_HAND_RING_DISTAL(37),
    LEFT_HAND_RING_TIP(38),
    LEFT_HAND_LITTLE_METACARPAL(39),
    LEFT_HAND_LITTLE_PROXIMAL(40),
    LEFT_HAND_LITTLE_INTERMEDIATE(41),
    LEFT_HAND_LITTLE_DISTAL(42),
    LEFT_HAND_LITTLE_TIP(43),

    RIGHT_HAND_PALM(44),
    RIGHT_HAND_WRIST(45),
    RIGHT_HAND_THUMB_METACARPAL(46),
    RIGHT_HAND_THUMB_PROXIMAL(47),
    RIGHT_HAND_THUMB_DISTAL(48),
    RIGHT_HAND_THUMB_TIP(49),
    RIGHT_HAND_INDEX_METACARPAL(50),
    RIGHT_HAND_INDEX_PROXIMAL(51),
    RIGHT_HAND_INDEX_INTERMEDIATE(52),
    RIGHT_HAND_INDEX_DISTAL(53),
    RIGHT_HAND_INDEX_TIP(54),
    RIGHT_HAND_MIDDLE_METACARPAL(55),
    RIGHT_HAND_MIDDLE_PROXIMAL(56),
    RIGHT_HAND_MIDDLE_INTERMEDIATE(57),
    RIGHT_HAND_MIDDLE_DISTAL(58),
    RIGHT_HAND_MIDDLE_TIP(59),
    RIGHT_HAND_RING_METACARPAL(60),
    RIGHT_HAND_RING_PROXIMAL(61),
    RIGHT_HAND_RING_INTERMEDIATE(62),
    RIGHT_HAND_RING_DISTAL(63),
    RIGHT_HAND_RING_TIP(64),
    RIGHT_HAND_LITTLE_METACARPAL(65),
    RIGHT_HAND_LITTLE_PROXIMAL(66),
    RIGHT_HAND_LITTLE_INTERMEDIATE(67),
    RIGHT_HAND_LITTLE_DISTAL(68),
    RIGHT_HAND_LITTLE_TIP(69),

    LEFT_UPPER_LEG(70),
    LEFT_LOWER_LEG(71),
    LEFT_FOOT_ANKLE_TWIST(72),
    LEFT_FOOT_ANKLE(73),
    LEFT_FOOT_SUBTALAR(74),
    LEFT_FOOT_TRANSVERSE(75),
    LEFT_FOOT_BALL(76),

    RIGHT_UPPER_LEG(77),
    RIGHT_LOWER_LEG(78),
    RIGHT_FOOT_ANKLE_TWIST(79),
    RIGHT_FOOT_ANKLE(80),
    RIGHT_FOOT_SUBTALAR(81),
    RIGHT_FOOT_TRANSVERSE(82),
    RIGHT_FOOT_BALL(83);

    private static final AtumVRBodySkeletonJoint[] VALUES = values();

    public static final int COUNT = VALUES.length;

    private final int index;

    AtumVRBodySkeletonJoint(int index) {
        this.index = index;
    }

    /**
     * Get the runtime joint index
     *
     * @return the index of this joint in the body tracking joint array
     */
    public int getIndex() {
        return index;
    }

    /**
     * Get the joint at a runtime joint index
     *
     * @param index the runtime joint index
     * @return the joint at the index
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    public static AtumVRBodySkeletonJoint fromIndex(int index) {
        if (index < 0 || index >= COUNT) {
            throw new IndexOutOfBoundsException("No body skeleton joint at index " + index);
        }
        return VALUES[index];
    }
}
