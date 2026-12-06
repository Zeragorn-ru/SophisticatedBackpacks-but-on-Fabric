package net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.ILinkedStorageEndpointProvider;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointRole;
import net.p3pp3rf1y.sophisticatedcore.settings.SettingsHandler;
import net.p3pp3rf1y.sophisticatedcore.util.NoopStorageWrapper;

import java.util.Optional;
import java.util.UUID;
import java.util.function.IntConsumer;

public interface IBackpackWrapper extends IStorageWrapper, ILinkedStorageEndpointProvider {

	IBackpackWrapper setBackpackStack(ItemStack backpackStack);

	@Override
	SettingsHandler getSettingsHandler();

	default boolean supportsBackpackContents() {
		return true;
	}

	default Optional<ContainerContents> getCanonicalBackpackContents() {
		return Optional.empty();
	}

	default void markBackpackContentsChanged() {
	}

	ItemStack getBackpack();

	@Override
	default Optional<LinkedStorageEndpointData> getLinkedStorageEndpoint() {
		return Optional.ofNullable(getBackpack().get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get()));
	}

	@Override
	default Optional<LinkedStorageEndpointRole> getLinkedStorageEndpointRole() {
		return getLinkedStorageEndpoint().map(endpoint -> Boolean.TRUE.equals(getBackpack().get(ModCoreDataComponents.LINKED_STORAGE_PRIMARY_ENDPOINT.get()))
				? LinkedStorageEndpointRole.PRIMARY
				: LinkedStorageEndpointRole.SECONDARY);
	}

	ItemStack cloneBackpack();

	void copyDataTo(IStorageWrapper otherStorageWrapper);

	void setSlotNumbers(int numberOfInventorySlots, int numberOfUpgradeSlots);

	void setLoot(Identifier lootTableName, float lootPercentage);

	void setTemplate(Identifier templateName);

	void fillFromTemplate();

	default void fillWithLootAndExtraItems(Level level, BlockPos pos) {
		// noop
	}

	void setContentsUuid(UUID storageUuid);

	default void removeContentsUuid() {
		// noop by default
	}

	default void removeContentsUUIDTag() {
		// noop
	}

	default void registerOnSlotsChangeListener(IntConsumer onSlotsChange) {
		// noop
	}

	default void unregisterOnSlotsChangeListener() {
		// noop
	}

	default void registerOnInventoryHandlerRefreshListener(Runnable onInventoryHandlerRefresh) {
		// noop
	}

	default void unregisterOnInventoryHandlerRefreshListener() {
		// noop
	}

	default Optional<Storage<FluidVariant>> getItemFluidHandler() {
		return Optional.empty();
	}

	default Optional<Storage<FluidVariant>> getItemFluidHandler(ContainerItemContext itemAccess) {
		return getItemFluidHandler();
	}

	class Noop extends NoopStorageWrapper implements IBackpackWrapper {
		public static final Noop INSTANCE = new Noop();

		private final ItemStack backpack = new ItemStack(ModItems.BACKPACK.get());
		private final BackpackSettingsHandler settingsHandler = new BackpackSettingsHandler(this, new ContainerContents.SettingsData(), () -> {
		});

		@Override
		public IBackpackWrapper setBackpackStack(ItemStack backpackStack) {
			// nothing assigned here just return self
			return this;
		}

		@Override
		public BackpackSettingsHandler getSettingsHandler() {
			return settingsHandler;
		}

		@Override
		public ItemStack getBackpack() {
			return backpack;
		}

		@Override
		public ItemStack cloneBackpack() {
			return backpack;
		}

		@Override
		public void copyDataTo(IStorageWrapper otherStorageWrapper) {
			// noop
		}

		@Override
		public void setSlotNumbers(int numberOfInventorySlots, int numberOfUpgradeSlots) {
			// noop
		}

		@Override
		public void setLoot(Identifier lootTableName, float lootPercentage) {
			// noop
		}

		@Override
		public void setTemplate(Identifier templateName) {
			// noop
		}

		@Override
		public void fillFromTemplate() {
			// noop
		}

		@Override
		public void setContentsUuid(UUID storageUuid) {
			// noop
		}
	}
}
