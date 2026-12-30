package shadow.space.demo;

import android.app.Application;
import android.content.Context;
import android.util.Log;
import com.fvbox.lib.FCore;

public final class DemoApp extends Application {
    static String problem;
    static boolean initialized;
    private static final String TAG = "NasaSpaceBoot";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try {
            FCore.get().init(this, true);
            initialized = true;
            Log.i(TAG, "SpaceCore FCore.init complete; isHost=" + FCore.isHost());
        } catch (Throwable t) {
            problem = t.toString();
            Log.e(TAG, "SpaceCore FCore.init failed", t);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (FCore.isClient()) {
            return;
        }
        Log.i(TAG, "Host onCreate complete; process=" + Application.getProcessName());
    }
}
