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

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import shadow.space.host.ShadowSpaceHost;

/**
 * 极早初始化入口。
 *
 * ContentProvider.onCreate 由 ActivityThread.installContentProviders() 调用，
 * 时机在 Application.onCreate 之前、attachBaseContext 之后，
 * 是宿主能拿到的最早的"可安全调 SDK"的点。
 *
 * 引擎的 Instrumentation hook 需要尽量早安装，这里再兜一次。
 */
public class EarlyInitProvider extends ContentProvider {

    private static final String TAG = "ShadowEarlyInit";

    @Override
    public boolean onCreate() {
        try {
            Log.i(TAG, "provider onCreate, pkg=" + (getContext() == null
                    ? "null" : getContext().getPackageName()));

            // attachBaseContext 已由 Application 调用；这里只做 onCreate 阶段
            ShadowSpaceHost.onCreate(getContext());

            Log.i(TAG, "provider init done, initialized=" + ShadowSpaceHost.isInitialized()
                    + " phase=" + ShadowSpaceHost.getActivationPhase());
        } catch (Throwable t) {
            Log.e(TAG, "provider init 失败", t);
        }
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}