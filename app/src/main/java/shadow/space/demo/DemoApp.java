package shadow.space.demo;
import android.app.Application;
import android.content.Context;
import android.util.Log;
import shadow.space.host.ShadowSpaceHost;

public final class DemoApp extends Application {
    static String problem;
    static String bridgeInfo = "(not run)";
    private static final String TAG = "MoranBoot";

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        // Keep the successful Demo's fail-fast attach semantics in every process.
        ShadowSpaceHost.attachBaseContext(this, base);
    }

    static boolean refreshLaunchBridge(Context context) {
        return cheat.nike.ui.TintBridge.q(context, true);
    }

    @Override public void onCreate() {
        super.onCreate();
        StringBuilder boot = new StringBuilder();
        try {
            boolean result = cheat.nike.ui.TintBridge.q(this, true);
            boot.append("TintBridge.q=").append(result);
            Log.i(TAG, "TintBridge.q=" + result);
        } catch (Throwable t) {
            boot.append("TintBridge.q failed: ").append(t);
            Log.e(TAG, "TintBridge.q failed", t);
        }
        try {
            cheat.nike.ui.NavBridge.b();
            boot.append("; NavBridge.b=ok");
            Log.i(TAG, "NavBridge.b=ok");
        } catch (Throwable t) {
            boot.append("; NavBridge.b failed: ").append(t);
            Log.e(TAG, "NavBridge.b failed", t);
        }
        bridgeInfo = boot.toString();
        try {
            ShadowSpaceHost.onCreate(this);
            Log.i(TAG, "host onCreate complete; process=" + Application.getProcessName());
            GuestLibraryLoader.arm(this);
            // Bounded local diagnostics only; no external debug component.
            try {
                shadow.space.api.DiagnosticOptions.Context diagnosticContext =
                        shadow.space.ShadowSpace.getDiagnosticContext();
                shadow.space.ShadowSpace.configureDiagnostics(
                        new shadow.space.api.DiagnosticOptions(diagnosticContext,
                                15, 180000L, 8388608L));
                Log.i(TAG, "diagnostics enabled: " +
                        shadow.space.ShadowSpace.getLogDirectory());
            } catch (Throwable diagnosticError) {
                Log.e(TAG, "diagnostics unavailable", diagnosticError);
            }
        } catch (Throwable t) {
            problem = t.toString();
            Log.e(TAG, "host onCreate failed", t);
        }
    }
}
