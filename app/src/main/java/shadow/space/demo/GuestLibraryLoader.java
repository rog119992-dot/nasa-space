package shadow.space.demo;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Executes only inside a host-created guest carrier, never in the management process. */
public final class GuestLibraryLoader {
    private static boolean armed;
    private GuestLibraryLoader() {}

    public static synchronized void arm(Context context) {
        if (armed) return;
        String host = context.getPackageName();
        String initial = cmdline();
        if (!initial.matches(java.util.regex.Pattern.quote(host) + ":(?:p|sub)[0-9]+")) return;
        armed = true;
        // Capture host paths before the guest binding virtualizes Context/PM.
        final File nativeDir = new File(context.getApplicationInfo().nativeLibraryDir);
        final File log = new File(context.getFilesDir(), "guest-library-" + Process.myPid() + ".log");
        final long started = SystemClock.uptimeMillis();
        final Handler main = new Handler(Looper.getMainLooper());
        note(log, "ARMED initial=" + initial + " nativeDir=" + nativeDir);
        main.post(new Runnable() {
            int ticks;
            @Override public void run() {
                String process = cmdline();
                String library = DefaultGames.libraryFor(process);
                if (ticks++ % 50 == 0) note(log, "WAIT_GUEST actual=" + process);
                if (library != null && hasGameModule()) {
                    File file = new File(nativeDir, System.mapLibraryName(library));
                    if (!file.isFile()) {
                        note(log, "MISSING file=" + file + "; game launch unchanged");
                        return;
                    }
                    try {
                        note(log, "LOAD_BEGIN actual=" + process + " file=" + file + " main=" + (Looper.myLooper()==Looper.getMainLooper()));
                        // Absolute host path: guest nativeLibraryDir is not the host directory.
                        System.load(file.getAbsolutePath());
                        note(log, "LOAD_OK actual=" + process + " library=" + library);
                    } catch (Throwable t) {
                        note(log, "LOAD_FAILED " + t);
                        Log.e("MoranGuestLibrary", "Guest load failed", t);
                    }
                    return;
                }
                if (SystemClock.uptimeMillis()-started >= 120000L) {
                    note(log, "TIMEOUT actual=" + process);
                    return;
                }
                main.postDelayed(this, 200L);
            }
        });
    }

    private static String cmdline() {
        try (FileInputStream stream = new FileInputStream("/proc/self/cmdline")) {
            byte[] b = new byte[256];
            int n=stream.read(b), end=0;
            while (end<n && b[end]!=0) end++;
            return new String(b,0,end,StandardCharsets.UTF_8);
        } catch (Exception e) { return ""; }
    }

    private static boolean hasGameModule() {
        try (BufferedReader reader=new BufferedReader(new FileReader("/proc/self/maps"))) {
            String line;
            while ((line=reader.readLine())!=null) {
                if (line.endsWith("/libUE4.so")) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private static void note(File file, String message) {
        String line=SystemClock.uptimeMillis()+" pid="+Process.myPid()+" "+message+"\n";
        Log.i("MoranGuestLibrary", line);
        try (FileOutputStream stream = new FileOutputStream(file,true)) {
            stream.write(line.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { Log.w("MoranGuestLibrary", "File log unavailable: "+e); }
    }
}
