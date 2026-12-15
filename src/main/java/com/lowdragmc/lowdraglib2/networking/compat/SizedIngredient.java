package com.lowdragmc.lowdraglib2.networking.compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ItemStack;
import java.util.function.Predicate;
public record SizedIngredient(Ingredient ingredient, int count) implements Predicate<ItemStack> {
    public SizedIngredient {if(count<1)throw new IllegalArgumentException("Ingredient count must be positive");}
    public boolean test(ItemStack stack){return stack.getCount()>=count && ingredient.test(stack);}
    public static final Codec<SizedIngredient> FLAT_CODEC=RecordCodecBuilder.create(i->i.group(MinecraftCodecs.INGREDIENT.fieldOf("ingredient").forGetter(SizedIngredient::ingredient),Codec.intRange(1,Integer.MAX_VALUE).optionalFieldOf("count",1).forGetter(SizedIngredient::count)).apply(i,SizedIngredient::new));
    public static final StreamCodec<net.minecraft.network.FriendlyByteBuf,SizedIngredient> STREAM_CODEC=StreamCodec.of((b,v)->{MinecraftCodecs.INGREDIENT_STREAM.encode(b,v.ingredient());b.writeVarInt(v.count());},b->new SizedIngredient(MinecraftCodecs.INGREDIENT_STREAM.decode(b),b.readVarInt()));
}
