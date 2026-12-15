package org.lwjgl.util.freetype;

import com.sun.jna.Function;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import java.util.concurrent.ConcurrentHashMap;

/** FreeType C ABI calls absent from Minecraft 1.20.1's LWJGL 3.3.1 JNI table.
 * NativeLong preserves the Windows 32-bit / Unix 64-bit C long distinction.
 * Existing LWJGL invokers remain in use for all supported signatures.
 */
final class LegacyFreeTypeCalls {
    private static final ConcurrentHashMap<Long, Function> FUNCTIONS = new ConcurrentHashMap<>();
    private LegacyFreeTypeCalls() {}
    static Pointer pointer(long address) { return address == 0 ? null : new Pointer(address); }
    static NativeLong nativeLong(long value) { return new NativeLong(value); }
    private static Function function(long address) {
        if (address == 0) throw new UnsatisfiedLinkError("Missing FreeType native function");
        return FUNCTIONS.computeIfAbsent(address, key -> Function.getFunction(new Pointer(key), Function.C_CONVENTION));
    }
    static int invokeInt(long address, Object... args) { return function(address).invokeInt(args); }
    static long invokeNativeLong(long address, Object... args) {
        return ((NativeLong) function(address).invoke(NativeLong.class, args)).longValue();
    }
    static long invokePointer(long address, Object... args) { return Pointer.nativeValue(function(address).invokePointer(args)); }
    static boolean invokeBoolean(long address, Object... args) { return ((Byte) function(address).invoke(byte.class, args)) != 0; }
    static short invokeShort(long address, Object... args) { return (Short) function(address).invoke(short.class, args); }
    static void invokeVoid(long address, Object... args) { function(address).invokeVoid(args); }
}
