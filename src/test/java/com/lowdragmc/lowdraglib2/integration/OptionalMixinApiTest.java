package com.lowdragmc.lowdraglib2.integration;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Compare callbacks to the real optional dependency classes without initializing a client. */
class OptionalMixinApiTest {
    private static ClassNode readClass(String name) throws IOException {
        try (var input = OptionalMixinApiTest.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            assertNotNull(input, "Optional compile dependency is missing: " + name);
            var node = new ClassNode();
            new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    @Test
    void emiCallbacksMatchTheMinecraft1201ScreenSignatures() throws IOException {
        var screen = readClass("dev.emi.emi.screen.RecipeScreen");
        var mixin = readClass("com.lowdragmc.lowdraglib2.core.mixins.emi.RecipeScreenMixin");
        // Both named development dependencies and SRG production jars are valid test inputs.
        var names = Map.of("mouseClicked", "m_6375_", "mouseReleased", "m_6348_",
                "mouseDragged", "m_7979_", "mouseScrolled", "m_6050_", "keyPressed", "m_7933_");
        for (var entry : names.entrySet()) {
            var target = screen.methods.stream()
                    .filter(method -> method.name.equals(entry.getKey()) || method.name.equals(entry.getValue()))
                    .findFirst().orElseThrow(() -> new AssertionError("Missing EMI method: " + entry.getKey()));
            var callback = mixin.methods.stream().filter(method -> method.name.equals("ldlib2$" + entry.getKey()))
                    .findFirst().orElseThrow(() -> new AssertionError("Missing mixin callback: " + entry.getKey()));
            var targetArguments = Type.getArgumentTypes(target.desc);
            var callbackArguments = Type.getArgumentTypes(callback.desc);
            assertEquals(targetArguments.length + 1, callbackArguments.length,
                    entry.getKey() + ": target=" + target.desc + ", callback=" + callback.desc);
            for (int i = 0; i < targetArguments.length; i++) {
                assertEquals(targetArguments[i], callbackArguments[i], entry.getKey() + " argument " + i);
            }
            assertEquals("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;",
                    callbackArguments[targetArguments.length].getDescriptor());
            assertEquals(Type.VOID_TYPE, Type.getReturnType(callback.desc));
            assertEquals(target.access & Opcodes.ACC_STATIC, callback.access & Opcodes.ACC_STATIC);
        }
    }

    @Test
    void kubejsAccessorStillPointsToTheActualStaticManagerField() throws IOException {
        var manager = readClass("dev.latvian.mods.kubejs.server.ServerScriptManager");
        var field = manager.fields.stream().filter(candidate -> candidate.name.equals("instance"))
                .findFirst().orElseThrow(() -> new AssertionError("KubeJS no longer exposes instance"));
        assertNotEquals(0, field.access & Opcodes.ACC_STATIC);
        assertEquals("Ldev/latvian/mods/kubejs/server/ServerScriptManager;", field.desc);
        var accessor = readClass("com.lowdragmc.lowdraglib2.core.mixins.kjs.ServerScriptManagerAccessor");
        var method = accessor.methods.stream().filter(candidate -> candidate.name.equals("getStaticInstance"))
                .findFirst().orElseThrow();
        assertEquals("()" + field.desc, method.desc);
        assertNotEquals(0, method.access & Opcodes.ACC_STATIC);
    }
}
