package shadow.space.demo;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.util.HashSet;
import java.util.Set;

/** Fixed package-to-library mapping. Loading here affects the HOST process only. */
public final class DefaultGames {
    public static final String PUBG = "com.tencent.tmgp.pubgmhd";
    public static final String CODEV = "com.tencent.tmgp.codev";
    public static final int USER_ID = 1;
    private static final Set<String> loaded = new HashSet<>();

    private DefaultGames() {}

    public static String[] packages() { return new String[] { PUBG, CODEV }; }

    public static int order(String pkg) {
        if (PUBG.equals(pkg)) return 0;
        if (CODEV.equals(pkg)) return 1;
        return 2;
    }

    public static String libraryFor(String pkg) {
        if (PUBG.equals(pkg)) return "pubgm";
        if (CODEV.equals(pkg)) return "codev";
        return null;
    }

    /** null means ready/not configured; a missing optional file does not block play. */
    public static synchronized String loadForHost(Context context, String pkg) {
        String library = libraryFor(pkg);
        if (library == null || loaded.contains(library)) return null;
        File file = new File(context.getApplicationInfo().nativeLibraryDir,
                System.mapLibraryName(library));
        if (!file.isFile()) {
            Log.w("MoranLibrary", "Optional host library absent: " + file.getName()
                    + "; continuing unmodified launch for " + pkg);
            return "Missing " + file.getName() + ", continuing original launch";
        }
        // Do not load into Application startup or every clone process. Only the
        // selected game's library is loaded, once in this host process.
        System.loadLibrary(library);
        loaded.add(library);
        Log.i("MoranLibrary", "Loaded " + library + " in HOST pid="
                + android.os.Process.myPid() + " for " + pkg);
        return null;
    }
}
