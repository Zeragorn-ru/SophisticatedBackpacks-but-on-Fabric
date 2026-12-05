package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult;
import net.p3pp3rf1y.sophisticatedcore.upgrades.INestedUpgradeWrappers;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.util.ServerAccess;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.annotation.Nullable;

public class OmniUpgradeWrapper extends UpgradeWrapperBase<OmniUpgradeWrapper, OmniUpgradeItem> implements INestedUpgradeWrappers {
	private final NonNullList<ItemStack> contents;
	@Nullable
	private Map<Integer, IUpgradeWrapper> nestedWrappers = null;

	public OmniUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		ItemContainerContents stored = upgrade.getOrDefault(ModDataComponents.OMNI_CONTENTS.get(), ItemContainerContents.EMPTY);
		contents = NonNullList.withSize(Math.max(OmniUpgradeItem.getPlaces(), stored.getSlots()), ItemStack.EMPTY);
		for (int i = 0; i < stored.getSlots(); i++) {
			contents.set(i, stored.getStackInSlot(i).copy());
		}
	}

	@Override
	public boolean canBeDisabled() {
		return false;
	}

	public IStorageWrapper getStorageWrapper() {
		return storageWrapper;
	}

	public int getPlaceCount() {
		return contents.size();
	}

	public ItemStack getInner(int slot) {
		return contents.get(slot);
	}

	/** Non-destructive check whether the stack may be placed in the omni slot, taking per type limits, storage limits, groups and conflicts into account. */
	public UpgradeSlotChangeResult canPlace(int slot, ItemStack stack, boolean isClientSide) {
		if (stack.isEmpty()) {
			return UpgradeSlotChangeResult.success();
		}
		if (!(stack.getItem() instanceof IUpgradeItem<?> upgradeItem)) {
			return UpgradeSlotChangeResult.fail(BackpackTranslationHelper.INSTANCE.translError("add.omni_only_upgrades"), java.util.Set.of(), java.util.Set.of(),
					java.util.Set.of());
		}
		if (stack.getItem() instanceof OmniUpgradeItem) {
			return UpgradeSlotChangeResult.fail(BackpackTranslationHelper.INSTANCE.translError("add.omni_nested"), java.util.Set.of(), java.util.Set.of(),
					java.util.Set.of());
		}
		if (stack.getCount() > 1) {
			return UpgradeSlotChangeResult.fail(BackpackTranslationHelper.INSTANCE.translError("add.omni_only_upgrades"), java.util.Set.of(), java.util.Set.of(),
					java.util.Set.of());
		}

		ItemStack previous = contents.get(slot);
		contents.set(slot, ItemStack.EMPTY); // the slot is being replaced so it doesn't count towards the limits
		try {
			int sameTypeCount = 0;
			for (ItemStack inner : contents) {
				if (inner.getItem() == stack.getItem()) {
					sameTypeCount++;
				}
			}
			int limit = OmniUpgradeItem.getTypeLimit(stack.getItem());
			if (sameTypeCount >= limit) {
				return UpgradeSlotChangeResult.fail(BackpackTranslationHelper.INSTANCE.translError("add.omni_type_limit", limit, upgradeItem.getName()),
						java.util.Set.of(), java.util.Set.of(), java.util.Set.of());
			}
			return upgradeItem.canAddUpgradeTo(storageWrapper, stack, true, isClientSide);
		} finally {
			contents.set(slot, previous);
		}
	}

	/**
	 * Replaces content of the omni slot, persists it into the omni upgrade stack and makes the storage rebuild its upgrade wrappers so that the hosted upgrade
	 * is active (or inactive when removed). Does not validate - use {@link #canPlace} first.
	 */
	public void setInner(int slot, ItemStack stack) {
		ItemStack previous = contents.get(slot);
		boolean changedUpgrade = !ItemStack.isSameItemSameComponents(previous, stack);
		if (changedUpgrade && !previous.isEmpty() && ServerAccess.isServerThread()) {
			IUpgradeWrapper wrapper = getNestedUpgradeWrappers().get(slot);
			if (wrapper != null) {
				wrapper.onBeforeRemoved();
			}
		}
		contents.set(slot, stack);
		persist();
		if (changedUpgrade) {
			nestedWrappers = null;
			storageWrapper.getUpgradeHandler().refreshUpgradeWrappers();
			if (!stack.isEmpty() && ServerAccess.isServerThread()) {
				storageWrapper.getUpgradeHandler().getSlotWrappers().values().stream().filter(OmniUpgradeWrapper.class::isInstance)
						.map(OmniUpgradeWrapper.class::cast).findFirst().map(w -> w.getNestedUpgradeWrappers().get(slot)).ifPresent(IUpgradeWrapper::onAdded);
			}
		}
	}

	/** Writes the (possibly modified in place) contents to the omni stack component. */
	public void persist() {
		upgrade.set(ModDataComponents.OMNI_CONTENTS.get(), ItemContainerContents.fromItems(contents));
		save();
	}

	@Override
	public Map<Integer, IUpgradeWrapper> getNestedUpgradeWrappers() {
		if (nestedWrappers == null) {
			Map<Integer, IUpgradeWrapper> wrappers = new LinkedHashMap<>();
			for (int i = 0; i < contents.size(); i++) {
				int slot = i;
				ItemStack stack = contents.get(i);
				if (stack.isEmpty() || !(stack.getItem() instanceof IUpgradeItem<?> upgradeItem) || stack.getItem() instanceof OmniUpgradeItem) {
					continue;
				}
				wrappers.put(i, upgradeItem.getType().create(storageWrapper, stack, savedStack -> {
					contents.set(slot, savedStack);
					persist();
				}));
			}
			nestedWrappers = wrappers;
		}
		return nestedWrappers;
	}

	@Override
	public List<ItemStack> getNestedUpgradeStacks() {
		List<ItemStack> ret = new ArrayList<>();
		for (ItemStack stack : contents) {
			if (!stack.isEmpty()) {
				ret.add(stack);
			}
		}
		return ret;
	}
}
