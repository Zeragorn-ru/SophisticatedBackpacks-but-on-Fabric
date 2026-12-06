package net.p3pp3rf1y.sophisticatedbackpacks.init;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Fabric replacement for NeoForge DeferredRegister. Objects are registered eagerly and the returned {@link Entry} hands back the registered instance.
 */
public final class ModRegistration {
	private static final List<Entry<? extends Item>> ITEM_ENTRIES = new ArrayList<>();

	private ModRegistration() {
	}

	public static final class Entry<T> implements Supplier<T> {
		private final Identifier id;
		private final T value;

		private Entry(Identifier id, T value) {
			this.id = id;
			this.value = value;
		}

		@Override
		public T get() {
			return value;
		}

		public T value() {
			return value;
		}

		public Identifier getId() {
			return id;
		}
	}

	public static <V, T extends V> Entry<T> register(Registry<V> registry, String name, Supplier<T> factory) {
		Identifier id = SophisticatedBackpacks.getIdentifier(name);
		T value = Registry.register(registry, id, factory.get());
		return new Entry<>(id, value);
	}

	public static <T extends Item> Entry<T> registerItem(String name, Function<Item.Properties, T> factory) {
		Identifier id = SophisticatedBackpacks.getIdentifier(name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		T value = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
		Entry<T> entry = new Entry<>(id, value);
		ITEM_ENTRIES.add(entry);
		return entry;
	}

	public static <T extends Block> Entry<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> factory) {
		Identifier id = SophisticatedBackpacks.getIdentifier(name);
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
		T value = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(BlockBehaviour.Properties.of().setId(key)));
		return new Entry<>(id, value);
	}

	/**
	 * Replacement of DeferredRegister.Items#getEntries: every item registered through {@link #registerItem}, in registration order.
	 */
	public static List<Entry<? extends Item>> getItemEntries() {
		return Collections.unmodifiableList(ITEM_ENTRIES);
	}
}
