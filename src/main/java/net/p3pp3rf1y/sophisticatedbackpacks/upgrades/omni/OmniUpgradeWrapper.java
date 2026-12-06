package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult;
import net.p3pp3rf1y.sophisticatedcore.upgrades.INestedUpgradeWrappers;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IStackableUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.minecraft.world.item.Item;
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
	private final List<Item> hostedItems = OmniUpgradeItem.getHostedItems();
	/** template upgrade stacks (count 1) one per place, the number of hosted upgrades is kept next to them */
	private final NonNullList<ItemStack> templates;
	private final int[] counts;
	@Nullable
	private Map<Integer, IUpgradeWrapper> nestedWrappers = null;

	public OmniUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
		super(storageWrapper, upgrade, upgradeSaveHandler);
		templates = NonNullList.withSize(hostedItems.size(), ItemStack.EMPTY);
		counts = new int[hostedItems.size()];
		List<ItemStack> stored = upgrade.getOrDefault(ModDataComponents.OMNI_CONTENTS.get(), ItemContainerContents.EMPTY).allItemsCopyStream().toList();
		List<Integer> storedCounts = upgrade.getOrDefault(ModDataComponents.OMNI_COUNTS.get(), List.of());
		for (int i = 0; i < stored.size(); i++) {
			ItemStack stack = stored.get(i);
			int place = stack.isEmpty() ? -1 : hostedItems.indexOf(stack.getItem());
			if (place >= 0) {
				templates.set(place, stack.copyWithCount(1));
				counts[place] = Math.clamp(i < storedCounts.size() ? storedCounts.get(i) : 1, 1, OmniUpgradeItem.getSlotLimit(stack.getItem()));
			}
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
		return templates.size();
	}

	public Item getSlotItem(int place) {
		return hostedItems.get(place);
	}

	public int getSlotLimit(int place) {
		return OmniUpgradeItem.getSlotLimit(hostedItems.get(place));
	}

	/** @return template upgrade stack (count 1) hosted in the place or empty */
	public ItemStack getInner(int place) {
		return templates.get(place);
	}

	/** @return number of upgrades hosted in the place */
	public int getInnerCount(int place) {
		return counts[place];
	}

	/** Non-destructive check whether the stack may be added to the place, taking the type of the slot, its limit, storage limits, groups and conflicts into account. */
	public UpgradeSlotChangeResult canPlace(int place, ItemStack stack, boolean isClientSide) {
		if (stack.isEmpty()) {
			return UpgradeSlotChangeResult.success();
		}
		if (!(stack.getItem() instanceof IUpgradeItem<?> upgradeItem)) {
			return fail("add.omni_only_upgrades");
		}
		if (stack.getItem() instanceof OmniUpgradeItem) {
			return fail("add.omni_nested");
		}
		if (stack.getItem() != hostedItems.get(place)) {
			return fail("add.omni_wrong_slot");
		}
		int limit = getSlotLimit(place);
		if (counts[place] >= limit) {
			return UpgradeSlotChangeResult.fail(BackpackTranslationHelper.INSTANCE.translError("add.omni_type_limit", limit, upgradeItem.getName()),
					java.util.Set.of(), java.util.Set.of(), java.util.Set.of());
		}
		if (counts[place] > 0) {
			return UpgradeSlotChangeResult.success();
		}
		// stackable upgrades are exempt from the per storage type and group limits, unstackable ones count as one towards them
		return OmniUpgradeItem.isStackable(stack.getItem())
				? upgradeItem.canAddUpgradeToIgnoringLimits(storageWrapper, stack, true, isClientSide)
				: upgradeItem.canAddUpgradeTo(storageWrapper, stack, true, isClientSide);
	}

	private static UpgradeSlotChangeResult fail(String key) {
		return UpgradeSlotChangeResult.fail(BackpackTranslationHelper.INSTANCE.translError(key), java.util.Set.of(), java.util.Set.of(), java.util.Set.of());
	}

	/**
	 * Sets what the place hosts: the template upgrade (keeps its own state) and how many of them. Count 0 or an empty stack removes the upgrade. Persists into
	 * the omni upgrade stack and makes the storage rebuild its upgrade wrappers. Does not validate - use {@link #canPlace} first.
	 */
	public void setInner(int place, ItemStack template, int count) {
		int newCount = template.isEmpty() ? 0 : Math.min(count, getSlotLimit(place));
		ItemStack previous = templates.get(place);
		boolean presenceChanged = (newCount == 0) != previous.isEmpty();
		if (presenceChanged && newCount == 0 && ServerAccess.isServerThread()) {
			IUpgradeWrapper wrapper = getNestedUpgradeWrappers().get(place);
			if (wrapper != null) {
				wrapper.onBeforeRemoved();
			}
		}
		if (newCount == 0) {
			templates.set(place, ItemStack.EMPTY);
		} else if (previous.isEmpty()) {
			templates.set(place, template.copyWithCount(1));
		}
		counts[place] = newCount;
		persist();
		nestedWrappers = null;
		storageWrapper.getUpgradeHandler().refreshUpgradeWrappers();
		if (presenceChanged && newCount > 0 && ServerAccess.isServerThread()) {
			storageWrapper.getUpgradeHandler().getSlotWrappers().values().stream().filter(OmniUpgradeWrapper.class::isInstance)
					.map(OmniUpgradeWrapper.class::cast).findFirst().map(w -> w.getNestedUpgradeWrappers().get(place)).ifPresent(IUpgradeWrapper::onAdded);
		}
	}

	/** Writes the (possibly modified in place) templates and counts to the omni stack components. */
	public void persist() {
		List<ItemStack> stacks = new ArrayList<>();
		List<Integer> storedCounts = new ArrayList<>();
		for (int i = 0; i < templates.size(); i++) {
			if (!templates.get(i).isEmpty()) {
				stacks.add(templates.get(i));
				storedCounts.add(counts[i]);
			}
		}
		upgrade.set(ModDataComponents.OMNI_CONTENTS.get(), ItemContainerContents.fromItems(stacks));
		upgrade.set(ModDataComponents.OMNI_COUNTS.get(), List.copyOf(storedCounts));
		save();
	}

	@Override
	public Map<Integer, IUpgradeWrapper> getNestedUpgradeWrappers() {
		if (nestedWrappers == null) {
			Map<Integer, IUpgradeWrapper> wrappers = new LinkedHashMap<>();
			for (int i = 0; i < templates.size(); i++) {
				int place = i;
				ItemStack stack = templates.get(i);
				if (stack.isEmpty() || !(stack.getItem() instanceof IUpgradeItem<?> upgradeItem)) {
					continue;
				}
				IUpgradeWrapper wrapper = upgradeItem.getType().create(storageWrapper, stack, savedStack -> {
					templates.set(place, savedStack);
					persist();
				});
				if (wrapper instanceof IStackableUpgradeWrapper stackable) {
					stackable.setStackCount(counts[i]);
				}
				wrappers.put(i, wrapper);
			}
			nestedWrappers = wrappers;
		}
		return nestedWrappers;
	}

	@Override
	public List<ItemStack> getNestedUpgradeStacks() {
		List<ItemStack> ret = new ArrayList<>();
		for (int i = 0; i < templates.size(); i++) {
			for (int n = 0; n < counts[i]; n++) {
				ret.add(templates.get(i));
			}
		}
		return ret;
	}
}
