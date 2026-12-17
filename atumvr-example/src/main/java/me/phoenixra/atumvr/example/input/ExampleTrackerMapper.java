package me.phoenixra.atumvr.example.input;

import me.phoenixra.atumvr.api.input.body.AtumVRBodyJoint;
import me.phoenixra.atumvr.api.input.tracker.AtumVRTracker;
import me.phoenixra.atumvr.api.input.tracker.AtumVRViveTracker;
import org.jetbrains.annotations.NotNull;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Example of client side tracker to joint mapping.
 * <p>
 *     Vive trackers are mapped by their role,
 *     generic trackers by name/serial keywords
 * </p>
 */
public final class ExampleTrackerMapper {

    private ExampleTrackerMapper() {
    }

    /**
     * Map a tracker to the body joint it represents, or null if unknown
     *
     * @param tracker the tracker
     * @return the mapped body joint, or null
     */
    public static @Nullable AtumVRBodyJoint jointFor(@NotNull AtumVRTracker tracker) {
        if (tracker instanceof AtumVRViveTracker viveTracker) {
            return viveTracker.getRole().getBodyJoint();
        }
        return matchByName(tracker.getName(), tracker.getSerial());
    }

    private static @Nullable AtumVRBodyJoint matchByName(@NotNull String name,
                                                         @NotNull String serial) {
        String haystack = (name + " " + serial).toLowerCase(Locale.ROOT);
        boolean left = haystack.contains("left");
        boolean right = haystack.contains("right");

        if (haystack.contains("waist") || haystack.contains("hips")
                || haystack.contains("lowback")) {
            return AtumVRBodyJoint.WAIST;
        }
        if (haystack.contains("chest") || haystack.contains("torso")) {
            return AtumVRBodyJoint.CHEST;
        }
        if (left == right) {
            return null;
        }
        if (haystack.contains("foot") || haystack.contains("shoe")) {
            return left ? AtumVRBodyJoint.LEFT_FOOT : AtumVRBodyJoint.RIGHT_FOOT;
        }
        if (haystack.contains("ankle")) {
            return left ? AtumVRBodyJoint.LEFT_ANKLE : AtumVRBodyJoint.RIGHT_ANKLE;
        }
        if (haystack.contains("knee")) {
            return left ? AtumVRBodyJoint.LEFT_KNEE : AtumVRBodyJoint.RIGHT_KNEE;
        }
        if (haystack.contains("elbow")) {
            return left ? AtumVRBodyJoint.LEFT_ELBOW : AtumVRBodyJoint.RIGHT_ELBOW;
        }
        return null;
    }
}
