package com.lowdragmc.lowdraglib2.networking.compat;

import com.google.gson.*;
import com.mojang.serialization.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import java.util.Arrays;
import java.util.function.Predicate;

/** A union of fluids or fluid tags, resolved against the current registry on each access. */
public final class FluidIngredient implements Predicate<FluidStack> {
    private final JsonElement definition;
    private FluidIngredient(JsonElement definition) {this.definition=definition.deepCopy();}
    public static FluidIngredient of(Fluid... fluids) {
        JsonArray array=new JsonArray();
        for(Fluid fluid:fluids){JsonObject o=new JsonObject();o.addProperty("fluid",BuiltInRegistries.FLUID.getKey(fluid).toString());array.add(o);}
        return new FluidIngredient(array);
    }
    public static FluidIngredient tag(TagKey<Fluid> tag) {JsonObject o=new JsonObject();o.addProperty("tag",tag.location().toString());return new FluidIngredient(o);}
    public static final Codec<FluidIngredient> CODEC=Codec.PASSTHROUGH.comapFlatMap(dynamic->{
        JsonElement value=dynamic.convert(JsonOps.INSTANCE).getValue();
        try {validate(value);return DataResult.success(new FluidIngredient(value));}
        catch(RuntimeException e){return DataResult.error(e::getMessage);}
    },v->new Dynamic<>(JsonOps.INSTANCE,v.definition));
    public static final StreamCodec<io.netty.buffer.ByteBuf,FluidIngredient> STREAM_CODEC=ByteBufCodecs.fromCodec(CODEC);
    private static void validate(JsonElement value){
        if(value.isJsonArray()){for(JsonElement e:value.getAsJsonArray())validate(e);return;}
        if(!value.isJsonObject() || !(value.getAsJsonObject().has("fluid") || value.getAsJsonObject().has("tag")))throw new IllegalArgumentException("Expected fluid or tag ingredient");
    }
    private boolean matches(JsonElement value,Fluid fluid){
        if(value.isJsonArray()){for(JsonElement e:value.getAsJsonArray())if(matches(e,fluid))return true;return false;}
        JsonObject o=value.getAsJsonObject();
        if(o.has("fluid"))return BuiltInRegistries.FLUID.getKey(fluid).equals(new ResourceLocation(o.get("fluid").getAsString()));
        return fluid.is(TagKey.create(Registries.FLUID,new ResourceLocation(o.get("tag").getAsString())));
    }
    public boolean test(FluidStack stack){return !stack.isEmpty() && matches(definition,stack.getFluid());}
    public FluidStack[] getStacks(){return BuiltInRegistries.FLUID.stream().filter(f->matches(definition,f)).map(f->new FluidStack(f,1000)).toArray(FluidStack[]::new);}
}
