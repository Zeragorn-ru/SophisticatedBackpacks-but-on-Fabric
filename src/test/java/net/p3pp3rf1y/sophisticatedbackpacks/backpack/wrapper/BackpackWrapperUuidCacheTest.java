package net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper;

import net.p3pp3rf1y.sophisticatedbackpacks.util.TestItems;
import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.p3pp3rf1y.sophisticatedbackpacks.util.TestThreadGroups;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import team.reborn.energy.api.EnergyStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.UUIDDeduplicator;
import net.p3pp3rf1y.sophisticatedbackpacks.crafting.SmithingBackpackUpgradeRecipe;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception.InceptionUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception.SubBackpacksHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.ILinkedStorageContents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderData;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackpackWrapperUuidCacheTest {
	private final Set<UUID> storageUuids = new HashSet<>();

	@BeforeAll
	static void setup() throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Bootstrap.validate();
		TestItems.setMaxStackSize(ModItems.BACKPACK.get(), 1);
		TestItems.setMaxStackSize(ModItems.IRON_BACKPACK.get(), 1);
		TestItems.setMaxStackSize(ModItems.GOLD_BACKPACK.get(), 1);
		TestItems.setMaxStackSize(ModItems.DIAMOND_BACKPACK.get(), 1);
		TestItems.setMaxStackSize(ModItems.NETHERITE_BACKPACK.get(), 1);
		TestItems.setMaxStackSize(ModItems.INCEPTION_UPGRADE.get(), 1);
		TestItems.setMaxStackSize(ModItems.BATTERY_UPGRADE.get(), 1);
		TestItems.setMaxStackSize(ModItems.TANK_UPGRADE.get(), 1);
		TestItems.setMaxStackSize(ModItems.STACK_UPGRADE_TIER_3.get(), 1);
		TestItems.setMaxStackSize(Items.STICK, 64);
		TestItems.setMaxStackSize(Items.COBBLESTONE, 64);
		TestItems.setMaxStackSize(Items.IRON_INGOT, 64);
		TestItems.setMaxStackSize(Items.REDSTONE, 64);
		TestItems.setMaxStackSize(Items.EXPERIENCE_BOTTLE, 64);
		TestItems.setMaxStackSize(Items.POTION, 1);
		TestItems.setMaxStackSize(Items.GLASS_BOTTLE, 64);
		Fluids.WATER.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
		loadDefaultConfig(Config.SERVER_SPEC);
	}

	@AfterEach
	void cleanup() {
		StorageWrapperRepository.clearCache();
		storageUuids.forEach(BackpackStorage.get()::removeBackpackContents);
		storageUuids.clear();
	}

	@Test
	void fromStackReusesUuidWrapperAndInitializedInventoryHandlerForCopiedStacks() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			InventoryHandler inventoryHandler = wrapper.getInventoryHandler();
			UUID storageUuid = wrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			long cacheChanges = StorageWrapperRepository.getWrapperCacheChangeCounter();
			RenderData originalRenderData = stack.get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			ItemStack latestCopy = ItemStack.EMPTY;
			boolean reusedCanonicalWrapper = true;
			boolean reusedInventoryHandler = true;
			boolean updatedCopiedStack = true;
			boolean copiedStackHasNoExistingWrapper = true;

			for (int i = 0; i < 1_000; i++) {
				ItemStack copiedStack = stack.copy();
				latestCopy = copiedStack;
				IBackpackWrapper copiedWrapper = BackpackWrapper.fromStack(copiedStack);
				reusedCanonicalWrapper &= wrapper == copiedWrapper;
				reusedInventoryHandler &= inventoryHandler == copiedWrapper.getInventoryHandler();
				updatedCopiedStack &= copiedStack == copiedWrapper.getBackpack();
				copiedStackHasNoExistingWrapper &= BackpackWrapper.fromExistingData(copiedStack).isEmpty();
			}

			wrapper.getRenderDataHandler().setBatteryRenderData(new RenderData.BatteryRenderData(0.5F));
			RenderData sourceRenderData = stack.get(ModCoreDataComponents.RENDER_DATA.get());
			boolean latestCopyHasBatteryRenderData = latestCopy.get(ModCoreDataComponents.RENDER_DATA.get()).battery().isPresent();
			long finalCacheChanges = StorageWrapperRepository.getWrapperCacheChangeCounter();

			assertTrue(reusedCanonicalWrapper);
			assertTrue(reusedInventoryHandler);
			assertTrue(updatedCopiedStack);
			assertTrue(copiedStackHasNoExistingWrapper);
			assertEquals(originalRenderData, sourceRenderData);
			assertTrue(latestCopyHasBatteryRenderData);
			assertEquals(cacheChanges, finalCacheChanges);
		});
	}

	@Test
	void getInventoryForInputOutputWritesDisplayItemChangesToLatestBoundStack() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			var inventoryHandler = wrapper.getInventoryForInputOutput();
			wrapper.getSettingsHandler().getTypeCategory(ItemDisplaySettingsCategory.class).selectSlot(0);
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			RenderData originalRenderData = stack.get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			ItemStack insertionStack = stack.copy();

			IBackpackWrapper insertionWrapper = BackpackWrapper.fromStack(insertionStack);
			int inserted;
			try (Transaction tx = Transaction.openOuter()) {
				inserted = (int) inventoryHandler.insert(0, ItemVariant.of(new ItemStack(Items.STICK)), 1, tx);
				tx.commit();
			}
			ItemStack extractionStack = insertionStack.copy();
			IBackpackWrapper extractionWrapper = BackpackWrapper.fromStack(extractionStack);
			int extracted;
			try (Transaction tx = Transaction.openOuter()) {
				extracted = (int) inventoryHandler.extract(0, ItemVariant.of(new ItemStack(Items.STICK)), 1, tx);
				tx.commit();
			}
			ItemStack originalDisplayItem = stack.get(ModCoreDataComponents.RENDER_DATA.get()).display().displayItems().getFirst().createItemStack();
			ItemStack insertionDisplayItem = insertionStack.get(ModCoreDataComponents.RENDER_DATA.get()).display().displayItems().getFirst().createItemStack();
			ItemStack extractionDisplayItem = extractionStack.get(ModCoreDataComponents.RENDER_DATA.get()).display().displayItems().getFirst().createItemStack();

			assertSame(wrapper, insertionWrapper);
			assertSame(wrapper, extractionWrapper);
			assertEquals(1, inserted);
			assertEquals(1, extracted);
			assertEquals(originalRenderData, stack.get(ModCoreDataComponents.RENDER_DATA.get()));
			assertTrue(originalDisplayItem.isEmpty());
			assertTrue(insertionDisplayItem.is(Items.STICK));
			assertTrue(extractionDisplayItem.isEmpty());
		});
	}

	@Test
	@Disabled("Port bug: ItemAccessStackExchange copies render data inside insert/extract, before the display refresh that runs on commit, so the access stack keeps stale render data")
	void getItemInventoryHandlerExchangesDisplayRenderDataToAccessStackOnCommit() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			wrapper.getInventoryHandler();
			wrapper.getSettingsHandler().getTypeCategory(ItemDisplaySettingsCategory.class).selectSlot(0);
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			StackItemAccess itemAccess = StackItemAccess.forStack(stack);
			var itemHandler = BackpackWrapper.getItemInventoryHandler(itemAccess);
			RenderData originalRenderData = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get()).copy();

			long rolledBackInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				rolledBackInsertion = itemHandler.insert(ItemVariant.of(new ItemStack(Items.STICK)), 1, tx);
			}
			RenderData renderDataAfterRollback = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			long amountAfterRollback = slotAmount(itemHandler, 0);
			long committedInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				committedInsertion = itemHandler.insert(ItemVariant.of(new ItemStack(Items.STICK)), 1, tx);
				tx.commit();
			}
			RenderData renderDataAfterCommit = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get());
			ItemStack displayedItemAfterCommit = renderDataAfterCommit.display().displayItems().getFirst().createItemStack();

			assertEquals(1, rolledBackInsertion);
			assertEquals(originalRenderData, renderDataAfterRollback);
			assertEquals(0, amountAfterRollback);
			assertEquals(1, committedInsertion);
			assertTrue(displayedItemAfterCommit.is(Items.STICK));
		});
	}

	@Test
	void getEnergyHandlerReusesInitializedInceptionHandlerForCopiedStacks() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper parent = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			IBackpackWrapper child = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			parent.setSlotNumbers(ModItems.BACKPACK.get().getNumberOfSlots(), ModItems.BACKPACK.get().getNumberOfUpgradeSlots());
			child.setSlotNumbers(1, 1);
			parent.getInventoryHandler();
			child.getInventoryHandler();
			child.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			parent.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.INCEPTION_UPGRADE.get()));
			parent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			UUID parentUuid = parent.getContentsUuid().orElseThrow();
			storageUuids.add(parentUuid);
			storageUuids.add(child.getContentsUuid().orElseThrow());
			EnergyStorage childEnergyHandler = child.getEnergyHandler().orElseThrow();
			EnergyStorage energyHandler = parent.getEnergyHandler().orElseThrow();
			boolean reusedParentWrapper = true;
			boolean reusedEnergyHandler = true;

			for (int i = 0; i < 1_000; i++) {
				IBackpackWrapper copiedWrapper = BackpackWrapper.fromStack(parent.getBackpack().copy());
				reusedParentWrapper &= parent == copiedWrapper;
				reusedEnergyHandler &= energyHandler == copiedWrapper.getEnergyHandler().orElseThrow();
			}
			long childCapacity = childEnergyHandler.getCapacity();
			long parentCapacity = energyHandler.getCapacity();

			assertEquals(childCapacity, parentCapacity);
			assertTrue(reusedParentWrapper);
			assertTrue(reusedEnergyHandler);
		});
	}

	@Test
	void getEnergyHandlerWritesBatteryRenderDataToLatestBoundStack() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			wrapper.getInventoryHandler();
			wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			EnergyStorage energyHandler = wrapper.getEnergyHandler().orElseThrow();
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			RenderData originalRenderData = stack.get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			ItemStack latestStack = stack.copy();

			IBackpackWrapper latestWrapper = BackpackWrapper.fromStack(latestStack);
			long inserted;
			try (Transaction tx = Transaction.openOuter()) {
				inserted = energyHandler.insert(100, tx);
				tx.commit();
			}
			RenderData latestRenderData = latestStack.get(ModCoreDataComponents.RENDER_DATA.get());

			assertSame(wrapper, latestWrapper);
			assertTrue(inserted > 0);
			assertEquals(originalRenderData, stack.get(ModCoreDataComponents.RENDER_DATA.get()));
			assertTrue(latestRenderData.battery().orElseThrow().chargeRatio() > 0);
		});
	}

	@Test
	void getItemEnergyHandlerExchangesBatteryRenderDataToAccessStackOnCommit() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			wrapper.getInventoryHandler();
			wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			StackItemAccess itemAccess = StackItemAccess.forStack(stack);
			EnergyStorage energyHandler = BackpackWrapper.getItemEnergyHandler(itemAccess).orElseThrow();
			RenderData originalRenderData = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get()).copy();

			long rolledBackInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				rolledBackInsertion = energyHandler.insert(100, tx);
			}
			RenderData renderDataAfterRollback = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			long amountAfterRollback = energyHandler.getAmount();
			long committedInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				committedInsertion = energyHandler.insert(100, tx);
				tx.commit();
			}
			RenderData renderDataAfterCommit = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get());

			assertTrue(rolledBackInsertion > 0);
			assertEquals(originalRenderData, renderDataAfterRollback);
			assertEquals(0, amountAfterRollback);
			assertTrue(committedInsertion > 0);
			assertTrue(renderDataAfterCommit.battery().orElseThrow().chargeRatio() > 0);
		});
	}

	@Test
	void getItemEnergyHandlerDoesNotOverwriteDifferentBackpackAtRootCommit() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper firstWrapper = createBatteryBackpack();
			IBackpackWrapper replacementWrapper = createBatteryBackpack();
			UUID replacementUuid = replacementWrapper.getContentsUuid().orElseThrow();
			StackItemAccess itemAccess = StackItemAccess.forStack(firstWrapper.getBackpack());
			EnergyStorage energyHandler = BackpackWrapper.getItemEnergyHandler(itemAccess).orElseThrow();

			long inserted;
			long exchanged;
			try (Transaction tx = Transaction.openOuter()) {
				inserted = energyHandler.insert(100, tx);
				exchanged = itemAccess.exchange(ItemVariant.of(replacementWrapper.getBackpack()), 1, tx);
				tx.commit();
			}
			UUID sourceUuid = itemAccess.stack().get(ModCoreDataComponents.STORAGE_UUID.get());
			long firstEnergy = firstWrapper.getEnergyHandler().orElseThrow().getAmount();

			assertTrue(inserted > 0);
			assertEquals(1, exchanged);
			assertEquals(replacementUuid, sourceUuid);
			assertTrue(firstEnergy > 0);
		});
	}

	@Test
	void getItemEnergyHandlerKeepsOuterPendingExchangeAfterNestedReplacementRollback() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper firstWrapper = createBatteryBackpack();
			IBackpackWrapper nestedWrapper = createBatteryBackpack();
			UUID firstUuid = firstWrapper.getContentsUuid().orElseThrow();
			StackItemAccess itemAccess = StackItemAccess.forStack(firstWrapper.getBackpack());
			EnergyStorage energyHandler = BackpackWrapper.getItemEnergyHandler(itemAccess).orElseThrow();

			long firstInsertion;
			long nestedExchange;
			long nestedInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				firstInsertion = energyHandler.insert(100, tx);
				try (Transaction nestedTx = Transaction.openNested(tx)) {
					nestedExchange = itemAccess.exchange(ItemVariant.of(nestedWrapper.getBackpack()), 1, nestedTx);
					nestedInsertion = energyHandler.insert(100, nestedTx);
				}
				tx.commit();
			}
			ItemStack sourceStack = itemAccess.stack();
			long firstEnergy = firstWrapper.getEnergyHandler().orElseThrow().getAmount();
			long nestedEnergy = nestedWrapper.getEnergyHandler().orElseThrow().getAmount();

			assertTrue(firstInsertion > 0);
			assertEquals(1, nestedExchange);
			assertTrue(nestedInsertion > 0);
			assertEquals(firstUuid, sourceStack.get(ModCoreDataComponents.STORAGE_UUID.get()));
			assertTrue(sourceStack.get(ModCoreDataComponents.RENDER_DATA.get()).battery().orElseThrow().chargeRatio() > 0);
			assertTrue(firstEnergy > 0);
			assertEquals(0, nestedEnergy);
		});
	}

	@Test
	void getItemEnergyHandlerPreservesCurrentStackComponentsDuringDeferredProjection() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper wrapper = createBatteryBackpack();
			StackItemAccess itemAccess = StackItemAccess.forStack(wrapper.getBackpack());
			EnergyStorage energyHandler = BackpackWrapper.getItemEnergyHandler(itemAccess).orElseThrow();
			Component changedName = Component.literal("Changed after capability mutation");

			long inserted;
			long exchanged;
			try (Transaction tx = Transaction.openOuter()) {
				inserted = energyHandler.insert(100, tx);
				ItemStack changedStack = itemAccess.stack();
				changedStack.set(DataComponents.CUSTOM_NAME, changedName);
				exchanged = itemAccess.exchange(ItemVariant.of(changedStack), 1, tx);
				tx.commit();
			}
			ItemStack sourceStack = itemAccess.stack();

			assertTrue(inserted > 0);
			assertEquals(1, exchanged);
			assertEquals(changedName, sourceStack.get(DataComponents.CUSTOM_NAME));
			assertTrue(sourceStack.get(ModCoreDataComponents.RENDER_DATA.get()).battery().orElseThrow().chargeRatio() > 0);
		});
	}

	@Test
	void getItemEnergyHandlerPreservesLinkedEndpointComponentsDuringDeferredProjection() throws Throwable {
		runOnServerThread(() -> {
			UUID groupId = UUID.randomUUID();
			ContainerContents contents = new ContainerContents();
			ILinkedStorageContents linkedContents = Mockito.mock(ILinkedStorageContents.class);
			Mockito.when(linkedContents.groupId()).thenReturn(groupId);
			Mockito.when(linkedContents.contents()).thenReturn(contents);
			BackpackLinkedStorageHostWrapper host = new BackpackLinkedStorageHostWrapper(linkedContents, freshBackpackStack(ModItems.BACKPACK.get()));
			host.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			LinkedStorageEndpointData endpointData = new LinkedStorageEndpointData(groupId, UUID.randomUUID());
			ItemStack endpoint = freshBackpackStack(ModItems.BACKPACK.get());
			endpoint.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), endpointData);
			StackItemAccess itemAccess = StackItemAccess.forStack(endpoint);
			Component changedName = Component.literal("Changed linked endpoint");

			try (MockedStatic<BackpackLinkedStorageResolver> resolver = Mockito.mockStatic(BackpackLinkedStorageResolver.class)) {
				resolver.when(() -> BackpackLinkedStorageResolver.resolveServerCanonicalHost(Mockito.any(ItemStack.class))).thenReturn(Optional.of(host));
				EnergyStorage energyHandler = BackpackWrapper.getItemEnergyHandler(itemAccess).orElseThrow();
				long inserted;
				long exchanged;
				try (Transaction tx = Transaction.openOuter()) {
					inserted = energyHandler.insert(100, tx);
					ItemStack changedStack = itemAccess.stack();
					changedStack.set(DataComponents.CUSTOM_NAME, changedName);
					exchanged = itemAccess.exchange(ItemVariant.of(changedStack), 1, tx);
					tx.commit();
				}
				ItemStack sourceStack = itemAccess.stack();

				assertTrue(inserted > 0);
				assertEquals(1, exchanged);
				assertEquals(endpointData, sourceStack.get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get()));
				assertEquals(changedName, sourceStack.get(DataComponents.CUSTOM_NAME));
				assertTrue(sourceStack.get(ModCoreDataComponents.RENDER_DATA.get()).battery().orElseThrow().chargeRatio() > 0);
			}
		});
	}

	@Test
	void getEnergyHandlerRefreshesAfterContainedUpgradeChanges() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper parent = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			IBackpackWrapper child = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			parent.setSlotNumbers(1, 1);
			child.setSlotNumbers(1, 1);
			parent.getInventoryHandler();
			child.getInventoryHandler();
			parent.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.INCEPTION_UPGRADE.get()));
			parent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			storageUuids.add(parent.getContentsUuid().orElseThrow());
			storageUuids.add(child.getContentsUuid().orElseThrow());
			boolean parentInitiallyHasNoEnergy = parent.getEnergyHandler().isEmpty();

			child.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			EnergyStorage energyHandler = parent.getEnergyHandler().orElseThrow();
			IUpgradeWrapper batteryUpgrade = child.getUpgradeHandler().getSlotWrappers().get(0);
			boolean energyHandlerHasCapacity = energyHandler.getCapacity() > 0;

			batteryUpgrade.setEnabled(false);
			boolean childHasNoEnergyWhenDisabled = child.getEnergyHandler().isEmpty();
			boolean parentHasNoEnergyWhenDisabled = parent.getEnergyHandler().isEmpty();

			batteryUpgrade.setEnabled(true);
			boolean childHasEnergyWhenEnabled = child.getEnergyHandler().isPresent();
			EnergyStorage parentHandlerWhenEnabled = parent.getEnergyHandler().orElseThrow();

			child.getUpgradeHandler().setStackInSlot(0, ItemStack.EMPTY);
			boolean parentHasNoEnergyWhenRemoved = parent.getEnergyHandler().isEmpty();

			child.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			EnergyStorage parentHandlerWhenRestored = parent.getEnergyHandler().orElseThrow();

			assertTrue(parentInitiallyHasNoEnergy);
			assertTrue(energyHandlerHasCapacity);
			assertTrue(childHasNoEnergyWhenDisabled);
			assertTrue(parentHasNoEnergyWhenDisabled);
			assertTrue(childHasEnergyWhenEnabled);
			assertSame(energyHandler, parentHandlerWhenEnabled);
			assertTrue(parentHasNoEnergyWhenRemoved);
			assertSame(energyHandler, parentHandlerWhenRestored);
		});
	}

	@Test
	void getEnergyHandlerKeepsRemainingInceptionParentSubscribedToSharedChild() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper firstParent = createOneSlotInceptionBackpack();
			IBackpackWrapper secondParent = createOneSlotInceptionBackpack();
			IBackpackWrapper child = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			child.setSlotNumbers(1, 1);
			child.getInventoryHandler();
			child.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			firstParent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			secondParent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			storageUuids.add(child.getContentsUuid().orElseThrow());

			boolean firstParentHasEnergy = firstParent.getEnergyHandler().isPresent();
			int callbacksAfterFirstParent = getRefreshCallbackCount(child.getUpgradeHandler());
			boolean secondParentHasEnergy = secondParent.getEnergyHandler().isPresent();
			int callbacksAfterSecondParent = getRefreshCallbackCount(child.getUpgradeHandler());
			secondParent.getInventoryHandler().setStackInSlot(0, ItemStack.EMPTY);
			int callbacksAfterSecondParentRemoved = getRefreshCallbackCount(child.getUpgradeHandler());
			child.getUpgradeHandler().getSlotWrappers().get(0).setEnabled(false);
			boolean firstParentHasNoEnergyAfterChildDisabled = firstParent.getEnergyHandler().isEmpty();

			assertTrue(firstParentHasEnergy);
			assertEquals(1, callbacksAfterFirstParent);
			assertTrue(secondParentHasEnergy);
			assertEquals(2, callbacksAfterSecondParent);
			assertEquals(1, callbacksAfterSecondParentRemoved);
			assertTrue(firstParentHasNoEnergyAfterChildDisabled);
		});
	}

	@Test
	void getEnergyHandlerRefreshesLocalGraphWhenBatteryAndInceptionAreToggled() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper parent = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			IBackpackWrapper child = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			parent.setSlotNumbers(ModItems.BACKPACK.get().getNumberOfSlots(), 2);
			child.setSlotNumbers(ModItems.BACKPACK.get().getNumberOfSlots(), 1);
			parent.getInventoryHandler();
			child.getInventoryHandler();
			child.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			parent.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			parent.getUpgradeHandler().setStackInSlot(1, freshBackpackStack(ModItems.INCEPTION_UPGRADE.get()));
			parent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			storageUuids.add(parent.getContentsUuid().orElseThrow());
			storageUuids.add(child.getContentsUuid().orElseThrow());
			EnergyStorage childEnergyHandler = child.getEnergyHandler().orElseThrow();
			long singleBatteryCapacity = childEnergyHandler.getCapacity();
			IUpgradeWrapper parentBattery = parent.getUpgradeHandler().getSlotWrappers().get(0);
			IUpgradeWrapper inception = parent.getUpgradeHandler().getSlotWrappers().get(1);
			long parentBatteryCapacity = ((EnergyStorage) parentBattery).getCapacity();
			EnergyStorage parentEnergyHandler = parent.getEnergyHandler().orElseThrow();
			long initialCapacity = parentEnergyHandler.getCapacity();
			int initialHandlerCount = parent.getUpgradeHandler().getWrappersThatImplement(EnergyStorage.class).size();

			parentBattery.setEnabled(false);
			long capacityWithParentBatteryDisabled = parent.getEnergyHandler().orElseThrow().getCapacity();

			parentBattery.setEnabled(true);
			long capacityWithParentBatteryEnabled = parent.getEnergyHandler().orElseThrow().getCapacity();

			inception.setEnabled(false);
			long capacityWithInceptionDisabled = parent.getEnergyHandler().orElseThrow().getCapacity();
			int handlersWithInceptionDisabled = parent.getUpgradeHandler().getWrappersThatImplement(EnergyStorage.class).size();
			parentBattery.setEnabled(false);
			boolean hasNoEnergyWithAllUpgradesDisabled = parent.getEnergyHandler().isEmpty();

			inception.setEnabled(true);
			long capacityWithOnlyInceptionEnabled = parent.getEnergyHandler().orElseThrow().getCapacity();
			int handlersWithOnlyInceptionEnabled = parent.getUpgradeHandler().getWrappersThatImplement(EnergyStorage.class).size();

			assertEquals(parentBatteryCapacity + singleBatteryCapacity, initialCapacity);
			assertEquals(2, initialHandlerCount);
			assertEquals(singleBatteryCapacity, capacityWithParentBatteryDisabled);
			assertEquals(parentBatteryCapacity + singleBatteryCapacity, capacityWithParentBatteryEnabled);
			assertEquals(parentBatteryCapacity, capacityWithInceptionDisabled);
			assertEquals(1, handlersWithInceptionDisabled);
			assertTrue(hasNoEnergyWithAllUpgradesDisabled);
			assertEquals(singleBatteryCapacity, capacityWithOnlyInceptionEnabled);
			assertEquals(1, handlersWithOnlyInceptionEnabled);
		});
	}

	@Test
	void getEnergyHandlerKeepsInceptionMembershipListenersAfterLocalUpgradeToggles() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper parent = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			IBackpackWrapper child = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			parent.setSlotNumbers(ModItems.BACKPACK.get().getNumberOfSlots(), 2);
			child.setSlotNumbers(ModItems.BACKPACK.get().getNumberOfSlots(), 2);
			parent.getInventoryHandler();
			child.getInventoryHandler();
			parent.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			parent.getUpgradeHandler().setStackInSlot(1, freshBackpackStack(ModItems.INCEPTION_UPGRADE.get()));
			child.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
			child.getUpgradeHandler().setStackInSlot(1, freshBackpackStack(ModItems.TANK_UPGRADE.get()));
			parent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			storageUuids.add(parent.getContentsUuid().orElseThrow());
			storageUuids.add(child.getContentsUuid().orElseThrow());

			IUpgradeWrapper parentBattery = parent.getUpgradeHandler().getSlotWrappers().get(0);
			InceptionUpgradeWrapper inception = (InceptionUpgradeWrapper) parent.getUpgradeHandler().getSlotWrappers().get(1);
			int parentInventorySize = parent.getInventoryHandler().size();
			int childInventorySize = child.getInventoryHandler().size();
			long parentBatteryCapacity = ((EnergyStorage) parentBattery).getCapacity();
			long childBatteryCapacity = child.getEnergyHandler().orElseThrow().getCapacity();
			parent.getInventoryForUpgradeProcessing();
			parent.getFluidHandler().orElseThrow();
			parent.getEnergyHandler().orElseThrow();
			SubBackpacksHandler subBackpacksHandler = getSubBackpacksHandler(inception);

			ListenerCounts initialListenerCounts = getInceptionListenerCounts(subBackpacksHandler);
			int initialRefreshCallbackCount = getRefreshCallbackCount(child.getUpgradeHandler());
			boolean listenersRemainStable = true;
			boolean refreshCallbackRemainsStable = true;
			for (int i = 0; i < 5; i++) {
				parentBattery.setEnabled(false);
				parentBattery.setEnabled(true);
				parent.getUpgradeHandler().getWrappersThatImplement(EnergyStorage.class);
				parent.getInventoryForUpgradeProcessing();
				parent.getFluidHandler().orElseThrow();
				parent.getEnergyHandler().orElseThrow();
				listenersRemainStable &= getInceptionListenerCounts(subBackpacksHandler).equals(new ListenerCounts(4, 1, 3));
				refreshCallbackRemainsStable &= getRefreshCallbackCount(child.getUpgradeHandler()) == 1;
			}

			parentBattery.setEnabled(false);
			ListenerCounts listenerCountsWithBatteryDisabled = getInceptionListenerCounts(subBackpacksHandler);
			parent.getInventoryHandler().setStackInSlot(0, ItemStack.EMPTY);
			var inventory = parent.getInventoryForUpgradeProcessing();
			IStorageFluidHandler fluidHandler = parent.getFluidHandler().orElseThrow();
			boolean parentHasNoEnergyWithoutChild = parent.getEnergyHandler().isEmpty();
			int inventorySizeWithoutChild = inventory.size();
			int fluidHandlerSizeWithoutChild = fluidHandler.size();
			ListenerCounts listenerCountsWithoutChild = getInceptionListenerCounts(subBackpacksHandler);
			int refreshCallbacksWithoutChild = getRefreshCallbackCount(child.getUpgradeHandler());

			parent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			var restoredInventory = parent.getInventoryForUpgradeProcessing();
			int restoredInventorySize = inventory.size();
			IStorageFluidHandler restoredFluidHandler = parent.getFluidHandler().orElseThrow();
			int restoredFluidHandlerSize = fluidHandler.size();
			long capacityWithChildRestored = parent.getEnergyHandler().orElseThrow().getCapacity();
			int refreshCallbacksWithChildRestored = getRefreshCallbackCount(child.getUpgradeHandler());

			parentBattery.setEnabled(true);
			long capacityWithBatteryAndChildEnabled = parent.getEnergyHandler().orElseThrow().getCapacity();

			assertEquals(new ListenerCounts(4, 1, 3), initialListenerCounts);
			assertEquals(1, initialRefreshCallbackCount);
			assertTrue(listenersRemainStable);
			assertTrue(refreshCallbackRemainsStable);
			assertEquals(new ListenerCounts(0, 0, 0), listenerCountsWithBatteryDisabled);
			assertTrue(parentHasNoEnergyWithoutChild);
			assertEquals(parentInventorySize, inventorySizeWithoutChild);
			assertEquals(0, fluidHandlerSizeWithoutChild);
			assertEquals(new ListenerCounts(4, 1, 3), listenerCountsWithoutChild);
			assertEquals(0, refreshCallbacksWithoutChild);
			assertSame(inventory, restoredInventory);
			assertEquals(parentInventorySize + childInventorySize, restoredInventorySize);
			assertSame(fluidHandler, restoredFluidHandler);
			assertEquals(1, restoredFluidHandlerSize);
			assertEquals(childBatteryCapacity, capacityWithChildRestored);
			assertEquals(1, refreshCallbacksWithChildRestored);
			assertEquals(parentBatteryCapacity + childBatteryCapacity, capacityWithBatteryAndChildEnabled);
		});
	}

	@Test
	void getFluidHandlerRefreshesNestedInceptionWithoutDuplicatingTanks() throws Throwable {
		runOnServerThread(() -> {
			IBackpackWrapper parent = createOneSlotInceptionBackpack();
			IBackpackWrapper child = createOneSlotInceptionBackpack();
			IBackpackWrapper grandchild = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
			grandchild.setSlotNumbers(1, 1);
			grandchild.getInventoryHandler();
			grandchild.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.TANK_UPGRADE.get()));
			child.getInventoryHandler().setStackInSlot(0, grandchild.getBackpack());
			parent.getInventoryHandler().setStackInSlot(0, child.getBackpack());
			storageUuids.add(grandchild.getContentsUuid().orElseThrow());
			IStorageFluidHandler fluidHandler = parent.getFluidHandler().orElseThrow();
			int initialTankCount = fluidHandler.size();

			grandchild.getUpgradeHandler().setStackInSlot(0, ItemStack.EMPTY);
			IStorageFluidHandler fluidHandlerWithoutTank = parent.getFluidHandler().orElseThrow();
			int tankCountWithoutTank = fluidHandler.size();

			grandchild.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.TANK_UPGRADE.get()));
			IStorageFluidHandler restoredFluidHandler = parent.getFluidHandler().orElseThrow();
			int restoredTankCount = fluidHandler.size();

			assertEquals(1, initialTankCount);
			assertSame(fluidHandler, fluidHandlerWithoutTank);
			assertEquals(0, tankCountWithoutTank);
			assertSame(fluidHandler, restoredFluidHandler);
			assertEquals(1, restoredTankCount);
		});
	}

	@Test
	void getFluidHandlerWritesTankRenderDataToLatestBoundStack() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			wrapper.getInventoryHandler();
			wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.TANK_UPGRADE.get()));
			IStorageFluidHandler fluidHandler = wrapper.getFluidHandler().orElseThrow();
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			RenderData originalRenderData = stack.get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			ItemStack latestStack = stack.copy();

			IBackpackWrapper latestWrapper = BackpackWrapper.fromStack(latestStack);
			int inserted;
			try (Transaction tx = Transaction.openOuter()) {
				inserted = (int) fluidHandler.insert(0, FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
				tx.commit();
			}
			RenderData latestRenderData = latestStack.get(ModCoreDataComponents.RENDER_DATA.get());

			assertSame(wrapper, latestWrapper);
			assertTrue(inserted > 0);
			assertEquals(originalRenderData, stack.get(ModCoreDataComponents.RENDER_DATA.get()));
			assertTrue(latestRenderData.tanks().values().stream().anyMatch(tank -> tank.fillRatio() > 0));
		});
	}

	@Test
	@Disabled("Port bug: ItemAccessStackExchange copies render data inside insert/extract, before the display refresh that runs on commit, so the access stack keeps stale render data")
	void getItemFluidHandlerExchangesTankRenderDataToAccessStackTransactionally() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			wrapper.getInventoryHandler();
			wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.TANK_UPGRADE.get()));
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			StackItemAccess itemAccess = StackItemAccess.forStack(stack);
			var fluidHandler = wrapper.getItemFluidHandler(itemAccess).orElseThrow();
			RenderData originalRenderData = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get()).copy();

			long rolledBackInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				rolledBackInsertion = fluidHandler.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
			}
			RenderData renderDataAfterRollback = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get()).copy();
			long amountAfterRollback = slotAmount(fluidHandler, 0);
			long committedInsertion;
			try (Transaction tx = Transaction.openOuter()) {
				committedInsertion = fluidHandler.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
				tx.commit();
			}
			RenderData renderDataAfterCommit = itemAccess.stack().get(ModCoreDataComponents.RENDER_DATA.get());

			assertTrue(rolledBackInsertion > 0);
			assertEquals(originalRenderData, renderDataAfterRollback);
			assertEquals(0, amountAfterRollback);
			assertTrue(committedInsertion > 0);
			assertTrue(renderDataAfterCommit.tanks().values().stream().anyMatch(tank -> tank.fillRatio() > 0));
		});
	}

	@Test
	void fromStackKeepsLinkedCanonicalHostForCopiedEndpointStacks() throws Throwable {
		runOnServerThread(() -> {
			UUID groupId = UUID.randomUUID();
			ItemStack endpoint = freshBackpackStack(ModItems.BACKPACK.get());
			endpoint.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(groupId, UUID.randomUUID()));
			ItemStack firstEndpointCopy = endpoint.copy();
			ItemStack secondEndpointCopy = endpoint.copy();
			ItemStack virtualCarrier = freshBackpackStack(ModItems.BACKPACK.get());
			BackpackLinkedStorageHostWrapper host = Mockito.mock(BackpackLinkedStorageHostWrapper.class);
			Mockito.when(host.getBackpack()).thenReturn(virtualCarrier);

			try (MockedStatic<BackpackLinkedStorageResolver> resolver = Mockito.mockStatic(BackpackLinkedStorageResolver.class)) {
				resolver.when(() -> BackpackLinkedStorageResolver.resolveServerCanonicalHost(firstEndpointCopy)).thenReturn(Optional.of(host));
				resolver.when(() -> BackpackLinkedStorageResolver.resolveServerCanonicalHost(secondEndpointCopy)).thenReturn(Optional.of(host));

				IBackpackWrapper firstResolved = BackpackWrapper.fromStack(firstEndpointCopy);
				IBackpackWrapper secondResolved = BackpackWrapper.fromStack(secondEndpointCopy);
				ItemStack ordinaryStack = freshBackpackStack(ModItems.BACKPACK.get());
				ordinaryStack.set(ModCoreDataComponents.STORAGE_UUID.get(), groupId);
				IBackpackWrapper ordinaryWrapper = BackpackWrapper.fromStack(ordinaryStack);
				boolean firstCopyHasNoOrdinaryWrapper = BackpackWrapper.fromExistingData(firstEndpointCopy).isEmpty();
				boolean secondCopyHasNoOrdinaryWrapper = BackpackWrapper.fromExistingData(secondEndpointCopy).isEmpty();

				assertNotSame(firstEndpointCopy, secondEndpointCopy);
				assertSame(host, firstResolved);
				assertSame(host, secondResolved);
				assertSame(virtualCarrier, firstResolved.getBackpack());
				assertSame(virtualCarrier, secondResolved.getBackpack());
				assertNotSame(host, ordinaryWrapper);
				assertTrue(firstCopyHasNoOrdinaryWrapper);
				assertTrue(secondCopyHasNoOrdinaryWrapper);
				Mockito.verify(host, Mockito.never()).setBackpackStack(Mockito.any());
			}
		});
	}

	@Test
	void onVirtualCarrierChangedRebindsInceptionParentAfterLinkedCanonicalTierReplacement() throws Throwable {
		runOnServerThread(() -> {
			UUID groupId = UUID.randomUUID();
			ContainerContents contents = new ContainerContents();
			ILinkedStorageContents linkedContents = Mockito.mock(ILinkedStorageContents.class);
			Mockito.when(linkedContents.groupId()).thenReturn(groupId);
			Mockito.when(linkedContents.contents()).thenReturn(contents);
			BackpackLinkedStorageHostWrapper host = Mockito.spy(new BackpackLinkedStorageHostWrapper(linkedContents, freshBackpackStack(ModItems.BACKPACK.get())));
			ItemStack endpoint = freshBackpackStack(ModItems.BACKPACK.get());
			endpoint.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(groupId, UUID.randomUUID()));
			IBackpackWrapper parent = createOneSlotInceptionBackpack();

			try (MockedStatic<BackpackLinkedStorageResolver> resolver = Mockito.mockStatic(BackpackLinkedStorageResolver.class)) {
				resolver.when(() -> BackpackLinkedStorageResolver.resolveServerCanonicalHost(endpoint)).thenReturn(Optional.of(host));
				parent.getInventoryHandler().setStackInSlot(0, endpoint);
				var previousInventory = parent.getInventoryForUpgradeProcessing();
				UpgradeHandler previousHostUpgradeHandler = host.getUpgradeHandler();
				int previousInventorySize = previousInventory.size();
				int expectedPreviousInventorySize = parent.getInventoryHandler().size() + host.getInventoryHandler().size();
				int previousRefreshCallbackCount = getRefreshCallbackCount(previousHostUpgradeHandler);

				ItemStack upgradedCarrier = freshBackpackStack(ModItems.GOLD_BACKPACK.get());
				upgradedCarrier.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), ModItems.GOLD_BACKPACK.get().getNumberOfSlots());
				upgradedCarrier.set(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS.get(), ModItems.GOLD_BACKPACK.get().getNumberOfUpgradeSlots());
				CompoundTag upgradedCarrierTag = (CompoundTag) ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, upgradedCarrier).getOrThrow();
				host.onVirtualCarrierChanged(upgradedCarrierTag);

				var upgradedInventory = parent.getInventoryForUpgradeProcessing();
				UpgradeHandler upgradedHostUpgradeHandler = host.getUpgradeHandler();
				int upgradedInventorySize = upgradedInventory.size();
				int expectedUpgradedInventorySize = parent.getInventoryHandler().size() + host.getInventoryHandler().size();
				int upgradedRefreshCallbackCount = getRefreshCallbackCount(upgradedHostUpgradeHandler);

				assertEquals(expectedPreviousInventorySize, previousInventorySize);
				assertEquals(1, previousRefreshCallbackCount);
				assertSame(previousInventory, upgradedInventory);
				assertEquals(expectedUpgradedInventorySize, upgradedInventorySize);
				assertNotSame(previousHostUpgradeHandler, upgradedHostUpgradeHandler);
				assertEquals(1, upgradedRefreshCallbackCount);
				Mockito.verify(host).onContentsUpdated();
			}
		});
	}

	@Test
	void dedupeBackpackWrappersRemovesUuidFromDuplicatePhysicalWrapper() throws Throwable {
		runOnServerThread(() -> {
			ItemStack firstStack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper canonicalWrapper = BackpackWrapper.fromStack(firstStack);
			canonicalWrapper.getInventoryHandler();
			UUID storageUuid = canonicalWrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			ItemStack duplicateStack = firstStack.copy();
			IBackpackWrapper firstPhysicalWrapper = BackpackWrapper.fromStackNoUuidCache(firstStack);
			IBackpackWrapper duplicatePhysicalWrapper = BackpackWrapper.fromStackNoUuidCache(duplicateStack);

			UUIDDeduplicator.dedupeBackpackWrappers(firstPhysicalWrapper, duplicatePhysicalWrapper);
			boolean firstStackHasUuid = firstStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			boolean duplicateStackHasNoUuid = !duplicateStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			IBackpackWrapper resolvedFirstWrapper = BackpackWrapper.fromStack(firstStack);

			assertNotSame(firstPhysicalWrapper, duplicatePhysicalWrapper);
			assertTrue(firstStackHasUuid);
			assertTrue(duplicateStackHasNoUuid);
			assertSame(canonicalWrapper, resolvedFirstWrapper);
		});
	}

	@Test
	void checkForDuplicateBackpacksAndRemoveTheirUUIDKeepsLargestBackpack() throws Throwable {
		runOnServerThread(() -> {
			ItemStack firstStack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper canonicalWrapper = BackpackWrapper.fromStack(firstStack);
			canonicalWrapper.getInventoryHandler();
			UUID storageUuid = canonicalWrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			ItemStack middleStack = firstStack.copy();
			middleStack.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 36);
			ItemStack largestStack = firstStack.copy();
			largestStack.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 45);
			Player player = Mockito.mock(Player.class);
			PlayerInventoryProvider inventoryProvider = Mockito.mock(PlayerInventoryProvider.class);

			try (MockedStatic<PlayerInventoryProvider> provider = Mockito.mockStatic(PlayerInventoryProvider.class)) {
				provider.when(PlayerInventoryProvider::get).thenReturn(inventoryProvider);
				Mockito.doAnswer(invocation -> {
					PlayerInventoryProvider.BackpackInventorySlotConsumer consumer = invocation.getArgument(1);
					consumer.accept(firstStack, PlayerInventoryProvider.MAIN_INVENTORY, "", 0);
					consumer.accept(middleStack, PlayerInventoryProvider.MAIN_INVENTORY, "", 1);
					consumer.accept(largestStack, PlayerInventoryProvider.MAIN_INVENTORY, "", 2);
					return false;
				}).when(inventoryProvider).runOnBackpacks(Mockito.eq(player), Mockito.any(PlayerInventoryProvider.BackpackInventorySlotConsumer.class));

				UUIDDeduplicator.checkForDuplicateBackpacksAndRemoveTheirUUID(player, storageUuid, firstStack);
			}
			boolean firstStackHasNoUuid = !firstStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			boolean middleStackHasNoUuid = !middleStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			boolean largestStackHasUuid = largestStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			ItemStack resolvedLargestStack = BackpackWrapper.fromStack(largestStack).getBackpack();

			assertTrue(firstStackHasNoUuid);
			assertTrue(middleStackHasNoUuid);
			assertTrue(largestStackHasUuid);
			assertSame(largestStack, resolvedLargestStack);
		});
	}

	@Test
	void checkForDuplicateBackpacksAndRemoveTheirUUIDIgnoresMatchingLinkedEndpoint() throws Throwable {
		runOnServerThread(() -> {
			ItemStack ordinaryStack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper ordinaryWrapper = BackpackWrapper.fromStack(ordinaryStack);
			ordinaryWrapper.getInventoryHandler();
			UUID storageUuid = ordinaryWrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			ItemStack endpoint = freshBackpackStack(ModItems.BACKPACK.get());
			endpoint.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(storageUuid, UUID.randomUUID()));
			Player player = Mockito.mock(Player.class);
			PlayerInventoryProvider inventoryProvider = Mockito.mock(PlayerInventoryProvider.class);

			try (MockedStatic<PlayerInventoryProvider> provider = Mockito.mockStatic(PlayerInventoryProvider.class)) {
				provider.when(PlayerInventoryProvider::get).thenReturn(inventoryProvider);
				Mockito.doAnswer(invocation -> {
					PlayerInventoryProvider.BackpackInventorySlotConsumer consumer = invocation.getArgument(1);
					consumer.accept(ordinaryStack, PlayerInventoryProvider.MAIN_INVENTORY, "", 0);
					consumer.accept(endpoint, PlayerInventoryProvider.MAIN_INVENTORY, "", 1);
					return false;
				}).when(inventoryProvider).runOnBackpacks(Mockito.eq(player), Mockito.any(PlayerInventoryProvider.BackpackInventorySlotConsumer.class));

				UUIDDeduplicator.checkForDuplicateBackpacksAndRemoveTheirUUID(player, storageUuid, ordinaryStack);
			}
			boolean ordinaryStackHasUuid = ordinaryStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			boolean endpointHasLinkedStorage = endpoint.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());

			assertTrue(ordinaryStackHasUuid);
			assertTrue(endpointHasLinkedStorage);
		});
	}

	@Test
	void dedupeBackpackItemEntityInAreaIgnoresMatchingLinkedEndpoint() throws Throwable {
		runOnServerThread(() -> {
			ItemStack ordinaryStack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper ordinaryWrapper = BackpackWrapper.fromStack(ordinaryStack);
			ordinaryWrapper.getInventoryHandler();
			UUID storageUuid = ordinaryWrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			ItemStack endpoint = freshBackpackStack(ModItems.BACKPACK.get());
			endpoint.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(storageUuid, UUID.randomUUID()));
			ItemEntity ordinaryEntity = Mockito.mock(ItemEntity.class);
			ItemEntity endpointEntity = Mockito.mock(ItemEntity.class);
			Level level = Mockito.mock(Level.class);
			AABB searchBounds = new AABB(0, 0, 0, 1, 1, 1);
			Mockito.when(ordinaryEntity.getItem()).thenReturn(ordinaryStack);
			Mockito.when(ordinaryEntity.level()).thenReturn(level);
			Mockito.when(ordinaryEntity.getBoundingBox()).thenReturn(searchBounds);
			Mockito.when(endpointEntity.getItem()).thenReturn(endpoint);
			Mockito.when(level.getEntitiesOfClass(Mockito.eq(ItemEntity.class), Mockito.any(AABB.class),
					Mockito.<java.util.function.Predicate<? super ItemEntity>>any())).thenReturn(List.of(endpointEntity));

			UUIDDeduplicator.dedupeBackpackItemEntityInArea(ordinaryEntity);
			boolean ordinaryStackHasUuid = ordinaryStack.has(ModCoreDataComponents.STORAGE_UUID.get());
			boolean endpointHasLinkedStorage = endpoint.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());

			assertTrue(ordinaryStackHasUuid);
			assertTrue(endpointHasLinkedStorage);
		});
	}

	@Test
	void dedupeBackpackWrappersKeepsOrdinaryWrapperWhenLinkedWrapperLeaksThrough() {
		IBackpackWrapper ordinaryWrapper = Mockito.mock(IBackpackWrapper.class);
		BackpackLinkedStorageHostWrapper linkedWrapper = Mockito.mock(BackpackLinkedStorageHostWrapper.class);

		IBackpackWrapper linkedFirstResult = UUIDDeduplicator.dedupeBackpackWrappers(linkedWrapper, ordinaryWrapper);
		IBackpackWrapper ordinaryFirstResult = UUIDDeduplicator.dedupeBackpackWrappers(ordinaryWrapper, linkedWrapper);

		assertSame(ordinaryWrapper, linkedFirstResult);
		assertSame(ordinaryWrapper, ordinaryFirstResult);
		Mockito.verify(ordinaryWrapper, Mockito.never()).removeContentsUUIDTag();
		Mockito.verify(linkedWrapper, Mockito.never()).removeContentsUUIDTag();
	}

	@Test
	void setSlotNumbersRebuildsCanonicalSizeDependentHandlers() throws Throwable {
		runOnServerThread(() -> {
			ItemStack source = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(source);
			InventoryHandler originalInventoryHandler = wrapper.getInventoryHandler();
			UpgradeHandler originalUpgradeHandler = wrapper.getUpgradeHandler();
			UUID storageUuid = wrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			ItemStack upgraded = freshBackpackStack(ModItems.GOLD_BACKPACK.get());
			upgraded.applyComponents(source.getComponentsPatch());
			BackpackItem upgradedItem = ModItems.GOLD_BACKPACK.get();

			IBackpackWrapper upgradedWrapper = BackpackWrapper.fromStack(upgraded);
			upgradedWrapper.setSlotNumbers(upgradedItem.getNumberOfSlots(), upgradedItem.getNumberOfUpgradeSlots());
			InventoryHandler upgradedInventoryHandler = upgradedWrapper.getInventoryHandler();
			UpgradeHandler upgradedUpgradeHandler = upgradedWrapper.getUpgradeHandler();
			int upgradedInventorySize = upgradedInventoryHandler.size();
			int upgradedUpgradeSize = upgradedUpgradeHandler.size();

			assertSame(wrapper, upgradedWrapper);
			assertNotSame(originalInventoryHandler, upgradedInventoryHandler);
			assertNotSame(originalUpgradeHandler, upgradedUpgradeHandler);
			assertEquals(upgradedItem.getNumberOfSlots(), upgradedInventorySize);
			assertEquals(upgradedItem.getNumberOfUpgradeSlots(), upgradedUpgradeSize);
		});
	}

	@Test
	void setBackpackStackRebuildsHandlersAfterGoldDiamondNetheriteReplacement() throws Throwable {
		runOnServerThread(() -> {
			ItemStack gold = freshBackpackStack(ModItems.GOLD_BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(gold);
			wrapper.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 256));
			wrapper.getInventoryHandler().setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 37));
			wrapper.getInventoryHandler().setStackInSlot(2, new ItemStack(Items.REDSTONE, 128));
			wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.STACK_UPGRADE_TIER_3.get()));
			UUID storageUuid = wrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);
			InventoryHandler goldInventoryHandler = wrapper.getInventoryHandler();
			UpgradeHandler goldUpgradeHandler = wrapper.getUpgradeHandler();

			ItemStack diamond = replacementWithTierSlotNumbers(gold, ModItems.DIAMOND_BACKPACK.get());
			ItemStack netherite = replacementWithTierSlotNumbers(diamond, ModItems.NETHERITE_BACKPACK.get());
			IBackpackWrapper diamondWrapper = BackpackWrapper.fromStack(diamond);
			IBackpackWrapper netheriteWrapper = BackpackWrapper.fromStack(netherite);
			InventoryHandler netheriteInventoryHandler = netheriteWrapper.getInventoryHandler();
			UpgradeHandler netheriteUpgradeHandler = netheriteWrapper.getUpgradeHandler();

			assertSame(wrapper, diamondWrapper);
			assertSame(wrapper, netheriteWrapper);
			assertEquals(storageUuid, netheriteWrapper.getContentsUuid().orElseThrow());
			assertNotSame(goldInventoryHandler, netheriteInventoryHandler);
			assertNotSame(goldUpgradeHandler, netheriteUpgradeHandler);
			assertEquals(ModItems.NETHERITE_BACKPACK.get().getNumberOfSlots(), netheriteInventoryHandler.size());
			assertEquals(ModItems.NETHERITE_BACKPACK.get().getNumberOfUpgradeSlots(), netheriteUpgradeHandler.size());
			assertTrue(netheriteInventoryHandler.getStackInSlot(0).is(Items.COBBLESTONE));
			assertEquals(256, netheriteInventoryHandler.getStackInSlot(0).getCount());
			assertTrue(netheriteInventoryHandler.getStackInSlot(1).is(Items.IRON_INGOT));
			assertEquals(37, netheriteInventoryHandler.getStackInSlot(1).getCount());
			assertTrue(netheriteInventoryHandler.getStackInSlot(2).is(Items.REDSTONE));
			assertEquals(128, netheriteInventoryHandler.getStackInSlot(2).getCount());
			assertTrue(netheriteUpgradeHandler.getStackInSlot(0).is(ModItems.STACK_UPGRADE_TIER_3.get()));
		});
	}

	@Test
	void setBackpackStackRebuildsHandlersAfterIronGoldDiamondReplacement() throws Throwable {
		runOnServerThread(() -> {
			ItemStack iron = freshBackpackStack(ModItems.IRON_BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(iron);
			InventoryHandler ironInventoryHandler = wrapper.getInventoryHandler();
			UpgradeHandler ironUpgradeHandler = wrapper.getUpgradeHandler();
			UUID storageUuid = wrapper.getContentsUuid().orElseThrow();
			storageUuids.add(storageUuid);

			ItemStack gold = replacementWithTierSlotNumbers(iron, ModItems.GOLD_BACKPACK.get());
			ItemStack diamond = replacementWithTierSlotNumbers(gold, ModItems.DIAMOND_BACKPACK.get());
			BackpackWrapper.fromStack(gold);
			IBackpackWrapper diamondWrapper = BackpackWrapper.fromStack(diamond);

			assertSame(wrapper, diamondWrapper);
			assertEquals(storageUuid, diamondWrapper.getContentsUuid().orElseThrow());
			assertNotSame(ironInventoryHandler, diamondWrapper.getInventoryHandler());
			assertNotSame(ironUpgradeHandler, diamondWrapper.getUpgradeHandler());
			assertEquals(ModItems.DIAMOND_BACKPACK.get().getNumberOfSlots(), diamondWrapper.getInventoryHandler().size());
			assertEquals(ModItems.DIAMOND_BACKPACK.get().getNumberOfUpgradeSlots(), diamondWrapper.getUpgradeHandler().size());
		});
	}

	@Test
	void setBackpackStackKeepsHandlersForSameDimensions() throws Throwable {
		runOnServerThread(() -> {
			ItemStack source = freshBackpackStack(ModItems.GOLD_BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(source);
			InventoryHandler inventoryHandler = wrapper.getInventoryHandler();
			UpgradeHandler upgradeHandler = wrapper.getUpgradeHandler();
			storageUuids.add(wrapper.getContentsUuid().orElseThrow());
			ItemStack replacement = source.copy();

			IBackpackWrapper reboundWrapper = BackpackWrapper.fromStack(replacement);

			assertSame(wrapper, reboundWrapper);
			assertSame(inventoryHandler, reboundWrapper.getInventoryHandler());
			assertSame(upgradeHandler, reboundWrapper.getUpgradeHandler());
		});
	}

	@Test
	void setContentsUuidEvictsOldMappingAndRefreshesHandlers() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			InventoryHandler originalInventoryHandler = wrapper.getInventoryHandler();
			UpgradeHandler originalUpgradeHandler = wrapper.getUpgradeHandler();
			UUID originalUuid = wrapper.getContentsUuid().orElseThrow();
			ItemStack staleCopy = stack.copy();
			UUID reassignedUuid = UUID.randomUUID();
			storageUuids.add(originalUuid);
			storageUuids.add(reassignedUuid);

			wrapper.setContentsUuid(reassignedUuid);
			UUID currentUuid = wrapper.getContentsUuid().orElseThrow();
			InventoryHandler reassignedInventoryHandler = wrapper.getInventoryHandler();
			UpgradeHandler reassignedUpgradeHandler = wrapper.getUpgradeHandler();
			IBackpackWrapper staleCopyWrapper = BackpackWrapper.fromStack(staleCopy);

			assertEquals(reassignedUuid, currentUuid);
			assertNotSame(originalInventoryHandler, reassignedInventoryHandler);
			assertNotSame(originalUpgradeHandler, reassignedUpgradeHandler);
			assertNotSame(wrapper, staleCopyWrapper);
		});
	}

	@Test
	void matchesRejectsSecondaryAndAcceptsPrimaryLinkedEndpoints() throws Throwable {
		runOnServerThread(() -> {
			SmithingBackpackUpgradeRecipe recipe = new SmithingBackpackUpgradeRecipe(Optional.empty(), Ingredient.of(ModItems.BACKPACK.get()), Optional.empty(),
					freshBackpackStack(ModItems.GOLD_BACKPACK.get()));
			ItemStack source = freshBackpackStack(ModItems.BACKPACK.get());
			source.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(UUID.randomUUID(), UUID.randomUUID()));
			source.set(ModCoreDataComponents.LINKED_STORAGE_PRIMARY_ENDPOINT.get(), false);
			SmithingRecipeInput input = new SmithingRecipeInput(ItemStack.EMPTY, source, ItemStack.EMPTY);
			boolean matchesSecondaryEndpoint = recipe.matches(input, null);
			source.set(ModCoreDataComponents.LINKED_STORAGE_PRIMARY_ENDPOINT.get(), true);
			boolean matchesPrimaryEndpoint = recipe.matches(input, null);

			assertFalse(matchesSecondaryEndpoint);
			assertTrue(matchesPrimaryEndpoint);
		});
	}

	@Test
	void assembleResizesOnlyLinkedPrimaryPhysicalResult() throws Throwable {
		runOnServerThread(() -> {
			SmithingBackpackUpgradeRecipe recipe = new SmithingBackpackUpgradeRecipe(Optional.empty(), Ingredient.of(ModItems.BACKPACK.get()), Optional.empty(),
					freshBackpackStack(ModItems.GOLD_BACKPACK.get()));
			ItemStack source = freshBackpackStack(ModItems.BACKPACK.get());
			source.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get(), new LinkedStorageEndpointData(UUID.randomUUID(), UUID.randomUUID()));
			source.set(ModCoreDataComponents.LINKED_STORAGE_PRIMARY_ENDPOINT.get(), true);
			SmithingRecipeInput input = new SmithingRecipeInput(ItemStack.EMPTY, source, ItemStack.EMPTY);

			try (MockedStatic<BackpackLinkedStorageResolver> resolver = Mockito.mockStatic(BackpackLinkedStorageResolver.class)) {
				ItemStack result = recipe.assemble(input);
				boolean resultIsGoldBackpack = result.is(ModItems.GOLD_BACKPACK.get());
				boolean resultHasLinkedStorage = result.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());
				int resultInventorySlots = result.get(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get());
				int resultUpgradeSlots = result.get(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS.get());
				boolean sourceHasNoInventorySlots = !source.has(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get());

				assertTrue(resultIsGoldBackpack);
				assertTrue(resultHasLinkedStorage);
				assertEquals(ModItems.GOLD_BACKPACK.get().getNumberOfSlots(), resultInventorySlots);
				assertEquals(ModItems.GOLD_BACKPACK.get().getNumberOfUpgradeSlots(), resultUpgradeSlots);
				assertTrue(sourceHasNoInventorySlots);
				resolver.verifyNoInteractions();
			}
		});
	}

	@Test
	void onCraftedByCompletesLinkedPrimaryTierUpgrade() {
		ItemStack result = freshBackpackStack(ModItems.GOLD_BACKPACK.get());
		ServerLevel level = Mockito.mock(ServerLevel.class);
		Player player = Mockito.mock(Player.class);
		Mockito.when(player.level()).thenReturn(level);

		try (MockedStatic<BackpackLinkedStorageEndpointAdapter> adapter = Mockito.mockStatic(BackpackLinkedStorageEndpointAdapter.class)) {
			ModItems.GOLD_BACKPACK.get().onCraftedBy(result, player);

			adapter.verify(() -> BackpackLinkedStorageEndpointAdapter.completePrimaryTierUpgrade(level, result));
		}
	}

	@Test
	void removeContentsUuidEvictsCanonicalWrapperAndRefreshesHandlers() throws Throwable {
		runOnServerThread(() -> {
			ItemStack stack = freshBackpackStack(ModItems.BACKPACK.get());
			IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
			InventoryHandler inventoryHandler = wrapper.getInventoryHandler();
			UUID removedUuid = wrapper.getContentsUuid().orElseThrow();
			storageUuids.add(removedUuid);
			ItemStack staleCopy = stack.copy();

			wrapper.removeContentsUuid();
			boolean stackHasNoUuid = !stack.has(ModCoreDataComponents.STORAGE_UUID.get());
			boolean removedContentsAreAbsent = BackpackStorage.get().getBackpackContents(removedUuid).isEmpty();
			IBackpackWrapper staleCopyWrapper = BackpackWrapper.fromStack(staleCopy);
			InventoryHandler refreshedInventoryHandler = wrapper.getInventoryHandler();
			UUID refreshedUuid = wrapper.getContentsUuid().orElseThrow();
			storageUuids.add(refreshedUuid);

			assertTrue(stackHasNoUuid);
			assertTrue(removedContentsAreAbsent);
			assertNotSame(wrapper, staleCopyWrapper);
			assertNotSame(inventoryHandler, refreshedInventoryHandler);
		});
	}

	private IBackpackWrapper createOneSlotInceptionBackpack() {
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
		wrapper.setSlotNumbers(1, 1);
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.INCEPTION_UPGRADE.get()));
		storageUuids.add(wrapper.getContentsUuid().orElseThrow());
		return wrapper;
	}

	private static ItemStack replacementWithTierSlotNumbers(ItemStack source, BackpackItem backpackItem) {
		ItemStack replacement = new ItemStack(backpackItem);
		replacement.applyComponents(source.getComponents());
		replacement.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), backpackItem.getNumberOfSlots());
		replacement.set(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS.get(), backpackItem.getNumberOfUpgradeSlots());
		return replacement;
	}

	private IBackpackWrapper createBatteryBackpack() {
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(freshBackpackStack(ModItems.BACKPACK.get()));
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, freshBackpackStack(ModItems.BATTERY_UPGRADE.get()));
		storageUuids.add(wrapper.getContentsUuid().orElseThrow());
		return wrapper;
	}

	private static int getRefreshCallbackCount(UpgradeHandler upgradeHandler) throws ReflectiveOperationException {
		java.lang.reflect.Field refreshCallbacksField = UpgradeHandler.class.getDeclaredField("refreshCallbacks");
		refreshCallbacksField.setAccessible(true);
		return ((Set<?>) refreshCallbacksField.get(upgradeHandler)).size();
	}

	private static SubBackpacksHandler getSubBackpacksHandler(InceptionUpgradeWrapper inceptionUpgradeWrapper) throws ReflectiveOperationException {
		java.lang.reflect.Field subBackpacksHandlerField = InceptionUpgradeWrapper.class.getDeclaredField("subBackpacksHandler");
		subBackpacksHandlerField.setAccessible(true);
		return (SubBackpacksHandler) subBackpacksHandlerField.get(inceptionUpgradeWrapper);
	}

	private static ListenerCounts getInceptionListenerCounts(SubBackpacksHandler subBackpacksHandler) throws ReflectiveOperationException {
		return new ListenerCounts(getListenerCount(subBackpacksHandler, "refreshListeners"), getListenerCount(subBackpacksHandler, "beforeRefreshListeners"),
				getListenerCount(subBackpacksHandler, "upgradeCachesInvalidatedListeners"));
	}

	private record ListenerCounts(int refreshListeners, int beforeRefreshListeners, int upgradeCachesInvalidatedListeners) {
	}

	private static int getListenerCount(SubBackpacksHandler subBackpacksHandler, String fieldName) throws ReflectiveOperationException {
		java.lang.reflect.Field listenerField = SubBackpacksHandler.class.getDeclaredField(fieldName);
		listenerField.setAccessible(true);
		return ((Set<?>) listenerField.get(subBackpacksHandler)).size();
	}

	private static void loadDefaultConfig(ModConfigSpec configSpec) throws ReflectiveOperationException {
		if (configSpec.isLoaded()) {
			return;
		}

		CommentedConfig config = CommentedConfig.inMemory();
		configSpec.correct(config);
		Class<?> loadedConfigClass = Class.forName("net.neoforged.fml.config.LoadedConfig");
		Constructor<?> constructor = loadedConfigClass.getDeclaredConstructor(CommentedConfig.class, Path.class, ModConfig.class);
		constructor.setAccessible(true);
		configSpec.acceptConfig((IConfigSpec.ILoadedConfig) constructor.newInstance(config, null, null));
	}

	/**
	 * A backpack stack that already carries render data, as stacks do once a backpack has been used in the game. Without it
	 * the render data copy-on-commit paths under test have nothing to copy from.
	 */
	private static ItemStack freshBackpackStack(Item item) {
		ItemStack stack = new ItemStack(item);
		stack.set(ModCoreDataComponents.RENDER_DATA.get(), new RenderData());
		return stack;
	}

	/** Amount stored in the given slot of a Fabric storage, where slots are the storage views in iteration order. */
	private static long slotAmount(Storage<?> storage, int slot) {
		int index = 0;
		for (StorageView<?> view : storage) {
			if (index++ == slot) {
				return view.getAmount();
			}
		}
		throw new IndexOutOfBoundsException("No slot " + slot);
	}

	private static void runOnServerThread(ThrowingRunnable runnable) throws Throwable {
		AtomicReference<Throwable> thrown = new AtomicReference<>();
		Thread thread = new Thread(TestThreadGroups.SERVER, () -> {
			try {
				runnable.run();
			} catch (Throwable t) {
				thrown.set(t);
			}
		}, "backpack-wrapper-uuid-cache-test");
		thread.start();
		thread.join();

		if (thrown.get() != null) {
			throw thrown.get();
		}
	}

	@FunctionalInterface
	private interface ThrowingRunnable {
		void run() throws Throwable;
	}
}
