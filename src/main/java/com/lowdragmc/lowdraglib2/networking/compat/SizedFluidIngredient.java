package com.lowdragmc.lowdraglib2.networking.compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraftforge.fluids.FluidStack;
import java.util.function.Predicate;
public record SizedFluidIngredient(FluidIngredient ingredient,int amount) implements Predicate<FluidStack> {
    public SizedFluidIngredient {if(amount<1)throw new IllegalArgumentException("Ingredient amount must be positive");}
    public boolean test(FluidStack stack){return stack.getAmount()>=amount && ingredient.test(stack);}
    public static final Codec<SizedFluidIngredient> FLAT_CODEC=RecordCodecBuilder.create(i->i.group(FluidIngredient.CODEC.fieldOf("ingredient").forGetter(SizedFluidIngredient::ingredient),Codec.intRange(1,Integer.MAX_VALUE).fieldOf("amount").forGetter(SizedFluidIngredient::amount)).apply(i,SizedFluidIngredient::new));
    public static final StreamCodec<io.netty.buffer.ByteBuf,SizedFluidIngredient> STREAM_CODEC=ByteBufCodecs.fromCodec(FLAT_CODEC);
}
