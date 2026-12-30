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

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.TextView;

import shadow.space.host.ShadowSpaceHost;

/**
 * 可重复触发入口，供 adb 调用：
 *
 *   adb shell am start -n shadow.space.demo/.ProbeActivity \
 *       --es action launch --es pkg com.example.app --ei uid 1
 *
 * createAndLaunch 在主线程执行（引擎的 Instrumentation hook 要求主线程）。
 */
public class ProbeActivity extends Activity {

    private static final String TAG = "ShadowProbe";

    private TextView tv;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tv = new TextView(this);
        tv.setTextSize(14f);
        tv.setPadding(60, 200, 60, 60);
        setContentView(tv);

        final Intent it = getIntent();
        // 等布局完成再执行，确保在主线程且 Activity 已 attach
        ui.post(() -> run(it));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        final Intent it = intent;
        ui.post(() -> run(it));
    }

    private void run(Intent intent) {
        String action = intent.getStringExtra("action");
        String pkg = intent.getStringExtra("pkg");
        int uid = intent.getIntExtra("uid", 1);
        if (action == null) {
            action = "info";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("init=").append(ShadowSpaceHost.isInitialized())
          .append(" phase=").append(ShadowSpaceHost.getActivationPhase()).append("\n")
          .append("mainThread=").append(Looper.myLooper() == Looper.getMainLooper())
          .append("\n\n");

        Log.i(TAG, "=== action=" + action + " pkg=" + pkg + " uid=" + uid
                + " main=" + (Looper.myLooper() == Looper.getMainLooper()) + " ===");

        try {
            switch (action) {
                case "launch": {
                    boolean ok = ShadowSpaceHost.createAndLaunch(pkg, uid);
                    sb.append("createAndLaunch(").append(pkg).append(", ").append(uid)
                      .append(")\n= ").append(ok);
                    Log.i(TAG, "createAndLaunch -> " + ok);
                    break;
                }
                case "create": {
                    sb.append("createAndLaunch(userId) 是唯一入口，见 launch");
                    break;
                }
                case "stop": {
                    for (int i : new int[]{0, 1, 2, 3}) {
                        ShadowSpaceHost.stop(pkg, i);
                    }
                    sb.append("stopped ").append(pkg);
                    break;
                }
                case "delete": {
                    for (int i : new int[]{0, 1, 2, 3}) {
                        ShadowSpaceHost.delete(pkg, i);
                    }
                    sb.append("deleted ").append(pkg);
                    break;
                }
                case "diag": {
                    // 检查宿主当前的 Instrumentation 是否是原生类型
                    try {
                        Class<?> atCls = Class.forName("android.app.ActivityThread");
                        java.lang.reflect.Method cur = atCls.getDeclaredMethod(
                                "currentActivityThread");
                        cur.setAccessible(true);
                        Object at = cur.invoke(null);
                        java.lang.reflect.Field f = atCls.getDeclaredField("mInstrumentation");
                        f.setAccessible(true);
                        Object instr = f.get(at);
                        sb.append("mInstrumentation.class = ")
                          .append(instr == null ? "null" : instr.getClass().getName())
                          .append("\nisInstrumentation = ")
                          .append(instr instanceof android.app.Instrumentation)
                          .append("\n");

                        // 复现引擎的自检
                        java.lang.reflect.Method m = instr.getClass().getMethod(
                                "newApplication", ClassLoader.class, String.class,
                                android.content.Context.class);
                        sb.append("newApplication.declaringClass = ")
                          .append(m.getDeclaringClass().getName())
                          .append("\nselfCheckPass = ")
                          .append(m.getDeclaringClass() == android.app.Instrumentation.class);
                    } catch (Throwable t) {
                        sb.append("INSTRUMENTATION PROBE FAILED: ")
                          .append(t.getClass().getSimpleName())
                          .append(": ").append(t.getMessage());
                    }
                    break;
                }
                default: {
                    sb.append("clones=").append(ShadowSpaceHost.listClones())
                      .append("\nrunning=").append(ShadowSpaceHost.listRunning());
                    break;
                }
            }
        } catch (Throwable t) {
            sb.append("EXCEPTION ").append(t.getClass().getName())
              .append(": ").append(t.getMessage());
            Log.e(TAG, "error", t);
        }

        String out = sb.toString();
        tv.setText(out);
        Log.i(TAG, out);
        writeResult(action, out);
    }

    /** 落盘到应用私有目录，无需任何存储权限。 */
    private void writeResult(String action, String out) {
        try {
            java.io.File f = new java.io.File(getFilesDir(), "probe-result.txt");
            java.io.FileWriter w = new java.io.FileWriter(f, false);
            w.write("action=" + action + "\n" + out + "\n");
            w.close();
            Log.i(TAG, "written -> " + f.getAbsolutePath());
        } catch (Throwable t) {
            Log.e(TAG, "write fail", t);
        }
    }
}