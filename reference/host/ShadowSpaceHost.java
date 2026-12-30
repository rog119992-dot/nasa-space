/*
 * ================================================================
 *  残月开源  |  hackcanyue  |  开源频道：@canyuehook
 * ================================================================
 *  Project : ShadowSpace 双开宿主 Demo
 *  Author  : 残月 (Canyue)
 *  Channel : https://t.me/canyuehook
 *  Tag     : hackcanyue / 残月开源
 * ================================================================
 */

package shadow.space.host;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.util.Log;

import java.util.Collections;
import java.util.List;

import shadow.space.ShadowSpace;
import shadow.space.api.ActivationStatus;
import shadow.space.api.ClientConfig;
import shadow.space.api.CloneInfo;
import shadow.space.api.CloneProcess;
import shadow.space.api.RuntimeDiagnostics;

/**
 * shadow.space 双开引擎的宿主接入封装。
 *
 * 用法（必须在宿主 Application 里按顺序调用）：
 *
 *   public class MyApp extends Application {
 *       @Override
 *       protected void attachBaseContext(Context base) {
 *           super.attachBaseContext(base);
 *           ShadowSpaceHost.attachBaseContext(this, base);   // ①
 *       }
 *
 *       @Override
 *       public void onCreate() {
 *           super.onCreate();
 *           ShadowSpaceHost.onCreate(this);                 // ②
 *       }
 *   }
 *
 * 授权说明：本 SDK 的授权校验走 .nsr 签名 + libappcore.so 完整性，
 * 不绑定宿主包名或证书，无联网激活。attachBaseContext 成功后
 * isInitialized() 即为 true，无需调用 activate()。
 */
public final class ShadowSpaceHost {

    private static final String TAG = "ShadowSpaceHost";

    private static volatile boolean sAttached = false;
    private static volatile boolean sCreated = false;
    private static volatile Context sAppContext = null;

    private ShadowSpaceHost() {
    }

    /**
     * 第一步：在 Application.attachBaseContext 中调用。
     * 必须早于任何 ShadowSpace API 调用，否则 native 层会抛
     * UnsatisfiedLinkError 或直接 abort。
     *
     * @param app 宿主 Application 实例（用于取包名和 nativeLibraryDir）
     * @param base Context
     */
    public static void attachBaseContext(Object app, Context base) {
        if (sAttached) {
            Log.w(TAG, "attachBaseContext 重复调用，已忽略");
            return;
        }
        Context ctx = (app instanceof Context) ? (Context) app : base;
        if (ctx == null) {
            throw new IllegalArgumentException("attachBaseContext: context 为 null");
        }
        sAppContext = ctx.getApplicationContext() != null
                ? ctx.getApplicationContext()
                : ctx;

        try {
            ShadowSpace.attachBaseContext(sAppContext, new HostClientConfig());
            sAttached = true;
            Log.i(TAG, "attachBaseContext 成功, host=" + sAppContext.getPackageName());
        } catch (Throwable t) {
            // native 层加载失败通常是 so 未打包进去，或者架构不匹配
            Log.e(TAG, "attachBaseContext 失败: " + t, t);
            throw new RuntimeException("ShadowSpace 初始化失败", t);
        }
    }

    /**
     * 第二步：在 Application.onCreate 中调用。
     */
    public static void onCreate(Object app) {
        if (sCreated) {
            Log.w(TAG, "onCreate 重复调用，已忽略");
            return;
        }
        sCreated = true;
        try {
            ShadowSpace.onCreate();
            Log.i(TAG, "onCreate 成功");
        } catch (Throwable t) {
            Log.e(TAG, "onCreate 失败: " + t, t);
        }
    }

    /** 引擎是否初始化完成。 */
    public static boolean isInitialized() {
        try {
            return ShadowSpace.isInitialized();
        } catch (Throwable t) {
            Log.e(TAG, "isInitialized 失败", t);
            return false;
        }
    }

    /** 当前授权状态。本 SDK 无联网激活，正常情况下应直接是 ACTIVE。 */
    public static String getActivationPhase() {
        try {
            ActivationStatus st = ShadowSpace.getActivationStatus();
            if (st == null || st.getPhase() == null) {
                return "UNKNOWN";
            }
            return st.getPhase().name();
        } catch (Throwable t) {
            Log.e(TAG, "getActivationStatus 失败", t);
            return "ERROR";
        }
    }

    /**
     * 创建并立即启动一个双开实例。
     *
     * @param targetPackage 被双开的目标包名，例如 "com.tencent.ig"
     * @return 是否成功拉起
     */
    public static boolean createAndLaunch(String targetPackage) {
        if (!isInitialized()) {
            Log.e(TAG, "createAndLaunch: 引擎未初始化");
            return false;
        }
        if (!isTargetInstalled(targetPackage)) {
            Log.e(TAG, "createAndLaunch: 目标未安装 " + targetPackage);
            return false;
        }
        try {
            CloneInfo info = ShadowSpace.createClone(targetPackage);
            Log.i(TAG, "createClone 成功: " + describe(info));
            boolean ok = ShadowSpace.launchClone(targetPackage);
            Log.i(TAG, "launchClone = " + ok);
            return ok;
        } catch (Throwable t) {
            Log.e(TAG, "createAndLaunch 失败: " + targetPackage, t);
            return false;
        }
    }

    /**
     * 创建指定 userId 的多开实例（USER_ID 从 0 开始，0 是主实例）。
     */
    public static boolean createAndLaunch(String targetPackage, int userId) {
        if (!isInitialized()) {
            Log.e(TAG, "createAndLaunch(userId): 引擎未初始化");
            return false;
        }
        try {
            CloneInfo info = ShadowSpace.createClone(targetPackage, userId);
            Log.i(TAG, "createClone(userId=" + userId + ") 成功: " + describe(info));
            return ShadowSpace.launchClone(targetPackage, userId);
        } catch (Throwable t) {
            Log.e(TAG, "createAndLaunch(userId=" + userId + ") 失败", t);
            return false;
        }
    }

    public static void stop(String targetPackage) {
        try {
            ShadowSpace.stopClone(targetPackage);
        } catch (Throwable t) {
            Log.e(TAG, "stopClone 失败", t);
        }
    }

    public static void stop(String targetPackage, int userId) {
        try {
            ShadowSpace.stopClone(targetPackage, userId);
        } catch (Throwable t) {
            Log.e(TAG, "stopClone(userId) 失败", t);
        }
    }

    public static void delete(String targetPackage) {
        try {
            ShadowSpace.deleteClone(targetPackage);
        } catch (Throwable t) {
            Log.e(TAG, "deleteClone 失败", t);
        }
    }

    public static void delete(String targetPackage, int userId) {
        try {
            ShadowSpace.deleteClone(targetPackage, userId);
        } catch (Throwable t) {
            Log.e(TAG, "deleteClone(userId) 失败", t);
        }
    }

    /** 已创建的全部克隆实例。 */
    @SuppressWarnings("unchecked")
    public static List<CloneInfo> listClones() {
        try {
            List<?> raw = ShadowSpace.getClones();
            return raw == null ? Collections.emptyList() : (List<CloneInfo>) raw;
        } catch (Throwable t) {
            Log.e(TAG, "getClones 失败", t);
            return Collections.emptyList();
        }
    }

    /** 正在运行的克隆进程。 */
    @SuppressWarnings("unchecked")
    public static List<CloneProcess> listRunning() {
        try {
            List<?> raw = ShadowSpace.getRunningCloneProcesses();
            return raw == null ? Collections.emptyList() : (List<CloneProcess>) raw;
        } catch (Throwable t) {
            Log.e(TAG, "getRunningCloneProcesses 失败", t);
            return Collections.emptyList();
        }
    }

    /** 运行时诊断信息，排障用。 */
    public static RuntimeDiagnostics diagnostics() {
        try {
            return ShadowSpace.getDiagnostics();
        } catch (Throwable t) {
            Log.e(TAG, "getDiagnostics 失败", t);
            return null;
        }
    }

    /**
     * 授权有效期（毫秒）。返回 -1 表示读取失败或为无限期。
     * 注意：本 SDK 的授权带期限和心跳（getNextHeartbeatBoottimeNanos），
     * 过期后 getActivationPhase() 会变 RENEWING 或 BLOCKED。
     */
    public static long getRemainingMillis() {
        try {
            ActivationStatus st = ShadowSpace.getActivationStatus();
            return st == null ? -1L : st.getRemainingMillis();
        } catch (Throwable t) {
            Log.e(TAG, "getRemainingMillis 失败", t);
            return -1L;
        }
    }

    /**
     * 一次性输出全部排障信息到 logcat。实测阶段强烈建议调用。
     */
    public static void dumpDiagnostics() {
        RuntimeDiagnostics d = diagnostics();
        if (d == null) {
            Log.w(TAG, "dumpDiagnostics: 无诊断数据");
            return;
        }
        try {
            Log.i(TAG, "=== shadow.space diagnostics ===");
            Log.i(TAG, "buildId      = " + d.getBuildId());
            Log.i(TAG, "fingerprint  = " + d.getFingerprint());
            Log.i(TAG, "release      = " + d.getRelease());
            Log.i(TAG, "sdkInt       = " + d.getSdkInt());
            Log.i(TAG, "processName  = " + d.getProcessName());
            Log.i(TAG, "processType  = " + d.getProcessType());
            Log.i(TAG, "initialized  = " + d.isInitialized());
            Log.i(TAG, "guestTestReady = " + d.isGuestTestReady());
            Log.i(TAG, "capabilityGaps = " + d.hasKnownCapabilityGaps());
            Log.i(TAG, "activation   = " + getActivationPhase());
            Log.i(TAG, "remainingMs  = " + getRemainingMillis());
            Log.i(TAG, "=== end ===");
        } catch (Throwable t) {
            Log.e(TAG, "dumpDiagnostics 失败", t);
        }
    }

    private static boolean isTargetInstalled(String pkg) {
        if (sAppContext == null || pkg == null) {
            return false;
        }
        try {
            ApplicationInfo ai = sAppContext.getPackageManager()
                    .getApplicationInfo(pkg, 0);
            return ai != null;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static String describe(CloneInfo info) {
        if (info == null) {
            return "null";
        }
        try {
            return "pkg=" + info.getPackageName() + " userId=" + info.getUserId();
        } catch (Throwable t) {
            return String.valueOf(info);
        }
    }

    /**
     * ClientConfig 唯一必须实现的是 getHostPackageName()，
     * 其余方法接口里都有默认实现。
     */
    private static final class HostClientConfig implements ClientConfig {
        @Override
        public String getHostPackageName() {
            return sAppContext != null
                    ? sAppContext.getPackageName()
                    : "unknown.host";
        }
    }
}