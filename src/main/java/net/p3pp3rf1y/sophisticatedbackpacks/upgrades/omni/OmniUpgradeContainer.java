package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StackCopySlot;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;

public class OmniUpgradeContainer extends UpgradeContainerBase<OmniUpgradeWrapper, OmniUpgradeContainer> {
	public OmniUpgradeContainer(Player player, int upgradeContainerId, OmniUpgradeWrapper upgradeWrapper,
			UpgradeContainerType<OmniUpgradeWrapper, OmniUpgradeContainer> type) {
		super(player, upgradeContainerId, upgradeWrapper, type);
		for (int i = 0; i < upgradeWrapper.getPlaceCount(); i++) {
			slots.add(new OmniSlot(i));
		}
	}

	@Override
	public void handlePacket(CompoundTag data) {
		// all interaction goes through the slots
	}

	public int getPlaceCount() {
		return upgradeWrapper.getPlaceCount();
	}

	@Override
	public boolean mergeIntoStorageFirst(Slot slot) {
		return false;
	}

	@Override
	public boolean allowsPickupAll(Slot slot) {
		return false;
	}

	private class OmniSlot extends StackCopySlot {
		private final int place;

		private OmniSlot(int place) {
			super(place, -100, -100);
			this.place = place;
		}

		@Override
		protected ItemStack getStackCopy() {
			return place < upgradeWrapper.getPlaceCount() ? upgradeWrapper.getInner(place) : ItemStack.EMPTY;
		}

		@Override
		protected void setStackCopy(ItemStack stack) {
			if (place >= upgradeWrapper.getPlaceCount()) {
				return;
			}
			if (ItemStack.matches(stack, upgradeWrapper.getInner(place))) {
				return;
			}
			upgradeWrapper.setInner(place, stack.copy());
			if (player.containerMenu instanceof StorageContainerMenuBase<?> menu) {
				menu.reloadUpgradeControlsForNestedChange();
			}
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			if (stack.isEmpty()) {
				return false;
			}
			UpgradeSlotChangeResult result = upgradeWrapper.canPlace(place, stack, player.level().isClientSide());
			if (player.containerMenu instanceof StorageContainerMenuBase<?> menu) {
				menu.updateSlotChangeError(result);
			}
			return result.successful();
		}

		@Override
		public boolean mayPickup(Player player) {
			ItemStack inner = getItem();
			if (inner.isEmpty() || !(inner.getItem() instanceof IUpgradeItem<?> upgradeItem)) {
				return false;
			}
			UpgradeSlotChangeResult result = upgradeItem.canRemoveUpgradeFrom(upgradeWrapper.getStorageWrapper(), player.level().isClientSide(), player);
			if (player.containerMenu instanceof StorageContainerMenuBase<?> menu) {
				menu.updateSlotChangeError(result);
			}
			return result.successful();
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return 1;
		}

		@Override
		public boolean isActive() {
			return x != -2000; // StorageScreenBase.DISABLED_SLOT_X_POS
		}
	}
}
