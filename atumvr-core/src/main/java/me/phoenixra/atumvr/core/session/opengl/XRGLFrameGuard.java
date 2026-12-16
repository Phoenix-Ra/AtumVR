package me.phoenixra.atumvr.core.session.opengl;

import lombok.Getter;
import me.phoenixra.atumvr.api.utils.GLUtils;
import me.phoenixra.atumvr.core.XRProvider;
import me.phoenixra.atumvr.core.enums.XRGraphicsApi;
import me.phoenixra.atumvr.core.session.XRInstance;
import me.phoenixra.atumvr.core.utils.XRUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL32;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

//EXPERIMENTAL, MIGHT BE REMOVED
public class XRGLFrameGuard {

    public static final String WAIT_BEFORE_RELEASE_PROPERTY = "atumvr.gl.waitBeforeRelease";

    private static final long WAIT_TIMEOUT_NS = 100_000_000L;

    private final XRProvider vrProvider;

    @Getter
    private final boolean steamVRLinux;

    @Getter
    private final boolean waitBeforeRelease;

    private final Set<String> reportedErrors = new HashSet<>();
    private boolean waitProblemReported;

    public XRGLFrameGuard(@NotNull XRProvider vrProvider, @NotNull XRInstance instance) {
        this.vrProvider = vrProvider;
        steamVRLinux = XRUtils.detectSteamVRLinux(vrProvider);
        waitBeforeRelease = instance.getGraphicsApi() == XRGraphicsApi.OPENGL
                && resolveWaitBeforeRelease(instance.getGlContextApi());
    }

    public void beforeCall(@NotNull String call) {
        if (!steamVRLinux) {
            return;
        }
        int error = GLUtils.drainGLErrors();
        if (error != 0 && reportedErrors.add(call + ':' + error)) {
            vrProvider.getLogger().logWarn(
                    "OpenGL error 0x" + Integer.toHexString(error) + " left pending by earlier GL calls,"
                            + " cleared before " + call + " (logged once per call and error)"
            );
        }
    }

    public void afterEyeRendered() {
        if (waitBeforeRelease) {
            GL11.glFlush();
        }
    }

    public void beforeRelease() {
        if (!waitBeforeRelease) {
            return;
        }
        long sync = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        if (sync == 0L) {
            reportWaitProblem("glFenceSync returned no fence");
            return;
        }
        int status = GL32.glClientWaitSync(sync, GL32.GL_SYNC_FLUSH_COMMANDS_BIT, WAIT_TIMEOUT_NS);
        GL32.glDeleteSync(sync);
        if (status == GL32.GL_TIMEOUT_EXPIRED) {
            reportWaitProblem("the GPU took longer than " + WAIT_TIMEOUT_NS / 1_000_000L + " ms");
        } else if (status == GL32.GL_WAIT_FAILED) {
            reportWaitProblem("glClientWaitSync failed");
        }
    }

    static boolean decideWaitBeforeRelease(@Nullable String override,
                                           boolean steamVRLinux,
                                           @Nullable XROpenGLBinding.ContextApi contextApi,
                                           @Nullable String renderer) {
        if (override != null) {
            return Boolean.parseBoolean(override);
        }
        return steamVRLinux
                && contextApi == XROpenGLBinding.ContextApi.GLX
                && renderer != null
                && renderer.toLowerCase(Locale.ROOT).contains("zink");
    }

    private boolean resolveWaitBeforeRelease(XROpenGLBinding.ContextApi contextApi) {
        String override = System.getProperty(WAIT_BEFORE_RELEASE_PROPERTY);
        String renderer = XROpenGLBinding.currentRenderer();
        boolean wait = decideWaitBeforeRelease(override, steamVRLinux, contextApi, renderer);
        if (override != null || steamVRLinux) {
            vrProvider.getLogger().logInfo(
                    "GPU wait before releasing swapchain images: " + (wait ? "on" : "off")
                            + " (context " + contextApi + ", renderer " + renderer
                            + (override != null ? ", -D" + WAIT_BEFORE_RELEASE_PROPERTY + "=" + override : "")
                            + ")"
            );
        }
        return wait;
    }

    private void reportWaitProblem(String problem) {
        if (waitProblemReported) {
            return;
        }
        waitProblemReported = true;
        vrProvider.getLogger().logWarn(
                "GPU wait before releasing swapchain images: " + problem
                        + ", released without it (logged once)"
        );
    }
}
