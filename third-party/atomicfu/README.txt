AtomicFU 0.23.2 compatibility package for Minecraft Forge / Kotlin for Forge

AtomicFU's Java 9 module descriptor requires the module kotlin.stdlib. Kotlin for Forge 4.x
provides those classes inside the named module thedarkcolour.kotlinforforge, so keeping the
descriptor prevents Forge's module layer from resolving. No extra stdlib may be bundled.

rebuild.py removes every module-info.class (including versioned descriptors), preserves all
library classes and original resources, and adds Automatic-Module-Name: kotlinx.atomicfu.
The original package names/public API are unchanged. Apache 2.0 license and the upstream
copyright notice are included in both this directory and the patched JAR.

Rebuild using the official Maven Central artifact (or --source-jar <cached upstream JAR>):
  python rebuild.py [--proxy http://127.0.0.1:7892]
The script validates source/license SHA-256 values and emits provenance.json with the result.

The local patch uses org.jetbrains.kotlinx:atomicfu-jvm:0.23.2.1. Keeping the group/artifact
allows Forge JarJar to select one AtomicFU implementation across mods; the extra numeric
version distinguishes this modified artifact from upstream 0.23.2. Compose advertises the
compatible patched range [0.23.2.1,0.23.3), so an unmodified newer descriptor is not silently
selected. Both root and Compose development configurations resolve this same local artifact.
