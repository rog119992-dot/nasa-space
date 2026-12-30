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

package cheat.nike.ui;

import android.content.Context;

import androidx.core.os.TraceCompat00;

/**
 * 系统属性伪装桥。类加载时向 UI VM 注册 index=0xc。
 *
 * 核心解锁入口是 q(Context, boolean)。
 */
public final class TintBridge {

    public static volatile boolean a;
    public static volatile boolean b;
    public static volatile boolean c;
    public static volatile String d;
    public static volatile int e;

    static {
        TraceCompat00.classesInit0(0xc);
    }

    private TintBridge() {
    }

    private static native boolean a(Context context, boolean z);

    private static native void b();

    public static native synchronized boolean b(Context context);

    private static native int c();

    public static native String c(String str);

    public static native String d();

    private static native String d(String str);

    private static native String e(String str);

    private static native String f(String str);

    private static native int g();

    public static native String g(String str);

    public static native String h(Context context);

    private static native boolean h();

    public static native synchronized boolean i();

    private static native boolean i(String str);

    private static native String j(String str);

    public static native boolean j();

    private static native String k(String str);

    private static native boolean l(Context context);

    public static native boolean m(String str);

    private static native boolean m(String str, String str2, String str3);

    public static native void n();

    public static native int o(String str);

    public static native String p(String str);

    /** 核心解锁。 */
    public static native synchronized boolean q(Context context, boolean z);

    public static native String r(String str);
}