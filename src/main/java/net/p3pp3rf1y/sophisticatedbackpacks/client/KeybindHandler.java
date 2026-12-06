package net.p3pp3rf1y.sophisticatedbackpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.network.*;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.util.CapabilityHelper;

import java.util.Map;
import java.util.Optional;


public class KeybindHandler {
	private KeybindHandler() {
	}

	private static final int KEY_B = 66;
	private static final int KEY_C = 67;
	private static final int KEY_Z = 90;
	private static final int KEY_X = 88;
	private static final int KEY_UNKNOWN = -1;
	private static final int CHEST_SLOT_INDEX = 38;
	private static final int OFFHAND_SLOT_INDEX = 40;
	private static final KeyMapping.Category SOPHISTICATEDBACKPACKS_CATEGORY = new KeyMapping.Category(SophisticatedBackpacks.getIdentifier("main"));
	public static final KeyMapping BACKPACK_TOGGLE_UPGRADE_5 = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("toggle_upgrade_5"),
			InputConstants.Type.KEYSYM, KEY_UNKNOWN, SOPHISTICATEDBACKPACKS_CATEGORY);
	public static final KeyMapping BACKPACK_TOGGLE_UPGRADE_4 = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("toggle_upgrade_4"),
			InputConstants.Type.KEYSYM, KEY_UNKNOWN, SOPHISTICATEDBACKPACKS_CATEGORY);
	public static final KeyMapping BACKPACK_TOGGLE_UPGRADE_3 = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("toggle_upgrade_3"),
			InputConstants.Type.KEYSYM, KEY_UNKNOWN, SOPHISTICATEDBACKPACKS_CATEGORY);
	// TODO(port): NeoForge KeyModifier.ALT default (ALT+X / ALT+Z) is not supported by Fabric KeyMapping; defaults are unbound
	public static final KeyMapping BACKPACK_TOGGLE_UPGRADE_2 = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("toggle_upgrade_2"),
			InputConstants.Type.KEYSYM, KEY_UNKNOWN, SOPHISTICATEDBACKPACKS_CATEGORY);
	public static final KeyMapping BACKPACK_TOGGLE_UPGRADE_1 = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("toggle_upgrade_1"),
			InputConstants.Type.KEYSYM, KEY_UNKNOWN, SOPHISTICATEDBACKPACKS_CATEGORY);

	public static final Map<Integer, KeyMapping> UPGRADE_SLOT_TOGGLE_KEYBINDS = Map.of(0, BACKPACK_TOGGLE_UPGRADE_1, 1, BACKPACK_TOGGLE_UPGRADE_2, 2,
			BACKPACK_TOGGLE_UPGRADE_3, 3, BACKPACK_TOGGLE_UPGRADE_4, 4, BACKPACK_TOGGLE_UPGRADE_5);
	public static final KeyMapping TOOL_SWAP_KEYBIND = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("tool_swap"), InputConstants.Type.KEYSYM, KEY_UNKNOWN, SOPHISTICATEDBACKPACKS_CATEGORY);
	public static final KeyMapping INVENTORY_INTERACTION_KEYBIND = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("inventory_interaction"),
			InputConstants.Type.KEYSYM, KEY_C, SOPHISTICATEDBACKPACKS_CATEGORY);
	public static final KeyMapping BACKPACK_OPEN_KEYBIND = new KeyMapping(BackpackTranslationHelper.INSTANCE.translKeybind("open_backpack"),
			InputConstants.Type.KEYSYM, KEY_B, SOPHISTICATEDBACKPACKS_CATEGORY);

	// TODO(port): NeoForge KeyConflictContext is not ported; guiActive checks replace it (open keybind: active in game and in container screens, others in game only)
	private static boolean isGuiActive() {
		return Minecraft.getInstance().gui.screen() != null;
	}

	public static boolean isBackpackOpenActiveAndMatches(InputConstants.Key key) {
		return (!isGuiActive() || Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>) && BACKPACK_OPEN_KEYBIND.matches(key);
	}

	/**
	 * Called from the client entrypoint.
	 */
	public static void register() {
		KeyMappingHelper.registerKeyMapping(BACKPACK_OPEN_KEYBIND);
		KeyMappingHelper.registerKeyMapping(INVENTORY_INTERACTION_KEYBIND);
		KeyMappingHelper.registerKeyMapping(TOOL_SWAP_KEYBIND);
		UPGRADE_SLOT_TOGGLE_KEYBINDS.forEach((slot, keybind) -> KeyMappingHelper.registerKeyMapping(keybind));

		ClientTickEvents.END_CLIENT_TICK.register(client -> handleKeyInput());
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !handleGuiKeyPress(event));
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !handleGuiMouseKeyPress(event));
		});
	}

	/**
	 * @return true if handled and the event must not reach the screen
	 */
	private static boolean handleGuiKeyPress(KeyEvent event) {
		InputConstants.Key key = InputConstants.getKey(event);
		return isBackpackOpenActiveAndMatches(key) && sendBackpackOpenOrCloseMessage();
	}

	private static boolean handleGuiMouseKeyPress(MouseButtonEvent event) {
		InputConstants.Key input = InputConstants.Type.MOUSE.getOrCreate(event.button());
		return isBackpackOpenActiveAndMatches(input) && sendBackpackOpenOrCloseMessage();
	}

	private static void handleKeyInput() {
		if (BACKPACK_OPEN_KEYBIND.consumeClick()) {
			sendBackpackOpenOrCloseMessage();
		} else if (INVENTORY_INTERACTION_KEYBIND.consumeClick()) {
			sendInteractWithInventoryMessage();
		} else if (TOOL_SWAP_KEYBIND.consumeClick()) {
			sendToolSwapMessage();
		} else {
			for (Map.Entry<Integer, KeyMapping> slotKeybind : UPGRADE_SLOT_TOGGLE_KEYBINDS.entrySet()) {
				if (slotKeybind.getValue().consumeClick()) {
					ClientPlayNetworking.send(new UpgradeTogglePayload(slotKeybind.getKey()));
				}
			}
		}
	}

	private static void sendToolSwapMessage() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.hitResult == null) {
			return;
		}
		if (player.getMainHandItem().getItem() instanceof BackpackItem) {
			player.sendOverlayMessage(Component.translatable("gui.sophisticatedbackpacks.status.unable_to_swap_tool_for_backpack"));
			return;
		}
		HitResult rayTrace = mc.hitResult;
		if (rayTrace.getType() == HitResult.Type.BLOCK) {
			BlockHitResult blockRayTraceResult = (BlockHitResult) rayTrace;
			BlockPos pos = blockRayTraceResult.getBlockPos();
			ClientPlayNetworking.send(new BlockToolSwapPayload(pos));
		} else if (rayTrace.getType() == HitResult.Type.ENTITY) {
			EntityHitResult entityRayTraceResult = (EntityHitResult) rayTrace;
			ClientPlayNetworking.send(new EntityToolSwapPayload(entityRayTraceResult.getEntity().getId()));
		}
	}

	private static void sendInteractWithInventoryMessage() {
		Minecraft mc = Minecraft.getInstance();
		HitResult rayTrace = mc.hitResult;
		if (rayTrace == null || rayTrace.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockHitResult blockraytraceresult = (BlockHitResult) rayTrace;
		BlockPos pos = blockraytraceresult.getBlockPos();

		if (Boolean.FALSE.equals(CapabilityHelper.getFromItemHandler(mc.level, pos, itemHandler -> true, false))) {
			return;
		}

		ClientPlayNetworking.send(new InventoryInteractionPayload(pos, blockraytraceresult.getDirection()));
	}

	@SuppressWarnings({"java:S2440"})
	private static boolean sendBackpackOpenOrCloseMessage() {
		if (!isGuiActive()) {
			ClientPlayNetworking.send(new BackpackOpenPayload());
			return false;
		}

		Screen screen = Minecraft.getInstance().gui.screen();
		if (screen instanceof AbstractContainerScreen<?> containerScreen) {
			Slot slot = net.p3pp3rf1y.sophisticatedcore.client.gui.utils.ContainerScreenAccess.getSlotUnderMouse(containerScreen);

			if (slot != null && slot.container instanceof Inventory) {
				Optional<String> handlerName = getPlayerInventoryHandlerName(slot.getContainerSlot());

				if (handlerName.isPresent() && slot.getItem().getItem() instanceof BackpackItem) {
					ClientPlayNetworking.send(new BackpackOpenPayload(slot.getContainerSlot(), "", handlerName.get()));
					return true;
				}
			}
			if (screen instanceof BackpackScreen && slot != null && slot.getItem().getItem() instanceof BackpackItem && slot.getItem().getCount() == 1) {
				ClientPlayNetworking.send(new BackpackOpenPayload(slot.index));
				return true;
			}
		}
		return false;
	}

	private static Optional<String> getPlayerInventoryHandlerName(int slotIndex) {
		if (slotIndex == CHEST_SLOT_INDEX) {
			return Optional.of(PlayerInventoryProvider.ARMOR_INVENTORY);
		} else if (slotIndex == OFFHAND_SLOT_INDEX) {
			return Optional.of(PlayerInventoryProvider.OFFHAND_INVENTORY);
		} else if (slotIndex >= 0 && slotIndex < 36) {
			return Optional.of(PlayerInventoryProvider.MAIN_INVENTORY);
		}

		return Optional.empty();
	}
}
