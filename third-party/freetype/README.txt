FreeType binding backport for Minecraft 1.20.1

Upstream: LWJGL 3.3.3 lwjgl-freetype sources, copyright LWJGL contributors.
License: https://www.lwjgl.org/license (upstream notices retained in every source).
Native inputs and SHA-256 values: ../freetype-artifacts.json.

Minecraft 1.20.1 supplies LWJGL 3.3.1 and JNA 5.12.1. Replacing Minecraft's LWJGL
would risk incompatible GL/GLFW code in other mods. These bindings therefore
compile against the existing 3.3.1 core and preserve its native function calls.
The 51 C ABI call sites without a matching 3.3.1 JNI signature use JNA Function
calls. Pointers use JNA Pointer, C longs use NativeLong (32 bits on Windows,
64 bits on supported 64-bit Unix platforms), and FT_Bool uses an 8-bit value.
Only unsupported signatures take this bridge. The full public FreeType API
and all desktop native artifacts are retained.

Other source adjustments: use the freetype.libname property directly (the
Configuration constant was introduced after 3.3.1), use SharedLibrary lookup
for optional BZip2, and remove the newer Struct generic/create overrides.
The JNI FreeType binaries are unchanged. No native recompilation is needed.

Reproduction (with Java 17 installed):
python third-party/freetype/rebuild.py --javac <jdk17>/bin/javac --classpath-file <compile-classpath.txt>

The classpath is written by the root project's writeCompileClasspath task.
The script preserves bundled native binaries, recompiles all Java bindings,
and replaces binding classes in the local Maven bundle used by Gradle JarJar.

Validation: the workspace evidence/font-smoke test runs against the bundled
jar, LWJGL 3.3.1 Windows natives, and JNA 5.12.1. It loads a real Arial font,
rasterizes glyphs, and checks bitmap dimensions. Other platforms are packaged
but need runtime validation on their native operating systems.
