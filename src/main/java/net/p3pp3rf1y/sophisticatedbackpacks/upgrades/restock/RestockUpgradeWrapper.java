package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.restock;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedbackpacks.api.IItemResourceHandlerInteractionUpgrade;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.FilteredItemHandler;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ContentsFilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IContentsFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class RestockUpgradeWrapper extends UpgradeWrapperBase<RestockUpgradeWrapper, RestockUpgradeItem>
		implements
			IContentsFilteredUpgrade,
			IItemResourceHandlerInteractionUpgrade {
	private final ContentsFilterLogic filterLogic;

	public RestockUpgradeWrapper(IStorageWrapper backpackWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(backpackWrapper, upgrade, upgradeSaveHandler);
		filterLogic = new ContentsFilterLogic(upgrade, upgradeSaveHandler, upgradeItem.getFilterSlotCount(), backpackWrapper::getInventoryHandler,
				backpackWrapper.getSettingsHandler().getTypeCategory(MemorySettingsCategory.class), ModCoreDataComponents.FILTER_ATTRIBUTES);
	}

	@Override
	public ContentsFilterLogic getFilterLogic() {
		return filterLogic;
	}

	@Override
	public void onHandlerInteract(Storage<ItemVariant> handler, Player player) {
		List<ItemStack> transferredStacks = restockFromHandler(handler);

		int stacksRestocked = transferredStacks.size();
		String translKey = stacksRestocked > 0 ? "gui.sophisticatedbackpacks.status.stacks_restocked" : "gui.sophisticatedbackpacks.status.nothing_to_restock";
		player.sendOverlayMessage(Component.translatable(translKey, stacksRestocked));
	}

	public List<ItemStack> restockFromHandler(Storage<ItemVariant> handler) {
		List<ItemStack> transferredStacks = new ArrayList<>();

		try (Transaction tx = Transaction.openOuter()) {
			FilteredItemHandler<?> filteredTarget = new FilteredItemHandler<>(storageWrapper.getInventoryForUpgradeProcessing(),
					Collections.singletonList(filterLogic), Collections.emptyList());
			for (StorageView<ItemVariant> view : handler) {
				if (view.isResourceBlank() || view.getAmount() <= 0) {
					continue;
				}
				ItemVariant resource = view.getResource();
				long amount = Math.min(view.getAmount(), resource.getItem().getDefaultMaxStackSize());
				try (Transaction nested = tx.openNested()) {
					long moved = filteredTarget.insert(resource, amount, nested);
					if (moved > 0 && view.extract(resource, moved, nested) == moved) {
						nested.commit();
						transferredStacks.add(resource.toStack((int) moved));
					}
				}
			}
			if (!transferredStacks.isEmpty()) {
				tx.commit();
			}
		}

		return transferredStacks;
	}
}
