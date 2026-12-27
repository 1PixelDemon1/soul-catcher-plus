// SPDX-License-Identifier: MIT
package dev.soulcatcherplus;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public final class SoulRegistry {
    private SoulRegistry() {}

    public static <T> net.minecraft.resources.ResourceKey<T> key(
            net.minecraft.resources.ResourceKey<Registry<T>> registry, String path) {
        return net.minecraft.resources.ResourceKey.create(registry, Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, path));
    }

    public record Entry<T>(Identifier id, T value) implements Supplier<T> {
        public Identifier getId() { return id; }
        @Override public T get() { return value; }
    }

    public static <T, V extends T> Entry<V> register(Registry<T> registry, String path, Supplier<V> factory) {
        Identifier id = Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, path);
        return new Entry<>(id, Registry.register(registry, id, factory.get()));
    }
}
