package net.p3pp3rf1y.sophisticatedbackpacks.backpack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.p3pp3rf1y.sophisticatedbackpacks.network.RequestBackpackInventoryContentsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.ClientLinkedStorageContents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointRole;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.RequestLinkedStorageContentsPayload;
import net.p3pp3rf1y.sophisticatedcore.network.ItemStackReference;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public class BackpackItemClient {
	@Nullable
	public static TooltipComponent getTooltipImage(ItemStack stack) {
		Minecraft mc = Minecraft.getInstance();
		Optional<LinkedStorageEndpointRole> linkedStorageRole = BackpackItem.getLinkedStorageEndpointRole(stack);
		if (linkedStorageRole.isPresent() && !mc.hasShiftDown() && (mc.player == null || mc.player.containerMenu.getCarried().isEmpty())) {
			LinkedStorageEndpointData endpoint = stack.get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get());
			if (mc.level != null && ClientLinkedStorageContents.getGroupName(endpoint.groupId()).isEmpty()
					&& ClientLinkedStorageContents.shouldRequestSnapshot(endpoint.groupId(), mc.level.getGameTime())) {
				sendContentsRequest(stack, endpoint.groupId());
			}
			return new BackpackItem.LinkedStorageTooltip(linkedStorageRole.get(), endpoint.groupId());
		}
		if (mc.hasShiftDown() || (mc.player != null && !mc.player.containerMenu.getCarried().isEmpty())) {
			return new BackpackItem.BackpackContentsTooltip(stack);
		}
		return null;
	}

	public static boolean isPaused() {
		return Minecraft.getInstance().isPaused();
	}

	public static boolean hasShiftDown() {
		return Minecraft.getInstance().hasShiftDown();
	}

	public static boolean isCreativeScreenMenu(AbstractContainerMenu menu) {
		return menu instanceof CreativeModeInventoryScreen.ItemPickerMenu;
	}

	public static void sendContentsRequest(ItemStack backpack, UUID uuid) {
		Player player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		Consumer<ItemStackReference> sendRequest = reference -> {
			if (backpack.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT.get())) {
				ClientPlayNetworking.send(new RequestLinkedStorageContentsPayload(uuid, ClientLinkedStorageContents.getRevision(uuid).orElse(-1L), reference));
			} else {
				ClientPlayNetworking.send(new RequestBackpackInventoryContentsPayload(uuid, reference));
			}
		};
		ItemStackReference.find(player, backpack).ifPresentOrElse(sendRequest,
				() -> PlayerInventoryProvider.get().runOnBackpacks(player, (stack, handlerName, identifier, slot) -> {
					if (!ItemStack.isSameItemSameComponents(stack, backpack)) {
						return false;
					}
					sendRequest.accept(new ItemStackReference(ItemStackReference.EQUIPMENT_HANDLER, slot, handlerName, identifier));
					return true;
				}));
	}
}
