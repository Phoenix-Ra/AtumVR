package me.phoenixra.atumvr.core.input.profile.tracker;

import lombok.Getter;
import me.phoenixra.atumvr.core.XRProvider;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

/**
 * Generic body tracker provider via the XR_MNDX_xdev_space extension
 * (monado xdevs, e.g. the WiVRn virtual trackers)
 */
public class MndxXDevTrackerProvider implements XRTrackerProvider {

    public static final String EXTENSION_NAME = "XR_MNDX_xdev_space";

    @Getter
    private final XRProvider vrProvider;

    @Getter
    private final boolean hardwareSupported;

    private final MndxXDevSpace xdevSpace;

    private long xdevList = 0;
    private long lastGeneration = -1;
    private boolean enumerated;
    private long trackersVersion;
    private final Map<String, MndxXDevTrackerDevice> devices = new LinkedHashMap<>();


    public MndxXDevTrackerProvider(@NotNull XRProvider vrProvider) {
        this.vrProvider = vrProvider;
        this.xdevSpace = new MndxXDevSpace(vrProvider);
        this.hardwareSupported = vrProvider.getSession().getInstance()
                .isExtensionEnabled(EXTENSION_NAME)
                && xdevSpace.isSupported()
                && xdevSpace.supportsXDevSpace();
    }


    @Override
    public boolean isSupported() {
        return hardwareSupported;
    }


    @Override
    public void onAttached() {
        if (!hardwareSupported) {
            return;
        }
        if (xdevList == 0) {
            xdevList = xdevSpace.createXDevList();
            if (xdevList == 0) {
                return;
            }
        }
        Long generation = xdevSpace.getGeneration(xdevList);
        if (generation == null) {
            return;
        }
        if (refreshXDevs()) {
            lastGeneration = generation;
            enumerated = true;
        }
    }


    @Override
    public void update() {
        if (xdevList == 0) {
            onAttached();
            return;
        }
        Long generation = xdevSpace.getGeneration(xdevList);
        if (generation == null) {
            return;
        }
        if (!enumerated || generation != lastGeneration) {
            if (refreshXDevs()) {
                lastGeneration = generation;
                enumerated = true;
            }
        }
        for (MndxXDevTrackerDevice device : devices.values()) {
            device.updateSpace();
        }
    }

    /**
     * Re-enumerate the xdevs and rebuild the tracker devices
     */
    private boolean refreshXDevs() {
        for (MndxXDevTrackerDevice device : devices.values()) {
            device.destroy();
        }
        devices.clear();

        long[] xdevIds = xdevSpace.enumerateXDevs(xdevList);
        if (xdevIds == null) {
            return false; // retry next frame
        }

        for (long xdevId : xdevIds) {
            MndxXDevSpace.XDevProperties props = xdevSpace.getProperties(xdevList, xdevId);
            if (props == null) {
                continue;
            }
            if (isNonTracker(props.name())) {
                continue;
            }
            if (!props.canCreateSpace()) {
                vrProvider.getLogger().logInfo(
                        "MNDX xdev " + props.name() + " cannot create a space, skipping"
                );
                continue;
            }
            var space = xdevSpace.createSpace(xdevList, xdevId);
            if (space == null) {
                continue;
            }

            MndxXDevTrackerDevice device = new MndxXDevTrackerDevice(
                    vrProvider,
                    deviceIdFor(props.serial(), xdevId),
                    space,
                    xdevId,
                    props.name(),
                    props.serial()
            );
            devices.put(device.getId(), device);
            vrProvider.getLogger().logInfo(
                    "MNDX xdev " + props.name() + " [" + props.serial() + "] attached"
            );
        }
        trackersVersion++;
        return true;
    }


    @Override
    public @NotNull Collection<MndxXDevTrackerDevice> getTrackers() {
        return Collections.unmodifiableCollection(devices.values());
    }

    @Override
    public long getTrackersVersion() {
        return trackersVersion;
    }


    @Override
    public void destroy() {
        for (MndxXDevTrackerDevice device : devices.values()) {
            device.destroy();
        }
        devices.clear();

        if (xdevList != 0) {
            xdevSpace.destroyXDevList(xdevList);
            xdevList = 0;
        }
        lastGeneration = -1;
        enumerated = false;
        trackersVersion++;
    }
    /**
     * Get a unique device id from the serial, falling back to the xdev id
     */
    private String deviceIdFor(@NotNull String serial, long xdevId) {
        String base = "tracker_xdev_" + (serial.isBlank() ? Long.toUnsignedString(xdevId) : serial);
        String deviceId = base;
        int suffix = 1;
        while (devices.containsKey(deviceId)) {
            deviceId = base + "_" + suffix++;
        }
        return deviceId;
    }

    /**
     * The extension enumerates all xdevs of the instance,
     * HMDs and controllers are not body trackers
     */
    private static boolean isNonTracker(@NotNull String name) {
        String haystack = name.toLowerCase(Locale.ROOT);
        return haystack.contains("hmd")
                || haystack.contains("headset")
                || haystack.contains("controller")
                || haystack.contains("touch")
                || haystack.contains("knuckles")
                || haystack.contains("wand")
                || haystack.contains("gamepad")
                || haystack.contains("keyboard")
                || haystack.contains("mouse");
    }
}
