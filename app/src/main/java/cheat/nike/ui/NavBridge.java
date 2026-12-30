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

import androidx.core.os.TraceCompat00;

/**
 * 核心解锁桥。类加载时向 UI VM 注册 index=0x18，然后可调 native 解锁。
 *
 * 原始 smali:
 *   <clinit> { TraceCompat00.classesInit0(0x18); }
 *   native a(Context) / b() / c(String)
 */
public final class NavBridge {

    static {
        TraceCompat00.classesInit0(0x18);
    }

    private NavBridge() {
    }

    public static native void a(android.content.Context context);

    public static native void b();

    public static native boolean c(String str);
}