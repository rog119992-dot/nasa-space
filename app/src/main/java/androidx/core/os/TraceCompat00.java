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

package androidx.core.os;

/**
 * UI VM 入口。类加载时触发 libuibr 载入并注册 native 绑定。
 *
 * 与原始 smali 逐字节等价：
 *   <clinit> { System.loadLibrary("uibr"); TraceCompat00.classesInit0(<idx>); }
 */
public class TraceCompat00 {

    static {
        System.loadLibrary("uibr");
    }

    public TraceCompat00() {
    }

    public static native void classesInit0(int index);
}