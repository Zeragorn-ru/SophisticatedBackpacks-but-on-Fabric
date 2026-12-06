package net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Test stand-in for NeoForge's ItemAccess.forStack: a Fabric ContainerItemContext whose main slot writes
 * exchanged stacks back into the holder, so tests can observe the stack after a transaction commits.
 */
final class StackItemAccess implements ContainerItemContext {
	private final HolderSlot slot;

	private StackItemAccess(ItemStack stack) {
		slot = new HolderSlot(stack);
	}

	static StackItemAccess forStack(ItemStack stack) {
		return new StackItemAccess(stack);
	}

	/** The stack as it currently is, after any committed exchanges. */
	ItemStack stack() {
		return slot.stack;
	}

	@Override
	public SingleSlotStorage<ItemVariant> getMainSlot() {
		return slot;
	}

	@Override
	public long insertOverflow(ItemVariant itemVariant, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
		return 0;
	}

	@Override
	public List<SingleSlotStorage<ItemVariant>> getAdditionalSlots() {
		return List.of();
	}

	private static final class HolderSlot extends SingleStackStorage {
		private ItemStack stack;

		private HolderSlot(ItemStack stack) {
			this.stack = stack;
		}

		@Override
		protected ItemStack getStack() {
			return stack;
		}

		@Override
		protected void setStack(ItemStack newStack) {
			stack = newStack;
		}
	}
}
