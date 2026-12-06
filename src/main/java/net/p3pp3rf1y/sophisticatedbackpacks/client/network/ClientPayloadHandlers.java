package net.p3pp3rf1y.sophisticatedbackpacks.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.client.render.MobCatcherCaptureEffectRenderer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackAdditionalContentsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackContentsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackSettingsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.MobCatcherCaptureEffectPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.SyncClientInfoPayload;
import net.p3pp3rf1y.sophisticatedcore.client.render.ClientStorageContentsTooltipBase;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;

import java.util.Optional;
import java.util.UUID;

/** Client-only handlers for clientbound payloads. */
public final class ClientPayloadHandlers {
	private ClientPayloadHandlers() {
	}

	public static void onBackpackContents(BackpackContentsPayload payload, ClientPlayNetworking.Context context) {
		if (payload.backpackContents() == null) {
			return;
		}

		BackpackStorage.get().setBackpackContents(payload.backpackUuid(), payload.backpackContents());
		ClientStorageContentsTooltipBase.refreshContents();
	}

	public static void onBackpackAdditionalContents(BackpackAdditionalContentsPayload payload, ClientPlayNetworking.Context context) {
		BackpackStorage.get().setAdditionalBackpackContents(payload.backpackUuid(), payload.additionalContents());
		ClientStorageContentsTooltipBase.refreshContents();
	}

	public static void onBackpackSettings(BackpackSettingsPayload payload, ClientPlayNetworking.Context context) {
		if (payload.settingsData() == null) {
			return;
		}

		BackpackStorage backpackStorage = BackpackStorage.get();
		ContainerContents contents = backpackStorage.getOrCreateBackpackContents(payload.backpackUuid());
		backpackStorage.setBackpackContents(payload.backpackUuid(),
				new ContainerContents(contents.inventory(), contents.partitioner(), contents.upgrades(), payload.settingsData()));
		ClientStorageContentsTooltipBase.refreshContents();
	}

	public static void onMobCatcherCaptureEffect(MobCatcherCaptureEffectPayload payload, ClientPlayNetworking.Context context) {
		MobCatcherCaptureEffectRenderer.addEffect(payload.entityType(), payload.entityNbt(), payload.position(), payload.collapsePosition(), payload.yRot(),
				payload.xRot());
	}

	public static void onSyncClientInfo(SyncClientInfoPayload payload, ClientPlayNetworking.Context context) {
		Player player = context.player();
		if (payload.data() == null || !(player.containerMenu instanceof BackpackContainer backpackContainer)) {
			return;
		}
		if (!backpackContainer.canApplyClientInfo(payload.slotIndex())) {
			return;
		}
		if (payload.slotIndex() >= player.getInventory().getNonEquipmentItems().size()) {
			return;
		}
		Optional<UUID> menuUuid = backpackContainer.getStorageWrapper().getContentsUuid();
		// Let the menu detect the layout change before updating its potentially shared backpack stack.
		backpackContainer.syncClientInfo(payload.data(), payload.columnsTaken(), payload.inventorySlots(), payload.upgradeSlots());
		if (payload.slotIndex() >= 0) {
			ItemStack backpack = player.getInventory().getItem(payload.slotIndex());
			IBackpackWrapper backpackWrapper = new BackpackWrapper(backpack);
			backpack.set(ModCoreDataComponents.RENDER_DATA.get(), payload.data().copy());
			backpackWrapper.setColumnsTaken(payload.columnsTaken(), false);
			Optional<UUID> heldUuid = backpackWrapper.getContentsUuid();
			UUID contentsUuid = payload.contentsUuid();
			if (contentsUuid != null) {
				if (!contentsUuid.equals(heldUuid.orElse(null))) {
					heldUuid.ifPresent(uuid -> StorageWrapperRepository.invalidateStorageWrapperContents(uuid, backpackWrapper));
					backpack.set(ModCoreDataComponents.STORAGE_UUID.get(), contentsUuid);
					StorageWrapperRepository.migrateToUuid(backpackWrapper, backpack, contentsUuid);
					backpackWrapper.onContentsUpdated();
				}
			} else if (heldUuid.isPresent() && !heldUuid.equals(menuUuid)) {
				StorageWrapperRepository.invalidateStorageWrapperContents(heldUuid.get(), backpackWrapper);
			}
		}
	}
}
