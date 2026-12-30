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

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import shadow.space.host.ShadowSpaceHost;

/**
 * 跑在 :shadow_server 进程里的双开执行器。
 *
 * 引擎的 createClone 要求在「MAIN management」或「local SERVER」里执行。
 * 主进程的 MAIN management 初始化在 Android 15 上不完整，所以走 SERVER 进程。
 *
 * 启动方式：
 *   am startservice -n shadow.space.demo/.CloneDispatchService \
 *       --es pkg com.example.app --ei uid 1
 */
public class CloneDispatchService extends Service {

    private static final String TAG = "CloneDispatch";
    private static final String OUT = "clone-dispatch.txt";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "service created, process=" + currentProcessName());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        final String pkg = intent != null ? intent.getStringExtra("pkg") : null;
        final int uid = intent != null ? intent.getIntExtra("uid", 1) : 1;

        StringBuilder sb = new StringBuilder();
        sb.append("process = ").append(currentProcessName()).append("\n");
        sb.append("pkg = ").append(pkg).append(" uid = ").append(uid).append("\n");
        sb.append("initialized = ").append(ShadowSpaceHost.isInitialized()).append("\n");
        sb.append("phase = ").append(ShadowSpaceHost.getActivationPhase()).append("\n");

        if (pkg == null) {
            sb.append("no pkg, skip\n");
            write(sb.toString());
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        try {
            // 授权窗口会过期，执行前重新打开
            try {
                boolean unlock = cheat.nike.ui.TintBridge.q(this, true);
                sb.append("re-unlock q = ").append(unlock).append("\n");
                sb.append("phase after unlock = ")
                  .append(ShadowSpaceHost.getActivationPhase()).append("\n");
            } catch (Throwable t) {
                sb.append("re-unlock FAILED ").append(t).append("\n");
            }

            boolean ok = ShadowSpaceHost.createAndLaunch(pkg, uid);
            sb.append("createAndLaunch = ").append(ok).append("\n");
            Log.i(TAG, "createAndLaunch(" + pkg + "," + uid + ") = " + ok);
        } catch (Throwable t) {
            sb.append("EXCEPTION ").append(t.getClass().getName())
              .append(": ").append(t.getMessage()).append("\n");
            Log.e(TAG, "createAndLaunch failed", t);
        }

        write(sb.toString());
        stopSelf(startId);
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private String currentProcessName() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            java.lang.reflect.Method m = at.getDeclaredMethod("currentProcessName");
            m.setAccessible(true);
            return String.valueOf(m.invoke(null));
        } catch (Throwable t) {
            return "unknown";
        }
    }

    private void write(String text) {
        try {
            java.io.File f = new java.io.File(getFilesDir(), OUT);
            java.io.FileWriter w = new java.io.FileWriter(f, false);
            w.write(text);
            w.close();
        } catch (Throwable t) {
            Log.e(TAG, "write fail", t);
        }
    }
}