package com.lowdragmc.lowdraglib2.networking.compat;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** Composable wire codec backed by the 1.20.1 FriendlyByteBuf implementation. */
public interface StreamCodec<B, V> {
    V decode(B buffer);
    void encode(B buffer, V value);

    static <B, V> StreamCodec<B, V> of(BiConsumer<B, V> encoder, Function<B, V> decoder) {
        return new StreamCodec<>() {
            public V decode(B buffer) { return decoder.apply(buffer); }
            public void encode(B buffer, V value) { encoder.accept(buffer, value); }
        };
    }
    static <B, V> StreamCodec<B, V> ofMember(BiConsumer<V, B> encoder, Function<B, V> decoder) {
        return of((buffer, value) -> encoder.accept(value, buffer), decoder);
    }
    default <R> StreamCodec<B, R> map(Function<? super V, ? extends R> from, Function<? super R, ? extends V> to) {
        return of((buffer, value) -> encode(buffer, to.apply(value)), buffer -> from.apply(decode(buffer)));
    }
    default <C extends B> StreamCodec<C, V> cast() {
        return of(this::encode, this::decode);
    }
}
