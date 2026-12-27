package me.phoenixra.atumvr.core.input.profile.tracker;

import me.phoenixra.atumvr.core.XRProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.openxr.XR10;
import org.lwjgl.openxr.XrInstance;
import org.lwjgl.openxr.XrSpace;
import org.lwjgl.openxr.XrSystemProperties;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * Marshalling for the XR_MNDX_xdev_space extension (monado)
 * <p>
 *     Absent from the LWJGL 3.3.6 bindings, so the functions
 *     are resolved through xrGetInstanceProcAddr and
 *     invoked through JNI call helpers
 * </p>
 */
final class MndxXDevSpace {

    // structure types, absent from the LWJGL 3.3.6 bindings
    private static final int XR_TYPE_SYSTEM_XDEV_SPACE_PROPERTIES_MNDX = 1000444001;
    private static final int XR_TYPE_CREATE_XDEV_LIST_INFO_MNDX = 1000444002;
    private static final int XR_TYPE_GET_XDEV_INFO_MNDX = 1000444003;
    private static final int XR_TYPE_XDEV_PROPERTIES_MNDX = 1000444004;
    private static final int XR_TYPE_CREATE_XDEV_SPACE_INFO_MNDX = 1000444005;

    // XrXDevPropertiesMNDX field offsets
    private static final int PROPS_NAME_OFFSET = 16;
    private static final int PROPS_SERIAL_OFFSET = 272;
    private static final int PROPS_CAN_CREATE_SPACE_OFFSET = 528;
    private static final int STRING_SIZE = 256;

    private final XRProvider vrProvider;

    private long fnCreateXDevList;
    private long fnGetGeneration;
    private long fnEnumerateXDevs;
    private long fnGetProperties;
    private long fnDestroyXDevList;
    private long fnCreateXDevSpace;

    MndxXDevSpace(@NotNull XRProvider vrProvider) {
        this.vrProvider = vrProvider;
        if (!vrProvider.getSession().getInstance().isExtensionEnabled(MndxXDevTrackerProvider.EXTENSION_NAME)) {
            return;
        }
        var instance = vrProvider.getSession().getInstance().getHandle();
        this.fnCreateXDevList = resolveProcAddr(instance, "xrCreateXDevListMNDX");
        this.fnGetGeneration = resolveProcAddr(instance, "xrGetXDevListGenerationNumberMNDX");
        this.fnEnumerateXDevs = resolveProcAddr(instance, "xrEnumerateXDevsMNDX");
        this.fnGetProperties = resolveProcAddr(instance, "xrGetXDevPropertiesMNDX");
        this.fnDestroyXDevList = resolveProcAddr(instance, "xrDestroyXDevListMNDX");
        this.fnCreateXDevSpace = resolveProcAddr(instance, "xrCreateXDevSpaceMNDX");
    }


    /**
     * If all extension functions were resolved
     */
    boolean isSupported() {
        return fnCreateXDevList != 0
                && fnGetGeneration != 0
                && fnEnumerateXDevs != 0
                && fnGetProperties != 0
                && fnDestroyXDevList != 0
                && fnCreateXDevSpace != 0;
    }

    /**
     * Query XrSystemXDevSpacePropertiesMNDX, chained onto XrSystemProperties
     */
    boolean supportsXDevSpace() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long xdevProps = stack.ncalloc(8, 1, 24);
            MemoryUtil.memPutInt(xdevProps, XR_TYPE_SYSTEM_XDEV_SPACE_PROPERTIES_MNDX);

            var sysProps = XrSystemProperties.calloc(stack)
                    .type(XR10.XR_TYPE_SYSTEM_PROPERTIES)
                    .next(xdevProps);
            int result = XR10.xrGetSystemProperties(
                    vrProvider.getSession().getInstance().getHandle(),
                    vrProvider.getSession().getSystem().getSystemId(),
                    sysProps
            );
            return result >= 0 && MemoryUtil.memGetInt(xdevProps + 16) != 0;
        }
    }

    /**
     * @return the xdev list, or 0 on failure
     */
    long createXDevList() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long info = stack.ncalloc(8, 1, 16);
            MemoryUtil.memPutInt(info, XR_TYPE_CREATE_XDEV_LIST_INFO_MNDX);

            long outList = stack.ncalloc(8, 1, 8);
            int result = JNI.callPPPI(
                    vrProvider.getSession().getHandle().address(),
                    info,
                    outList,
                    fnCreateXDevList
            );
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrCreateXDevListMNDX");
                return 0;
            }
            return MemoryUtil.memGetLong(outList);
        }
    }

    /**
     * @return the list generation number, or null on failure
     */
    @Nullable
    Long getGeneration(long xdevList) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long outGeneration = stack.ncalloc(8, 1, 8);
            int result = JNI.callPPI(xdevList, outGeneration, fnGetGeneration);
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrGetXDevListGenerationNumberMNDX");
                return null;
            }
            return MemoryUtil.memGetLong(outGeneration);
        }
    }

    /**
     * Enumerate the xdev ids of the list.
     * <p>
     *     Runs the two-call pattern: query the count, then the ids
     * </p>
     *
     * @return the ids, or null on failure (including XR_ERROR_SIZE_INSUFFICIENT, retry next frame)
     */
    @Nullable
    long[] enumerateXDevs(long xdevList) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long outCount = stack.ncalloc(4, 1, 4);
            int result = JNI.callPPPI(xdevList, 0, outCount, 0L, fnEnumerateXDevs);
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrEnumerateXDevsMNDX", "count");
                return null;
            }
            int count = MemoryUtil.memGetInt(outCount);
            if (count == 0) {
                return new long[0];
            }

            long ids = stack.nmalloc(8, count * 8);
            result = JNI.callPPPI(xdevList, count, outCount, ids, fnEnumerateXDevs);
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrEnumerateXDevsMNDX", "ids");
                return null;
            }

            // clamp to the actual number of ids written
            int actualCount = Math.min(count, MemoryUtil.memGetInt(outCount));
            long[] xdevIds = new long[actualCount];
            for (int i = 0; i < actualCount; i++) {
                xdevIds[i] = MemoryUtil.memGetLong(ids + (long) i * 8);
            }
            return xdevIds;
        }
    }

    /**
     * Get the properties of an xdev
     */
    @Nullable
    XDevProperties getProperties(long xdevList, long xdevId) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long info = stack.ncalloc(8, 1, 24);
            MemoryUtil.memPutInt(info, XR_TYPE_GET_XDEV_INFO_MNDX);
            MemoryUtil.memPutLong(info + 16, xdevId);

            long props = stack.ncalloc(8, 1, 536);
            MemoryUtil.memPutInt(props, XR_TYPE_XDEV_PROPERTIES_MNDX);

            int result = JNI.callPPPI(xdevList, info, props, fnGetProperties);
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrGetXDevPropertiesMNDX");
                return null;
            }
            String name = MemoryUtil.memUTF8(props + PROPS_NAME_OFFSET, MemoryUtil.memLengthNT1(MemoryUtil.memByteBufferNT1(props + PROPS_NAME_OFFSET, STRING_SIZE)));
            String serial = MemoryUtil.memUTF8(props + PROPS_SERIAL_OFFSET, MemoryUtil.memLengthNT1(MemoryUtil.memByteBufferNT1(props + PROPS_SERIAL_OFFSET, STRING_SIZE)));
            boolean canCreateSpace = MemoryUtil.memGetInt(props + PROPS_CAN_CREATE_SPACE_OFFSET) != 0;
            return new XDevProperties(name, serial, canCreateSpace);
        }
    }

    void destroyXDevList(long xdevList) {
        int result = JNI.callPI(xdevList, fnDestroyXDevList);
        vrProvider.checkXRError(false, result, "xrDestroyXDevListMNDX");
    }

    /**
     * Create an xdev space with an identity offset.
     *
     * @return the space, or null on failure
     */
    @Nullable
    XrSpace createSpace(long xdevList, long xdevId) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long info = stack.ncalloc(8, 1, 64);
            MemoryUtil.memPutInt(info, XR_TYPE_CREATE_XDEV_SPACE_INFO_MNDX);
            MemoryUtil.memPutAddress(info + 16, xdevList);
            MemoryUtil.memPutLong(info + 24, xdevId);
            // offset pose, zero initialized by ncalloc, set orientation w
            MemoryUtil.memPutFloat(info + 44, 1.0f);

            long outSpace = stack.ncalloc(8, 1, 8);
            int result = JNI.callPPPI(
                    vrProvider.getSession().getHandle().address(),
                    info,
                    outSpace,
                    fnCreateXDevSpace
            );
            if (result < 0) {
                vrProvider.checkXRError(false, result, "xrCreateXDevSpaceMNDX");
                return null;
            }
            return new XrSpace(MemoryUtil.memGetLong(outSpace), vrProvider.getSession().getHandle());
        }
    }


    private static long resolveProcAddr(@NotNull XrInstance instance, @NotNull String name) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var fnPointer = stack.callocPointer(1);
            int result = XR10.xrGetInstanceProcAddr(instance, stack.UTF8(name), fnPointer);
            return result >= 0 ? fnPointer.get(0) : 0L;
        }
    }


    /**
     * Properties of an xdev
     */
    record XDevProperties(@NotNull String name, @NotNull String serial, boolean canCreateSpace) {
    }
}
