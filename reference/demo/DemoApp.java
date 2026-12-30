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

package shadow.space.demo;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import shadow.space.host.ShadowSpaceHost;

/**
 * 集成示例：宿主 Application。
 *
 * 完整初始化顺序只有两步，attachBaseContext 和 onCreate。
 * 顺序不能换，attachBaseContext 里 native 会装载 libssbr/libssvmr/libappcore。
 */
public class DemoApp extends Application {

    private static final String TAG = "ShadowDemo";

    private static String sNavResult = "(not run)";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);

        // ① 早于一切。失败会抛 RuntimeException，通常意味着 so 没打进包
        ShadowSpaceHost.attachBaseContext(this, base);
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // ② 原版顺序：TintBridge.q() 解锁核心 → NavBridge.b() 挂载导航桥
        StringBuilder boot = new StringBuilder();

        try {
            boolean unlocked = cheat.nike.ui.TintBridge.q(this, true);
            boot.append("tintbridge.q = ").append(unlocked).append("\n");
            Log.i(TAG, "[BOOT] TintBridge.q() = " + unlocked);
        } catch (Throwable t) {
            boot.append("tintbridge.q FAILED ")
                .append(t.getClass().getName()).append(": ").append(t.getMessage()).append("\n");
            Log.e(TAG, "[BOOT] TintBridge.q() failed", t);
        }

        try {
            cheat.nike.ui.NavBridge.b();
            boot.append("navbridge.b = ok\n");
            Log.i(TAG, "[BOOT] NavBridge.b() ok");
        } catch (Throwable t) {
            boot.append("navbridge.b FAILED ")
                .append(t.getClass().getName()).append(": ").append(t.getMessage()).append("\n");
            Log.e(TAG, "[BOOT] NavBridge.b() failed", t);
        }

        sNavResult = boot.toString().trim();

        ShadowSpaceHost.onCreate(this);

        // 授权窗口约 5 秒，必须在这个窗口内发起双开
        if (ShadowSpaceHost.isInitialized()) {
            try {
                String target = "com.n0n3m4.droidc";
                boolean ok = ShadowSpaceHost.createAndLaunch(target, 1);
                boot.append("\ncreateAndLaunch = ").append(ok);
                Log.i(TAG, "[BOOT] createAndLaunch(" + target + ") = " + ok);
            } catch (Throwable t) {
                boot.append("\ncreateAndLaunch FAILED ").append(t);
                Log.e(TAG, "[BOOT] createAndLaunch failed", t);
            }
            sNavResult = boot.toString().trim();
        }

        ShadowSpaceHost.dumpDiagnostics();

        boolean initialized = ShadowSpaceHost.isInitialized();
        String phase = ShadowSpaceHost.getActivationPhase();
        long remaining = ShadowSpaceHost.getRemainingMillis();

        Log.i(TAG, "[BOOT] initialized=" + initialized
                + " phase=" + phase + " remainingMs=" + remaining);

        if (!initialized) {
            Log.e(TAG, "[BOOT] 引擎未初始化，后续 createClone 必然失败");
            return;
        }

        Log.i(TAG, "[BOOT] clones=" + ShadowSpaceHost.listClones());
        Log.i(TAG, "[BOOT] running=" + ShadowSpaceHost.listRunning());

        // 落盘：Instrumentation hook 状态诊断
        dumpHookState();
    }

    /** 把关键诊断写进私有目录，避免 logcat 被刷掉。 */
    private void dumpHookState() {
        StringBuilder sb = new StringBuilder();
        sb.append("navbridge = ").append(sNavResult).append("\n");
        try {
            Class<?> atCls = Class.forName("android.app.ActivityThread");
            java.lang.reflect.Method cur = atCls.getDeclaredMethod("currentActivityThread");
            cur.setAccessible(true);
            Object at = cur.invoke(null);
            java.lang.reflect.Field f = atCls.getDeclaredField("mInstrumentation");
            f.setAccessible(true);
            Object instr = f.get(at);
            sb.append("mInstrumentation.class = ")
              .append(instr == null ? "null" : instr.getClass().getName()).append("\n");
            sb.append("isInstrumentation = ")
              .append(instr instanceof android.app.Instrumentation).append("\n");
            if (instr != null) {
                java.lang.reflect.Method m = instr.getClass().getMethod(
                        "newApplication", ClassLoader.class, String.class,
                        android.content.Context.class);
                sb.append("newApplication.declaringClass = ")
                  .append(m.getDeclaringClass().getName()).append("\n");
                sb.append("selfCheckPass = ")
                  .append(m.getDeclaringClass() == android.app.Instrumentation.class)
                  .append("\n");
            }
        } catch (Throwable t) {
            sb.append("PROBE_FAILED ").append(t.getClass().getName())
              .append(": ").append(t.getMessage()).append("\n");
        }
        sb.append("sdkInt = ").append(android.os.Build.VERSION.SDK_INT).append("\n");
        sb.append("initialized = ").append(ShadowSpaceHost.isInitialized()).append("\n");
        sb.append("phase = ").append(ShadowSpaceHost.getActivationPhase()).append("\n");

        // 直接问引擎要原始激活状态
        try {
            shadow.space.api.ActivationStatus st =
                    shadow.space.ShadowSpace.getActivationStatus();
            if (st == null) {
                sb.append("activationStatus = null\n");
            } else {
                sb.append("activation.raw = ").append(st).append("\n");
                sb.append("activation.phase = ").append(st.getPhase()).append("\n");
                sb.append("activation.remainingMs = ").append(st.getRemainingMillis()).append("\n");
            }
        } catch (Throwable t) {
            sb.append("activation read fail: ").append(t).append("\n");
        }

        try {
            java.io.File out = new java.io.File(getFilesDir(), "hook-state.txt");
            java.io.FileWriter w = new java.io.FileWriter(out, false);
            w.write(sb.toString());
            w.close();
            Log.i(TAG, "[BOOT] hook-state written");
        } catch (Throwable t) {
            Log.e(TAG, "[BOOT] hook-state write fail", t);
        }

        // 延迟复查：授权可能是异步就绪的
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            StringBuilder late = new StringBuilder("=== 5s later ===\n");
            try {
                late.append("phase = ").append(ShadowSpaceHost.getActivationPhase()).append("\n");
                late.append("initialized = ").append(ShadowSpaceHost.isInitialized()).append("\n");
                shadow.space.api.ActivationStatus st =
                        shadow.space.ShadowSpace.getActivationStatus();
                if (st == null) {
                    late.append("activationStatus = null\n");
                } else {
                    late.append("activation.phase = ").append(st.getPhase()).append("\n");
                    late.append("activation.remainingMs = ").append(st.getRemainingMillis()).append("\n");
                    late.append("activation.raw = ").append(st).append("\n");
                }
            } catch (Throwable t) {
                late.append("late read fail: ").append(t).append("\n");
            }
            try {
                java.io.File out = new java.io.File(getFilesDir(), "hook-state-late.txt");
                java.io.FileWriter w = new java.io.FileWriter(out, false);
                w.write(late.toString());
                w.close();
            } catch (Throwable ignored) {
            }
        }, 5000);
    }
}