package com.lowdragmc.lowdraglib2.core.mixins.shader;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lowdragmc.lowdraglib2.client.shader.ILDShaderInstance;
import com.lowdragmc.lowdraglib2.client.shader.LDProgramDefineManager;
import com.lowdragmc.lowdraglib2.client.shader.LDShaderInstance;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.Program;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;

@Mixin(ShaderInstance.class)
public abstract class ShaderInstanceMixin implements ILDShaderInstance {
    @Shadow @Final @Nullable public Uniform SCREEN_SIZE;
    @Shadow public abstract String getName();

    // 1.21 always binds the supplied vertex format. In 1.20 the optional JSON
    // attributes array gates that binding, including for dynamically generated shaders.
    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/GsonHelper;parse(Ljava/io/Reader;)Lcom/google/gson/JsonObject;"))
    private JsonObject ldlib2$bindVertexAttributes(JsonObject json, @Local(argsOnly = true) VertexFormat format) {
        if (!json.has("attributes")) {
            var attributes = new JsonArray();
            format.getElementAttributeNames().forEach(attributes::add);
            json.add("attributes", attributes);
        }
        return json;
    }

    @WrapOperation(method = "<init>(Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V",
            require = 1,
            at = {@At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ShaderInstance;getOrCreate(Lnet/minecraft/server/packs/resources/ResourceProvider;Lcom/mojang/blaze3d/shaders/Program$Type;Ljava/lang/String;)Lcom/mojang/blaze3d/shaders/Program;",
                    ordinal = 1
            )})
    private Program ldlib2$onCreateShader(ResourceProvider resourceProvider, Program.Type type, String name,
                                      Operation<Program> original,
                                      @Local(argsOnly = true) ResourceLocation shaderLocation,
                                      @Local(argsOnly = true) VertexFormat vertexFormat,
                                      @Local JsonObject json) throws IOException {
        this.onCreateShader(resourceProvider, shaderLocation, vertexFormat, json);
        return original.call(resourceProvider, type, name);
    }

    @Inject(method = "getOrCreate", at = {@At(value = "HEAD")}, cancellable = true)
    private static void ldlib2$getOrCreate(ResourceProvider resourceProvider,
                                           Program.Type programType,
                                           String name,
                                           CallbackInfoReturnable<Program> cir) {
        if (LDProgramDefineManager.hasProgramDefines()) {
            var program = programType.getPrograms().get(LDProgramDefineManager.createProgramNameWithDefines(name));
            if (program != null) cir.setReturnValue(program);
        }
    }

    /**
     * While defines are active, a PLAIN-name cache hit in the vanilla body would silently reuse a
     * stage compiled WITHOUT the defines (e.g. the vanilla-registered copy of a shared vsh like
     * photon:particle, or a previously built no-defines variant of the same source) — the defines
     * never reach the program and e.g. an instanced variant links the non-instanced attribute
     * layout and renders nothing. Force a fresh compile instead: the ProgramMixin renames the
     * cache key at put time, and the defines-aware lookup above serves later requests.
     */
    @ModifyExpressionValue(method = "getOrCreate", at = @At(
            value = "INVOKE",
            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object ldlib2$skipPlainCacheWhenDefinesActive(Object original) {
        return LDProgramDefineManager.hasProgramDefines() ? null : original;
    }

    /**
     * 1.20 applies the shader JSON's blend mode when binding a program; 1.21 leaves blending to
     * the draw's render state. LD shaders follow the latter contract, including generated
     * KilaGraph/Photon shaders whose JSON deliberately has no blend entry. The 1.20 default is
     * opaque, so applying it here would disable the material's blending. Its lastApplied cache
     * even makes that depend on draw order: the first particle loses alpha, later ones keep it.
     * Vanilla shaders retain their original JSON blend behavior.
     */
    @WrapOperation(method = "apply", require = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/shaders/BlendMode;apply()V"))
    private void ldlib2$preserveMaterialBlend(BlendMode blend, Operation<Void> original) {
        if (!((Object) this instanceof LDShaderInstance)) original.call(blend);
    }

    /**
     * rendertype_lines widens lines by LineWidth / ScreenSize in NDC, which spans the viewport; vanilla passes the
     * window size, so lines drawn into a smaller viewport (scene widgets, other windows) came out thinner per axis.
     * Only the vanilla line programs use that contract. A post pass may deliberately set ScreenSize to the
     * full-resolution scene while drawing into a smaller target; replacing it breaks depth reconstruction.
     */
    @Inject(method = "apply", at = @At("HEAD"))
    private void ldlib2$screenSizeFromViewport(CallbackInfo ci) {
        String name = getName();
        if (SCREEN_SIZE != null && ("rendertype_lines".equals(name) || "rendertype_line_strip".equals(name))) {
            SCREEN_SIZE.set((float) GlStateManager.Viewport.width(), (float) GlStateManager.Viewport.height());
        }
    }
}
