package com.lowdragmc.lowdraglib2.client.font.glyph;

import com.lowdragmc.lowdraglib2.LDLib2;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Vector;
import org.lwjgl.util.freetype.FreeType;

/** Owns LDLib's FreeType library on Minecraft versions that do not provide one. */
final class FreeTypeUtil {
    static final Object LIBRARY_LOCK = new Object();
    private static long library;
    private FreeTypeUtil() {}
    static long getLibrary() {
        synchronized (LIBRARY_LOCK) {
            if (library == 0) {
                try (var stack = MemoryStack.stackPush()) {
                    var pointer = stack.mallocPointer(1);
                    assertError(FreeType.FT_Init_FreeType(pointer), "Initializing FreeType");
                    library = pointer.get(0);
                }
            }
            return library;
        }
    }
    static void assertError(int error, String operation) {
        if (error != 0) throw new IllegalStateException(operation + " (FreeType error " + error + ")");
    }
    static boolean checkError(int error, String operation) {
        if (error == 0) return false;
        LDLib2.LOGGER.warn("{} (FreeType error {})", operation, error);
        return true;
    }
    static float x(FT_Vector vector) { return vector.x() / 64f; }
}
