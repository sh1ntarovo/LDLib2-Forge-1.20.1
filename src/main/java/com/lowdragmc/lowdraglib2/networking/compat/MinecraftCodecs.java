package com.lowdragmc.lowdraglib2.networking.compat;

import com.mojang.serialization.Codec;
import com.lowdragmc.lowdraglib2.utils.LegacyStackTags;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.fluids.FluidStack;
import org.joml.Vector4f;
import java.util.List;
import java.util.UUID;

/** Codecs for native 1.20.1 types that gained codec constants in later Minecraft versions. */
public final class MinecraftCodecs {
    private MinecraftCodecs() { }
    public static final Codec<ItemStack> ITEM_STACK = CompoundTag.CODEC.comapFlatMap(MinecraftCodecs::readItemStack,s->s.save(new CompoundTag()));
    public static final Codec<FluidStack> FLUID_STACK = CompoundTag.CODEC.comapFlatMap(MinecraftCodecs::readFluidStack,s->s.writeToNBT(new CompoundTag()));
    public static final Codec<Vector4f> VECTOR4F = Codec.FLOAT.listOf().comapFlatMap(list->net.minecraft.Util.fixedSize(list,4).map(v->new Vector4f(v.get(0),v.get(1),v.get(2),v.get(3))),v->List.of(v.x,v.y,v.z,v.w));
    public static final StreamCodec<FriendlyByteBuf, UUID> UUID_STREAM = StreamCodec.of(FriendlyByteBuf::writeUUID,FriendlyByteBuf::readUUID);
    public static final StreamCodec<FriendlyByteBuf, ResourceLocation> RESOURCE_LOCATION_STREAM = StreamCodec.of(FriendlyByteBuf::writeResourceLocation,FriendlyByteBuf::readResourceLocation);
    public static final StreamCodec<FriendlyByteBuf, BlockPos> BLOCK_POS_STREAM = StreamCodec.of(FriendlyByteBuf::writeBlockPos,FriendlyByteBuf::readBlockPos);
    public static final StreamCodec<FriendlyByteBuf, ItemStack> ITEM_STACK_STREAM = StreamCodec.of(FriendlyByteBuf::writeItem,FriendlyByteBuf::readItem);
    public static final StreamCodec<FriendlyByteBuf, FluidStack> FLUID_STACK_STREAM = StreamCodec.of((buf,value)->value.writeToPacket(buf),FluidStack::readFromPacket);
    public static final Codec<Ingredient> INGREDIENT = Codec.PASSTHROUGH.comapFlatMap(dynamic->{
        try {return DataResult.success(Ingredient.fromJson(dynamic.convert(JsonOps.INSTANCE).getValue()));}
        catch(RuntimeException e){return DataResult.error(e::getMessage);}
    }, value->new Dynamic<>(JsonOps.INSTANCE,value.toJson()));
    public static final StreamCodec<FriendlyByteBuf, Ingredient> INGREDIENT_STREAM = StreamCodec.of((b,v)->v.toNetwork(b),Ingredient::fromNetwork);
    public static final StreamCodec<FriendlyByteBuf, Recipe<?>> RECIPE_STREAM = StreamCodec.of(MinecraftCodecs::writeRecipe,MinecraftCodecs::readRecipe);
    public static final Codec<Recipe<?>> RECIPE = CompoundTag.CODEC.xmap(tag->{
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(tag.getByteArray("data")));
        try {return readRecipe(buf);} finally {buf.release();}
    }, value->{
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            writeRecipe(buf,value);
            byte[] bytes = new byte[buf.readableBytes()];buf.readBytes(bytes);
            CompoundTag tag = new CompoundTag();tag.putByteArray("data",bytes);return tag;
        } finally {buf.release();}
    });
    private static DataResult<ItemStack> readItemStack(CompoundTag source) {
        try {
            CompoundTag nativeTag = LegacyStackTags.item(source);
            if (nativeTag.isEmpty()) return DataResult.success(ItemStack.EMPTY);
            ResourceLocation id = new ResourceLocation(nativeTag.getString("id"));
            if (!BuiltInRegistries.ITEM.containsKey(id)) return DataResult.error(() -> "Unknown item: " + id);
            return DataResult.success(ItemStack.of(nativeTag));
        } catch (RuntimeException invalid) { return DataResult.error(() -> "Invalid item stack: " + invalid.getMessage()); }
    }

    private static DataResult<FluidStack> readFluidStack(CompoundTag source) {
        try {
            CompoundTag nativeTag = LegacyStackTags.fluid(source);
            if (nativeTag.isEmpty()) return DataResult.success(FluidStack.EMPTY);
            ResourceLocation id = new ResourceLocation(nativeTag.getString("FluidName"));
            if (!BuiltInRegistries.FLUID.containsKey(id)) return DataResult.error(() -> "Unknown fluid: " + id);
            return DataResult.success(FluidStack.loadFluidStackFromNBT(nativeTag));
        } catch (RuntimeException invalid) { return DataResult.error(() -> "Invalid fluid stack: " + invalid.getMessage()); }
    }

    @SuppressWarnings({"rawtypes","unchecked"})
    private static void writeRecipe(FriendlyByteBuf buf, Recipe<?> recipe) {
        buf.writeResourceLocation(recipe.getId());
        buf.writeResourceLocation(BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer()));
        ((RecipeSerializer)recipe.getSerializer()).toNetwork(buf,recipe);
    }
    private static Recipe<?> readRecipe(FriendlyByteBuf buf) {
        ResourceLocation id=buf.readResourceLocation();
        RecipeSerializer<?> serializer=BuiltInRegistries.RECIPE_SERIALIZER.get(buf.readResourceLocation());
        if(serializer==null)throw new IllegalArgumentException("Unknown recipe serializer for " + id);
        return serializer.fromNetwork(id,buf);
    }
}
